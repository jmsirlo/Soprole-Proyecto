package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class ProductRepository(private val productDao: ProductDao) {

    val allProducts: Flow<List<Product>> = productDao.getAllProducts()

    suspend fun populateIfEmpty() {
        withContext(Dispatchers.IO) {
            val count = productDao.getCount()
            if (count == 0) {
                val list = mutableListOf<Product>()
                
                InitDataset.margarina.forEach { (code, life) ->
                    list.add(Product(codigo = code, category = "Margarina", vida = life))
                }
                
                InitDataset.uht.forEach { (code, life) ->
                    list.add(Product(codigo = code, category = "UHT", vida = life))
                }
                
                InitDataset.yogurt.forEach { (code, life) ->
                    list.add(Product(codigo = code, category = "Yogurt", vida = life))
                }
                
                productDao.insertProducts(list)
            }
        }
    }

    suspend fun insert(product: Product) {
        withContext(Dispatchers.IO) {
            productDao.insertProduct(product)
        }
    }

    suspend fun insertProducts(products: List<Product>) {
        withContext(Dispatchers.IO) {
            productDao.insertProducts(products)
        }
    }
    
    suspend fun update(product: Product) {
        withContext(Dispatchers.IO) {
            productDao.updateProduct(product)
        }
    }

    suspend fun delete(codigo: String) {
        withContext(Dispatchers.IO) {
            productDao.deleteProduct(codigo)
        }
    }

    suspend fun resetAll() {
        withContext(Dispatchers.IO) {
            productDao.resetAll()
        }
    }
}
