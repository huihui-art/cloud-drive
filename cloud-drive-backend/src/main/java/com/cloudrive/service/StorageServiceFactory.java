package com.cloudrive.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.cloudrive.service.impl.OssStorageServiceImpl;

@Component
public class StorageServiceFactory {

    private final OssStorageServiceImpl ossStorageService;

    @Autowired
    public StorageServiceFactory(OssStorageServiceImpl ossStorageService) {
        this.ossStorageService = ossStorageService;
    }

    public StorageService getStorageService() {
        return ossStorageService;
    }
} 