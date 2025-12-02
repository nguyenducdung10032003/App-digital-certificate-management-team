package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.ExportHistory;

import java.util.Date;
import java.util.List;

@Dao
public interface ExportHistoryDao {
    @Insert
    long insert(ExportHistory exportHistory);

    @Query("SELECT * FROM ExportHistories WHERE exportId = :exportId")
    ExportHistory getExportHistoryById(int exportId);

    @Query("SELECT * FROM ExportHistories WHERE userId = :userId ORDER BY createdAt DESC")
    List<ExportHistory> getUserExportHistory(int userId);

    @Query("SELECT * FROM ExportHistories WHERE exportType = :exportType AND userId = :userId")
    List<ExportHistory> getExportHistoryByType(int userId, String exportType);

    @Query("DELETE FROM ExportHistories WHERE createdAt < :date")
    void deleteOldExports(Date date);

    @Query("DELETE FROM ExportHistories")
    void deleteAllExportHistories();
}