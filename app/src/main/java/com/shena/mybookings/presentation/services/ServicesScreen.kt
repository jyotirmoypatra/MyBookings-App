package com.shena.mybookings.presentation.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.ServiceCategory
import com.shena.mybookings.data.model.SubCategory
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.EmptyState
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.PullRefresh
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.util.Validators
import com.shena.mybookings.util.formatMoney

@Composable
fun ServicesScreen(vm: ServicesViewModel = hiltViewModel()) {
    val ui by vm.services.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    var categoryDialog by remember { mutableStateOf<DialogTarget?>(null) }
    var subDialog by remember { mutableStateOf<SubDialogTarget?>(null) }
    var confirmDelete by remember { mutableStateOf<ServiceCategory?>(null) }
    var confirmDeleteSub by remember { mutableStateOf<SubDeleteTarget?>(null) }

    Box(Modifier.fillMaxSize()) {
        when {
            ui.loading -> LoadingBox()
            else -> PullRefresh(refreshing = refreshing, onRefresh = vm::refresh) {
                if (ui.list.isEmpty()) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item {
                            EmptyState(
                                icon = Icons.Default.DesignServices,
                                title = "No services yet",
                                message = "Add your Mehendi and Nail Art categories so you can create bookings.",
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(ui.list, key = { it.id }) { category ->
                            CategoryCard(
                                category = category,
                                onEdit = { categoryDialog = DialogTarget(category) },
                                onDelete = { confirmDelete = category },
                                onAddSub = { subDialog = SubDialogTarget(category.id, null) },
                                onEditSub = { sub -> subDialog = SubDialogTarget(category.id, sub) },
                                onDeleteSub = { sub -> confirmDeleteSub = SubDeleteTarget(category.id, sub) },
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { categoryDialog = DialogTarget(null) },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Category") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    categoryDialog?.let { target ->
        CategoryDialog(
            initial = target.category,
            onDismiss = { categoryDialog = null },
            onSave = { name, desc, price ->
                if (target.category == null) vm.addCategory(name, desc, price)
                else vm.updateCategory(target.category.id, name, desc, price)
                categoryDialog = null
            },
        )
    }

    subDialog?.let { target ->
        SubcategoryDialog(
            initial = target.sub,
            onDismiss = { subDialog = null },
            onSave = { name, desc, price ->
                if (target.sub == null) vm.addSubcategory(target.categoryId, name, desc, price)
                else vm.updateSubcategory(target.categoryId, target.sub.copy(name = name, description = desc, defaultPrice = price))
                subDialog = null
            },
        )
    }

    confirmDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete ${category.categoryName}?") },
            text = { Text("This removes the category. Existing bookings and invoices keep their saved service details.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteCategory(category.id); confirmDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    confirmDeleteSub?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSub = null },
            title = { Text("Delete ${target.sub.name}?") },
            text = { Text("This removes the subcategory. Existing bookings and invoices keep their saved service details.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteSubcategory(target.categoryId, target.sub.id); confirmDeleteSub = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSub = null }) { Text("Cancel") } },
        )
    }
}

private data class DialogTarget(val category: ServiceCategory?)
private data class SubDialogTarget(val categoryId: String, val sub: SubCategory?)
private data class SubDeleteTarget(val categoryId: String, val sub: SubCategory)

@Composable
private fun CategoryCard(
    category: ServiceCategory,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSub: () -> Unit,
    onEditSub: (SubCategory) -> Unit,
    onDeleteSub: (SubCategory) -> Unit,
) {
    var expanded by remember { mutableStateOf(true) }
    val currency = LocalCurrencyCode.current
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(category.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (category.description.isNotBlank()) {
                    Text(category.description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit", modifier = Modifier.size(20.dp)) }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
            }
            IconButton(onClick = { expanded = !expanded }) {
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
        }

        if (expanded) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (category.subcategories.isEmpty()) {
                Text("No subcategories yet", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            category.subcategories.forEach { sub ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(sub.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        val sub2 = buildString {
                            if (sub.defaultPrice > 0) append(formatMoney(sub.defaultPrice, currency))
                            if (sub.description.isNotBlank()) {
                                if (isNotEmpty()) append("  •  ")
                                append(sub.description)
                            }
                        }
                        if (sub2.isNotBlank()) {
                            Text(sub2, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onEditSub(sub) }) { Icon(Icons.Default.Edit, "Edit", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = { onDeleteSub(sub) }) {
                        Icon(Icons.Default.Delete, "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onAddSub) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Add subcategory")
            }
        }
    }
}

@Composable
private fun CategoryDialog(
    initial: ServiceCategory?,
    onDismiss: () -> Unit,
    onSave: (String, String, Double) -> Unit,
) {
    EntityDialog(
        title = if (initial == null) "Add Category" else "Edit Category",
        nameLabel = "Category name",
        initialName = initial?.categoryName ?: "",
        initialDesc = initial?.description ?: "",
        initialPrice = initial?.defaultPrice ?: 0.0,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
private fun SubcategoryDialog(
    initial: SubCategory?,
    onDismiss: () -> Unit,
    onSave: (String, String, Double) -> Unit,
) {
    EntityDialog(
        title = if (initial == null) "Add Subcategory" else "Edit Subcategory",
        nameLabel = "Subcategory name",
        initialName = initial?.name ?: "",
        initialDesc = initial?.description ?: "",
        initialPrice = initial?.defaultPrice ?: 0.0,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
private fun EntityDialog(
    title: String,
    nameLabel: String,
    initialName: String,
    initialDesc: String,
    initialPrice: Double,
    onDismiss: () -> Unit,
    onSave: (String, String, Double) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDesc) }
    var price by remember { mutableStateOf(if (initialPrice > 0) initialPrice.toLong().toString() else "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                AppTextField(name, { name = it; nameError = null }, nameLabel, error = nameError)
                Spacer(Modifier.height(10.dp))
                AppTextField(desc, { desc = it }, "Description / hint (optional)", singleLine = false, minLines = 2)
                Spacer(Modifier.height(10.dp))
                AppTextField(price, { price = it.filter { c -> c.isDigit() || c == '.' } },
                    "Default price (optional)", keyboardType = KeyboardType.Decimal)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val err = Validators.requiredError(name, "Name")
                if (err != null) { nameError = err; return@TextButton }
                onSave(name.trim(), desc.trim(), Validators.parseAmount(price) ?: 0.0)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
