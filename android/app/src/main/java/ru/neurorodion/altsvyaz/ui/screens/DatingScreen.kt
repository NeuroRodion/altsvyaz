package ru.neurorodion.altsvyaz.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.DatingProfile
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.theme.AltPalette
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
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
import ru.neurorodion.altsvyaz.ui.theme.paletteFor

private val AgeFilters = listOf(
    "all" to "18–60+",
    "18-25" to "18–25",
    "26-35" to "26–35",
    "36-45" to "36–45",
    "46-60" to "46–60",
    "60+" to "60+",
)

private val GenderFilters = listOf(
    "all" to "Все",
    "female" to "Девушки",
    "male" to "Парни",
)

private fun ageRangeFor(key: String): Pair<Int?, Int?> = when (key) {
    "18-25" -> 18 to 25
    "26-35" -> 26 to 35
    "36-45" -> 36 to 45
    "46-60" -> 46 to 60
    "60+" -> 60 to 120
    else -> null to null
}

private val ReportReasons = listOf(
    "Спам или реклама",
    "Оскорбления или агрессия",
    "Недостоверная анкета",
    "Другое",
)

// Фирменная синяя гамма карточек анкет (#1A6DFF → #0D55D8 и мягкие голубые оттенки).
private val HeroGradients = listOf(
    listOf(Color(0xFF1A6DFF), Color(0xFF0D55D8)),
    listOf(Color(0xFF0B3DA8), Color(0xFF1A6DFF)),
    listOf(Color(0xFF2563EB), Color(0xFF38BDF8)),
    listOf(Color(0xFF0D55D8), Color(0xFF60A5FA)),
    listOf(Color(0xFF1E40AF), Color(0xFF3B82F6)),
)

