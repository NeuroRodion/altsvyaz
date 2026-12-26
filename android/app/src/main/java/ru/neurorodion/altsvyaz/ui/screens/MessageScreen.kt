package ru.neurorodion.altsvyaz.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.data.AntiScamGuard
import androidx.compose.material.icons.rounded.ContentCopy
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatLastSeen
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.ChatTarget
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.util.MessageSoundPlayer
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import java.io.File
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageScreen(
    session: Session,
    repository: NetworkRepository,
    target: ChatTarget,
    onClose: () -> Unit,
    onOpenProfile: (ProfileData) -> Unit,
    channelAuthorMode: Boolean = session.channelAuthorMode,
    initialCallAudioOnly: Boolean? = null,
    onInitialCallConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isChannel = target.code == "channel"
    val userChannelId = if (target.code.startsWith("userchannel:")) target.code.substringAfter("userchannel:").toLongOrNull() else null
    val isUserChannel = userChannelId != null
    // Р§Р°С‚ СЃ СЃР°РјРёРј СЃРѕР±РѕР№ вЂ” В«РР·Р±СЂР°РЅРЅРѕРµВ» (Р—Р°РјРµС‚РєРё Рё С„Р°Р№Р»С‹): РѕС‚РєСЂС‹РІР°РµС‚СЃСЏ РїРѕ СЃРІРѕРµРјСѓ userKey.
    val isSelf = !isChannel && !isUserChannel &&
        session.userKey.isNotBlank() && target.code == session.userKey
    val chatTitle = if (isSelf) "РР·Р±СЂР°РЅРЅРѕРµ" else target.title
    val code = if (target.code.startsWith("userchannel:")) "" else target.code

    // РљР°РєРѕР№ С‡Р°С‚ СЃРµР№С‡Р°СЃ РѕС‚РєСЂС‹С‚ РЅР° СЌРєСЂР°РЅРµ вЂ” С‡С‚РѕР±С‹ С„РѕРЅРѕРІР°СЏ РґРѕСЃС‚Р°РІРєР° РЅРµ РґСѓР±Р»РёСЂРѕРІР°Р»Р°
    // СѓРІРµРґРѕРјР»РµРЅРёРµ РїРѕ СЃРѕРѕР±С‰РµРЅРёСЋ, РєРѕС‚РѕСЂРѕРµ РїРѕР»СЊР·РѕРІР°С‚РµР»СЊ Рё С‚Р°Рє С‡РёС‚Р°РµС‚.
    DisposableEffect(code) {
        if (code.isNotEmpty()) ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode = code
        onDispose {
            if (ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode == code) {
                ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode = null
            }
        }
    }

    val isOfficialChannel = isChannel
    val selfVerified = session.isVerified || session.isCreator ||
        DeviceUtils.isCreator(session.username, session.displayName)
    // РџСѓР±Р»РёРєРѕРІР°С‚СЊ РїРѕСЃС‚С‹ РІ В«РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚РёВ» РјРѕР¶РµС‚ СЃРѕР·РґР°С‚РµР»СЊ (Р РѕРґРёРѕРЅ / Р РѕРґСЏ / РЅРёРє rodвЂ¦)
    // Р»РёР±Рѕ Р»СЋР±РѕР№ РїРѕР»СЊР·РѕРІР°С‚РµР»СЊ СЃ РІРєР»СЋС‡С‘РЅРЅС‹Рј В«Р РµР¶РёРјРѕРј Р°РІС‚РѕСЂР° РєР°РЅР°Р»Р°В» РІ РїСЂРѕС„РёР»Рµ РєР°РЅР°Р»Р°.
    val canPostOfficial = isOfficialChannel && (
        DeviceUtils.isCreator(session.username, session.displayName) ||
            channelAuthorMode ||
            session.channelAuthorMode
        )

    var messages by remember { mutableStateOf<List<UiMessage>>(emptyList()) }
    var peerOnline by remember { mutableStateOf(false) }
    var peerOnlineLabel by remember { mutableStateOf("") }
    var peerTyping by remember { mutableStateOf(false) }
    var peerBattery by remember { mutableStateOf(-1) }
    var peerLastSeen by remember { mutableStateOf(0L) }
    var peerAvatarUrl by remember { mutableStateOf("") }
    var peerVerified by remember { mutableStateOf(false) }
    var peerPublicKey by remember { mutableStateOf("") }
    var peerUserKey by remember { mutableStateOf("") }
    var peerUsername by remember { mutableStateOf("") }
    var peerKeyWarning by remember { mutableStateOf(false) }
    var e2eeCardOpen by remember { mutableStateOf(false) }
    // В«Р©РёС‚ РѕС‚ РјРѕС€РµРЅРЅРёРєРѕРІВ»: Р»РѕРєР°Р»СЊРЅС‹Р№ Р°РЅР°Р»РёР· РІС…РѕРґСЏС‰РёС… РѕС‚ РЅРµР·РЅР°РєРѕРјС†РµРІ (РїРѕСЃР»Рµ СЂР°СЃС€РёС„СЂРѕРІРєРё).
    val antiScamPeerId = code
    var scamVerdict by remember { mutableStateOf<AntiScamGuard.Verdict?>(null) }
    var scamBlocked by remember(antiScamPeerId) {
        mutableStateOf(antiScamPeerId.isNotBlank() && AntiScamGuard.isBlocked(context, antiScamPeerId))
    }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var lastSoundMsgId by remember { mutableStateOf(-1L) }
    val chatIdForMute = target.code

    // Р¤РѕС‚Рѕ-РІР»РѕР¶РµРЅРёРµ
    var pendingImageB64 by remember { mutableStateOf("") }

    // РР-РїРѕРјРѕС‰РЅРёРє РЅР°Рґ СЃС‚СЂРѕРєРѕР№ РІРІРѕРґР°: 3 СѓРјРЅС‹С… РѕС‚РІРµС‚Р° + СѓР»СѓС‡С€РµРЅРёРµ С‚РµРєСЃС‚Р° (РІРµР¶Р»РёРІРѕ / СЃ СЋРјРѕСЂРѕРј / РєСЂР°С‚РєРѕ)
    var aiMenuOpen by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var aiSuggestBusy by remember { mutableStateOf(false) }
    var aiSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var aiError by remember { mutableStateOf("") }

    // РЎРіРѕСЂР°СЋС‰РёРµ СЃРѕРѕР±С‰РµРЅРёСЏ: 0 вЂ” РІС‹РєР»., 10 вЂ” 10 СЃРµРє, 60 вЂ” 1 РјРёРЅСѓС‚Р°.
    var ttlSec by remember { mutableStateOf(0) }
    // Р–РёРІРѕР№ С‚РёРє РґР»СЏ РѕР±СЂР°С‚РЅРѕРіРѕ РѕС‚СЃС‡С‘С‚Р° РІ РїСѓР·С‹СЂСЏС… СЃРіРѕСЂР°СЋС‰РёС… СЃРѕРѕР±С‰РµРЅРёР№ Рё Р°РІС‚РѕСѓРґР°Р»РµРЅРёСЏ.
    var nowSec by remember { mutableStateOf(System.currentTimeMillis() / 1000.0) }
    // РЈСЃРёР»РµРЅРЅС‹Р№ С‰РёС‚ РѕС‚ РјРѕС€РµРЅРЅРёРєРѕРІ (С‚СѓРјР±Р»РµСЂ РІ РќР°СЃС‚СЂРѕР№РєР°С…).
    var antiScamEnabled by remember { mutableStateOf(session.antiScamEnabled) }

    // Р“РѕР»РѕСЃРѕРІР°СЏ Р·Р°РїРёСЃСЊ
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    var recordDotAlpha by remember { mutableStateOf(1f) }
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }

    // Р РµР¶РёРј Р·Р°РїРёСЃРё: "voice" (рџЋ¤ Р“РѕР»РѕСЃРѕРІРѕРµ) в†” "video_note" (рџ“№ Р’РёРґРµРѕРєСЂСѓР¶РѕС‡РµРє)
    var recordMode by remember { mutableStateOf("voice") }
    var videoDialogOpen by remember { mutableStateOf(false) }

    // РЈРІРµРґРѕРјР»РµРЅРёСЏ РєР°РЅР°Р»Р° (С‚РѕР»СЊРєРѕ С‡РёС‚Р°С‚РµР»Рё РѕС„РёС†РёР°Р»СЊРЅРѕРіРѕ РєР°РЅР°Р»Р°)
    var notificationsOn by remember { mutableStateOf(true) }
    // РџРѕРґРїРёСЃРєР° РЅР° РѕС„РёС†РёР°Р»СЊРЅС‹Р№ РєР°РЅР°Р»: С‚РѕР»СЊРєРѕ РїРѕ СЏРІРЅРѕРјСѓ РЅР°Р¶Р°С‚РёСЋ В«РџРѕРґРїРёСЃР°С‚СЊСЃСЏВ».
    var channelSubscribed by remember { mutableStateOf(false) }
    var channelSubBusy by remember { mutableStateOf(false) }

    // Р–РёРІРѕР№ СЃС‡С‘С‚С‡РёРє СѓС‡Р°СЃС‚РЅРёРєРѕРІ СЃРѕРѕР±С‰РµСЃС‚РІР° / РїРѕРґРїРёСЃС‡РёРєРѕРІ РєР°РЅР°Р»Р°
    var roomTotal by remember { mutableStateOf(0) }
    var roomOnline by remember { mutableStateOf(0) }
    LaunchedEffect(target.code) {
        if (isChannel) {
            // РћС‚РєСЂС‹С‚РёРµ РєР°РЅР°Р»Р° РќР• РїРѕРґРїРёСЃС‹РІР°РµС‚ Р°РІС‚РѕРјР°С‚РёС‡РµСЃРєРё: РїРѕРєР°Р·С‹РІР°РµРј РєРЅРѕРїРєСѓ В«РџРѕРґРїРёСЃР°С‚СЊСЃСЏВ».
            try {
                val (st, ok) = repository.channelStatus()
                if (ok) {
                    channelSubscribed = st?.optBoolean("subscribed", false) == true
                    val subs = st?.optInt("subscribers", 0) ?: 0
                    if (subs > 0) roomTotal = subs
                }
            } catch (_: Exception) { }
            while (true) {
                try {
                    val (rm, ok) = repository.roomMembers("channel")
                    if (ok && rm != null) {
                        roomTotal = rm.totalCount
                        roomOnline = rm.onlineCount
                    }
                } catch (_: Exception) { }
                delay(2500)
            }
        }
    }

    fun toggleChannelSubscription() {
        if (channelSubBusy) return
        channelSubBusy = true
        val wantUnsubscribe = channelSubscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    channelSubscribed = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val subs = resp?.optInt("subscribers", roomTotal) ?: roomTotal
                    if (subs > 0) roomTotal = subs
                    Toast.makeText(
                        context,
                        if (channelSubscribed) "Р’С‹ РїРѕРґРїРёСЃР°Р»РёСЃСЊ РЅР° В«РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚РёВ»" else "РџРѕРґРїРёСЃРєР° РѕС‚РјРµРЅРµРЅР°",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(context, "РќРµ СѓРґР°Р»РѕСЃСЊ РёР·РјРµРЅРёС‚СЊ РїРѕРґРїРёСЃРєСѓ", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј", Toast.LENGTH_SHORT).show()
            }
            channelSubBusy = false
        }
    }

    // Р Р°СЃС€РёС„СЂРѕРІРєР° С‚РµРєСЃС‚Р° Р»РёС‡РЅРѕРіРѕ СЃРѕРѕР±С‰РµРЅРёСЏ (РѕР±С‹С‡РЅС‹Р№ С‚РµРєСЃС‚ вЂ” Р±РµР·РѕРїР°СЃРЅС‹Р№ fallback).
    fun decryptForDisplay(raw: String, pk: String): String {
        if (!CryptoE2EE.isE2ee(raw)) return raw
        return CryptoE2EE.decrypt(context, session.userKey, pk, raw) ?: "рџ”’ Р—Р°С€РёС„СЂРѕРІР°РЅРЅРѕРµ СЃРѕРѕР±С‰РµРЅРёРµ"
    }

    suspend fun loadUnpaused() {
        try {
            when {
                isChannel -> {
                    val (posts, _) = repository.channelPosts()
                    // РЎС‚Р°СЂС‚РѕРІС‹Р№ РєРѕРЅС‚РµРЅС‚ РєР°РЅР°Р»Р°, РµСЃР»Рё РїРѕСЃС‚РѕРІ РµС‰С‘ РјРµРЅСЊС€Рµ РґРІСѓС….
                    val starter = listOf(
                        UiMessage(
                            id = -101L,
                            text = "рџљЂ Р”РѕР±СЂРѕ РїРѕР¶Р°Р»РѕРІР°С‚СЊ РІ РђР»СЊС‚РЎРІСЏР·СЊ! Р‘С‹СЃС‚СЂС‹Р№ Рё Р·Р°С‰РёС‰С‘РЅРЅС‹Р№ РјРµСЃСЃРµРЅРґР¶РµСЂ Р±РµР· РїСЂРёРІСЏР·РєРё Рє РЅРѕРјРµСЂСѓ С‚РµР»РµС„РѕРЅР°: Р»РёС‡РЅС‹Рµ РґРёР°Р»РѕРіРё, РіРѕР»РѕСЃРѕРІС‹Рµ Рё РІРёРґРµРѕРєСЂСѓР¶РѕС‡РєРё, Р°СѓРґРёРѕ- Рё РІРёРґРµРѕР·РІРѕРЅРєРё, Р° С‚Р°РєР¶Рµ РІСЃС‚СЂРѕРµРЅРЅС‹Р№ РР-РќР°РїР°СЂРЅРёРє.",
                            mine = false,
                            nick = "РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚Рё",
                            created = "",
                        ),
                        UiMessage(
                            id = -102L,
                            text = "рџ”’ РЎРєРІРѕР·РЅРѕРµ С€РёС„СЂРѕРІР°РЅРёРµ E2EE: РІР°С€Рё Р»РёС‡РЅС‹Рµ РїРµСЂРµРїРёСЃРєРё Р·Р°С‰РёС‰РµРЅС‹ С€РёС„СЂРѕРІР°РЅРёРµРј ECDH + AES-256-GCM РїСЂСЏРјРѕ РЅР° СѓСЃС‚СЂРѕР№СЃС‚РІР°С… вЂ” РґРѕСЃС‚СѓРї Рє С‚РµРєСЃС‚Сѓ РµСЃС‚СЊ С‚РѕР»СЊРєРѕ Сѓ РІР°СЃ Рё СЃРѕР±РµСЃРµРґРЅРёРєР°.",
                            mine = false,
                            nick = "РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚Рё",
                            created = "",
                        ),
                        UiMessage(
                            id = -103L,
                            text = "рџ’Ў РџРѕР»РµР·РЅС‹Рµ СЃРѕРІРµС‚С‹: РґРµР»РёС‚РµСЃСЊ СЃРІРѕРёРј @username РёР»Рё QR-РєРѕРґРѕРј РёР· СЂР°Р·РґРµР»Р° В«РќР°СЃС‚СЂРѕР№РєРёВ», С‡С‚РѕР±С‹ РґСЂСѓР·СЊСЏ РЅР°С…РѕРґРёР»Рё РІР°СЃ Р·Р° СЃРµРєСѓРЅРґСѓ.",
                            mine = false,
                            nick = "РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚Рё",
                            created = "",
                        ),
                    )
                    messages = if (posts.size < 2) starter else posts.map {
                        UiMessage(
                            id = it.id,
                            text = it.text,
                            mine = false,
                            nick = "РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚Рё",
                            created = "",
                            attachmentB64 = it.attachmentB64,
                            attachmentType = it.attachmentType,
                        )
                    }
                    loading = false
                }
                isUserChannel -> {
                    val ch = repository.channels().firstOrNull { it.id == userChannelId }
                    messages = ch?.posts?.map { UiMessage(it.id, it.text, false, ch.title, "") } ?: emptyList()
                    loading = false
                }
                else -> {
                    // РўР°Р№РјР°СѓС‚ Р·Р°С‰РёС‰Р°РµС‚ В«РР·Р±СЂР°РЅРЅРѕРµВ» Рё Р»РёС‡РЅС‹Рµ С‡Р°С‚С‹ РѕС‚ Р±РµСЃРєРѕРЅРµС‡РЅРѕРіРѕ СЃРїРёРЅРЅРµСЂР°
                    // РїСЂРё РјРµРґР»РµРЅРЅРѕРј РѕС‚РІРµС‚Рµ СЃРµСЂРІРµСЂР° вЂ” СЌРєСЂР°РЅ РІСЃС‘ СЂР°РІРЅРѕ РѕС‚РєСЂРѕРµС‚СЃСЏ.
                    val (msgs, peer) = try {
                        kotlinx.coroutines.withTimeoutOrNull(8000) { repository.dmMessages(code) }
                            ?: (emptyList<Message>() to null)
                    } catch (_: Exception) {
                        emptyList<Message>() to null
                    }
                    // E2EE: РіР°СЂР°РЅС‚РёСЂСѓРµРј РїСѓР±Р»РёРєР°С†РёСЋ СЃРѕР±СЃС‚РІРµРЅРЅРѕРіРѕ РєР»СЋС‡Р°; peer_public_key
                    // РїРѕРґС‚СЏРіРёРІР°РµС‚СЃСЏ РёР· РѕС‚РІРµС‚Р° /api/dm.
                    try { repository.publishOwnKey(context) } catch (_: Exception) { }
                    val maxId = msgs.maxOfOrNull { it.id } ?: 0L
                    if (lastSoundMsgId > 0 && msgs.any { !it.mine && it.id > lastSoundMsgId }) {
                        MessageSoundPlayer.playIncoming(context, session, chatIdForMute)
                    }
                    if (lastSoundMsgId < 0) lastSoundMsgId = maxId else if (maxId > lastSoundMsgId) lastSoundMsgId = maxId
                    val pk = (peer?.get("public_key") as? String)?.ifBlank { peerPublicKey } ?: peerPublicKey
                    messages = msgs.map {
                        UiMessage(
                            it.id,
                            decryptForDisplay(it.text, pk),
                            it.mine,
                            it.senderNick,
                            it.created,
                            it.attachmentB64,
                            it.attachmentType,
                            it.durationMs,
                            it.ttlSec,
                            it.expiresAt,
                            it.reaction,
                            it.reactionBy,
                        )
                    }
                    if (peer != null) {
                        peerOnline = peer["is_online"] as? Boolean ?: false
                        peerOnlineLabel = peer["online_label"] as? String ?: ""
                        peerTyping = (peer["peer_typing"] as? Boolean) ?: (peer["is_typing"] as? Boolean) ?: false
                        peerBattery = peer["battery_pct"] as? Int ?: -1
                        peerLastSeen = peer["last_seen_at"] as? Long ?: 0L
                        peerAvatarUrl = peer["avatar_url"] as? String ?: ""
                        peerVerified = (peer["verified"] as? Boolean ?: false) || (peer["is_verified"] as? Boolean ?: false)
                        peerPublicKey = (peer["public_key"] as? String) ?: ""
                        peerUserKey = (peer["user_key"] as? String) ?: ""
                        peerUsername = (peer["username"] as? String) ?: ""
                    }
                    if (isSelf) {
                        peerUserKey = session.userKey
                        peerUsername = session.username
                    }
                    // TOFU (trusted_peer_keys): РїСЂРµРґСѓРїСЂРµР¶РґР°РµРј Рѕ СЃРјРµРЅРµ РєР»СЋС‡Р° СЃРѕР±РµСЃРµРґРЅРёРєР°
                    if (!isSelf && peerPublicKey.isNotBlank()) {
                        val pid = peerUserKey.ifBlank { code }
                        if (CryptoE2EE.isPeerKeyChanged(context, pid, peerPublicKey)) {
                            peerKeyWarning = true
                        } else {
                            CryptoE2EE.rememberPeerKey(context, pid, peerPublicKey)
                        }
                    }
                    loading = false
                }
            }
        } catch (_: Exception) { loading = false }
    }

    fun sendMessage(
        text: String,
        imageB64: String = "",
        audioB64: String = "",
        durationMs: Int = 0,
        videoB64: String = "",
    ) {
        if (scamBlocked && !isChannel && !isUserChannel && !isSelf) return
        val trimmed = text.trim()
        if (trimmed.isBlank() && imageB64.isEmpty() && audioB64.isEmpty() && videoB64.isEmpty()) return
        val attachType = when {
            imageB64.isNotEmpty() -> "image"
            audioB64.isNotEmpty() -> "audio"
            videoB64.isNotEmpty() -> "video_note"
            else -> "text"
        }
        val attachmentB64 = when {
            imageB64.isNotEmpty() -> imageB64
            audioB64.isNotEmpty() -> audioB64
            videoB64.isNotEmpty() -> videoB64
            else -> ""
        }
        scope.launch {
            try {
                when {
                    isChannel -> {
                        val (resp, ok) = repository.sendChannelPost(trimmed, attachmentB64, attachType, durationMs)
                        if (!ok) {
                            val err = resp?.optString("error", "")?.ifBlank { null } ?: "РќРµ СѓРґР°Р»РѕСЃСЊ РѕРїСѓР±Р»РёРєРѕРІР°С‚СЊ РїРѕСЃС‚"
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    }
                    isUserChannel -> repository.sendChannelPost(trimmed)
                    else -> {
                        // E2EE 100% Р»РёС‡РЅС‹С… СЃРѕРѕР±С‰РµРЅРёР№: С€РёС„СЂСѓРµРј РЅР° С‚РµР»РµС„РѕРЅРµ РґРѕ РѕС‚РїСЂР°РІРєРё РЅР° СЃРµСЂРІРµСЂ.
                        var pk = peerPublicKey
                        if (pk.isBlank()) {
                            // РџРµСЂРІР°СЏ РїРѕРїС‹С‚РєР°: РїСѓР±Р»РёРєСѓРµРј СЃРІРѕР№ РєР»СЋС‡ Рё РїРѕРґС‚СЏРіРёРІР°РµРј СЃРІРµР¶РёР№ peer_public_key.
                            try { repository.publishOwnKey(context) } catch (_: Exception) { }
                            try {
                                val (_, peer2) = repository.dmMessages(code)
                                pk = (peer2?.get("public_key") as? String) ?: ""
                                if (pk.isNotBlank()) peerPublicKey = pk
                            } catch (_: Exception) { }
                        }
                        // Р•СЃР»Рё Сѓ СЃРѕР±РµСЃРµРґРЅРёРєР° РµС‰С‘ РЅРµС‚ E2EE-РєР»СЋС‡Р°, РѕС‚РїСЂР°РІР»СЏРµРј РѕР±С‹С‡РЅС‹Р№ С‚РµРєСЃС‚:
                        // СЃРµСЂРІРµСЂ С…СЂР°РЅРёС‚ РµРіРѕ Р·Р°С€РёС„СЂРѕРІР°РЅРЅС‹Рј (AES-256-GCM) Рё РѕС‚РґР°С‘С‚ СЃРѕР±РµСЃРµРґРЅРёРєСѓ.
                        val wireText = if (trimmed.isNotBlank() && !CryptoE2EE.isE2ee(trimmed) && pk.isNotBlank()) {
                            CryptoE2EE.encrypt(context, session.userKey, pk, trimmed) ?: trimmed
                        } else trimmed
                        // РЎРіРѕСЂР°СЋС‰РµРµ СЃРѕРѕР±С‰РµРЅРёРµ: С‚Р°Р№РјРµСЂ РїСЂРёРјРµРЅСЏРµС‚СЃСЏ С‚РѕР»СЊРєРѕ Рє С‚РµРєСЃС‚РѕРІС‹Рј Р»РёС‡РЅС‹Рј СЃРѕРѕР±С‰РµРЅРёСЏРј.
                        val msgTtl = if (!isChannel && !isUserChannel && trimmed.isNotBlank()) ttlSec else 0
                        val (resp, ok) = repository.sendDm(code, wireText, attachmentB64, attachType, durationMs, msgTtl)
                        if (!ok) {
                            val err = resp?.optString("error", "")?.ifBlank { null } ?: "РќРµ СѓРґР°Р»РѕСЃСЊ РѕС‚РїСЂР°РІРёС‚СЊ СЃРѕРѕР±С‰РµРЅРёРµ"
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        } else if (msgTtl > 0) {
                            ttlSec = 0
                        }
                    }
                }
                if (!isChannel && !isUserChannel) {
                    MessageSoundPlayer.playOutgoing(context, session, chatIdForMute)
                }
                delay(300)
                loadUnpaused()
            } catch (_: Exception) { }
        }
    }

    // ---------- Р“Р°Р»РµСЂРµСЏ (PickVisualMedia) ----------
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val b64 = withContext(Dispatchers.IO) {
                        loadImageFromUri(context, uri)?.let { bmp ->
                            val maxDim = 720
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
                            val resized = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
                            } else bmp
                            val out = java.io.ByteArrayOutputStream()
                            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                            out.toByteArray().let { bytes ->
                                android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            }
                        }
                    }
                    if (b64 != null && b64.isNotEmpty()) {
                        pendingImageB64 = b64
                    } else {
                        Toast.makeText(context, "РќРµ СѓРґР°Р»РѕСЃСЊ Р·Р°РіСЂСѓР·РёС‚СЊ С„РѕС‚Рѕ", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(context, "РќРµ СѓРґР°Р»РѕСЃСЊ Р·Р°РіСЂСѓР·РёС‚СЊ С„РѕС‚Рѕ", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ---------- Р“РѕР»РѕСЃРѕРІР°СЏ Р·Р°РїРёСЃСЊ (MediaRecorder) ----------
    fun startRecordingActual() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        recordingFile = file
        recordSeconds = 0
        recorder = null
        try {
            val rec = android.media.MediaRecorder()
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            isRecording = true
            scope.launch {
                while (isRecording) {
                    delay(1000)
                    recordSeconds++
                }
            }
            scope.launch {
                while (isRecording) {
                    recordDotAlpha = 1f
                    delay(450)
                    recordDotAlpha = 0.35f
                    delay(450)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Р—Р°РїРёСЃСЊ РіРѕР»РѕСЃР° РЅРµРґРѕСЃС‚СѓРїРЅР°", Toast.LENGTH_LONG).show()
            recordingFile = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startRecordingActual()
        else Toast.makeText(context, "РќСѓР¶РЅРѕ СЂР°Р·СЂРµС€РµРЅРёРµ РЅР° РјРёРєСЂРѕС„РѕРЅ", Toast.LENGTH_LONG).show()
    }

    fun startRecording() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
    }

    // ---------- Р’РёРґРµРѕРєСЂСѓР¶РѕС‡РєРё (РґРѕ 30 СЃРµРє) ----------
    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val granted = perms[android.Manifest.permission.CAMERA] == true &&
            perms[android.Manifest.permission.RECORD_AUDIO] == true
        if (granted) {
            videoDialogOpen = true
        } else {
            Toast.makeText(context, "РќСѓР¶РЅС‹ СЂР°Р·СЂРµС€РµРЅРёСЏ РЅР° РєР°РјРµСЂСѓ Рё РјРёРєСЂРѕС„РѕРЅ", Toast.LENGTH_LONG).show()
        }
    }

    fun startVideoNote() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        videoPermissionLauncher.launch(
            arrayOf(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)
        )
    }

    // ---------- РђСѓРґРёРѕ-/РІРёРґРµРѕР·РІРѕРЅРѕРє 1-РЅР°-1 (Jitsi Meet) ----------
    var callRoomId by remember { mutableStateOf("") }
    var callAudioOnly by remember { mutableStateOf(true) }
    var pendingCallAudioOnly by remember { mutableStateOf(true) }
    // РљРѕРјРЅР°С‚Р°, Рє РєРѕС‚РѕСЂРѕР№ РЅСѓР¶РЅРѕ РїСЂРёСЃРѕРµРґРёРЅРёС‚СЊСЃСЏ РїРѕ РЅР°Р¶Р°С‚РёСЋ РЅР° Р±Р°Р±Р±Р» РїСЂРёРіР»Р°С€РµРЅРёСЏ.
    var pendingJoinRoom by remember { mutableStateOf("") }
    val isPersonalChat = !isChannel && !isUserChannel

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val micOk = perms[android.Manifest.permission.RECORD_AUDIO] == true
        val camOk = pendingCallAudioOnly || perms[android.Manifest.permission.CAMERA] == true
        if (micOk && camOk) {
            val joinRoom = pendingJoinRoom
            pendingJoinRoom = ""
            val room = joinRoom.ifBlank {
                "AltSvyaz_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
            }
            callAudioOnly = pendingCallAudioOnly
            callRoomId = room
            if (isSelf || joinRoom.isNotBlank()) {
                // Р§Р°С‚ СЃ СЃР°РјРёРј СЃРѕР±РѕР№ (В«РР·Р±СЂР°РЅРЅРѕРµВ») РёР»Рё РїСЂРёСЃРѕРµРґРёРЅРµРЅРёРµ Рє СѓР¶Рµ СЃРѕР·РґР°РЅРЅРѕРјСѓ Р·РІРѕРЅРєСѓ.
                callAudioOnly = pendingCallAudioOnly
                callRoomId = room
            } else {
                // РљРѕРјРїР°РєС‚РЅС‹Р№ СЃРёСЃС‚РµРјРЅС‹Р№ Р±Р°Р±Р±Р» Р·РІРѕРЅРєР° РІРјРµСЃС‚Рѕ РґР»РёРЅРЅРѕР№ С‚РµС…РЅРёС‡РµСЃРєРѕР№ СЃСЃС‹Р»РєРё:
                // РІ С‡Р°С‚Рµ РѕРЅ РѕС‚РѕР±СЂР°Р¶Р°РµС‚СЃСЏ РєР°Рє В«рџ“ћ РђСѓРґРёРѕР·РІРѕРЅРѕРє В· РІСЂРµРјСЏ В· СЃС‚Р°С‚СѓСЃВ».
                sendMessage(callInviteText(pendingCallAudioOnly, room))
            }
        } else {
            pendingJoinRoom = ""
            Toast.makeText(
                context,
                if (pendingCallAudioOnly) "РќСѓР¶РЅРѕ СЂР°Р·СЂРµС€РµРЅРёРµ РЅР° РјРёРєСЂРѕС„РѕРЅ" else "РќСѓР¶РЅС‹ СЂР°Р·СЂРµС€РµРЅРёСЏ РЅР° РєР°РјРµСЂСѓ Рё РјРёРєСЂРѕС„РѕРЅ",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun startCall(audioOnly: Boolean) {
        if (!isPersonalChat) return
        pendingJoinRoom = ""
        pendingCallAudioOnly = audioOnly
        val needed = if (audioOnly) {
            arrayOf(android.Manifest.permission.RECORD_AUDIO)
        } else {
            arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
        }
        callPermissionLauncher.launch(needed)
    }

    fun joinCallInvite(audioOnly: Boolean, room: String) {
        if (room.isBlank()) return
        pendingJoinRoom = room
        pendingCallAudioOnly = audioOnly
        val needed = if (audioOnly) {
            arrayOf(android.Manifest.permission.RECORD_AUDIO)
        } else {
            arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
        }
        callPermissionLauncher.launch(needed)
    }

    // Р—РІРѕРЅРѕРє, РёРЅРёС†РёРёСЂРѕРІР°РЅРЅС‹Р№ РёР· РїСЂРѕС„РёР»СЏ СЃРѕР±РµСЃРµРґРЅРёРєР° (В«РђСѓРґРёРѕВ» / В«Р’РёРґРµРѕВ»).
    LaunchedEffect(initialCallAudioOnly) {
        val audioOnly = initialCallAudioOnly
        if (audioOnly != null) {
            onInitialCallConsumed()
            if (isPersonalChat) startCall(audioOnly)
        }
    }

    fun stopRecordingAndSend() {
        isRecording = false
        val rec = recorder
        val file = recordingFile
        recorder = null
        recordingFile = null
        try { rec?.stop() } catch (_: Exception) { }
        try { rec?.release() } catch (_: Exception) { }
        val seconds = recordSeconds
        if (file != null && file.exists() && file.length() > 0 && seconds >= 1) {
            try {
                val b64 = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
                try { file.delete() } catch (_: Exception) { }
                sendMessage("", "", b64, seconds * 1000)
            } catch (_: Exception) {
                try { file.delete() } catch (_: Exception) { }
            }
        } else {
            try { file?.delete() } catch (_: Exception) { }
            recordingFile = null
        }
    }

    fun cancelRecording() {
        isRecording = false
        val rec = recorder
        val file = recordingFile
        recorder = null
        recordingFile = null
        try { rec?.stop() } catch (_: Exception) { }
        try { rec?.release() } catch (_: Exception) { }
        try { file?.delete() } catch (_: Exception) { }
    }

    // ---------- РР-РїРѕРјРѕС‰РЅРёРє РІ С‡Р°С‚Рµ (/api/ai) ----------
    fun buildTranscript(): String = messages
        .filter { it.text.isNotBlank() || it.attachmentType != "text" }
        .takeLast(16)
        .joinToString("\n") { m ->
            val who = if (m.mine) "РЇ" else m.nick.ifBlank { target.title }
            val body = if (m.attachmentType == "image" && m.text.isBlank()) "[С„РѕС‚Рѕ]"
                else if (m.attachmentType == "audio" && m.text.isBlank()) "[РіРѕР»РѕСЃРѕРІРѕРµ СЃРѕРѕР±С‰РµРЅРёРµ]"
                else if (m.attachmentType == "video_note" && m.text.isBlank()) "[РІРёРґРµРѕСЃРѕРѕР±С‰РµРЅРёРµ]"
                else m.text
            "$who: $body"
        }

    // 3 РіРѕС‚РѕРІС‹С… СѓРјРЅС‹С… РѕС‚РІРµС‚Р° РїРѕ РїРѕСЃР»РµРґРЅРёРј СЃРѕРѕР±С‰РµРЅРёСЏРј РґРёР°Р»РѕРіР°.
    fun loadAiSuggestions() {
        if (aiSuggestBusy) return
        val transcript = buildTranscript()
        if (transcript.isBlank()) {
            aiSuggestions = emptyList()
            aiError = "Р’ С‡Р°С‚Рµ РїРѕРєР° РЅРµС‚ СЃРѕРѕР±С‰РµРЅРёР№"
            return
        }
        aiSuggestBusy = true
        aiError = ""
        aiSuggestions = emptyList()
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist("suggest3", transcript)
                val parsed = mutableListOf<String>()
                val arr = resp?.optJSONArray("variants")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i, "").trim()
                        if (t.isNotEmpty() && t !in parsed) parsed.add(t)
                    }
                }
                if (parsed.isEmpty()) {
                    val result = resp?.optString("result", "")?.trim() ?: ""
                    if (result.isNotBlank()) {
                        result.split("\n").map { it.trim().trimStart('1', '2', '3', '.', ')', '-', ' ') }
                            .filter { it.isNotBlank() }.distinct().take(3).forEach { parsed.add(it) }
                    }
                }
                if (ok && parsed.isNotEmpty()) {
                    aiSuggestions = parsed.take(3)
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "РР РЅРµ РѕС‚РІРµС‚РёР»"
                    aiError = err
                }
            } catch (_: Exception) {
                aiError = "РР РЅРµРґРѕСЃС‚СѓРїРµРЅ"
            }
            aiSuggestBusy = false
        }
    }

    // РЈР»СѓС‡С€РµРЅРёРµ РЅР°Р±СЂР°РЅРЅРѕРіРѕ С‚РµРєСЃС‚Р° РІ 1 С‚Р°Рї: РІРµР¶Р»РёРІРѕ / СЃ СЋРјРѕСЂРѕРј / РєСЂР°С‚РєРѕ.
    fun runAiImprove(style: String) {
        if (aiBusy) return
        val payload = input.trim()
        if (payload.isBlank()) {
            Toast.makeText(context, "РЎРЅР°С‡Р°Р»Р° РЅР°РїРёС€РёС‚Рµ С‚РµРєСЃС‚ СЃРѕРѕР±С‰РµРЅРёСЏ", Toast.LENGTH_SHORT).show()
            return
        }
        aiBusy = true
        aiError = ""
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist("improve", payload, style = style)
                val result = resp?.optString("result", "")?.trim() ?: ""
                if (ok && result.isNotBlank()) {
                    input = result
                    aiMenuOpen = false
                    val styleLabel = when (style) {
                        "polite" -> "РІРµР¶Р»РёРІРѕ"
                        "humor" -> "СЃ СЋРјРѕСЂРѕРј"
                        "short" -> "РєСЂР°С‚РєРѕ"
                        else -> "РіРѕС‚РѕРІРѕ"
                    }
                    Toast.makeText(context, "РўРµРєСЃС‚ СѓР»СѓС‡С€РµРЅ ($styleLabel) вЂ” РїСЂРѕРІРµСЂСЊС‚Рµ РІ РїРѕР»Рµ РІРІРѕРґР°", Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "РР РЅРµ РѕС‚РІРµС‚РёР»"
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "РР РЅРµРґРѕСЃС‚СѓРїРµРЅ", Toast.LENGTH_SHORT).show()
            }
            aiBusy = false
        }
    }

    fun runAiAction(action: String) {
        if (aiBusy) return
        val transcript = buildTranscript()
        val payload = when (action) {
            "improve" -> input.trim()
            else -> transcript
        }
        if (payload.isBlank()) {
            Toast.makeText(
                context,
                if (action == "improve") "РЎРЅР°С‡Р°Р»Р° РЅР°РїРёС€РёС‚Рµ С‚РµРєСЃС‚ СЃРѕРѕР±С‰РµРЅРёСЏ" else "Р’ С‡Р°С‚Рµ РїРѕРєР° РЅРµС‚ СЃРѕРѕР±С‰РµРЅРёР№",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        aiMenuOpen = false
        aiBusy = true
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist(action, payload)
                val result = resp?.optString("result", "")?.trim() ?: ""
                if (ok && result.isNotBlank()) {
                    input = result
                    Toast.makeText(context, "Р“РѕС‚РѕРІРѕ вЂ” РїСЂРѕРІРµСЂСЊС‚Рµ С‚РµРєСЃС‚ РІ РїРѕР»Рµ РІРІРѕРґР°", Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "РР РЅРµ РѕС‚РІРµС‚РёР»"
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "РР РЅРµРґРѕСЃС‚СѓРїРµРЅ", Toast.LENGTH_SHORT).show()
            }
            aiBusy = false
        }
    }

    LaunchedEffect(Unit) {
        // E2EE: РїСЂРё РѕС‚РєСЂС‹С‚РёРё Р»СЋР±РѕРіРѕ Р»РёС‡РЅРѕРіРѕ С‡Р°С‚Р° РїСѓР±Р»РёРєСѓРµРј РїСѓР±Р»РёС‡РЅС‹Р№ РєР»СЋС‡ СѓСЃС‚СЂРѕР№СЃС‚РІР°
        // Рё РїРѕРґС‚СЏРіРёРІР°РµРј Р°РєС‚СѓР°Р»СЊРЅС‹Р№ peer_public_key СЃРѕР±РµСЃРµРґРЅРёРєР° (РІ loadUnpaused).
        if (!isChannel && !isUserChannel) {
            try { repository.publishOwnKey(context) } catch (_: Exception) { }
        }
        loadUnpaused()
        if (!isChannel && !isUserChannel && session.showBattery && code.isNotEmpty()) {
            scope.launch {
                try { repository.ping(DeviceUtils.batteryPct(context), code) } catch (_: Exception) { }
            }
        }
        var presenceTick = 0
        while (true) {
            // Р’ Р»РёС‡РЅРѕРј РґРёР°Р»РѕРіРµ РѕРїСЂР°С€РёРІР°РµРј С‡Р°С‰Рµ (3 СЃРµРє), С‡С‚РѕР±С‹ СЃС‚Р°С‚СѓСЃ В«РІ СЃРµС‚РёВ» Рё
            // В«вњЌпёЏ РїРµС‡Р°С‚Р°РµС‚...В» (TTL 4 СЃРµРє) Р±С‹Р»Рё РїРѕ-РЅР°СЃС‚РѕСЏС‰РµРјСѓ Р¶РёРІС‹РјРё.
            delay(if (isChannel || isUserChannel) 8000 else 3000)
            presenceTick++
            val inForeground = try {
                androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.currentState
                    .isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            } catch (_: Exception) { true }
            // РќРµ РґРµСЂР¶РёРј СЃС‚Р°С‚СѓСЃ В«РІ СЃРµС‚РёВ», РїРѕРєР° РїСЂРёР»РѕР¶РµРЅРёРµ СЃРІС‘СЂРЅСѓС‚Рѕ.
            if (inForeground && presenceTick % 4 == 0) {
                try { repository.presencePing() } catch (_: Exception) { }
            }
            loadUnpaused()
            if (inForeground && !isChannel && !isUserChannel && session.showBattery && code.isNotEmpty() && presenceTick % 3 == 0) {
                try { repository.ping(DeviceUtils.batteryPct(context), code) } catch (_: Exception) { }
            }
        }
    }

    // Р–РёРІРѕР№ РёРЅРґРёРєР°С‚РѕСЂ В«вњЌпёЏ РїРµС‡Р°С‚Р°РµС‚...В»: РїСЂРё РІРІРѕРґРµ С‚РµРєСЃС‚Р° СЃРѕРѕР±С‰Р°РµРј СЃРµСЂРІРµСЂСѓ (TTL 4 СЃРµРє).
    LaunchedEffect(input) {
        if (input.isNotBlank() && !isChannel && !isUserChannel && !isSelf && code.isNotEmpty()) {
            delay(250)
            try { repository.dmTyping(code) } catch (_: Exception) { }
        }
    }

    // В«РЈСЃРёР»РµРЅРЅС‹Р№ С‰РёС‚ РѕС‚ РјРѕС€РµРЅРЅРёРєРѕРІ Рё С„РёС€РёРЅРіР°В» (С‚СѓРјР±Р»РµСЂ РІ РќР°СЃС‚СЂРѕР№РєР°С… в†’ РљРѕРЅС„РёРґРµРЅС†РёР°Р»СЊРЅРѕСЃС‚СЊ
    // Рё Р±РµР·РѕРїР°СЃРЅРѕСЃС‚СЊ): РїСЂРѕРІРµСЂСЏРµРј РІС…РѕРґСЏС‰РёРµ СЃСЃС‹Р»РєРё Рё РїРѕРїС‹С‚РєРё РІС‹РјР°РЅРёС‚СЊ РєРѕРґС‹/РґРµРЅСЊРіРё.
    // Р Р°Р±РѕС‚Р°РµС‚ Р»РѕРєР°Р»СЊРЅРѕ Рё РїРѕСЃР»Рµ E2EE-СЂР°СЃС€РёС„СЂРѕРІРєРё вЂ” СЃРµСЂРІРµСЂ Рё СЃРµС‚СЊ РЅРµ Р·Р°РґРµР№СЃС‚РІРѕРІР°РЅС‹.
    LaunchedEffect(messages, isChannel, isUserChannel, isSelf, scamBlocked, antiScamEnabled) {
        if (!antiScamEnabled) {
            scamVerdict = null
            return@LaunchedEffect
        }
        if (scamVerdict != null || scamBlocked) return@LaunchedEffect
        if (isChannel || isUserChannel || isSelf) return@LaunchedEffect
        if (messages.isEmpty()) return@LaunchedEffect
        var combined = AntiScamGuard.Verdict()
        messages.filter { !it.mine && it.text.isNotBlank() }.takeLast(30).forEach { msg ->
            val v = AntiScamGuard.analyze(msg.text)
            if (v.suspicious) combined = combined.mergedWith(v)
        }
        if (combined.suspicious) scamVerdict = combined
    }

    // РЎРіРѕСЂР°СЋС‰РёРµ СЃРѕРѕР±С‰РµРЅРёСЏ: Р¶РёРІРѕР№ РѕР±СЂР°С‚РЅС‹Р№ РѕС‚СЃС‡С‘С‚ + Р°РІС‚РѕСѓРґР°Р»РµРЅРёРµ СЃ СЌРєСЂР°РЅР° РїРѕСЃР»Рµ РёСЃС‚РµС‡РµРЅРёСЏ TTL.
    // РЎРµСЂРІРµСЂ С‚Р°РєР¶Рµ СѓРґР°Р»СЏРµС‚ С‚Р°РєРёРµ СЃРѕРѕР±С‰РµРЅРёСЏ РёР· Р‘Р” (GET /api/dm С‡РёСЃС‚РёС‚ РёСЃС‚С‘РєС€РёРµ).
    LaunchedEffect(isChannel, isUserChannel) {
        if (isChannel || isUserChannel) return@LaunchedEffect
        while (true) {
            delay(500)
            val now = System.currentTimeMillis() / 1000.0
            nowSec = now
            val alive = messages.filter { it.expiresAt <= 0.0 || it.expiresAt > now }
            if (alive.size != messages.size) messages = alive
        }
    }

    // Р РµР°РєС†РёРё РїРѕ РґРІРѕР№РЅРѕРјСѓ С‚Р°РїСѓ: вќ¤пёЏ в†’ рџ”Ґ в†’ рџ‘Ќ в†’ рџ‚ в†’ СЃРЅСЏС‚СЊ (РѕРїС‚РёРјРёСЃС‚РёС‡РЅРѕ + СЃРёРЅС…СЂРѕРЅРёР·Р°С†РёСЏ СЃ СЃРµСЂРІРµСЂРѕРј).
    fun reactTo(msg: UiMessage, emoji: String) {
        if (emoji.isBlank()) return
        val next = if (msg.reaction == emoji) "" else emoji
        messages = messages.map {
            if (it.id == msg.id) it.copy(reaction = next, reactionBy = if (next.isEmpty()) "" else session.userKey) else it
        }
        if (msg.id <= 0) return
        scope.launch {
            try {
                val (resp, ok) = repository.reactMessage(msg.id, emoji)
                if (ok && resp != null) {
                    val r = resp.optString("reaction", "")
                    val by = resp.optString("reaction_by", "")
                    messages = messages.map { if (it.id == msg.id) it.copy(reaction = r, reactionBy = by) else it }
                }
            } catch (_: Exception) { }
        }
    }

    BackHandler(enabled = true) { onClose() }

    // ---------- РџСЂРѕС„РёР»СЊ ----------
    fun openProfile() {
        val statusText = when {
            isChannel || isUserChannel -> ""
            peerTyping -> "вњЌпёЏ РїРµС‡Р°С‚Р°РµС‚..."
            peerOnline && session.showBattery && peerBattery >= 0 -> "РІ СЃРµС‚Рё В· рџ”‹ $peerBattery%"
            peerOnline -> "РІ СЃРµС‚Рё"
            else -> if (peerLastSeen > 0) formatLastSeen(false, peerLastSeen) else "Р±С‹Р»(Р°) РЅРµРґР°РІРЅРѕ"
        }
        val data = ProfileData(
            title = target.title,
            subtitle = when {
                isChannel -> "РљР°РЅР°Р»"
                isUserChannel -> "РљР°РЅР°Р»"
                else -> "@$code"
            },
            isChannel = isChannel || isUserChannel,
            official = isChannel,
            seed = target.title,
            bitmap = if (!isChannel && !isUserChannel) decodeBase64Image(peerAvatarUrl) else null,
            status = statusText,
            description = if (isChannel) "РћС„РёС†РёР°Р»СЊРЅС‹Р№ РєР°РЅР°Р» РѕР±РЅРѕРІР»РµРЅРёР№" else "",
            creator = !isChannel && !isUserChannel && DeviceUtils.isCreator(code, target.title),
            verified = isChannel || peerVerified || DeviceUtils.isCreator(code, target.title),
            chatId = target.code,
            membersCount = roomTotal,
            onlineCount = roomOnline,
            e2ee = !isChannel && !isUserChannel && peerPublicKey.isNotBlank(),
            e2eeFingerprint = if (!isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)
            } else "",
            e2eeSymbols = if (!isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                CryptoE2EE.verificationSymbols(context, session.userKey, peerPublicKey)
            } else emptyList(),
            username = if (isChannel || isUserChannel) "" else code,
            isOnline = !isChannel && !isUserChannel && peerOnline,
            lastSeenAt = if (isChannel || isUserChannel) 0L else peerLastSeen,
        )
        onOpenProfile(data)
    }

    // РЎС‚СЂРѕРіРёР№ РёРЅР¶РµРЅРµСЂРЅС‹Р№ СЌРєСЂР°РЅ E2EE: РјРѕРЅРѕС€РёСЂРёРЅРЅС‹Р№ РѕС‚РїРµС‡Р°С‚РѕРє, РєРѕРїРёСЂРѕРІР°РЅРёРµ Рё РїР°СЂР°РјРµС‚СЂС‹ Р·Р°С‰РёС‚С‹.
    if (e2eeCardOpen) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        val fp = remember(peerPublicKey, session.userKey) {
            CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)
        }
        val symbols = remember(peerPublicKey, session.userKey) {
            CryptoE2EE.verificationSymbols(context, session.userKey, peerPublicKey)
        }
        val fpRaw = fp.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (fpRaw.isBlank()) "вЂ”" else fpRaw.chunked(4).take(4).joinToString(" ")
        androidx.compose.ui.window.Dialog(onDismissRequest = { e2eeCardOpen = false }) {
            Surface(color = Paper, shape = RoundedCornerShape(16.dp), shadowElevation = 6.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        "РЁРёС„СЂРѕРІР°РЅРёРµ Рё Р±РµР·РѕРїР°СЃРЅРѕСЃС‚СЊ",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        color = InkMain,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "РћРўРџР•Р§РђРўРћРљ РљР›Р®Р§Р•Р™ РџРђР Р«",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fpGroups,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 17.sp,
                            color = InkMain,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(fpRaw))
                                Toast.makeText(context, "РћС‚РїРµС‡Р°С‚РѕРє СЃРєРѕРїРёСЂРѕРІР°РЅ", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "РЎРєРѕРїРёСЂРѕРІР°С‚СЊ РѕС‚РїРµС‡Р°С‚РѕРє", tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (symbols.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "РЎРёРјРІРѕР»С‹ РїСЂРѕРІРµСЂРєРё: " + symbols.joinToString("  "),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("РџСЂРѕС‚РѕРєРѕР»", "ECDH P-256 + AES-256-GCM")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Р РµР·РµСЂРІРЅР°СЏ РєРѕРїРёСЏ", "PBKDF2-SHA256")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("РђРЅС‚РёС„СЂРѕРґ-С„РёР»СЊС‚СЂ", if (session.antiScamEnabled) "Р’РєР»СЋС‡С‘РЅ" else "Р’С‹РєР»СЋС‡РµРЅ")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("РљРѕРґ-РїР°СЂРѕР»СЊ РЅР° РІС…РѕРґ", if (session.pinEnabled) "Р’РєР»СЋС‡С‘РЅ" else "Р’С‹РєР»СЋС‡РµРЅ")
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (fp.isBlank()) "РљР»СЋС‡ СЃРѕР±РµСЃРµРґРЅРёРєР° РµС‰С‘ РЅРµ РїРѕР»СѓС‡РµРЅ."
                        else "РЎРІРµСЂСЊС‚Рµ РѕС‚РїРµС‡Р°С‚РѕРє СЃ СЃРѕР±РµСЃРµРґРЅРёРєРѕРј РїРѕ РґСЂСѓРіРѕРјСѓ РєР°РЅР°Р»Сѓ СЃРІСЏР·Рё.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { e2eeCardOpen = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Р—Р°РєСЂС‹С‚СЊ", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // РљСЂСѓРіР»С‹Р№ РІРёРґРѕРёСЃРєР°С‚РµР»СЊ РґР»СЏ Р·Р°РїРёСЃРё РІРёРґРµРѕРєСЂСѓР¶РѕС‡РєР° (РґРѕ 30 СЃРµРє).
    if (videoDialogOpen) {
        VideoNoteRecorderDialog(
            onCancel = { videoDialogOpen = false },
            onFinished = { file, secs ->
                videoDialogOpen = false
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                        try { file.delete() } catch (_: Exception) { }
                        if (bytes.isNotEmpty()) {
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            if (b64.length > 3900000) {
                                Toast.makeText(context, "Р’РёРґРµРѕ СЃР»РёС€РєРѕРј Р±РѕР»СЊС€РѕРµ вЂ” РїРѕРїСЂРѕР±СѓР№С‚Рµ РєРѕСЂРѕС‡Рµ", Toast.LENGTH_LONG).show()
                            } else {
                                sendMessage("", durationMs = secs * 1000, videoB64 = b64)
                            }
                        }
                    } catch (_: Exception) {
                        Toast.makeText(context, "РќРµ СѓРґР°Р»РѕСЃСЊ РѕС‚РїСЂР°РІРёС‚СЊ РІРёРґРµРѕСЃРѕРѕР±С‰РµРЅРёРµ", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (callRoomId.isNotBlank()) {
        CallScreen(
            title = chatTitle,
            roomId = callRoomId,
            audioOnly = callAudioOnly,
            onClose = { callRoomId = "" },
            avatarUrl = peerAvatarUrl,
        )
        return
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Background).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "РќР°Р·Р°Рґ",
                            tint = InkMain,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openProfile() }
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Р¤РёСЂРјРµРЅРЅР°СЏ СЌРјР±Р»РµРјР° РґР»СЏ РѕС„РёС†РёР°Р»СЊРЅРѕРіРѕ РєР°РЅР°Р»Р°
                        if (isChannel) {
                            BrandAvatar(kind = BrandKind.CHANNEL, size = 40, modifier = Modifier.size(40.dp))
                        } else {
                            AvatarCircle(
                                seed = chatTitle,
                                size = 40,
                                isChannel = isUserChannel,
                                bitmap = decodeBase64Image(peerAvatarUrl),
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    chatTitle,
                                    style = AltType.ItemTitle,
                                    color = InkMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                val headerVerified = isChannel ||
                                    (!isUserChannel && if (isSelf) selfVerified else (
                                        peerVerified || DeviceUtils.isCreator(code, target.title)
                                    ))
                                if (headerVerified) {
                                    VerifiedBadge(
                                        size = 16.dp,
                                        tint = RoyalBlue,
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                }
                                if (!isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(OnlineGreen.copy(alpha = 0.16f))
                                            .clickable { e2eeCardOpen = true },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = "РЎРєРІРѕР·РЅРѕРµ С€РёС„СЂРѕРІР°РЅРёРµ E2EE", tint = OnlineGreen, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            if (isChannel || isUserChannel) {
                                val roomSubtitle = when {
                                    isChannel && roomTotal > 0 -> "$roomTotal РїРѕРґРїРёСЃС‡РёРєРѕРІ"
                                    else -> "РљР°РЅР°Р»"
                                }
                                Text(
                                    roomSubtitle,
                                    style = AltType.Caption,
                                    color = InkSecondary,
                                    maxLines = 1,
                                )
                            } else if (isSelf) {
                                Text(
                                    "Р—Р°РјРµС‚РєРё Рё С„Р°Р№Р»С‹",
                                    style = AltType.Caption,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                val status = when {
                                    peerTyping -> "вњЌпёЏ РїРµС‡Р°С‚Р°РµС‚вЂ¦"
                                    peerOnline && session.showBattery && peerBattery >= 0 -> "РІ СЃРµС‚Рё В· рџ”‹ $peerBattery%"
                                    peerOnline -> "РІ СЃРµС‚Рё"
                                    else -> formatLastSeen(false, peerLastSeen)
                                }
                                Text(
                                    status,
                                    style = AltType.Caption,
                                    color = if (peerOnline || peerTyping) OnlineGreen else InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                        if (!isChannel && !isUserChannel && selfVerified) {
                            IconButton(onClick = { startCall(true) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Call, contentDescription = "РђСѓРґРёРѕР·РІРѕРЅРѕРє", tint = InkMain, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { startCall(false) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Videocam, contentDescription = "Р’РёРґРµРѕР·РІРѕРЅРѕРє", tint = InkMain, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            }
        },
        bottomBar = {
            if (scamBlocked && !isChannel && !isUserChannel && !isSelf) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Background)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "рџљ« РџРѕР»СЊР·РѕРІР°С‚РµР»СЊ Р·Р°Р±Р»РѕРєРёСЂРѕРІР°РЅ",
                                style = AltType.Body,
                                color = Color(0xFF991B1B),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                AntiScamGuard.unblock(context, antiScamPeerId)
                                scamBlocked = false
                                scamVerdict = null
                                Toast.makeText(context, "РџРѕР»СЊР·РѕРІР°С‚РµР»СЊ СЂР°Р·Р±Р»РѕРєРёСЂРѕРІР°РЅ", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Р Р°Р·Р±Р»РѕРєРёСЂРѕРІР°С‚СЊ", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, style = AltType.Caption)
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Background)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFFEF4444).copy(alpha = recordDotAlpha), CircleShape),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            formatSeconds(recordSeconds),
                            color = InkMain,
                            style = AltType.ItemTitle,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { cancelRecording() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "РћС‚РјРµРЅР°", tint = InkSecondary)
                        }
                        IconButton(onClick = { stopRecordingAndSend() }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "РћС‚РїСЂР°РІРёС‚СЊ", tint = RoyalBlue)
                        }
                    }
                } else if (isOfficialChannel && !canPostOfficial) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            when {
                                !channelSubscribed -> "РћС„РёС†РёР°Р»СЊРЅС‹Р№ РєР°РЅР°Р» В«РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚РёВ»"
                                notificationsOn -> "Р’С‹ РїРѕРґРїРёСЃР°РЅС‹ В· СѓРІРµРґРѕРјР»РµРЅРёСЏ РІРєР»СЋС‡РµРЅС‹"
                                else -> "Р’С‹ РїРѕРґРїРёСЃР°РЅС‹ В· СѓРІРµРґРѕРјР»РµРЅРёСЏ РІС‹РєР»СЋС‡РµРЅС‹"
                            },
                            style = AltType.Caption,
                            color = InkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        if (!channelSubscribed) {
                            androidx.compose.material3.Button(
                                onClick = { toggleChannelSubscription() },
                                enabled = !channelSubBusy,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    if (channelSubBusy) "РџРѕРґРїРёСЃРєР°вЂ¦" else "РџРѕРґРїРёСЃР°С‚СЊСЃСЏ",
                                    color = Color.White,
                                    style = AltType.Caption,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else {
                            androidx.compose.material3.Button(
                                onClick = { notificationsOn = !notificationsOn },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(if (notificationsOn) "Р’РєР»СЋС‡РµРЅС‹" else "Р’С‹РєР»СЋС‡РµРЅС‹", color = Color.White, style = AltType.Caption, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    // вњЁ РР-РїРѕРјРѕС‰РЅРёРє: 3 РіРѕС‚РѕРІС‹С… СѓРјРЅС‹С… РѕС‚РІРµС‚Р° + СѓР»СѓС‡С€РµРЅРёРµ РЅР°Р±СЂР°РЅРЅРѕРіРѕ С‚РµРєСЃС‚Р° РІ 1 С‚Р°Рї.
                    if (aiMenuOpen) {
                        Surface(
                            color = Paper,
                            shadowElevation = 6.dp,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "вњЁ РР-РїРѕРјРѕС‰РЅРёРє",
                                        style = AltType.Body.copy(fontWeight = FontWeight.Bold),
                                        color = InkMain,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (aiBusy) {
                                        CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    }
                                    IconButton(
                                        onClick = { aiMenuOpen = false },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Р—Р°РєСЂС‹С‚СЊ РР-РїРѕРјРѕС‰РЅРёРєР°", tint = InkTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (input.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "РЈР»СѓС‡С€РёС‚СЊ РјРѕР№ С‚РµРєСЃС‚ РІ 1 С‚Р°Рї:",
                                        style = AltType.Meta,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AiStyleChip("рџ™Џ Р’РµР¶Р»РёРІРѕ", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("polite") }
                                        AiStyleChip("рџ„ РЎ СЋРјРѕСЂРѕРј", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("humor") }
                                        AiStyleChip("вљЎ РљСЂР°С‚РєРѕ", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("short") }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "РЈРјРЅС‹Рµ РѕС‚РІРµС‚С‹",
                                        style = AltType.Meta,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (aiSuggestBusy) {
                                        Text("РР РґСѓРјР°РµС‚вЂ¦", style = AltType.Meta, color = InkTertiary)
                                    } else {
                                        Text(
                                            "РћР±РЅРѕРІРёС‚СЊ",
                                            style = AltType.Meta.copy(fontWeight = FontWeight.SemiBold),
                                            color = RoyalBlue,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = !aiSuggestBusy) { loadAiSuggestions() }
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                when {
                                    aiSuggestBusy -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("РђРЅР°Р»РёР·РёСЂСѓСЋ РїРѕСЃР»РµРґРЅРёРµ СЃРѕРѕР±С‰РµРЅРёСЏвЂ¦", style = AltType.Caption, color = InkSecondary)
                                        }
                                    }
                                    aiSuggestions.isNotEmpty() -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            aiSuggestions.forEach { suggestion ->
                                                Surface(
                                                    color = RoyalBlue.copy(alpha = 0.07f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            input = suggestion
                                                            aiMenuOpen = false
                                                        },
                                                ) {
                                                    Text(
                                                        suggestion,
                                                        style = AltType.Caption,
                                                        color = InkMain,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        Text(
                                            aiError.ifBlank { "РќР°Р¶РјРёС‚Рµ В«РћР±РЅРѕРІРёС‚СЊВ», С‡С‚РѕР±С‹ РР РїСЂРµРґР»РѕР¶РёР» 3 РіРѕС‚РѕРІС‹С… РѕС‚РІРµС‚Р°" },
                                            style = AltType.Caption,
                                            color = if (aiError.isNotBlank()) Color(0xFFDC2626) else InkTertiary,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !aiBusy) { runAiAction("recap") }
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("рџ“‹", fontSize = 15.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "РџРµСЂРµСЃРєР°Р·Р°С‚СЊ С‡Р°С‚",
                                        style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = InkMain,
                                    )
                                }
                            }
                        }
                    }
                    // РРЅРґРёРєР°С‚РѕСЂ СЃРіРѕСЂР°СЋС‰РµРіРѕ СЃРѕРѕР±С‰РµРЅРёСЏ: РІС‹Р±СЂР°РЅРЅС‹Р№ С‚Р°Р№РјРµСЂ рџ”Ґ 10СЃ / 1Рј.
                    if (ttlSec > 0 && !isChannel && !isUserChannel) {
                        Surface(
                            color = Color(0xFFFFF3E8),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF7A1A).copy(alpha = 0.45f)),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("рџ”Ґ", fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "РЎРѕРѕР±С‰РµРЅРёРµ СЃРіРѕСЂРёС‚ С‡РµСЂРµР· ${if (ttlSec == 10) "10 СЃРµРєСѓРЅРґ" else "1 РјРёРЅСѓС‚Сѓ"}",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFB45309),
                                )
                                Text(
                                    "  РћС‚РєР»СЋС‡РёС‚СЊ",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFEA580C),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { ttlSec = 0 }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    if (pendingImageB64.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val preview = remember(pendingImageB64) { decodeBase64Image(pendingImageB64) }
                            if (preview != null) {
                                Image(
                                    bitmap = preview.asImageBitmap(),
                                    contentDescription = "РџСЂРёРєСЂРµРїР»С‘РЅРЅРѕРµ С„РѕС‚Рѕ",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { pendingImageB64 = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "РЈР±СЂР°С‚СЊ С„РѕС‚Рѕ", tint = InkTertiary)
                            }
                        }
                    }
                    // РџР»Р°РІР°СЋС‰Р°СЏ РєР°РїСЃСѓР»Р° РІРІРѕРґР° СЃРѕРѕР±С‰РµРЅРёСЏ 48.dp
                    val canAttach = !isUserChannel && (!isOfficialChannel || canPostOfficial)
                    val hasText = input.isNotBlank() || pendingImageB64.isNotEmpty()
                    Surface(
                        color = Paper,
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (canAttach) {
                                IconButton(
                                    onClick = { imagePicker.launch(buildImagePickerRequest()) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = "РџСЂРёРєСЂРµРїРёС‚СЊ С„РѕС‚Рѕ", tint = InkSecondary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = {
                                        aiMenuOpen = !aiMenuOpen
                                        if (aiMenuOpen) loadAiSuggestions()
                                    },
                                    enabled = !aiBusy,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    if (aiBusy) {
                                        CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "РР-РїРѕРјРѕС‰РЅРёРє вњЁ", tint = RoyalBlue, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            // рџ”Ґ РЎРіРѕСЂР°СЋС‰РµРµ СЃРѕРѕР±С‰РµРЅРёРµ (С‚РѕР»СЊРєРѕ Р»РёС‡РЅС‹Рµ С‡Р°С‚С‹): 0 в†’ 10СЃ в†’ 1Рј в†’ 0.
                            if (!isChannel && !isUserChannel) {
                                val ttlLabel = when (ttlSec) { 10 -> "10СЃ"; 60 -> "1Рј"; else -> "" }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (ttlSec > 0) Color(0xFFFFE8D6) else Color.Transparent)
                                        .clickable {
                                            ttlSec = when (ttlSec) { 0 -> 10; 10 -> 60; else -> 0 }
                                            val hint = when (ttlSec) {
                                                10 -> "рџ”Ґ РЎРіРѕСЂР°СЋС‰РµРµ СЃРѕРѕР±С‰РµРЅРёРµ: 10 СЃРµРєСѓРЅРґ"
                                                60 -> "рџ”Ґ РЎРіРѕСЂР°СЋС‰РµРµ СЃРѕРѕР±С‰РµРЅРёРµ: 1 РјРёРЅСѓС‚Р°"
                                                else -> "РЎРіРѕСЂР°СЋС‰РёРµ СЃРѕРѕР±С‰РµРЅРёСЏ РІС‹РєР»СЋС‡РµРЅС‹"
                                            }
                                            Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "рџ”Ґ",
                                            fontSize = if (ttlSec > 0) 13.sp else 16.sp,
                                        )
                                        if (ttlLabel.isNotEmpty()) {
                                            Text(
                                                ttlLabel,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFEA580C),
                                                lineHeight = 9.sp,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                BasicTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    textStyle = AltType.Body.copy(color = InkMain),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                                if (input.isBlank()) {
                                    Text(
                                        if (isOfficialChannel) "РќР°РїРёСЃР°С‚СЊ РїРѕСЃС‚..." else "РЎРѕРѕР±С‰РµРЅРёРµ...",
                                        color = InkTertiary,
                                        style = AltType.Body,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            // РљСЂСѓРіР»Р°СЏ РєРЅРѕРїРєР° 38.dp: Mic/Videocam РїСЂРё РїСѓСЃС‚РѕРј РїРѕР»Рµ в†’ Send РїСЂРё РІРІРѕРґРµ С‚РµРєСЃС‚Р°
                            Crossfade(
                                targetState = if (hasText) "send" else if (recordMode == "video_note") "video" else "mic",
                                animationSpec = tween(150),
                                label = "send-button",
                            ) { mode ->
                                if (mode == "send") {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(RoyalBlue)
                                            .clickable {
                                                val text = input
                                                val photo = pendingImageB64
                                                pendingImageB64 = ""
                                                sendMessage(text, photo)
                                                input = ""
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "РћС‚РїСЂР°РІРёС‚СЊ", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                } else if (canAttach) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(RoyalBlue)
                                            .combinedClickable(
                                                onClick = {
                                                    if (mode == "video") startVideoNote() else startRecording()
                                                },
                                                onLongClick = {
                                                    recordMode = if (recordMode == "voice") "video_note" else "voice"
                                                    Toast.makeText(
                                                        context,
                                                        if (recordMode == "video_note") "Р РµР¶РёРј: РІРёРґРµРѕРєСЂСѓР¶РѕС‡РµРє" else "Р РµР¶РёРј: РіРѕР»РѕСЃРѕРІРѕРµ",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (mode == "video") Icons.Rounded.Videocam else Icons.Rounded.Mic,
                                            contentDescription = if (mode == "video") "Р’РёРґРµРѕСЃРѕРѕР±С‰РµРЅРёРµ" else "Р“РѕР»РѕСЃРѕРІРѕРµ СЃРѕРѕР±С‰РµРЅРёРµ",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    Box(Modifier.size(38.dp))
                                }
                            }
                        }
                    }
                }
            }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Background),
        ) {
            if (!loading && messages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateCard()
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(messages.size) {
                    if (messages.isNotEmpty()) {
                        listState.animateScrollToItem(messages.size - 1)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (loading) {
                        item {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RoyalBlue)
                            }
                        }
                    } else {
                        // TOFU: РїСЂРµРґСѓРїСЂРµР¶РґРµРЅРёРµ Рѕ СЃРјРµРЅРµ РєР»СЋС‡Р° С€РёС„СЂРѕРІР°РЅРёСЏ СЃРѕР±РµСЃРµРґРЅРёРєР°
                        if (peerKeyWarning && !isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                            item(key = "peer-key-warning") {
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            "вљ пёЏ РљР»СЋС‡ С€РёС„СЂРѕРІР°РЅРёСЏ СЃРѕР±РµСЃРµРґРЅРёРєР° РёР·РјРµРЅРёР»СЃСЏ",
                                            style = AltType.Caption,
                                            color = Color(0xFFB91C1C),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "РќРѕРІС‹Р№ РѕС‚РїРµС‡Р°С‚РѕРє: ${CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)}. " +
                                                "Р•СЃР»Рё СЃРѕР±РµСЃРµРґРЅРёРє РЅРµ РјРµРЅСЏР» СѓСЃС‚СЂРѕР№СЃС‚РІРѕ, РЅРµ РґРѕРІРµСЂСЏР№С‚Рµ РЅРѕРІРѕРјСѓ РєР»СЋС‡Сѓ.",
                                            style = AltType.Meta,
                                            color = Color(0xFF7F1D1D),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    CryptoE2EE.trustPeerKey(
                                                        context,
                                                        peerUserKey.ifBlank { code },
                                                        peerPublicKey,
                                                    )
                                                    peerKeyWarning = false
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Text("РџСЂРёРЅСЏС‚СЊ РЅРѕРІС‹Р№ РєР»СЋС‡", color = Color.White, style = AltType.Caption, fontWeight = FontWeight.SemiBold)
                                            }
                                            TextButton(onClick = { peerKeyWarning = false }) {
                                                Text("РќРµ РґРѕРІРµСЂСЏС‚СЊ", color = Color(0xFF7F1D1D), style = AltType.Caption)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(messages, key = { it.id }) { msg ->
                            val appear = remember(msg.id) {
                                MutableTransitionState(false).apply { targetState = true }
                            }
                            AnimatedVisibility(
                                visibleState = appear,
                                enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 6 },
                            ) {
                                Bubble(
                                    msg = msg,
                                    nowSec = nowSec,
                                    onReact = { emoji -> reactTo(msg, emoji) },
                                    onJoinCall = { audio, room -> joinCallInvite(audio, room) },
                                )
                            }
                        }
                        // В«Р©РёС‚ РѕС‚ РјРѕС€РµРЅРЅРёРєРѕРІВ»: СЏСЂРєРѕРµ РїСЂРµРґСѓРїСЂРµР¶РґРµРЅРёРµ Рѕ РїРѕРґРѕР·СЂРёС‚РµР»СЊРЅРѕРј СЃРѕРѕР±С‰РµРЅРёРё
                        // РѕС‚ РЅРµР·РЅР°РєРѕРјС†Р° + РєРЅРѕРїРєР° Р»РѕРєР°Р»СЊРЅРѕР№ Р±Р»РѕРєРёСЂРѕРІРєРё.
                        val activeScam = scamVerdict
                        if (!isChannel && !isUserChannel && !isSelf) {
                            if (scamBlocked) {
                                item(key = "scam-blocked-banner") {
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "рџљ« РџРѕР»СЊР·РѕРІР°С‚РµР»СЊ Р·Р°Р±Р»РѕРєРёСЂРѕРІР°РЅ. Р’С‹ РЅРµ РїРѕР»СѓС‡Р°РµС‚Рµ РѕС‚ РЅРµРіРѕ СЃРѕРѕР±С‰РµРЅРёСЏ.",
                                                style = AltType.Caption,
                                                color = Color(0xFF991B1B),
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            TextButton(onClick = {
                                                AntiScamGuard.unblock(context, antiScamPeerId)
                                                scamBlocked = false
                                                scamVerdict = null
                                                Toast.makeText(context, "РџРѕР»СЊР·РѕРІР°С‚РµР»СЊ СЂР°Р·Р±Р»РѕРєРёСЂРѕРІР°РЅ", Toast.LENGTH_SHORT).show()
                                            }) {
                                                Text("Р Р°Р·Р±Р»РѕРєРёСЂРѕРІР°С‚СЊ", color = Color(0xFFDC2626), style = AltType.Caption, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else if (activeScam != null && activeScam.suspicious) {
                                item(key = "scam-guard-banner") {
                                    Surface(
                                        color = Color(0xFFFFEBEB),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.5.dp, Color(0xFFDC2626)),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                            Text(
                                                "рџљЁ Р’РЅРёРјР°РЅРёРµ: РїРѕС…РѕР¶Рµ РЅР° РјРѕС€РµРЅРЅРёРєРѕРІ! РќРёРєРѕРјСѓ РЅРµ РїРµСЂРµРґР°РІР°Р№С‚Рµ РєРѕРґС‹ Рё РґРµРЅСЊРіРё",
                                                style = AltType.Body,
                                                color = Color(0xFF991B1B),
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            if (activeScam.summary.isNotBlank()) {
                                                Spacer(Modifier.height(5.dp))
                                                Text(
                                                    "РџСЂРёР·РЅР°РєРё: ${activeScam.summary}",
                                                    style = AltType.Meta,
                                                    color = Color(0xFFB91C1C),
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        AntiScamGuard.block(context, antiScamPeerId)
                                                        scamBlocked = true
                                                        Toast.makeText(context, "РџРѕР»СЊР·РѕРІР°С‚РµР»СЊ Р·Р°Р±Р»РѕРєРёСЂРѕРІР°РЅ", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                                ) {
                                                    Text("Р—Р°Р±Р»РѕРєРёСЂРѕРІР°С‚СЊ", color = Color.White, fontWeight = FontWeight.Bold, style = AltType.Caption)
                                                }
                                                TextButton(onClick = { scamVerdict = null }) {
                                                    Text("Р­С‚Рѕ РЅРµ РјРѕС€РµРЅРЅРёРє", color = Color(0xFF7F1D1D), style = AltType.Caption)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // РђРЅС‚РёС„СЂРѕРґ: РїСЂРµРґСѓРїСЂРµР¶РґРµРЅРёРµ РІ РЅРѕРІРѕРј Р»РёС‡РЅРѕРј С‡Р°С‚Рµ, РіРґРµ РїРµСЂРІС‹Рј РїРёС€РµС‚ СЃРѕР±РµСЃРµРґРЅРёРє
                        // (Сѓ РјРµРЅСЏ РµС‰С‘ РЅРµС‚ РЅРё РѕРґРЅРѕРіРѕ РёСЃС…РѕРґСЏС‰РµРіРѕ СЃРѕРѕР±С‰РµРЅРёСЏ).
                        if (!isChannel && !isUserChannel && scamVerdict == null && !scamBlocked &&
                            messages.isNotEmpty() && messages.none { it.mine }
                        ) {
                            item(key = "scam-warning-banner") {
                                Surface(
                                    color = Color(0xFFFFF7E6),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        "рџ›ЎпёЏ РќРёРєРѕРјСѓ РЅРµ СЃРѕРѕР±С‰Р°Р№С‚Рµ РєРѕРґС‹ РёР· SMS, РїР°СЂРѕР»Рё Рё РґР°РЅРЅС‹Рµ Р±Р°РЅРєРѕРІСЃРєРёС… РєР°СЂС‚ вЂ” РѕС„РёС†РёР°Р»СЊРЅР°СЏ РїРѕРґРґРµСЂР¶РєР° РђР»СЊС‚РЎРІСЏР·СЊ РЅРёРєРѕРіРґР° РёС… РЅРµ Р·Р°РїСЂР°С€РёРІР°РµС‚",
                                        style = AltType.Caption,
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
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

// Р РёСЃСѓРµС‚ РІРѕРґСЏРЅРѕР№ Р·РЅР°Рє СЃ РЅРµРїСЂРѕР·СЂР°С‡РЅРѕСЃС‚СЊСЋ alpha (РёРєРѕРЅРєРё С‡Р°С‚Р°/Р·РІРµР·РґС‹/РѕР±Р»Р°РєР°/Р·Р°РјРєР°)
@Composable
private fun AiMenuItem(emoji: String, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.size(10.dp))
        Text(
            label,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = InkMain,
        )
    }
}

@Composable
private fun EmptyStateCard() {
    Surface(
        color = Color.White,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(0.86f).padding(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(RoyalBlue.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "РЎРѕРѕР±С‰РµРЅРёР№ РїРѕРєР° РЅРµС‚",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = InkMain,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "РћС‚РїСЂР°РІСЊС‚Рµ СЃРѕРѕР±С‰РµРЅРёРµ, С‡С‚РѕР±С‹ РЅР°С‡Р°С‚СЊ Р±РµСЃРµРґСѓ",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 21.sp,
            )
        }
    }
}

private fun buildImagePickerRequest(): androidx.activity.result.PickVisualMediaRequest {
    return androidx.activity.result.PickVisualMediaRequest.Builder()
        .setMediaType(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
        .build()
}

private data class UiMessage(
    val id: Long,
    val text: String,
    val mine: Boolean,
    val nick: String,
    val created: String,
    val attachmentB64: String = "",
    val attachmentType: String = "text",
    val durationMs: Int = 0,
    val ttlSec: Int = 0,
    val expiresAt: Double = 0.0,
    val reaction: String = "",
    val reactionBy: String = "",
)

private val ReactionCycle = listOf("вќ¤пёЏ", "рџ”Ґ", "рџ‘Ќ", "рџ‚")

/** РЎР»РµРґСѓСЋС‰Р°СЏ СЂРµР°РєС†РёСЏ РґР»СЏ РґРІРѕР№РЅРѕРіРѕ С‚Р°РїР°: вќ¤пёЏ в†’ рџ”Ґ в†’ рџ‘Ќ в†’ рџ‚ в†’ СЃРЅСЏС‚СЊ. */
private fun nextReaction(current: String): String {
    if (current.isBlank()) return ReactionCycle.first()
    val idx = ReactionCycle.indexOf(current)
    return if (idx >= 0 && idx + 1 < ReactionCycle.size) ReactionCycle[idx + 1] else ""
}

private fun formatSeconds(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "$m:${String.format(Locale.getDefault(), "%02d", s)}"
}

private fun formatMs(ms: Int): String {
    val sec = ms / 1000
    return formatSeconds(sec)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(
    msg: UiMessage,
    nowSec: Double,
    onReact: (String) -> Unit,
    onJoinCall: (audioOnly: Boolean, room: String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val mine = msg.mine
    var showCopy by remember(msg.id) { mutableStateOf(false) }
    var showReactionPicker by remember(msg.id) { mutableStateOf(false) }
    val shape = if (mine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
    }
    val timeText = messageTimeLabel(msg.created)
    val callInvite = remember(msg.text) { parseCallInvite(msg.text) }
    // Р–РёРІРѕР№ РѕР±СЂР°С‚РЅС‹Р№ РѕС‚СЃС‡С‘С‚ СЃРіРѕСЂР°СЋС‰РµРіРѕ СЃРѕРѕР±С‰РµРЅРёСЏ.
    val hasTtl = msg.expiresAt > 0.0
    val remainingSec = if (hasTtl) kotlin.math.ceil((msg.expiresAt - nowSec).coerceAtLeast(0.0)).toInt() else 0
    val ttlLabel = when {
        !hasTtl -> ""
        remainingSec >= 60 -> "${remainingSec / 60}:${(remainingSec % 60).toString().padStart(2, '0')}"
        else -> "${remainingSec}СЃ"
    }
    val copyBlock: @Composable () -> Unit = {
        if (showCopy && callInvite == null && (msg.text.isNotBlank() || msg.attachmentType == "text")) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = if (mine) Color.White.copy(alpha = 0.20f) else SearchBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable {
                    try {
                        clipboard.setText(AnnotatedString(msg.text))
                        Toast.makeText(context, "РўРµРєСЃС‚ СЃРєРѕРїРёСЂРѕРІР°РЅ", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) { }
                },
            ) {
                Text(
                    "РЎРєРѕРїРёСЂРѕРІР°С‚СЊ",
                    color = if (mine) Color.White else RoyalBlue,
                    style = AltType.Meta,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        // РџР°РЅРµР»СЊ РІС‹Р±РѕСЂР° СЂРµР°РєС†РёРё (РґРѕР»РіРѕРµ РЅР°Р¶Р°С‚РёРµ): вќ¤пёЏ рџ”Ґ рџ‘Ќ рџ‚
        if (showReactionPicker) {
            Surface(
                color = Paper,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.18f)),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReactionCycle.forEach { emoji ->
                        val active = msg.reaction == emoji
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (active) RoyalBlue.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    onReact(emoji)
                                    showReactionPicker = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .then(
                    if (mine) {
                        Modifier
                            .clip(shape)
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF1A6DFF), Color(0xFF0D55D8))),
                                shape,
                            )
                    } else {
                        Modifier
                            .shadow(1.dp, shape, clip = false)
                            .clip(shape)
                            .background(Paper, shape)
                    },
                )
                .combinedClickable(
                    onClick = {
                        if (callInvite != null) {
                            onJoinCall(callInvite.first, callInvite.second)
                        } else {
                            showCopy = !showCopy
                        }
                    },
                    onDoubleClick = { onReact(nextReaction(msg.reaction)) },
                    onLongClick = {
                        if (callInvite == null) {
                            showCopy = true
                            showReactionPicker = !showReactionPicker
                        }
                    },
                ),
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp)) {
                if (callInvite != null) {
                    CallInviteBubbleContent(mine = mine, audioOnly = callInvite.first, timeText = timeText)
                } else {
                    BubbleContent(msg, mine)
                    copyBlock()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasTtl) {
                        Text(
                            "рџ”Ґ $ttlLabel",
                            style = AltType.BubbleTime.copy(fontWeight = FontWeight.Bold),
                            color = if (mine) Color(0xFFFFE0B2) else Color(0xFFEA580C),
                        )
                        if (timeText.isNotEmpty()) Spacer(Modifier.width(6.dp))
                    }
                    if (callInvite == null && timeText.isNotEmpty()) {
                        Text(
                            timeText,
                            style = AltType.BubbleTime,
                            color = if (mine) Color.White.copy(alpha = 0.80f) else InkTertiary,
                        )
                    }
                }
            }
        }
        // РђРЅРёРјРёСЂРѕРІР°РЅРЅР°СЏ СЂРµР°РєС†РёСЏ РїРѕРґ РїСѓР·С‹СЂС‘Рј СЃРѕРѕР±С‰РµРЅРёСЏ.
        AnimatedVisibility(
            visible = msg.reaction.isNotBlank(),
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioHighBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
                initialScale = 0.4f,
            ) + fadeIn(tween(140)),
            exit = scaleOut(tween(130), targetScale = 0.5f) + fadeOut(tween(110)),
        ) {
            Surface(
                color = Paper,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                modifier = Modifier.padding(top = 3.dp),
            ) {
                Text(
                    msg.reaction,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/** РљРЅРѕРїРєР°-С‡РёРї СЃС‚РёР»СЏ СѓР»СѓС‡С€РµРЅРёСЏ С‚РµРєСЃС‚Р° РІ РР-РїР°РЅРµР»Рё (РІРµР¶Р»РёРІРѕ / СЃ СЋРјРѕСЂРѕРј / РєСЂР°С‚РєРѕ). */
@Composable
private fun AiStyleChip(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = RoyalBlue.copy(alpha = if (enabled) 0.10f else 0.05f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = if (enabled) 0.22f else 0.10f)),
        modifier = modifier
            .height(38.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = AltType.Meta.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) RoyalBlue else InkTertiary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Р’СЂРµРјСЏ СЃРѕРѕР±С‰РµРЅРёСЏ РґР»СЏ РїСЂР°РІРѕРіРѕ РЅРёР¶РЅРµРіРѕ СѓРіР»Р° РїСѓР·С‹СЂСЏ (10.sp).
 *  РЎРµСЂРІРµСЂ РѕС‚РґР°С‘С‚ created/timestamp РІ UTC вЂ” РїРµСЂРµРІРѕРґРёРј РІ Р»РѕРєР°Р»СЊРЅС‹Р№ С‡Р°СЃРѕРІРѕР№ РїРѕСЏСЃ СѓСЃС‚СЂРѕР№СЃС‚РІР°. */
private fun messageTimeLabel(created: String): String {
    val raw = created.trim()
    if (raw.isEmpty()) return ""
    fun fallbackClock(): String {
        if (raw.matches(Regex("^\\d{1,2}:\\d{2}$"))) return raw
        return Regex("(\\d{1,2}:\\d{2})").find(raw)?.groupValues?.getOrNull(1)
            ?: (if (raw.length <= 5) raw else "")
    }
    return try {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        var normalized = raw.replace(" ", "T")
            .replace(Regex("\\.\\d+"), "")
            .replace(Regex("(Z|[+-]\\d{2}:?\\d{2})$"), "")
        if (Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$").matches(normalized)) {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .apply { timeZone = utc }
                .format(java.util.Date())
            normalized = today + "T" + if (normalized.length == 5) "$normalized:00" else normalized
        }
        if (normalized.length > 19) normalized = normalized.substring(0, 19)
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
            .apply {
                timeZone = utc
                isLenient = true
            }
            .parse(normalized) ?: return fallbackClock()
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .apply { timeZone = java.util.TimeZone.getDefault() }
            .format(parsed)
    } catch (_: Exception) {
        fallbackClock()
    }
}

// ===== РљРѕРјРїР°РєС‚РЅС‹Р№ СЃРёСЃС‚РµРјРЅС‹Р№ Р±Р°Р±Р±Р» Р·РІРѕРЅРєР° =====
private const val CALL_INVITE_PREFIX = "[call]"

private fun callInviteText(audioOnly: Boolean, room: String): String =
    CALL_INVITE_PREFIX + (if (audioOnly) "audio" else "video") + ":" + room

private fun parseCallInvite(text: String): Pair<Boolean, String>? {
    val t = text.trim()
    if (t.startsWith(CALL_INVITE_PREFIX)) {
        val rest = t.removePrefix(CALL_INVITE_PREFIX)
        val kind = rest.substringBefore(":", "")
        val room = rest.substringAfter(":", "").trim()
        if (room.isNotEmpty()) return (kind == "audio") to room
    }
    // РЎРѕРІРјРµСЃС‚РёРјРѕСЃС‚СЊ СЃРѕ СЃС‚Р°СЂС‹РјРё РїСЂРёРіР»Р°С€РµРЅРёСЏРјРё: СЃСЃС‹Р»РєР° meet.jit.si РІ РїРµСЂРµРїРёСЃРєРµ СЃРєСЂС‹РІР°РµС‚СЃСЏ.
    val old = Regex("https://meet\\.jit\\.si/(AltSvyaz_[A-Za-z0-9]+)").find(t)
    if (old != null) {
        val room = old.groupValues[1]
        val audio = t.contains("РђСѓРґРёРѕР·РІРѕРЅРѕРє") || t.contains("startWithVideoMuted=true")
        return audio to room
    }
    return null
}

@Composable
private fun CallInviteBubbleContent(mine: Boolean, audioOnly: Boolean, timeText: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (mine) Color.White.copy(alpha = 0.22f) else RoyalBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (audioOnly) "рџ“ћ" else "рџ“№", fontSize = 18.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                if (audioOnly) "РђСѓРґРёРѕР·РІРѕРЅРѕРє" else "Р’РёРґРµРѕР·РІРѕРЅРѕРє",
                style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                color = if (mine) Color.White else InkMain,
                maxLines = 1,
            )
            Text(
                if (timeText.isNotEmpty()) "РќР°Р¶РјРёС‚Рµ, С‡С‚РѕР±С‹ РїСЂРёСЃРѕРµРґРёРЅРёС‚СЊСЃСЏ В· $timeText"
                else "РќР°Р¶РјРёС‚Рµ, С‡С‚РѕР±С‹ РїСЂРёСЃРѕРµРґРёРЅРёС‚СЊСЃСЏ",
                style = AltType.Meta,
                color = if (mine) Color.White.copy(alpha = 0.82f) else InkSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BubbleContent(msg: UiMessage, mine: Boolean) {
    if (!mine && msg.nick.isNotBlank()) {
        Text(
            msg.nick,
            style = AltType.Meta,
            color = InkSecondary,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
    }

    when {
        msg.attachmentType == "image" && msg.attachmentB64.isNotEmpty() -> {
            val bitmap = remember(msg.attachmentB64) { decodeBase64Image(msg.attachmentB64) }
            if (bitmap != null) {
                var fullscreen by remember { mutableStateOf(false) }
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Р¤РѕС‚Рѕ",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .width(220.dp)
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { fullscreen = true },
                )
                if (msg.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    SelectionContainer {
                        Text(
                            msg.text,
                            style = AltType.Body,
                            color = if (mine) Color.White else InkMain,
                        )
                    }
                }
                if (fullscreen) {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = { fullscreen = false },
                        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xEE000000))
                                .clickable { fullscreen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Р¤РѕС‚Рѕ",
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                            )
                            IconButton(
                                onClick = { fullscreen = false },
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Р—Р°РєСЂС‹С‚СЊ", tint = Color.White)
                            }
                        }
                    }
                }
            } else {
                SelectionContainer {
                    Text(
                        msg.text.ifEmpty { "Р¤РѕС‚Рѕ" },
                        style = AltType.Body,
                        color = if (mine) Color.White else InkMain,
                    )
                }
            }
        }
        msg.attachmentType == "video_note" && msg.attachmentB64.isNotEmpty() -> {
            VideoNoteBubble(msg = msg, mine = mine)
        }
        msg.attachmentType == "audio" && msg.attachmentB64.isNotEmpty() -> {
            AudioBubble(msg = msg, mine = mine)
        }
        else -> {
            SelectionContainer {
                Text(
                    msg.text,
                    style = AltType.Body,
                    color = if (mine) Color.White else InkMain,
                    lineHeight = 21.sp,
                )
            }
        }
    }
}

@Composable
private fun AudioBubble(msg: UiMessage, mine: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = remember(msg.id, msg.attachmentB64) {
        runCatching {
            val bytes = android.util.Base64.decode(msg.attachmentB64, android.util.Base64.NO_WRAP)
            val f = File(context.cacheDir, "voice_msg_${msg.id}.m4a")
            f.writeBytes(bytes)
            f
        }.getOrNull()
    }

    var prepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0) }
    var totalMs by remember { mutableStateOf(msg.durationMs) }
    var loadError by remember { mutableStateOf(false) }
    var barW by remember { mutableStateOf(1f) }
    val player = remember { android.media.MediaPlayer() }

    DisposableEffect(file) {
        onDispose {
            try { player.stop() } catch (_: Exception) { }
            try { player.release() } catch (_: Exception) { }
        }
    }

    LaunchedEffect(file) {
        if (file == null) { loadError = true; return@LaunchedEffect }
        try {
            player.setOnPreparedListener { p ->
                totalMs = p.duration.takeIf { it > 0 } ?: msg.durationMs
                prepared = true
            }
            player.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
            }
            player.setDataSource(file.absolutePath)
            player.prepare()
        } catch (e: Exception) {
            loadError = true
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                try { positionMs = player.currentPosition } catch (_: Exception) { }
                delay(200)
            }
        }
    }

    fun togglePlay() {
        if (!prepared || loadError || file == null) return
        if (isPlaying) {
            try { player.pause() } catch (_: Exception) { }
            isPlaying = false
            return
        }
        try {
            if (positionMs > (totalMs - 300)) { player.seekTo(0); positionMs = 0 }
            player.start()
            isPlaying = true
        } catch (_: Exception) { }
    }

    val colorWhite = Color.White
    val trackBg = if (mine) Color.White.copy(alpha = 0.35f) else Color(0xFFDBEAFE)
    val trackFill = if (mine) Color.White else RoyalBlue
    val textColor = if (mine) Color.White else InkMain
    val subTextColor = if (mine) Color.White.copy(alpha = 0.8f) else InkSecondary

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { togglePlay() }) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "РџР°СѓР·Р°" else "РЎР»СѓС€Р°С‚СЊ",
                tint = if (mine) Color.White else RoyalBlue,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 2.dp)) {
            val fraction = if (totalMs > 0) (positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .onGloballyPositioned { barW = it.size.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { off ->
                            if (!prepared) return@detectTapGestures
                            val w = barW
                            val fraction = (off.x / w).coerceIn(0f, 1f)
                            val targetMs = (fraction * totalMs).toInt()
                            try { player.seekTo(targetMs); positionMs = targetMs } catch (_: Exception) { }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(trackBg, RoundedCornerShape(3.dp)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .background(trackFill, RoundedCornerShape(3.dp)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatMs(positionMs),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = subTextColor,
                )
                Text(
                    formatMs(totalMs),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = subTextColor,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Р’РёРґРµРѕРєСЂСѓР¶РѕС‡РєРё (В«РІРёРґРµРѕСЃРѕРѕР±С‰РµРЅРёСЏВ» РґРѕ 30 СЃРµРє)
// ---------------------------------------------------------------------------

@Suppress("DEPRECATION")
private fun pickVideoCameraId(): Int {
    return try {
        val info = android.hardware.Camera.CameraInfo()
        var first = -1
        for (i in 0 until android.hardware.Camera.getNumberOfCameras()) {
            android.hardware.Camera.getCameraInfo(i, info)
            if (first < 0) first = i
            if (info.facing == android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT) return i
        }
        first
    } catch (_: Exception) {
        -1
    }
}

/** РђРєРєСѓСЂР°С‚РЅС‹Р№ РєСЂСѓРіР»С‹Р№ РІРёРґРѕРёСЃРєР°С‚РµР»СЊ СЃ С‚Р°Р№РјРµСЂРѕРј; Р·Р°РїРёСЃСЊ РґРѕ 30 СЃРµРє, Р·Р°С‚РµРј Р°РІС‚Рѕ-РѕС‚РїСЂР°РІРєР°. */
@Suppress("DEPRECATION")
@Composable
private fun VideoNoteRecorderDialog(
    onCancel: () -> Unit,
    onFinished: (File, Int) -> Unit,
) {
    val context = LocalContext.current
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var camera by remember { mutableStateOf<android.hardware.Camera?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var seconds by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    val startedAt = remember { longArrayOf(0L) }

    fun releaseCameraAndRecorder() {
        active = false
        try { recorder?.stop() } catch (_: Exception) { }
        try { recorder?.reset() } catch (_: Exception) { }
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        try { camera?.lock() } catch (_: Exception) { }
        try { camera?.stopPreview() } catch (_: Exception) { }
        try { camera?.release() } catch (_: Exception) { }
        camera = null
    }

    fun finishAndSend() {
        if (finished) return
        finished = true
        val secs = seconds.coerceAtLeast(1)
        val f = file
        releaseCameraAndRecorder()
        if (f != null && f.exists() && f.length() > 0) onFinished(f, secs) else onCancel()
    }

    fun cancelAll() {
        if (finished) return
        finished = true
        val f = file
        releaseCameraAndRecorder()
        try { f?.delete() } catch (_: Exception) { }
        onCancel()
    }

    fun startRecorder(texture: android.graphics.SurfaceTexture) {
        if (active || finished) return
        try {
            val camId = pickVideoCameraId()
            if (camId < 0) {
                errorText = "РљР°РјРµСЂР° РЅРµРґРѕСЃС‚СѓРїРЅР°"
                return
            }
            val cam = android.hardware.Camera.open(camId)
            val info = android.hardware.Camera.CameraInfo()
            android.hardware.Camera.getCameraInfo(camId, info)
            val isFront = info.facing == android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT
            camera = cam
            cam.setDisplayOrientation(90)
            cam.setPreviewTexture(texture)
            cam.startPreview()
            cam.unlock()

            val f = File(context.cacheDir, "videonote_${System.currentTimeMillis()}.mp4")
            file = f
            val rec = android.media.MediaRecorder()
            rec.setCamera(cam)
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setVideoSource(android.media.MediaRecorder.VideoSource.CAMERA)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setVideoEncoder(android.media.MediaRecorder.VideoEncoder.H264)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setVideoEncodingBitRate(350000)
            rec.setAudioEncodingBitRate(64000)
            rec.setAudioSamplingRate(44100)
            try {
                val sizes = cam.parameters.supportedVideoSizes
                val best = sizes?.minByOrNull {
                    kotlin.math.abs(it.width - 480) + kotlin.math.abs(it.height - 480)
                }
                if (best != null) rec.setVideoSize(best.width, best.height)
            } catch (_: Exception) { }
            rec.setOrientationHint(if (isFront) 270 else 90)
            rec.setMaxDuration(30000)
            rec.setOutputFile(f.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            startedAt[0] = android.os.SystemClock.elapsedRealtime()
            seconds = 0
            active = true
        } catch (_: Exception) {
            releaseCameraAndRecorder()
            errorText = "РќРµ СѓРґР°Р»РѕСЃСЊ Р·Р°РїСѓСЃС‚РёС‚СЊ Р·Р°РїРёСЃСЊ"
        }
    }

    LaunchedEffect(active) {
        if (active) {
            while (active) {
                delay(100)
                val elapsed = android.os.SystemClock.elapsedRealtime() - startedAt[0]
                seconds = (elapsed / 1000).toInt().coerceAtMost(30)
                if (elapsed >= 30000) {
                    finishAndSend()
                    break
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!finished) {
                val f = file
                finished = true
                releaseCameraAndRecorder()
                try { f?.delete() } catch (_: Exception) { }
            }
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = { cancelAll() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xCC000000)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorText.isBlank()) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                android.view.TextureView(ctx).apply {
                                    surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surface: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            startRecorder(surface)
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surface: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) { }

                                        override fun onSurfaceTextureDestroyed(
                                            surface: android.graphics.SurfaceTexture,
                                        ): Boolean = true

                                        override fun onSurfaceTextureUpdated(
                                            surface: android.graphics.SurfaceTexture,
                                        ) { }
                                    }
                                }
                            },
                        )
                        // РўР°Р№РјРµСЂ Р·Р°РїРёСЃРё РїРѕРІРµСЂС… РІРёРґРѕРёСЃРєР°С‚РµР»СЏ
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 26.dp)
                                .background(Color(0x77000000), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFFEF4444), CircleShape),
                                    )
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text(
                                    formatSeconds(seconds),
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("рџ“№", fontSize = 34.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                errorText,
                                color = Color.White,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Р’РёРґРµРѕРєСЂСѓР¶РѕС‡РµРє В· РґРѕ 30 СЃРµРєСѓРЅРґ",
                    color = Color.White.copy(alpha = 0.85f),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { cancelAll() },
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color.White.copy(alpha = 0.18f), CircleShape),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "РћС‚РјРµРЅР°", tint = Color.White)
                    }
                    Spacer(Modifier.width(28.dp))
                    IconButton(
                        onClick = {
                            if (errorText.isNotBlank()) cancelAll() else finishAndSend()
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .background(if (errorText.isNotBlank()) Color(0xFF64748B) else Color(0xFFEF4444), CircleShape),
                    ) {
                        if (active) {
                            Icon(Icons.Rounded.Stop, contentDescription = "РћСЃС‚Р°РЅРѕРІРёС‚СЊ Рё РѕС‚РїСЂР°РІРёС‚СЊ", tint = Color.White)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Р—Р°РІРµСЂС€РёС‚СЊ", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** РљСЂСѓРіР»С‹Р№ РїСЂРµРІСЊСЋ-РїР»РµРµСЂ РІРёРґРµРѕРєСЂСѓР¶РѕС‡РєР° (200.dp, CircleShape), РІРѕСЃРїСЂРѕРёР·РІРµРґРµРЅРёРµ РїРѕ РЅР°Р¶Р°С‚РёСЋ. */
@Composable
private fun VideoNoteBubble(msg: UiMessage, mine: Boolean) {
    val context = LocalContext.current
    val file = remember(msg.id, msg.attachmentB64) {
        runCatching {
            val bytes = android.util.Base64.decode(msg.attachmentB64, android.util.Base64.NO_WRAP)
            val f = File(context.cacheDir, "videonote_msg_${msg.id}.mp4")
            if (!f.exists() || f.length() != bytes.size.toLong()) f.writeBytes(bytes)
            f
        }.getOrNull()
    }
    var prepared by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var surface by remember { mutableStateOf<android.view.Surface?>(null) }
    var wantsPlay by remember { mutableStateOf(false) }

    fun attachPlayer() {
        if (player != null || file == null || surface == null) return
        try {
            val mp = android.media.MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setSurface(surface)
            mp.isLooping = false
            mp.setOnPreparedListener { p ->
                prepared = true
                try {
                    if (wantsPlay) {
                        wantsPlay = false
                        p.start()
                        playing = true
                    } else {
                        p.seekTo(30)
                    }
                } catch (_: Exception) { }
            }
            mp.setOnCompletionListener { p ->
                playing = false
                try { p.seekTo(30) } catch (_: Exception) { }
            }
            mp.setOnErrorListener { _, _, _ ->
                playing = false
                true
            }
            mp.prepareAsync()
            player = mp
        } catch (_: Exception) { }
    }

    DisposableEffect(file) {
        onDispose {
            try { player?.stop() } catch (_: Exception) { }
            try { player?.release() } catch (_: Exception) { }
            player = null
            try { surface?.release() } catch (_: Exception) { }
            surface = null
        }
    }

    fun togglePlay() {
        val mp = player
        if (mp == null) {
            wantsPlay = true
            attachPlayer()
            return
        }
        if (!prepared) {
            wantsPlay = true
            return
        }
        try {
            if (playing) {
                mp.pause()
                playing = false
            } else {
                if (mp.currentPosition >= mp.duration - 200) mp.seekTo(0)
                mp.start()
                playing = true
            }
        } catch (_: Exception) { }
    }

    Box(
        modifier = Modifier
            .size(200.dp)
            .clip(CircleShape)
            .background(Color.Black)
            .clickable { togglePlay() },
        contentAlignment = Alignment.Center,
    ) {
        if (file == null) {
            Text(
                "рџ“№ Р’РёРґРµРѕСЃРѕРѕР±С‰РµРЅРёРµ",
                color = Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        } else {
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    android.view.TextureView(ctx).apply {
                        surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                st: android.graphics.SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                surface = android.view.Surface(st)
                                attachPlayer()
                            }

                            override fun onSurfaceTextureSizeChanged(
                                st: android.graphics.SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) { }

                            override fun onSurfaceTextureDestroyed(
                                st: android.graphics.SurfaceTexture,
                            ): Boolean = true

                            override fun onSurfaceTextureUpdated(
                                st: android.graphics.SurfaceTexture,
                            ) { }
                        }
                    }
                },
            )
        }
        if (!playing) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0x77000000), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Р’РѕСЃРїСЂРѕРёР·РІРµСЃС‚Рё РІРёРґРµРѕСЃРѕРѕР±С‰РµРЅРёРµ",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        if (msg.durationMs > 0) {
            Text(
                formatMs(msg.durationMs),
                color = Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .background(Color(0x66000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
