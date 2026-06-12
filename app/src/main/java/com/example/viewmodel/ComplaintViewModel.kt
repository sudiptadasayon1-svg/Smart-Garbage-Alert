package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Complaint
import com.example.data.ComplaintDatabase
import com.example.data.ComplaintRepository
import com.example.data.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ComplaintViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ComplaintDatabase.getDatabase(application)
    private val repository = ComplaintRepository(database.complaintDao(), database.userDao())

    // All city-wide complaints
    val complaints: StateFlow<List<Complaint>> = repository.allComplaints
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current active logged in user's email container
    private val _currentUserEmail = MutableStateFlow<String?>("alex.rivers@cityclean.org")
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    // Reactive Flow of the current User object, reflecting real-time database points
    val currentUser: StateFlow<User?> = _currentUserEmail
        .flatMapLatest { email ->
            if (email == null) flowOf(null)
            else repository.observeUserByEmail(email)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    init {
        seedInitialData()
    }

    private fun seedInitialData() {
        viewModelScope.launch {
            // Seed Alex Rivers if not already exists
            val existingAlex = repository.getUserByEmail("alex.rivers@cityclean.org")
            if (existingAlex == null) {
                repository.insertUser(
                    User(
                        email = "alex.rivers@cityclean.org",
                        name = "Alex Rivers",
                        contactNo = "+1 (555) 0124",
                        password = "alex", // Simple password
                        points = 55 // Initial starting points for historical resolved reports
                    )
                )
            }

            // Seed complaints if empty
            val list = repository.allComplaints.first()
            if (list.isEmpty()) {
                repository.insert(
                    Complaint(
                        title = "Overflowing Public Trash Bin",
                        description = "Two household trash bins on Pine Street are completely full and trash is spilling onto the pedestrian walk. Odor is spreading rapidly near local shops.",
                        category = "Organic / Household",
                        severity = "High",
                        citizenName = "Jane Doe",
                        citizenEmail = "jane.doe@example.com",
                        contactNo = "+1 (555) 0192",
                        address = "451 Pine Street, Downtown Plaza",
                        latitude = 37.7749,
                        longitude = -122.4194,
                        photoUrl = "sim_overflowing",
                        status = "Pending",
                        statusComment = "Assigned automatically to District Central cleanup team.",
                        timestamp = System.currentTimeMillis() - 7200000 // 2 hours ago
                    )
                )
                repository.insert(
                    Complaint(
                        title = "Hazardous Chemical Paint Buckets",
                        description = "Someone abandoned 4 large oil paint metal buckets near the Greenwood school playground entrance. Some chemical residue is leaking on the concrete walkway.",
                        category = "Hazardous Waste",
                        severity = "Critical",
                        citizenName = "Alex Rivers",
                        citizenEmail = "alex.rivers@cityclean.org",
                        contactNo = "+1 (555) 0124",
                        address = "Greenwood Elementary School, Rear Lane",
                        latitude = 37.7833,
                        longitude = -122.4167,
                        photoUrl = "sim_hazardous",
                        status = "In Progress",
                        statusComment = "Special Hazmat containment crew dispatched. Environmental safety assessment underway.",
                        timestamp = System.currentTimeMillis() - 28800000 // 8 hours ago
                    )
                )
                repository.insert(
                    Complaint(
                        title = "Scattered Plastic Bottles & Trash",
                        description = "The central civic fountain area is littered with discarded plastic drink cups, snack bags, and cardboard boxes following the weekend food festival.",
                        category = "Plastics & Recyclables",
                        severity = "Medium",
                        citizenName = "Alex Rivers",
                        citizenEmail = "alex.rivers@cityclean.org",
                        contactNo = "+1 (555) 0124",
                        address = "Civic Center Park, Central Fountain Side",
                        latitude = 37.7794,
                        longitude = -122.4178,
                        photoUrl = "sim_plastic",
                        status = "Solved",
                        statusComment = "Sanitation crew sweep completed successfully. Zone inspected and fully restored to sparkling clean state.",
                        timestamp = System.currentTimeMillis() - 86400000, // 24 hours ago
                        resolvedAt = System.currentTimeMillis() - 75600000
                    )
                )
            }
        }
    }

    // Citizen login logic
    fun login(email: String, password: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByEmail(email)
            if (user == null) {
                onResult(false, "User profile not found. Please register as a clean city citizen first.")
            } else if (user.password != password) {
                onResult(false, "Invalid credentials. Please verify your password.")
            } else {
                _currentUserEmail.value = email
                onResult(true, "Welcome back, ${user.name}!")
            }
        }
    }

    // Citizen sign up logic
    fun signUp(name: String, email: String, contactNo: String, password: String, onResult: (Boolean, String) -> Unit) {
        if (name.isBlank() || email.isBlank() || contactNo.isBlank() || password.isBlank()) {
            onResult(false, "All fields (name, email, contact, and password) must be provided.")
            return
        }
        viewModelScope.launch {
            val user = repository.getUserByEmail(email)
            if (user != null) {
                onResult(false, "Citizen profile already registered with this email address.")
            } else {
                val newUser = User(
                    email = email,
                    name = name,
                    contactNo = contactNo,
                    password = password,
                    points = 10 // Welcome points!
                )
                repository.insertUser(newUser)
                _currentUserEmail.value = email
                onResult(true, "Registration successful! Welcome to Smart Garbage Alert.")
            }
        }
    }

    // Handle logout
    fun logout() {
        _currentUserEmail.value = null
    }

    // Submit citizen garbage complaint
    fun reportComplaint(
        title: String,
        description: String,
        category: String,
        severity: String,
        citizenName: String,
        contactNo: String,
        address: String,
        latitude: Double,
        longitude: Double,
        photoUrl: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val email = _currentUserEmail.value ?: "alex.rivers@cityclean.org"
            repository.insert(
                Complaint(
                    title = title,
                    description = description,
                    category = category,
                    severity = severity,
                    citizenName = citizenName,
                    citizenEmail = email,
                    contactNo = contactNo,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    photoUrl = photoUrl,
                    status = "Pending",
                    statusComment = "Citizen complaint compiled. City authority dispatch has been alerted.",
                    timestamp = System.currentTimeMillis()
                )
            )

            // Gamification: Award 10 points for filing a report
            val user = repository.getUserByEmail(email)
            if (user != null) {
                repository.updateUserPoints(email, user.points + 10)
            }

            onSuccess()
        }
    }

    // Authority status update logic (Pending -> In Progress -> Solved) with rewards
    fun updateComplaintStatus(id: Int, status: String, comment: String) {
        viewModelScope.launch {
            repository.updateStatus(id, status, comment)

            // If an issue is resolved, award the original poster +30 points!
            if (status == "Solved") {
                // Find complaint to identify the citizen
                repository.allComplaints.first().find { it.id == id }?.let { complaint ->
                    val reporterEmail = complaint.citizenEmail
                    val user = repository.getUserByEmail(reporterEmail)
                    if (user != null) {
                        repository.updateUserPoints(reporterEmail, user.points + 30)
                    }
                }
            }
        }
    }

    fun deleteComplaint(complaint: Complaint) {
        viewModelScope.launch {
            repository.delete(complaint)
        }
    }
}
