package cl.stocklocal.auth

import cl.stocklocal.common.ApiException
import cl.stocklocal.common.AuthUser
import cl.stocklocal.common.JwtService
import cl.stocklocal.common.Role
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.CommandLineRunner
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Instant

@Service
class AuthService(
    private val users: UserRepository,
    private val jwt: JwtService,
    @Value("\${stocklocal.dev-mode:false}") private val devMode: Boolean
) {
    private val encoder = BCryptPasswordEncoder()
    private val random = SecureRandom()

    /** El registro público crea siempre un VENDEDOR; el administrador puede cambiar el rol después. */
    @Transactional
    fun register(req: RegisterRequest): AuthResponse {
        val email = req.email.trim().lowercase()
        if (users.existsByEmail(email)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo")
        }
        val user = users.save(
            UserEntity(
                name = req.name.trim(),
                email = email,
                passwordHash = encoder.encode(req.password),
                role = Role.VENDEDOR
            )
        )
        return authResponse(user)
    }

    fun login(req: LoginRequest): AuthResponse {
        val user = users.findByEmail(req.email.trim().lowercase())
        // Mismo mensaje para correo inexistente y clave incorrecta (no revela qué cuentas existen).
        if (user == null || !encoder.matches(req.password, user.passwordHash)) {
            throw ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos")
        }
        return authResponse(user)
    }

    @Transactional
    fun requestRecovery(req: RecoverRequest): RecoverResponse {
        val generic = "Si el correo está registrado, recibirás un código de recuperación"
        val user = users.findByEmail(req.email.trim().lowercase()) ?: return RecoverResponse(generic)
        val code = (100000 + random.nextInt(900000)).toString()
        user.resetCode = encoder.encode(code)
        user.resetExpires = Instant.now().plusSeconds(15 * 60)
        users.save(user)
        // En producción aquí se enviaría un correo. En modo demo el código viaja en la respuesta.
        return RecoverResponse(generic, if (devMode) code else null)
    }

    @Transactional
    fun resetPassword(req: ResetRequest): MessageResponse {
        val invalid = ApiException(HttpStatus.BAD_REQUEST, "Código inválido o expirado")
        val user = users.findByEmail(req.email.trim().lowercase()) ?: throw invalid
        val hash = user.resetCode
        val expires = user.resetExpires
        if (hash == null || expires == null || expires.isBefore(Instant.now()) ||
            !encoder.matches(req.code.trim(), hash)
        ) throw invalid
        user.passwordHash = encoder.encode(req.newPassword)
        user.resetCode = null
        user.resetExpires = null
        users.save(user)
        return MessageResponse("Contraseña actualizada correctamente")
    }

    fun me(auth: AuthUser): UserDto = find(auth.id).toDto()

    @Transactional
    fun updateProfile(auth: AuthUser, req: UpdateProfileRequest): UserDto {
        val user = find(auth.id)
        user.name = req.name.trim()
        user.phone = req.phone?.trim()?.ifBlank { null }
        return users.save(user).toDto()
    }

    fun listUsers(): List<UserDto> = users.findAll().sortedBy { it.name.lowercase() }.map { it.toDto() }

    fun couriers(): List<CourierDto> =
        users.findByRole(Role.REPARTIDOR).sortedBy { it.name.lowercase() }.map { CourierDto(it.id, it.name) }

    @Transactional
    fun changeRole(auth: AuthUser, id: Long, role: Role): UserDto {
        if (auth.id == id) throw ApiException(HttpStatus.BAD_REQUEST, "No puedes cambiar tu propio rol")
        val user = find(id)
        user.role = role
        return users.save(user).toDto()
    }

    @Transactional
    fun delete(auth: AuthUser, id: Long) {
        if (auth.id == id) throw ApiException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta")
        users.delete(find(id))
    }

    private fun find(id: Long): UserEntity =
        users.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado") }

    private fun authResponse(user: UserEntity) =
        AuthResponse(jwt.create(AuthUser(user.id, user.name, user.role)), user.toDto())
}

/** Crea usuarios de demostración (uno por rol) la primera vez que arranca el servicio. */
@Component
class DemoDataSeeder(private val users: UserRepository) : CommandLineRunner {
    override fun run(vararg args: String?) {
        if (users.count() > 0) return
        val encoder = BCryptPasswordEncoder()
        fun seed(name: String, email: String, role: Role) =
            users.save(UserEntity(name = name, email = email, passwordHash = encoder.encode("Clave1234"), role = role))
        seed("Administrador Demo", "admin@stocklocal.cl", Role.ADMIN)
        seed("Bodeguero Demo", "bodega@stocklocal.cl", Role.BODEGUERO)
        seed("Vendedor Demo", "ventas@stocklocal.cl", Role.VENDEDOR)
        seed("Repartidor Demo", "reparto@stocklocal.cl", Role.REPARTIDOR)
    }
}
