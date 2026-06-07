package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val codigo: String,
    val category: String,
    val cajas: Int = 0,
    val und: Int = 0,
    val venc: String = "", // Format: "YYYY-MM-DD" or empty
    val vida: Int = 0,     // Lifespan in days
    val pinned: Boolean = false,
    val isModified: Boolean = false,
    val deltaCajas: Int = 1,
    val deltaUnd: Int = 1
)
