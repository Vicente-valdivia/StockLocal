package cl.stocklocal.inventory

import cl.stocklocal.common.AuthUser
import cl.stocklocal.common.RequireRoles
import cl.stocklocal.common.Role
import cl.stocklocal.common.StockItemResult
import cl.stocklocal.common.StockOpRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/products")
class ProductController(private val service: InventoryService) {

    @GetMapping
    @RequireRoles(Role.ADMIN, Role.BODEGUERO, Role.VENDEDOR)
    fun list(): List<ProductDto> = service.list()

    @GetMapping("/{id}")
    @RequireRoles(Role.ADMIN, Role.BODEGUERO, Role.VENDEDOR)
    fun get(@PathVariable id: Long): ProductDto = service.get(id)

    @PostMapping
    @RequireRoles(Role.ADMIN, Role.BODEGUERO)
    @ResponseStatus(HttpStatus.CREATED)
    fun create(user: AuthUser, @Valid @RequestBody req: ProductRequest): ProductDto = service.create(req, user)

    @PutMapping("/{id}")
    @RequireRoles(Role.ADMIN, Role.BODEGUERO)
    fun update(@PathVariable id: Long, @Valid @RequestBody req: ProductRequest): ProductDto = service.update(id, req)

    @DeleteMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) = service.delete(id)

    @PostMapping("/{id}/movements")
    @RequireRoles(Role.ADMIN, Role.BODEGUERO)
    @ResponseStatus(HttpStatus.CREATED)
    fun move(user: AuthUser, @PathVariable id: Long, @Valid @RequestBody req: MovementRequest): ProductDto =
        service.move(id, req, user)

    @GetMapping("/{id}/movements")
    @RequireRoles(Role.ADMIN, Role.BODEGUERO)
    fun movements(@PathVariable id: Long): List<MovementDto> = service.movementsOf(id)
}

@RestController
@RequestMapping("/movements")
class MovementController(private val service: InventoryService) {
    @GetMapping("/recent")
    @RequireRoles(Role.ADMIN, Role.BODEGUERO)
    fun recent(@RequestParam(defaultValue = "20") limit: Int): List<MovementDto> = service.recentMovements(limit)
}

/** Endpoints que consume dispatch-service (reenvía el token del usuario que crea el despacho). */
@RestController
@RequestMapping("/stock")
class StockController(private val service: InventoryService) {

    @PostMapping("/discount")
    @RequireRoles(Role.ADMIN, Role.VENDEDOR)
    fun discount(user: AuthUser, @Valid @RequestBody req: StockOpRequest): List<StockItemResult> =
        service.discount(req, user)

    @PostMapping("/restore")
    @RequireRoles(Role.ADMIN, Role.VENDEDOR)
    fun restore(user: AuthUser, @Valid @RequestBody req: StockOpRequest): List<StockItemResult> =
        service.restore(req, user)
}
