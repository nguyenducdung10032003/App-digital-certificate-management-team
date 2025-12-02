package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "PublicShowcases",
        foreignKeys = @ForeignKey(entity = User.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE))
public class PublicShowcase {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "showcaseId")
    private int showcaseId;

    @ColumnInfo(name = "userId", index = true)
    private int userId;

    @ColumnInfo(name = "showcaseName")
    private String showcaseName;

    @ColumnInfo(name = "customSlug")
    private String customSlug;

    @ColumnInfo(name = "isActive")
    private boolean isActive;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    @ColumnInfo(name = "updatedAt")
    private Date updatedAt;

    // Constructor rỗng
    public PublicShowcase() {}

    // Constructor tiện ích
    public PublicShowcase(int userId, String showcaseName, String customSlug) {
        this.userId = userId;
        this.showcaseName = showcaseName;
        this.customSlug = customSlug;
        this.isActive = true;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Getters & Setters
    public int getShowcaseId() {
        return showcaseId;
    }

    public void setShowcaseId(int showcaseId) {
        this.showcaseId = showcaseId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getShowcaseName() {
        return showcaseName;
    }

    public void setShowcaseName(String showcaseName) {
        this.showcaseName = showcaseName;
    }

    public String getCustomSlug() {
        return customSlug;
    }

    public void setCustomSlug(String customSlug) {
        this.customSlug = customSlug;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}