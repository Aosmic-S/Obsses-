package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.AppRuleEntity
import com.example.data.model.BlockedChannelEntity
import com.example.data.model.BlockedDomainEntity
import com.example.data.model.DailyEntryEntity
import com.example.data.model.FocusSessionEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.StreakFreezeEntity
import com.example.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dateKey = :dateKey ORDER BY sortOrder ASC, id ASC")
    fun observeTasksForDate(dateKey: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dateKey = :dateKey ORDER BY sortOrder ASC, id ASC")
    suspend fun getTasksForDate(dateKey: String): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY dateKey DESC, sortOrder ASC, id ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dateKey DESC, sortOrder ASC, id ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE dateKey BETWEEN :startDate AND :endDate ORDER BY dateKey ASC, sortOrder ASC")
    suspend fun getTasksInRange(startDate: String, endDate: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE repeatRule != 'NONE' AND dateKey < :todayKey ORDER BY dateKey DESC")
    suspend fun getRepeatingTemplatesBefore(todayKey: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Update
    suspend fun updateAll(tasks: List<TaskEntity>)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface DailyEntryDao {
    @Query("SELECT * FROM daily_entries ORDER BY dateKey DESC")
    fun observeAllEntries(): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries ORDER BY dateKey DESC")
    suspend fun getAllEntries(): List<DailyEntryEntity>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    fun observeEntry(dateKey: String): Flow<DailyEntryEntity?>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getEntry(dateKey: String): DailyEntryEntity?

    @Query("SELECT * FROM daily_entries WHERE year = :year ORDER BY dateKey ASC")
    fun observeEntriesForYear(year: Int): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE dateKey BETWEEN :startDate AND :endDate ORDER BY dateKey ASC")
    suspend fun getEntriesInRange(startDate: String, endDate: String): List<DailyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<DailyEntryEntity>)

    @Query("DELETE FROM daily_entries")
    suspend fun clearAll()
}

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules ORDER BY appLabel ASC")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules ORDER BY appLabel ASC")
    suspend fun getAllRules(): List<AppRuleEntity>

    @Query("SELECT * FROM app_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getRule(pkg: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AppRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<AppRuleEntity>)

    @Query("DELETE FROM app_rules")
    suspend fun clearAll()
}

@Dao
interface BlockedDomainDao {
    @Query("SELECT * FROM blocked_domains ORDER BY domain ASC")
    fun observeAll(): Flow<List<BlockedDomainEntity>>

    @Query("SELECT * FROM blocked_domains WHERE enabled = 1")
    suspend fun getEnabledDomains(): List<BlockedDomainEntity>

    @Query("SELECT * FROM blocked_domains")
    suspend fun getAll(): List<BlockedDomainEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BlockedDomainEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BlockedDomainEntity>)

    @Delete
    suspend fun delete(item: BlockedDomainEntity)

    @Query("DELETE FROM blocked_domains")
    suspend fun clearAll()
}

@Dao
interface BlockedChannelDao {
    @Query("SELECT * FROM blocked_channels ORDER BY channelName ASC")
    fun observeAll(): Flow<List<BlockedChannelEntity>>

    @Query("SELECT * FROM blocked_channels WHERE enabled = 1")
    suspend fun getEnabledChannels(): List<BlockedChannelEntity>

    @Query("SELECT * FROM blocked_channels")
    suspend fun getAll(): List<BlockedChannelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BlockedChannelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BlockedChannelEntity>)

    @Delete
    suspend fun delete(item: BlockedChannelEntity)

    @Query("DELETE FROM blocked_channels")
    suspend fun clearAll()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY startMinutes ASC")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE enabled = 1")
    suspend fun getEnabledSchedules(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules")
    suspend fun getAll(): List<ScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: ScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ScheduleEntity>)

    @Update
    suspend fun update(schedule: ScheduleEntity)

    @Delete
    suspend fun delete(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTimeMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE dateKey BETWEEN :startDate AND :endDate")
    suspend fun getSessionsInRange(startDate: String, endDate: String): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(completedMinutes), 0) FROM focus_sessions WHERE dateKey = :dateKey")
    suspend fun getCompletedMinutesForDate(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface StreakFreezeDao {
    @Query("SELECT * FROM streak_freezes ORDER BY weekKey DESC")
    fun observeAll(): Flow<List<StreakFreezeEntity>>

    @Query("SELECT * FROM streak_freezes")
    suspend fun getAll(): List<StreakFreezeEntity>

    @Query("SELECT * FROM streak_freezes WHERE weekKey = :weekKey LIMIT 1")
    suspend fun getForWeek(weekKey: String): StreakFreezeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(freeze: StreakFreezeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StreakFreezeEntity>)

    @Query("DELETE FROM streak_freezes")
    suspend fun clearAll()
}

@Database(
    entities = [
        TaskEntity::class,
        DailyEntryEntity::class,
        AppRuleEntity::class,
        BlockedDomainEntity::class,
        BlockedChannelEntity::class,
        ScheduleEntity::class,
        FocusSessionEntity::class,
        StreakFreezeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ObsessDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun dailyEntryDao(): DailyEntryDao
    abstract fun appRuleDao(): AppRuleDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun blockedChannelDao(): BlockedChannelDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun streakFreezeDao(): StreakFreezeDao

    companion object {
        @Volatile
        private var INSTANCE: ObsessDatabase? = null

        fun getInstance(context: Context): ObsessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObsessDatabase::class.java,
                    "obsess_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
