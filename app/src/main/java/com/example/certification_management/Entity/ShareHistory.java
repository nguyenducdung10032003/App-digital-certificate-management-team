package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "ShareHistories",
        foreignKeys = @ForeignKey(entity = Certificate.class,
                parentColumns = "certificateId",
                childColumns = "certificateId",
                onDelete = ForeignKey.CASCADE))
public class ShareHistory {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "shareId")
    private int shareId;

    @ColumnInfo(name = "certificateId", index = true)
    private int certificateId;

    @ColumnInfo(name = "recipientEmail")
    private String recipientEmail;

    @ColumnInfo(name = "shareUrl")
    private String shareUrl;

    @ColumnInfo(name = "expirationDate")
    private Date expirationDate;

    @ColumnInfo(name = "isActive")
    private boolean isActive;

    @ColumnInfo(name = "accessCount")
    private int accessCount;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    @ColumnInfo(name = "accessedAt")
    private Date accessedAt;

    // Constructor rỗng
    public ShareHistory() {}

    // Constructor tiện ích
    public ShareHistory(int certificateId, String recipientEmail, String shareUrl, Date expirationDate) {
        this.certificateId = certificateId;
        this.recipientEmail = recipientEmail;
        this.shareUrl = shareUrl;
        this.expirationDate = expirationDate;
        this.isActive = true;
        this.accessCount = 0;
        this.createdAt = new Date();
        this.accessedAt = null;
    }

    // Getters and Setters
    public int getShareId() {
        return shareId;
    }

    public void setShareId(int shareId) {
        this.shareId = shareId;
    }

    public int getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public void setRecipientEmail(String recipientEmail) {
        this.recipientEmail = recipientEmail;
    }

    public String getShareUrl() {
        return shareUrl;
    }

    public void setShareUrl(String shareUrl) {
        this.shareUrl = shareUrl;
    }

    public Date getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(Date expirationDate) {
        this.expirationDate = expirationDate;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public int getAccessCount() {
        return accessCount;
    }

    public void setAccessCount(int accessCount) {
        this.accessCount = accessCount;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getAccessedAt() {
        return accessedAt;
    }

    public void setAccessedAt(Date accessedAt) {
        this.accessedAt = accessedAt;
    }
}