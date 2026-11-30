package dev.nagi.app

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import dev.nagi.app.ui.components.LocalNagiBlurEnabled
import dev.nagi.app.ui.components.ProgressiveBlurScaffold
import dev.nagi.app.ui.post.contentTextColor
import dev.nagi.app.ui.post.contrastRatio
import dev.nagi.app.ui.post.resolveStyledTextColor
import dev.nagi.app.ui.theme.LocalNagiEink
import dev.nagi.app.ui.theme.LocalNagiReduceMotion
import dev.nagi.app.ui.theme.NagiTheme
import dev.nagi.app.ui.theme.NagiThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EinkModeTest {

    @get:Rule val compose = createComposeRule()

    @Test fun einkThemeOverridesDarkPreferenceWithMonochromeSemantics() {
        compose.setContent {
            NagiTheme(theme = "dark", einkMode = true) {
                val colors = NagiThemeTokens.colors
                Text(
                    text = "${colors.groupedCanvas.value.toString(16)}|" +
                        "${colors.textPrimary.value.toString(16)}|" +
                        "${LocalNagiEink.current}|${LocalNagiReduceMotion.current}",
                    modifier = Modifier.testTag("eink-state"),
                )
            }
        }
        compose.onNodeWithTag("eink-state").assertTextEquals("ffffffff00000000|ff00000000000000|true|true")
    }

    @Test fun defaultThemeKeepsDarkSemanticsAndMotion() {
        compose.setContent {
            NagiTheme(theme = "dark", einkMode = false) {
                val colors = NagiThemeTokens.colors
                Text(
                    text = "${colors.isDark}|${LocalNagiEink.current}|${LocalNagiReduceMotion.current}",
                    modifier = Modifier.testTag("default-state"),
                )
            }
        }
        compose.onNodeWithTag("default-state").assertTextEquals("true|false|false")
    }

    @Test fun einkModeForcesStaticBlurFallback() {
        compose.setContent {
            NagiTheme(einkMode = true) {
                ProgressiveBlurScaffold(topBar = {}) {
                    Text(
                        text = LocalNagiBlurEnabled.current.toString(),
                        modifier = Modifier.testTag("blur-state"),
                    )
                }
            }
        }
        compose.onNodeWithTag("blur-state").assertTextEquals("false")
    }

    @Test fun namedColorsBecomeGrayWithEnoughContrastInEinkMode() {
        val gray = contentTextColor("red", Color.White, eink = true)!!
        val colored = contentTextColor("red", Color.White, eink = false)!!
        assertEquals(gray.red, gray.green, 0.001f)
        assertEquals(gray.green, gray.blue, 0.001f)
        assertTrue(contrastRatio(gray, Color.White) >= 4.5f)
        assertNotEquals(gray, colored)
        assertFalse(colored.red == colored.green && colored.green == colored.blue)
    }

    @Test fun styledAuthorColorIsGrayedInEinkMode() {
        val resolved = resolveStyledTextColor(
            authorTextColor = 0xFFDD0000,
            authorBackground = null,
            effectiveBackground = Color.White,
            inheritedTextColor = null,
            defaultTextColor = Color.Black,
            eink = true,
        )!!
        assertEquals(resolved.red, resolved.green, 0.001f)
        assertEquals(resolved.green, resolved.blue, 0.001f)
        assertTrue(contrastRatio(resolved, Color.White) >= 4.5f)
    }
}
