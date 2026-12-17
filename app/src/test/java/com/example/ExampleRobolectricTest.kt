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
        assertEquals(7, securityChecks.size)
        assertEquals(true, securityChecks.first { it.id == "sec-auth" }.passed)
        assertEquals(true, securityChecks.first { it.id == "sec-tc" }.passed)
        assertEquals(true, securityChecks.first { it.id == "sec-rls" }.passed)
        assertEquals(true, securityChecks.first { it.id == "sec-pay" }.passed)
    }

    @Test
    fun `transfer certificate generator produces valid A4 PDF document`() {
        val sampleTc = com.example.domain.model.TransferCertificateRecord(
            id = "tc-test-1",
            studentId = "stu-sample-1",
            admissionNumber = "IEMHS-2026-0001",
            studentName = "Aarav Kulkarni (Sample)",
            dateOfBirth = "2015-05-14",
            genderLabel = "Male",
            parentName = "Mrs. Meera Kulkarni (Sample)",
            className = "6th",
            sectionName = "A",
            academicYearName = "2026-2027 (Sample)",
            admissionDate = "2026-06-02",
            tcNumber = "TC-IEMHS-2026-0001",
            issueDate = "2026-09-15",
            leavingDate = "2026-09-14",
            reasonForLeaving = "Parent Transfer",
            conduct = "Excellent",
            remarks = "Good academic record",
            feeCleared = true,
            principalNameSnapshot = "Dr. Ananya Rao",
            createdAtLabel = "2026-09-15 10:00",
        )
        val doc = com.example.core.pdf.TransferCertificatePdfGenerator.buildA4TransferCertificatePdf(
            tc = sampleTc,
            schoolSettings = com.example.data.sandbox.Phase5And6SandboxStore.getSchoolSettings(),
        )
        assertEquals(1, doc.pages.size)
        doc.close()
    }
}



