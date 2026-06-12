package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ComplaintDao {
    @Query("SELECT * FROM complaints ORDER BY timestamp DESC")
    fun getAllComplaints(): Flow<List<Complaint>>

    @Query("SELECT * FROM complaints WHERE id = :id")
    fun getComplaintById(id: Int): Flow<Complaint?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: Complaint): Long

    @Query("UPDATE complaints SET status = :status, statusComment = :comment, resolvedAt = :resolvedAt WHERE id = :id")
    suspend fun updateComplaintStatus(id: Int, status: String, comment: String, resolvedAt: Long?)

    @Delete
    suspend fun deleteComplaint(complaint: Complaint)
}
