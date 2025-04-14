package com.cloudrive.service;

import com.cloudrive.config.properties.OssProperties;
import com.cloudrive.service.impl.LocalStorageServiceImpl;
import com.cloudrive.service.impl.OssStorageServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class StorageServiceFactory {

    private final OssProperties ossProperties;
    private final LocalStorageServiceImpl localStorageService;
    private final OssStorageServiceImpl ossStorageService;

    @Autowired
    public StorageServiceFactory(
            OssProperties ossProperties,
            LocalStorageServiceImpl localStorageService,
            OssStorageServiceImpl ossStorageService) {
        this.ossProperties = ossProperties;
        this.localStorageService = localStorageService;
        this.ossStorageService = ossStorageService;
    }

    public StorageService getStorageService() {
        return ossProperties.getEnabled() ? ossStorageService : localStorageService;
    }
} 