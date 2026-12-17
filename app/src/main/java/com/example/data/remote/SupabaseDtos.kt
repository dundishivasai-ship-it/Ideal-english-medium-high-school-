package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PasswordSignInRequest(
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "password") val password: String,
)

@JsonClass(generateAdapter = true)
data class UpdateUserPasswordRequest(
    @Json(name = "password") val password: String,
)

@JsonClass(generateAdapter = true)
data class PhoneRecoveryOtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "create_user") val createUser: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class PhoneRecoveryVerifyRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "token") val token: String,
    @Json(name = "type") val type: String = "sms",
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "phone") val phone: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponseDto(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "user") val user: SupabaseAuthUserDto,
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class UserRoleDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "role") val role: String,
)

@JsonClass(generateAdapter = true)
data class SchoolSettingsDto(
    @Json(name = "school_name") val schoolName: String,
    @Json(name = "principal_name") val principalName: String? = null,
    @Json(name = "currency_symbol") val currencySymbol: String = "₹",
)

@JsonClass(generateAdapter = true)
data class AcademicYearDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "is_active") val isActive: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class StudentFeeAccountDto(
    @Json(name = "total_fee_inr") val totalFeeInr: Double = 0.0,
    @Json(name = "discount_inr") val discountInr: Double = 0.0,
    @Json(name = "paid_inr") val paidInr: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "body") val body: String,
    @Json(name = "target_role") val targetRole: String = "all",
    @Json(name = "published_at") val publishedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class AuditLogDto(
    @Json(name = "id") val id: String,
    @Json(name = "action") val action: String,
    @Json(name = "entity_type") val entityType: String,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class TeacherDto(
    @Json(name = "id") val id: String,
    @Json(name = "teacher_code") val teacherCode: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "qualification") val qualification: String? = null,
)

@JsonClass(generateAdapter = true)
data class ClassNameDto(
    @Json(name = "name") val name: String,
)

@JsonClass(generateAdapter = true)
data class SectionNameDto(
    @Json(name = "name") val name: String,
)

@JsonClass(generateAdapter = true)
data class SubjectNameDto(
    @Json(name = "name") val name: String,
)

@JsonClass(generateAdapter = true)
data class TeacherAssignmentDto(
    @Json(name = "id") val id: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "is_class_teacher") val isClassTeacher: Boolean = false,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StudentSummaryDto(
    @Json(name = "id") val id: String,
    @Json(name = "admission_number") val admissionNumber: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class ParentStudentLinkDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "students") val student: StudentSummaryDto? = null,
)

@JsonClass(generateAdapter = true)
data class AttendanceStatusDto(
    @Json(name = "status") val status: String,
)

@JsonClass(generateAdapter = true)
data class IdOnlyDto(
    @Json(name = "id") val id: String,
)
