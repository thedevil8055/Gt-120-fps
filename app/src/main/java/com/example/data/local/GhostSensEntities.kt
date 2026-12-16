package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.DrillSessionResult
import com.example.model.ScopeSensitivity
import com.example.model.SensitivityProfile

@Entity(tableName = "sensitivity_profiles")
data class SensitivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val gripStyle: String,
    val gyroMode: String,
    val fpsTier: String,
    val playstyle: String,
    val weaponFocus: String,
    val detectedContext: String,
    val proTipsJoined: String,
    val camTpp: Int,
    val camFpp: Int,
    val camRedDot: Int,
    val cam2x: Int,
    val cam3x: Int,
    val cam4x: Int,
    val cam6x: Int,
    val cam8x: Int,
    val adsTpp: Int,
    val adsFpp: Int,
    val adsRedDot: Int,
    val ads2x: Int,
    val ads3x: Int,
    val ads4x: Int,
    val ads6x: Int,
    val ads8x: Int,
    val gyroTpp: Int,
    val gyroFpp: Int,
    val gyroRedDot: Int,
    val gyro2x: Int,
    val gyro3x: Int,
    val gyro4x: Int,
    val gyro6x: Int,
    val gyro8x: Int,
    val adsGyroTpp: Int,
    val adsGyroFpp: Int,
    val adsGyroRedDot: Int,
    val adsGyro2x: Int,
    val adsGyro3x: Int,
    val adsGyro4x: Int,
    val adsGyro6x: Int,
    val adsGyro8x: Int,
    val isActive: Boolean,
    val isPreset: Boolean,
    val createdAt: Long
) {
    fun toDomain(): SensitivityProfile = SensitivityProfile(
        id = id,
        name = name,
        gripStyle = gripStyle,
        gyroMode = gyroMode,
        fpsTier = fpsTier,
        playstyle = playstyle,
        weaponFocus = weaponFocus,
        detectedContext = detectedContext,
        proTips = proTipsJoined.split("||").filter { it.isNotBlank() },
        camera = ScopeSensitivity(camTpp, camFpp, camRedDot, cam2x, cam3x, cam4x, cam6x, cam8x),
        ads = ScopeSensitivity(adsTpp, adsFpp, adsRedDot, ads2x, ads3x, ads4x, ads6x, ads8x),
        gyro = ScopeSensitivity(gyroTpp, gyroFpp, gyroRedDot, gyro2x, gyro3x, gyro4x, gyro6x, gyro8x),
        adsGyro = ScopeSensitivity(adsGyroTpp, adsGyroFpp, adsGyroRedDot, adsGyro2x, adsGyro3x, adsGyro4x, adsGyro6x, adsGyro8x),
        isActive = isActive,
        isPreset = isPreset,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(profile: SensitivityProfile): SensitivityEntity = SensitivityEntity(
            id = profile.id,
            name = profile.name,
            gripStyle = profile.gripStyle,
            gyroMode = profile.gyroMode,
            fpsTier = profile.fpsTier,
            playstyle = profile.playstyle,
            weaponFocus = profile.weaponFocus,
            detectedContext = profile.detectedContext,
            proTipsJoined = profile.proTips.joinToString("||"),
            camTpp = profile.camera.tppNoScope,
            camFpp = profile.camera.fppNoScope,
            camRedDot = profile.camera.redDot,
            cam2x = profile.camera.scope2x,
            cam3x = profile.camera.scope3x,
            cam4x = profile.camera.scope4x,
            cam6x = profile.camera.scope6x,
            cam8x = profile.camera.scope8x,
            adsTpp = profile.ads.tppNoScope,
            adsFpp = profile.ads.fppNoScope,
            adsRedDot = profile.ads.redDot,
            ads2x = profile.ads.scope2x,
            ads3x = profile.ads.scope3x,
            ads4x = profile.ads.scope4x,
            ads6x = profile.ads.scope6x,
            ads8x = profile.ads.scope8x,
            gyroTpp = profile.gyro.tppNoScope,
            gyroFpp = profile.gyro.fppNoScope,
            gyroRedDot = profile.gyro.redDot,
            gyro2x = profile.gyro.scope2x,
            gyro3x = profile.gyro.scope3x,
            gyro4x = profile.gyro.scope4x,
            gyro6x = profile.gyro.scope6x,
            gyro8x = profile.gyro.scope8x,
            adsGyroTpp = profile.adsGyro.tppNoScope,
            adsGyroFpp = profile.adsGyro.fppNoScope,
            adsGyroRedDot = profile.adsGyro.redDot,
            adsGyro2x = profile.adsGyro.scope2x,
            adsGyro3x = profile.adsGyro.scope3x,
            adsGyro4x = profile.adsGyro.scope4x,
            adsGyro6x = profile.adsGyro.scope6x,
            adsGyro8x = profile.adsGyro.scope8x,
            isActive = profile.isActive,
            isPreset = profile.isPreset,
            createdAt = profile.createdAt
        )
    }
}

@Entity(tableName = "drill_records")
data class DrillRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val weaponName: String,
    val drillType: String,
    val accuracyPercent: Int,
    val stabilityScore: Int,
    val suggestion: String,
    val timestamp: Long
) {
    fun toDomain(): DrillSessionResult = DrillSessionResult(
        id = id,
        weaponName = weaponName,
        drillType = drillType,
        accuracyPercent = accuracyPercent,
        stabilityScore = stabilityScore,
        suggestion = suggestion,
        timestamp = timestamp
    )
}
