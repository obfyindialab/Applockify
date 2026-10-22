package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import com.example.data.local.AppLockDatabase
import com.example.data.local.LockedAppEntity
import com.example.model.AppInfo
import com.example.model.LockConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val dao = AppLockDatabase.getInstance(context).lockedAppDao()

    // Cache of installed raw apps without lock state (packageName -> RawApp)
    private val rawAppsCache = ConcurrentHashMap<String, RawApp>()
    private val _installedAppsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<RawApp>>(emptyList())

    data class RawApp(
        val packageName: String,
        val appName: String,
        val isSystemApp: Boolean,
        val versionName: String,
        val icon: Drawable?
    )

    suspend fun refreshInstalledApps(): List<RawApp> = withContext(Dispatchers.IO) {
        val ownPackage = context.packageName
        val foundMap = mutableMapOf<String, RawApp>()

        try {
            // 1. Query launcher intent activities (apps visible in app drawer)
            val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }

            for (resolveInfo in resolveInfos) {
                val pkgName = resolveInfo.activityInfo.packageName
                if (pkgName == ownPackage) continue

                val appInfo = resolveInfo.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = resolveInfo.loadLabel(packageManager).toString()
                val icon = try {
                    resolveInfo.loadIcon(packageManager)
                } catch (e: Exception) {
                    null
                }

                val versionName = try {
                    val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getPackageInfo(pkgName, 0)
                    }
                    pInfo.versionName ?: "1.0"
                } catch (e: Exception) {
                    "1.0"
                }

                foundMap[pkgName] = RawApp(
                    packageName = pkgName,
                    appName = label,
                    isSystemApp = isSystem,
                    versionName = versionName,
                    icon = icon
                )
            }

            // 2. Also query installed applications if permitted to catch system and non-launcher tools
            val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstalledApplications(0)
            }

            for (app in installedApps) {
                val pkgName = app.packageName
                if (pkgName == ownPackage || foundMap.containsKey(pkgName)) continue

                // Only include apps that have an enabled launcher or interactive component
                if (packageManager.getLaunchIntentForPackage(pkgName) != null) {
                    val label = app.loadLabel(packageManager).toString()
                    val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val icon = try {
                        app.loadIcon(packageManager)
                    } catch (e: Exception) {
                        null
                    }
                    foundMap[pkgName] = RawApp(
                        packageName = pkgName,
                        appName = label,
                        isSystemApp = isSystem,
                        versionName = "1.0",
                        icon = icon
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        rawAppsCache.clear()
        rawAppsCache.putAll(foundMap)
        val result = foundMap.values.toList()
        _installedAppsFlow.value = result
        result
    }

    /**
     * Flow of all AppInfo combining installed applications with Room database lock configs
     */
    fun getAppsFlow(): Flow<List<AppInfo>> {
        return dao.getAllLockedAppsFlow().combine(_installedAppsFlow) { lockedEntities, rawApps ->
            val actualRaw = if (rawApps.isEmpty() && rawAppsCache.isNotEmpty()) {
                rawAppsCache.values.toList()
            } else {
                rawApps
            }
            val lockedMap = lockedEntities.associateBy({ it.packageName }, { it.toLockConfig() })

            actualRaw.map { raw ->
                val config = lockedMap[raw.packageName] ?: LockConfig(isLocked = false)
                AppInfo(
                    packageName = raw.packageName,
                    appName = raw.appName,
                    isSystemApp = raw.isSystemApp,
                    versionName = raw.versionName,
                    icon = raw.icon,
                    lockConfig = config
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    suspend fun getAppInfo(packageName: String): AppInfo? = withContext(Dispatchers.IO) {
        val raw = rawAppsCache[packageName] ?: refreshInstalledApps().find { it.packageName == packageName } ?: return@withContext null
        val entity = dao.getLockedApp(packageName)
        val config = entity?.toLockConfig() ?: LockConfig(isLocked = false)
        AppInfo(
            packageName = raw.packageName,
            appName = raw.appName,
            isSystemApp = raw.isSystemApp,
            versionName = raw.versionName,
            icon = raw.icon,
            lockConfig = config
        )
    }

    suspend fun setAppLock(packageName: String, isLocked: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getLockedApp(packageName)
        if (existing != null) {
            dao.setLockState(packageName, isLocked)
        } else {
            val entity = LockedAppEntity(packageName = packageName, isLocked = isLocked)
            dao.insertOrUpdate(entity)
        }
    }

    suspend fun updateLockConfig(packageName: String, config: LockConfig) = withContext(Dispatchers.IO) {
        val entity = LockedAppEntity.fromLockConfig(packageName, config)
        dao.insertOrUpdate(entity)
    }

    suspend fun setMultipleAppsLock(packageNames: List<String>, isLocked: Boolean) = withContext(Dispatchers.IO) {
        val entities = packageNames.map { pkg ->
            val existing = dao.getLockedApp(pkg)
            if (existing != null) {
                existing.copy(isLocked = isLocked)
            } else {
                LockedAppEntity(packageName = pkg, isLocked = isLocked)
            }
        }
        dao.insertOrUpdateAll(entities)
    }
}
