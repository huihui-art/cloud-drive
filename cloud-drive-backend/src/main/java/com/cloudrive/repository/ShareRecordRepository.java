package com.cloudrive.repository;

import com.cloudrive.model.entity.ShareRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShareRecordRepository extends JpaRepository<ShareRecord, Long> {
    Optional<ShareRecord> findByShareCode(String shareCode);

    @Modifying
    @Query("UPDATE ShareRecord s SET s.isExpired = true WHERE s.expireTime <= ?1 AND s.isExpired = false")
    void markExpiredRecords(LocalDateTime now);

    @Modifying
    @Query("UPDATE ShareRecord s SET s.visitCount = s.visitCount + 1 WHERE s.id = ?1")
    void incrementVisitCount(Long id);

    List<ShareRecord> findByExpireTimeBeforeAndIsExpiredFalse(LocalDateTime expireTime);

    List<ShareRecord> findByUserIdOrderByCreateTimeDesc(Long userId);
} 