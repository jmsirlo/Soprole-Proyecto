package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun getAllProducts(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Query("DELETE FROM products WHERE codigo = :codigo")
    suspend fun deleteProduct(codigo: String)

    @Query("UPDATE products SET cajas = 0, und = 0, venc = '', pinned = 0, isModified = 0, deltaCajas = 1, deltaUnd = 1")
    suspend fun resetAll()

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getCount(): Int
}
