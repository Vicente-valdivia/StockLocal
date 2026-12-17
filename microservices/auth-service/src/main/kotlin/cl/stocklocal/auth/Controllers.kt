package cl.stocklocal.auth

import cl.stocklocal.common.AuthUser
import cl.stocklocal.common.RequireRoles
import cl.stocklocal.common.Role
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(private val service: AuthService) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody req: RegisterRequest): AuthResponse = service.register(req)

    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): AuthResponse = service.login(req)

    @PostMapping("/recover/request")
    fun requestRecovery(@Valid @RequestBody req: RecoverRequest): RecoverResponse = service.requestRecovery(req)

    @PostMapping("/recover/reset")
    fun reset(@Valid @RequestBody req: ResetRequest): MessageResponse = service.resetPassword(req)
}

@RestController
@RequestMapping("/users")
class UserController(private val service: AuthService) {

    @GetMapping("/me")
    @RequireRoles
    fun me(user: AuthUser): UserDto = service.me(user)

    @PutMapping("/me")
    @RequireRoles
    fun updateMe(user: AuthUser, @Valid @RequestBody req: UpdateProfileRequest): UserDto =
        service.updateProfile(user, req)

    /** Lista de repartidores para asignar despachos (admin y vendedores). */
    @GetMapping("/couriers")
    @RequireRoles(Role.ADMIN, Role.VENDEDOR)
    fun couriers(): List<CourierDto> = service.couriers()

    @GetMapping
    @RequireRoles(Role.ADMIN)
    fun list(): List<UserDto> = service.listUsers()

    @PutMapping("/{id}/role")
    @RequireRoles(Role.ADMIN)
    fun changeRole(user: AuthUser, @PathVariable id: Long, @Valid @RequestBody req: RoleRequest): UserDto =
        service.changeRole(user, id, req.role!!)

    @DeleteMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(user: AuthUser, @PathVariable id: Long) = service.delete(user, id)
}
