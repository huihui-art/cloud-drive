package com.cloudrive.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.cloudrive.common.result.Result;
import com.cloudrive.model.dto.FileRenameDTO;
import com.cloudrive.model.vo.FileListVO;
import com.cloudrive.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文件管理
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    private FileService fileService;

    /**
     * 上传文件
     */
    @PostMapping
    @SaCheckLogin
    public Result<String> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "parentId", required = false) Long parentId) throws IOException {
        String filePath = fileService.uploadFile(file, parentId);
        return Result.success(filePath);
    }

    /**
     * 获取文件列表
     */
    @GetMapping
    @SaCheckLogin
    public Result<List<FileListVO>> listFiles(@RequestParam(value = "parentId", required = false) Long parentId) {
        List<FileListVO> fileListVOs = fileService.listFiles(parentId);
        return Result.success(fileListVOs);
    }

    /**
     * 搜索文件
     */
    @GetMapping("/search")
    @SaCheckLogin
    public Result<List<FileListVO>> searchFiles(@RequestParam String keyword) {
        List<FileListVO> files = fileService.searchFiles(keyword);
        return Result.success(files);
    }

    /**
     * 下载文件
     */
    @GetMapping("/{fileId}/content")
    @SaCheckLogin
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long fileId) throws IOException {
        byte[] content = fileService.downloadFile(fileId);
        
        // 设置响应头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename(fileService.getFilename(fileId), StandardCharsets.UTF_8)
                .build());
        headers.setContentLength(content.length);
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(content);
    }

    /**
     * 重命名文件
     */
    @PatchMapping("/{fileId}/name")
    @SaCheckLogin
    public Result<Void> renameFile(@PathVariable Long fileId, @RequestBody FileRenameDTO dto) {
        fileService.renameFile(fileId, dto.getNewFilename());
        return Result.success();
    }

    /**
     * 删除文件
     */
    @DeleteMapping("/{fileId}")
    @SaCheckLogin
    public Result<Void> deleteFile(@PathVariable Long fileId) throws IOException {
        fileService.deleteFile(fileId);
        return Result.success();
    }
} 