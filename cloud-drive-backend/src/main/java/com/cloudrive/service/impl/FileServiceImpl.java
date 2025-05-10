package com.cloudrive.service.impl;

import com.cloudrive.common.constant.CommonConstants;
import com.cloudrive.common.enums.ErrorCode;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.common.util.ExceptionUtil;
import com.cloudrive.common.util.FileHashUtil;
import com.cloudrive.common.util.UserContext;
import com.cloudrive.mapper.FileMapper;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.FileListVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.service.FileService;
import com.cloudrive.service.StorageService;
import com.cloudrive.service.StorageServiceFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 文件服务实现类
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger logger = LoggerFactory.getLogger(FileServiceImpl.class);

    private final StorageServiceFactory storageServiceFactory;

    private final FileInfoRepository fileInfoRepository;

    private final FileMapper fileMapper;

    public FileServiceImpl(StorageServiceFactory storageServiceFactory, FileInfoRepository fileInfoRepository, FileMapper fileMapper) {
        this.storageServiceFactory = storageServiceFactory;
        this.fileInfoRepository = fileInfoRepository;
        this.fileMapper = fileMapper;
    }

    @Override
    @Transactional
    public String uploadFile(MultipartFile file, Long parentId) throws IOException {
        User currentUser = UserContext.getCurrentUser();
        
        // 1. 计算文件的SHA-256哈希值
        String sha256Hash = FileHashUtil.calculateSHA256(file);
        
        // 2. 检查是否存在相同哈希值的文件（秒传逻辑）
        if (sha256Hash != null && !sha256Hash.isEmpty()) {
            // 查找当前用户是否已经上传过相同哈希值的文件
            List<FileInfo> existingFiles = fileInfoRepository.findBySha256HashAndUserIdAndIsDeletedFalse(
                    sha256Hash, currentUser.getId());
            
            if (!existingFiles.isEmpty()) {
                // 找到了相同哈希值的文件，实现秒传
                FileInfo existingFile = existingFiles.get(0);
                logger.info("Fast upload: Found existing file with same SHA-256 hash: {}", sha256Hash);
                
                // 使用MapStruct创建一个新的文件记录，然后修改必要的字段
                FileInfo newFileInfo = fileMapper.toFileInfo(file, existingFile.getPath(), currentUser, parentId);
                // 使用已存在文件的文件大小和哈希值
                newFileInfo.setFileSize(existingFile.getFileSize());
                newFileInfo.setSha256Hash(sha256Hash);
                
                // 保存新的文件记录
                return fileInfoRepository.save(newFileInfo).getPath();
            }
        }
        
        // 3. 如果没有找到相同哈希值的文件，执行正常上传流程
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
        
        // 标记文件为已删除
        fileInfo.setIsDeleted(true);
        fileInfo.setUpdatedAt(LocalDateTime.now());
        fileInfoRepository.save(fileInfo);
        
        // 检查是否还有其他文件引用相同的文件路径
        String filePath = fileInfo.getPath();
        long referenceCount = fileInfoRepository.countByPathAndIsDeletedFalse(filePath);
        
        // 只有当没有其他文件引用该路径时，才真正删除物理文件
        if (referenceCount == 0) {
            logger.info("Physically deleting file at path: {}", filePath);
            StorageService storageService = storageServiceFactory.getStorageService();
            storageService.deleteFile(filePath);
        } else {
            logger.info("Skipping physical file deletion as {} other references exist for path: {}", 
                    referenceCount, filePath);
        }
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

    private byte[] retrieveFileContent(FileInfo fileInfo) {
        ExceptionUtil.throwIf(fileInfo.getIsFolder(), ErrorCode.CANNOT_DOWNLOAD_FOLDER);

        String filePath = fileInfo.getPath();
        StorageService storageService = storageServiceFactory.getStorageService();

        return storageService.downloadFile(filePath);
    }
} 