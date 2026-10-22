package com.example.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

enum class SetupRequirement(
    val title: String,
    val description: String,
    val actionLabel: String
) {
    DEVICE_SCREEN_LOCK(
        title = "Screen Lock Required",
        description = "You must first set a secure screen lock (PIN, Pattern, Password, or Biometric) in Android Settings before locking apps.",
        actionLabel = "Set Screen Lock"
    ),
    ACCESSIBILITY_SERVICE(
        title = "Enable Accessibility Service",
        description = "Next, enable Applockify Accessibility Service to detect when protected apps are launched.",
        actionLabel = "Enable Accessibility"
    ),
    OVERLAY_PERMISSION(
        title = "Enable Display Over Other Apps",
        description = "Finally, allow Applockify to display the unlock screen over protected apps.",
        actionLabel = "Enable Overlay"
    )
}

data class PermissionStatus(
    val hasAccessibility: Boolean,
    val hasOverlay: Boolean
) {
    val isProtectionReady: Boolean
        get() = hasAccessibility && hasOverlay
}

object PermissionManager {

    fun checkAccessibilityService(context: Context): Boolean {
        return try {
            val expectedServiceName = "${context.packageName}/com.example.service.AppLockAccessibilityService"
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""
            enabledServices.contains(expectedServiceName) || enabledServices.contains("AppLockAccessibilityService")
        } catch (e: Exception) {
            false
        }
    }

    fun checkOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun getOverallStatus(context: Context): PermissionStatus {
        return PermissionStatus(
            hasAccessibility = checkAccessibilityService(context),
            hasOverlay = checkOverlayPermission(context)
        )
    }

    fun getMissingRequirement(context: Context): SetupRequirement? {
        if (!SecurityManager.isDeviceSecure(context)) {
            return SetupRequirement.DEVICE_SCREEN_LOCK
        }
        if (!checkAccessibilityService(context)) {
            return SetupRequirement.ACCESSIBILITY_SERVICE
        }
        if (!checkOverlayPermission(context)) {
            return SetupRequirement.OVERLAY_PERMISSION
        }
        return null
    }

    fun isSetupComplete(context: Context): Boolean {
        return getMissingRequirement(context) == null
    }

    fun openAccessibilitySettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            try {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    fun openOverlaySettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            try {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    fun openSecuritySettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            try {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    fun openSettingsForRequirement(context: Context, requirement: SetupRequirement) {
        when (requirement) {
            SetupRequirement.DEVICE_SCREEN_LOCK -> openSecuritySettings(context)
            SetupRequirement.ACCESSIBILITY_SERVICE -> openAccessibilitySettings(context)
            SetupRequirement.OVERLAY_PERMISSION -> openOverlaySettings(context)
        }
    }
}
