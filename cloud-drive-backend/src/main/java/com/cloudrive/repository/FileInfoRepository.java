package com.cloudrive.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cloudrive.model.entity.FileInfo;

@Repository
public interface FileInfoRepository extends JpaRepository<FileInfo, Long> {
    /**
     * 查询指定用户下根目录中未被删除的文件信息列表。
     */
    List<FileInfo> findByUserIdAndParentIdIsNullAndIsDeletedFalse(Long userId);
    /**
     * 查询指定用户下某个父目录中未被删除的文件信息列表。
     */
    List<FileInfo> findByUserIdAndParentIdAndIsDeletedFalse(Long userId, Long parentId);
    
    /**
     * 根据文件路径和用户ID查找文件信息。
     */
    Optional<FileInfo> findByPathAndUserId(String path, Long userId);
    
    /**
     * 统计指定父目录下未被删除的文件和文件夹数量。
     */
    long countByParentIdAndIsDeletedFalse(Long parentId);
    
    /**
     * 根据文件名模糊搜索文件
     */
    @Query("SELECT f FROM FileInfo f WHERE f.user.id = :userId AND f.filename LIKE %:keyword% AND f.isDeleted = false")
    List<FileInfo> searchByFilename(@Param("userId") Long userId, @Param("keyword") String keyword);
} 