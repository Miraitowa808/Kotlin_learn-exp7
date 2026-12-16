package com.example.inspectionlab4

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Insert
    suspend fun insertAll(points: List<TrackPoint>)

    @Query("SELECT * FROM track_points ORDER BY sessionId DESC, id ASC")
    fun observeAll(): Flow<List<TrackPoint>>

    @Query("SELECT COALESCE(MAX(sessionId), 0) FROM track_points")
    suspend fun maxSessionId(): Long

    @Query("DELETE FROM track_points")
    suspend fun clearAll()
}