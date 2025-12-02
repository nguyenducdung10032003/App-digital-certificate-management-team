package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;

@Entity(tableName = "CertificateTags",
        primaryKeys = {"certificateId", "tagId"},
        foreignKeys = {
                @ForeignKey(entity = Certificate.class,
                        parentColumns = "certificateId",
                        childColumns = "certificateId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Tag.class,
                        parentColumns = "tagId",
                        childColumns = "tagId",
                        onDelete = ForeignKey.CASCADE)
        })
public class CertificateTag {
    @ColumnInfo(name = "certificateId", index = true)
    private int certificateId;

    @ColumnInfo(name = "tagId", index = true)
    private int tagId;

    // Constructor rỗng
    public CertificateTag() {}

    // Constructor với tham số
    public CertificateTag(int certificateId, int tagId) {
        this.certificateId = certificateId;
        this.tagId = tagId;
    }

    // Getters & Setters
    public int getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }

    public int getTagId() {
        return tagId;
    }

    public void setTagId(int tagId) {
        this.tagId = tagId;
    }
}