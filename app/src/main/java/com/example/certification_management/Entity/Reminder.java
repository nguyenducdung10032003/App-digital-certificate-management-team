package com.example.certification_management.Entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.Date;

@Entity(tableName = "Reminders",
        foreignKeys = @ForeignKey(entity = Certificate.class,
                parentColumns = "certificateId",
                childColumns = "certificateId",
                onDelete = ForeignKey.CASCADE))
public class Reminder {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "reminderId")
    private int reminderId;

    @ColumnInfo(name = "certificateId", index = true)
    private int certificateId;

    @ColumnInfo(name = "reminderType")
    private String reminderType;

    @ColumnInfo(name = "reminderDate")
    private Date reminderDate;

    @ColumnInfo(name = "isSent")
    private boolean isSent;

    @ColumnInfo(name = "createdAt")
    private Date createdAt;

    // Constructor rỗng
    public Reminder() {}

    // Constructor tiện ích
    public Reminder(int certificateId, String reminderType, Date reminderDate) {
        this.certificateId = certificateId;
        this.reminderType = reminderType;
        this.reminderDate = reminderDate;
        this.isSent = false;
        this.createdAt = new Date();
    }

    // Getters & Setters
    public int getReminderId() {
        return reminderId;
    }

    public void setReminderId(int reminderId) {
        this.reminderId = reminderId;
    }

    public int getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }

    public String getReminderType() {
        return reminderType;
    }

    public void setReminderType(String reminderType) {
        this.reminderType = reminderType;
    }

    public Date getReminderDate() {
        return reminderDate;
    }

    public void setReminderDate(Date reminderDate) {
        this.reminderDate = reminderDate;
    }

    public boolean isSent() {
        return isSent;
    }

    public void setSent(boolean sent) {
        isSent = sent;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}