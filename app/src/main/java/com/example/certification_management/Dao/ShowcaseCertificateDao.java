package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.ShowcaseCertificate;
import java.util.List;

@Dao
public interface ShowcaseCertificateDao {
    @Insert
    void insert(ShowcaseCertificate showcaseCertificate);

    @Delete
    void delete(ShowcaseCertificate showcaseCertificate);

    @Query("DELETE FROM ShowcaseCertificates WHERE showcaseId = :showcaseId AND certificateId = :certificateId")
    void deleteShowcaseCertificate(int showcaseId, int certificateId);

    @Query("DELETE FROM ShowcaseCertificates WHERE showcaseId = :showcaseId")
    void deleteAllCertificatesFromShowcase(int showcaseId);

    @Query("SELECT * FROM ShowcaseCertificates WHERE showcaseId = :showcaseId")
    List<ShowcaseCertificate> getCertificatesForShowcase(int showcaseId);

    @Query("SELECT * FROM ShowcaseCertificates WHERE certificateId = :certificateId")
    List<ShowcaseCertificate> getShowcasesForCertificate(int certificateId);

    @Query("DELETE FROM ShowcaseCertificates")
    void deleteAllShowcaseCertificates();
}