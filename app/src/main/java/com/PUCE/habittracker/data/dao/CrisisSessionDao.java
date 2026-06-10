package com.PUCE.habittracker.data.dao;

import androidx.room.*;
import com.PUCE.habittracker.data.entities.CrisisSession;

/**
 * DAO de sesiones de crisis.
 */
@Dao
public interface CrisisSessionDao {

    @Insert
    void insertSession(CrisisSession session);

    @Query("SELECT COUNT(*) FROM crisis_sessions WHERE user_id = :userId")
    int getTotalCrisisCount(int userId);
}