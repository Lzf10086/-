package com.petvaccine.vaccineservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.FileView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationView;
import com.petvaccine.vaccineservice.entity.FileMetadata;
import com.petvaccine.vaccineservice.service.AuditService;
import com.petvaccine.vaccineservice.service.CertFileService;
import com.petvaccine.vaccineservice.service.Row;
import com.petvaccine.vaccineservice.service.VaccinationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Tag(name = "接种记录与证明文件", description = "接种登记、证明图片/PDF加密存储与授权查看")
@RestController
@RequestMapping("/api/vaccine")
public class VaccinationController {

    private final VaccinationService vaccinationService;
    private final CertFileService certFileService;
    private final AuditService auditService;

    public VaccinationController(VaccinationService vaccinationService,
                                 CertFileService certFileService, AuditService auditService) {
        this.vaccinationService = vaccinationService;
        this.certFileService = certFileService;
        this.auditService = auditService;
    }

    @Operation(summary = "分页查询接种记录（主人仅见本人宠物）")
    @GetMapping("/vaccinations")
    public ApiResponse<Page<VaccinationView>> list(@RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @AuthenticationPrincipal UserPrincipal me) {
        return vaccinationService.page(keyword, me, page, size);
    }

    @Operation(summary = "接种记录详情")
    @GetMapping("/vaccinations/{id}")
    public ApiResponse<VaccinationView> detail(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(vaccinationService.detail(id, me));
    }

    @Operation(summary = "登记接种记录（兽医/管理员）")
    @PostMapping("/vaccinations")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<VaccinationView> create(@Valid @RequestBody VaccinationRequest req,
                                               @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(vaccinationService.create(req, me));
    }

    @Operation(summary = "上传疫苗证明（加密后存 MinIO，主人可上传本人宠物证明）")
    @PostMapping(value = "/vaccinations/{id}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileView> upload(@PathVariable Long id,
                                        @RequestParam("file") MultipartFile file,
                                        @AuthenticationPrincipal UserPrincipal me) {
        vaccinationService.requireVisible(id, me);
        FileMetadata meta = certFileService.store(file, "VACCINATION", id, me.id());
        return ApiResponse.ok(vaccinationService.toFileView(meta));
    }

    @Operation(summary = "查看疫苗证明（鉴权后解密返回，记录审计）")
    @GetMapping("/files/{fileId}/view")
    public ResponseEntity<ByteArrayResource> view(@PathVariable Long fileId,
                                                  @AuthenticationPrincipal UserPrincipal me,
                                                  HttpServletRequest http) {
        return serve(fileId, me, http, false);
    }

    @Operation(summary = "下载疫苗证明（鉴权后解密返回，记录审计）")
    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long fileId,
                                                      @AuthenticationPrincipal UserPrincipal me,
                                                      HttpServletRequest http) {
        return serve(fileId, me, http, true);
    }

    private ResponseEntity<ByteArrayResource> serve(Long fileId, UserPrincipal me,
                                                    HttpServletRequest http, boolean attachment) {
        FileMetadata meta = certFileService.require(fileId);
        Map<String, Object> record = vaccinationService.requireVisible(meta.getBusinessId(), me);
        byte[] plain = certFileService.readPlain(meta);
        auditService.record(me.id(), clientIp(http), attachment ? "FILE_DOWNLOAD" : "FILE_VIEW",
                "FILE_METADATA", fileId, "SUCCESS", Row.str(record, "petName"));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                meta.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : meta.getContentType()));
        headers.setContentLength(plain.length);
        String disposition = (attachment ? "attachment" : "inline")
                + "; filename=\"" + new String(meta.getOriginalName().getBytes(), java.nio.charset.StandardCharsets.ISO_8859_1) + "\"";
        headers.set(HttpHeaders.CONTENT_DISPOSITION, disposition);
        if (!attachment) {
            headers.setCacheControl("no-store");
        }
        return new ResponseEntity<>(new ByteArrayResource(plain), headers,
                org.springframework.http.HttpStatus.OK);
    }

    static String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        return xff != null && !xff.isBlank() ? xff.split(",")[0].trim() : request.getRemoteAddr();
    }
}
