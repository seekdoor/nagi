# Design

## Context

参见 `proposal.md` 的 Why 与 `specs/reader-page-turn/spec.md`、`specs/topic-list-page-turn/spec.md` 的行为契约。当前 `ReaderScreen` 用单个 `LazyColumn` 承载跨页连续帖子，`ReaderScaffold` 底部 `reader-reply-slot` 已有一对翻页按钮（左右镜像）与 48dp 回复胶囊。`TopicsScreen` 同样是 `ProgressiveBlurScaffold` + `LazyColumn`，但底部是一条 52dp、四动作的 `TopicListFloatingDock`，且 `TopicsViewModel` 只有 `page`/`hasMore` 与单向 `load(refresh)`，没有前插、`loadPrevious` 或可见位置恢复。`LocalNagiEink` 已由主题提供，按钮无需新增偏好。

## Goals / Non-Goals

**Goals:**

- 让墨水屏用户只用单击/双击完成离散翻页，避免连续滑动带来的残影。
- 一次手势最多触发一次墨水屏刷新：双击不能先下翻再上翻。
- 不改变页码语义、不破坏底部槽几何与现有回复胶囊行为。
- 不引入新的偏好设置：开关随“墨水屏模式”自动生效。

**Non-Goals:**

- 不控制 EPD 硬件刷新率、局部刷新策略或实际残影表现。
- 不在非墨水屏模式显示按钮，也不把按钮改成上/下两个独立按钮或加入长按手势。
- 不新增 NGA 页码切换手势；页码跳转仍由顶栏胶囊负责。
- 不改跨页自动追加、楼层定位、深链跳页等既有逻辑。

## Decisions

1. **按钮由 `LocalNagiEink` 控制显隐，不新增 DataStore 键或设置页开关。**
   理由：用户明确要求仅墨水屏模式显示；复用现有组合局部变量可零成本同步开关，且 `ReadingStore`/`SettingsScreen` 无需改动。备选的独立偏好会增加设置项并与“墨水屏模式”形成双重开关，被否决。

2. **按钮行放在 `ReaderScaffold` 的 `reader-reply-slot` 内，左右各一个镜像按钮；右侧按钮位于回复胶囊正上方。**
   理由：底部槽改为 `Column`：顶部一行用 `Row` + `Arrangement.SpaceBetween` 放两个 48dp 按钮，下方 `Spacer(8.dp)` 后放右侧 48dp 回复胶囊。按钮行用固定 `.height(48.dp)` 占位，使浮层门控（按钮隐藏）时槽高与正文 `contentPadding` 不跳动；正文因槽变高而自动多留出一行避让。用户反馈居中按钮在实际持握中够不到，左右各一个可由拇指就近触及；右侧按钮对齐回复胶囊上方符合“把翻页键放到回复键上方”的直觉。两个按钮各自持有独立 `MutableInteractionSource`，`combinedClickable` 的双击判定互不串扰；共享同一组 `onPageDown` / `onPageUp`。按钮固定 `testTag("reader-page-turn-button")`（右）与 `testTag("reader-page-turn-button-left")`（左）便于测试。备选的单一惯用手偏好会增加设置项，被否决。

3. **单击/双击用 `combinedClickable(onClick = 下翻, onDoubleClick = 上翻)`，`indication = null`。**
   理由：它天然保证双击只触发 `onDoubleClick`，不会先发一次 `onClick`，满足“一次手势一次刷新”；同时保留按钮角色、标签与 48dp 热区。双击窗口取平台默认值（通常约 300ms），比探讨时提到的约 500ms 更短，可降低单击下翻的等待感；规范要求仅为“短时窗口”，后续如需 500ms 只需替换手势判定实现，不改规范。备选的自定义计时器（500ms）代码更多且需自行处理语义、取消与误触，暂不采用。按下瞬间保留静态按压态作为反馈。

