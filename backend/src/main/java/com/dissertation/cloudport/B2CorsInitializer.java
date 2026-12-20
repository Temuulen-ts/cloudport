package com.dissertation.cloudport;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import com.dissertation.cloudport.Config.B2Config;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;

@Component
@RequiredArgsConstructor
@Slf4j
@Data 
public class B2CorsInitializer implements ApplicationRunner {

    private final S3Client s3Client;
    private final B2Config b2Config;

    @Value("${allowed-origins}")
    private String origins;

    @Override
    public void run(ApplicationArguments args) {
        s3Client.putBucketCors(req -> req
                .bucket(b2Config.getBucketName())
                .corsConfiguration(cors -> cors
                        .corsRules(rule -> rule
                                .allowedOrigins(
                                       origins
                                        )
                                .allowedMethods("GET", "PUT", "POST", "DELETE", "HEAD")
                                .allowedHeaders("*")
                                .exposeHeaders("ETag")
                                .maxAgeSeconds(3600))));
        log.info("B2 CORS rules applied to bucket: {}", b2Config.getBucketName());
    }

}