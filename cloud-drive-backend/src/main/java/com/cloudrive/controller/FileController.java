package com.cloudrive.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.common.result.Result;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.FileListVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.StorageService;
import com.cloudrive.service.StorageServiceFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/file")
public class FileController {

    @Autowired
    private StorageServiceFactory storageServiceFactory;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/upload")
    @SaCheckLogin
    public Result<String> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "parentId", required = false) Long parentId) throws IOException {

        try {
            // 获取当前登录用户
            User currentUser = getCurrentUser();
            
            // 获取存储服务
            StorageService storageService = storageServiceFactory.getStorageService();
            
            // 生成文件路径
            String path = "user_" + currentUser.getId();
            if (parentId != null) {
                FileInfo parent = fileInfoRepository.findById(parentId)
                        .orElseThrow(() -> new RuntimeException("Parent folder not found"));
                path = parent.getPath();
            }
            
            // 上传文件
            String filePath = storageService.uploadFile(file, path);
            
            // 保存文件信息
            FileInfo fileInfo = new FileInfo();
            fileInfo.setFilename(file.getOriginalFilename());
            fileInfo.setOriginalFilename(file.getOriginalFilename());
            fileInfo.setPath(filePath);
            fileInfo.setFileSize(file.getSize());
            fileInfo.setFileType(file.getContentType());
            fileInfo.setUser(currentUser);
            fileInfo.setParentId(parentId);
            fileInfo.setIsFolder(false);
            fileInfo.setIsDeleted(false);
            fileInfo.setCreatedAt(LocalDateTime.now());
            fileInfo.setUpdatedAt(LocalDateTime.now());
            
            fileInfo = fileInfoRepository.save(fileInfo);
            
            return Result.success(filePath);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/download")
    @SaCheckLogin
    public ResponseEntity<byte[]> downloadFile(@RequestParam("path") String path) throws IOException {
        try {
            // 获取当前登录用户
            User currentUser = getCurrentUser();
            
            // 验证文件权限
            FileInfo fileInfo = fileInfoRepository.findByPathAndUserId(path, currentUser.getId())
                    .orElseThrow(() -> new BusinessException("文件不存在或无权访问"));
            
            // 获取存储服务
            StorageService storageService = storageServiceFactory.getStorageService();
            
            // 下载文件
            byte[] content = storageService.downloadFile(path);
            
            // 设置响应头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDisposition(ContentDisposition.builder("attachment")
                    .filename(fileInfo.getOriginalFilename(), StandardCharsets.UTF_8)
                    .build());
            headers.setContentLength(content.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(content);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/list")
    @SaCheckLogin
    public Result<List<FileListVO>> listFiles(@RequestParam(value = "parentId", required = false) Long parentId) {
        // 获取当前登录用户
        User currentUser = getCurrentUser();
        
        // 查询文件列表
        List<FileInfo> fileInfos;
        if (parentId == null) {
            // 查询根目录文件
            fileInfos = fileInfoRepository.findByUserIdAndParentIdIsNullAndIsDeletedFalse(currentUser.getId());
        } else {
            // 查询指定目录下的文件
            fileInfos = fileInfoRepository.findByUserIdAndParentIdAndIsDeletedFalse(currentUser.getId(), parentId);
        }
        
        // 转换为VO
        List<FileListVO> fileListVOs = fileInfos.stream().map(fileInfo -> {
            FileListVO vo = new FileListVO();
            vo.setId(fileInfo.getId());
            vo.setFilename(fileInfo.getFilename());
            vo.setOriginalFilename(fileInfo.getOriginalFilename());
            vo.setPath(fileInfo.getPath());
            vo.setFileSize(fileInfo.getFileSize());
            vo.setFileType(fileInfo.getFileType());
            vo.setParentId(fileInfo.getParentId());
            vo.setIsFolder(fileInfo.getIsFolder());
            vo.setCreatedAt(fileInfo.getCreatedAt());
            vo.setUpdatedAt(fileInfo.getUpdatedAt());
            return vo;
        }).collect(Collectors.toList());
        
        return Result.success(fileListVOs);
    }

    @DeleteMapping("/delete")
    @SaCheckLogin
    public Result<Void> deleteFile(@RequestParam("fileId") Long fileId) throws IOException {
        try {
            // 获取当前登录用户
            User currentUser = getCurrentUser();
            
            // 获取文件信息
            FileInfo fileInfo = fileInfoRepository.findById(fileId)
                    .orElseThrow(() -> new BusinessException("文件不存在"));
            
            // 验证文件权限
            if (!fileInfo.getUser().getId().equals(currentUser.getId())) {
                throw new BusinessException("无权删除此文件");
            }
            
            // 如果是文件夹，检查是否为空
            if (fileInfo.getIsFolder()) {
                long childCount = fileInfoRepository.countByParentIdAndIsDeletedFalse(fileId);
                if (childCount > 0) {
                    throw new BusinessException("文件夹不为空，无法删除");
                }
            }
            
            // 从存储服务中删除实际文件
            StorageService storageService = storageServiceFactory.getStorageService();
            storageService.deleteFile(fileInfo.getPath());
            
            // 更新数据库中的文件状态为已删除
            fileInfo.setIsDeleted(true);
            fileInfo.setUpdatedAt(LocalDateTime.now());
            fileInfoRepository.save(fileInfo);
            
            return Result.success();
        } catch (Exception e) {
            throw e;
        }
    }

    @PutMapping("/rename")
    @SaCheckLogin
    public Result<Void> renameFile(
            @RequestParam("fileId") Long fileId,
            @RequestParam("newFilename") String newFilename) {
        try {
            // 获取当前登录用户
            User currentUser = getCurrentUser();
            
            // 获取文件信息
            FileInfo fileInfo = fileInfoRepository.findById(fileId)
                    .orElseThrow(() -> new BusinessException("文件不存在"));
            
            // 验证文件权限
            if (!fileInfo.getUser().getId().equals(currentUser.getId())) {
                throw new BusinessException("无权重命名此文件");
            }
            
            // 验证新文件名
            if (newFilename == null || newFilename.trim().isEmpty()) {
                throw new BusinessException("新文件名不能为空");
            }
            
            // 更新文件名
            fileInfo.setFilename(newFilename);
            fileInfo.setUpdatedAt(LocalDateTime.now());
            fileInfoRepository.save(fileInfo);
            
            return Result.success();
        } catch (Exception e) {
            throw e;
        }
    }

    private User getCurrentUser() {
        // 获取当前登录用户的ID
        Long userId = Long.parseLong(StpUtil.getLoginIdAsString());
        // 从数据库获取用户信息
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
} 