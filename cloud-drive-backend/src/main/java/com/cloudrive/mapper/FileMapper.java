package com.cloudrive.mapper;

import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.FileListVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.web.multipart.MultipartFile;

@Mapper(componentModel = "spring")
public interface FileMapper {
    
    @Mapping(target = "id", source = "id")
    @Mapping(target = "filename", source = "filename")
    @Mapping(target = "originalFilename", source = "originalFilename")
    @Mapping(target = "path", source = "path")
    @Mapping(target = "fileSize", source = "fileSize")
    @Mapping(target = "fileType", source = "fileType")
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "isFolder", source = "isFolder")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    FileListVO toFileListVO(FileInfo fileInfo);

    /**
     * 从 MultipartFile 和用户信息创建 FileInfo
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "filename", source = "file.originalFilename")
    @Mapping(target = "originalFilename", source = "file.originalFilename")
    @Mapping(target = "path", source = "filePath")
    @Mapping(target = "fileSize", source = "file.size")
    @Mapping(target = "fileType", source = "file.contentType")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "isFolder", constant = "false")
    @Mapping(target = "isDeleted", constant = "false")
    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    @Mapping(target = "updatedAt", expression = "java(java.time.LocalDateTime.now())")
    @Mapping(target = "sha256Hash", expression = "java(com.cloudrive.common.util.FileHashUtil.calculateSHA256(file))")
    FileInfo toFileInfo(MultipartFile file, String filePath, User user, Long parentId);

} 