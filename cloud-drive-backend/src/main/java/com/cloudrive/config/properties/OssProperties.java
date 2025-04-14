package com.cloudrive.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "oss")
public class OssProperties {
    private String endpoint;
    private String stsEndpoint;
    private String accessKeyId;
    private String accessKeySecret;
    private String bucketName;
    private Boolean enabled = false;
    private String regionId;
    private String roleSessionName;
    private String roleArn;
    private Long durationSeconds;
} 