/**
 * «Знакомства 18+»: стопка панорамных карточек с настоящим свайпом пальцем.
 *
 * Шапка: заголовок «Знакомства 18+» и две кнопки-иконки — «Моя анкета» (редактор 18+)
 * и «Фильтры» (нижняя шторка: пол, возраст, город).
 * В центре (~80% высоты экрана): стопка карточек RoundedCornerShape(28.dp). Текущая карточка
 * тянется пальцем влево/вправо (pointerInput + detectDragGestures + Animatable), плавно
 * поворачивается (rotationZ = offsetX / 25f) и показывает штамп «❤️ СИМПАТИЯ» / «✕ ПРОПУСК».
 * Внизу по центру — кнопки «✕ Пропустить», «💬 Написать», «❤️ Лайк».
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DatingScreen(
    session: Session,
    repository: NetworkRepository,
    onOpenChat: (code: String, title: String) -> Unit = { _, _ -> },
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val palette = paletteFor(AltThemeState.mode)

    var showEditor by remember { mutableStateOf(false) }
    var filtersOpen by remember { mutableStateOf(false) }

    // Ограничение только раздела «Знакомства 18+»: создатель никогда не блокируется,
    // чаты и настройки остаются доступны остальным пользователям.
    var datingAgeBlocked by remember(session.username, session.userKey) {
        mutableStateOf(session.isUnderageBlocked && !session.isCreator)
    }
    // Сообщение сервера при отказе в доступе (попытка обхода возраста 18+).
    var restrictedNote by remember { mutableStateOf("") }

    // ---- Моя анкета (редактор 18+) ----
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("female") } // female | male
    var city by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var myProfile by remember { mutableStateOf<DatingProfile?>(null) }
    var myInterests by remember { mutableStateOf<List<String>>(emptyList()) }

    // ---- Фильтры ленты ----
    var filterGender by remember { mutableStateOf("all") } // all | female | male
    var filterAge by remember { mutableStateOf("all") } // all | 18-25 | ... | 60+
    var filterCity by remember { mutableStateOf("") } // "" | "my" | текст

    // ---- Лента ----
    var profiles by remember { mutableStateOf<List<DatingProfile>>(emptyList()) }
    var seenKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var cardResetTick by remember { mutableIntStateOf(0) }

    // ---- Симпатии и жалобы ----
    var likeBusyKey by remember { mutableStateOf("") }
    var mutualProfile by remember { mutableStateOf<DatingProfile?>(null) }
    var reportTarget by remember { mutableStateOf<DatingProfile?>(null) }
    var reportBusy by remember { mutableStateOf(false) }

    fun loadFeed() {
        if (loading) return
        if (datingAgeBlocked && !session.isCreator) return
        loading = true
        errorText = ""
        val g = if (filterGender == "female" || filterGender == "male") filterGender else "all"
        val c = if (filterCity == "my") "my" else filterCity.trim()
        val ages = ageRangeFor(filterAge)
        scope.launch {
            try {
                val (list, mine, ints) = repository.datingFeed(g, c, ages.first, ages.second)
                profiles = list
                if (ints.isNotEmpty()) myInterests = ints
                mine?.let { m ->
                    myProfile = m
                    if (m.interests.isNotEmpty() && myInterests.isEmpty()) myInterests = m.interests
                    if (age.isEmpty() && m.age > 0) age = m.age.toString()
                    if (m.gender == "female" || m.gender == "male") gender = m.gender
                    if (city.isEmpty()) city = m.city
                    if (goal.isEmpty()) goal = m.goal
                    if (bio.isEmpty()) bio = m.bio
                }
                statusText = if (list.isEmpty()) "Пока нет анкет по выбранному фильтру" else ""
            } catch (_: Exception) {
                errorText = "Нет связи с сервером"
            }
            loading = false
        }
    }

    // При смене фильтров сбрасываем просмотренные и перезагружаем ленту.
    LaunchedEffect(filterGender, filterAge, filterCity, datingAgeBlocked) {
        seenKeys = emptySet()
        if (!datingAgeBlocked && session.username.isNotEmpty()) loadFeed()
    }

    // Первое открытие — подгружаем ленту, если ещё пусто.
    LaunchedEffect(Unit) {
        if (!datingAgeBlocked && session.username.isNotEmpty() && profiles.isEmpty() && !loading) {
            loadFeed()
        }
    }

    fun saveMyProfile() {
        val ageNum = age.trim().toIntOrNull() ?: 0
        if (ageNum < 18) {
            // Возраст < 18 навсегда фиксируется на сервере (POST /api/age/flag-underage):
            // сменить его на 18+ без разблокировки создателем будет невозможно.
            errorText = "Знакомства доступны только с 18 лет"
            scope.launch {
                try { repository.flagUnderage() } catch (_: Exception) { }
            }
            return
        }
        if (city.trim().isEmpty()) {
            errorText = "Укажите город"
            return
        }
        errorText = ""
        saving = true
        scope.launch {
            try {
                val (resp, ok) = repository.saveDatingProfile(
                    age = ageNum,
                    gender = gender,
                    city = city.trim(),
                    goal = goal.trim(),
                    bio = bio.trim(),
                    displayName = session.displayName.ifEmpty { session.username },
                )
                if (ok) {
                    statusText = "Анкета сохранена"
                    val p = resp?.optJSONObject("profile")
                    if (p != null) {
                        myProfile = DatingProfile(
                            userKey = Json.get(p, "user_key"),
                            username = Json.get(p, "username"),
                            displayName = Json.get(p, "display_name"),
                            age = p.optInt("age", ageNum),
                            gender = Json.get(p, "gender"),
                            city = Json.get(p, "city"),
                            goal = Json.get(p, "goal"),
                            bio = Json.get(p, "bio"),
                            avatarB64 = Json.get(p, "avatar_b64"),
                            interests = myInterests,
                        )
                    }
                    showEditor = false
                    loadFeed()
                } else {
                    errorText = Json.get(resp, "error").ifEmpty { "Не удалось сохранить анкету" }
                }
            } catch (_: Exception) {
                errorText = "Нет связи с сервером"
            }
            saving = false
        }
    }

    fun sendLike(profile: DatingProfile) {
        if (likeBusyKey.isNotEmpty()) return
        likeBusyKey = profile.userKey
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            try {
                // POST /api/dating/like — отправка симпатии.
                val resp = repository.datingLike(profile.userKey)
                if (resp != null && resp.optBoolean("ok", false)) {
                    seenKeys = seenKeys + profile.userKey
                    if (resp.optBoolean("mutual", false)) {
                        mutualProfile = profile
                    } else {
                        Toast.makeText(context, "❤️ Симпатия отправлена", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // Возвращаем карточку на место, если сервер не принял симпатию.
                    cardResetTick++
                    val err = Json.get(resp, "error").ifEmpty { "Не удалось отправить симпатию" }
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                cardResetTick++
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
            likeBusyKey = ""
        }
    }

    fun skipProfile(profile: DatingProfile) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        seenKeys = seenKeys + profile.userKey
    }

    fun openChatWith(profile: DatingProfile) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        seenKeys = seenKeys + profile.userKey
        val code = profile.friendCode.ifEmpty { profile.userKey }
        val title = profile.displayName.ifEmpty { profile.username }.ifEmpty { "Диалог" }
        onOpenChat(code, title)
    }

    fun sendReport(profile: DatingProfile, reason: String) {
        if (reportBusy) return
        reportBusy = true
        scope.launch {
            try {
                val (_, ok) = repository.datingReport(profile.userKey, reason)
                if (ok) {
                    seenKeys = seenKeys + profile.userKey
                    Toast.makeText(context, "Жалоба отправлена, анкета скрыта", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Не удалось отправить жалобу", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
            reportBusy = false
            reportTarget = null
        }
    }

    val visibleProfiles = remember(profiles, seenKeys) {
        profiles.filter { it.userKey.isNotEmpty() && it.userKey !in seenKeys }
    }
    val currentProfile = visibleProfiles.firstOrNull()
    val nextProfiles = remember(visibleProfiles) { visibleProfiles.drop(1).take(2) }
    val myInterestSet = remember(myInterests) { myInterests.map { it.lowercase() }.toSet() }
    val activeFilterCount = (if (filterGender != "all") 1 else 0) +
        (if (filterAge != "all") 1 else 0) +
        (if (filterCity.isNotBlank()) 1 else 0)

    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        if (datingAgeBlocked && !session.isCreator) {
            DatingAgeRestrictedScreen(
                palette = palette,
                note = restrictedNote,
                onConfirmAdult = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    // Проверяем на сервере: если возраст < 18 уже зафиксирован
                    // (age_underage_flagged == 1 и нет разблокировки создателем),
                    // доступ жёстко отклоняется, а создатель получает сигнал в «Поддержку».
                    scope.launch {
                        try {
                            val resp = repository.datingFeedJson()
                            if (resp.optBoolean("ok", false) && !resp.optBoolean("age_blocked", false)) {
                                session.clearAgeBlock()
                                datingAgeBlocked = false
                                restrictedNote = ""
                                loadFeed()
                            } else {
                                datingAgeBlocked = true
                                session.isUnderageBlocked = true
                                restrictedNote = Json.get(resp, "error").ifEmpty {
                                    "Доступ в раздел «Знакомства 18+» ограничен: ранее указанный возраст до 18 лет."
                                }
                            }
                        } catch (_: Exception) {
                            restrictedNote = "Нет связи с сервером. Попробуйте позже."
                        }
                    }
                },
            )
            return@Surface
        }
        AnimatedContent(
            targetState = showEditor,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(260)) { it } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(200)) { it } + fadeOut(tween(160)))
                }
            },
            label = "dating-feed-editor",
        ) { editing ->
            if (editing) {
                DatingProfileEditor(
                    palette = palette,
                    age = age,
                    onAge = { age = it },
                    gender = gender,
                    onGender = { gender = it },
                    city = city,
                    onCity = { city = it },
                    goal = goal,
                    onGoal = { goal = it },
                    bio = bio,
                    onBio = { bio = it },
                    myProfile = myProfile,
                    session = session,
                    saving = saving,
                    errorText = errorText,
                    statusText = statusText,
                    onBack = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showEditor = false
                    },
                    onSave = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        saveMyProfile()
                    },
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // ===== Шапка: заголовок + две аккуратные кнопки-иконки =====
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Знакомства 18+",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        HeaderIconButton(
                            icon = Icons.Rounded.Person,
                            description = "Моя анкета",
                            accent = palette.accent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                errorText = ""
                                statusText = ""
                                showEditor = true
                            },
                        )
                        Spacer(Modifier.width(8.dp))
                        HeaderIconButton(
                            icon = Icons.Rounded.Tune,
                            description = "Фильтры",
                            accent = palette.accent,
                            active = activeFilterCount > 0,
                            badge = activeFilterCount,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filtersOpen = true
                            },
                        )
                    }

                    // ===== Центр: стопка карточек (~80% высоты экрана) + кнопки действий =====
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        val cardHeight = (maxHeight * 0.82f).coerceAtMost(maxHeight - 82.dp)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(cardHeight)
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                if (loading && profiles.isEmpty()) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            color = palette.accent,
                                            modifier = Modifier.size(30.dp),
                                            strokeWidth = 2.5.dp,
                                        )
                                    }
                                } else {
                                    AnimatedContent(
                                        targetState = currentProfile,
                                        transitionSpec = {
                                            (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f)) togetherWith
                                                (fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.98f))
                                        },
                                        contentKey = { it?.userKey ?: "empty" },
                                        modifier = Modifier.fillMaxSize(),
                                        label = "dating-hero-card",
                                    ) { profile ->
                                        if (profile == null) {
                                            DatingInviteCard(
                                                palette = palette,
                                                allSeen = profiles.isNotEmpty(),
                                                refreshing = loading,
                                                onRefresh = { loadFeed() },
                                                onCreateProfile = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    errorText = ""
                                                    statusText = ""
                                                    showEditor = true
                                                },
                                            )
                                        } else {
                                            DatingDeck(
                                                profile = profile,
                                                nextProfiles = nextProfiles,
                                                palette = palette,
                                                myInterestSet = myInterestSet,
                                                likeBusy = likeBusyKey == profile.userKey,
                                                resetTick = cardResetTick,
                                                onSkip = { skipProfile(profile) },
                                                onLike = { sendLike(profile) },
                                                onReport = { reportTarget = profile },
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (currentProfile != null) {
                                DatingActionBar(
                                    palette = palette,
                                    likeBusy = likeBusyKey == currentProfile.userKey,
                                    onSkip = { skipProfile(currentProfile) },
                                    onWrite = { openChatWith(currentProfile) },
                                    onLike = { sendLike(currentProfile) },
                                )
                            } else {
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // ===== Шторка «Фильтры»: пол, возраст 18–60+, город =====
    if (filtersOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { filtersOpen = false },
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
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Фильтры",
                        style = AltType.SectionTitle,
                        color = InkMain,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = SearchBg,
                        shape = CircleShape,
                        modifier = Modifier.clickable { filtersOpen = false },
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = InkSecondary,
                            modifier = Modifier.padding(8.dp).size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))

                // Пол
                Text("Кого показать", style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold), color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GenderFilters.forEach { (value, label) ->
                        SelectChip(
                            label = label,
                            selected = filterGender == value,
                            accent = palette.accent,
                            onClick = { filterGender = value },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Возраст 18–60+
                Text("Возраст", style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold), color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AgeFilters.forEach { (value, label) ->
                        SelectChip(
                            label = label,
                            selected = filterAge == value,
                            accent = palette.accent,
                            onClick = { filterAge = value },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Город
                Text("Город", style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold), color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = if (filterCity == "my") "" else filterCity,
                        onValueChange = { filterCity = it.take(60) },
                        placeholder = { Text("Любой город", color = InkTertiary, style = AltType.Caption) },
                        singleLine = true,
                        textStyle = AltType.Body,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    val myCitySelected = filterCity == "my"
                    Surface(
                        color = if (myCitySelected) palette.accent else palette.accent.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { filterCity = if (myCitySelected) "" else "my" },
                    ) {
                        Text(
                            "Мой город",
                            style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (myCitySelected) Color.White else palette.accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = SearchBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).clickable {
                            filterGender = "all"
                            filterAge = "all"
                            filterCity = ""
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Сбросить", color = InkSecondary, fontWeight = FontWeight.SemiBold, style = AltType.Body)
                        }
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            filtersOpen = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.weight(1.4f).height(48.dp),
                    ) {
                        Text("Показать анкеты", color = Color.White, fontWeight = FontWeight.SemiBold, style = AltType.Body, maxLines = 1)
                    }
                }
            }
        }
    }

    // ===== Окно «🎉 Взаимная симпатия!» =====
    val mutual = mutualProfile
    if (mutual != null) {
        AlertDialog(
            onDismissRequest = { mutualProfile = null },
            containerColor = Paper,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    "🎉 Взаимная симпатия!",
                    color = InkMain,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                )
            },
            text = {
                Text(
                    "Вы и ${mutual.displayName.ifEmpty { mutual.username }.ifEmpty { "этот человек" }} симпатизируете друг другу. " +
                        "Начните общение — личный чат защищён сквозным шифрованием E2EE.",
                    color = InkSecondary,
                    style = AltType.Body,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = mutual.friendCode.ifEmpty { mutual.userKey }
                        val title = mutual.displayName.ifEmpty { mutual.username }.ifEmpty { "Диалог" }
                        mutualProfile = null
                        onOpenChat(code, title)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                ) {
                    Text("Написать в E2EE-чат", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mutualProfile = null }) {
                    Text("Продолжить смотреть", color = InkSecondary)
                }
            },
        )
    }

    // ===== Окно «Пожаловаться / Скрыть анкету» =====
    val target = reportTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!reportBusy) reportTarget = null },
            containerColor = Paper,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    "Пожаловаться / Скрыть анкету",
                    color = InkMain,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        "Анкета ${target.displayName.ifEmpty { target.username }.ifEmpty { "пользователя" }} будет скрыта из ленты. Выберите причину жалобы:",
                        color = InkSecondary,
                        style = AltType.Caption,
                    )
                    Spacer(Modifier.height(10.dp))
                    ReportReasons.forEach { reason ->
                        Surface(
                            color = SearchBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(enabled = !reportBusy) { sendReport(target, reason) },
                        ) {
                            Text(
                                reason,
                                style = AltType.Body,
                                color = InkMain,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        seenKeys = seenKeys + target.userKey
                        reportTarget = null
                    },
                ) {
                    Text("Просто скрыть", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }, enabled = !reportBusy) {
                    Text("Отмена", color = InkSecondary)
                }
            },
        )
    }
}

/**
 * Экран ограничения возраста для раздела «Знакомства 18+».
 * Блокирует только этот раздел — чаты и настройки остаются доступны.
 * Кнопка «Я нажал случайно — мне есть 18 лет» позволяет исправить случайное нажатие.
 */
