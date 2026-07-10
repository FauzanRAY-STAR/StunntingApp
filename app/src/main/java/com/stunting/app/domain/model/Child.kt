package com.stunting.app.domain.model

data class Child(
    val name: String,
    val ageMonths: Int,
    val gender: Gender
)

enum class Gender {
    MALE, FEMALE;

    fun displayName(): String = when (this) {
        MALE -> "Laki-laki"
        FEMALE -> "Perempuan"
    }
}
