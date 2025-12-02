package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "Users")
public class User {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "userId")
    private int userId;

    @ColumnInfo(name = "email")
    private String email;

    @ColumnInfo(name = "fullName")
    private String fullName;

    @ColumnInfo(name = "password") // THÊM TRƯỜNG NÀY
    private String password;

    @ColumnInfo(name = "profilePictureUrl")
    private String profilePictureUrl;

    @ColumnInfo(name = "isActive")
    private boolean isActive;

    @ColumnInfo(name = "twoFactorEnabled")
    private boolean twoFactorEnabled;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    @ColumnInfo(name = "updatedAt")
    private Date updatedAt;

    // Constructor rỗng bắt buộc cho Room
    public User() {
    }

    // Constructor tiện ích
    public User(String email, String fullName, String password) {
        this.email = email;
        this.fullName = fullName;
        this.password = password;
        this.profilePictureUrl = "";
        this.isActive = true;
        this.twoFactorEnabled = false;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Constructor đầy đủ
    public User(String email, String fullName, String profilePictureUrl,
                boolean isActive, boolean twoFactorEnabled) {
        this.email = email;
        this.fullName = fullName;
        this.profilePictureUrl = profilePictureUrl;
        this.isActive = isActive;
        this.twoFactorEnabled = twoFactorEnabled;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Getters và Setters
    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPassword() {
        return password;
    } // THÊM

    public void setPassword(String password) {
        this.password = password;
    }

    public String getProfilePictureUrl() {
        return profilePictureUrl;
    }

    public void setProfilePictureUrl(String profilePictureUrl) {
        this.profilePictureUrl = profilePictureUrl;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public boolean isTwoFactorEnabled() {
        return twoFactorEnabled;
    }

    public void setTwoFactorEnabled(boolean twoFactorEnabled) {
        this.twoFactorEnabled = twoFactorEnabled;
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