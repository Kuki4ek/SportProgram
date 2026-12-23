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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sportakus.auth.data.api.Partner
import com.sportakus.auth.data.api.ShopCategory
import com.sportakus.auth.data.api.ShopItem
import com.sportakus.auth.data.api.ShopItemRequest
import com.sportakus.auth.data.api.UserBoughtItem
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    products: List<ShopItem>,
    categories: List<ShopCategory>,
    partners: List<Partner>,
    isAdmin: Boolean,
    isLoading: Boolean,
    message: String?,
    buyingItemId: String?,
    purchaseCode: String?,
    purchaseItemName: String?,
    purchaseClaimedAt: String?,
    purchasedItems: List<UserBoughtItem>,
    onDismissPurchase: () -> Unit,
    onOpenPartners: () -> Unit,
    onAddPartner: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPromocodes: () -> Unit,
    onCreateProduct: (ShopItemRequest) -> Unit,
    onUpdateProduct: (String, ShopItemRequest) -> Unit,
    onDeleteProduct: (ShopItem) -> Unit,
    onBuyProduct: (ShopItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var editorTarget by remember { mutableStateOf<ShopItem?>(null) }
    var createOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ShopItem?>(null) }
    var buyTarget by remember { mutableStateOf<ShopItem?>(null) }
    var gridView by rememberSaveable { mutableStateOf(false) }
    var selectedShopTab by rememberSaveable { mutableStateOf(0) }
    val clipboard = LocalClipboardManager.current

    val visible = products.filter { product ->
        (categoryId == null || product.categoryId == categoryId) &&
            (query.isBlank() || product.name.contains(query, true) ||
                categories.firstOrNull { it.id == product.categoryId }?.name.orEmpty().contains(query, true) ||
                partners.firstOrNull { it.id == product.partnerId }?.name.orEmpty().contains(query, true))
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!isAdmin) {
            TabRow(selectedTabIndex = selectedShopTab.coerceIn(0, 1)) {
                Tab(
                    selected = selectedShopTab == 0,
                    onClick = { selectedShopTab = 0 },
                    text = { Text("Магазин") }
                )
                Tab(
                    selected = selectedShopTab == 1,
                    onClick = { selectedShopTab = 1 },
                    text = { Text(if (purchasedItems.isEmpty()) "Мои покупки" else "Мои покупки · ${purchasedItems.size}") }
                )
            }
        }
        if (isAdmin || selectedShopTab == 0) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(bottom = 108.dp)
            ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Поиск товаров") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                shape = RoundedCornerShape(15.dp)
            )
            Spacer(Modifier.height(13.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = categoryId == null, onClick = { categoryId = null }, label = { Text("Все") })
                categories.forEach { category ->
                    FilterChip(
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (category.icon.isNotBlank()) {
                                    AsyncImage(model = category.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text(category.name)
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isAdmin) "Управление товарами" else "Товары для спорта и игр", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (isAdmin) "Управляйте товарами, категориями и промокодами"
                        else "Выберите товар и получите промокод после покупки",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    IconButton(onClick = onOpenCategories) { Icon(Icons.Filled.Category, contentDescription = "Категории") }
                }
            }
            if (isAdmin) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenCategories, modifier = Modifier.weight(1f)) { Text("Категории") }
                    OutlinedButton(onClick = onOpenPromocodes, modifier = Modifier.weight(1f)) { Text("Промокоды") }
                }
                Spacer(Modifier.height(8.dp))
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
                            Text("Выберите категорию и партнёра", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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

            if (isLoading) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFF79B505))
            }
            message?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${visible.size} товаров", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                IconButton(onClick = { gridView = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.GridView, contentDescription = "По два в строке", tint = if (gridView) Color(0xFF79B505) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { gridView = false }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.ViewAgenda, contentDescription = "По одному в строке", tint = if (!gridView) Color(0xFF79B505) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(9.dp))

            if (!isLoading && visible.isEmpty()) {
                Surface(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ShoppingBasket, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(if (isAdmin) "Товары пока не добавлены" else "Товаров пока нет", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (isAdmin) "Создайте товар и привяжите его к партнёру и категории."
                            else "Когда товары появятся в магазине, они будут доступны здесь.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (gridView) {
                visible.chunked(2).forEach { rowProducts ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowProducts.forEach { product ->
                            ShopProductCard(
                                product = product,
                                categoryName = categories.firstOrNull { it.id == product.categoryId }?.name ?: "Категория #${product.categoryId}",
                                partnerName = partners.firstOrNull { it.id == product.partnerId }?.name ?: "Партнёр #${product.partnerId}",
                                isAdmin = isAdmin,
                                isBuying = buyingItemId == product.id,
                                grid = true,
                                modifier = Modifier.weight(1f),
                                onBuy = { buyTarget = product },
                                onEdit = { editorTarget = product },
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
                        ShopProductCard(
                            product = product,
                            categoryName = categories.firstOrNull { it.id == product.categoryId }?.name ?: "Категория #${product.categoryId}",
                            partnerName = partners.firstOrNull { it.id == product.partnerId }?.name ?: "Партнёр #${product.partnerId}",
                            isAdmin = isAdmin,
                            isBuying = buyingItemId == product.id,
                            grid = false,
                            modifier = Modifier.fillMaxWidth(),
                            onBuy = { buyTarget = product },
                            onEdit = { editorTarget = product },
                            onDelete = { deleteTarget = product }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            }
        } else {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(bottom = 108.dp)
            ) {
                Spacer(Modifier.height(18.dp))
                Text("Мои покупки", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(
                    "Все полученные промокоды в одном месте.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                if (purchasedItems.isEmpty()) {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.ShoppingBasket,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(9.dp))
                            Text("Покупок пока нет", fontWeight = FontWeight.SemiBold)
                            Text(
                                "После покупки товара его промокод появится здесь.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    purchasedItems.forEach { bought ->
                        Surface(
                            Modifier.fillMaxWidth().padding(bottom = 9.dp),
                            shape = RoundedCornerShape(15.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                                Text(bought.name.ifBlank { "Покупка" }, fontWeight = FontWeight.SemiBold)
                                if (bought.claimedAt.isNotBlank()) {
                                    Text(
                                        "Получено: ${formatClaimedAt(bought.claimedAt)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        bought.promocode,
                                        Modifier.weight(1f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(bought.promocode))
                                    }) { Text("Копировать") }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (createOpen || editorTarget != null) {
        ProductEditorDialog(
            initial = editorTarget,
            partners = partners,
            categories = categories,
            onDismiss = { createOpen = false; editorTarget = null },
            onSave = { request ->
                val editing = editorTarget
                if (editing == null) onCreateProduct(request) else onUpdateProduct(editing.id, request)
                createOpen = false
                editorTarget = null
            }
        )
    }
    deleteTarget?.let { product ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить товар?") },
            text = { Text("Товар «${product.name}» будет удалён из магазина.") },
            confirmButton = { TextButton(onClick = { onDeleteProduct(product); deleteTarget = null }) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Отмена") } }
        )
    }
    buyTarget?.let { product ->
        AlertDialog(
            onDismissRequest = { buyTarget = null },
            title = { Text("Подтвердить покупку") },
            text = { Text("Купить «${product.name}» за ${product.price} Sportcoins? После успешной покупки сервер выдаст промокод.") },
            confirmButton = {
                TextButton(onClick = { onBuyProduct(product); buyTarget = null }, enabled = buyingItemId == null) { Text("Купить") }
            },
            dismissButton = { TextButton(onClick = { buyTarget = null }) { Text("Отмена") } }
        )
    }
    purchaseCode?.let { code ->
        AlertDialog(
            onDismissRequest = onDismissPurchase,
            title = { Text("Покупка выполнена") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    purchaseItemName?.takeIf { it.isNotBlank() }?.let {
                        Text("Товар: $it", fontWeight = FontWeight.SemiBold)
                    }
                    purchaseClaimedAt?.takeIf { it.isNotBlank() }?.let {
                        Text("Получено: ${formatClaimedAt(it)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Твой промокод:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                        Text(code, modifier = Modifier.fillMaxWidth().padding(14.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Text("Промокод также сохранён в разделе «Мои покупки».", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(AnnotatedString(code)); onDismissPurchase() }) { Text("Скопировать") }
            },
            dismissButton = { TextButton(onClick = onDismissPurchase) { Text("Закрыть") } }
        )
    }
}

private fun formatClaimedAt(raw: String): String {
    val value = raw.trim()
    if (value.isBlank()) return value
    return value.replace("T", " ").removeSuffix("Z").take(19)
}

@Composable
private fun ShopProductCard(
    product: ShopItem,
    categoryName: String,
    partnerName: String,
    isAdmin: Boolean,
    isBuying: Boolean,
    grid: Boolean,
    modifier: Modifier = Modifier,
    onBuy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (grid) {
            Column(Modifier.fillMaxWidth().padding(11.dp)) {
                Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Inventory2, null, tint = Color(0xFF496900), modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(9.dp))
                Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
                Text("$categoryName · $partnerName", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${product.price} ✦", color = Color(0xFF00AFC6), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (isAdmin) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Edit, "Изменить", modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Delete, "Удалить", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                    }
                }
                Button(onClick = onBuy, enabled = !isBuying, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    if (isBuying) CircularProgressIndicator(Modifier.size(17.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text("Купить", fontSize = 12.sp)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEAF3DA)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Inventory2, null, tint = Color(0xFF496900), modifier = Modifier.size(27.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(product.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("$categoryName · $partnerName", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${product.price} ✦", color = Color(0xFF00AFC6), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            if (product.isConsumable) "Расходуемый · повторные покупки при наличии промокодов"
                            else "Многоразовый · одна покупка на пользователя",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                if (isAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Изменить") }
                        OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Удалить", color = MaterialTheme.colorScheme.error) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Button(onClick = onBuy, enabled = !isBuying, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF496900))) {
                    if (isBuying) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text("Купить за ${product.price} ✦", color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    initial: ShopItem?,
    partners: List<Partner>,
    categories: List<ShopCategory>,
    onDismiss: () -> Unit,
    onSave: (ShopItemRequest) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var price by remember(initial?.id) { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var categoryId by remember(initial?.id) { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id) }
    var partnerId by remember(initial?.id) { mutableStateOf(initial?.partnerId ?: partners.firstOrNull()?.id) }
    var isConsumable by remember(initial?.id) { mutableStateOf(initial?.isConsumable ?: true) }
    var partnerMenu by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }
    var validation by remember { mutableStateOf<String?>(null) }
    val partnerName = partners.firstOrNull { it.id == partnerId }?.name
    val categoryName = categories.firstOrNull { it.id == categoryId }?.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Добавить товар" else "Редактировать товар") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    price, { price = it.filter(Char::isDigit) }, label = { Text("Цена в Sportcoins *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Text("Категория *", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = categories.isNotEmpty()) {
                        Text(categoryName ?: "Сначала создайте категорию", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("▾")
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        categories.forEach { category -> DropdownMenuItem(text = { Text(category.name) }, onClick = { categoryId = category.id; categoryMenu = false }) }
                    }
                }
                Text("Партнёр-поставщик *", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    OutlinedButton(onClick = { partnerMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = partners.isNotEmpty()) {
                        Text(partnerName ?: "Сначала добавьте партнёра", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("▾")
                    }
                    DropdownMenu(expanded = partnerMenu, onDismissRequest = { partnerMenu = false }) {
                        partners.forEach { partner -> DropdownMenuItem(text = { Text(partner.name) }, onClick = { partnerId = partner.id; partnerMenu = false }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Расходуемый товар", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Включено — можно покупать повторно, но для каждой покупки нужен свободный промокод. Выключено — товар можно купить один раз и использовать многократно.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = isConsumable, onCheckedChange = { isConsumable = it })
                }
                if (categories.isEmpty()) Text("Сначала создайте категорию магазина.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                if (partners.isEmpty()) Text("Сначала создайте партнёра в разделе «Партнёры».", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedPrice = price.toIntOrNull()
                    validation = when {
                        title.isBlank() -> "Введите название товара."
                        title.trim().length > 50 -> "Название не должно превышать 50 символов."
                        parsedPrice == null || parsedPrice < 0 -> "Цена должна быть целым числом не меньше нуля."
                        categoryId == null || categories.none { it.id == categoryId } -> "Выберите категорию."
                        partnerId == null || partners.none { it.id == partnerId } -> "Выберите партнёра."
                        else -> null
                    }
                    if (validation == null) onSave(
                        ShopItemRequest(partnerId!!, categoryId!!, title.trim(), parsedPrice!!, isConsumable)
                    )
                },
                enabled = partners.isNotEmpty() && categories.isNotEmpty()
            ) { Text(if (initial == null) "Создать" else "Сохранить") }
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
