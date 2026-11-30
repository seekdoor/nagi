package dev.nagi.app.ui.post

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.nagi.app.ui.components.PageTurnCapsule
import dev.nagi.app.ui.components.frostedCapsuleBackdrop
import dev.nagi.app.ui.components.nagiPressFeedback
import dev.nagi.app.ui.components.NagiIcons
import dev.nagi.app.ui.components.ProgressiveBlurScaffold
import dev.nagi.app.ui.theme.LocalNagiEink
import dev.nagi.app.ui.theme.NagiThemeTokens
import dev.nagi.app.ui.theme.Space

@Composable
internal fun ReaderScaffold(
    onReply: () -> Unit,
    scrollInProgress: Boolean,
    modifier: Modifier = Modifier,
    turnEnabled: Boolean = false,
    onPageDown: () -> Unit = {},
    onPageUp: () -> Unit = {},
    topBar: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    ProgressiveBlurScaffold(
        modifier = modifier,
        topBar = topBar,
        bottomEdgeBlur = false,
        bottomBar = {
            val eink = LocalNagiEink.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.lg, end = Space.lg, bottom = Space.lg)
                    .testTag("reader-reply-slot"),
                horizontalAlignment = Alignment.End,
            ) {
                if (eink) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PageTurnCapsule(
                            enabled = turnEnabled,
                            onPageDown = onPageDown,
                            onPageUp = onPageUp,
                            tag = "reader-page-turn-button-left",
                        )
                        PageTurnCapsule(
                            enabled = turnEnabled,
                            onPageDown = onPageDown,
                            onPageUp = onPageUp,
                            tag = "reader-page-turn-button",
                        )
                    }
                    Spacer(Modifier.height(Space.sm))
                }
                ReaderReplyCapsule(
                    onReply,
                    visible = !scrollInProgress,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        },
        content = content,
    )
}

@Composable
private fun ReaderReplyCapsule(onReply: () -> Unit, visible: Boolean, modifier: Modifier = Modifier) {
    val colors = NagiThemeTokens.colors
    val eink = LocalNagiEink.current
    val effectiveVisible = visible || eink
    val opacity by animateFloatAsState(
        targetValue = if (effectiveVisible) 1f else 0f,
        animationSpec = if (eink) snap(0) else tween(if (visible) 180 else 120),
        label = "reader-reply-opacity",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val action = if (effectiveVisible) {
        Modifier
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onReply,
            )
            .semantics { contentDescription = "回复帖子" }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer { alpha = opacity }
            .then(action),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 42.dp)
                .nagiPressFeedback(
                    interactionSource = interactionSource,
                    enabled = effectiveVisible,
                    pressedScale = 0.94f,
                    shape = CircleShape,
                )
                .frostedCapsuleBackdrop(colors.frostedChrome, CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = NagiIcons.Reply,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.goldText,
            )
            Text(
                text = "回复",
                modifier = Modifier.clearAndSetSemantics { },
                style = NagiThemeTokens.typography.capsuleButton,
                color = colors.goldText,
            )
        }
    }
}
