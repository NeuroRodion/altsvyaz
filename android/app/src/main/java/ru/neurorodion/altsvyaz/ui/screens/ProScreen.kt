package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import ru.neurorodion.altsvyaz.BuildConfig
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.paletteFor

/**
 * АльтСвязь PRO — экран оформления подписки (сборка с сайта).
 *
 * Оплата проходит на стороне сайта через ЮKassa (СБП или банковская карта):
 * приложение создаёт платёж (POST /api/pro/pay) и открывает полученную ссылку
 * в браузере. В сборке RuStore экран не открывается из настроек — там вместо
 * сторонних кнопок оплаты показывается информационная шторка.
 */
private data class ProPlan(val id: String, val title: String, val price: String, val desc: String)

private val FALLBACK_PLANS = listOf(
    ProPlan("premium_1", "Премиум · 1 месяц", "249", "Все возможности PRO на 30 дней"),
    ProPlan("premium_3", "Премиум · 3 месяца", "590", "Выгоднее — 197 ₽ в месяц"),
    ProPlan("premium_12", "Премиум · 12 месяцев", "1790", "Максимальная выгода — 149 ₽ в месяц"),
)

private fun parsePlans(o: JSONObject?): List<ProPlan> {
    val arr: JSONArray = o?.optJSONArray("packages") ?: return FALLBACK_PLANS
    val out = ArrayList<ProPlan>()
    for (i in 0 until arr.length()) {
        val p = arr.optJSONObject(i) ?: continue
        val id = p.optString("id", "")
        if (id.isBlank()) continue
        val label = p.optString("label", id).replace("👑", "").replace("🚀", "").trim()
        out.add(
            ProPlan(
                id = id,
                title = label.ifBlank { id },
                price = p.optString("price", ""),
                desc = p.optString("desc", ""),
            )
        )
    }
    return out.ifEmpty { FALLBACK_PLANS }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProSubscriptionScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = paletteFor(AltThemeState.mode)

    var loading by remember { mutableStateOf(true) }
    var plans by remember { mutableStateOf(FALLBACK_PLANS) }
    var selectedId by remember { mutableStateOf("premium_1") }
    var paying by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var isPro by remember { mutableStateOf(session.profileIsPro || session.isCreator) }

    fun refreshStatus(showToast: Boolean = false) {
        scope.launch {
            checking = true
            try {
                val active = repository.proStatus()
                isPro = active || session.isCreator
                if (showToast) {
                    Toast.makeText(
                        context,
                        if (isPro) "АльтСвязь PRO активирован" else "Оплата пока не подтверждена",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (_: Exception) {
                if (showToast) Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
            checking = false
        }
    }

    LaunchedEffect(Unit) {
        try {
            val info = repository.proInfo()
            plans = parsePlans(info)
            val activeId = plans.firstOrNull { it.id == "premium_1" }?.id ?: plans.first().id
            selectedId = activeId
            isPro = session.profileIsPro || session.isCreator
        } catch (_: Exception) {
            plans = FALLBACK_PLANS
        }
        loading = false
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = {
                    Text("АльтСвязь PRO", style = MaterialTheme.typography.titleLarge, color = InkMain)
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = InkMain)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper, titleContentColor = InkMain),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Шапка
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoyalBlue, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Column {
                    Text(
                        "Расширенная приватность",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Режим невидимки, скрытие фото от посторонних и защита от звонков незнакомцев.",
                        color = Color.White.copy(alpha = 0.86f),
                        style = AltType.Caption,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Что входит в PRO", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = InkMain)
            Spacer(Modifier.height(8.dp))
            ProFeatureRow(Icons.Rounded.VisibilityOff, "Режим невидимки", "Скрывает статус «в сети» и время захода")
            ProFeatureRow(Icons.Rounded.CameraAlt, "Скрытие фото профиля", "Фото видят только собеседники и контакты")
            ProFeatureRow(Icons.Rounded.PhoneDisabled, "Только знакомые звонки", "Незнакомцы не смогут позвонить вам")

            Spacer(Modifier.height(18.dp))
            Text("Выберите тариф", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = InkMain)
            Spacer(Modifier.height(8.dp))
            if (loading) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp)
                }
            } else {
                plans.forEach { plan ->
                    val selected = plan.id == selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(
                                width = if (selected) 1.5.dp else 0.5.dp,
                                color = if (selected) palette.accent else Hairline,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .background(
                                if (selected) palette.accent.copy(alpha = 0.07f) else Paper,
                                RoundedCornerShape(16.dp),
                            )
                            .clickable { selectedId = plan.id }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.title, color = InkMain, fontWeight = FontWeight.SemiBold)
                            if (plan.desc.isNotBlank()) {
                                Text(plan.desc, style = AltType.Caption, color = InkSecondary)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (plan.price.isNotBlank()) "${plan.price} ₽" else "—",
                            color = if (selected) palette.accent else InkMain,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            if (isPro) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("АльтСвязь PRO активен", color = Color(0xFF16A34A), fontWeight = FontWeight.SemiBold)
                }
            } else if (!BuildConfig.IS_RUSTORE) {
                val chosen = plans.firstOrNull { it.id == selectedId } ?: plans.first()
                Button(
                    onClick = {
                        if (paying) return@Button
                        paying = true
                        scope.launch {
                            try {
                                val (resp, ok) = repository.proPay(chosen.id)
                                val url = resp?.optString("url", "") ?: ""
                                if (ok && url.isNotBlank()) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Не удалось открыть страницу оплаты", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось создать платёж"
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                }
                            } catch (_: Exception) {
                                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_LONG).show()
                            }
                            paying = false
                        }
                    },
                    enabled = !paying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (paying) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (chosen.price.isNotBlank()) "Оплатить ${chosen.price} ₽ на сайте" else "Оплатить на сайте",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Оплата по СБП или банковской картой на сайте АльтСвязь. Подписка активируется автоматически после подтверждения платежа.",
                    style = AltType.Caption,
                    color = InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = { refreshStatus(showToast = true) },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (checking) "Проверяем…" else "Я оплатил — проверить статус",
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = InkMain)
            Text(subtitle, style = AltType.Caption, color = InkSecondary)
        }
    }
}
