package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "complaints")
data class Complaint(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val category: String, // e.g., "Organic", "Plastic/Dry", "E-waste", "Hazardous", "Bulky"
    val severity: String, // "Low", "Medium", "High", "Critical"
    val citizenName: String,
    val citizenEmail: String = "alex.rivers@cityclean.org", // Added for profile linking
    val contactNo: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val photoUrl: String, // Path or name of the simulated or uploaded image
    val status: String = "Pending", // "Pending", "In Progress", "Solved"
    val statusComment: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
) : Serializable
