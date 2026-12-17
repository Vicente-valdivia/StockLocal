package cl.stocklocal.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import cl.stocklocal.app.domain.model.DispatchItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Long,
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?
)

@Entity(tableName = "dispatches")
data class DispatchEntity(
    @PrimaryKey val id: Long,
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
    val deliveredAt: String?,
    val deliveryPhotoBase64: String?,
    val deliveryLat: Double?,
    val deliveryLng: Double?,
    val itemsJson: String
)

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromItems(value: List<DispatchItem>): String = gson.toJson(value)

    @TypeConverter
    fun toItems(value: String): List<DispatchItem> {
        val type = object : TypeToken<List<DispatchItem>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    fun observeProduct(id: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products")
    suspend fun getProducts(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity)

    @Query("DELETE FROM products")
    suspend fun clearAll()
}

@Dao
interface DispatchDao {
    @Query("SELECT * FROM dispatches")
    fun observeDispatches(): Flow<List<DispatchEntity>>

    @Query("SELECT * FROM dispatches WHERE id = :id")
    fun observeDispatch(id: Long): Flow<DispatchEntity?>

    @Query("SELECT * FROM dispatches")
    suspend fun getDispatches(): List<DispatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(dispatches: List<DispatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dispatch: DispatchEntity)

    @Query("DELETE FROM dispatches")
    suspend fun clearAll()
}

@Database(entities = [ProductEntity::class, DispatchEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun dispatchDao(): DispatchDao
}
