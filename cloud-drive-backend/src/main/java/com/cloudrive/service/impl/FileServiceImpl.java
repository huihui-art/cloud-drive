package com.cloudrive.service.impl;

import java.io.IOException;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.mapper.FileMapper;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.FileListVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.FileService;
import com.cloudrive.service.StorageService;
import com.cloudrive.service.StorageServiceFactory;
import cn.dev33.satoken.stp.StpUtil;

/**
 * 文件服务实现类
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger logger = LoggerFactory.getLogger(FileServiceImpl.class);

    @Autowired
    private StorageServiceFactory storageServiceFactory;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileMapper fileMapper;

    private static final String FILE_NOT_FOUND = "文件不存在";
    private static final String NO_PERMISSION = "无权访问此文件";
    private static final String FOLDER_NOT_EMPTY = "文件夹不为空，无法删除";
    private static final String INVALID_FILENAME = "新文件名不能为空";

    @Override
    @Transactional
    public String uploadFile(MultipartFile file, Long parentId) throws IOException {
        User currentUser = getCurrentUser();
        StorageService storageService = storageServiceFactory.getStorageService();
        
        String path = "user_" + currentUser.getId();
        if (parentId != null) {
            FileInfo parent = fileInfoRepository.findById(parentId)
                    .orElseThrow(() -> new BusinessException(FILE_NOT_FOUND));
            path = parent.getPath();
        }
        
        String filePath = storageService.uploadFile(file, path);
        FileInfo fileInfo = fileMapper.toFileInfo(file, filePath, currentUser, parentId);
        
        return fileInfoRepository.save(fileInfo).getPath();
    }

    @Override
    public byte[] downloadFile(Long fileId) throws IOException {
        User currentUser = getCurrentUser();
        FileInfo fileInfo = getAndValidateFile(fileId, currentUser);
        return retrieveFileContent(fileInfo);
    }

    @Override
    public List<FileListVO> listFiles(Long parentId) {
        User currentUser = getCurrentUser();
        List<FileInfo> fileInfos = parentId == null 
            ? fileInfoRepository.findByUserIdAndParentIdIsNullAndIsDeletedFalse(currentUser.getId())
            : fileInfoRepository.findByUserIdAndParentIdAndIsDeletedFalse(currentUser.getId(), parentId);
        
        return fileInfos.stream()
                .map(fileMapper::toFileListVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteFile(Long fileId) throws IOException {
        User currentUser = getCurrentUser();
        FileInfo fileInfo = getAndValidateFile(fileId, currentUser);
        
        if (fileInfo.getIsFolder()) {
            validateFolderIsEmpty(fileId);
        }
        
        StorageService storageService = storageServiceFactory.getStorageService();
        storageService.deleteFile(fileInfo.getPath());
        
        fileInfo.setIsDeleted(true);
        fileInfo.setUpdatedAt(LocalDateTime.now());
        fileInfoRepository.save(fileInfo);
    }

    @Override
    @Transactional
    public void renameFile(Long fileId, String newFilename) {
        User currentUser = getCurrentUser();
        FileInfo fileInfo = getAndValidateFile(fileId, currentUser);
        
        if (newFilename == null || newFilename.trim().isEmpty()) {
            throw new BusinessException(INVALID_FILENAME);
        }
        
        fileInfo.setFilename(newFilename);
        fileInfo.setUpdatedAt(LocalDateTime.now());
        fileInfoRepository.save(fileInfo);
    }

    @Override
    public List<FileListVO> searchFiles(String keyword) {
        Long userId = StpUtil.getLoginIdAsLong();
        List<FileInfo> fileInfos = fileInfoRepository.searchByFilename(userId, keyword);
        
        return fileInfos.stream()
                .map(fileMapper::toFileListVO)
                .collect(Collectors.toList());
    }

    @Override
    public String getFilename(Long fileId) {
        return fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException(FILE_NOT_FOUND))
                .getFilename();
    }

    @Override
    public byte[] getFileContent(Long fileId) throws IOException {
        FileInfo fileInfo = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException("File not found"));
        return retrieveFileContent(fileInfo);
    }

    private User getCurrentUser() {
        Long userId = Long.valueOf(StpUtil.getLoginIdAsString());
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
    }

    private FileInfo getAndValidateFile(Long fileId, User currentUser) {
        FileInfo fileInfo = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException(FILE_NOT_FOUND));
        
        if (!fileInfo.getUser().getId().equals(currentUser.getId())) {
            throw new BusinessException(NO_PERMISSION);
        }
        
        return fileInfo;
    }

    private void validateFolderIsEmpty(Long folderId) {
        long childCount = fileInfoRepository.countByParentIdAndIsDeletedFalse(folderId);
        if (childCount > 0) {
            throw new BusinessException(FOLDER_NOT_EMPTY);
        }
    }

    private byte[] retrieveFileContent(FileInfo fileInfo) throws IOException {
        if (fileInfo.getIsFolder()) {
            throw new BusinessException("Cannot download folder");
        }

        String filePath = fileInfo.getPath();
        StorageService storageService = storageServiceFactory.getStorageService();
        
        try {
            return storageService.downloadFile(filePath);
        } catch (IOException e) {
            logger.error("Failed to download file: path={}, error={}", filePath, e.getMessage());
            throw new BusinessException("文件下载失败: " + e.getMessage());
        }
    }
} 