package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;

@Entity(tableName = "ShowcaseCertificates",
        primaryKeys = {"showcaseId", "certificateId"},
        foreignKeys = {
                @ForeignKey(entity = PublicShowcase.class,
                        parentColumns = "showcaseId",
                        childColumns = "showcaseId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Certificate.class,
                        parentColumns = "certificateId",
                        childColumns = "certificateId",
                        onDelete = ForeignKey.CASCADE)
        })
public class ShowcaseCertificate {
    @ColumnInfo(name = "showcaseId", index = true)
    private int showcaseId;

    @ColumnInfo(name = "certificateId", index = true)
    private int certificateId;

    // Constructor rỗng
    public ShowcaseCertificate() {}

    // Constructor với tham số
    public ShowcaseCertificate(int showcaseId, int certificateId) {
        this.showcaseId = showcaseId;
        this.certificateId = certificateId;
    }

    // Getters & Setters
    public int getShowcaseId() {
        return showcaseId;
    }

    public void setShowcaseId(int showcaseId) {
        this.showcaseId = showcaseId;
    }

    public int getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }
}