4. **整屏滚动用 `LazyListState.scroll { scrollBy(viewportSize.height) }`，在 `rememberCoroutineScope` 中启动，禁用 `animateScrollToItem`。**
   理由：项目使用的 Compose Foundation 1.9 中 `LazyListState` 没有独立 `scrollBy`，但 `scroll` 块的 `ScrollScope.scrollBy` 是瞬时像素滚动，符合墨水屏静态刷新目标；滚动距离取当前视口高度，自动适配 2x 字号、窄屏和宽屏双栏的独立列表状态。备选的 `scrollToItem(index)` 需要把像素偏移换算成任意楼层索引，在可变高度帖子下不稳定，被否决。

5. **边界动作复用 `vm.loadNext()` / `vm.loadPrevious()`，不新增请求方法。**
   理由：两个方法内部已用 `loading`/`loadingMore`/`loadingPrevious`/`moreError`/`hasMore`/`startPage <= 1` 守卫，且 `_state.update` 同步置位，与自动追加竞争时不会重复请求。顶端判定为 `firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0`；底端判定为最后一个可见项到达 `totalItemsCount - 1`，避免把“接近末尾”误判为边界。触发上一页加载时并行保存当前可见位置（不阻塞加载请求），使前插页后列表按原帖子重建，避免跳位。加载完成后不强制滚动，下一次点击自然进入新内容。

6. **浮层门控由 `ReaderScreen` 计算一个 `turnEnabled` 传入 `ReaderScaffold`。**
   理由：页码跳转、排版面板、编辑、回复弹层、图片查看器、分享卡片都是同层 Box 兄弟节点，按钮层无法自行感知；集中计算可保证“同时只有一个交互层生效”。门控为假时按钮不参与点击与无障碍焦点。

7. **无障碍：除按钮角色的“向下翻一屏”标签外，增加 `CustomAccessibilityAction("向上翻一屏")`。**
   理由：TalkBack 的默认激活是双击屏幕，会与双击手势语义冲突；提供显式自定义动作让辅助技术用户能可靠上翻。这与 `ForumScreen` / `ImageViewer` 的既有惯例一致。

8. **话题列表复用同一视觉按钮：把 `ReaderPageTurnCapsule` 从 `ReaderChrome.kt` 提升为 `ui/components/PageTurnCapsule.kt` 的共享组件。**
   理由：两处按钮的外观、单击/双击语义、无障碍动作与静态材质完全一致，提升后可消除重复实现，后续调整只改一处。共享组件暴露 `enabled`、`onPageDown`、`onPageUp`、`tag`、`modifier`，内部仍读 `LocalNagiEink`，保留 `combinedClickable`、`indication = null`、48dp 热区与独立 `MutableInteractionSource`。阅读页通过 `tag` 传原来的两个 testTag，现有测试不受影响；列表页传 `topic-page-turn-button-left` / `topic-page-turn-button`。

9. **话题列表按钮放在停靠栏上方一行，不改造停靠栏本身。**
   理由：`TopicsScreen` 底部 slot 改为 `Column`：上方 `Row` 用 `SpaceBetween` 放两个共享按钮（固定 `.height(48.dp)`，门控隐藏时不改变槽高），`Spacer(8.dp)` 后是原样 `TopicListFloatingDock`。这样四个既有动作与 52dp 停靠栏完全不变；正文 `contentPadding` 由脚手架按新槽高自动增加一行，末条主题仍可滚到按钮行上方。备选的把翻页并入停靠栏需牺牲一个既有动作，被否决。`activeForumId == null` 的搜索范围页复用传入的 `bottomBar`，无停靠栏，该模式下不渲染翻页按钮。

12. **按钮底板用半透明白（`alpha = 0.3f`）替代不透明 `frostedCapsuleBackdrop`。**
    理由：按钮叠加在底部正文之上，共享组件原来走 `frostedCapsuleBackdrop(colors.frostedChrome)`，在墨水屏下 `specFor` 解析为不透明纯白 `cardSurface`，会盖住下方帖子/主题内容。用户反馈遮挡后改为 `clip(CircleShape) + background(White.copy(alpha = 0.3f)) + glassRim(cardBorder)`：内容可透出，0.3 的少量白底保证黑色箭头在深浅内容上都可辨识，灰阶描边保留圆形边界。`nagiPressFeedback` 与 48dp 热区不变。测试用黑底渲染 + 像素采样断言底板呈灰阶（非纯白），锁定"透出内容"这一可观察行为。这是一个局部视觉调整，不改变材质其余约定（无模糊/渐变/阴影）。

