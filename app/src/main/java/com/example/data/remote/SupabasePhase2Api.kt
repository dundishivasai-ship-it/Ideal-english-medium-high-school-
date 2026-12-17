package com.example.data.remote

import com.example.core.config.SupabaseConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabasePhase2Api {

    // Academic Years
    @GET("rest/v1/academic_years")
    suspend fun listAcademicYears(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,name,start_date,end_date,is_active",
        @Query("order") order: String = "start_date.desc",
    ): Response<List<AcademicYearFullDto>>

    @POST("rest/v1/academic_years")
    suspend fun createAcademicYear(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: AcademicYearCreateDto,
    ): Response<List<AcademicYearFullDto>>

    @PATCH("rest/v1/academic_years")
    suspend fun patchAcademicYears(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: AcademicYearActivePatchDto,
    ): Response<List<AcademicYearFullDto>>

    // Classes, Sections, Subjects
    @GET("rest/v1/classes")
    suspend fun listClasses(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,name,display_order",
        @Query("order") order: String = "display_order.asc",
    ): Response<List<SchoolClassDto>>

    @POST("rest/v1/classes")
    suspend fun createClass(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: SchoolClassUpsertDto,
    ): Response<List<SchoolClassDto>>

    @GET("rest/v1/sections")
    suspend fun listSections(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,class_id,name,capacity,classes(name)",
        @Query("order") order: String = "name.asc",
    ): Response<List<SectionFullDto>>

    @POST("rest/v1/sections")
    suspend fun createSection(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: SectionCreateDto,
    ): Response<List<SectionFullDto>>

    @GET("rest/v1/subjects")
    suspend fun listSubjects(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,code,name,description",
        @Query("order") order: String = "name.asc",
    ): Response<List<SubjectFullDto>>

    @POST("rest/v1/subjects")
    suspend fun createSubject(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: SubjectCreateDto,
    ): Response<List<SubjectFullDto>>

    // Students & Academic Records
    @GET("rest/v1/students")
    suspend fun listStudents(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,admission_number,full_name,date_of_birth,gender,class_id,section_id,academic_year_id,admission_date,photo_url,address,emergency_contact,previous_school,is_archived,status,classes(name),sections(name),academic_years(name)",
        @Query("order") order: String = "created_at.desc",
    ): Response<List<StudentFullDto>>

    @POST("rest/v1/students")
    suspend fun createStudent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: StudentUpsertDto,
    ): Response<List<StudentFullDto>>

    @PATCH("rest/v1/students")
    suspend fun updateStudent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: StudentUpsertDto,
    ): Response<List<StudentFullDto>>

    @PATCH("rest/v1/students")
    suspend fun archiveStudent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: StudentArchivePatchDto,
    ): Response<List<StudentFullDto>>

    @PATCH("rest/v1/students")
    suspend fun markStudentTransferred(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: StudentTransferPatchDto,
    ): Response<List<StudentFullDto>>

    @GET("rest/v1/transfer_certificates")
    suspend fun listTransferCertificates(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,student_id,tc_number,issue_date,leaving_date,reason_for_leaving,conduct,remarks,fee_cleared,principal_name_snapshot,created_at",
        @Query("order") order: String = "issue_date.desc",
    ): Response<List<TransferCertificateDto>>

    @POST("rest/v1/transfer_certificates")
    suspend fun createTransferCertificate(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: TransferCertificateCreateDto,
    ): Response<List<TransferCertificateDto>>

    @PATCH("rest/v1/students")
    suspend fun promoteStudent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: StudentPromotionPatchDto,
    ): Response<List<StudentFullDto>>

    @GET("rest/v1/student_academic_records")
    suspend fun listStudentAcademicRecords(
        @Header("Authorization") bearerToken: String,
        @Query("student_id") studentFilter: String,
        @Query("select") select: String = "id,student_id,academic_year_id,status,remarks,academic_years(name),classes(name),sections(name)",
        @Query("order") order: String = "created_at.desc",
    ): Response<List<StudentAcademicRecordDto>>

    @POST("rest/v1/student_academic_records")
    suspend fun createStudentAcademicRecord(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation,resolution=merge-duplicates",
        @Body body: StudentAcademicRecordCreateDto,
    ): Response<List<StudentAcademicRecordDto>>

    // Teachers & Assignments
    @GET("rest/v1/teachers")
    suspend fun listTeachers(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,teacher_code,full_name,contact_number,email,address,qualification,joining_date,account_status",
        @Query("order") order: String = "full_name.asc",
    ): Response<List<TeacherFullDto>>

    @POST("rest/v1/teachers")
    suspend fun createTeacher(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: TeacherUpsertDto,
    ): Response<List<TeacherFullDto>>

    @PATCH("rest/v1/teachers")
    suspend fun updateTeacher(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: TeacherUpsertDto,
    ): Response<List<TeacherFullDto>>

    @GET("rest/v1/teacher_assignments")
    suspend fun listAllTeacherAssignments(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,teacher_id,academic_year_id,class_id,section_id,subject_id,is_class_teacher,academic_years(name),classes(name),sections(name),subjects(name)",
    ): Response<List<TeacherAssignmentFullDto>>

    @POST("rest/v1/teacher_assignments")
    suspend fun createTeacherAssignment(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: TeacherAssignmentCreateDto,
    ): Response<List<TeacherAssignmentFullDto>>

    @DELETE("rest/v1/teacher_assignments")
    suspend fun deleteTeacherAssignment(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
    ): Response<Unit>

    // Parents & Parent-Student Links
    @GET("rest/v1/parents")
    suspend fun listParents(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,full_name,mobile_number,email,address,emergency_contact",
        @Query("order") order: String = "full_name.asc",
    ): Response<List<ParentFullDto>>

    @POST("rest/v1/parents")
    suspend fun createParent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: ParentUpsertDto,
    ): Response<List<ParentFullDto>>

    @PATCH("rest/v1/parents")
    suspend fun updateParent(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: ParentUpsertDto,
    ): Response<List<ParentFullDto>>

    @GET("rest/v1/parent_students")
    suspend fun listAllParentStudents(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,parent_id,student_id,relationship,is_primary,students(id,admission_number,full_name,classes(name),sections(name))",
    ): Response<List<ParentStudentFullDto>>

    @POST("rest/v1/parent_students")
    suspend fun createParentStudentLink(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: ParentStudentCreateDto,
    ): Response<List<ParentStudentFullDto>>

    @DELETE("rest/v1/parent_students")
    suspend fun deleteParentStudentLink(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
    ): Response<Unit>

    @POST("rest/v1/audit_logs")
    suspend fun insertAuditLog(
        @Header("Authorization") bearerToken: String,
        @Body body: AuditLogCreateDto,
    ): Response<Unit>
}

object SupabasePhase2ClientFactory {
    fun create(): SupabasePhase2Api? {
        if (!SupabaseConfig.isConfigured) return null

        val apiKeyInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(apiKeyInterceptor)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(SupabaseConfig.url + "/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabasePhase2Api::class.java)
    }
}
