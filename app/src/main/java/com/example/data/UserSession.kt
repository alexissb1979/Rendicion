package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class UserRole(val label: String, val description: String) {
    VENDEDOR("Rendidor / Usuario Local", "Ingresa gastos, boletas y rendiciones en el dispositivo"),
    CONTABILIDAD("Administrador Local", "Revisa, valida, asigna folios y exporta reportes"),
    GERENCIA("Supervisión Local", "Supervisa presupuestos y métricas globales")
}

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val role: UserRole,
    val company: String,
    val department: String,
    val password: String = "123"
)

object AuthRepository {
    private val localDefaultProfile = UserProfile(
        uid = "local_device_user",
        email = "usuario@local.cl",
        name = "Usuario Local",
        role = UserRole.VENDEDOR,
        company = "Antko",
        department = "General",
        password = ""
    )

    private val _demoUsers = MutableStateFlow<List<UserProfile>>(listOf(localDefaultProfile))
    val demoUsersFlow: StateFlow<List<UserProfile>> = _demoUsers.asStateFlow()
    val demoUsers: List<UserProfile> get() = _demoUsers.value

    private val _currentUser = MutableStateFlow<UserProfile?>(localDefaultProfile)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    fun loginAs(user: UserProfile) {
        _currentUser.value = user
    }

    fun logout() {
        _currentUser.value = localDefaultProfile
    }

    fun loginWithEmail(email: String, role: UserRole): UserProfile {
        val activeUser = UserProfile(
            uid = "local_user",
            email = email,
            name = email.substringBefore("@").replace(".", " ").capitalize(),
            role = role,
            company = "Antko",
            department = "General",
            password = ""
        )
        _currentUser.value = activeUser
        return activeUser
    }
}
