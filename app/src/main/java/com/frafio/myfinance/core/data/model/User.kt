package com.frafio.myfinance.core.data.model

import com.frafio.myfinance.core.utils.dateToExtendedString

data class User(
    val fullName: String? = null,
    val email: String,
    val photoUrl: String? = null,
    val localPhotoPath: String? = null,
    val provider: Int? = null,
    val providers: List<String> = emptyList(),
    val hasPassword: Boolean = false,
    val isGoogleLinked: Boolean = false,
    val creationYear: Int? = null,
    val creationMonth: Int? = null,
    val creationDay: Int? = null
) {
    companion object {
        const val EMAIL_PROVIDER = 0
        const val GOOGLE_PROVIDER = 1
    }

    fun getCreationDataString(): String {
        return dateToExtendedString(creationDay, creationMonth, creationYear) ?: ""
    }
}