package com.pedro.habito.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder, id")
    fun observeActive(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder, id")
    suspend fun active(): List<Habit>

    @Query("SELECT * FROM habits ORDER BY sortOrder, id")
    suspend fun all(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun get(id: Long): Habit?

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observe(id: Long): Flow<Habit?>

    @Insert
    suspend fun insert(h: Habit): Long

    @Update
    suspend fun update(h: Habit)

    @Delete
    suspend fun delete(h: Habit)

    @Query("SELECT * FROM checkins")
    fun observeCheckins(): Flow<List<Checkin>>

    @Query("SELECT * FROM checkins")
    suspend fun checkins(): List<Checkin>

    @Query("SELECT * FROM checkins WHERE habitId = :habitId ORDER BY day")
    suspend fun checkinsFor(habitId: Long): List<Checkin>

    @Query("SELECT * FROM checkins WHERE habitId = :habitId AND day = :day")
    suspend fun checkin(habitId: Long, day: Long): Checkin?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckin(c: Checkin)

    @Query("DELETE FROM checkins WHERE habitId = :habitId AND day = :day")
    suspend fun deleteCheckin(habitId: Long, day: Long)

    @Query("DELETE FROM checkins WHERE habitId = :habitId")
    suspend fun deleteCheckinsFor(habitId: Long)

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementRow>>

    @Query("SELECT * FROM achievements")
    suspend fun achievements(): List<AchievementRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlock(a: AchievementRow): Long
}
