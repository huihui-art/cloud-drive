package com.cloudrive.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储服务接口
 */
public interface StorageService {

    /**
     * 上传文件
     */
    String uploadFile(MultipartFile file, String path);

    /**
     * 删除文件
     */
    void deleteFile(String path);

    /**
     * 下载文件
     */
    byte[] downloadFile(String path);
}
