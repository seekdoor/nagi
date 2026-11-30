package dev.nagi.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.nagi.app.ui.theme.LocalNagiEink
import dev.nagi.app.ui.theme.NagiThemeTokens

// 接近透明的浅白底：尽量让下方帖子/主题内容透出，仅保留少量白底确保黑色箭头在任何内容上仍可辨识。
private val PageTurnBackdropColor = Color.White.copy(alpha = 0.3f)

@Composable
internal fun PageTurnCapsule(
    enabled: Boolean,
    onPageDown: () -> Unit,
    onPageUp: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val colors = NagiThemeTokens.colors
    val eink = LocalNagiEink.current
    if (eink && enabled) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .combinedClickable(
                    onClick = onPageDown,
                    onClickLabel = "向下翻一屏",
                    role = Role.Button,
                    onDoubleClick = onPageUp,
                    interactionSource = interactionSource,
                    indication = null,
                )
                .semantics {
                    contentDescription = "向下翻一屏"
                    customActions = listOf(
                        CustomAccessibilityAction("向上翻一屏") { onPageUp(); true },
                    )
                }
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .nagiPressFeedback(
                        interactionSource = interactionSource,
                        enabled = true,
                        pressedScale = 0.94f,
                        shape = CircleShape,
                    )
                    .clip(CircleShape)
                    .background(PageTurnBackdropColor)
                    .glassRim(shape = CircleShape, customBorderColor = colors.cardBorder)
                    .padding(14.dp),
            ) {
                Icon(
                    imageVector = NagiIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.goldText,
                )
            }
        }
    }
}
