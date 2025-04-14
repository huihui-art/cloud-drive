package com.cloudrive.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface StorageService {
    String uploadFile(MultipartFile file, String path) throws IOException;
    void deleteFile(String path) throws IOException;
    byte[] downloadFile(String path) throws IOException;
} 