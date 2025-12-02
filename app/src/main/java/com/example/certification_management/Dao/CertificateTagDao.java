package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.CertificateTag;
import java.util.List;

@Dao
public interface CertificateTagDao {
    @Insert
    void insert(CertificateTag certificateTag);

    @Delete
    void delete(CertificateTag certificateTag);

    @Query("DELETE FROM CertificateTags WHERE certificateId = :certificateId AND tagId = :tagId")
    void deleteCertificateTag(int certificateId, int tagId);

    @Query("DELETE FROM CertificateTags WHERE certificateId = :certificateId")
    void deleteAllTagsForCertificate(int certificateId);

    @Query("SELECT * FROM CertificateTags WHERE certificateId = :certificateId")
    List<CertificateTag> getCertificateTags(int certificateId);

    @Query("SELECT * FROM CertificateTags WHERE tagId = :tagId")
    List<CertificateTag> getCertificatesForTag(int tagId);

    @Query("DELETE FROM CertificateTags WHERE tagId = :tagId")
    void deleteAllTagsForCertificateByTagId(int tagId);

    @Query("DELETE FROM CertificateTags")
    void deleteAllCertificateTags();
}