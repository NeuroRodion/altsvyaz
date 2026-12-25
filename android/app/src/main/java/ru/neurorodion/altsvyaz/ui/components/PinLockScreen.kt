package ru.neurorodion.altsvyaz.ui.components

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

/** Доступна ли биометрическая аутентификация на устройстве (API 29+). */
fun isBiometricAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return try {
        val bm = context.getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
        bm?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Exception) {
        false
    }
}

/** Системный запрос биометрии (отпечаток/лицо) на API 28+. */
fun showBiometricPrompt(
    activity: Activity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError("Биометрия недоступна на этом устройстве")
        return
    }
    try {
        val executor = activity.mainExecutor
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Ввести ПИН", executor, { _, _ -> })
            .build()
        prompt.authenticate(CancellationSignal(), executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onError(errString?.toString() ?: "Биометрия отменена")
            }
        })
    } catch (_: Exception) {
        onError("Не удалось запустить биометрию")
    }
}

/** Полноэкранная блокировка при входе: 4-значный ПИН-код + биометрия (если включена). */
@Composable
fun PinLockScreen(
    session: Session,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val biometricAvailable = remember { session.biometricEnabled && isBiometricAvailable(context) }

    fun tryBiometric() {
        val activity = context as? Activity ?: return
        showBiometricPrompt(
            activity = activity,
            title = "Вход в АльтСвязь",
            subtitle = "Подтвердите личность, чтобы открыть чаты",
            onSuccess = { onUnlocked() },
            onError = { /* Пользователь может ввести ПИН-код вручную. */ },
        )
    }

    LaunchedEffect(Unit) {
        if (biometricAvailable) {
            tryBiometric()
        }
    }

    fun submit() {
        if (pin.length == 4) {
            if (session.verifyPin(pin)) {
                onUnlocked()
            } else {
                error = "Неверный код-пароль. Попробуйте ещё раз."
                pin = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(64.dp).background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Введите код-пароль",
                color = InkMain,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Приложение защищено кодом из 4 цифр",
                color = InkSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))

            // Точки ввода
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (i in 0 until 4) {
                    val filled = i < pin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(
                                if (filled) RoyalBlue else InkSecondary.copy(alpha = 0.25f),
                                CircleShape,
                            ),
                    )
                }
            }
            if (error.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = Color(0xFFDC2626), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(26.dp))

            // Цифровая клавиатура
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("bio", "0", "back"),
            )
            for (row in rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (key in row) {
                        when (key) {
                            "bio" -> {
                                if (biometricAvailable) {
                                    IconButton(onClick = { tryBiometric() }, modifier = Modifier.size(66.dp)) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = "Биометрия", tint = RoyalBlue, modifier = Modifier.size(28.dp))
                                    }
                                } else {
                                    Spacer(Modifier.size(66.dp))
                                }
                            }
                            "back" -> {
                                IconButton(
                                    onClick = {
                                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        error = ""
                                    },
                                    modifier = Modifier.size(66.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Стереть", tint = InkSecondary, modifier = Modifier.size(24.dp))
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .background(InkSecondary.copy(alpha = 0.08f), CircleShape)
                                        .clickable {
                                            error = ""
                                            if (pin.length < 4) {
                                                pin += key
                                                if (pin.length == 4) submit()
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(key, color = InkMain, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
