package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val idKey: String,
    val type: String,
    val label: String,
    val subtitle: String,
    val flagEmoji: String,
    val extra: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String? = null,
    val countryCode: String = "INT",
    val isVerified: Boolean = false,
    val isEnabled: Boolean = true,
    val sourceLabel: String = "Lista autorizada",
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val matchId: String,
    val title: String,
    val leagueName: String,
    val kickoffEpochMs: Long,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val priority: String = "INFO",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_matches")
data class CachedMatchEntity(
    @PrimaryKey val id: String,
    val leagueCode: String,
    val leagueName: String,
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val homeTeam: String,
    val homeShort: String,
    val homeLogo: String?,
    val homeScore: String?,
    val awayTeam: String,
    val awayShort: String,
    val awayLogo: String?,
    val awayScore: String?,
    val status: String,
    val statusDetail: String,
    val displayClock: String,
    val startTimeIso: String,
    val startTimeEpochMs: Long,
    val venue: String?,
    val broadcastsJoined: String,
    val dateKey: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE idKey = :idKey")
    suspend fun deleteByKey(idKey: String)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY isVerified DESC, name ASC")
    fun observeAll(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(channel: ChannelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("UPDATE channels SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE channels SET isVerified = :verified WHERE id = :id")
    suspend fun setVerified(id: Long, verified: Boolean)

    @Query("DELETE FROM channels WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM channels WHERE sourceLabel = :sourceLabel")
    suspend fun deleteBySource(sourceLabel: String)

    @Query("DELETE FROM channels")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY kickoffEpochMs ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ReminderEntity)

    @Query("DELETE FROM reminders WHERE matchId = :matchId")
    suspend fun deleteByMatchId(matchId: String)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AnnouncementEntity): Long

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insert(entry: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}

@Dao
interface CachedMatchDao {
    @Query("SELECT * FROM cached_matches ORDER BY startTimeEpochMs ASC")
    fun observeAll(): Flow<List<CachedMatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(matches: List<CachedMatchEntity>)

    @Query("DELETE FROM cached_matches WHERE dateKey = :dateKey")
    suspend fun clearDate(dateKey: String)

    @Query("DELETE FROM cached_matches")
    suspend fun clearAll()
}

@Database(
    entities = [
        FavoriteEntity::class,
        ChannelEntity::class,
        ReminderEntity::class,
        AnnouncementEntity::class,
        AuditLogEntity::class,
        CachedMatchEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class VexoraDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun channelDao(): ChannelDao
    abstract fun reminderDao(): ReminderDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun cachedMatchDao(): CachedMatchDao

    companion object {
        @Volatile
        private var INSTANCE: VexoraDatabase? = null

        fun getInstance(context: Context): VexoraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VexoraDatabase::class.java,
                    "vexora_futbol_pro.db",
                ).build().also { INSTANCE = it }
            }
    }
}
