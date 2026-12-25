package ru.neurorodion.altsvyaz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Официальная синяя галочка верификации АльтСвязь.
 * Используется рядом с названием «Поддержка», в профилях и списках чатов.
 */
@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = Color(0xFF1A6DFF),
    onLightChip: Boolean = false,
) {
    if (onLightChip) {
        Box(
            modifier = modifier
                .size(size + 4.dp)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Официально подтверждён",
                tint = tint,
                modifier = Modifier.size(size),
            )
        }
    } else {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Официально подтверждён",
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}
