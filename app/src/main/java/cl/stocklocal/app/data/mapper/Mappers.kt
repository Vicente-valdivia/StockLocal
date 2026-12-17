package cl.stocklocal.app.data.mapper

import cl.stocklocal.app.data.local.DispatchEntity
import cl.stocklocal.app.data.local.ProductEntity
import cl.stocklocal.app.data.remote.DispatchDto
import cl.stocklocal.app.data.remote.MovementDto
import cl.stocklocal.app.data.remote.ProductDto
import cl.stocklocal.app.data.remote.UserDto
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchItem
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.StockMovement
import cl.stocklocal.app.domain.model.User
import com.google.gson.Gson

fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    email = email,
    phone = phone,
    role = Role.fromCode(role)
)

fun ProductDto.toDomain(): Product = Product(
    id = id,
    sku = sku,
    name = name,
    description = description,
    category = category,
    price = price,
    stock = stock,
    minStock = minStock,
    photoBase64 = photoBase64
)

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    sku = sku,
    name = name,
    description = description,
    category = category,
    price = price,
    stock = stock,
    minStock = minStock,
    photoBase64 = photoBase64
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    sku = sku,
    name = name,
    description = description,
    category = category,
    price = price,
    stock = stock,
    minStock = minStock,
    photoBase64 = photoBase64
)

fun DispatchDto.toDomain(): Dispatch = Dispatch(
    id = id,
    code = code,
    customerName = customerName,
    customerPhone = customerPhone,
    address = address,
    notes = notes,
    status = DispatchStatus.fromCode(status),
    courierId = courierId,
    courierName = courierName,
    createdByName = createdByName,
    total = total,
    createdAt = createdAt,
    deliveredAt = deliveredAt,
    deliveryPhotoBase64 = deliveryPhotoBase64,
    deliveryLat = deliveryLat,
    deliveryLng = deliveryLng,
    items = items.map { DispatchItem(it.productId, it.productName, it.unitPrice, it.quantity) }
)

private val gson = Gson()

fun DispatchEntity.toDomain(): Dispatch = Dispatch(
    id = id,
    code = code,
    customerName = customerName,
    customerPhone = customerPhone,
    address = address,
    notes = notes,
    status = DispatchStatus.fromCode(status),
    courierId = courierId,
    courierName = courierName,
    createdByName = createdByName,
    total = total,
    createdAt = createdAt,
    deliveredAt = deliveredAt,
    deliveryPhotoBase64 = deliveryPhotoBase64,
    deliveryLat = deliveryLat,
    deliveryLng = deliveryLng,
    items = try {
        val type = object : com.google.gson.reflect.TypeToken<List<DispatchItem>>() {}.type
        gson.fromJson<List<DispatchItem>>(itemsJson, type) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
)

fun Dispatch.toEntity(): DispatchEntity = DispatchEntity(
    id = id,
    code = code,
    customerName = customerName,
    customerPhone = customerPhone,
    address = address,
    notes = notes,
    status = status.code,
    courierId = courierId,
    courierName = courierName,
    createdByName = createdByName,
    total = total,
    createdAt = createdAt,
    deliveredAt = deliveredAt,
    deliveryPhotoBase64 = deliveryPhotoBase64,
    deliveryLat = deliveryLat,
    deliveryLng = deliveryLng,
    itemsJson = gson.toJson(items)
)

fun MovementDto.toDomain(): StockMovement = StockMovement(
    id = id,
    productId = productId,
    type = try { MovementType.fromCode(type) } catch (_: Exception) { cl.stocklocal.app.domain.model.Adjustment },
    quantity = quantity,
    previousStock = previousStock,
    newStock = newStock,
    note = note,
    userName = userName,
    createdAt = createdAt
)
