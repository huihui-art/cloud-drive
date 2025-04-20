package com.cloudrive.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.vo.FileListVO;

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
} 