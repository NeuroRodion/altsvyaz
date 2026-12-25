package ru.neurorodion.altsvyaz.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.theme.ChatBg
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

/** Полноэкранная жёсткая блокировка для пользователей младше 18 лет: без входа в чаты, звонки и знакомства. */
@Composable
fun UnderageBlockedScreen(onExit: (() -> Unit)? = null) {
    Surface(modifier = Modifier.fillMaxSize(), color = ChatBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .background(Color(0xFFDC2626).copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                    .border(1.5.dp, Color(0xFFDC2626).copy(alpha = 0.45f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "18+",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFDC2626),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Доступ запрещён (18+) · Приложение АльтСвязь предназначено строго для пользователей, которым исполнилось 18 лет",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkMain,
                textAlign = TextAlign.Center,
            )
            if (onExit != null) {
                Spacer(Modifier.height(28.dp))
                TextButton(onClick = onExit) {
                    Text("Закрыть приложение", color = InkTertiary)
                }
            }
        }
    }
}

@Composable
fun AgeGateScreen(session: Session, onPassed: () -> Unit, onExit: () -> Unit) {
    var ageInput by remember { mutableStateOf("") }
    var ageConfirmed by remember { mutableStateOf(false) }
    var agreeChecked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var blocked by remember { mutableStateOf(session.isUnderageBlocked) }

    fun blockUnderage() {
        session.isUnderageBlocked = true
        session.ageOk = false
        blocked = true
    }

    if (blocked || session.isUnderageBlocked) {
        UnderageBlockedScreen(onExit = onExit)
        return
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ChatBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = RoyalBlue.copy(.45f))
                    .background(
                        Brush.linearGradient(colors = listOf(Color(0xFF1E40AF), Color(0xFF2563EB))),
                        RoundedCornerShape(28.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "A", fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
            Text(text = "АльтСвязь", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = InkMain)
            Text(
                text = "Для использования приложения вам должно быть не менее 18 лет. Подтвердите возраст.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = ageInput,
                onValueChange = { v ->
                    ageInput = v.filter { it.isDigit() }.take(3)
                    ageConfirmed = false
                    error = ""
                },
                label = { Text("Ваш возраст (полных лет)") },
                placeholder = { Text("например, 21") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AgeChoiceButton(
                    title = "Мне уже исполнилось 18 лет",
                    selected = ageConfirmed,
                    accent = RoyalBlue,
                    modifier = Modifier.weight(1f),
                ) {
                    val entered = ageInput.trim().toIntOrNull()
                    if (ageInput.isNotBlank() && entered == null) {
                        error = "Введите возраст цифрами"
                    } else if (entered != null && entered < 18) {
                        blockUnderage()
                    } else {
                        ageConfirmed = true
                        error = ""
                    }
                }
                AgeChoiceButton(
                    title = "Мне меньше 18 лет",
                    selected = false,
                    accent = Color(0xFFDC2626),
                    modifier = Modifier.weight(1f),
                ) {
                    blockUnderage()
                }
            }
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                checked = agreeChecked,
                title = "Я согласен(на) с Правилами и Политикой конфиденциальности",
                subtitle = "Чат модерируется, жалобы обрабатываются создателем",
                onClick = { agreeChecked = !agreeChecked; error = "" },
            )
            if (error.isNotBlank()) {
                Text(
                    text = error,
                    color = Color(0xFFDC2626),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val entered = ageInput.trim().toIntOrNull()
                    if (ageInput.isNotBlank()) {
                        if (entered == null) { error = "Введите возраст цифрами"; return@Button }
                        if (entered < 18) { blockUnderage(); return@Button }
                        ageConfirmed = true
                    }
                    if (!ageConfirmed) {
                        error = "Укажите возраст или выберите «Мне уже исполнилось 18 лет»"
                        return@Button
                    }
                    if (!agreeChecked) { error = "Необходимо согласие с правилами"; return@Button }
                    session.ageOk = true
                    onPassed()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = Color.White,
                ),
            ) {
                Text("Подтвердить и продолжить", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "Выйти",
                style = MaterialTheme.typography.bodyMedium,
                color = InkTertiary,
                modifier = Modifier.padding(top = 16.dp).clickable { onExit() },
            )
        }
    }
}

@Composable
fun AgeChoiceButton(
    title: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.10f) else Paper,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) accent else Hairline,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) accent else InkMain,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ChoiceRow(checked: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Paper,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (checked) RoyalBlue else Hairline),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(if (checked) RoyalBlue else Color.Transparent, RoundedCornerShape(6.dp))
                    .border(1.5.dp, if (checked) RoyalBlue else Hairline, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = InkMain, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
    }
}
