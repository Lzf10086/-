package com.petvaccine.vaccineservice.service;

import com.petvaccine.vaccineservice.entity.FileMetadata;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

/** 疫苗证明图片/PDF：AES-256-GCM 加密后存入 MinIO 私有桶，数据库仅保存元数据与对象标识。 */
public interface CertFileService {
    FileMetadata store(MultipartFile file, String businessType, Long businessId, Long uploaderId);

    byte[] readPlain(FileMetadata meta);

    List<FileMetadata> listByBusiness(String businessType, List<Long> businessIds);

    FileMetadata require(Long fileId);

    Map<String, List<FileMetadata>> groupByBusiness(List<FileMetadata> files);
}
