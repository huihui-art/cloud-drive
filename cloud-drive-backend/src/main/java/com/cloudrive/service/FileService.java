package com.cloudrive.service;

import java.io.IOException;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.cloudrive.model.vo.FileListVO;

/**
 * 文件服务接口
 */
public interface FileService {
    /**
     * 上传文件
     */
    String uploadFile(MultipartFile file, Long parentId) throws IOException;

    /**
     * 下载文件
     */
    byte[] downloadFile(Long fileId) throws IOException;

    /**
     * 获取文件列表
     */
    List<FileListVO> listFiles(Long parentId);

    /**
     * 删除文件
     */
    void deleteFile(Long fileId) throws IOException;

    /**
     * 重命名文件
     */
    void renameFile(Long fileId, String newFilename);

    /**
     * 搜索文件
     */
    List<FileListVO> searchFiles(String keyword);

    /**
     * 获取文件名
     */
    String getFilename(Long fileId);

    /**
     * 获取文件内容
     * @param fileId 文件ID
     * @return 文件内容字节数组
     * @throws IOException 如果读取文件时发生错误
     */
    byte[] getFileContent(Long fileId) throws IOException;

} 