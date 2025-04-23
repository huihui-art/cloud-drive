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
import com.cloudrive.common.constant.CommonConstants;
import com.cloudrive.common.enums.ErrorCode;
import com.cloudrive.common.util.ExceptionUtil;

/**
 * 基于阿里云OSS的存储服务实现
 */
@Service
public class OssStorageServiceImpl implements StorageService {

    private static final Logger logger = LoggerFactory.getLogger(OssStorageServiceImpl.class);

    private final OssProperties ossProperties;

    @Autowired
    public OssStorageServiceImpl(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    @Override
    public String uploadFile(MultipartFile file, String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            logger.error("OSS storage is disabled");
            ExceptionUtil.throwBizException(ErrorCode.OSS_DISABLED);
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
            ExceptionUtil.throwBizException(ErrorCode.OSS_UPLOAD_FAILED, e.getMessage());
            return null; // 不会执行到这里，为了编译通过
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
            ExceptionUtil.throwBizException(ErrorCode.OSS_DISABLED);
        }

        OSS ossClient = null;
        try {
            ossClient = getOssClient();
            OSSObject ossObject = ossClient.getObject(ossProperties.getBucketName(), path);
            if (ossObject == null) {
                logger.error("File not found in OSS: bucket={}, path={}", ossProperties.getBucketName(), path);
                ExceptionUtil.throwBizException(ErrorCode.FILE_NOT_FOUND);
                return null;
            }
            return ossObject.getObjectContent().readAllBytes();
        } catch (Exception e) {
            logger.error("Failed to download file from OSS: bucket={}, path={}, error={}", 
                ossProperties.getBucketName(), path, e.getMessage());
            ExceptionUtil.throwBizException(ErrorCode.OSS_DOWNLOAD_FAILED, e.getMessage());
            return null; // 不会执行到这里，为了编译通过
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    @Override
    public void deleteFile(String path) throws IOException {
        if (!ossProperties.getEnabled()) {
            ExceptionUtil.throwBizException(ErrorCode.OSS_DISABLED);
        }

        OSS ossClient = null;
        try {
            ossClient = getOssClient();
            ossClient.deleteObject(ossProperties.getBucketName(), path);
        } catch (Exception e) {
            ExceptionUtil.throwBizException(ErrorCode.OSS_DELETE_FAILED, e.getMessage());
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
        return path.endsWith(CommonConstants.File.SLASH) ? path + fileName : path + CommonConstants.File.SLASH + fileName;
    }
} 