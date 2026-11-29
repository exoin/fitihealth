package com.fiti.health.sensing

import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppContextInstrumentedTest {
    @Test
    fun useAppContextMatchesPackageAndDisablesBackup() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.fiti.health.sensing", appContext.packageName)
        assertEquals(
            0,
            appContext.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP,
        )
    }
}
