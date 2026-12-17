package cl.stocklocal.app.data.remote

import cl.stocklocal.app.BuildConfig
import cl.stocklocal.app.data.local.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// --- DTOs Remotos ---
data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String)
data class RecoverRequest(val email: String)
data class RecoverResponse(val message: String, val demoCode: String?)
data class ResetRequest(val email: String, val code: String, val newPassword: String)
data class UpdateProfileRequest(val name: String, val phone: String?)
data class RoleRequest(val role: String)
data class UserDto(val id: Long, val name: String, val email: String, val phone: String?, val role: String)
data class CourierDto(val id: Long, val name: String)
data class AuthResponse(val token: String, val user: UserDto)
data class MessageResponse(val message: String)

data class ProductRequest(
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?
)

data class ProductDto(
    val id: Long,
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?,
    val updatedAt: String
)

data class MovementRequest(val type: String, val quantity: Int, val note: String)
data class MovementDto(
    val id: Long,
    val productId: Long,
    val type: String,
    val quantity: Int,
    val previousStock: Int,
    val newStock: Int,
    val note: String,
    val userName: String,
    val createdAt: String
)

data class ItemRequest(val productId: Long, val quantity: Int)
data class CreateDispatchRequest(
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val courierId: Long?,
    val courierName: String?,
    val items: List<ItemRequest>
)
data class UpdateDispatchRequest(
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val courierId: Long?,
    val courierName: String?
)
data class StatusRequest(
    val status: String,
    val photoBase64: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)
data class DispatchItemDto(val productId: Long, val productName: String, val unitPrice: Int, val quantity: Int)
data class DispatchDto(
    val id: Long,
    val code: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val status: String,
    val courierId: Long?,
    val courierName: String?,
    val createdByName: String,
    val total: Long,
    val createdAt: String,
    val updatedAt: String,
    val deliveredAt: String?,
    val deliveryPhotoBase64: String?,
    val deliveryLat: Double?,
    val deliveryLng: Double?,
    val items: List<DispatchItemDto>
)
data class SummaryDto(
    val pending: Int,
    val inRoute: Int,
    val delivered: Int,
    val cancelled: Int,
    val deliveredAmount: Long
)

data class IndicatorItemDto(val codigo: String, val valor: Double)
data class IndicatorsDto(val dolar: IndicatorItemDto?, val uf: IndicatorItemDto?, val euro: IndicatorItemDto?)

// --- Interfaces Retrofit ---
interface AuthApi {
    @POST("auth/login") suspend fun login(@Body req: LoginRequest): AuthResponse
    @POST("auth/register") suspend fun register(@Body req: RegisterRequest): AuthResponse
    @POST("auth/recover/request") suspend fun requestRecovery(@Body req: RecoverRequest): RecoverResponse
    @POST("auth/recover/reset") suspend fun resetPassword(@Body req: ResetRequest): MessageResponse
    @GET("users/me") suspend fun getMe(): UserDto
    @PUT("users/me") suspend fun updateProfile(@Body req: UpdateProfileRequest): UserDto
    @GET("users/couriers") suspend fun getCouriers(): List<CourierDto>
    @GET("users") suspend fun getUsers(): List<UserDto>
    @PUT("users/{id}/role") suspend fun changeRole(@Path("id") id: Long, @Body req: RoleRequest): UserDto
    @DELETE("users/{id}") suspend fun deleteUser(@Path("id") id: Long): MessageResponse
}

interface InventoryApi {
    @GET("products") suspend fun getProducts(): List<ProductDto>
    @GET("products/{id}") suspend fun getProduct(@Path("id") id: Long): ProductDto
    @POST("products") suspend fun createProduct(@Body req: ProductRequest): ProductDto
    @PUT("products/{id}") suspend fun updateProduct(@Path("id") id: Long, @Body req: ProductRequest): ProductDto
    @DELETE("products/{id}") suspend fun deleteProduct(@Path("id") id: Long): Response<Void>
    @POST("products/{id}/movements") suspend fun registerMovement(@Path("id") id: Long, @Body req: MovementRequest): ProductDto
    @GET("products/{id}/movements") suspend fun getMovements(@Path("id") id: Long): List<MovementDto>
}

interface DispatchApi {
    @GET("dispatches") suspend fun getDispatches(): List<DispatchDto>
    @GET("dispatches/{id}") suspend fun getDispatch(@Path("id") id: Long): DispatchDto
    @POST("dispatches") suspend fun createDispatch(@Body req: CreateDispatchRequest): DispatchDto
    @PUT("dispatches/{id}") suspend fun updateDispatch(@Path("id") id: Long, @Body req: UpdateDispatchRequest): DispatchDto
    @PUT("dispatches/{id}/status") suspend fun updateStatus(@Path("id") id: Long, @Body req: StatusRequest): DispatchDto
    @DELETE("dispatches/{id}") suspend fun deleteDispatch(@Path("id") id: Long): Response<Void>
    @GET("dispatches/summary") suspend fun getSummary(): SummaryDto
}

interface IndicatorsApi {
    @GET("api") suspend fun getIndicators(): IndicatorsDto
}

// --- ApiFactory ---
class ApiFactory(private val sessionStore: SessionStore) {
    private val authInterceptor = Interceptor { chain ->
        val token = runBlocking { sessionStore.getToken() }
        val request = if (!token.isNullOrBlank()) {
            chain.request().newBuilder().addHeader("Authorization", "Bearer $token").build()
        } else {
            chain.request()
        }
        chain.proceed(request)
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val publicClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    val authApi: AuthApi = Retrofit.Builder()
        .baseUrl(BuildConfig.AUTH_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AuthApi::class.java)

    val inventoryApi: InventoryApi = Retrofit.Builder()
        .baseUrl(BuildConfig.INVENTORY_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(InventoryApi::class.java)

    val dispatchApi: DispatchApi = Retrofit.Builder()
        .baseUrl(BuildConfig.DISPATCH_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(DispatchApi::class.java)

    val indicatorsApi: IndicatorsApi = Retrofit.Builder()
        .baseUrl(BuildConfig.INDICATORS_URL)
        .client(publicClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(IndicatorsApi::class.java)
}
