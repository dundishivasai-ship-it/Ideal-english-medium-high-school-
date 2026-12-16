package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ParentChildDetailLinkDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "students") val student: StudentFullDto? = null,
)

@JsonClass(generateAdapter = true)
data class ParentExamMarkDto(
    @Json(name = "id") val id: String,
    @Json(name = "exam_subject_id") val examSubjectId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "obtained_marks") val obtainedMarks: Double? = null,
    @Json(name = "is_absent") val isAbsent: Boolean = false,
    @Json(name = "grade") val grade: String? = null,
    @Json(name = "remarks") val remarks: String? = null,
)

@JsonClass(generateAdapter = true)
data class TeacherNameDto(
    @Json(name = "full_name") val fullName: String,
)

@JsonClass(generateAdapter = true)
data class TimetableDto(
    @Json(name = "id") val id: String,
    @Json(name = "day_of_week") val dayOfWeek: Int,
    @Json(name = "period_number") val periodNumber: Int,
    @Json(name = "start_time") val startTime: String,
    @Json(name = "end_time") val endTime: String,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
    @Json(name = "teachers") val teacherInfo: TeacherNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    @Json(name = "id") val id: String,
    @Json(name = "event_type") val eventType: String,
    @Json(name = "title") val title: String,
    @Json(name = "message") val message: String,
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class NotificationReadPatchDto(
    @Json(name = "is_read") val isRead: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class NotificationPreferencesDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "in_app_enabled") val inAppEnabled: Boolean = true,
    @Json(name = "sms_enabled") val smsEnabled: Boolean = false,
    @Json(name = "whatsapp_enabled") val whatsappEnabled: Boolean = false,
    @Json(name = "parental_consent_granted") val parentalConsentGranted: Boolean = false,
    @Json(name = "consent_updated_at") val consentUpdatedAt: String? = null,
)
