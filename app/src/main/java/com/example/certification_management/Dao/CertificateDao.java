package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.Certificate;

import java.util.Date;
import java.util.List;

@Dao
public interface CertificateDao {
    @Insert
    long insert(Certificate certificate);

    @Update
    void update(Certificate certificate);

    @Delete
    void delete(Certificate certificate);

    @Query("SELECT * FROM Certificates WHERE UserID = :userId AND IsArchived = 0")
    List<Certificate> getUserCertificates(int userId);

    @Query("SELECT * FROM Certificates WHERE CertificateID = :certificateId")
    Certificate getCertificateById(int certificateId);

    @Query("SELECT * FROM Certificates WHERE UserID = :userId AND ExpirationDate BETWEEN :startDate AND :endDate")
    List<Certificate> getExpiringCertificates(int userId, Date startDate, Date endDate);

    @Query("SELECT * FROM Certificates WHERE UserID = :userId AND IsArchived = 1")
    List<Certificate> getArchivedCertificates(int userId);

    @Query("UPDATE Certificates SET IsArchived = :isArchived WHERE CertificateID = :certificateId")
    void updateArchiveStatus(int certificateId, boolean isArchived);

    @Query("DELETE FROM Certificates")
    void deleteAllCertificates();

    @Query("SELECT * FROM certificates WHERE userId = :userId AND isArchived = 1 ORDER BY certificateId DESC")
    List<Certificate> getArchivedCertificatesByUser(int userId);

    @Query("SELECT * FROM certificates WHERE isArchived = 1")
    List<Certificate> getArchivedCertificates();

    @Query("SELECT * FROM Certificates WHERE userId = :userId AND expirationDate IS NOT NULL AND expirationDate < :currentDate AND isArchived = 0")
    List<Certificate> getExpiredCertificates(int userId, Date currentDate);
    @Query("SELECT * FROM certificates WHERE userId = :userId AND expirationDate IS NOT NULL AND expirationDate BETWEEN :startDate AND :endDate AND isArchived = 0")
    List<Certificate> getCertificatesExpiringBetween(int userId, Date startDate, Date endDate);

    // For ExportReportBottomSheet - Get all certificates
    @Query("SELECT * FROM Certificates ORDER BY CertificateID DESC")
    List<Certificate> getAllCertificates();

    // For ExportReportBottomSheet - Get active (non-expired) certificates
    @Query("SELECT * FROM Certificates WHERE ExpirationDate > :currentTime ORDER BY CertificateID DESC")
    List<Certificate> getActiveCertificates(long currentTime);
}