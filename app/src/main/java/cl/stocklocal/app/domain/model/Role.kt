package cl.stocklocal.app.domain.model

/** Acciones que un rol puede realizar. La UI y los ViewModels consultan permisos, nunca el nombre del rol. */
enum class Permission {
    VIEW_PRODUCTS,
    MANAGE_PRODUCTS,
    DELETE_PRODUCTS,
    MOVE_STOCK,
    VIEW_DISPATCHES,
    CREATE_DISPATCHES,
    CANCEL_DISPATCHES,
    DELIVER_DISPATCHES,
    DELETE_DISPATCHES,
    MANAGE_USERS
}

/**
 * Rol de usuario. Clase abstracta con una subclase por rol (herencia); cada una define
 * sus permisos (polimorfismo: `role.can(x)` se comporta distinto según el rol concreto).
 */
abstract class Role(val code: String, val label: String) {
    protected abstract val permissions: Set<Permission>

    fun can(permission: Permission): Boolean = permission in permissions

    open fun description(): String = "$label (${permissions.size} permisos)"

    override fun equals(other: Any?): Boolean = other is Role && other.code == code
    override fun hashCode(): Int = code.hashCode()
    override fun toString(): String = code

    companion object {
        val all: List<Role> by lazy { listOf(AdminRole, WarehouseRole, SalesRole, CourierRole) }

        fun fromCode(code: String): Role =
            all.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
                ?: throw UnknownRoleException(code)
    }
}

object AdminRole : Role("ADMIN", "Administrador") {
    override val permissions: Set<Permission> = Permission.entries.toSet()
    override fun description() = "Administrador: acceso total, gestiona usuarios y catálogo"
}

object WarehouseRole : Role("BODEGUERO", "Bodeguero") {
    override val permissions: Set<Permission> = setOf(
        Permission.VIEW_PRODUCTS, Permission.MANAGE_PRODUCTS, Permission.MOVE_STOCK, Permission.VIEW_DISPATCHES
    )
    override fun description() = "Bodeguero: administra productos y movimientos de stock"
}

object SalesRole : Role("VENDEDOR", "Vendedor") {
    override val permissions: Set<Permission> = setOf(
        Permission.VIEW_PRODUCTS, Permission.VIEW_DISPATCHES,
        Permission.CREATE_DISPATCHES, Permission.CANCEL_DISPATCHES
    )
    override fun description() = "Vendedor: consulta stock y crea despachos"
}

object CourierRole : Role("REPARTIDOR", "Repartidor") {
    override val permissions: Set<Permission> = setOf(Permission.VIEW_DISPATCHES, Permission.DELIVER_DISPATCHES)
    override fun description() = "Repartidor: ve sus despachos y confirma entregas"
}
