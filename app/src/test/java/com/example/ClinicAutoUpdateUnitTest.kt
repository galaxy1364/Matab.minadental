package com.example

import com.example.domain.AppVersionInfo
import com.example.domain.AutoUpdateManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicAutoUpdateUnitTest {

    @Test
    fun `auto update manager checks for version updates and validates structure`() = runBlocking {
        val result = AutoUpdateManager.checkForUpdates()
        assertTrue(result.isSuccess)

        // Test mock AppVersionInfo creation and validation
        val info = AppVersionInfo(
            versionCode = 111,
            versionName = "1.5.2",
            releaseNotes = "رفع اشکال جزئی و بهبود عملکرد Supabase RLS",
            apkUrl = "https://minadental.supabase.co/storage/v1/object/public/releases/app-debug.apk"
        )
        assertEquals(111, info.versionCode)
        assertEquals("1.5.2", info.versionName)
        assertTrue(info.apkUrl.contains("app-debug.apk"))
    }
}
