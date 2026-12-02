package com.sportakus.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sportakus.auth.data.api.*

@Composable
fun AdminTasksScreen(
    tasks: List<ServerWorkoutTask>,
    isLoading: Boolean,
    message: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenExercises: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (ServerWorkoutTask) -> Unit,
    onComposition: (ServerWorkoutTask) -> Unit,
    onDelete: (ServerWorkoutTask) -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Управление заданиями", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefresh, enabled = !isLoading) { Icon(Icons.Filled.Refresh, contentDescription = "Обновить") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Задание") }
            OutlinedButton(onClick = onOpenExercises, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.FitnessCenter, null); Spacer(Modifier.width(6.dp)); Text("Упражнения") }
        }
        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
        message?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        if (!isLoading && tasks.isEmpty()) Text("Заданий пока нет. Создайте первое задание.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tasks.forEach { task ->
                Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(task.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(task.description.ifBlank { "Без описания" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${task.estimatedDurationMinutes} мин · ${task.exerciseLinks.size} упражн. · ${task.tags.size} тегов", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onComposition(task) }) { Icon(Icons.Filled.PlaylistAdd, null); Text("Состав") }
                            TextButton(onClick = { onEdit(task) }) { Icon(Icons.Filled.Edit, null); Text("Изменить") }
                            TextButton(onClick = { onDelete(task) }) { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error); Text("Удалить", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminExercisesScreen(
    exercises: List<ServerExercise>, isLoading: Boolean, message: String?,
    onBack: () -> Unit, onRefresh: () -> Unit, onAdd: () -> Unit,
    onEdit: (ServerExercise) -> Unit, onDelete: (ServerExercise) -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Упражнения", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefresh, enabled = !isLoading) { Icon(Icons.Filled.Refresh, contentDescription = "Обновить") }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить упражнение") }
        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
        message?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        if (!isLoading && exercises.isEmpty()) Text("Упражнений пока нет.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            exercises.forEach { exercise ->
                Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ExerciseAnimationImage(exercise.animation, Modifier.size(width = 96.dp, height = 82.dp))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(exercise.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(exercise.description.ifBlank { "Без описания" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            Text("${exercise.defaultCalories} ккал · ${exercise.reward} наградных коинов", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onEdit(exercise) }) { Icon(Icons.Filled.Edit, null); Text("Изменить") }
                                TextButton(onClick = { onDelete(exercise) }) { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error); Text("Удалить", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTaskEditorScreen(initial: ServerWorkoutTask?, saving: Boolean, message: String?, onCancel: () -> Unit, onSave: (TaskUpsertRequest) -> Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var duration by remember(initial?.id) { mutableStateOf(initial?.estimatedDurationMinutes?.takeIf { it > 0 }?.toString().orEmpty()) }
    var cover by remember(initial?.id) { mutableStateOf(initial?.coverImage.orEmpty()) }
    var validation by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text(if (initial == null) "Новое задание" else "Редактирование задания", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Название *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(description, { description = it }, label = { Text("Описание") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Длительность, мин *") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            OutlinedTextField(cover, { cover = it }, label = { Text("Ссылка на обложку *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Задание объединяет упражнения и теги. Состав редактируется отдельно после сохранения.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            (validation ?: message)?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(onClick = {
            val minutes = duration.toIntOrNull()
            val validUrl = cover.trim().startsWith("https://") || cover.trim().startsWith("http://")
            validation = when { name.isBlank() -> "Введите название."; name.length > 255 -> "Название не должно превышать 255 символов."; minutes == null || minutes <= 0 -> "Длительность должна быть больше нуля."; !validUrl || cover.length > 255 -> "Введите корректную ссылку на обложку (до 255 символов)."; else -> null }
            if (validation == null) onSave(TaskUpsertRequest(name.trim(), description.trim(), minutes!!, cover.trim()))
        }, enabled = !saving, modifier = Modifier.fillMaxWidth().padding(16.dp)) { if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Сохранить задание") }
    }
}

@Composable
fun AdminServerExerciseEditorScreen(initial: ServerExercise?, saving: Boolean, message: String?, onCancel: () -> Unit, onSave: (ExerciseUpsertRequest) -> Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var animation by remember(initial?.id) { mutableStateOf(initial?.animation.orEmpty()) }
    var calories by remember(initial?.id) { mutableStateOf(initial?.defaultCalories?.takeIf { it > 0 }?.toString().orEmpty()) }
    var reward by remember(initial?.id) { mutableStateOf(initial?.reward?.takeIf { it > 0 }?.toString().orEmpty()) }
    var validation by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Text(if (initial == null) "Новое упражнение" else "Редактирование упражнения", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Название *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(description, { description = it }, label = { Text("Описание") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            OutlinedTextField(animation, { animation = it }, label = { Text("URL анимации *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (animation.startsWith("http://") || animation.startsWith("https://")) {
                ExerciseAnimationImage(animation.trim(), Modifier.fillMaxWidth().height(150.dp))
            }
            OutlinedTextField(calories, { calories = it }, label = { Text("Калории по умолчанию *") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            OutlinedTextField(reward, { reward = it.filter(Char::isDigit) }, label = { Text("Награда *") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            Text("Для каждого упражнения задаётся собственная ссылка на анимацию. Разрешены URL http/https, до 255 символов.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            (validation ?: message)?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(onClick = {
            val calorieValue = calories.replace(',', '.').toDoubleOrNull()
            val rewardValue = reward.toIntOrNull()
            val validUrl = animation.trim().startsWith("https://") || animation.trim().startsWith("http://")
            validation = when { name.isBlank() -> "Введите название."; name.length > 255 -> "Название не должно превышать 255 символов."; !validUrl || animation.length > 255 -> "Укажите корректный URL анимации длиной до 255 символов."; calorieValue == null || calorieValue <= 0.0 -> "Калории должны быть числом больше нуля."; rewardValue == null || rewardValue <= 0 -> "Награда должна быть целым числом больше нуля."; else -> null }
            if (validation == null) onSave(ExerciseUpsertRequest(name.trim(), description.trim(), animation.trim(), calorieValue!!, rewardValue!!))
        }, enabled = !saving, modifier = Modifier.fillMaxWidth().padding(16.dp)) { if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Сохранить упражнение") }
    }
}

@Composable
fun AdminTaskCompositionScreen(
    task: ServerWorkoutTask, exercises: List<ServerExercise>, tags: List<WorkoutTag>, saving: Boolean, message: String?,
    onBack: () -> Unit, onSave: (List<TaskExerciseLink>, List<Int>) -> Unit
) {
    val repeats = remember(task.id, task.exerciseLinks) { mutableStateMapOf<Int, String>().apply { task.exerciseLinks.forEach { put(it.exerciseId, it.repeats.toString()) } } }
    val selectedOrder = remember(task.id, task.exerciseLinks) { mutableStateListOf<Int>().apply { addAll(task.exerciseLinks.map { it.exerciseId }) } }
    val selectedTags = remember(task.id, task.tagIds) { mutableStateListOf<Int>().apply { addAll(task.tagIds) } }
    var validation by remember(task.id) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад") }
            Column { Text("Состав задания", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(task.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Упражнения и порядок", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            val orderedExercises = selectedOrder.mapNotNull { id -> exercises.firstOrNull { it.id == id } } + exercises.filter { it.id !in selectedOrder }
            orderedExercises.forEach { exercise ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = repeats.containsKey(exercise.id), onCheckedChange = { checked ->
                            if (checked) {
                                repeats[exercise.id] = "10"
                                if (exercise.id !in selectedOrder) selectedOrder.add(exercise.id)
                            } else {
                                repeats.remove(exercise.id)
                                selectedOrder.remove(exercise.id)
                            }
                        })
                        ExerciseAnimationImage(exercise.animation, Modifier.size(width = 76.dp, height = 58.dp))
                        Column(Modifier.weight(1f)) {
                            Text(exercise.name, fontWeight = FontWeight.Medium)
                            Text("${exercise.defaultCalories} ккал · награда ${exercise.reward}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (repeats.containsKey(exercise.id)) {
                            Column {
                                IconButton(onClick = {
                                    val index = selectedOrder.indexOf(exercise.id)
                                    if (index > 0) { selectedOrder.removeAt(index); selectedOrder.add(index - 1, exercise.id) }
                                }, enabled = selectedOrder.indexOf(exercise.id) > 0, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Выше") }
                                IconButton(onClick = {
                                    val index = selectedOrder.indexOf(exercise.id)
                                    if (index in 0 until selectedOrder.lastIndex) { selectedOrder.removeAt(index); selectedOrder.add(index + 1, exercise.id) }
                                }, enabled = selectedOrder.indexOf(exercise.id) in 0 until selectedOrder.lastIndex, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Ниже") }
                            }
                            OutlinedTextField(value = repeats[exercise.id].orEmpty(), onValueChange = { repeats[exercise.id] = it.filter(Char::isDigit) }, label = { Text("Повторы") }, modifier = Modifier.width(96.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Теги задания", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            tags.forEach { tag ->
                Row(Modifier.fillMaxWidth().clickable { if (tag.id in selectedTags) selectedTags.remove(tag.id) else selectedTags.add(tag.id) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = tag.id in selectedTags, onCheckedChange = { checked -> if (checked && tag.id !in selectedTags) selectedTags.add(tag.id) else selectedTags.remove(tag.id) })
                    Text(tag.name)
                }
            }
            (validation ?: message)?.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(12.dp))
        }
        Button(onClick = {
            val invalidRepeats = selectedOrder.any { id -> repeats[id]?.toIntOrNull()?.let { it > 0 } != true }
            if (invalidRepeats) {
                validation = "Для каждого выбранного упражнения укажите число повторений больше нуля."
            } else {
                validation = null
                val links = selectedOrder.mapNotNull { id -> repeats[id]?.toIntOrNull()?.let { TaskExerciseLink(id, it) } }
                onSave(links, selectedTags.toList())
            }
        }, enabled = !saving, modifier = Modifier.fillMaxWidth().padding(16.dp)) { if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Сохранить состав задания") }
    }
}
