package com.sportakus.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sportakus.auth.data.api.Partner

/** Local shop model. Server-side product endpoints are not present in the current API contract. */
data class ShopProduct(
    val id: String,
    val title: String,
    val price: Int,
    val category: String,
    val stock: Int,
    val promoCode: String,
    val partnerId: Int,
    val published: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    products: List<ShopProduct>,
    partners: List<Partner>,
    isAdmin: Boolean,
    onOpenPartners: () -> Unit,
    onAddPartner: () -> Unit,
    onSaveProduct: (ShopProduct) -> Unit,
    onDeleteProduct: (ShopProduct) -> Unit,
    onToggleProductVisibility: (ShopProduct) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Все") }
    var editorTarget by remember { mutableStateOf<ShopProduct?>(null) }
    var createOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ShopProduct?>(null) }
    var gridView by rememberSaveable { mutableStateOf(false) }

    val visible = products.filter { product ->
        (isAdmin || product.published) &&
            (category == "Все" || product.category == category) &&
            (query.isBlank() || product.title.contains(query, true) || product.category.contains(query, true) ||
                partners.firstOrNull { it.id == product.partnerId }?.name.orEmpty().contains(query, true))
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 108.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Поиск товаров") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    shape = RoundedCornerShape(15.dp)
                )
            }
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Все", "Спорт", "Игры").forEach { item ->
                    FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isAdmin) "Управление товарами" else "Товары для спорта и игр", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(if (isAdmin) "Добавляйте товары и связывайте их с партнёрами" else "Выберите предложение партнёра", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (isAdmin) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { createOpen = true },
                    shape = RoundedCornerShape(17.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, Color(0xFF496900))
                ) {
                    Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, null, tint = Color(0xFF496900), modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 13.dp)) {
                            Text("Добавить товар", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Спорт или игры · выберите партнёра", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Новый товар", color = Color(0xFF496900), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPartners),
                shape = RoundedCornerShape(17.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Business, null, tint = Color(0xFF496900))
                    }
                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                        Text("Партнёры", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("${partners.size} в каталоге · товары от партнёров", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Все", color = Color(0xFF496900), fontWeight = FontWeight.SemiBold)
                }
            }
            if (isAdmin) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onAddPartner, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Добавить партнёра")
                }
            }
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${visible.size} товаров", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                IconButton(onClick = { gridView = true }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Filled.GridView,
                        contentDescription = "По два в строке",
                        tint = if (gridView) Color(0xFF79B505) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { gridView = false }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Filled.ViewAgenda,
                        contentDescription = "По одному в строке",
                        tint = if (!gridView) Color(0xFF79B505) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(9.dp))

            if (visible.isEmpty()) {
                Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ShoppingBasket, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(if (isAdmin) "Товары пока не добавлены" else "Пока нет опубликованных товаров", fontWeight = FontWeight.SemiBold)
                        Text(if (isAdmin) "Добавьте товар и выберите партнёра-поставщика." else "Опубликованные предложения появятся здесь.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isAdmin) {
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { createOpen = true }) { Text("Добавить товар") }
                        }
                    }
                }
            } else if (gridView) {
                visible.chunked(2).forEach { rowProducts ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowProducts.forEach { product ->
                            val partnerName = partners.firstOrNull { it.id == product.partnerId }?.name ?: "Партнёр #${product.partnerId}"
                            ShopProductCard(
                                product = product,
                                partnerName = partnerName,
                                isAdmin = isAdmin,
                                grid = true,
                                modifier = Modifier.weight(1f),
                                onEdit = { editorTarget = product },
                                onToggleVisibility = { onToggleProductVisibility(product) },
                                onDelete = { deleteTarget = product }
                            )
                        }
                        if (rowProducts.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visible.forEach { product ->
                        val partnerName = partners.firstOrNull { it.id == product.partnerId }?.name ?: "Партнёр #${product.partnerId}"
                        ShopProductCard(
                            product = product,
                            partnerName = partnerName,
                            isAdmin = isAdmin,
                            grid = false,
                            modifier = Modifier.fillMaxWidth(),
                            onEdit = { editorTarget = product },
                            onToggleVisibility = { onToggleProductVisibility(product) },
                            onDelete = { deleteTarget = product }
                        )
                    }
                }

            }
            if (isAdmin) {
                Spacer(Modifier.height(13.dp))
                Text("Примечание: управление товарами в этой версии сохраняется локально на устройстве. Серверный API каталога и покупок пока не описан.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (createOpen || editorTarget != null) {
        ProductEditorDialog(
            initial = editorTarget,
            partners = partners,
            onDismiss = { createOpen = false; editorTarget = null },
            onSave = { product -> onSaveProduct(product); createOpen = false; editorTarget = null }
        )
    }
    deleteTarget?.let { product ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить товар?") },
            text = { Text("${product.title} будет удалён из локального каталога.") },
            confirmButton = { TextButton(onClick = { onDeleteProduct(product); deleteTarget = null }) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun ShopProductCard(
    product: ShopProduct,
    partnerName: String,
    isAdmin: Boolean,
    grid: Boolean,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onToggleVisibility: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        color = if (isAdmin && !product.published) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (grid) {
            Column(Modifier.fillMaxWidth().padding(11.dp), horizontalAlignment = Alignment.Start) {
                Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Inventory2, null, tint = Color(0xFF496900), modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(9.dp))
                Text(product.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
                Text("${product.category} · $partnerName", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${product.price} ✦", color = Color(0xFF00AFC6), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (isAdmin) {
                    Spacer(Modifier.height(4.dp))
                    Text(if (product.published) "Опубликовано" else "Скрыто", fontSize = 10.sp, color = if (product.published) Color(0xFF496900) else MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Edit, "Изменить", modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = onToggleVisibility, modifier = Modifier.size(34.dp)) { Icon(if (product.published) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (product.published) "Скрыть" else "Показать", modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Delete, "Удалить", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Inventory2, null, tint = Color(0xFF496900), modifier = Modifier.size(27.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(product.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${product.category} · $partnerName", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${product.price} ✦", color = Color(0xFF00AFC6), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    if (isAdmin) Text(if (product.published) "Опубликовано" else "Скрыто", fontSize = 10.sp, color = if (product.published) Color(0xFF496900) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isAdmin) {
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp)) {
                            Icon(Icons.Filled.Edit, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text("Изменить", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = onToggleVisibility, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp)) {
                            Icon(if (product.published) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text(if (product.published) "Скрыть" else "Показать", fontSize = 11.sp)
                        }
                        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Удалить товар", tint = MaterialTheme.colorScheme.error) }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text("Покупка через приложение будет доступна после подключения API магазина.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    initial: ShopProduct?,
    partners: List<Partner>,
    onDismiss: () -> Unit,
    onSave: (ShopProduct) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var price by remember(initial?.id) { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: "Спорт") }
    var stock by remember(initial?.id) { mutableStateOf(initial?.stock?.toString() ?: "1") }
    var promoCode by remember(initial?.id) { mutableStateOf(initial?.promoCode.orEmpty()) }
    var partnerId by remember(initial?.id) { mutableStateOf(initial?.partnerId ?: partners.firstOrNull()?.id) }
    var published by remember(initial?.id) { mutableStateOf(initial?.published ?: false) }
    var partnerMenu by remember { mutableStateOf(false) }
    var validation by remember { mutableStateOf<String?>(null) }
    val partnerName = partners.firstOrNull { it.id == partnerId }?.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Добавить товар" else "Редактировать товар") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Цена, ✦ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(stock, { stock = it.filter(Char::isDigit) }, label = { Text("Остаток *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("Категория", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Спорт", "Игры").forEach { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }) }
                }
                OutlinedTextField(promoCode, { promoCode = it }, label = { Text("Промокод / код товара *") }, modifier = Modifier.fillMaxWidth(), minLines = 1)
                Text("Партнёр-поставщик *", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    OutlinedButton(onClick = { partnerMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = partners.isNotEmpty()) {
                        Text(partnerName ?: "Сначала добавьте партнёра", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("▾")
                    }
                    DropdownMenu(expanded = partnerMenu, onDismissRequest = { partnerMenu = false }) {
                        partners.forEach { partner ->
                            DropdownMenuItem(text = { Text(partner.name) }, onClick = { partnerId = partner.id; partnerMenu = false })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Видимость", fontWeight = FontWeight.SemiBold)
                        Text(if (published) "Опубликовано" else "Скрыто", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                if (partners.isEmpty()) Text("Для добавления товара сначала создайте партнёра в разделе «Партнёры».", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedPrice = price.toIntOrNull()
                val parsedStock = stock.toIntOrNull()
                validation = when {
                    title.isBlank() -> "Введите название товара."
                    parsedPrice == null || parsedPrice <= 0 -> "Укажите положительную цену."
                    parsedStock == null || parsedStock < 0 -> "Укажите корректный остаток."
                    promoCode.isBlank() -> "Введите код товара или промокод."
                    partnerId == null || partners.none { it.id == partnerId } -> "Выберите партнёра-поставщика."
                    else -> null
                }
                if (validation == null) onSave(ShopProduct(
                    id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                    title = title.trim(), price = parsedPrice!!, category = category,
                    stock = parsedStock!!, promoCode = promoCode.trim(), partnerId = partnerId!!,
                    published = published
                ))
            }, enabled = partners.isNotEmpty()) { Text(if (initial == null) "Создать" else "Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun FavoriteWorkoutsScreen(
    exercises: List<WorkoutExercise>,
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Моё избранное", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        if (exercises.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("♡", fontSize = 42.sp, color = Color(0xFFEF3340))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Пока нет избранных тренировок",
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    "Нажмите на сердечко в карточке тренировки, чтобы сохранить её здесь.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth()
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(exercises, key = { it.id }) { exercise ->
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { onOpenExercise(exercise.id) }) {
                                Text(exercise.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("${exercise.durationMinutes.coerceAtLeast(0)} мин · ✦ ${exercise.coins}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (exercise.tags.isNotEmpty()) {
                                    Row(
                                        Modifier.padding(top = 5.dp).horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        exercise.tags.take(4).forEach { tag ->
                                            Surface(color = Color(0xFFEAF2DD), shape = RoundedCornerShape(30.dp)) {
                                                Text(tag, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 10.sp, color = Color(0xFF496900), maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = { onRemoveFavorite(exercise.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Убрать из избранного", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
