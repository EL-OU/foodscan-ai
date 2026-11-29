package com.foodscan.ai.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Full product JSON (domain model) for offline access. */
@Entity(tableName = "cached_products")
data class CachedProductEntity(
    @PrimaryKey val barcode: String,
    val json: String,
    val fetchedAt: Long,
)

/** Lightweight summary used by lists (history, favorites, stats). */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val barcode: String,
    val name: String?,
    val brand: String?,
    val imageUrl: String?,
    val glutenStatus: String,
    val healthScore: Int?,
    val hasConflict: Boolean,
    val scannedAt: Long,
    val scanCount: Int,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val barcode: String,
    val name: String?,
    val brand: String?,
    val imageUrl: String?,
    val glutenStatus: String,
    val healthScore: Int?,
    val addedAt: Long,
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String?,
    val glutenStatus: String?,
    val checked: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM cached_products WHERE barcode = :barcode")
    suspend fun cached(barcode: String): CachedProductEntity?

    @Upsert
    suspend fun cache(entity: CachedProductEntity)

    @Query("DELETE FROM cached_products WHERE fetchedAt < :before AND barcode NOT IN (SELECT barcode FROM history) AND barcode NOT IN (SELECT barcode FROM favorites)")
    suspend fun prune(before: Long)

    // History
    @Query("SELECT * FROM history ORDER BY scannedAt DESC")
    fun history(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE barcode = :barcode")
    suspend fun historyItem(barcode: String): HistoryEntity?

    @Upsert
    suspend fun upsertHistory(entity: HistoryEntity)

    @Query("DELETE FROM history WHERE barcode = :barcode")
    suspend fun deleteHistory(barcode: String)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE barcode = :barcode)")
    fun isFavorite(barcode: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE barcode = :barcode")
    suspend fun removeFavorite(barcode: String)

    // Shopping list
    @Query("SELECT * FROM shopping_items ORDER BY checked ASC, addedAt DESC")
    fun shoppingItems(): Flow<List<ShoppingItemEntity>>

    @Insert
    suspend fun addShoppingItem(item: ShoppingItemEntity)

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShoppingItem(id: Long)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    suspend fun clearChecked()
}

@Database(
    entities = [CachedProductEntity::class, HistoryEntity::class, FavoriteEntity::class, ShoppingItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
