package com.cloudrive.service.impl;

import com.cloudrive.service.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class LocalStorageServiceImpl implements StorageService {

    @Value("${file.upload-path}")
    private String uploadPath;

    @Override
    public String uploadFile(MultipartFile file, String path) throws IOException {
        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String filename = UUID.randomUUID().toString() + extension;

        // 创建目标路径
        Path targetPath = Paths.get(uploadPath, path, filename);
        Files.createDirectories(targetPath.getParent());

        // 保存文件
        Files.copy(file.getInputStream(), targetPath);

        return Paths.get(path, filename).toString();
    }

    @Override
    public void deleteFile(String path) throws IOException {
        Path filePath = Paths.get(uploadPath, path);
        Files.deleteIfExists(filePath);
    }

    @Override
    public byte[] downloadFile(String path) throws IOException {
        Path filePath = Paths.get(uploadPath, path);
        return Files.readAllBytes(filePath);
    }
} 