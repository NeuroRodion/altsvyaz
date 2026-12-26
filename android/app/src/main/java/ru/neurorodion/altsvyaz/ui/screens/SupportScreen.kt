package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.SupportMessage
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

private const val SUPPORT_SITE_URL = "https://neurorodion.github.io/altsvyaz/"

/** Р‘С‹СЃС‚СЂР°СЏ С‚РµРјР° РѕР±СЂР°С‰РµРЅРёСЏ: СЌРјРѕРґР·Рё, Р·Р°РіРѕР»РѕРІРѕРє Рё СЃС‚Р°СЂС‚РѕРІС‹Р№ С‚РµРєСЃС‚ СЃРѕРѕР±С‰РµРЅРёСЏ. */
private data class SupportTopic(val emoji: String, val title: String, val prefix: String)

private val QuickTopics = listOf(
    SupportTopic("вњ“", "Р—Р°СЏРІРєР° РЅР° РіР°Р»РѕС‡РєСѓ", "вњ“ Р—Р°СЏРІРєР° РЅР° РіР°Р»РѕС‡РєСѓ: С…РѕС‡Сѓ РїРѕР»СѓС‡РёС‚СЊ СЃРёРЅСЋСЋ РіР°Р»РѕС‡РєСѓ РІРµСЂРёС„РёРєР°С†РёРё."),
    SupportTopic("рџђћ", "РЎРѕРѕР±С‰РёС‚СЊ РѕР± РѕС€РёР±РєРµ", "рџђћ РЎРѕРѕР±С‰РёС‚СЊ РѕР± РѕС€РёР±РєРµ: "),
    SupportTopic("рџ’Ў", "РџСЂРµРґР»РѕР¶РёС‚СЊ РёРґРµСЋ", "рџ’Ў РџСЂРµРґР»РѕР¶РёС‚СЊ РёРґРµСЋ: "),
    SupportTopic("рџ›ЎпёЏ", "Р‘РµР·РѕРїР°СЃРЅРѕСЃС‚СЊ", "рџ›ЎпёЏ Р‘РµР·РѕРїР°СЃРЅРѕСЃС‚СЊ: "),
)

/** РљРѕРјРїР°РєС‚РЅС‹Р№ FAQ В«Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹В». */
private val FaqItems = listOf(
    "РљР°Рє РїРѕР»СѓС‡РёС‚СЊ СЃРёРЅСЋСЋ РіР°Р»РѕС‡РєСѓ?" to
        "РћС‚РєСЂРѕР№С‚Рµ В«РњРѕР№ РїСЂРѕС„РёР»СЊВ» в†’ В«РџРѕР»СѓС‡РёС‚СЊ СЃРёРЅСЋСЋ РіР°Р»РѕС‡РєСѓВ», СЃРєРѕРїРёСЂСѓР№С‚Рµ РїРµСЂСЃРѕРЅР°Р»СЊРЅС‹Р№ РєРѕРґ Рё СЂР°Р·РјРµСЃС‚РёС‚Рµ РµРіРѕ РІ РѕРїРёСЃР°РЅРёРё РѕС„РёС†РёР°Р»СЊРЅРѕР№ СЃС‚СЂР°РЅРёС†С‹ РёР»Рё РєР°РЅР°Р»Р°. Р—Р°С‚РµРј РЅР°Р¶РјРёС‚Рµ В«РџСЂРѕРІРµСЂРёС‚СЊ Р°РІС‚РѕРјР°С‚РёС‡РµСЃРєРёВ».",
    "РљР°Рє СЂР°Р±РѕС‚Р°СЋС‚ Р·РЅР°РєРѕРјСЃС‚РІР° 18+" to
        "Р Р°Р·РґРµР» В«Р—РЅР°РєРѕРјСЃС‚РІР°В» РґРѕСЃС‚СѓРїРµРЅ С‚РѕР»СЊРєРѕ СЃРѕРІРµСЂС€РµРЅРЅРѕР»РµС‚РЅРёРј (18+). Р—Р°РїРѕР»РЅРёС‚Рµ Р°РЅРєРµС‚Сѓ, РёСЃРїРѕР»СЊР·СѓР№С‚Рµ С„РёР»СЊС‚СЂС‹ РїРѕ РІРѕР·СЂР°СЃС‚Сѓ, РїРѕР»Сѓ Рё РіРѕСЂРѕРґСѓ, РІС‹РґРµР»СЏР№С‚Рµ РѕР±С‰РёРµ РёРЅС‚РµСЂРµСЃС‹ Рё РѕС‚РїСЂР°РІР»СЏР№С‚Рµ В«вќ¤пёЏ РЎРёРјРїР°С‚РёСЏВ» вЂ” РїСЂРё РІР·Р°РёРјРЅРѕР№ СЃРёРјРїР°С‚РёРё РѕС‚РєСЂРѕРµС‚СЃСЏ E2EE-С‡Р°С‚.",
    "Р—Р°С‰РёС‰РµРЅС‹ Р»Рё РјРѕРё СЃРѕРѕР±С‰РµРЅРёСЏ?" to
        "Р›РёС‡РЅС‹Рµ РґРёР°Р»РѕРіРё С€РёС„СЂСѓСЋС‚СЃСЏ РЅР° СѓСЃС‚СЂРѕР№СЃС‚РІРµ: ECDH P-256 + HKDF-SHA256 + AES-256-GCM. РљР»СЋС‡Рё РЅРµ РїРѕРєРёРґР°СЋС‚ С‚РµР»РµС„РѕРЅ, Р° СЃРµСЂРІРµСЂ С…СЂР°РЅРёС‚ С‚РѕР»СЊРєРѕ Р·Р°С€РёС„СЂРѕРІР°РЅРЅС‹Р№ С‚РµРєСЃС‚.",
    "РљР°Рє РїРѕРґРєР»СЋС‡РёС‚СЊ РЅРѕРІРѕРµ СѓСЃС‚СЂРѕР№СЃС‚РІРѕ?" to
        "РќР°СЃС‚СЂРѕР№РєРё в†’ В«РЈСЃС‚СЂРѕР№СЃС‚РІР° Рё Р°РєС‚РёРІРЅС‹Рµ СЃРµР°РЅСЃС‹В» в†’ В«вћ• РџРѕРґРєР»СЋС‡РёС‚СЊ СѓСЃС‚СЂРѕР№СЃС‚РІРѕВ». Р’РІРµРґРёС‚Рµ 6-Р·РЅР°С‡РЅС‹Р№ РєРѕРґ РЅР° РЅРѕРІРѕРј СѓСЃС‚СЂРѕР№СЃС‚РІРµ Рё РїРѕРґС‚РІРµСЂРґРёС‚Рµ РµРіРѕ РЅР° РѕСЃРЅРѕРІРЅРѕРј вЂ” СЃРµР°РЅСЃ РѕС‚РєСЂРѕРµС‚СЃСЏ Р°РІС‚РѕРјР°С‚РёС‡РµСЃРєРё.",
    "РњРѕР¶РЅРѕ Р»Рё РґРµР»Р°С‚СЊ СЃРєСЂРёРЅС€РѕС‚С‹?" to
        "Р”Р°, РђР»СЊС‚РЎРІСЏР·СЊ РЅРµ Р±Р»РѕРєРёСЂСѓРµС‚ СЃРЅРёРјРєРё СЌРєСЂР°РЅР° Рё Р·Р°РїРёСЃСЊ СЌРєСЂР°РЅР° вЂ” РґРµР»РёС‚РµСЃСЊ РїРµСЂРµРїРёСЃРєРѕР№ С‚Р°Рє, РєР°Рє РІР°Рј СѓРґРѕР±РЅРѕ. Р›РёС‡РЅС‹Рµ РґРёР°Р»РѕРіРё РїСЂРё СЌС‚РѕРј Р·Р°С‰РёС‰РµРЅС‹ СЃРєРІРѕР·РЅС‹Рј С€РёС„СЂРѕРІР°РЅРёРµРј E2EE.",
    "РљР°Рє СЃРєСЂС‹С‚СЊ СЃС‚Р°С‚СѓСЃ В«РІ СЃРµС‚РёВ»?" to
        "РћС„РѕСЂРјРёС‚Рµ РїРѕРґРїРёСЃРєСѓ РџСЂРµРјРёСѓРј Рё РІРєР»СЋС‡РёС‚Рµ СЂРµР¶РёРј В«РќРµРІРёРґРёРјРєР°В» РІ РЅР°СЃС‚СЂРѕР№РєР°С… РїСЂРёРІР°С‚РЅРѕСЃС‚Рё.",
)

