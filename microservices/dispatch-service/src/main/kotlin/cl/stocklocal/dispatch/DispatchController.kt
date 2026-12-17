package cl.stocklocal.dispatch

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
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/dispatches")
class DispatchController(private val service: DispatchService) {

    @GetMapping
    @RequireRoles
    fun list(user: AuthUser, @RequestParam(required = false) status: String?): List<DispatchDto> =
        service.list(user, status)

    // Ruta fija declarada antes que "/{id}" para evitar ambigüedad.
    @GetMapping("/summary")
    @RequireRoles
    fun summary(user: AuthUser): SummaryDto = service.summary(user)

    @GetMapping("/{id}")
    @RequireRoles
    fun get(user: AuthUser, @PathVariable id: Long): DispatchDto = service.get(user, id)

    @PostMapping
    @RequireRoles(Role.ADMIN, Role.VENDEDOR)
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        user: AuthUser,
        @RequestHeader("Authorization") authHeader: String,
        @Valid @RequestBody req: CreateDispatchRequest
    ): DispatchDto = service.create(user, authHeader, req)

    @PutMapping("/{id}")
    @RequireRoles(Role.ADMIN, Role.VENDEDOR)
    fun update(user: AuthUser, @PathVariable id: Long, @Valid @RequestBody req: UpdateDispatchRequest): DispatchDto =
        service.update(user, id, req)

    @PutMapping("/{id}/status")
    @RequireRoles(Role.ADMIN, Role.VENDEDOR, Role.REPARTIDOR)
    fun changeStatus(
        user: AuthUser,
        @RequestHeader("Authorization") authHeader: String,
        @PathVariable id: Long,
        @Valid @RequestBody req: StatusRequest
    ): DispatchDto = service.changeStatus(user, authHeader, id, req)

    @DeleteMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) = service.delete(id)
}
