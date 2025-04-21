package com.cloudrive.service.impl;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.OSSObject;
import com.cloudrive.config.properties.OssProperties;
import com.cloudrive.service.StorageService;

/**
 * OSS存储服务实现类
 */
@Service
public class OssStorageServiceImpl implements StorageService {

    private static final String SLASH = "/";
    private static final String FILE_NOT_FOUND = "文件不存在";
    private static final String UPLOAD_FAILED = "文件上传失败";
    private static final String DOWNLOAD_FAILED = "文件下载失败";
    private static final String DELETE_FAILED = "文件删除失败";
    private static final String OSS_DISABLED = "OSS存储服务未启用";

    private final OssProperties ossProperties;
    private static final Logger logger = LoggerFactory.getLogger(OssStorageServiceImpl.class);

    @Autowired
    public OssStorageServiceImpl(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    @Override
    public String uploadFile(MultipartFile file, String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            logger.error("OSS storage is disabled");
            throw new IllegalStateException(OSS_DISABLED);
        }

        String fileName = generateUniqueFileName();
        String objectName = buildObjectName(path, fileName);
        
        OSS ossClient = null;
        try {
            ossClient = getOssClient();
            ossClient.putObject(ossProperties.getBucketName(), objectName, file.getInputStream());
            return objectName;
        } catch (Exception e) {
            logger.error("Failed to upload file to OSS: bucket={}, objectName={}, error={}", 
                ossProperties.getBucketName(), objectName, e.getMessage());
            throw new IOException(UPLOAD_FAILED, e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    @Override
    public byte[] downloadFile(String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            logger.error("OSS storage is disabled");
            throw new IllegalStateException(OSS_DISABLED);
        }

        OSS ossClient = null;
        try {
            ossClient = getOssClient();
            OSSObject ossObject = ossClient.getObject(ossProperties.getBucketName(), path);
            if (ossObject == null) {
                logger.error("File not found in OSS: bucket={}, path={}", ossProperties.getBucketName(), path);
                throw new IOException(FILE_NOT_FOUND);
            }
            return ossObject.getObjectContent().readAllBytes();
        } catch (Exception e) {
            logger.error("Failed to download file from OSS: bucket={}, path={}, error={}", 
                ossProperties.getBucketName(), path, e.getMessage());
            throw new IOException(DOWNLOAD_FAILED, e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    @Override
    public void deleteFile(String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            throw new IllegalStateException(OSS_DISABLED);
        }

        OSS ossClient = null;
        try {
            ossClient = getOssClient();
            ossClient.deleteObject(ossProperties.getBucketName(), path);
        } catch (Exception e) {
            throw new IOException(DELETE_FAILED, e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    private OSS getOssClient() {
        return new OSSClientBuilder().build(
            "https://" + ossProperties.getEndpoint(),
            ossProperties.getAccessKeyId(),
            ossProperties.getAccessKeySecret()
        );
    }

    private String generateUniqueFileName() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String buildObjectName(String path, String fileName) {
        return path.endsWith(SLASH) ? path + fileName : path + SLASH + fileName;
    }
} 