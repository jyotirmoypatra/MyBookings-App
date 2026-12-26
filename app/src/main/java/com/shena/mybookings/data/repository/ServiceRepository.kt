package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
import com.shena.mybookings.data.model.ServiceCategory
import com.shena.mybookings.data.model.SubCategory
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.data.remote.snapshotsAsFlow
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceRepository @Inject constructor(
    private val scope: UserScope,
) {
    /** Forces a server fetch so the live listeners emit the freshest data (pull-to-refresh). */
    suspend fun refresh() {
        if (scope.uid == null) return
        runCatching { scope.services().get(com.google.firebase.firestore.Source.SERVER).await() }
    }

    fun servicesFlow(): Flow<List<ServiceCategory>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.services().orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshotsAsFlow<ServiceCategory>()

    suspend fun getCategory(id: String): ServiceCategory? = runCatching {
        scope.services().document(id).get().await().toObject(ServiceCategory::class.java)
    }.getOrNull()

    suspend fun addCategory(
        name: String,
        description: String,
        defaultPrice: Double,
    ): Resource<Unit> = try {
        val now = System.currentTimeMillis()
        val category = ServiceCategory(
            categoryName = name,
            description = description,
            defaultPrice = defaultPrice,
            subcategories = emptyList(),
            isActive = true,
            createdAt = now,
            updatedAt = now,
        )
        scope.services().add(category).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun updateCategory(
        id: String,
        name: String,
        description: String,
        defaultPrice: Double,
    ): Resource<Unit> = patch(id, mapOf(
        "categoryName" to name,
        "description" to description,
        "defaultPrice" to defaultPrice,
    ))

    suspend fun setCategoryActive(id: String, active: Boolean): Resource<Unit> =
        patch(id, mapOf("isActive" to active))

    /** Permanently removes the category. Safe: historical bookings keep service snapshots. */
    suspend fun deleteCategory(id: String): Resource<Unit> = try {
        scope.services().document(id).delete().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun addSubcategory(categoryId: String, sub: SubCategory): Resource<Unit> =
        mutateSubcategories(categoryId) { it + sub }

    suspend fun updateSubcategory(categoryId: String, sub: SubCategory): Resource<Unit> =
        mutateSubcategories(categoryId) { list -> list.map { if (it.id == sub.id) sub else it } }

    suspend fun deleteSubcategory(categoryId: String, subId: String): Resource<Unit> =
        mutateSubcategories(categoryId) { list -> list.filterNot { it.id == subId } }

    private suspend fun mutateSubcategories(
        categoryId: String,
        transform: (List<SubCategory>) -> List<SubCategory>,
    ): Resource<Unit> = try {
        val current = getCategory(categoryId) ?: error("Service not found")
        patch(categoryId, mapOf("subcategories" to transform(current.subcategories).map { it.toMap() }))
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    private suspend fun patch(id: String, fields: Map<String, Any>): Resource<Unit> = try {
        scope.services().document(id)
            .update(fields + ("updatedAt" to System.currentTimeMillis())).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }
}

private fun SubCategory.toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "name" to name,
    "description" to description,
    "defaultPrice" to defaultPrice,
    "isActive" to isActive,
)
