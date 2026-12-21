package com.sportakus.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sportakus.auth.data.api.ShopCategory
import com.sportakus.auth.data.api.ShopCategoryRequest
import com.sportakus.auth.data.api.ShopItem
import com.sportakus.auth.data.api.ShopPromocode
import com.sportakus.auth.data.api.ShopPromocodeRequest
import coil.compose.AsyncImage

@Composable
fun AdminShopCategoriesScreen(
    categories: List<ShopCategory>,
    isLoading: Boolean,
    message: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (Int?, ShopCategoryRequest) -> Unit,
    onDelete: (ShopCategory) -> Unit
) {
    var editing by remember { mutableStateOf<ShopCategory?>(null) }
    var createOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ShopCategory?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Категории магазина", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = onRefresh, enabled = !isLoading) { Icon(Icons.Filled.Refresh, contentDescription = "Обновить") }
        }
        Button(onClick = { createOpen = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить категорию")
        }
        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
        message?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        if (!isLoading && categories.isEmpty()) {
            Text("Категории пока не созданы.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(categories, key = { it.id }) { category ->
                Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (category.icon.isNotBlank()) AsyncImage(model = category.icon, contentDescription = null, modifier = Modifier.size(42.dp))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(category.name, fontWeight = FontWeight.SemiBold)
                            Text("ID: ${category.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (category.icon.isNotBlank()) Text(category.icon, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editing = category }) { Icon(Icons.Filled.Edit, contentDescription = "Изменить") }
                        IconButton(onClick = { deleteTarget = category }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }

    if (createOpen || editing != null) {
        ShopCategoryEditorDialog(
            initial = editing,
            onDismiss = { createOpen = false; editing = null },
            onSave = { request -> onSave(editing?.id, request); createOpen = false; editing = null }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить категорию?") },
            text = { Text("Категория «${target.name}» будет удалена. Если сервер использует её в товарах, удаление может быть отклонено.") },
            confirmButton = { TextButton(onClick = { onDelete(target); deleteTarget = null }) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun ShopCategoryEditorDialog(
    initial: ShopCategory?,
    onDismiss: () -> Unit,
    onSave: (ShopCategoryRequest) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var icon by remember(initial?.id) { mutableStateOf(initial?.icon.orEmpty()) }
    var error by remember(initial?.id) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новая категория" else "Изменить категорию") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Название *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(icon, { icon = it }, label = { Text("URL иконки *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    name.isBlank() -> "Введите название категории."
                    name.trim().length > 50 -> "Название не должно превышать 50 символов."
                    !isValidHttpUrl(icon) -> "Укажите корректный HTTP или HTTPS URL иконки."
                    else -> null
                }
                if (error == null) onSave(ShopCategoryRequest(name.trim(), icon.trim()))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShopPromocodesScreen(
    promocodes: List<ShopPromocode>,
    shopItems: List<ShopItem>,
    isLoading: Boolean,
    message: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreate: (ShopPromocodeRequest) -> Unit,
    onRevoke: (ShopPromocode) -> Unit,
    onRestore: (ShopPromocode) -> Unit
) {
    var createOpen by remember { mutableStateOf(false) }
    var targetAction by remember { mutableStateOf<ShopPromocode?>(null) }
    var actionIsRestore by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Промокоды", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = onRefresh, enabled = !isLoading) { Icon(Icons.Filled.Refresh, contentDescription = "Обновить") }
        }
        Button(onClick = { createOpen = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), enabled = shopItems.isNotEmpty()) {
            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить промокод")
        }
        if (shopItems.isEmpty() && !isLoading) {
            Text("Сначала загрузите или создайте товары, для которых будут выдаваться промокоды.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
        message?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        if (!isLoading && promocodes.isEmpty()) Text("Промокоды не найдены.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(promocodes, key = { it.id }) { promo ->
                val itemName = shopItems.firstOrNull { it.id == promo.itemId }?.name ?: "Товар ${promo.itemId.take(8)}…"
                Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(promo.code, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            StatusChip(promo.status)
                        }
                        Text(itemName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("ID: ${promo.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (promo.claimedAt != null) Text("Выдан: ${promo.claimedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            when (promo.status.uppercase()) {
                                "AVAILABLE" -> TextButton(onClick = { targetAction = promo; actionIsRestore = false }) {
                                    Icon(Icons.Filled.Block, null); Text("Отозвать")
                                }
                                "EXPIRED" -> TextButton(onClick = { targetAction = promo; actionIsRestore = true }) {
                                    Icon(Icons.Filled.Restore, null); Text("Восстановить")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (createOpen) {
        PromocodeEditorDialog(items = shopItems, onDismiss = { createOpen = false }, onSave = { onCreate(it); createOpen = false })
    }
    targetAction?.let { promo ->
        AlertDialog(
            onDismissRequest = { targetAction = null },
            title = { Text(if (actionIsRestore) "Восстановить промокод?" else "Отозвать промокод?") },
            text = { Text(if (actionIsRestore) "Промокод ${promo.code} снова станет доступен для покупки." else "Промокод ${promo.code} получит статус EXPIRED и перестанет выдаваться.") },
            confirmButton = {
                TextButton(onClick = {
                    if (actionIsRestore) onRestore(promo) else onRevoke(promo)
                    targetAction = null
                }) { Text(if (actionIsRestore) "Восстановить" else "Отозвать") }
            },
            dismissButton = { TextButton(onClick = { targetAction = null }) { Text("Отмена") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromocodeEditorDialog(
    items: List<ShopItem>,
    onDismiss: () -> Unit,
    onSave: (ShopPromocodeRequest) -> Unit
) {
    var selectedItemId by remember { mutableStateOf(items.firstOrNull()?.id.orEmpty()) }
    var code by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("AVAILABLE") }
    var itemMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedItem = items.firstOrNull { it.id == selectedItemId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый промокод") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    OutlinedButton(onClick = { itemMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedItem?.name ?: "Выберите товар", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("▾")
                    }
                    DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                        items.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { selectedItemId = item.id; itemMenu = false }) }
                    }
                }
                OutlinedTextField(code, { code = it }, label = { Text("Код промокода *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Статус", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "AVAILABLE", onClick = { status = "AVAILABLE" }, label = { Text("AVAILABLE") })
                    FilterChip(selected = status == "EXPIRED", onClick = { status = "EXPIRED" }, label = { Text("EXPIRED") })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    selectedItemId.isBlank() || selectedItem == null -> "Выберите товар."
                    code.isBlank() -> "Введите код промокода."
                    code.trim().length > 255 -> "Код не должен превышать 255 символов."
                    else -> null
                }
                if (error == null) onSave(ShopPromocodeRequest(selectedItemId, code.trim(), status))
            }, enabled = items.isNotEmpty()) { Text("Создать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun StatusChip(status: String) {
    val color = when (status.uppercase()) {
        "AVAILABLE" -> MaterialTheme.colorScheme.primary
        "CLAIMED" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    Surface(color = color.copy(alpha = .12f), shape = RoundedCornerShape(20.dp)) {
        Text(status, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

private fun isValidHttpUrl(raw: String): Boolean = runCatching {
    val url = java.net.URL(raw.trim())
    (url.protocol == "http" || url.protocol == "https") && !url.host.isNullOrBlank()
}.getOrDefault(false)
