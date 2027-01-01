package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.icons.SfIcons
import dev.chrisbanes.haze.HazeState

/** A unique queue result, so repeating the same action restarts its lifetime. */
data class QueueActionNotice(
    val id: Int,
    val message: String,
)

/**
 * Brief confirmation floating above the mini player, in the iOS 26 language of
 * the album family: a small centred pill sized by its content — not a third
 * full-width bar stacked on the mini player and the nav bar. Its material is
 * the family's own ([editorMaterial]): solid tinted on Android 11 and below
 * (the page colour when [pageBar] carries one), blur on 12+, liquid glass
 * when that is on. The tone sits one step off the bars below so it reads as a
 * temporary visitor over a fixed base. The undo variant inside the queue is
 * the same pill; only the action differs.
 */
@Composable
fun QueueActionNoticeHost(
    notice: QueueActionNotice?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    pageBar: PageBarColors? = null,
) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val onPage = pageBar != null && pageBar.presence > 0.01f
    // One step off the base bars: on the album page the container lifted
    // toward its ink; elsewhere the theme's raised surface. Either way the
    // pill never matches the mini player under it.
    val solid = if (onPage) {
        lerp(pageBar.container, pageBar.title, 0.10f)
    } else {
        scheme.surfaceContainerHigh
    }
    val ink = if (onPage) pageBar.title else scheme.onSurface
    val edge = if (onPage) pageBar.edge else ink.copy(alpha = 0.14f)
    val shape = RoundedCornerShape(percent = 50)

    AnimatedContent(
        targetState = notice,
        transitionSpec = {
            if (reduceAnimation) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val enterSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 380f)
                val exitSpring = spring<Float>(dampingRatio = 0.92f, stiffness = 420f)
                (fadeIn(enterSpring) +
                    slideInVertically(spring(dampingRatio = 0.78f, stiffness = 380f)) { height -> height / 3 } +
                    scaleIn(
                        animationSpec = enterSpring,
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(0.5f, 1f),
                    )) togetherWith
                    (fadeOut(exitSpring) +
                        slideOutVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) { height -> height / 3 } +
                        scaleOut(
                            animationSpec = exitSpring,
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 1f),
                        ))
            }
        },
        contentKey = { it?.id },
        label = "queueActionNotice",
        modifier = modifier.fillMaxWidth(),
    ) { current ->
        if (current != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    // Clear air between the visitor and the mini player, so
                    // the two never read as one stacked bar.
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .shadow(12.dp, shape)
                        .editorMaterial(
                            shape = shape,
                            solidColor = solid,
                            edgeColor = edge,
                            edgeWidth = 1.dp,
                            hazeState = hazeState,
                            tintColor = solid,
                        )
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .heightIn(min = 44.dp)
                        .padding(start = 16.dp, end = if (actionLabel != null) 6.dp else 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = SfIcons.CheckmarkCircleFill,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ink,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 10.dp),
                    )
                    if (actionLabel != null && onAction != null) {
                        Spacer(Modifier.width(4.dp))
                        TextButton(onClick = onAction) {
                            Text(
                                actionLabel,
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
