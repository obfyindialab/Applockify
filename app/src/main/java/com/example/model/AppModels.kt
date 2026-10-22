package com.example.model

import android.graphics.drawable.Drawable

enum class LockDurationType {
    ALWAYS,
    DATE_RANGE,
    TIME_RANGE
}

enum class ReLockPolicy(val displayName: String, val gracePeriodMillis: Long) {
    IMMEDIATELY("Immediately upon exit", 0L),
    SECONDS_30("After 30 seconds", 30_000L),
    MINUTE_1("After 1 minute", 60_000L),
    SCREEN_OFF("When screen locks", -1L)
}

data class LockConfig(
    val isLocked: Boolean = false,
    val durationType: LockDurationType = LockDurationType.ALWAYS,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 18,
    val endMinute: Int = 0,
    val reLockPolicy: ReLockPolicy = ReLockPolicy.IMMEDIATELY
) {
    /**
     * Determines whether the lock rule is actively in effect right now
     */
    fun isScheduleActiveNow(currentTimeMillis: Long = System.currentTimeMillis()): Boolean {
        if (!isLocked) return false
        return when (durationType) {
            LockDurationType.ALWAYS -> true
            LockDurationType.DATE_RANGE -> {
                val start = startDateMillis ?: 0L
                val end = endDateMillis ?: Long.MAX_VALUE
                currentTimeMillis in start..end
            }
            LockDurationType.TIME_RANGE -> {
                val calendar = java.util.Calendar.getInstance()
                calendar.timeInMillis = currentTimeMillis
                val currentMinutes = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
                val startMinutes = startHour * 60 + startMinute
                val endMinutes = endHour * 60 + endMinute

                if (startMinutes <= endMinutes) {
                    currentMinutes in startMinutes..endMinutes
                } else {
                    // Spans midnight (e.g. 22:00 to 06:00)
                    currentMinutes >= startMinutes || currentMinutes <= endMinutes
                }
            }
        }
    }
}

data class AppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val versionName: String,
    val icon: Drawable? = null,
    val lockConfig: LockConfig = LockConfig()
) {
    val isLocked: Boolean get() = lockConfig.isLocked
    val isScheduleActive: Boolean get() = lockConfig.isScheduleActiveNow()
}

enum class AppFilter(val label: String) {
    ALL("All"),
    LOCKED("Locked"),
    UNLOCKED("Unlocked"),
    USER("User"),
    SYSTEM("System")
}

enum class AppSortOrder(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    LOCKED_FIRST("Locked First"),
    PACKAGE_NAME("Package Name")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class ThemePalette(val label: String, val previewHex: Long) {
    BLUE_GRAY("Blue-Gray", 0xFF5B92E5),
    SAFFRON("Saffron / Orange", 0xFFE5733F),
    RED_GRAY("Red-Gray", 0xFFE05D5D),
    YELLOW_GRAY("Yellow-Gray", 0xFFE6B83B),
    GREEN_GRAY("Green-Gray", 0xFF5EAA78),
    PINK_GRAY("Pink-Gray", 0xFFDE6A9B),
    PURPLE_GRAY("Purple-Gray", 0xFFA377D8),
    SLATE_GRAY("Slate Gray", 0xFF8E9CA8),
    LIGHT_GRAY("Light Gray", 0xFFB8C0C8)
}