@Composable
private fun DatingAgeRestrictedScreen(
    palette: AltPalette,
    note: String = "",
    onConfirmAdult: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp),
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
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFDC2626),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Раздел «Знакомства 18+» недоступен",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = InkMain,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Раздел «Знакомства 18+» предназначен только для пользователей старше 18 лет. " +
                "Чаты, звонки и настройки по-прежнему доступны.",
            style = AltType.Body,
            color = InkSecondary,
            textAlign = TextAlign.Center,
        )
        if (note.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = note,
                style = AltType.Caption,
                color = Color(0xFFDC2626),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onConfirmAdult,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = "Я нажал случайно — мне есть 18 лет",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = AltType.Body,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Аккуратная круглая кнопка-иконка в шапке. */
@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    description: String,
    accent: Color,
    active: Boolean = false,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    Box {
        Surface(
            color = if (active) accent else accent.copy(alpha = 0.12f),
            shape = CircleShape,
            modifier = Modifier
                .size(42.dp)
                .clickable(onClick = onClick),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = description,
                    tint = if (active) Color.White else accent,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        if (badge > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(17.dp)
                    .background(accent, CircleShape)
                    .border(1.5.dp, Background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("$badge", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Нижняя панель действий: плавающие круглые кнопки «✕» · «★» · «♥». */
@Composable
private fun DatingActionBar(
    palette: AltPalette,
    likeBusy: Boolean,
    onSkip: () -> Unit,
    onWrite: () -> Unit,
    onLike: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FloatingActionButton(
            size = 58.dp,
            background = Paper,
            border = BorderStroke(1.dp, Hairline),
            elevation = 4.dp,
            onClick = onSkip,
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Пропустить",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(26.dp),
            )
        }
        FloatingActionButton(
            size = 48.dp,
            background = Paper,
            border = BorderStroke(1.dp, Hairline),
            elevation = 4.dp,
            onClick = onWrite,
        ) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = "Супер-симпатия",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(22.dp),
            )
        }
        FloatingActionButton(
            size = 58.dp,
            background = palette.accent,
            border = null,
            elevation = 6.dp,
            busy = likeBusy,
            onClick = onLike,
        ) {
            if (likeBusy) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = "Нравится",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun FloatingActionButton(
    size: androidx.compose.ui.unit.Dp,
    background: Color,
    border: BorderStroke?,
    elevation: androidx.compose.ui.unit.Dp,
    busy: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "dating-btn-scale",
    )
    Surface(
        color = background,
        shape = CircleShape,
        border = border,
        shadowElevation = elevation,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !busy,
                onClick = onClick,
            ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** Стопка панорамных карточек: текущая сверху, следующие слегка выглядывают из-за неё. */
@Composable
private fun DatingDeck(
    profile: DatingProfile,
    nextProfiles: List<DatingProfile>,
    palette: AltPalette,
    myInterestSet: Set<String>,
    likeBusy: Boolean,
    resetTick: Int,
    onSkip: () -> Unit,
    onLike: () -> Unit,
    onReport: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Дальние карточки стопки (рисуем снизу вверх).
        for (depth in nextProfiles.indices.reversed()) {
            val p = nextProfiles[depth]
            val scale = 1f - 0.045f * (depth + 1)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationY = (16f * (depth + 1)) * density
                        alpha = if (depth == 0) 0.96f else 0.82f
                    },
            ) {
                DatingCardFace(
                    profile = p,
                    myInterestSet = myInterestSet,
                    onReport = null,
                )
            }
        }
        // Активная карточка с настоящим свайпом пальцем.
        key(profile.userKey, resetTick) {
            SwipeableDatingCard(
                profile = profile,
                palette = palette,
                myInterestSet = myInterestSet,
                likeBusy = likeBusy,
                onSkip = onSkip,
                onLike = onLike,
                onReport = onReport,
            )
        }
    }
}

@Composable
private fun SwipeableDatingCard(
    profile: DatingProfile,
    palette: AltPalette,
    myInterestSet: Set<String>,
    likeBusy: Boolean,
    onSkip: () -> Unit,
    onLike: () -> Unit,
    onReport: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // Animatable для плавного перетаскивания, доводки и полёта карточки за край.
    val offsetX = remember(profile.userKey) { Animatable(0f) }
    val offsetY = remember(profile.userKey) { Animatable(0f) }
    var cardWidth by remember(profile.userKey) { mutableStateOf(1f) }
    var leaving by remember(profile.userKey) { mutableStateOf(false) }
    val threshold = with(density) { 96.dp.toPx() }
    val swipeProgress = (offsetX.value / threshold).coerceIn(-1f, 1f)

    fun settleBack() {
        if (leaving) return
        scope.launch {
            launch {
                offsetX.animateTo(
                    0f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                offsetY.animateTo(
                    0f,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { cardWidth = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                // Плавный наклон карточки при свайпе.
                rotationZ = (offsetX.value / 25f).coerceIn(-20f, 20f)
            }
            .pointerInput(profile.userKey, likeBusy) {
                if (likeBusy) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        if (!leaving) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragCancel = { settleBack() },
                    onDragEnd = {
                        val dx = offsetX.value
                        if (!leaving && dx >= threshold) {
                            leaving = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                offsetX.animateTo(cardWidth * 1.45f, tween(230))
                                offsetY.animateTo(offsetY.value * 1.12f, tween(230))
                                onLike()
                            }
                        } else if (!leaving && dx <= -threshold) {
                            leaving = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                offsetX.animateTo(-cardWidth * 1.45f, tween(230))
                                offsetY.animateTo(offsetY.value * 1.12f, tween(230))
                                onSkip()
                            }
                        } else {
                            settleBack()
                        }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    if (!leaving) {
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                            offsetY.snapTo(offsetY.value + dragAmount.y * 0.22f)
                        }
                    }
                }
            },
    ) {
        DatingCardFace(
            profile = profile,
            myInterestSet = myInterestSet,
            onReport = onReport,
        )

        // Полупрозрачный штамп «❤️ СИМПАТИЯ» при свайпе вправо.
        if (swipeProgress > 0.02f) {
            val a = swipeProgress.coerceIn(0f, 0.95f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 18.dp, top = 22.dp)
                    .graphicsLayer {
                        rotationZ = -12f
                        alpha = a
                    },
            ) {
                Surface(
                    color = Color(0xFF16A34A).copy(alpha = 0.24f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(3.dp, Color(0xFF4ADE80)),
                ) {
                    Text(
                        "♥ НРАВИТСЯ",
                        color = Color(0xFF86EFAC),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Полупрозрачный штамп «✕ ПРОПУСК» при свайпе влево.
        if (swipeProgress < -0.02f) {
            val a = (-swipeProgress).coerceIn(0f, 0.95f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 18.dp, top = 22.dp)
                    .graphicsLayer {
                        rotationZ = 12f
                        alpha = a
                    },
            ) {
                Surface(
                    color = Color(0xFFDC2626).copy(alpha = 0.24f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(3.dp, Color(0xFFFCA5A5)),
                ) {
                    Text(
                        "✕ ПРОПУСК",
                        color = Color(0xFFFECACA),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/** Визуальная часть панорамной карточки анкеты (фото/градиент, имя, город, интересы). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DatingCardFace(
    profile: DatingProfile,
    myInterestSet: Set<String>,
    onReport: (() -> Unit)?,
) {
    val photo = remember(profile.avatarB64) { decodeBase64Image(profile.avatarB64) }
    val gradientBrush = remember(profile.userKey, profile.displayName) {
        val idx = ((profile.userKey.ifEmpty { profile.displayName }.hashCode() % HeroGradients.size) + HeroGradients.size) % HeroGradients.size
        Brush.linearGradient(HeroGradients[idx])
    }
    val commonInterests = remember(profile.interests, myInterestSet) {
        profile.interests.filter { it.lowercase() in myInterestSet }
    }
    val chipsToShow = if (commonInterests.isNotEmpty()) commonInterests else profile.interests

    Surface(
        color = Color(0xFF0B1220),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))) {
            // Крупное фото на всю карточку (или градиентный портрет, если фото нет)
            if (photo != null) {
                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = profile.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(gradientBrush)) {
                    AvatarCircle(
                        seed = profile.displayName.ifEmpty { profile.username },
                        size = 220,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 96.dp)
                            .size(220.dp),
                    )
                }
            }

            // Глубокий тёмный градиент снизу — как в Tinder / VK Знакомствах
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.18f),
                            0.30f to Color.Transparent,
                            0.56f to Color.Black.copy(alpha = 0.55f),
                            0.80f to Color.Black.copy(alpha = 0.88f),
                            1.0f to Color.Black.copy(alpha = 0.98f),
                        )
                    ),
            )

            // Кнопка «Пожаловаться / Скрыть» в правом верхнем углу
            if (onReport != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clickable { onReport() },
                ) {
                    Icon(
                        Icons.Rounded.ReportProblem,
                        contentDescription = "Пожаловаться / Скрыть анкету",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
            }

            // Нижний блок: статус, имя+возраст, город, интересы
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (profile.isOnline) {
                        Text(
                            "● в сети",
                            color = Color(0xFF4ADE80),
                            style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    } else {
                        Text(
                            profile.onlineLabel.ifEmpty { "не в сети" },
                            color = Color.White.copy(alpha = 0.72f),
                            style = AltType.Caption,
                            maxLines = 1,
                        )
                    }
                    if (profile.city.isNotBlank()) {
                        Text(
                            "  ·  ${profile.city}",
                            color = Color.White.copy(alpha = 0.86f),
                            style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        buildString {
                            append(profile.displayName.ifEmpty { profile.username }.ifEmpty { "Пользователь" })
                            if (profile.age > 0) append(", ${profile.age}")
                        },
                        style = AltType.ScreenTitle.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (profile.isVerified || profile.isCreator) {
                        Spacer(Modifier.width(8.dp))
                        VerifiedBadge(
                            size = 22.dp,
                            tint = Color(0xFF1D9BF0),
                            onLightChip = true,
                        )
                    }
                }

                if (profile.goal.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        profile.goal,
                        color = Color.White.copy(alpha = 0.86f),
                        style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        profile.bio,
                        color = Color.White.copy(alpha = 0.90f),
                        style = AltType.Caption,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (chipsToShow.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        chipsToShow.take(6).forEach { tag ->
                            val common = tag.lowercase() in myInterestSet
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (common) Color.White.copy(alpha = 0.92f)
                                        else Color.White.copy(alpha = 0.16f)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    if (common) "✓ $tag" else tag,
                                    color = if (common) Color(0xFF0F172A) else Color.White,
                                    style = AltType.Meta.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Чистый аккуратный экран, когда реальных анкет пользователей пока нет. */
@Composable
private fun DatingInviteCard(
    palette: AltPalette,
    allSeen: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateProfile: () -> Unit,
) {
    // Чистый ровный светлый экран на всю ширину — без серо-белой карточки-рамки.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                if (allSeen) "Анкеты закончились" else "Пока нет анкет",
                style = AltType.SectionTitle,
                color = InkMain,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (allSeen) "Вы посмотрели все анкеты. Загляните позже."
                else "Заполните свою анкету — она появится в ленте для других.",
                style = AltType.Body,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onCreateProfile,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    "Создать свою анкету",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text("Обновить", color = InkSecondary, style = AltType.Caption)
                }
            }
        }
    }
}

/** Экран редактирования своей анкеты 18+. */
@Composable
private fun DatingProfileEditor(
    palette: AltPalette,
    age: String,
    onAge: (String) -> Unit,
    gender: String,
    onGender: (String) -> Unit,
    city: String,
    onCity: (String) -> Unit,
    goal: String,
    onGoal: (String) -> Unit,
    bio: String,
    onBio: (String) -> Unit,
    myProfile: DatingProfile?,
    session: Session,
    saving: Boolean,
    errorText: String,
    statusText: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color.Transparent,
                shape = CircleShape,
                modifier = Modifier.size(44.dp).clickable(onClick = onBack),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = InkMain,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(
                "Моя анкета 18+",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = InkMain,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Surface(
            color = Paper,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).background(palette.accent.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Моя анкета", style = AltType.SectionTitle, color = InkMain)
                        Text(
                            if (myProfile != null && myProfile.age >= 18)
                                "${myProfile.displayName.ifEmpty { session.displayName }}, ${myProfile.age} · ${myProfile.city}"
                            else "Заполните анкету 18+, чтобы вас видели в ленте",
                            style = AltType.Caption,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = age,
                    onValueChange = { onAge(it.filter { ch -> ch.isDigit() }.take(3)) },
                    label = { Text("Возраст (18+)") },
                    placeholder = { Text("например, 25", color = InkTertiary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = age.isNotEmpty() && (age.toIntOrNull() ?: 0) < 18,
                    supportingText = {
                        if (age.isNotEmpty() && (age.toIntOrNull() ?: 0) < 18) {
                            Text("Только с 18 лет", color = Color(0xFFDC2626))
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val options = listOf("female" to "Девушка", "male" to "Парень")
                    options.forEach { (value, label) ->
                        SelectChip(
                            label = label,
                            selected = gender == value,
                            accent = palette.accent,
                            onClick = { onGender(value) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = city,
                    onValueChange = { onCity(it.take(60)) },
                    label = { Text("Город") },
                    placeholder = { Text("например, Москва", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goal,
                    onValueChange = { onGoal(it.take(60)) },
                    label = { Text("Цель знакомства") },
                    placeholder = { Text("общение, дружба, отношения…", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { onBio(it.take(400)) },
                    label = { Text("О себе") },
                    placeholder = { Text("Коротко расскажите о себе", color = InkTertiary) },
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onSave,
                    enabled = !saving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (saving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Сохранить анкету", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                if (errorText.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorText,
                        color = Color(0xFFDC2626),
                        style = AltType.Caption,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (statusText.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        statusText,
                        color = palette.accent,
                        style = AltType.Caption,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Компактная капсула выбора в фильтрах и формах. */
@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent else SearchBg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AltType.Caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) Color.White else InkSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}
