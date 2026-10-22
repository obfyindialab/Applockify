package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.LockConfig
import com.example.model.LockDurationType
import com.example.model.ReLockPolicy

@Entity(tableName = "locked_apps")
data class LockedAppEntity(
    @PrimaryKey
    val packageName: String,
    val isLocked: Boolean = true,
    val durationType: String = LockDurationType.ALWAYS.name,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 18,
    val endMinute: Int = 0,
    val reLockPolicy: String = ReLockPolicy.IMMEDIATELY.name
) {
    fun toLockConfig(): LockConfig {
        return LockConfig(
            isLocked = isLocked,
            durationType = try {
                LockDurationType.valueOf(durationType)
            } catch (e: Exception) {
                LockDurationType.ALWAYS
            },
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            reLockPolicy = try {
                ReLockPolicy.valueOf(reLockPolicy)
            } catch (e: Exception) {
                ReLockPolicy.IMMEDIATELY
            }
        )
    }

    companion object {
        fun fromLockConfig(packageName: String, config: LockConfig): LockedAppEntity {
            return LockedAppEntity(
                packageName = packageName,
                isLocked = config.isLocked,
                durationType = config.durationType.name,
                startDateMillis = config.startDateMillis,
                endDateMillis = config.endDateMillis,
                startHour = config.startHour,
                startMinute = config.startMinute,
                endHour = config.endHour,
                endMinute = config.endMinute,
                reLockPolicy = config.reLockPolicy.name
            )
        }
    }
}
