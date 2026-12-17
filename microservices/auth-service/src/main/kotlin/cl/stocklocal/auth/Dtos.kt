package cl.stocklocal.auth

import cl.stocklocal.common.Role
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

private const val PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$"
private const val PASSWORD_MSG = "La contraseña debe tener entre 8 y 64 caracteres, con letras y números"

data class RegisterRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
    val name: String,
    @field:NotBlank(message = "El correo es obligatorio")
    @field:Email(message = "Correo inválido")
    val email: String,
    @field:Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG)
    val password: String
)

data class LoginRequest(
    @field:NotBlank(message = "El correo es obligatorio") val email: String,
    @field:NotBlank(message = "La contraseña es obligatoria") val password: String
)

data class RecoverRequest(
    @field:NotBlank(message = "El correo es obligatorio")
    @field:Email(message = "Correo inválido")
    val email: String
)

data class RecoverResponse(val message: String, val code: String? = null)

data class ResetRequest(
    @field:NotBlank @field:Email val email: String,
    @field:NotBlank(message = "El código es obligatorio") val code: String,
    @field:Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG) val newPassword: String
)

data class UpdateProfileRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
    val name: String,
    @field:Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "Teléfono inválido")
    val phone: String? = null
)

data class RoleRequest(@field:NotNull(message = "El rol es obligatorio") val role: Role?)

data class UserDto(val id: Long, val name: String, val email: String, val phone: String?, val role: String)

data class CourierDto(val id: Long, val name: String)

data class AuthResponse(val token: String, val user: UserDto)

data class MessageResponse(val message: String)

fun UserEntity.toDto() = UserDto(id, name, email, phone, role.name)
