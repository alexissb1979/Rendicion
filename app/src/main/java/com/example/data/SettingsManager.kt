package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val defaultCompanies = listOf("Antko", "Waterflow", "Acuafitting", "AKSur", "Martisant")
    private val defaultCategories = listOf("Alimentación", "Transporte", "Combustible", "Alojamiento", "Peajes", "Estacionamientos", "Materiales", "Otros")
    private val defaultDocTypes = listOf("Boleta", "Factura", "Voucher", "Otro")

    private val _companies = MutableStateFlow<List<String>>(loadList("companies", defaultCompanies))
    val companies: StateFlow<List<String>> = _companies.asStateFlow()

    private val _categories = MutableStateFlow<List<String>>(loadList("categories", defaultCategories))
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    private val _docTypes = MutableStateFlow<List<String>>(loadList("docTypes", defaultDocTypes))
    val docTypes: StateFlow<List<String>> = _docTypes.asStateFlow()

    private fun loadList(key: String, defaultList: List<String>): List<String> {
        val savedStr = prefs.getString(key, null)
        if (savedStr.isNullOrBlank()) {
            return defaultList
        }
        val loaded = savedStr.split(";;;").filter { it.isNotBlank() }.toMutableList()
        for (defaultItem in defaultList) {
            if (!loaded.contains(defaultItem)) {
                loaded.add(defaultItem)
            }
        }
        return loaded
    }

    private fun saveList(key: String, list: List<String>) {
        val stringified = list.joinToString(";;;")
        prefs.edit().putString(key, stringified).apply()
    }

    fun addCompany(company: String) {
        val trimmed = company.trim()
        if (trimmed.isNotBlank() && !_companies.value.contains(trimmed)) {
            val newList = _companies.value + trimmed
            _companies.value = newList
            saveList("companies", newList)
        }
    }

    fun removeCompany(company: String) {
        val newList = _companies.value.filter { it != company }
        if (newList.isNotEmpty()) {
            _companies.value = newList
            saveList("companies", newList)
        }
    }

    fun addCategory(category: String) {
        val trimmed = category.trim()
        if (trimmed.isNotBlank() && !_categories.value.contains(trimmed)) {
            val newList = _categories.value + trimmed
            _categories.value = newList
            saveList("categories", newList)
        }
    }

    fun removeCategory(category: String) {
        val newList = _categories.value.filter { it != category }
        if (newList.isNotEmpty()) {
            _categories.value = newList
            saveList("categories", newList)
        }
    }

    fun addDocType(type: String) {
        val trimmed = type.trim()
        if (trimmed.isNotBlank() && !_docTypes.value.contains(trimmed)) {
            val newList = _docTypes.value + trimmed
            _docTypes.value = newList
            saveList("docTypes", newList)
        }
    }

    fun removeDocType(type: String) {
        val newList = _docTypes.value.filter { it != type }
        if (newList.isNotEmpty()) {
            _docTypes.value = newList
            saveList("docTypes", newList)
        }
    }

    fun getLastEmployeeName(): String {
        return prefs.getString("last_employee_name", "") ?: ""
    }

    fun setLastEmployeeName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank()) {
            prefs.edit().putString("last_employee_name", trimmed).apply()
        }
    }

    fun resetToDefaults() {
        _companies.value = defaultCompanies
        saveList("companies", defaultCompanies)

        _categories.value = defaultCategories
        saveList("categories", defaultCategories)

        _docTypes.value = defaultDocTypes
        saveList("docTypes", defaultDocTypes)
    }
}
