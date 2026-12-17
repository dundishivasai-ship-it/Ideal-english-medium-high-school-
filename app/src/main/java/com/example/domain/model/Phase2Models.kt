package com.example.domain.model

enum class GenderOption(val dbValue: String, val label: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female"),
    OTHER("other", "Other");

    companion object {
        fun fromDb(value: String?): GenderOption =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class TeacherAccountStatus(val dbValue: String, val label: String) {
    ACTIVE("active", "Active"),
    ON_LEAVE("on_leave", "On Leave"),
    INACTIVE("inactive", "Inactive");

    companion object {
        fun fromDb(value: String?): TeacherAccountStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ParentRelationship(val dbValue: String, val label: String) {
    FATHER("father", "Father"),
    MOTHER("mother", "Mother"),
    GUARDIAN("guardian", "Guardian");

    companion object {
        fun fromDb(value: String?): ParentRelationship =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: GUARDIAN
    }
}

data class AcademicYearItem(
    val id: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val isActive: Boolean,
)

data class SchoolClassItem(
    val id: String,
    val name: String,
    val displayOrder: Int,
)

data class SectionItem(
    val id: String,
    val classId: String,
    val className: String,
    val name: String,
    val capacity: Int?,
)

data class SubjectItem(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
)

data class StudentAcademicHistoryItem(
    val id: String,
    val studentId: String,
    val academicYearId: String,
    val academicYearName: String,
    val className: String,
    val sectionName: String,
    val status: String,
    val remarks: String,
)

enum class StudentStatus(val dbValue: String, val label: String) {
    ACTIVE("active", "Active"),
    TRANSFERRED("transferred", "Transferred"),
    ARCHIVED("archived", "Archived");

    companion object {
        fun fromDb(value: String?, isArchived: Boolean = false): StudentStatus =
            entries.firstOrNull { it.dbValue.equals(value?.trim(), ignoreCase = true) }
                ?: if (isArchived) ARCHIVED else ACTIVE
    }
}

data class TransferCertificateRecord(
    val id: String,
    val studentId: String,
    val admissionNumber: String,
    val studentName: String,
    val dateOfBirth: String,
    val genderLabel: String,
    val parentName: String,
    val className: String,
    val sectionName: String,
    val academicYearName: String,
    val admissionDate: String,
    val tcNumber: String,
    val issueDate: String,
    val leavingDate: String,
    val reasonForLeaving: String,
    val conduct: String = "Good",
    val remarks: String = "",
    val feeCleared: Boolean = true,
    val principalNameSnapshot: String = "",
    val createdAtLabel: String = "",
)

data class TransferCertificateDraft(
    val studentId: String = "",
    val tcNumber: String = "",
    val issueDate: String = "",
    val leavingDate: String = "",
    val reasonForLeaving: String = "",
    val conduct: String = "Good",
    val remarks: String = "",
)

data class StudentHistoricalSnapshot(
    val studentId: String,
    val academicHistory: List<StudentAcademicHistoryItem> = emptyList(),
    val totalAttendanceDays: Int = 0,
    val presentOrLateDays: Int = 0,
    val attendancePercentage: Double = 0.0,
    val examSummaries: List<String> = emptyList(),
    val feeAccount: StudentFeeAccountItem? = null,
    val payments: List<FeePaymentRecord> = emptyList(),
    val transferCertificate: TransferCertificateRecord? = null,
)

data class StudentRecord(
    val id: String,
    val admissionNumber: String,
    val fullName: String,
    val dateOfBirth: String,
    val gender: GenderOption,
    val classId: String,
    val className: String,
    val sectionId: String,
    val sectionName: String,
    val academicYearId: String,
    val academicYearName: String,
    val admissionDate: String,
    val photoUrl: String?,
    val parentName: String,
    val parentMobile: String,
    val address: String,
    val emergencyContact: String,
    val previousSchool: String,
    val isArchived: Boolean,
    val status: StudentStatus = if (isArchived) StudentStatus.ARCHIVED else StudentStatus.ACTIVE,
    val transferCertificate: TransferCertificateRecord? = null,
) {
    val isActiveEnrollment: Boolean
        get() = !isArchived && status == StudentStatus.ACTIVE
}

data class StudentDraft(
    val id: String? = null,
    val admissionNumber: String = "",
    val fullName: String = "",
    val dateOfBirth: String = "",
    val gender: GenderOption = GenderOption.MALE,
    val classId: String = "",
    val sectionId: String = "",
    val academicYearId: String = "",
    val admissionDate: String = "",
    val photoUrl: String? = null,
    val parentName: String = "",
    val parentMobile: String = "",
    val address: String = "",
    val emergencyContact: String = "",
    val previousSchool: String = "",
)

data class TeacherAssignmentRecord(
    val id: String,
    val teacherId: String,
    val academicYearId: String,
    val academicYearName: String,
    val classId: String,
    val className: String,
    val sectionId: String,
    val sectionName: String,
    val subjectId: String,
    val subjectName: String,
    val isClassTeacher: Boolean,
)

data class TeacherRecord(
    val id: String,
    val teacherCode: String,
    val fullName: String,
    val contactNumber: String,
    val email: String,
    val address: String,
    val qualification: String,
    val joiningDate: String,
    val accountStatus: TeacherAccountStatus,
    val assignments: List<TeacherAssignmentRecord> = emptyList(),
)

data class TeacherDraft(
    val id: String? = null,
    val teacherCode: String = "",
    val fullName: String = "",
    val contactNumber: String = "",
    val email: String = "",
    val address: String = "",
    val qualification: String = "",
    val joiningDate: String = "",
    val accountStatus: TeacherAccountStatus = TeacherAccountStatus.ACTIVE,
)

data class ParentChildLink(
    val linkId: String,
    val studentId: String,
    val admissionNumber: String,
    val studentName: String,
    val className: String,
    val sectionName: String,
    val relationship: ParentRelationship,
    val isPrimary: Boolean,
)

data class ParentRecord(
    val id: String,
    val fullName: String,
    val mobileNumber: String,
    val email: String,
    val address: String,
    val emergencyContact: String,
    val linkedStudents: List<ParentChildLink> = emptyList(),
)

data class ParentDraft(
    val id: String? = null,
    val fullName: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val address: String = "",
    val emergencyContact: String = "",
)

data class ManagementDirectoryState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val academicYears: List<AcademicYearItem> = emptyList(),
    val classes: List<SchoolClassItem> = emptyList(),
    val sections: List<SectionItem> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val students: List<StudentRecord> = emptyList(),
    val teachers: List<TeacherRecord> = emptyList(),
    val parents: List<ParentRecord> = emptyList(),
    val transferCertificates: List<TransferCertificateRecord> = emptyList(),
    val selectedStudentHistory: List<StudentAcademicHistoryItem> = emptyList(),
    val selectedStudentSnapshot: StudentHistoricalSnapshot? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)
