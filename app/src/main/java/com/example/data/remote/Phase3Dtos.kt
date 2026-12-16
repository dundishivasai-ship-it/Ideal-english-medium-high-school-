package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TeacherScopedAssignmentDto(
    @Json(name = "id") val id: String,
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "is_class_teacher") val isClassTeacher: Boolean = false,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class TeacherScopedStudentDto(
    @Json(name = "id") val id: String,
    @Json(name = "admission_number") val admissionNumber: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
)

@JsonClass(generateAdapter = true)
data class AttendanceCorrectionDto(
    @Json(name = "previous_status") val previousStatus: String,
    @Json(name = "new_status") val newStatus: String,
    @Json(name = "reason") val reason: String,
    @Json(name = "updated_at") val updatedAt: String,
)

@JsonClass(generateAdapter = true)
data class AttendanceRecordDto(
    @Json(name = "id") val id: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "attendance_date") val attendanceDate: String,
    @Json(name = "status") val status: String,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "correction_history") val correctionHistory: List<AttendanceCorrectionDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AttendanceUpsertDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "attendance_date") val attendanceDate: String,
    @Json(name = "status") val status: String,
    @Json(name = "marked_by") val markedBy: String,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "correction_history") val correctionHistory: List<AttendanceCorrectionDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class HomeworkDto(
    @Json(name = "id") val id: String,
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String,
    @Json(name = "due_date") val dueDate: String,
    @Json(name = "attachment_url") val attachmentUrl: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class HomeworkUpsertDto(
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String,
    @Json(name = "due_date") val dueDate: String,
    @Json(name = "attachment_url") val attachmentUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class ExaminationDto(
    @Json(name = "id") val id: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "name") val name: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    @Json(name = "is_result_approved") val isResultApproved: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ExamSubjectDto(
    @Json(name = "id") val id: String,
    @Json(name = "examination_id") val examinationId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "exam_date") val examDate: String? = null,
    @Json(name = "max_marks") val maxMarks: Double,
    @Json(name = "passing_marks") val passingMarks: Double,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "subjects") val subjectInfo: SubjectNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class MarkDto(
    @Json(name = "id") val id: String,
    @Json(name = "exam_subject_id") val examSubjectId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "obtained_marks") val obtainedMarks: Double? = null,
    @Json(name = "is_absent") val isAbsent: Boolean = false,
    @Json(name = "grade") val grade: String? = null,
    @Json(name = "remarks") val remarks: String? = null,
)

@JsonClass(generateAdapter = true)
data class MarkUpsertDto(
    @Json(name = "exam_subject_id") val examSubjectId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "obtained_marks") val obtainedMarks: Double? = null,
    @Json(name = "is_absent") val isAbsent: Boolean,
    @Json(name = "grade") val grade: String? = null,
    @Json(name = "remarks") val remarks: String? = null,
    @Json(name = "entered_by") val enteredBy: String,
)

@JsonClass(generateAdapter = true)
data class GradeBandDto(
    @Json(name = "label") val label: String,
    @Json(name = "min_percentage") val minPercentage: Double,
)

@JsonClass(generateAdapter = true)
data class SchoolGradeConfigDto(
    @Json(name = "grade_scale_config") val gradeScaleConfig: List<GradeBandDto> = emptyList(),
)