/** Р‘С‹СЃС‚СЂС‹Рµ С€Р°Р±Р»РѕРЅС‹ РѕС‚РІРµС‚Р° СЃРѕР·РґР°С‚РµР»СЏ РІ РїРѕРґРґРµСЂР¶РєРµ (1 РєР»РёРє). */
private val CreatorTemplates = listOf(
    "Р—РґСЂР°РІСЃС‚РІСѓР№С‚Рµ! РџСЂРѕРІРµСЂСЏРµРј РІР°С€Сѓ Р·Р°СЏРІРєСѓ, СЃРєРѕСЂРѕ РѕС‚РІРµС‚РёРј.",
    "Р“Р°Р»РѕС‡РєР° РІРµСЂРёС„РёРєР°С†РёРё РІС‹РґР°РЅР° вњ“",
    "Р“РѕС‚РѕРІРѕ, РѕС€РёР±РєР° РёСЃРїСЂР°РІР»РµРЅР°. РЎРїР°СЃРёР±Рѕ Р·Р° СЃРѕРѕР±С‰РµРЅРёРµ!",
    "РЎРїР°СЃРёР±Рѕ Р·Р° РёРґРµСЋ вЂ” РїРµСЂРµРґР°Р»Рё РІ СЂР°Р·СЂР°Р±РѕС‚РєСѓ!",
    "РЈС‚РѕС‡РЅРёС‚Рµ, РїРѕР¶Р°Р»СѓР№СЃС‚Р°, РґРµС‚Р°Р»Рё: С‡С‚Рѕ РёРјРµРЅРЅРѕ РїСЂРѕРёР·РѕС€Р»Рѕ?",
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isCreator = DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator
    var supportedMessages by remember { mutableStateOf<List<SupportMessage>>(emptyList()) }
    // РќРµ РїРµСЂРµРєР»СЋС‡Р°РµРј СЂРµР¶РёРј В«СЃРѕР·РґР°С‚РµР»СЊ/РїРѕР»СЊР·РѕРІР°С‚РµР»СЊВ» РїРѕСЃР»Рµ РїРµСЂРІРѕРіРѕ РєР°РґСЂР° вЂ”
    // СЌС‚Рѕ СѓР±РёСЂР°РµС‚ СЃРєР°С‡РѕРє Рё РјРµСЂС†Р°РЅРёРµ РІРµСЂС…РЅРёС… РєР°СЂС‚РѕС‡РµРє РїСЂРё РѕС‚РєСЂС‹С‚РёРё СЌРєСЂР°РЅР°.
    var isOwner by remember { mutableStateOf(DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator) }
    var selectedPeerKey by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var faqOpen by remember { mutableStateOf(false) }
    var verifyFormOpen by remember { mutableStateOf(false) }
    var peerVerified by remember { mutableStateOf(false) }
    var verifyBusy by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf("") }

    // РџРѕРґС‚РІРµСЂР¶РґРµРЅРёРµ СѓРґР°Р»РµРЅРёСЏ РѕР±СЂР°С‰РµРЅРёСЏ (С‚РѕР»СЊРєРѕ РґР»СЏ СЃРѕР·РґР°С‚РµР»СЏ)
    var pendingDeleteKey by remember { mutableStateOf("") }
    var pendingDeleteName by remember { mutableStateOf("") }
    var pendingDeleteUsername by remember { mutableStateOf("") }

    suspend fun reload() {
        try {
            val (obj, list) = repository.supportMessages()
            supportedMessages = list
            isOwner = obj?.optBoolean("is_owner", false) == true || isCreator
        } catch (_: Exception) { }
        loading = false
    }

    fun deleteDialogNow(uk: String) {
        val key = uk.trim()
        if (key.isBlank()) return
        // Р”РёР°Р»РѕРі СЃСЂР°Р·Сѓ РёСЃС‡РµР·Р°РµС‚ РёР· СЃРїРёСЃРєР° (РѕРїС‚РёРјРёСЃС‚РёС‡РЅРѕ)
        supportedMessages = supportedMessages.filterNot { it.userKey == key }
        if (selectedPeerKey == key) selectedPeerKey = ""
        val uname = pendingDeleteUsername
        val dname = pendingDeleteName
        pendingDeleteKey = ""
        pendingDeleteName = ""
        pendingDeleteUsername = ""
        scope.launch {
            try {
                repository.supportDelete(key, uname, dname)
            } catch (_: Exception) { }
            reload()
        }
    }

    LaunchedEffect(Unit) {
        reload()
        while (true) {
            delay(2500)
            reload()
        }
    }

    // РЎРѕР·РґР°С‚РµР»СЊ РІРёРґРёС‚ РІСЃРµ РґРёР°Р»РѕРіРё: РіСЂСѓРїРїРёСЂСѓРµРј РѕР±СЂР°С‰РµРЅРёСЏ РїРѕ user_key.
    val ownerDialogs = if (isOwner) {
        supportedMessages
            .filter { it.userKey.isNotBlank() }
            .groupBy { it.userKey }
            .map { (uk, list) ->
                val latest = list.maxByOrNull { it.ts }
                Triple(
                    uk,
                    latest?.displayName?.ifBlank { null } ?: latest?.username?.ifBlank { null } ?: uk,
                    list.maxOfOrNull { it.unreadCount } ?: 0,
                )
            }
            .sortedWith(compareByDescending<Triple<String, String, Int>> { it.third }.thenBy { it.first })
    } else emptyList()
    val activePeerKey = if (isOwner) {
        if (selectedPeerKey.isNotBlank() && ownerDialogs.any { it.first == selectedPeerKey }) selectedPeerKey
        else ownerDialogs.firstOrNull()?.first ?: ""
    } else ""

    val shownMessages = when {
        !isOwner -> supportedMessages
        activePeerKey.isBlank() -> emptyList()
        else -> supportedMessages.filter { it.userKey == activePeerKey }.sortedBy { it.ts }
    }

    // РџСЂРѕРєСЂСѓС‚РєР° РІРЅРёР· Р±РµР· Р°РЅРёРјР°С†РёРё РїСЂРё РїРµСЂРІРѕРј РїРѕРєР°Р·Рµ (С‡С‚РѕР±С‹ СЌРєСЂР°РЅ РЅРµ В«РїСЂС‹РіР°Р»В» РїСЂРё РѕС‚РєСЂС‹С‚РёРё)
    // Рё РїР»Р°РІРЅРѕ вЂ” С‚РѕР»СЊРєРѕ РєРѕРіРґР° РїСЂРёС€Р»Рѕ РЅРѕРІРѕРµ СЃРѕРѕР±С‰РµРЅРёРµ.
    var lastScrolledCount by remember { mutableStateOf(-1) }
    LaunchedEffect(shownMessages.size) {
        if (shownMessages.isNotEmpty() && shownMessages.size != lastScrolledCount) {
            val firstScroll = lastScrolledCount < 0
            lastScrolledCount = shownMessages.size
            try {
                if (firstScroll) listState.scrollToItem(shownMessages.size - 1)
                else listState.animateScrollToItem(shownMessages.size - 1)
            } catch (_: Exception) { }
        }
    }

    // РЎС‚Р°С‚СѓСЃ РІРµСЂРёС„РёРєР°С†РёРё СЃРѕР±РµСЃРµРґРЅРёРєР° (РґР»СЏ РєРЅРѕРїРєРё В«вњ“ Р’С‹РґР°С‚СЊ / СЃРЅСЏС‚СЊ РіР°Р»РѕС‡РєСѓВ»)
    LaunchedEffect(activePeerKey) {
        peerVerified = false
        verifyMessage = ""
        if (isOwner && activePeerKey.isNotBlank()) {
            try {
                val p = repository.userProfile(userKey = activePeerKey)
                if (p != null && p.optBoolean("ok", false)) {
                    peerVerified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false)
                }
            } catch (_: Exception) { }
        }
    }

    fun toggleVerify() {
        if (!isCreator || activePeerKey.isBlank() || verifyBusy) return
        val peer = supportedMessages.firstOrNull { it.userKey == activePeerKey }
        val newState = !peerVerified
        verifyBusy = true
        verifyMessage = ""
        scope.launch {
            try {
                val (resp, ok) = repository.adminVerifyUser(
                    targetUserKey = activePeerKey,
                    username = peer?.username ?: "",
                    displayName = peer?.displayName ?: "",
                    verified = newState,
                )
                if (ok) {
                    peerVerified = newState
                    verifyMessage = if (newState) "Р“Р°Р»РѕС‡РєР° РІС‹РґР°РЅР° вњ“" else "Р“Р°Р»РѕС‡РєР° СЃРЅСЏС‚Р°"
                } else {
                    verifyMessage = Json.get(resp, "error").ifEmpty { "РќРµ СѓРґР°Р»РѕСЃСЊ РёР·РјРµРЅРёС‚СЊ РіР°Р»РѕС‡РєСѓ" }
                }
            } catch (_: Exception) {
                verifyMessage = "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј"
            }
            verifyBusy = false
        }
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || sending) return
        if (isOwner && activePeerKey.isBlank()) return
        sending = true
        scope.launch {
            try {
                val (_, ok) = if (isOwner) {
                    repository.supportReply(activePeerKey, t)
                } else {
                    repository.sendSupportMessage(t, "")
                }
                if (ok) {
                    input = ""
                    reload()
                }
            } catch (_: Exception) { }
            sending = false
        }
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "РџРѕРґРґРµСЂР¶РєР°",
                                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkMain,
                            )
                            Spacer(Modifier.width(5.dp))
                            VerifiedBadge(size = 18.dp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFF22C55E), CircleShape),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "РђР»СЊС‚РЎРІСЏР·СЊ В· РћС‚РІРµС‡Р°РµРј Р±С‹СЃС‚СЂРѕ",
                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "РќР°Р·Р°Рґ", tint = InkMain)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Paper,
                    titleContentColor = InkMain,
                ),
            )
        },
        bottomBar = {
            Surface(color = Paper, shadowElevation = 6.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    // РЎРѕР·РґР°С‚РµР»СЊ: Р±С‹СЃС‚СЂС‹Рµ С€Р°Р±Р»РѕРЅС‹ РѕС‚РІРµС‚Р° РІ 1 РєР»РёРє
                    if (isOwner && isCreator) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CreatorTemplates.forEach { tpl ->
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                                    modifier = Modifier.clickable { send(tpl) },
                                ) {
                                    Text(
                                        tpl,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { if (it.length <= 1000) input = it },
                            placeholder = { Text("РќР°РїРёС€РёС‚Рµ СЃРѕРѕР±С‰РµРЅРёРµ РІ РїРѕРґРґРµСЂР¶РєСѓвЂ¦", color = InkTertiary) },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(20.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = SearchBg,
                                unfocusedContainerColor = SearchBg,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { send(input) },
                            enabled = input.isNotBlank() && !sending,
                        ) {
                            if (sending) {
                                CircularProgressIndicator(
                                    color = RoyalBlue,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Send,
                                    contentDescription = "РћС‚РїСЂР°РІРёС‚СЊ",
                                    tint = if (input.isNotBlank()) RoyalBlue else InkTertiary,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Р‘С‹СЃС‚СЂС‹Рµ С‚РµРјС‹ РѕР±СЂР°С‰РµРЅРёСЏ РІ 1 С‚Р°Рї + РєРѕРјРїР°РєС‚РЅС‹Р№ FAQ (РґР»СЏ РїРѕР»СЊР·РѕРІР°С‚РµР»СЏ)
            if (!isOwner) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickTopics.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { topic ->
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f).clickable {
                                        if (topic.title == "Р—Р°СЏРІРєР° РЅР° РіР°Р»РѕС‡РєСѓ") {
                                            verifyFormOpen = true
                                        } else {
                                            send(topic.prefix)
                                        }
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(topic.emoji, fontSize = 16.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            topic.title,
                                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // РљРѕРјРїР°РєС‚РЅР°СЏ С€С‚РѕСЂРєР° В«Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹ (FAQ)В»
                    Surface(
                        color = SearchBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { faqOpen = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("вќ“", fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹ (FAQ)",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkMain,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text("вЂє", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = InkSecondary)
                        }
                    }
                }
            } else {
                // РЎРѕР·РґР°С‚РµР»СЊ: РѕС‡РµСЂРµРґСЊ РјРѕРґРµСЂР°С†РёРё Р·Р°СЏРІРѕРє РЅР° РіР°Р»РѕС‡РєСѓ + РєРѕРјРїР°РєС‚РЅС‹Р№ FAQ
                Surface(
                    color = RoyalBlue.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp).clickable { verifyFormOpen = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "РњРѕРґРµСЂР°С†РёСЏ РіР°Р»РѕС‡РµРє",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = RoyalBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("вЂє", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = RoyalBlue)
                    }
                }
                Surface(
                    color = SearchBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clickable { faqOpen = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("вќ“", fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹ (FAQ)",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkMain,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("вЂє", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = InkSecondary)
                    }
                }
            }
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)

            // РЎРѕР·РґР°С‚РµР»СЊ: СЃРїРёСЃРѕРє РІСЃРµС… РґРёР°Р»РѕРіРѕРІ РїРѕР»СЊР·РѕРІР°С‚РµР»РµР№ СЃ unread_count
            if (isOwner && ownerDialogs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ownerDialogs.forEach { (uk, name, unread) ->
                        val selected = uk == activePeerKey
                        val peer = supportedMessages.firstOrNull { it.userKey == uk }
                        Surface(
                            color = if (selected) RoyalBlue else RoyalBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(999.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.30f)),
                            modifier = Modifier.clickable { selectedPeerKey = uk },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                if (unread > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFEF4444), CircleShape)
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("$unread", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (isCreator) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "РЈРґР°Р»РёС‚СЊ РѕР±СЂР°С‰РµРЅРёРµ",
                                        tint = if (selected) Color.White else Color(0xFFDC2626),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable {
                                                pendingDeleteKey = uk
                                                pendingDeleteName = name
                                                pendingDeleteUsername = peer?.username ?: ""
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            }

            // РЁР°РїРєР° Р°РєС‚РёРІРЅРѕРіРѕ РґРёР°Р»РѕРіР°: РёРјСЏ РїРѕР»СЊР·РѕРІР°С‚РµР»СЏ + РґРµР№СЃС‚РІРёСЏ СЃРѕР·РґР°С‚РµР»СЏ
            if (isOwner && activePeerKey.isNotBlank()) {
                val activePeer = supportedMessages.firstOrNull { it.userKey == activePeerKey }
                val activeName = ownerDialogs.firstOrNull { it.first == activePeerKey }?.second ?: activePeerKey
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Р”РёР°Р»РѕРі: $activeName",
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            color = InkMain,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        if (isCreator) {
                            // вњ“ Р’С‹РґР°С‚СЊ / СЃРЅСЏС‚СЊ РіР°Р»РѕС‡РєСѓ
                            Surface(
                                color = if (peerVerified) RoyalBlue else RoyalBlue.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable(enabled = !verifyBusy) { toggleVerify() },
                            ) {
                                Text(
                                    if (peerVerified) "вњ“ РЎРЅСЏС‚СЊ РіР°Р»РѕС‡РєСѓ" else "вњ“ Р’С‹РґР°С‚СЊ РіР°Р»РѕС‡РєСѓ",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = if (peerVerified) Color.White else RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            // рџ—‘пёЏ РЈРґР°Р»РёС‚СЊ РѕР±СЂР°С‰РµРЅРёРµ
                            Surface(
                                color = Color(0xFFDC2626).copy(alpha = 0.10f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    pendingDeleteKey = activePeerKey
                                    pendingDeleteName = activeName
                                    pendingDeleteUsername = activePeer?.username ?: ""
                                },
                            ) {
                                Text(
                                    "рџ—‘пёЏ РЈРґР°Р»РёС‚СЊ",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDC2626),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (verifyMessage.isNotBlank()) {
                        Text(
                            verifyMessage,
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                            color = if (verifyMessage.startsWith("Р“Р°Р»РѕС‡РєР°")) Color(0xFF16A34A) else Color(0xFFDC2626),
                            modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                        )
                    }
                }
            }

            // Р–РёРІРѕР№ РґРёР°Р»РѕРі
            if (loading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue)
                }
            } else if (shownMessages.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        ru.neurorodion.altsvyaz.ui.components.SupportAvatar(size = 64, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (isOwner) "РџРѕРєР° РЅРµС‚ РѕР±СЂР°С‰РµРЅРёР№" else "РќР°РїРёС€РёС‚Рµ РЅР°Рј вЂ” РѕС‚РІРµС‚РёРј Р±С‹СЃС‚СЂРѕ",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMain,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isOwner) "РќРѕРІС‹Рµ СЃРѕРѕР±С‰РµРЅРёСЏ РїРѕР»СЊР·РѕРІР°С‚РµР»РµР№ РїРѕСЏРІСЏС‚СЃСЏ Р·РґРµСЃСЊ Р°РІС‚РѕРјР°С‚РёС‡РµСЃРєРё."
                            else "Р’С‹Р±РµСЂРёС‚Рµ С‚РµРјСѓ РІС‹С€Рµ РёР»Рё Р·Р°РґР°Р№С‚Рµ СЃРІРѕР№ РІРѕРїСЂРѕСЃ РІ РїРѕР»Рµ РІРІРѕРґР°.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shownMessages, key = { it.id }) { msg ->
                        val fromSupport = msg.sender == "support"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (fromSupport) Arrangement.Start else Arrangement.End,
                        ) {
                            Surface(
                                color = if (fromSupport) Color.White else RoyalBlue,
                                shadowElevation = if (fromSupport) 2.dp else 0.dp,
                                shape = RoundedCornerShape(
                                    topStart = if (fromSupport) 4.dp else 18.dp,
                                    topEnd = if (fromSupport) 18.dp else 4.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = 18.dp,
                                ),
                                modifier = Modifier.fillMaxWidth(0.86f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (fromSupport) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ru.neurorodion.altsvyaz.ui.components.SupportAvatar(
                                                size = 18,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                "РџРѕРґРґРµСЂР¶РєР°",
                                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                                color = RoyalBlue,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            VerifiedBadge(size = 13.dp)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(
                                        msg.text,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                        color = if (fromSupport) InkMain else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // РЎСЃС‹Р»РєР° РЅР° СЃР°Р№С‚ РІРЅРёР·Сѓ
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_SITE_URL)))
                        } catch (_: Exception) { }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    SUPPORT_SITE_URL,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = RoyalBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    // РџРѕРґС‚РІРµСЂР¶РґРµРЅРёРµ СѓРґР°Р»РµРЅРёСЏ РѕР±СЂР°С‰РµРЅРёСЏ (С‚РѕР»СЊРєРѕ СЃРѕР·РґР°С‚РµР»СЊ)
    if (isCreator && pendingDeleteKey.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { pendingDeleteKey = "" },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("РЈРґР°Р»РёС‚СЊ РѕР±СЂР°С‰РµРЅРёРµ?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "РћР±СЂР°С‰РµРЅРёРµ РїРѕР»СЊР·РѕРІР°С‚РµР»СЏ ${pendingDeleteName.ifBlank { pendingDeleteKey }} Р±СѓРґРµС‚ СѓРґР°Р»РµРЅРѕ РёР· РїРѕРґРґРµСЂР¶РєРё Р±РµР· РІРѕР·РјРѕР¶РЅРѕСЃС‚Рё РІРѕСЃСЃС‚Р°РЅРѕРІР»РµРЅРёСЏ.",
                    color = InkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { deleteDialogNow(pendingDeleteKey) }) {
                    Text("РЈРґР°Р»РёС‚СЊ", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteKey = "" }) {
                    Text("РћС‚РјРµРЅР°", color = InkSecondary)
                }
            },
        )
    }

    // РљРѕРјРїР°РєС‚РЅР°СЏ С€С‚РѕСЂРєР° В«Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹ (FAQ)В»
    if (faqOpen) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { faqOpen = false },
            containerColor = Paper,
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            "Р§Р°СЃС‚С‹Рµ РІРѕРїСЂРѕСЃС‹ (FAQ)",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkMain,
                        )
                    }
                    items(FaqItems) { (q, a) ->
                        Column {
                            Text(
                                q,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InkMain,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                a,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                    item {
                        Button(
                            onClick = { faqOpen = false },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Text("РџРѕРЅСЏС‚РЅРѕ", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // РћС„РёС†РёР°Р»СЊРЅР°СЏ С„РѕСЂРјР° Р·Р°СЏРІРєРё РЅР° РіР°Р»РѕС‡РєСѓ Рё РІРєР»Р°РґРєР° РјРѕРґРµСЂР°С†РёРё РґР»СЏ СЃРѕР·РґР°С‚РµР»СЏ
    if (verifyFormOpen) {
        VerificationCenterSheet(
            repository = repository,
            isCreator = isCreator,
            onDismiss = { verifyFormOpen = false },
        )
    }
}

// ---------------------------------------------------------------------------
// РћС„РёС†РёР°Р»СЊРЅР°СЏ С„РѕСЂРјР° В«Р—Р°СЏРІРєР° РЅР° РіР°Р»РѕС‡РєСѓВ» + В«РњРѕРґРµСЂР°С†РёСЏ РіР°Р»РѕС‡РµРєВ» (СЃРѕР·РґР°С‚РµР»СЊ)
// ---------------------------------------------------------------------------

private data class VerifyRequestItem(
    val id: Int,
    val userKey: String,
    val username: String,
    val displayName: String,
    val targetType: String,
    val targetName: String,
    val category: String,
    val link: String,
    val comment: String,
    val status: String,
    val statusLabel: String,
    val rejectReason: String,
    val targetVerified: Boolean = false,
)

private fun parseVerifyRequests(obj: org.json.JSONObject?): List<VerifyRequestItem> {
    val arr = obj?.optJSONArray("requests") ?: return emptyList()
    val out = mutableListOf<VerifyRequestItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        out.add(
            VerifyRequestItem(
                id = o.optInt("id", 0),
                userKey = o.optString("user_key", ""),
                username = o.optString("username", ""),
                displayName = o.optString("display_name", ""),
                targetType = o.optString("target_type", "profile"),
                targetName = o.optString("target_name", ""),
                category = o.optString("category", ""),
                link = o.optString("link", ""),
                comment = o.optString("comment", ""),
                status = o.optString("status", "pending"),
                statusLabel = o.optString("status_label", "РќР° РјРѕРґРµСЂР°С†РёРё"),
                rejectReason = o.optString("reject_reason", ""),
                targetVerified = o.optBoolean("target_verified", false),
            )
        )
    }
    return out
}

private val VerifyCategories = listOf(
    "Р‘Р»РѕРіРµСЂ Рё Р°РІС‚РѕСЂ",
    "РЎРњР",
    "Р‘СЂРµРЅРґ / РєРѕРјРїР°РЅРёСЏ",
    "РџСѓР±Р»РёС‡РЅР°СЏ Р»РёС‡РЅРѕСЃС‚СЊ",
    "РЎРѕРѕР±С‰РµСЃС‚РІРѕ",
    "Р”СЂСѓРіРѕРµ",
)

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun VerificationCenterSheet(
    repository: NetworkRepository,
    isCreator: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tab by remember { mutableStateOf(0) } // 0 вЂ” РјРѕСЏ Р·Р°СЏРІРєР°, 1 вЂ” РјРѕРґРµСЂР°С†РёСЏ РіР°Р»РѕС‡РµРє (СЃРѕР·РґР°С‚РµР»СЊ)
    var loading by remember { mutableStateOf(true) }
    var myRequests by remember { mutableStateOf<List<VerifyRequestItem>>(emptyList()) }
    var verified by remember { mutableStateOf(false) }
    var loadedOnce by remember { mutableStateOf(false) }

    var targetType by remember { mutableStateOf("profile") }
    var category by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var targetName by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf("") }
    var formMessage by remember { mutableStateOf("") }

    var modRequests by remember { mutableStateOf<List<VerifyRequestItem>>(emptyList()) }
    var modLoading by remember { mutableStateOf(false) }
    var modError by remember { mutableStateOf("") }
    var busyId by remember { mutableStateOf(0) }
    var rejectTarget by remember { mutableStateOf<VerifyRequestItem?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    suspend fun reloadMy() {
        loading = true
        try {
            val resp = repository.myVerificationRequests()
            if (resp != null && resp.optBoolean("ok", false)) {
                val list = parseVerifyRequests(resp)
                myRequests = list
                verified = resp.optBoolean("verified", false) || resp.optBoolean("is_verified", false)
                val latest = list.firstOrNull()
                if (latest != null && !loadedOnce) {
                    targetType = latest.targetType.ifEmpty { "profile" }
                    if (category.isBlank()) category = latest.category
                    if (link.isBlank()) link = latest.link
                    if (targetName.isBlank()) targetName = latest.targetName
                    if (comment.isBlank()) comment = latest.comment
                    loadedOnce = true
                }
            } else {
                myRequests = emptyList()
            }
        } catch (_: Exception) {
            myRequests = emptyList()
        }
        loading = false
    }

    suspend fun reloadMod() {
        if (!isCreator) return
        modLoading = true
        modError = ""
        try {
            val resp = repository.adminVerificationList("all")
            if (resp != null && resp.optBoolean("ok", false)) {
                modRequests = parseVerifyRequests(resp)
            } else {
                modRequests = emptyList()
                modError = Json.get(resp, "error").ifEmpty { "РќРµ СѓРґР°Р»РѕСЃСЊ Р·Р°РіСЂСѓР·РёС‚СЊ Р·Р°СЏРІРєРё" }
            }
        } catch (_: Exception) {
            modRequests = emptyList()
            modError = "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј"
        }
        modLoading = false
    }

    LaunchedEffect(Unit) {
        reloadMy()
        if (isCreator) reloadMod()
    }
    LaunchedEffect(tab) {
        if (tab == 1 && isCreator) reloadMod()
    }

    fun approve(req: VerifyRequestItem) {
        if (busyId != 0) return
        busyId = req.id
        scope.launch {
            try {
                val (resp, ok) = repository.adminReviewVerification(req.id, true)
                if (ok) {
                    android.widget.Toast.makeText(context, "Р“Р°Р»РѕС‡РєР° РІС‹РґР°РЅР° вњ“", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        Json.get(resp, "error").ifEmpty { "РќРµ СѓРґР°Р»РѕСЃСЊ РѕРґРѕР±СЂРёС‚СЊ Р·Р°СЏРІРєСѓ" },
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј", android.widget.Toast.LENGTH_SHORT).show()
            }
            busyId = 0
            reloadMod()
            reloadMy()
        }
    }

    fun reject(req: VerifyRequestItem, reason: String) {
        if (busyId != 0) return
        busyId = req.id
        scope.launch {
            try {
                val (resp, ok) = repository.adminReviewVerification(req.id, false, reason)
                if (ok) {
                    android.widget.Toast.makeText(context, "Р—Р°СЏРІРєР° РѕС‚РєР»РѕРЅРµРЅР°", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        Json.get(resp, "error").ifEmpty { "РќРµ СѓРґР°Р»РѕСЃСЊ РѕС‚РєР»РѕРЅРёС‚СЊ Р·Р°СЏРІРєСѓ" },
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј", android.widget.Toast.LENGTH_SHORT).show()
            }
            busyId = 0
            rejectTarget = null
            rejectReason = ""
            reloadMod()
            reloadMy()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Paper,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "РћС„РёС†РёР°Р»СЊРЅР°СЏ РіР°Р»РѕС‡РєР°",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                    )
                    Text(
                        "Р—Р°СЏРІРєР° РЅР° РІРµСЂРёС„РёРєР°С†РёСЋ РїСЂРѕС„РёР»СЏ РёР»Рё РєР°РЅР°Р»Р°",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                }
                Surface(
                    color = SearchBg,
                    shape = CircleShape,
                    modifier = Modifier.clickable { onDismiss() },
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Р—Р°РєСЂС‹С‚СЊ",
                        tint = InkSecondary,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
            }

            if (isCreator) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tabs = listOf("РњРѕСЏ Р·Р°СЏРІРєР°", "РњРѕРґРµСЂР°С†РёСЏ РіР°Р»РѕС‡РµРє")
                    tabs.forEachIndexed { index, label ->
                        val selected = tab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { tab = index }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (tab == 0 || !isCreator) {
                // ---------- РњРѕСЏ Р·Р°СЏРІРєР°: СЃС‚Р°С‚СѓСЃ Рё РѕС„РёС†РёР°Р»СЊРЅР°СЏ С„РѕСЂРјР° ----------
                val latest = myRequests.firstOrNull()
                if (verified) {
                    Surface(
                        color = Color(0xFF16A34A).copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "РЎРёРЅСЏСЏ РіР°Р»РѕС‡РєР° Р°РєС‚РёРІРЅР° вњ“",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF16A34A),
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Р’Р°С€ РїСЂРѕС„РёР»СЊ РѕС„РёС†РёР°Р»СЊРЅРѕ РїРѕРґС‚РІРµСЂР¶РґС‘РЅ. Р“Р°Р»РѕС‡РєР° РѕС‚РѕР±СЂР°Р¶Р°РµС‚СЃСЏ СЂСЏРґРѕРј СЃ РёРјРµРЅРµРј Рё РІ С‡Р°С‚Р°С….",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (latest != null) {
                    val status = latest.status
                    val statusColor = when (status) {
                        "approved" -> Color(0xFF16A34A)
                        "rejected" -> Color(0xFFDC2626)
                        else -> Color(0xFFF59E0B)
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "РЎС‚Р°С‚СѓСЃ Р·Р°СЏРІРєРё: ${latest.statusLabel}",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "РўРёРї: ${if (latest.targetType == "channel") "РљР°РЅР°Р»" else "РџСЂРѕС„РёР»СЊ"}" +
                                    (if (latest.targetName.isNotBlank()) " В· ${latest.targetName}" else "") +
                                    (if (latest.category.isNotBlank()) " В· ${latest.category}" else ""),
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                            if (latest.link.isNotBlank()) {
                                Text(
                                    latest.link,
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = RoyalBlue,
                                    maxLines = 2,
                                )
                            }
                            if (status == "rejected" && latest.rejectReason.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "РџСЂРёС‡РёРЅР°: ${latest.rejectReason}",
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDC2626),
                                )
                            }
                            if (status == "pending") {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Р—Р°СЏРІРєР° СѓР¶Рµ РІ РѕС‡РµСЂРµРґРё РјРѕРґРµСЂР°С†РёРё. РњРѕР¶РЅРѕ РѕР±РЅРѕРІРёС‚СЊ РґР°РЅРЅС‹Рµ Рё РѕС‚РїСЂР°РІРёС‚СЊ РїРѕРІС‚РѕСЂРЅРѕ.",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = InkTertiary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                } else if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Р—Р°РіСЂСѓР¶Р°РµРј СЃС‚Р°С‚СѓСЃ Р·Р°СЏРІРєРёвЂ¦", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // РўРёРї РїРѕРґС‚РІРµСЂР¶РґРµРЅРёСЏ
                Text(
                    "Р§С‚Рѕ РїРѕРґС‚РІРµСЂР¶РґР°РµРј",
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("profile" to "РџСЂРѕС„РёР»СЊ", "channel" to "РљР°РЅР°Р»").forEach { (value, label) ->
                        val selected = targetType == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { targetType = value }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
                if (targetType == "channel") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = { targetName = it.take(100) },
                        label = { Text("РќР°Р·РІР°РЅРёРµ РєР°РЅР°Р»Р°") },
                        placeholder = { Text("РЅР°РїСЂРёРјРµСЂ, В«РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІРѕСЃС‚РёВ»", color = InkTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "РљР°С‚РµРіРѕСЂРёСЏ",
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VerifyCategories.forEach { cat ->
                        val selected = category == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { category = cat }
                                .padding(horizontal = 13.dp, vertical = 9.dp),
                        ) {
                            Text(
                                cat,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it.take(400) },
                    label = { Text("РЎСЃС‹Р»РєР°-РїРѕРґС‚РІРµСЂР¶РґРµРЅРёРµ") },
                    placeholder = { Text("https://вЂ¦", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(500) },
                    label = { Text("РљРѕРјРјРµРЅС‚Р°СЂРёР№ РґР»СЏ РјРѕРґРµСЂР°С‚РѕСЂР°") },
                    placeholder = { Text("РќРµРѕР±СЏР·Р°С‚РµР»СЊРЅРѕ: СЂР°СЃСЃРєР°Р¶РёС‚Рµ Рѕ СЃРµР±Рµ РёР»Рё РєР°РЅР°Р»Рµ", color = InkTertiary) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (submitting) return@Button
                        formError = ""
                        formMessage = ""
                        if (category.isBlank()) {
                            formError = "Р’С‹Р±РµСЂРёС‚Рµ РєР°С‚РµРіРѕСЂРёСЋ"
                            return@Button
                        }
                        if (link.isBlank()) {
                            formError = "РЈРєР°Р¶РёС‚Рµ СЃСЃС‹Р»РєСѓ-РїРѕРґС‚РІРµСЂР¶РґРµРЅРёРµ"
                            return@Button
                        }
                        if (targetType == "channel" && targetName.isBlank()) {
                            formError = "РЈРєР°Р¶РёС‚Рµ РЅР°Р·РІР°РЅРёРµ РєР°РЅР°Р»Р°"
                            return@Button
                        }
                        submitting = true
                        scope.launch {
                            try {
                                val (resp, ok) = repository.applyVerification(
                                    targetType = targetType,
                                    category = category,
                                    link = link,
                                    targetName = if (targetType == "channel") targetName else "",
                                    comment = comment,
                                )
                                if (ok) {
                                    formMessage = "Р—Р°СЏРІРєР° РѕС‚РїСЂР°РІР»РµРЅР° РЅР° РјРѕРґРµСЂР°С†РёСЋ"
                                    android.widget.Toast.makeText(context, "Р—Р°СЏРІРєР° РѕС‚РїСЂР°РІР»РµРЅР° РЅР° РјРѕРґРµСЂР°С†РёСЋ", android.widget.Toast.LENGTH_SHORT).show()
                                    reloadMy()
                                } else {
                                    formError = Json.get(resp, "error").ifEmpty { "РќРµ СѓРґР°Р»РѕСЃСЊ РѕС‚РїСЂР°РІРёС‚СЊ Р·Р°СЏРІРєСѓ" }
                                }
                            } catch (_: Exception) {
                                formError = "РќРµС‚ СЃРІСЏР·Рё СЃ СЃРµСЂРІРµСЂРѕРј"
                            }
                            submitting = false
                        }
                    },
                    enabled = !submitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    if (submitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("РћС‚РїСЂР°РІРёС‚СЊ Р·Р°СЏРІРєСѓ РЅР° РїСЂРѕРІРµСЂРєСѓ", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                if (formError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(formError, color = Color(0xFFDC2626), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                }
                if (formMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(formMessage, color = Color(0xFF16A34A), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            } else {
                // ---------- РњРѕРґРµСЂР°С†РёСЏ РіР°Р»РѕС‡РµРє (СЃРѕР·РґР°С‚РµР»СЊ) ----------
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Р—Р°СЏРІРєРё РЅР° РіР°Р»РѕС‡РєСѓ",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMain,
                        modifier = Modifier.weight(1f),
                    )
                    val pendingCount = modRequests.count { it.status == "pending" }
                    Text(
                        "РќР° РјРѕРґРµСЂР°С†РёРё: $pendingCount",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = if (pendingCount > 0) Color(0xFFF59E0B) else InkTertiary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (modLoading && modRequests.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                } else if (modError.isNotBlank() && modRequests.isEmpty()) {
                    Text(modError, color = Color(0xFFDC2626), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                } else if (modRequests.isEmpty()) {
                    Text(
                        "Р—Р°СЏРІРѕРє РЅР° РіР°Р»РѕС‡РєСѓ РїРѕРєР° РЅРµС‚",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    modRequests.forEach { req ->
                        val statusColor = when (req.status) {
                            "approved" -> Color(0xFF16A34A)
                            "rejected" -> Color(0xFFDC2626)
                            else -> Color(0xFFF59E0B)
                        }
                        Surface(
                            color = SearchBg,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        req.displayName.ifBlank { req.username.ifBlank { req.userKey } },
                                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkMain,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            req.statusLabel,
                                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (req.username.isNotBlank()) {
                                    Text(
                                        "@${req.username}",
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    "РўРёРї: ${if (req.targetType == "channel") "РљР°РЅР°Р»" else "РџСЂРѕС„РёР»СЊ"}" +
                                        (if (req.targetName.isNotBlank()) " В· ${req.targetName}" else ""),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = InkMain,
                                )
                                if (req.category.isNotBlank()) {
                                    Text(
                                        "РљР°С‚РµРіРѕСЂРёСЏ: ${req.category}",
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = InkMain,
                                    )
                                }
                                if (req.link.isNotBlank()) {
                                    Text(
                                        req.link,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = RoyalBlue,
                                        maxLines = 2,
                                    )
                                }
                                if (req.comment.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        req.comment,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                                if (req.status == "rejected" && req.rejectReason.isNotBlank()) {
                                    Text(
                                        "РџСЂРёС‡РёРЅР° РѕС‚РєР°Р·Р°: ${req.rejectReason}",
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFDC2626),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { approve(req) },
                                    enabled = busyId == 0 || busyId == req.id,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                ) {
                                    if (busyId == req.id) {
                                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text(
                                            "вњ“ РћРґРѕР±СЂРёС‚СЊ Рё РІС‹РґР°С‚СЊ РіР°Р»РѕС‡РєСѓ",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        if (busyId == 0) {
                                            rejectTarget = req
                                            rejectReason = ""
                                        }
                                    },
                                    enabled = busyId == 0,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626).copy(alpha = 0.12f),
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                ) {
                                    Text(
                                        "вњ• РћС‚РєР»РѕРЅРёС‚СЊ",
                                        color = Color(0xFFDC2626),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // РџСЂРёС‡РёРЅР° РѕС‚РєР»РѕРЅРµРЅРёСЏ Р·Р°СЏРІРєРё
    val rt = rejectTarget
    if (rt != null) {
        AlertDialog(
            onDismissRequest = { if (busyId == 0) { rejectTarget = null; rejectReason = "" } },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("РћС‚РєР»РѕРЅРёС‚СЊ Р·Р°СЏРІРєСѓ?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Р—Р°СЏРІРёС‚РµР»СЊ: ${rt.displayName.ifBlank { rt.username.ifBlank { rt.userKey } }}. РЈРєР°Р¶РёС‚Рµ РїСЂРёС‡РёРЅСѓ РѕС‚РєР°Р·Р° вЂ” РѕРЅР° РѕС‚РѕР±СЂР°Р·РёС‚СЃСЏ РІ СЃС‚Р°С‚СѓСЃРµ Р·Р°СЏРІРєРё.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it.take(300) },
                        placeholder = { Text("РќР°РїСЂРёРјРµСЂ: РЅРµРґРѕСЃС‚Р°С‚РѕС‡РЅРѕ РґР°РЅРЅС‹С… РґР»СЏ РїРѕРґС‚РІРµСЂР¶РґРµРЅРёСЏ", color = InkTertiary) },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = rejectReason.trim().ifEmpty { "РќРµ СЃРѕРѕС‚РІРµС‚СЃС‚РІСѓРµС‚ РєСЂРёС‚РµСЂРёСЏРј РІРµСЂРёС„РёРєР°С†РёРё" }
                        rejectTarget = null
                        reject(rt, reason)
                    },
                    enabled = busyId == 0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("РћС‚РєР»РѕРЅРёС‚СЊ", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (busyId == 0) { rejectTarget = null; rejectReason = "" } }) {
                    Text("РћС‚РјРµРЅР°", color = InkSecondary)
                }
            },
        )
    }
}
