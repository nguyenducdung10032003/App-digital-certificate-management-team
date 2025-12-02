package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "Tags")
public class Tag {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "tagId")
    private int tagId;

    @ColumnInfo(name = "tagName")
    private String tagName;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    // Constructor rỗng bắt buộc cho Room
    public Tag() {}

    // Constructor tiện ích
    public Tag(String tagName) {
        this.tagName = tagName;
        this.createdAt = new Date();
    }

    // Getters & Setters
    public int getTagId() {
        return tagId;
    }

    public void setTagId(int tagId) {
        this.tagId = tagId;
    }

    public String getTagName() {
        return tagName;
    }

    public void setTagName(String tagName) {
        this.tagName = tagName;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}