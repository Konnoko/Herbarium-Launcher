package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SeedbedDao {
    // Pages
    @Query("SELECT * FROM launcher_pages ORDER BY orderIndex ASC, id ASC")
    fun observePages(): Flow<List<LauncherPageEntity>>

    @Query("SELECT * FROM launcher_pages ORDER BY orderIndex ASC, id ASC")
    suspend fun getPagesOnce(): List<LauncherPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: LauncherPageEntity): Long

    @Update
    suspend fun updatePage(page: LauncherPageEntity)

    @Delete
    suspend fun deletePage(page: LauncherPageEntity)

    // Home & Dock Items
    @Query("SELECT * FROM home_items ORDER BY id ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getHomeItemsOnce(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE id = :id LIMIT 1")
    suspend fun getHomeItemById(id: Long): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE folderId = :folderId LIMIT 1")
    suspend fun getHomeItemByFolderId(folderId: Long): HomeItemEntity?

    @Query("DELETE FROM home_items WHERE folderId = :folderId")
    suspend fun deleteHomeItemsByFolderId(folderId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Update
    suspend fun updateHomeItem(item: HomeItemEntity)

    @Update
    suspend fun updateHomeItems(items: List<HomeItemEntity>)

    @Delete
    suspend fun deleteHomeItem(item: HomeItemEntity)

    @Query("UPDATE home_items SET sendToBack = :sendToBack WHERE id = :itemId")
    suspend fun updateItemSendToBack(itemId: Long, sendToBack: Boolean)

    // Folders
    @Query("SELECT * FROM folders ORDER BY orderIndex ASC, id ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    // Folder items
    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, orderIndex ASC, id ASC")
    fun observeFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY orderIndex ASC, id ASC")
    suspend fun getFolderItemsOnce(folderId: Long): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItem(item: FolderItemEntity): Long

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun removeAppFromFolder(folderId: Long, packageName: String)

    @Query("DELETE FROM launcher_pages")
    suspend fun deleteAllPages()

    @Query("DELETE FROM home_items")
    suspend fun deleteAllHomeItems()

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM folder_items")
    suspend fun deleteAllFolderItems()

    // App Overrides (labels, shapes, hidden state, launch history)
    @Query("SELECT * FROM app_overrides")
    fun observeAppOverrides(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppOverride(packageName: String): AppOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppOverride(override: AppOverrideEntity)

    // Bluetooth Device Overrides (custom alias & icon category)
    @Query("SELECT * FROM bluetooth_device_overrides")
    fun observeBluetoothOverrides(): Flow<List<BluetoothDeviceOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBluetoothOverride(override: BluetoothDeviceOverrideEntity)

    @Query("DELETE FROM bluetooth_device_overrides WHERE address = :address")
    suspend fun deleteBluetoothOverride(address: String)
}
