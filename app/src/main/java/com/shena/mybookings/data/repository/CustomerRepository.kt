package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
import com.shena.mybookings.data.model.Customer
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
class CustomerRepository @Inject constructor(
    private val scope: UserScope,
) {
    fun customersFlow(): Flow<List<Customer>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.customers().orderBy("name", Query.Direction.ASCENDING)
            .snapshotsAsFlow<Customer>()

    suspend fun getCustomer(id: String): Customer? = runCatching {
        scope.customers().document(id).get().await().toObject(Customer::class.java)
    }.getOrNull()

    /** Finds an existing customer with the same phone number (dedupe), else null. */
    suspend fun findByPhone(phone: String): Customer? = runCatching {
        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        scope.customers().whereEqualTo("phone", phone).get().await()
            .documents.firstOrNull()?.toObject(Customer::class.java)
    }.getOrNull()

    suspend fun addCustomer(name: String, phone: String, notes: String): Resource<String> = try {
        val now = System.currentTimeMillis()
        val ref = scope.customers().add(
            Customer(name = name, phone = phone, notes = notes, createdAt = now, updatedAt = now),
        ).await()
        Resource.Success(ref.id)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /** Returns existing customer id for this phone, or creates one. Prevents duplicates. */
    suspend fun ensureCustomer(name: String, phone: String): Resource<String> {
        findByPhone(phone)?.let { return Resource.Success(it.id) }
        return addCustomer(name, phone, "")
    }

    suspend fun updateCustomer(
        id: String,
        name: String,
        phone: String,
        notes: String,
    ): Resource<Unit> = try {
        scope.customers().document(id).update(
            mapOf(
                "name" to name,
                "phone" to phone,
                "notes" to notes,
                "updatedAt" to System.currentTimeMillis(),
            ),
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun deleteCustomer(id: String): Resource<Unit> = try {
        scope.customers().document(id).delete().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }
}
