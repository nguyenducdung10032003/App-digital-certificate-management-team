package com.example.certification_management.Dao;

import androidx.room.*;

import com.example.certification_management.Entity.User;

import java.util.List;

@Dao
public interface UserDao {
    @Insert
    long insert(User user);

    @Update
    void update(User user);

    @Delete
    void delete(User user);

    @Query("SELECT * FROM Users WHERE userId = :userId")
    User getUserById(int userId);

    @Query("SELECT * FROM Users WHERE email = :email")
    User getUserByEmail(String email);

    @Query("SELECT * FROM Users WHERE isActive = 1")
    List<User> getActiveUsers();

    @Query("UPDATE Users SET isActive = :isActive WHERE userId = :userId")
    void updateUserStatus(int userId, boolean isActive);

    @Query("UPDATE Users SET twoFactorEnabled = :enabled WHERE userId = :userId")
    void updateTwoFactorStatus(int userId, boolean enabled);

    @Query("UPDATE Users SET profilePictureUrl = :profilePictureUrl WHERE userId = :userId")
    void updateProfilePicture(int userId, String profilePictureUrl);

    @Query("SELECT * FROM Users WHERE email = :email AND password = :password AND isActive = 1")
    User login(String email, String password);

    @Query("DELETE FROM Users")
    void deleteAllUsers();
}