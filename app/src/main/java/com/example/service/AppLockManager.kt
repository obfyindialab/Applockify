package com.example.service

import android.content.Context
import com.example.data.local.AppLockDatabase
import com.example.model.LockConfig
import com.example.model.ReLockPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object AppLockManager {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var appContext: Context? = null

    // In-memory cache of individual locked app configs for ultra-fast check during window state changes
    private val lockedConfigs = ConcurrentHashMap<String, LockConfig>()

    // In-memory sessions: packageName -> Pair<authTimestampMillis, ReLockPolicy>
    private val authorizedSessions = ConcurrentHashMap<String, Pair<Long, ReLockPolicy>>()

    // Last known foreground package
    @Volatile
    var lastForegroundPackage: String? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        val dao = AppLockDatabase.getInstance(context).lockedAppDao()

        scope.launch {
            dao.getAllLockedAppsFlow().collect { entities ->
                lockedConfigs.clear()
                for (entity in entities) {
                    if (entity.isLocked) {
                        lockedConfigs[entity.packageName] = entity.toLockConfig()
                    }
                }
            }
        }
    }

    /**
     * Checks if the given packageName is an individually protected app and should trigger a lock screen right now.
     */
    fun shouldLock(packageName: String, currentTimeMillis: Long = System.currentTimeMillis()): Boolean {
        val context = appContext
        if (context != null) {
            if (!com.example.security.SecurityManager.isDeviceSecure(context) ||
                !com.example.security.PermissionManager.isSetupComplete(context)
            ) {
                return false
            }
        }

        val config = lockedConfigs[packageName] ?: return false
        if (!config.isScheduleActiveNow(currentTimeMillis)) return false

        // Check if user currently has an active authorized session for this app
        val session = authorizedSessions[packageName]
        if (session != null) {
            val (authTime, policy) = session
            val elapsed = currentTimeMillis - authTime
            val isValid = when (policy) {
                ReLockPolicy.IMMEDIATELY -> {
                    // Allowed while continuous foreground, expires when app is switched
                    lastForegroundPackage == packageName
                }
                ReLockPolicy.SECONDS_30 -> elapsed < 30_000L
                ReLockPolicy.MINUTE_1 -> elapsed < 60_000L
                ReLockPolicy.SCREEN_OFF -> true // Persists until screen turns off
            }
            if (isValid) {
                return false
            } else {
                authorizedSessions.remove(packageName)
            }
        }

        return true
    }

    /**
     * Called when the user successfully authenticates via biometric or device PIN
     */
    fun onAuthenticationSuccessful(packageName: String) {
        val config = lockedConfigs[packageName]
        val policy = config?.reLockPolicy ?: ReLockPolicy.IMMEDIATELY
        authorizedSessions[packageName] = Pair(System.currentTimeMillis(), policy)
        lastForegroundPackage = packageName
    }

    /**
     * Called when window transitions to another package
     */
    fun onPackageTransition(newPackage: String) {
        val previous = lastForegroundPackage
        lastForegroundPackage = newPackage

        if (previous != null && previous != newPackage) {
            val session = authorizedSessions[previous]
            if (session != null && session.second == ReLockPolicy.IMMEDIATELY) {
                authorizedSessions.remove(previous)
            }
        }
    }

    /**
     * Clears all session authorizations (e.g. on screen off)
     */
    fun onScreenTurnedOff() {
        authorizedSessions.clear()
    }
}
