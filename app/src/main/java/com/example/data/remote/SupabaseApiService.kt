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
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabaseApiService {

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body request: PasswordSignInRequest,
    ): Response<SupabaseAuthResponseDto>

    @PUT("auth/v1/user")
    suspend fun updateUserPassword(
        @Header("Authorization") bearerToken: String,
        @Body request: UpdateUserPasswordRequest,
    ): Response<SupabaseAuthUserDto>

    @POST("auth/v1/otp")
    suspend fun requestPhoneRecoveryOtp(
        @Body request: PhoneRecoveryOtpRequest,
    ): Response<Unit>

    @POST("auth/v1/verify")
    suspend fun verifyPhoneRecoveryOtp(
        @Body request: PhoneRecoveryVerifyRequest,
    ): Response<SupabaseAuthResponseDto>

    @POST("auth/v1/logout")
    suspend fun signOut(
        @Header("Authorization") bearerToken: String,
    ): Response<Unit>

    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Query("select") select: String = "id,full_name,email,phone,is_active",
    ): Response<List<ProfileDto>>

    @GET("rest/v1/user_roles")
    suspend fun getUserRoles(
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "user_id,role",
    ): Response<List<UserRoleDto>>

    @GET("rest/v1/school_settings")
    suspend fun getSchoolSettings(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "school_name,principal_name,currency_symbol",
        @Query("limit") limit: Int = 1,
    ): Response<List<SchoolSettingsDto>>

    @GET("rest/v1/academic_years")
    suspend fun getActiveAcademicYears(
        @Header("Authorization") bearerToken: String,
        @Query("is_active") isActiveFilter: String = "eq.true",
        @Query("select") select: String = "id,name,is_active",
        @Query("limit") limit: Int = 1,
    ): Response<List<AcademicYearDto>>

    @GET("rest/v1/students")
    suspend fun getStudentsCount(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "count=exact",
        @Query("is_archived") archivedFilter: String = "eq.false",
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1,
    ): Response<List<IdOnlyDto>>

    @GET("rest/v1/teachers")
    suspend fun getTeachersCount(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "count=exact",
        @Query("account_status") statusFilter: String = "eq.active",
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1,
    ): Response<List<IdOnlyDto>>

    @GET("rest/v1/classes")
    suspend fun getClassesCount(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "count=exact",
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1,
    ): Response<List<IdOnlyDto>>

    @GET("rest/v1/attendance")
    suspend fun getAttendanceByDate(
        @Header("Authorization") bearerToken: String,
        @Query("attendance_date") dateFilter: String,
        @Query("select") select: String = "status",
    ): Response<List<AttendanceStatusDto>>

    @GET("rest/v1/student_fee_accounts")
    suspend fun getFeeAccounts(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "total_fee_inr,discount_inr,paid_inr",
    ): Response<List<StudentFeeAccountDto>>

    @GET("rest/v1/announcements")
    suspend fun getAnnouncements(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,title,body,target_role,published_at",
        @Query("order") order: String = "published_at.desc",
        @Query("limit") limit: Int = 10,
    ): Response<List<AnnouncementDto>>

    @GET("rest/v1/audit_logs")
    suspend fun getRecentAuditLogs(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,action,entity_type,created_at",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 8,
    ): Response<List<AuditLogDto>>

    @GET("rest/v1/teachers")
    suspend fun getTeacherByProfile(
        @Header("Authorization") bearerToken: String,
        @Query("profile_id") profileFilter: String,
        @Query("select") select: String = "id,teacher_code,full_name,qualification",
        @Query("limit") limit: Int = 1,
    ): Response<List<TeacherDto>>

    @GET("rest/v1/teacher_assignments")
    suspend fun getTeacherAssignments(
        @Header("Authorization") bearerToken: String,
        @Query("teacher_id") teacherFilter: String,
        @Query("select") select: String = "id,section_id,is_class_teacher,classes(name),sections(name),subjects(name)",
    ): Response<List<TeacherAssignmentDto>>

    @GET("rest/v1/parent_students")
    suspend fun getParentChildren(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "student_id,students(id,admission_number,full_name,classes(name),sections(name))",
    ): Response<List<ParentStudentLinkDto>>

    @GET("rest/v1/notifications")
    suspend fun getUnreadNotificationsCount(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "count=exact",
        @Query("is_read") readFilter: String = "eq.false",
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1,
    ): Response<List<IdOnlyDto>>
}

object SupabaseClientFactory {
    fun create(): SupabaseApiService? {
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

        val baseUrl = SupabaseConfig.url + "/"

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }
}
