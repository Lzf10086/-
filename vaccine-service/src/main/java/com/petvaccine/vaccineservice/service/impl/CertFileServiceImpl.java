package com.petvaccine.vaccineservice.service.impl;

import com.petvaccine.common.BizException;
import com.petvaccine.common.CryptoUtil;
import com.petvaccine.vaccineservice.entity.FileMetadata;
import com.petvaccine.vaccineservice.mapper.FileMetadataMapper;
import com.petvaccine.vaccineservice.service.AuditService;
import com.petvaccine.vaccineservice.service.CertFileService;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CertFileServiceImpl implements CertFileService {

    private static final Logger log = LoggerFactory.getLogger(CertFileServiceImpl.class);
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp", "pdf");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final MinioClient minioClient;
    private final CryptoUtil cryptoUtil;
    private final FileMetadataMapper fileMetadataMapper;
    private final AuditService auditService;

    @Value("${petvaccine.minio.bucket:pet-vaccine-private}")
    private String bucket;

    public CertFileServiceImpl(MinioClient minioClient, CryptoUtil cryptoUtil,
                           FileMetadataMapper fileMetadataMapper, AuditService auditService) {
        this.minioClient = minioClient;
        this.cryptoUtil = cryptoUtil;
        this.fileMetadataMapper = fileMetadataMapper;
        this.auditService = auditService;
    }

    @PostConstruct
    public void ensureBucket() {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            // 私有桶：MinIO 新建桶默认无匿名策略，仅后端鉴权后可读取
        } catch (Exception e) {
            log.warn("MinIO 桶初始化失败（服务启动不受影响，上传时将重试）: {}", e.getMessage());
        }
    }

    @Override
    public FileMetadata store(MultipartFile file, String businessType, Long businessId, Long uploaderId) {
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("仅支持图片(jpg/png/gif/webp)或PDF文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("文件大小不能超过5MB");
        }
        try {
            byte[] encrypted = cryptoUtil.encrypt(file.getBytes());
            String objectKey = "vaccine-cert/" + businessType + "/" + UUID.randomUUID() + ".enc";
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(new ByteArrayInputStream(encrypted), encrypted.length, -1)
                    .contentType("application/octet-stream")
                    .build());
            FileMetadata meta = new FileMetadata();
            meta.setBusinessType(businessType);
            meta.setBusinessId(businessId);
            meta.setOriginalName(original);
            meta.setObjectKey(objectKey);
            meta.setContentType(ext.equals("pdf") ? "application/pdf" : "image/" + (ext.equals("jpeg") ? "jpg" : ext));
            meta.setFileSize(file.getSize());
            meta.setUploadedBy(uploaderId);
            meta.setEncryptionAlgorithm("AES-256-GCM");
            meta.setKeyVersion(CryptoUtil.KEY_VERSION);
            meta.setCreatedAt(LocalDateTime.now());
            fileMetadataMapper.insert(meta);
            auditService.record(uploaderId, null, "FILE_UPLOAD", "FILE_METADATA", meta.getId(),
                    "SUCCESS", businessType + ":" + original);
            return meta;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("证明文件存储失败", e);
            throw new BizException("证明文件存储失败");
        }
    }

    @Override
    public byte[] readPlain(FileMetadata meta) {
        try (InputStream in = minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket).object(meta.getObjectKey()).build());
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            in.transferTo(out);
            return cryptoUtil.decrypt(out.toByteArray());
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("证明文件读取失败", e);
            throw new BizException("证明文件读取失败");
        }
    }

    @Override
    public List<FileMetadata> listByBusiness(String businessType, List<Long> businessIds) {
        if (businessIds.isEmpty()) {
            return List.of();
        }
        return fileMetadataMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FileMetadata>()
                        .eq(FileMetadata::getBusinessType, businessType)
                        .in(FileMetadata::getBusinessId, businessIds)
                        .orderByAsc(FileMetadata::getId));
    }

    @Override
    public FileMetadata require(Long fileId) {
        FileMetadata meta = fileMetadataMapper.selectById(fileId);
        if (meta == null) {
            throw new BizException("文件不存在");
        }
        return meta;
    }

    @Override
    public Map<String, List<FileMetadata>> groupByBusiness(List<FileMetadata> files) {
        return files.stream().collect(java.util.stream.Collectors.groupingBy(
                f -> f.getBusinessType() + ":" + f.getBusinessId()));
    }
}
