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

interface SupabasePhase5And6Api {

    @GET("rest/v1/fee_categories")
    suspend fun listFeeCategories(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,name,description",
        @Query("order") order: String = "name.asc",
    ): Response<List<FeeCategoryDto>>

    @POST("rest/v1/fee_categories")
    suspend fun createFeeCategory(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: FeeCategoryInsertDto,
    ): Response<List<FeeCategoryDto>>

    @GET("rest/v1/fee_structures")
    suspend fun listFeeStructures(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,academic_year_id,class_id,fee_category_id,amount_inr,due_date,academic_years(name),classes(name),fee_categories(name)",
        @Query("order") order: String = "created_at.desc",
    ): Response<List<FeeStructureFullDto>>

    @POST("rest/v1/fee_structures")
    suspend fun upsertFeeStructure(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "academic_year_id,class_id,fee_category_id",
        @Body body: FeeStructureUpsertDto,
    ): Response<List<FeeStructureFullDto>>

    @GET("rest/v1/student_fee_accounts")
    suspend fun listStudentFeeAccounts(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,student_id,academic_year_id,total_fee_inr,discount_inr,paid_inr,students(id,admission_number,full_name,class_id,classes(name),sections(name)),academic_years(name)",
        @Query("order") order: String = "updated_at.desc",
    ): Response<List<StudentFeeAccountFullDto>>

    @POST("rest/v1/student_fee_accounts")
    suspend fun upsertStudentFeeAccount(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "student_id,academic_year_id",
        @Body body: StudentFeeAccountUpsertDto,
    ): Response<List<StudentFeeAccountFullDto>>

    @GET("rest/v1/payments")
    suspend fun listPayments(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,student_fee_account_id,student_id,amount_inr,payment_method,payment_mode,status,paid_at,notes,students(id,admission_number,full_name,class_id,classes(name),sections(name)),receipts(receipt_number,issued_at),payment_gateway_transactions(gateway_order_id,gateway_payment_id,signature_verified)",
        @Query("order") order: String = "paid_at.desc",
    ): Response<List<PaymentFullDto>>

    @POST("rest/v1/rpc/record_offline_fee_payment")
    suspend fun recordOfflineFeePayment(
        @Header("Authorization") bearerToken: String,
        @Body body: RecordOfflinePaymentRpcRequest,
    ): Response<List<RecordOfflinePaymentRpcResponse>>

    @POST("rest/v1/rpc/refund_fee_payment")
    suspend fun refundFeePayment(
        @Header("Authorization") bearerToken: String,
        @Body body: RefundPaymentRpcRequest,
    ): Response<Unit>

    @POST("rest/v1/payments")
    suspend fun createPendingOnlinePayment(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: OnlinePaymentInsertDto,
    ): Response<List<PaymentFullDto>>

    @POST("rest/v1/payment_gateway_transactions")
    suspend fun createGatewayOrderRecord(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: GatewayTxInsertDto,
    ): Response<List<GatewayTxSummaryDto>>

    @POST("functions/v1/verify-payment-gateway")
    suspend fun verifyOnlineGatewayPayment(
        @Header("Authorization") bearerToken: String,
        @Body body: VerifyGatewayRequestDto,
    ): Response<VerifyGatewayResponseDto>

    @GET("rest/v1/school_settings")
    suspend fun getFullSchoolSettings(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,school_name,principal_name,medium,currency_code,currency_symbol,address,phone,email,grade_scale_config",
        @Query("limit") limit: Int = 1,
    ): Response<List<SchoolSettingsFullDto>>

    @PATCH("rest/v1/school_settings")
    suspend fun updateSchoolSettings(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Body body: SchoolSettingsUpdateDto,
    ): Response<Unit>

    @PATCH("rest/v1/school_settings")
    suspend fun updatePrincipalName(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Body body: PrincipalNamePatchDto,
    ): Response<Unit>

    @POST("rest/v1/announcements")
    suspend fun createAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: AnnouncementInsertDto,
    ): Response<List<AnnouncementDto>>

    @GET("rest/v1/user_roles")
    suspend fun listUserRolesWithProfiles(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,user_id,role,profiles(id,full_name,email,phone,is_active)",
    ): Response<List<UserRolePermissionDto>>

    @PATCH("rest/v1/user_roles")
    suspend fun updateUserRole(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Body body: UserRoleUpdateDto,
    ): Response<Unit>

    @PATCH("rest/v1/profiles")
    suspend fun updateProfileActive(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Body body: ProfileActivePatchDto,
    ): Response<Unit>

    @GET("rest/v1/timetables")
    suspend fun listAllTimetables(
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "id,day_of_week,period_number,start_time,end_time,classes(name),sections(name),subjects(name),teachers(full_name)",
        @Query("order") order: String = "day_of_week.asc,period_number.asc",
    ): Response<List<TimetableDto>>

    @POST("rest/v1/timetables")
    suspend fun insertTimetableSlot(
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: TimetableInsertDto,
    ): Response<List<TimetableDto>>

    @DELETE("rest/v1/timetables")
    suspend fun deleteTimetableSlot(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
    ): Response<Unit>
}

object SupabasePhase5And6ClientFactory {
    fun create(): SupabasePhase5And6Api? {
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
            .create(SupabasePhase5And6Api::class.java)
    }
}
