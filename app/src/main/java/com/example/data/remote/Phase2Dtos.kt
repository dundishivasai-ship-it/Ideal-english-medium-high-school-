package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AcademicYearFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    @Json(name = "is_active") val isActive: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class AcademicYearCreateDto(
    @Json(name = "name") val name: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    @Json(name = "is_active") val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class AcademicYearActivePatchDto(
    @Json(name = "is_active") val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class SchoolClassDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "display_order") val displayOrder: Int,
)

@JsonClass(generateAdapter = true)
data class SchoolClassUpsertDto(
    @Json(name = "name") val name: String,
    @Json(name = "display_order") val displayOrder: Int,
)

@JsonClass(generateAdapter = true)
data class SectionFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "name") val name: String,
    @Json(name = "capacity") val capacity: Int? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class SectionCreateDto(
    @Json(name = "class_id") val classId: String,
    @Json(name = "name") val name: String,
    @Json(name = "capacity") val capacity: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SubjectFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "code") val code: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
)

@JsonClass(generateAdapter = true)
data class SubjectCreateDto(
    @Json(name = "code") val code: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
)

@JsonClass(generateAdapter = true)
data class StudentFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "admission_number") val admissionNumber: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "date_of_birth") val dateOfBirth: String,
    @Json(name = "gender") val gender: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "admission_date") val admissionDate: String,
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "address") val address: String,
    @Json(name = "emergency_contact") val emergencyContact: String,
    @Json(name = "previous_school") val previousSchool: String? = null,
    @Json(name = "is_archived") val isArchived: Boolean = false,
    @Json(name = "status") val status: String? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "academic_years") val academicYearInfo: ClassNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StudentUpsertDto(
    @Json(name = "admission_number") val admissionNumber: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "date_of_birth") val dateOfBirth: String,
    @Json(name = "gender") val gender: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "admission_date") val admissionDate: String,
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "address") val address: String,
    @Json(name = "emergency_contact") val emergencyContact: String,
    @Json(name = "previous_school") val previousSchool: String? = null,
)

@JsonClass(generateAdapter = true)
data class StudentArchivePatchDto(
    @Json(name = "is_archived") val isArchived: Boolean,
    @Json(name = "status") val status: String = if (isArchived) "archived" else "active",
)

@JsonClass(generateAdapter = true)
data class StudentTransferPatchDto(
    @Json(name = "is_archived") val isArchived: Boolean = true,
    @Json(name = "status") val status: String = "transferred",
)

@JsonClass(generateAdapter = true)
data class TransferCertificateDto(
    @Json(name = "id") val id: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "tc_number") val tcNumber: String,
    @Json(name = "issue_date") val issueDate: String,
    @Json(name = "leaving_date") val leavingDate: String,
    @Json(name = "reason_for_leaving") val reasonForLeaving: String,
    @Json(name = "conduct") val conduct: String? = null,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "fee_cleared") val feeCleared: Boolean = true,
    @Json(name = "principal_name_snapshot") val principalNameSnapshot: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class TransferCertificateCreateDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "tc_number") val tcNumber: String,
    @Json(name = "issue_date") val issueDate: String,
    @Json(name = "leaving_date") val leavingDate: String,
    @Json(name = "reason_for_leaving") val reasonForLeaving: String,
    @Json(name = "conduct") val conduct: String,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "fee_cleared") val feeCleared: Boolean,
    @Json(name = "principal_name_snapshot") val principalNameSnapshot: String,
    @Json(name = "issued_by") val issuedBy: String,
)

@JsonClass(generateAdapter = true)
data class StudentPromotionPatchDto(
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
)

@JsonClass(generateAdapter = true)
data class StudentAcademicRecordDto(
    @Json(name = "id") val id: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "status") val status: String,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "academic_years") val academicYearInfo: ClassNameDto? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StudentAcademicRecordCreateDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "status") val status: String,
    @Json(name = "remarks") val remarks: String? = null,
)

@JsonClass(generateAdapter = true)
data class TeacherFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "teacher_code") val teacherCode: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "contact_number") val contactNumber: String,
    @Json(name = "email") val email: String,
    @Json(name = "address") val address: String? = null,
    @Json(name = "qualification") val qualification: String? = null,
    @Json(name = "joining_date") val joiningDate: String,
    @Json(name = "account_status") val accountStatus: String = "active",
)

@JsonClass(generateAdapter = true)
data class TeacherUpsertDto(
    @Json(name = "teacher_code") val teacherCode: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "contact_number") val contactNumber: String,
    @Json(name = "email") val email: String,
    @Json(name = "address") val address: String? = null,
    @Json(name = "qualification") val qualification: String? = null,
    @Json(name = "joining_date") val joiningDate: String,
    @Json(name = "account_status") val accountStatus: String,
)

@JsonClass(generateAdapter = true)
data class TeacherAssignmentFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "is_class_teacher") val isClassTeacher: Boolean = false,
    @Json(name = "academic_years") val academicYearInfo: ClassNameDto? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class TeacherAssignmentCreateDto(
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "is_class_teacher") val isClassTeacher: Boolean,
)

@JsonClass(generateAdapter = true)
data class ParentFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "mobile_number") val mobileNumber: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "address") val address: String? = null,
    @Json(name = "emergency_contact") val emergencyContact: String? = null,
)

@JsonClass(generateAdapter = true)
data class ParentUpsertDto(
    @Json(name = "full_name") val fullName: String,
    @Json(name = "mobile_number") val mobileNumber: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "address") val address: String? = null,
    @Json(name = "emergency_contact") val emergencyContact: String? = null,
)

@JsonClass(generateAdapter = true)
data class ParentStudentFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "parent_id") val parentId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "relationship") val relationship: String = "guardian",
    @Json(name = "is_primary") val isPrimary: Boolean = false,
    @Json(name = "students") val student: StudentSummaryDto? = null,
)

@JsonClass(generateAdapter = true)
data class ParentStudentCreateDto(
    @Json(name = "parent_id") val parentId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "relationship") val relationship: String,
    @Json(name = "is_primary") val isPrimary: Boolean,
)

@JsonClass(generateAdapter = true)
data class AuditLogCreateDto(
    @Json(name = "actor_user_id") val actorUserId: String,
    @Json(name = "action") val action: String,
    @Json(name = "entity_type") val entityType: String,
    @Json(name = "entity_id") val entityId: String? = null,
)
