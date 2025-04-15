package com.cloudrive.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.auth.sts.AssumeRoleRequest;
import com.aliyuncs.auth.sts.AssumeRoleResponse;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.cloudrive.config.properties.OssProperties;

/**
 * STS服务类
 */
@Service
public class StsService {

    private final OssProperties ossProperties;

    @Autowired
    public StsService(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    public AssumeRoleResponse.Credentials getStsCredentials() throws ClientException {
        // 构建一个阿里云客户端，用于发起请求
        DefaultProfile profile = DefaultProfile.getProfile(
                ossProperties.getRegionId(),
                ossProperties.getAccessKeyId(),
                ossProperties.getAccessKeySecret()
        );
        DefaultAcsClient client = new DefaultAcsClient(profile);

        // 构建请求
        AssumeRoleRequest request = new AssumeRoleRequest();
        request.setSysEndpoint(ossProperties.getStsEndpoint());
        request.setRoleArn(ossProperties.getRoleArn());
        request.setRoleSessionName(ossProperties.getRoleSessionName());
        request.setDurationSeconds(ossProperties.getDurationSeconds());

        // 发起请求，并得到response
        return client.getAcsResponse(request).getCredentials();
    }
} 