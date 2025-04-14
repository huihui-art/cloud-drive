package com.cloudrive.repository;

import com.cloudrive.model.entity.FileInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileInfoRepository extends JpaRepository<FileInfo, Long> {
    List<FileInfo> findByUserIdAndParentIdIsNullAndIsDeletedFalse(Long userId);
    List<FileInfo> findByUserIdAndParentIdAndIsDeletedFalse(Long userId, Long parentId);
    Optional<FileInfo> findByPathAndUserId(String path, Long userId);
    long countByParentIdAndIsDeletedFalse(Long parentId);
    boolean existsByParentIdAndFilenameAndIsDeletedFalse(Long parentId, String filename);
} 