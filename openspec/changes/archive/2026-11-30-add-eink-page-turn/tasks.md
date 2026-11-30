# Tasks

## 1. 按钮呈现、门控与无障碍

- [x] 1.1 在 `ReaderChrome.kt` 的 `reader-reply-slot` 内新增仅 `LocalNagiEink.current` 为真时渲染的成对翻页按钮（底部上方一行左右各一个、48dp 热区、`NagiIcons.ChevronDown`、静态材质、`testTag("reader-page-turn-button-left")` / `testTag("reader-page-turn-button")`），右侧按钮位于回复胶囊正上方，胶囊保持右侧且按钮行用固定 48dp 占位避免门控切换时槽高跳动；验证 `ReaderChromeTest` 断言非墨水屏模式无按钮、墨水屏模式左右按钮贴槽两端且高度一致、右按钮在胶囊上方、两按钮各自可单击下翻/双击上翻
- [x] 1.2 在 `ReaderScreen.kt` 集中计算 `turnEnabled` 并传入 `ReaderScaffold`，覆盖页码跳转面板、排版面板、编辑、回复弹层、图片查看器与分享卡片；验证 Robolectric 测试在这些浮层打开时按钮不可点击且不拦截触摸
- [x] 1.3 为按钮添加 `Role.Button`、“向下翻一屏”标签与 `CustomAccessibilityAction("向上翻一屏")`；验证语义测试能定位按钮角色、标签与自定义动作，且默认激活只触发下翻

## 2. 翻页动作与边界加载

- [x] 2.1 实现单击瞬时下翻一屏：用 `LazyListState.scroll { scrollBy(viewportSize.height) }` 按当前视口高度滚动，不播放动画、不改变页码、不发起切页请求；验证 UI 测试断言页码不变、不主动切页（接近末尾的自动追加属既有行为）且滚动在点击后立即完成
- [x] 2.2 实现双击瞬时上翻一屏，`combinedClickable` 保证双击不先触发单击；验证测试覆盖短窗口双击上翻、超窗口两次独立单击下翻，以及 320dp + 2x 字号下末条回复仍可滚到按钮上方
- [x] 2.3 实现顶端双击加载上一页、底端单击加载下一页：触发前保存可见位置，复用 `vm.loadPrevious()` / `vm.loadNext()` 守卫与自动追加去重；验证测试断言请求恰好一次、第一页/末页不发请求、前插后原可见帖子仍在视野内

## 3. 文档与验收

- [x] 3.1 更新 `docs/design/README.md` 与 `docs/design/screens.md` 的阅读器章节，描述翻页按钮显示条件、单击/双击语义与边界加载；验证文档描述与 `reader-page-turn` 规范逐项对应
- [x] 3.2 更新 `docs/design/review.md` 验收清单，加入左右分置可达性、静态材质、48dp、无动画与真机 E-Ink 残影未验证的声明，并补相应契约测试；验证清单与新增测试均覆盖上述项目且测试通过

## 4. 集成验证

- [x] 4.1 运行 `./gradlew --no-daemon --max-workers=1 -PchinaMirror :nga-sdk:check :app:assembleDebug :app:lintDebug :app:testDebugUnitTest`；验证 SDK 检查、Debug 构建、lint 与单测结果，并按干净 HEAD 基线记录既有失败（如 `PostShareCardTest` 导出分享超时）
- [x] 4.2 运行 `openspec validate add-eink-page-turn` 与 `openspec status --change add-eink-page-turn`；验证结构校验通过且 4 个制品全部完成

## 5. 话题列表翻页按钮（待审阅后实现）

- [x] 5.1 将 `ReaderChrome.kt` 的翻页按钮实现提升为 `ui/components/PageTurnCapsule.kt` 共享组件，暴露 `enabled` / `onPageDown` / `onPageUp` / `tag` / `modifier`，阅读页改用共享组件并传原 testTag；验证 `ReaderChromeTest` 与 `ReaderPresentationTest` 全部回归通过、按钮外观与语义不变
- [x] 5.2 在 `TopicsScreen.kt` 计算 `turnEnabled`（覆盖排序菜单、`details`、`showingSubforums`、`showingRelatedForums`、`choosingForum`、`composing`、`state.loading`，且仅 `activeForumId != null`），把底部 slot 改为 `Column`：固定 48dp 的左右按钮行 + `Spacer(8.dp)` + 原 `TopicListFloatingDock`；验证 Robolectric 测试断言非 eink 无按钮、版块列表有按钮、搜索范围页无按钮、双栏仅左栏显示、浮层打开时按钮不可点击且停靠栏四动作仍可点击
- [x] 5.3 实现话题列表单击瞬时下翻一屏、双击瞬时上翻一屏：用 `listState.scroll { scrollBy(viewportSize.height) }`，不播放动画、不下拉刷新、不重置排序/筛选；验证 UI 测试断言页码/版块/排序不变、末条主题可滚到按钮行上方、双击不先下翻
- [x] 5.4 实现列表顶端双击停止、底端单击追加下一页：到底沿用 `isNearTopicListEnd` + `armed` 去抖与 `state.hasMore && !loading && error == null` 守卫调用 `vm.load(false)`；验证测试断言顶端双击无请求、底端单击恰好一次请求、最后一页不重复请求
- [x] 5.5 为话题列表翻页按钮补静态视觉、48dp 热区、按钮角色、“向下翻一屏”标签与“向上翻一屏”自定义动作；验证 320dp + 2x 字号下按钮与停靠栏不重叠不裁切，且语义测试覆盖默认激活与自定义动作
- [x] 5.6 更新 `docs/design/README.md` / `screens.md` / `review.md` 的话题列表章节，说明显示范围、左右分置、整屏滚动、到底追加与真机未验证边界；验证文档与 `topic-list-page-turn` 规范逐项对应
- [x] 5.7 重跑 `:nga-sdk:check :app:assembleDebug :app:assembleRelease :app:lintDebug :app:testDebugUnitTest` 与 `openspec validate`；验证结果与干净基线对照，记录既有 `PostShareCardTest` 超时，重建 release 包并核对签名

## 6. 底板半透明（用户反馈遮挡正文）

- [x] 6.1 将共享按钮底板从 `frostedCapsuleBackdrop`（墨水屏下解析为不透明纯白）改为 `clip(CircleShape) + background(White.copy(alpha = 0.3f)) + glassRim(cardBorder)`，保留 48dp 热区、黑色箭头与静态材质；验证 `ReaderChromeTest` 新增黑底像素采样测试断言底板呈半透明灰阶、非纯白
- [x] 6.2 在两份能力规格、`design.md`、`proposal.md` 与 `docs/design/` 三份文档记录半透明底板契约；验证 `openspec validate` 通过且文档描述与实现一致
- [x] 6.3 重跑全量构建/lint/单测并重建 release 包核对签名；验证结果与干净基线对照，记录既有 `PostShareCardTest` 超时

## Workflow follow-up

- 用户审阅通过后再进入 apply 阶段实现代码，不在本次产物阶段修改业务代码。
- 实现与验证完成后归档变更，并核对 `openspec/specs/reader-page-turn/spec.md` 与主规范一致。
