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

interface SupabasePhase3Api {

    @GET("rest/v1/teacher_assignments")
    suspend fun getAssignmentsForTeacher(
        @Header("Authorization") bearerToken: String,
        @Query("teacher_id") teacherFilter: String,
        @Query("select") select: String = "id,teacher_id,academic_year_id,class_id,section_id,subject_id,is_class_teacher,classes(name),sections(name),subjects(name)",
    ): Response<List<TeacherScopedAssignmentDto>>

    @GET("rest/v1/students")
    suspend fun getStudentsForSections(
        @Header("Authorization") bearerToken: String,
        @Query("section_id") sectionInFilter: String,
        @Query("is_archived") archivedFilter: String = "eq.false",
        @Query("select") select: String = "id,admission_number,full_name,class_id,section_id",
        @Query("order") order: String = "full_name.asc",
    ): Response<List<TeacherScopedStudentDto>>

    @GET("rest/v1/attendance")
    suspend fun getAttendanceBySectionAndDate(
        @Header("Authorization") bearerToken: String,
        @Query("section_id") sectionFilter: String,
        @Query("attendance_date") dateFilter: String,
        @Query("select") select: String = "id,student_id,section_id,academic_year_id,attendance_date,status,remarks,correction_history",
    ): Response<List<AttendanceRecordDto>>

    @GET("rest/v1/attendance")
    suspend fun getAttendanceBySection(
        @Header("Authorization") bearerToken: String,
        @Query("section_id") sectionFilter: String,
        @Query("select") select: String = "id,student_id,section_id,academic_year_id,attendance_date,status,remarks,correction_history",
        @Query("order") order: String = "attendance_date.desc",
    ): Response<List<AttendanceRecordDto>>

    @POST("rest/v1/attendance")
    suspend fun upsertAttendance(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "student_id,attendance_date",
        @Body body: List<AttendanceUpsertDto>,
    ): Response<List<AttendanceRecordDto>>

    @GET("rest/v1/homework")
    suspend fun listTeacherHomework(
        @Header("Authorization") bearerToken: String,
        @Query("teacher_id") teacherFilter: String,
        @Query("select") select: String = "id,teacher_id,academic_year_id,class_id,section_id,subject_id,title,description,due_date,attachment_url,created_at,classes(name),sections(name),subjects(name)",
        @Query("order") order: String = "due_date.desc",
    ): Response<List<HomeworkDto>>

    @POST("rest/v1/homework")
    suspend fun createHomework(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: HomeworkUpsertDto,
    ): Response<List<HomeworkDto>>

    @PATCH("rest/v1/homework")
    suspend fun updateHomework(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body body: HomeworkUpsertDto,
    ): Response<List<HomeworkDto>>

    @DELETE("rest/v1/homework")
    suspend fun deleteHomework(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
    ): Response<Unit>

    @GET("rest/v1/examinations")
    suspend fun listExaminations(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,academic_year_id,name,start_date,end_date,is_result_approved",
        @Query("order") order: String = "start_date.desc",
    ): Response<List<ExaminationDto>>

    @GET("rest/v1/exam_subjects")
    suspend fun listExamSubjects(
        @Header("Authorization") bearerToken: String,
        @Query("examination_id") examFilter: String,
        @Query("select") select: String = "id,examination_id,class_id,subject_id,exam_date,max_marks,passing_marks,classes(name),subjects(name)",
    ): Response<List<ExamSubjectDto>>

    @GET("rest/v1/marks")
    suspend fun listMarksForExamSubject(
        @Header("Authorization") bearerToken: String,
        @Query("exam_subject_id") examSubjectFilter: String,
        @Query("select") select: String = "id,exam_subject_id,student_id,obtained_marks,is_absent,grade,remarks",
    ): Response<List<MarkDto>>

    @POST("rest/v1/marks")
    suspend fun upsertMarks(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "exam_subject_id,student_id",
        @Body body: List<MarkUpsertDto>,
    ): Response<List<MarkDto>>

    @GET("rest/v1/school_settings")
    suspend fun getGradeScaleConfig(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "grade_scale_config",
        @Query("limit") limit: Int = 1,
    ): Response<List<SchoolGradeConfigDto>>
}

object SupabasePhase3ClientFactory {
    fun create(): SupabasePhase3Api? {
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
            .create(SupabasePhase3Api::class.java)
    }
}
