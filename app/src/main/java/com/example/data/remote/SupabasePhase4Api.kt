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
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabasePhase4Api {

    @GET("rest/v1/parent_students")
    suspend fun listLinkedChildrenDetails(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "student_id,students(id,admission_number,full_name,date_of_birth,gender,class_id,section_id,academic_year_id,admission_date,photo_url,address,emergency_contact,previous_school,is_archived,classes(name),sections(name),academic_years(name))",
    ): Response<List<ParentChildDetailLinkDto>>

    @GET("rest/v1/attendance")
    suspend fun getChildAttendance(
        @Header("Authorization") bearerToken: String,
        @Query("student_id") studentFilter: String,
        @Query("select") select: String = "id,student_id,section_id,academic_year_id,attendance_date,status,remarks,correction_history",
        @Query("order") order: String = "attendance_date.desc",
    ): Response<List<AttendanceRecordDto>>

    @GET("rest/v1/homework")
    suspend fun getSectionHomework(
        @Header("Authorization") bearerToken: String,
        @Query("section_id") sectionFilter: String,
        @Query("select") select: String = "id,teacher_id,academic_year_id,class_id,section_id,subject_id,title,description,due_date,attachment_url,created_at,classes(name),sections(name),subjects(name)",
        @Query("order") order: String = "due_date.desc",
    ): Response<List<HomeworkDto>>

    @GET("rest/v1/examinations")
    suspend fun listExaminations(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,academic_year_id,name,start_date,end_date,is_result_approved",
        @Query("order") order: String = "start_date.desc",
    ): Response<List<ExaminationDto>>

    @GET("rest/v1/exam_subjects")
    suspend fun listClassExamSubjects(
        @Header("Authorization") bearerToken: String,
        @Query("class_id") classFilter: String,
        @Query("select") select: String = "id,examination_id,class_id,subject_id,exam_date,max_marks,passing_marks,classes(name),subjects(name)",
    ): Response<List<ExamSubjectDto>>

    @GET("rest/v1/marks")
    suspend fun getStudentMarks(
        @Header("Authorization") bearerToken: String,
        @Query("student_id") studentFilter: String,
        @Query("select") select: String = "id,exam_subject_id,student_id,obtained_marks,is_absent,grade,remarks",
    ): Response<List<ParentExamMarkDto>>

    @GET("rest/v1/timetables")
    suspend fun getSectionTimetable(
        @Header("Authorization") bearerToken: String,
        @Query("section_id") sectionFilter: String,
        @Query("select") select: String = "id,day_of_week,period_number,start_time,end_time,classes(name),sections(name),subjects(name),teachers(full_name)",
        @Query("order") order: String = "day_of_week.asc,period_number.asc",
    ): Response<List<TimetableDto>>

    @GET("rest/v1/notifications")
    suspend fun listMyNotifications(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,event_type,title,message,is_read,created_at",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 30,
    ): Response<List<NotificationDto>>

    @PATCH("rest/v1/notifications")
    suspend fun markNotificationRead(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Body body: NotificationReadPatchDto,
    ): Response<Unit>

    @GET("rest/v1/notification_preferences")
    suspend fun getNotificationPreferences(
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userFilter: String,
        @Query("select") select: String = "user_id,in_app_enabled,sms_enabled,whatsapp_enabled,parental_consent_granted,consent_updated_at",
        @Query("limit") limit: Int = 1,
    ): Response<List<NotificationPreferencesDto>>

    @POST("rest/v1/notification_preferences")
    suspend fun upsertNotificationPreferences(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "user_id",
        @Body body: NotificationPreferencesDto,
    ): Response<List<NotificationPreferencesDto>>
}

object SupabasePhase4ClientFactory {
    fun create(): SupabasePhase4Api? {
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
            .create(SupabasePhase4Api::class.java)
    }
}
