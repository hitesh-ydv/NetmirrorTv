package com.netmirror.netmirrortv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import kotlinx.coroutines.delay

private val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)

object ToastDuration {
    const val SHORT = 3000L
    const val MEDIUM = 5000L
    const val LONG = 8000L
    const val INDEFINITE = 0L
}

/**
 * Simple, premium, and lightweight TV Toast notification.
 * Solid dark card, same look as the watchlist toast. Place it at the top of the screen.
 */
@Composable
fun AppToast(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    durationMs: Long = ToastDuration.MEDIUM,
    visible: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    icon: ImageVector? = Icons.Rounded.WarningAmber,
    accentColor: Color = Color(0xFFE50914),
) {
    var isVisible by remember { mutableStateOf(false) }

    // Inside a NavHost this is the screen's own lifecycle: it is RESUMED only while
    // that screen is the current one.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val isScreenActive = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    // Leaving the screen (e.g. Home -> Search) closes its toast for good.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (isVisible) {
            isVisible = false
            onDismiss?.invoke()
        }
    }

    LaunchedEffect(visible, title, message, isScreenActive) {
        if (visible && isScreenActive) {
            isVisible = true
            if (durationMs > 0) {
                delay(durationMs)
                isVisible = false
                // Let the exit animation finish before the caller removes the toast.
                delay(280)
                onDismiss?.invoke()
            }
        } else {
            isVisible = false
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(tween(320, easing = EmphasizedDecelerate)) { -it } +
                fadeIn(tween(220)),
        exit = slideOutVertically(tween(260)) { -it } + fadeOut(tween(200)),
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(10.dp)

        Row(
            modifier = Modifier
                // Room for the shadow, so the enter/exit animation does not clip it.
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .shadow(12.dp, shape)
                .background(Color(0xFF232323), shape)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
            }

            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NetflixSansFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (message.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = message,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        fontFamily = NetflixSansFontFamily,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}