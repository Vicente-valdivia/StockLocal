package cl.stocklocal.app.data.repository

import cl.stocklocal.app.data.local.AppDatabase
import cl.stocklocal.app.data.local.SessionStore
import cl.stocklocal.app.data.mapper.toDomain
import cl.stocklocal.app.data.remote.AuthApi
import cl.stocklocal.app.data.remote.LoginRequest
import cl.stocklocal.app.data.remote.RecoverRequest
import cl.stocklocal.app.data.remote.RegisterRequest
import cl.stocklocal.app.data.remote.ResetRequest
import cl.stocklocal.app.data.remote.RoleRequest
import cl.stocklocal.app.data.remote.UpdateProfileRequest
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.AppException
import cl.stocklocal.app.domain.model.Courier
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.model.RecoveryInfo
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
    private val database: AppDatabase
) : AuthRepository {

    override val session: Flow<Session?> = sessionStore.session

    private suspend fun <T> safe(call: suspend () -> T): T {
        return try {
            call()
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            val msg = try {
                val json = com.google.gson.JsonParser.parseString(errorBody).asJsonObject
                json.get("message")?.asString ?: "Error del servidor (${e.code()})"
            } catch (_: Exception) {
                "Error del servidor (${e.code()})"
            }
            throw ApiError(e.code(), msg)
        } catch (e: java.io.IOException) {
            throw NetworkException("Sin conexión o servidor no disponible", e)
        } catch (e: AppException) {
            throw e
        } catch (e: Exception) {
            throw NetworkException(e.localizedMessage ?: "Error de red", e)
        }
    }

    override suspend fun login(email: String, password: String): Session = safe {
        val res = authApi.login(LoginRequest(email, password))
        val user = res.user.toDomain()
        val session = Session(res.token, user)
        sessionStore.saveSession(res.token, user)
        session
    }

    override suspend fun register(name: String, email: String, password: String): Session = safe {
        val res = authApi.register(RegisterRequest(name, email, password))
        val user = res.user.toDomain()
        val session = Session(res.token, user)
        sessionStore.saveSession(res.token, user)
        session
    }

    override suspend fun requestRecovery(email: String): RecoveryInfo = safe {
        val res = authApi.requestRecovery(RecoverRequest(email))
        RecoveryInfo(res.message, res.demoCode)
    }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): Unit = safe {
        authApi.resetPassword(ResetRequest(email, code, newPassword))
    }

    override suspend fun updateProfile(name: String, phone: String?): User = safe {
        val dto = authApi.updateProfile(UpdateProfileRequest(name, phone))
        val user = dto.toDomain()
        sessionStore.updateProfile(user.name, user.phone)
        user
    }

    override suspend fun logout() {
        try {
            sessionStore.clearSession()
            database.clearAllTables()
        } catch (_: Exception) {}
    }

    override suspend fun users(): List<User> = safe {
        authApi.getUsers().map { it.toDomain() }
    }

    override suspend fun changeRole(userId: Long, role: Role): User = safe {
        authApi.changeRole(userId, RoleRequest(role.code)).toDomain()
    }

    override suspend fun deleteUser(userId: Long): Unit = safe {
        authApi.deleteUser(userId)
    }

    override suspend fun couriers(): List<Courier> = safe {
        authApi.getCouriers().map { Courier(it.id, it.name) }
    }
}
