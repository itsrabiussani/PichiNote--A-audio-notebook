package com.pichipie.pichinote.data.repository

import com.pichipie.pichinote.data.db.CategoryDao
import com.pichipie.pichinote.data.model.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CategoryRepository(private val categoryDao: CategoryDao) {
    fun observeAll(): Flow<List<Category>> = categoryDao.observeAll()
    suspend fun getAll(): List<Category> = withContext(Dispatchers.IO) { categoryDao.getAll() }
    suspend fun insert(category: Category) = withContext(Dispatchers.IO) { categoryDao.insert(category) }
    suspend fun update(category: Category) = withContext(Dispatchers.IO) { categoryDao.update(category) }
    suspend fun delete(category: Category) = withContext(Dispatchers.IO) { categoryDao.delete(category) }
    suspend fun getById(id: String): Category? = withContext(Dispatchers.IO) { categoryDao.getById(id) }
    fun observeRecordingCount(categoryId: String): Flow<Int> = categoryDao.observeRecordingCount(categoryId)
}
