package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StorageDao {
    @Query("SELECT * FROM storage_items")
    fun getAllStorageItems(): Flow<List<StorageItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStorageItems(items: List<StorageItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStorageItem(item: StorageItem)

    @Update
    suspend fun updateStorageItem(item: StorageItem)

    @Query("DELETE FROM storage_items WHERE path = :path")
    suspend fun deleteStorageItem(path: String)

    @Query("DELETE FROM storage_items")
    suspend fun clearAllStorageItems()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeletedLog(log: DeletedLog)

    @Query("SELECT * FROM deleted_logs ORDER BY timestamp DESC")
    fun getAllDeletedLogs(): Flow<List<DeletedLog>>
}
