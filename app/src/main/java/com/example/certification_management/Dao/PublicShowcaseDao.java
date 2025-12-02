package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.PublicShowcase;
import java.util.List;

@Dao
public interface PublicShowcaseDao {
    @Insert
    long insert(PublicShowcase publicShowcase);

    @Update
    void update(PublicShowcase publicShowcase);

    @Delete
    void delete(PublicShowcase publicShowcase);

    @Query("SELECT * FROM PublicShowcases WHERE showcaseId = :showcaseId")
    PublicShowcase getShowcaseById(int showcaseId);

    @Query("SELECT * FROM PublicShowcases WHERE userId = :userId")
    List<PublicShowcase> getUserShowcases(int userId);

    @Query("SELECT * FROM PublicShowcases WHERE customSlug = :slug")
    PublicShowcase getShowcaseBySlug(String slug);

    @Query("UPDATE PublicShowcases SET isActive = :isActive WHERE showcaseId = :showcaseId")
    void updateShowcaseStatus(int showcaseId, boolean isActive);

    @Query("SELECT * FROM PublicShowcases WHERE isActive = 1")
    List<PublicShowcase> getActiveShowcases();

    @Query("DELETE FROM PublicShowcases")
    void deleteAllPublicShowcases();
}