package com.example.certification_management.Dao;

import androidx.room.*;
import com.example.certification_management.Entity.Reminder;

import java.util.Date;
import java.util.List;

@Dao
public interface ReminderDao {
    @Insert
    long insert(Reminder reminder);

    @Update
    void update(Reminder reminder);

    @Delete
    void delete(Reminder reminder);

    @Query("SELECT * FROM Reminders WHERE reminderId = :reminderId")
    Reminder getReminderById(int reminderId);

    @Query("SELECT * FROM Reminders WHERE certificateId = :certificateId")
    List<Reminder> getRemindersForCertificate(int certificateId);

    @Query("SELECT * FROM Reminders WHERE isSent = 0 AND reminderDate <= :currentDate")
    List<Reminder> getPendingReminders(Date currentDate);

    @Query("UPDATE Reminders SET isSent = 1 WHERE reminderId = :reminderId")
    void markAsSent(int reminderId);

    @Query("DELETE FROM Reminders WHERE certificateId = :certificateId")
    void deleteRemindersForCertificate(int certificateId);

    @Query("DELETE FROM Reminders")
    void deleteAllReminders();
}