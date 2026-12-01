package com.petvaccine.vaccineservice.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 对象存储客户端：证明文件加密后的存取入口，凭据由环境变量注入。
 */
@Configuration
public class MinioConfig {

    @Bean
    public MinioClient minioClient(@Value("${petvaccine.minio.endpoint:http://127.0.0.1:9000}") String endpoint,
                                   @Value("${petvaccine.minio.access-key:minioadmin}") String accessKey,
                                   @Value("${petvaccine.minio.secret-key:minioadmin123}") String secretKey) {
        return MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }
}
