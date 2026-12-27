package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PkgDao {
    @Query("SELECT * FROM pkg_packages ORDER BY displayTitle COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PkgEntity>>

    @Query("SELECT * FROM pkg_packages WHERE uriString = :uriString LIMIT 1")
    fun observeByUri(uriString: String): Flow<PkgEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PkgEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PkgEntity)

    @Query("UPDATE pkg_packages SET coverArtPath = :coverPath, coverSource = :source WHERE uriString = :uriString")
    suspend fun updateCoverArt(uriString: String, coverPath: String?, source: String)

    @Query("DELETE FROM pkg_packages WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM pkg_packages")
    suspend fun clearAll()
}
