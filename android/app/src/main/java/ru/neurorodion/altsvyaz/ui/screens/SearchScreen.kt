package ru.neurorodion.altsvyaz.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.Channel
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.OfficialChannelInfo
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

/** Правильное склонение «N подписчик / подписчика / подписчиков». */
internal fun subscribersLabel(count: Int): String {
    val n = count.coerceAtLeast(0)
    val mod100 = n % 100
    val mod10 = n % 10
    val word = when {
        mod100 in 11..14 -> "подписчиков"
        mod10 == 1 -> "подписчик"
        mod10 in 2..4 -> "подписчика"
        else -> "подписчиков"
    }
    return "$n $word"
}

/**
 * Каталог публичных каналов («🔍 Поиск каналов»).
 *
 * Показывает официальный канал «АльтСвязь · Новости» с реальным счётчиком
 * подписчиков и кнопкой «Подписаться» в 1 клик (POST /api/channel/subscribe,
 * без добавления в друзья), а также публичные каналы пользователей.
 */
@Composable
fun ChannelSearchScreen(
    session: Session,
    repository: NetworkRepository,
    onDismiss: () -> Unit,
    onOpenOfficial: (String) -> Unit,
    onOpenUserChannel: (Channel) -> Unit,
    onSubscriptionChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var official by remember { mutableStateOf(OfficialChannelInfo()) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }

    suspend fun load() {
        try {
            val cat = repository.channelCatalog(query.trim())
            official = cat.official
            channels = cat.channels
            loadError = ""
        } catch (_: Exception) {
            loadError = "Не удалось загрузить каталог каналов"
        }
        loading = false
    }

    LaunchedEffect(query) {
        delay(180)
        load()
    }

    fun toggleSubscribe() {
        if (busy) return
        busy = true
        val wantUnsubscribe = official.subscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    val newSub = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val fallbackCount = official.subscribers + if (newSub) 1 else -1
                    val count = resp?.optInt("subscribers", fallbackCount) ?: fallbackCount
                    official = official.copy(
                        subscribed = newSub,
                        subscribers = count.coerceAtLeast(0),
                    )
                    onSubscriptionChanged(newSub)
                    Toast.makeText(
                        context,
                        if (newSub) "Вы подписались на «${official.title}»" else "Подписка отменена",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (_: Exception) { }
            busy = false
        }
    }

    val q = query.trim().lowercase()
    val officialMatches = q.isBlank() ||
        official.title.lowercase().contains(q) ||
        official.subtitle.lowercase().contains(q) ||
        "альтсвязь".contains(q) || "новости".contains(q)
    val filteredChannels = if (q.isBlank()) channels else channels.filter {
        it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
    }

    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = InkMain,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Поиск каналов", style = AltType.ScreenTitle, color = InkMain)
                    Text("Каталог публичных каналов", style = AltType.Caption, color = InkSecondary)
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Название канала…", style = AltType.Body, color = InkTertiary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                },
                textStyle = AltType.Body,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = RoyalBlue,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (loading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Paper),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        if (officialMatches) {
                            item(key = "official_channel_card") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenOfficial(official.title) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BrandAvatar(
                                        kind = BrandKind.CHANNEL,
                                        size = 54,
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                official.title,
                                                style = AltType.ItemTitle,
                                                color = InkMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            VerifiedBadge(
                                                size = 16.dp,
                                                tint = RoyalBlue,
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
                                        Text(
                                            "Официальный канал · ${subscribersLabel(official.subscribers)}",
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (official.isCreator) {
                                            Text(
                                                "Вы — создатель канала",
                                                style = AltType.Meta,
                                                color = RoyalBlue,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (!official.subscribed) {
                                        Button(
                                            onClick = { toggleSubscribe() },
                                            enabled = !busy,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(36.dp),
                                        ) {
                                            if (busy) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            } else {
                                                Text(
                                                    "Подписаться",
                                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    } else {
                                        TextButton(
                                            onClick = { toggleSubscribe() },
                                            enabled = !busy,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                if (busy) "…" else "Вы подписаны",
                                                style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                                                color = RoyalBlue,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (filteredChannels.isNotEmpty()) {
                                    HorizontalDivider(
                                        color = Hairline,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 80.dp),
                                    )
                                }
                            }
                        }
                        itemsIndexed(filteredChannels, key = { index, ch -> "catalog_channel_${ch.id}_$index" }) { index, ch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUserChannel(ch) }
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AvatarCircle(
                                    seed = ch.id.toString(),
                                    size = 54,
                                    isChannel = true,
                                    showOnline = false,
                                    bitmap = null,
                                    modifier = Modifier.size(54.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ch.title,
                                        style = AltType.ItemTitle,
                                        color = InkMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        if (ch.description.isNotBlank()) "Канал · ${ch.description}" else "Публичный канал",
                                        style = AltType.Caption,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = InkTertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (index < filteredChannels.lastIndex) {
                                HorizontalDivider(
                                    color = Hairline,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 80.dp),
                                )
                            }
                        }
                        if (!officialMatches && filteredChannels.isEmpty()) {
                            item(key = "catalog_empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier.size(56.dp).background(SearchBg, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = InkTertiary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    Text(
                                        loadError.ifEmpty { "Каналы не найдены" },
                                        style = AltType.Body,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
