package com.sportakus.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sportakus.auth.data.api.WorkoutTag

@Composable
fun AdminTagListScreen(
    tags: List<WorkoutTag>,
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (WorkoutTag) -> Unit,
    onDelete: (WorkoutTag) -> Unit
) {
    var deleteTarget by remember { mutableStateOf<WorkoutTag?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text("Управление тегами", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Теги для настройки выдачи тренировок", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRefresh, enabled = !isLoading) {
                Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Surface(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).clickable(onClick = onAdd),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(17.dp)
            ) {
                Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Text("Добавить тег", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Создать новый тег для тренировок", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (isLoading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(errorMessage, Modifier.padding(13.dp), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
            Text("${tags.size} тегов", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(9.dp))
            tags.forEach { tag ->
                Surface(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Column(Modifier.padding(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(tag.name, Modifier.weight(1f).padding(start = 9.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("ID ${tag.id}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(9.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onEdit(tag) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Редактировать")
                            }
                            OutlinedButton(
                                onClick = { deleteTarget = tag },
                                modifier = Modifier.weight(.72f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Удалить")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
            }
            if (!isLoading && tags.isEmpty() && errorMessage.isNullOrBlank()) {
                Text("Тегов пока нет. Создайте первый тег.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    deleteTarget?.let { tag ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить тег?") },
            text = { Text("«${tag.name}» будет удалён на сервере. Тренировки, ссылающиеся на этот тег, могут потерять связь с ним.") },
            confirmButton = {
                TextButton(onClick = { onDelete(tag); deleteTarget = null }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Отмена") } }
        )
    }
}

@Composable
fun AdminTagEditorScreen(
    initial: WorkoutTag?,
    isSaving: Boolean,
    message: String?,
    onCancel: () -> Unit,
    onSave: (code: String, name: String) -> Unit
) {
    var code by remember(initial?.id) { mutableStateOf("") }
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var validation by remember(initial?.id) { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel, enabled = !isSaving) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(
                if (initial == null) "Новый тег" else "Редактировать тег",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(10.dp))
            Text("Системный код", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.take(50); validation = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("RUNNING") },
                singleLine = true,
                supportingText = { Text("Обязательное поле · до 50 символов") }
            )
            if (initial != null) {
                Text(
                    "Сервер не возвращает системный код в GET /api/tags. При редактировании введите код тега заново (обычно тот же, что был задан при создании).",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("Название, которое увидит пользователь", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100); validation = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("🏃‍♀️ Бег") },
                singleLine = true,
                supportingText = { Text("Обязательное поле · до 100 символов") }
            )
            if (!validation.isNullOrBlank()) {
                Text(validation.orEmpty(), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(message, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(.8f), enabled = !isSaving) { Text("Отмена") }
            Button(
                onClick = {
                    validation = when {
                        code.isBlank() -> "Введите системный код тега."
                        name.isBlank() -> "Введите название тега."
                        else -> null
                    }
                    if (validation == null) onSave(code.trim(), name.trim())
                },
                modifier = Modifier.weight(1.2f),
                enabled = !isSaving
            ) {
                if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(if (initial == null) "Создать тег" else "Сохранить")
            }
        }
    }
}
