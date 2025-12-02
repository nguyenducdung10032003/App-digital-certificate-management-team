package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.Tag;
import java.util.List;

@Dao
public interface TagDao {
    @Insert
    long insert(Tag tag);

    @Update
    void update(Tag tag);

    @Delete
    void delete(Tag tag);

    @Query("SELECT * FROM Tags WHERE tagId = :tagId")
    Tag getTagById(int tagId);

    @Query("SELECT * FROM Tags WHERE tagName = :tagName")
    Tag getTagByName(String tagName);

    @Query("SELECT * FROM Tags")
    List<Tag> getAllTags();

    @Query("SELECT t.* FROM Tags t " +
            "INNER JOIN CertificateTags ct ON t.tagId = ct.tagId " +
            "WHERE ct.certificateId = :certificateId")
    List<Tag> getTagsForCertificate(int certificateId);

    @Query("DELETE FROM Tags WHERE tagId = :tagId")
    void deleteTagById(int tagId);

    @Query("SELECT COUNT(*) FROM CertificateTags WHERE tagId = :tagId")
    int getTagUsageCount(int tagId);

    @Query("DELETE FROM Tags")
    void deleteAllTags();
}