package com.example.data

import kotlinx.coroutines.flow.Flow

class ComplaintRepository(
    private val complaintDao: ComplaintDao,
    private val userDao: UserDao
) {
    val allComplaints: Flow<List<Complaint>> = complaintDao.getAllComplaints()

    fun getComplaintById(id: Int): Flow<Complaint?> {
        return complaintDao.getComplaintById(id)
    }

    suspend fun insert(complaint: Complaint): Long {
        return complaintDao.insertComplaint(complaint)
    }

    suspend fun updateStatus(id: Int, status: String, comment: String) {
        val resolvedAt = if (status == "Solved") System.currentTimeMillis() else null
        complaintDao.updateComplaintStatus(id, status, comment, resolvedAt)
    }

    suspend fun delete(complaint: Complaint) {
        complaintDao.deleteComplaint(complaint)
    }

    // User Profile integration
    suspend fun getUserByEmail(email: String): User? {
        return userDao.getUserByEmail(email)
    }

    fun observeUserByEmail(email: String): Flow<User?> {
        return userDao.observeUserByEmail(email)
    }

    suspend fun insertUser(user: User) {
        userDao.insertUser(user)
    }

    suspend fun updateUserPoints(email: String, points: Int) {
        userDao.updateUserPoints(email, points)
    }
}

