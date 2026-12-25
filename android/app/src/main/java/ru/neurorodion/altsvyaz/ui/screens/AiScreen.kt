package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField


import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.theme.ChatBg
import ru.neurorodion.altsvyaz.ui.theme.BubbleIn
import ru.neurorodion.altsvyaz.ui.theme.BubbleOut
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

@Composable
fun AiScreen(session: Session, repository: NetworkRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var history by remember { mutableStateOf(listOf<AiMessage>(AiMessage("АльтСвязь ИИ", "Привет! Я ваш ИИ-напарник. Задайте вопрос или нажмите 🎤.", false))) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || busy) return
        history = history + AiMessage("Ты", trimmed, true)
        input = ""
        busy = true
        scope.launch {
            try {
                val (resp, ok) = repository.aiChat(trimmed, history.filter { it.text.isNotBlank() }.takeLast(10).map { if (it.mine) "user" to it.text else "assistant" to it.text })
                val reply = if (ok && resp != null) Json.get(resp, "reply") else null
                history = history + AiMessage("АльтСвязь ИИ", reply?.ifEmpty { "(пустой ответ)" } ?: (if (ok) "(пустой ответ)" else "Ошибка: " + (Json.get(resp, "error").ifEmpty { "нет ответа" })), false)
            } catch (e: Exception) {
                history = history + AiMessage("АльтСвязь ИИ", "Ошибка: ${e.message ?: "нет соединения"}", false)
            } finally {
                busy = false
            }
        }
    }


    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) send(matches.first())
        }
    }

    Scaffold(
        containerColor = ChatBg,
        topBar = {
            Surface(color = Paper, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        "ИИ-Напарник",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                    )
                    Text(
                        "Карманный ИИ: спросите или используйте голосовой ввод.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }
        },
        bottomBar = {
            Surface(color = Paper, shadowElevation = 6.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AssistChip(
                            onClick = { send("Придумай пост для канала") },
                            label = { Text("Придумай пост", color = RoyalBlue, style = androidx.compose.material3.MaterialTheme.typography.labelLarge) },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp)) },
                            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = RoyalBlue.copy(0.10f)),
                        )
                        AssistChip(
                            onClick = { send("Переведи текст") },
                            label = { Text("Переведи текст", color = RoyalBlue, style = androidx.compose.material3.MaterialTheme.typography.labelLarge) },
                            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp)) },
                            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = RoyalBlue.copy(0.10f)),
                        )
                        AssistChip(
                            onClick = { send("Помоги с идеей") },
                            label = { Text("Помоги с идеей", color = RoyalBlue, style = androidx.compose.material3.MaterialTheme.typography.labelLarge) },
                            leadingIcon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp)) },
                            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = RoyalBlue.copy(0.10f)),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(SearchBg, RoundedCornerShape(24.dp))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(color = InkMain),
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 4,
                            )
                            if (input.isBlank()) {
                                Text(
                                    "Задайте вопрос ИИ…",
                                    color = InkTertiary,
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        Spacer(Modifier.size(8.dp))
                        IconButton(onClick = {
                            try {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                                intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажите сообщение для ИИ")
                                voiceLauncher.launch(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Голосовой ввод недоступен на этом устройстве", Toast.LENGTH_LONG).show()
                            }
                        }) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Голосовой ввод", tint = InkSecondary)
                        }
                        IconButton(
                            onClick = { send(input) },
                            enabled = input.isNotBlank() && !busy,
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Отправить", tint = if (input.isNotBlank() && !busy) RoyalBlue else InkTertiary)
                        }
                    }
                }
            }
        },
    ) { padding ->
        val listState = rememberLazyListState()
        LaunchedEffect(history.size) {
            if (history.isNotEmpty()) listState.animateScrollToItem(history.size - 1)
        }
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(history) { msg ->
                    Bubble(msg)
                }
            }
            if (busy) {
                LinearProgressIndicator(color = RoyalBlue, trackColor = Color.Transparent)
            }
        }
    }
}

private data class AiMessage(val who: String, val text: String, val mine: Boolean)

@Composable
private fun Bubble(msg: AiMessage) {
    val mine = msg.mine
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (mine) 20.dp else 4.dp,
                topEnd = if (mine) 4.dp else 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp,
            ),
            color = if (mine) BubbleOut else BubbleIn,
            shadowElevation = if (mine) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth(0.82f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!mine) {
                    Text(
                        msg.who,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    msg.text,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    color = if (mine) Color.White else InkMain,
                    lineHeight = 21.sp,
                )
            }
        }
    }
}
