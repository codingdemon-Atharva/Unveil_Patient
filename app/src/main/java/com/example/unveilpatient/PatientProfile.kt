package com.example.unveilpatient

data class PatientProfile(
    val name: String,
    val age: Int,
    val gender: String,
    val occupation: String,
    val location: String,
    val maritalStatus: String,
    val registrationType: String,
    val mainConcern: String,
    val bodySystems: List<String>
)
