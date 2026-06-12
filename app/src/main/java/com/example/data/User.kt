package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "users")
data class User(
    @PrimaryKey val email: String,
    val name: String,
    val contactNo: String,
    val password: String, // Simple local password
    val points: Int = 0,
    val joinedTimestamp: Long = System.currentTimeMillis()
) : Serializable
