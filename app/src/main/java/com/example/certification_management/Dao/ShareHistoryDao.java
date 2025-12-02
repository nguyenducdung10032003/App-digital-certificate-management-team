package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.ShareHistory;

import java.util.Date;
import java.util.List;

@Dao
public interface ShareHistoryDao {
    @Insert
    long insert(ShareHistory shareHistory);

    @Update
    void update(ShareHistory shareHistory);

    @Delete
    void delete(ShareHistory shareHistory);

    @Query("SELECT * FROM ShareHistories WHERE shareId = :shareId")
    ShareHistory getShareHistoryById(int shareId);

    @Query("SELECT * FROM ShareHistories WHERE certificateId = :certificateId")
    List<ShareHistory> getShareHistoriesForCertificate(int certificateId);

    @Query("SELECT * FROM ShareHistories WHERE recipientEmail = :email")
    List<ShareHistory> getShareHistoriesByRecipient(String email);

    @Query("UPDATE ShareHistories SET accessCount = accessCount + 1, accessedAt = :accessTime WHERE shareId = :shareId")
    void incrementAccessCount(int shareId, Date accessTime);

    @Query("UPDATE ShareHistories SET isActive = :isActive WHERE shareId = :shareId")
    void updateShareStatus(int shareId, boolean isActive);

    @Query("SELECT * FROM ShareHistories WHERE isActive = 1 AND expirationDate < :currentDate")
    List<ShareHistory> getExpiredActiveShares(Date currentDate);

    @Query("DELETE FROM ShareHistories")
    void deleteAllShareHistories();

    @Query("SELECT * FROM ShareHistories WHERE certificateId = :certificateId ORDER BY createdAt DESC")
    List<ShareHistory> getShareHistoryByCertificateId(int certificateId);

    @Query("SELECT sh.* FROM ShareHistories sh " +
            "INNER JOIN Certificates c ON sh.certificateId = c.certificateId " +
            "WHERE c.userId = :userId ORDER BY sh.createdAt DESC")
    List<ShareHistory> getShareHistoryByUserId(int userId);

    @Query("UPDATE ShareHistories SET isActive = 0 WHERE shareId = :shareId")
    void revokeShareAccess(int shareId);

    @Query("UPDATE ShareHistories SET accessCount = accessCount + 1, accessedAt = :accessDate WHERE shareId = :shareId")
    void recordAccess(int shareId, Date accessDate);

    @Query("SELECT * FROM ShareHistories WHERE shareUrl = :shareUrl AND isActive = 1")
    ShareHistory getActiveShareByUrl(String shareUrl);
}