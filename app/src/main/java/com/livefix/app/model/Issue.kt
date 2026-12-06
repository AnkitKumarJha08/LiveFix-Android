package com.livefix.app.model

data class Issue(
    val id: Int,
    val title: String,
    val category: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val image_url: String?,
    val resolved_image_url: String?,
    val status: String,
    val citizen_email: String? = null,
    val worker_email: String? = null,
    val worker_name: String? = null,
    val work_notes: String? = null,
    val created_at: String? = null
)

data class WorkerInfo(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String? = null
)

data class AuthRequest(
    val name: String? = null,
    val email: String,
    val phone: String? = null,
    val password: String,
    val role: String = "citizen"
)

data class AuthResponse(
    val access_token: String,
    val token_type: String,
    val user_name: String,
    val email: String,
    val phone: String? = null,
    val role: String
)