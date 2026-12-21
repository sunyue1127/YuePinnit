package com.sunyue.pinnit.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pin_rules")
data class PinRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val targetPackage: String? = null, // null 或空表示监听所有应用
    val isEnabled: Boolean = true,
    val isRegex: Boolean = false
)

@Entity(tableName = "pinned_notifications")
data class PinnedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sourcePackage: String,
    val title: String,
    val content: String,
    val matchedKeyword: String,
    val isPinned: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PinRuleDao {
    @Query("SELECT * FROM pin_rules ORDER BY id DESC")
    fun observeAll(): Flow<List<PinRuleEntity>>

    @Query("SELECT * FROM pin_rules WHERE isEnabled = 1")
    suspend fun getEnabledRules(): List<PinRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: PinRuleEntity): Long

    @Update
    suspend fun update(rule: PinRuleEntity)

    @Delete
    suspend fun delete(rule: PinRuleEntity)
}

@Dao
interface PinnedNotificationDao {
    @Query("SELECT * FROM pinned_notifications ORDER BY isPinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<PinnedNotificationEntity>>

    @Query("SELECT * FROM pinned_notifications WHERE isPinned = 1")
    suspend fun getPinned(): List<PinnedNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PinnedNotificationEntity): Long

    @Query("UPDATE pinned_notifications SET isPinned = :pinned WHERE id = :id")
    suspend fun updatePinned(id: Int, pinned: Boolean)

    @Delete
    suspend fun delete(item: PinnedNotificationEntity)
}

@Database(
    entities = [PinRuleEntity::class, PinnedNotificationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pinRuleDao(): PinRuleDao
    abstract fun pinnedNotificationDao(): PinnedNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yue_pinnit.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
