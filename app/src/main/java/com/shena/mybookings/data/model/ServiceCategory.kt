package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId
import java.util.UUID

/** A sub-service within a category, e.g. "Bridal Mehendi". */
data class SubCategory(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val description: String = "",
    val defaultPrice: Double = 0.0,
    val isActive: Boolean = true,
)

/**
 * A service category stored at users/{uid}/services/{serviceId},
 * e.g. "Mehendi" or "Nail Art", each holding a list of subcategories.
 */
data class ServiceCategory(
    @DocumentId val id: String = "",
    val categoryName: String = "",
    val description: String = "",
    val defaultPrice: Double = 0.0,
    val subcategories: List<SubCategory> = emptyList(),
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val activeSubcategories: List<SubCategory> get() = subcategories.filter { it.isActive }
}
