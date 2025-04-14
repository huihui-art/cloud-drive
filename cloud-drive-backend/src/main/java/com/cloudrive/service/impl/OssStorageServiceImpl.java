package com.cloudrive.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import com.cloudrive.config.properties.OssProperties;
import com.cloudrive.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@Service
public class OssStorageServiceImpl implements StorageService {

    private final OssProperties ossProperties;

    @Autowired
    public OssStorageServiceImpl(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    @Override
    public String uploadFile(MultipartFile file, String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            throw new IllegalStateException("OSS storage is not enabled");
        }

        // 生成文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = UUID.randomUUID().toString() + extension;
        String objectName = path + "/" + fileName;

        // 创建OSSClient实例
        OSS ossClient = new OSSClientBuilder().build(
                "https://" + ossProperties.getEndpoint(),
                ossProperties.getAccessKeyId(),
                ossProperties.getAccessKeySecret()
        );

        try {
            // 上传文件
            InputStream inputStream = file.getInputStream();
            PutObjectRequest putObjectRequest = new PutObjectRequest(
                    ossProperties.getBucketName(),
                    objectName,
                    inputStream
            );
            PutObjectResult result = ossClient.putObject(putObjectRequest);
            return objectName;
        } finally {
            // 关闭OSSClient
            ossClient.shutdown();
        }
    }

    @Override
    public void deleteFile(String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            throw new IllegalStateException("OSS storage is not enabled");
        }

        OSS ossClient = new OSSClientBuilder().build(
                "https://" + ossProperties.getEndpoint(),
                ossProperties.getAccessKeyId(),
                ossProperties.getAccessKeySecret()
        );

        try {
            ossClient.deleteObject(ossProperties.getBucketName(), path);
        } finally {
            ossClient.shutdown();
        }
    }

    @Override
    public byte[] downloadFile(String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            throw new IllegalStateException("OSS storage is not enabled");
        }

        OSS ossClient = new OSSClientBuilder().build(
                "https://" + ossProperties.getEndpoint(),
                ossProperties.getAccessKeyId(),
                ossProperties.getAccessKeySecret()
        );

        try {
            return ossClient.getObject(ossProperties.getBucketName(), path).getObjectContent().readAllBytes();
        } finally {
            ossClient.shutdown();
        }
    }
} 