10. **列表页只做可视区整屏滚动：向下到底依赖现有自动追加，向上到顶停止；不扩展 `TopicsViewModel`。**
    理由：话题列表按时间倒序展示，第一页即最新，没有“更早主题页”语义，`TopicsViewModel` 也没有 `loadPrevious`、前插位置恢复或页码跳转。为翻页新增这些能力会改变分页与位置恢复语义、影响面过大。单击到底端时沿用 `isNearTopicListEnd` + `armed` 去抖 + `state.hasMore && !loading && error == null` 守卫调用 `vm.load(false)`；双击到顶只滚动到顶，不发起请求。备选的给列表加前插能力被否决。滚动同样用 `listState.scroll { scrollBy(viewport) }` 瞬时完成，不播放动画、不下拉刷新。

11. **列表页 `turnEnabled` 集中门控，覆盖排序菜单、`details` 主题详情、`showingSubforums`、`showingRelatedForums`、`choosingForum`、`composing`、以及 `state.loading` 刷新中；宽屏双栏仅左栏渲染。**
    理由：这些浮层与列表处于同层 Box 兄弟节点，集中计算可保证“同时只有一个交互层生效”，也避免按钮吞掉浮层的触摸。`state.loading` 期间列表会被重置，此时禁用可防止在空列表上翻页。`twoPane` 时列表本身就是左栏、右栏是 `ReaderScreen`，按钮随列表自然只在左栏出现；右栏阅读页按钮由 `ReaderScreen` 自己的门控负责，互不联动。

## Risks / Trade-offs

- [风险] `combinedClickable` 的单击需等待双击判定窗口才执行，用户可能感觉下翻有轻微延迟 → 缓解：按下即显示静态反馈；窗口取平台默认约 300ms，真机体验不满意时再按决策 3 替换为自定义窗口。
- [风险] 双击在页面顶端时若同时处于自动追加/加载中，上一页请求可能被守卫吞掉 → 缓解：规范只要求不重复请求；UI 保留现有加载/错误状态提示，用户可再次双击重试。
- [风险] 前插页后列表重建可能导致视觉跳位 → 缓解：加载前保存当前可见帖子及偏移，复用 `ReaderState.itemIndex` 恢复。
- [风险] 320dp + 2x 字号下按钮与停靠栏可能拥挤 → 缓解：三者/四者均为 48dp+ 最小热区，按钮行按左右两端排布、停靠栏在其下方，按截图与布局测试校验不重叠不裁切，末条主题/回复可滚到按钮行上方。
- [风险] 列表页到底单击与现有 `snapshotFlow` 自动追加可能重复请求 → 缓解：复用 `armed` 去抖与 `state.page > 0 && hasMore && !loading && error == null` 守卫，两侧都通过 `vm.load(false)`，与现有分页测试一同校验请求次数。
- [风险] 把按钮从 `ReaderChrome.kt` 提升为共享组件可能碰坏已交付的阅读页按钮 → 缓解：保留原有 testTag、参数顺序与外观实现，先跑 `ReaderChromeTest` / `ReaderPresentationTest` 回归，再跑全量测试。
- [风险] 真机 E-Ink 残影与缩放动画无法在本地验证 → 缓解：本地只验证瞬时滚动与静态材质，验收清单明确标注“真机未验证”。
- [权衡] 双击上翻而非独立“上/下”两键，单键承载两种语义需要学习成本 → 这是用户明确选择，按钮图标与无障碍标签突出主操作“下翻”。

## Migration Plan

1. 无需数据迁移：不新增偏好键、不修改 Room schema。
2. 发布后开启“墨水屏模式”的老用户自动获得按钮；关闭该模式即可隐藏按钮并回到原交互。
3. 回滚：移除按钮渲染与接线即可，不影响阅读位置与已加载分页数据。

## Open Questions

无。显示条件、翻页幅度、上翻手势、边界行为、列表页范围与布局已由用户确认；双击窗口属于可在实现中调整的常量，不改变规范或任务拆分。
