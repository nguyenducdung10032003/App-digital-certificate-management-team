package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "ExportHistories",
        foreignKeys = @ForeignKey(entity = User.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE))
public class ExportHistory {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "exportId")
    private int exportId;

    @ColumnInfo(name = "userId", index = true)
    private int userId;

    @ColumnInfo(name = "exportType")
    private String exportType;

    @ColumnInfo(name = "fileUrl")
    private String fileUrl;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    // Constructor rỗng
    public ExportHistory() {}

    // Constructor tiện ích
    public ExportHistory(int userId, String exportType, String fileUrl) {
        this.userId = userId;
        this.exportType = exportType;
        this.fileUrl = fileUrl;
        this.createdAt = new Date();
    }

    // Getters & Setters
    public int getExportId() {
        return exportId;
    }

    public void setExportId(int exportId) {
        this.exportId = exportId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getExportType() {
        return exportType;
    }

    public void setExportType(String exportType) {
        this.exportType = exportType;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}