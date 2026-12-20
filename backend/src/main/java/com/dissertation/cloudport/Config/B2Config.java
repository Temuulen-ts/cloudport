package com.dissertation.cloudport.Config;

import lombok.Data;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

@Configuration
@Data
public class B2Config {

        @Value("${b2.access-key}")
        private String accessKey;

        @Value("${b2.secret-key}")
        private String secretKey;

        @Value("${b2.endpoint}")
        private String endpoint;


        @Value("${b2.bucket}")
        private String bucketName;

        @Bean
        public S3Client s3Client() {
                return S3Client.builder()
                                .endpointOverride(URI.create(endpoint))
                                .region(Region.of("eu-central-003"))
                                .credentialsProvider(StaticCredentialsProvider.create(
                                                AwsBasicCredentials.create(accessKey, secretKey)))
                                .serviceConfiguration(S3Configuration.builder()
                                                .pathStyleAccessEnabled(true)
                                                .build())
                                .build();
        }

        @Bean
        public S3Presigner s3Presigner() {
                return S3Presigner.builder()
                                .endpointOverride(URI.create(endpoint))
                                .region(Region.of("eu-central-003"))
                                .credentialsProvider(StaticCredentialsProvider.create(
                                                AwsBasicCredentials.create(accessKey, secretKey)))
                                .serviceConfiguration(S3Configuration.builder()
                                                .pathStyleAccessEnabled(true)
                                                .build())
                                .build();
        }
}
