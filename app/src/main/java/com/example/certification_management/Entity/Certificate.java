package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "Certificates",
        foreignKeys = @ForeignKey(entity = User.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE))
public class Certificate {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "certificateId")
    private int certificateId;

    @ColumnInfo(name = "userId", index = true)
    private int userId;

    @ColumnInfo(name = "certificateName")
    private String certificateName;

    @ColumnInfo(name = "issuingOrganization")
    private String issuingOrganization;

    @ColumnInfo(name = "credentialId")
    private String credentialId;

    @ColumnInfo(name = "issueDate")
    private Date issueDate;

    @ColumnInfo(name = "expirationDate")
    private Date expirationDate;

    @ColumnInfo(name = "fileUrl")
    private String fileUrl;

    @ColumnInfo(name = "isArchived")
    private boolean isArchived;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    @ColumnInfo(name = "updatedAt")
    private Date updatedAt;

    // Constructor rỗng (bắt buộc cho Room)
    public Certificate() {}

    // Constructor tiện ích (không bao gồm các trường tự động generate)
    public Certificate(int userId, String certificateName, String issuingOrganization,
                       String credentialId, Date issueDate, Date expirationDate,
                       String fileUrl) {
        this.userId = userId;
        this.certificateName = certificateName;
        this.issuingOrganization = issuingOrganization;
        this.credentialId = credentialId;
        this.issueDate = issueDate;
        this.expirationDate = expirationDate;
        this.fileUrl = fileUrl;
        this.isArchived = false;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Getters và Setters
    public int getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCertificateName() {
        return certificateName;
    }

    public void setCertificateName(String certificateName) {
        this.certificateName = certificateName;
    }

    public String getIssuingOrganization() {
        return issuingOrganization;
    }

    public void setIssuingOrganization(String issuingOrganization) {
        this.issuingOrganization = issuingOrganization;
    }

    public String getCredentialId() {
        return credentialId;
    }

    public void setCredentialId(String credentialId) {
        this.credentialId = credentialId;
    }

    public Date getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(Date issueDate) {
        this.issueDate = issueDate;
    }

    public Date getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(Date expirationDate) {
        this.expirationDate = expirationDate;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public boolean isArchived() {
        return isArchived;
    }

    public void setArchived(boolean archived) {
        isArchived = archived;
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

    public boolean isExpired() {
        if (expirationDate == null) {
            return false;
        }
        return expirationDate.before(new Date());
    }

    public boolean willExpireSoon(int daysThreshold) {
        if (expirationDate == null) {
            return false;
        }
        Date now = new Date();
        Date thresholdDate = new Date(now.getTime() + daysThreshold * 24L * 60 * 60 * 1000);
        return expirationDate.before(thresholdDate) && expirationDate.after(now);
    }
}