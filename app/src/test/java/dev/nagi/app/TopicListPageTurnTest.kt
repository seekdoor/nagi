package dev.nagi.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import dev.nagi.app.data.AccountManager
import dev.nagi.app.data.ReadingPreferences
import dev.nagi.app.ui.components.LocalOpenLogin
import dev.nagi.app.ui.theme.NagiTheme
import dev.nagi.app.ui.topic.TopicsScreen
import dev.nagi.app.viewmodel.ComposerViewModel
import dev.nagi.app.viewmodel.TopicsViewModel
import dev.nagi.sdk.MemorySessionStore
import dev.nagi.sdk.NgaClient
import dev.nagi.sdk.Topic
import dev.nagi.sdk.TopicPage
import dev.nagi.sdk.TopicSort
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

private class TurnTopicsClient : NgaClient by FakeClient() {
    val pages = mutableListOf<Int>()
    var totalPages = 3
    override suspend fun getTopics(forumId: String, page: Int, collectionId: String?, sort: TopicSort): TopicPage {
        pages += page
        return TopicPage(
            (1..30).map { offset ->
                val id = (page - 1) * 30 + offset
                Topic("$id", "列表主题 $id", "测试作者", "7")
            },
            page,
            90,
            page < totalPages,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35], qualifiers = "w400dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopicListPageTurnTest {
    @get:Rule val compose = createComposeRule()

    private var eink by mutableStateOf(false)
    private var forumId by mutableStateOf<String?>("7")
    private var width by mutableIntStateOf(400)
    private var scale by mutableFloatStateOf(1f)
    private lateinit var client: TurnTopicsClient

    private fun showList(totalPages: Int = 3) {
        client = TurnTopicsClient().also { it.totalPages = totalPages }
        val accounts = AccountManager(
            MemorySessionStore(),
            FakeBrowserCookies(),
        ).also { kotlinx.coroutines.runBlocking { it.initialize() } }
        val vm = TopicsViewModel(client, SavedStateHandle(), accounts)
        val composer = ComposerViewModel(client, accounts, SavedStateHandle())
        compose.runOnIdle {
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, scale),
                    LocalOpenLogin provides {},
                ) {
                    NagiTheme(einkMode = eink) {
                        androidx.compose.ui.layout.Layout(content = {
                            TopicsScreen(
                                forumId = forumId,
                                collection = null,
                                title = "Forum",
                                expanded = false,
                                preferences = ReadingPreferences(),
                                back = {},
                                onRead = {},
                                onSearch = {},
                                vm = vm,
                                composer = composer,
                            )
                        }) { children, _ ->
                            val w = width.dp.roundToPx()
                            val h = 850.dp.roundToPx()
                            val child = children.single().measure(Constraints.fixed(w, h))
                            layout(w, h) { child.place(0, 0) }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("列表主题 1").assertIsDisplayed()
    }

    @Test fun einkButtonsFlankDockOnlyInForumTopicList() {
        showList()
        compose.onNodeWithTag("topic-page-turn-button-left").assertDoesNotExist()
        compose.onNodeWithTag("topic-page-turn-button").assertDoesNotExist()
        compose.runOnIdle { eink = true }
        val left = compose.onNodeWithTag("topic-page-turn-button-left")
            .assertIsDisplayed().assertHasClickAction()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val right = compose.onNodeWithTag("topic-page-turn-button")
            .assertIsDisplayed().assertHasClickAction()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val leftBounds = left.getUnclippedBoundsInRoot()
        val rightBounds = right.getUnclippedBoundsInRoot()
        val slot = compose.onNodeWithTag("topic-bottom-slot").getUnclippedBoundsInRoot()
        assertEquals(slot.left.value, leftBounds.left.value, 1f)
        assertEquals(slot.right.value, rightBounds.right.value, 1f)
        assertEquals((leftBounds.top.value + leftBounds.bottom.value) / 2,
            (rightBounds.top.value + rightBounds.bottom.value) / 2, 1f)
        assertTrue("Right turn button must sit above the dock",
            rightBounds.bottom <= compose.onNodeWithContentDescription("发帖").getUnclippedBoundsInRoot().top)
        compose.onNodeWithContentDescription("发帖").assertHasClickAction()
        compose.onNodeWithContentDescription("子板块筛选").assertHasClickAction()
        compose.onNodeWithContentDescription("搜索当前版面").assertHasClickAction()
        compose.onNodeWithContentDescription("刷新列表").assertHasClickAction()
        compose.runOnIdle { forumId = null }
        compose.waitForIdle()
        compose.onNodeWithTag("topic-page-turn-button").assertDoesNotExist()
    }

    @Test fun einkClickScrollsOneViewportAndDoubleClickReturns() {
        compose.runOnIdle { eink = true }
        showList()
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(8)
        compose.waitForIdle()
        compose.onNodeWithText("列表主题 9").assertIsDisplayed()
        compose.onNodeWithTag("topic-page-turn-button").performClick()
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        compose.onNodeWithText("列表主题 9").assertIsNotDisplayed()
        compose.onNodeWithTag("topic-page-turn-button-left").performTouchInput { doubleClick(center) }
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        compose.onNodeWithText("列表主题 9").assertIsDisplayed()
        assertTrue("Page turn must not reset or request extra pages", client.pages.size <= 2)
    }

    @Test fun einkDoubleClickAtTopDoesNotRequestPreviousPage() {
        compose.runOnIdle { eink = true }
        showList()
        val requests = client.pages.size
        compose.onNodeWithTag("topic-page-turn-button").performTouchInput { doubleClick(center) }
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        assertEquals(requests, client.pages.size)
        compose.onNodeWithText("列表主题 1").assertExists()
    }

    @Test fun einkClickAtBottomAppendsNextPageOnlyOnce() {
        compose.runOnIdle { eink = true }
        showList()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        compose.waitUntil { client.pages == listOf(1, 2) }
        compose.waitForIdle()
        val before = client.pages.size
        compose.onNodeWithTag("topic-page-turn-button").performClick()
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        assertEquals(before, client.pages.size)
        assertFalse(client.pages.any { it > 2 })
    }

    @Test fun einkButtonsHideWhileOverlaysAreOpen() {
        compose.runOnIdle { eink = true }
        showList()
        compose.onNodeWithContentDescription("排序方式").performClick()
        compose.onNodeWithTag("topic-page-turn-button").assertDoesNotExist()
        compose.onNodeWithText("最新发布").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("topic-page-turn-button").assertIsDisplayed()
        compose.onNodeWithContentDescription("子板块筛选").performClick()
        compose.onNodeWithTag("topic-page-turn-button").assertDoesNotExist()
    }

    @Test fun einkButtonsFlankDockAtNarrowLargeFontWithSemantics() {
        compose.runOnIdle { eink = true; width = 320; scale = 2f }
        showList()
        val left = compose.onNodeWithTag("topic-page-turn-button-left").getUnclippedBoundsInRoot()
        val right = compose.onNodeWithTag("topic-page-turn-button").getUnclippedBoundsInRoot()
        val dock = compose.onNodeWithContentDescription("发帖").getUnclippedBoundsInRoot()
        val viewport = compose.onNode(hasScrollToIndexAction()).getUnclippedBoundsInRoot()
        assertTrue("Buttons must not overlap each other", left.right < right.left)
        assertTrue("Turn button must not overlap dock", right.bottom <= dock.top)
        assertTrue("Left button must stay in viewport", left.left >= viewport.left && left.top >= viewport.top)
        assertTrue("Right button must stay in viewport", right.right <= viewport.right && right.bottom <= viewport.bottom)
        val actions = compose.onNodeWithTag("topic-page-turn-button")
            .fetchSemanticsNode().config[SemanticsActions.CustomActions].orEmpty()
        assertTrue("向上翻一屏 action must be exposed", actions.any { it.label == "向上翻一屏" })
    }

    @Test fun einkLastTopicCanScrollAboveTurnRowAtNarrowLargeFont() {
        compose.runOnIdle { eink = true; width = 320; scale = 2f }
        showList(totalPages = 1)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        val body = compose.onNodeWithText("列表主题 30").assertIsDisplayed().getUnclippedBoundsInRoot()
        val left = compose.onNodeWithTag("topic-page-turn-button-left").getUnclippedBoundsInRoot()
        val right = compose.onNodeWithTag("topic-page-turn-button").getUnclippedBoundsInRoot()
        assertTrue("Last topic must be reachable above the turn row", body.bottom <= left.top && body.bottom <= right.top)
    }
}
