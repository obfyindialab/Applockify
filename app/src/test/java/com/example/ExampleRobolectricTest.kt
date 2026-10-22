package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.LockConfig
import com.example.model.LockDurationType
import com.example.security.PermissionManager
import com.example.security.SetupRequirement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Applockify", appName)
    }

    @Test
    fun `lock config schedule logic`() {
        val alwaysConfig = LockConfig(isLocked = true, durationType = LockDurationType.ALWAYS)
        assertTrue(alwaysConfig.isScheduleActiveNow())

        val unlockedConfig = LockConfig(isLocked = false, durationType = LockDurationType.ALWAYS)
        assertFalse(unlockedConfig.isScheduleActiveNow())

        val pastDateConfig = LockConfig(
            isLocked = true,
            durationType = LockDurationType.DATE_RANGE,
            startDateMillis = 1000L,
            endDateMillis = 2000L
        )
        assertFalse(pastDateConfig.isScheduleActiveNow(5000L))
    }

    @Test
    fun `setup requirement check detects unconfigured environment`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // In Robolectric test environment, device screen lock is not set by default
        val missing = PermissionManager.getMissingRequirement(context)
        assertNotNull(missing)
        assertFalse(PermissionManager.isSetupComplete(context))
    }
}
