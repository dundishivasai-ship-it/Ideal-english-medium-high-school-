package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Ideal ERP branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ideal ERP", appName)
    }

    @Test
    fun `school full name matches Ideal English Medium High School`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val schoolName = context.getString(R.string.school_full_name)
        assertEquals("Ideal English Medium High School", schoolName)
    }

    @Test
    fun `sandbox repositories and session preferences run cleanly on Android context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = com.example.data.local.SessionPreferences(context)
        assertNotNull(prefs)

        val securityChecks = com.example.data.sandbox.Phase5And6SandboxStore.buildSecurityChecks(isSandbox = true)
        assertEquals(5, securityChecks.size)
        assertEquals(true, securityChecks.first { it.id == "sec-rls" }.passed)
        assertEquals(true, securityChecks.first { it.id == "sec-pay" }.passed)
    }
}


