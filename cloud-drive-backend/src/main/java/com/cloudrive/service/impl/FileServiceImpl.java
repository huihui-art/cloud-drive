package com.cloudrive.service.impl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.cloudrive.common.constant.CommonConstants;
import com.cloudrive.common.enums.ErrorCode;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.common.util.ExceptionUtil;
import com.cloudrive.common.util.UserContext;
import com.cloudrive.mapper.FileMapper;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.FileListVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.service.FileService;
import com.cloudrive.service.StorageService;
import com.cloudrive.service.StorageServiceFactory;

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
    private FileMapper fileMapper;

    @Override
    @Transactional
    public String uploadFile(MultipartFile file, Long parentId) throws IOException {
        User currentUser = UserContext.getCurrentUser();
        StorageService storageService = storageServiceFactory.getStorageService();
        String path = CommonConstants.File.FILE_PATH_PREFIX + currentUser.getId();
        if (parentId != null) {
            FileInfo parent = fileInfoRepository.findById(parentId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
            path = parent.getPath();
        }
        
        String filePath = storageService.uploadFile(file, path);
        FileInfo fileInfo = fileMapper.toFileInfo(file, filePath, currentUser, parentId);
        
        return fileInfoRepository.save(fileInfo).getPath();
    }

    @Override
    public byte[] downloadFile(Long fileId) throws IOException {
        User currentUser = UserContext.getCurrentUser();
        FileInfo fileInfo = getAndValidateFile(fileId, currentUser);
        return retrieveFileContent(fileInfo);
    }

    @Override
    public List<FileListVO> listFiles(Long parentId) {
        User currentUser = UserContext.getCurrentUser();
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
        User currentUser = UserContext.getCurrentUser();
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
        User currentUser = UserContext.getCurrentUser();
        FileInfo fileInfo = getAndValidateFile(fileId, currentUser);
        
        ExceptionUtil.throwIf(
            newFilename == null || newFilename.trim().isEmpty(),
            ErrorCode.INVALID_FILENAME
        );
        
        fileInfo.setFilename(newFilename);
        fileInfo.setUpdatedAt(LocalDateTime.now());
        fileInfoRepository.save(fileInfo);
    }

    @Override
    public List<FileListVO> searchFiles(String keyword) {
        Long userId = UserContext.getCurrentUserId();
        List<FileInfo> fileInfos = fileInfoRepository.searchByFilename(userId, keyword);
        
        return fileInfos.stream()
                .map(fileMapper::toFileListVO)
                .collect(Collectors.toList());
    }

    @Override
    public String getFilename(Long fileId) {
        return fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND))
                .getFilename();
    }

    @Override
    public byte[] getFileContent(Long fileId) throws IOException {
        FileInfo fileInfo = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
        return retrieveFileContent(fileInfo);
    }

    private FileInfo getAndValidateFile(Long fileId, User currentUser) {
        FileInfo fileInfo = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
        
        ExceptionUtil.throwIf(
            !fileInfo.getUser().getId().equals(currentUser.getId()),
            ErrorCode.NO_PERMISSION
        );
        
        ExceptionUtil.throwIf(
            fileInfo.getIsDeleted(),
            ErrorCode.FILE_NOT_FOUND
        );
        
        return fileInfo;
    }

    private void validateFolderIsEmpty(Long folderId) {
        long childCount = fileInfoRepository.countByParentIdAndIsDeletedFalse(folderId);
        ExceptionUtil.throwIf(childCount > 0, ErrorCode.FOLDER_NOT_EMPTY);
    }

    private byte[] retrieveFileContent(FileInfo fileInfo) throws IOException {
        ExceptionUtil.throwIf(fileInfo.getIsFolder(), ErrorCode.CANNOT_DOWNLOAD_FOLDER);

        String filePath = fileInfo.getPath();
        StorageService storageService = storageServiceFactory.getStorageService();
        
        try {
            return storageService.downloadFile(filePath);
        } catch (IOException e) {
            logger.error("Failed to download file: path={}, error={}", filePath, e.getMessage());
            ExceptionUtil.throwBizException(ErrorCode.FILE_DOWNLOAD_FAILED, e.getMessage());
            return null; // 不会执行到这里，仅为了编译通过
        }
    }
} 