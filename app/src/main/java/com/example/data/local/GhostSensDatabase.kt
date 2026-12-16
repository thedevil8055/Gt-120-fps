package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface GhostSensDao {
    @Query("SELECT * FROM sensitivity_profiles ORDER BY isActive DESC, createdAt DESC")
    fun observeAllProfiles(): Flow<List<SensitivityEntity>>

    @Query("SELECT * FROM sensitivity_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<SensitivityEntity?>

    @Query("SELECT * FROM sensitivity_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProfileOnce(): SensitivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(entity: SensitivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(entities: List<SensitivityEntity>)

    @Query("UPDATE sensitivity_profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE sensitivity_profiles SET isActive = 1 WHERE id = :profileId")
    suspend fun markActive(profileId: Long)

    @Transaction
    suspend fun setActiveProfile(profileId: Long) {
        clearActiveFlags()
        markActive(profileId)
    }

    @Transaction
    suspend fun insertAndActivate(entity: SensitivityEntity): Long {
        clearActiveFlags()
        val id = insertProfile(entity.copy(isActive = true))
        markActive(id)
        return id
    }

    @Query("DELETE FROM sensitivity_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("SELECT * FROM drill_records ORDER BY timestamp DESC LIMIT 15")
    fun observeRecentDrills(): Flow<List<DrillRecordEntity>>

    @Insert
    suspend fun insertDrill(record: DrillRecordEntity)
}

@Database(
    entities = [SensitivityEntity::class, DrillRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GhostSensDatabase : RoomDatabase() {
    abstract fun dao(): GhostSensDao

    companion object {
        @Volatile
        private var INSTANCE: GhostSensDatabase? = null

        fun getInstance(context: Context): GhostSensDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): GhostSensDatabase {
            return Room.databaseBuilder(
                context,
                GhostSensDatabase::class.java,
                "ghost_sens.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            getInstance(context).dao().insertProfiles(starterPresets())
                        }
                    }
                })
                .build()
        }

        private fun starterPresets(): List<SensitivityEntity> = listOf(
            SensitivityEntity(
                name = "M416 Zero-Recoil Laser",
                gripStyle = "4-Finger Claw",
                gyroMode = "Always On",
                fpsTier = "90 FPS",
                playstyle = "Laser Spray",
                weaponFocus = "M416 + 4x/3x",
                detectedContext = "Balanced mid-to-long range AR spray preset tuned for stable vertical pull-down.",
                proTipsJoined = "Crouch before opening 4x sprays beyond 100m.||Keep Red Dot ADS Gyro around 315 for instant head-level snap.||Practice 3-second burst resets in Ghost Drill.",
                camTpp = 128, camFpp = 115, camRedDot = 62, cam2x = 46, cam3x = 34, cam4x = 24, cam6x = 16, cam8x = 12,
                adsTpp = 118, adsFpp = 108, adsRedDot = 56, ads2x = 42, ads3x = 32, ads4x = 22, ads6x = 14, ads8x = 10,
                gyroTpp = 320, gyroFpp = 300, gyroRedDot = 315, gyro2x = 275, gyro3x = 245, gyro4x = 205, gyro6x = 130, gyro8x = 85,
                adsGyroTpp = 335, adsGyroFpp = 310, adsGyroRedDot = 330, adsGyro2x = 290, adsGyro3x = 265, adsGyro4x = 220, adsGyro6x = 140, adsGyro8x = 92,
                isActive = true,
                isPreset = true,
                createdAt = System.currentTimeMillis()
            ),
            SensitivityEntity(
                name = "TDM Close-Range Aggro",
                gripStyle = "4-Finger Claw",
                gyroMode = "Always On",
                fpsTier = "90 FPS",
                playstyle = "Close Range Assaulter",
                weaponFocus = "AKM / DBS / UMP45",
                detectedContext = "High-response hip-fire & fast CQC tracking tuned for Warehouse TDM and hot-drops.",
                proTipsJoined = "High TPP No-Scope gyro speeds up 180-degree reaction turns.||Pre-aim chest/neck height when jiggle-peeking crates.||Use Phantom Dot reticle in Ghost Mode for hip-fire centering.",
                camTpp = 145, camFpp = 130, camRedDot = 70, cam2x = 52, cam3x = 36, cam4x = 26, cam6x = 18, cam8x = 14,
                adsTpp = 135, adsFpp = 120, adsRedDot = 66, ads2x = 48, ads3x = 34, ads4x = 24, ads6x = 16, ads8x = 12,
                gyroTpp = 375, gyroFpp = 350, gyroRedDot = 355, gyro2x = 305, gyro3x = 250, gyro4x = 210, gyro6x = 135, gyro8x = 90,
                adsGyroTpp = 385, adsGyroFpp = 360, adsGyroRedDot = 365, adsGyro2x = 315, adsGyro3x = 265, adsGyro4x = 220, adsGyro6x = 145, adsGyro8x = 96,
                isActive = false,
                isPreset = true,
                createdAt = System.currentTimeMillis() - 1000L
            ),
            SensitivityEntity(
                name = "60FPS Non-Gyro Precision",
                gripStyle = "3-Finger Claw",
                gyroMode = "Off",
                fpsTier = "60 FPS",
                playstyle = "Balanced",
                weaponFocus = "SCAR-L / M416",
                detectedContext = "Thumb-controlled recoil curve calibrated for devices without gyroscope.",
                proTipsJoined = "Slightly higher ADS 3x/4x lets your right thumb pull down smoothly without running out of screen space.||Keep Camera lower than ADS for crisp target tracking.",
                camTpp = 112, camFpp = 100, camRedDot = 54, cam2x = 40, cam3x = 30, cam4x = 22, cam6x = 15, cam8x = 11,
                adsTpp = 122, adsFpp = 110, adsRedDot = 62, ads2x = 50, ads3x = 42, ads4x = 34, ads6x = 24, ads8x = 18,
                gyroTpp = 100, gyroFpp = 100, gyroRedDot = 100, gyro2x = 100, gyro3x = 90, gyro4x = 80, gyro6x = 60, gyro8x = 45,
                adsGyroTpp = 100, adsGyroFpp = 100, adsGyroRedDot = 100, adsGyro2x = 100, adsGyro3x = 95, adsGyro4x = 85, adsGyro6x = 65, adsGyro8x = 50,
                isActive = false,
                isPreset = true,
                createdAt = System.currentTimeMillis() - 2000L
            )
        )
    }
}
