# 墨水屏离散翻页功能变更说明

> 日期：2026-11-30　|　仓库：`D:\projects\nagi`　|　状态：已实现、已验证、已提交并推送（`b9b3dc9` → `origin/master`）

## 1. 变更背景

墨水屏设备上的连续滑动会留下明显残影。现有“墨水屏模式”只解决了配色与动画，阅读帖子和浏览话题列表仍必须靠上下滑动推进。本次变更为这两个页面引入**离散的瞬时整屏翻页**：单击下翻、双击上翻，按钮只在墨水屏模式出现，把连续滑动替换为一次性跳转。

功能按 OpenSpec 流程推进：explore → propose → review → apply → 多轮反馈调整 → archive，变更已归档并合入主规范。

## 2. 需求决策记录

| 轮次 | 用户反馈 | 最终决策 |
|:---:|:---|:---|
| 1 | 墨水屏滑动有残影，想要按钮翻页；先探讨再实现 | 单击下翻一屏、连续点击/双击上翻一屏；仅墨水屏模式显示；边界自动加载相邻页 |
| 2 | 左右手如何都能按到 | 先定底部居中，后因“中间够不着”改为左右各一个镜像按钮 |
| 3 | 需要 APK / release 包 | 构建并交付签名 Release APK |
| 4 | 翻页按钮遮住帖子内容 | 底板改为半透明白色（alpha 0.3），透明底也可接受；抽取共享组件避免两处重复 |
| 5 | 话题列表也要翻页按钮 | 仅版块话题列表（`TopicsScreen`）增加；停靠栏上方左右按钮；宽屏双栏只左栏显示；搜索结果/用户主题/版块目录不加 |
| 6 | 点击下一页后顶部内容被遮盖 | 滚动步长改为可视内容区高度，并做内容区顶端对齐 |
| 7 | 单击翻页失效、双击有效 | 定位为对齐逻辑回滚抵消翻页；改为一次滚动把下一条内容对齐到内容区顶端 |

## 3. 最终功能规格

### 3.1 显示条件与范围

- 仅在开启墨水屏模式、且对应列表已加载内容时显示；关闭模式后按钮完全隐藏，原有滑动体验不变。
- 阅读页（`ReaderScreen`）：底部槽上方左右各一个镜像按钮，右侧按钮位于回复胶囊正上方。
- 话题列表（`TopicsScreen`）：底部停靠栏上方左右各一个按钮；宽屏双栏下仅左栏列表显示。
- 不显示的范围：搜索结果页、用户资料主题列表、版块目录。

### 3.2 交互映射

| 操作 | 行为 | 说明 |
|:---|:---|:---|
| 单击按钮 | 向下瞬时滚动一屏 | 不切换 NGA 页码、不发切页请求 |
| 双击按钮 / 无障碍“向上翻一屏”动作 | 向上瞬时滚动一屏 | 双击只上翻，不执行“先下翻再上翻”，避免墨水屏额外刷新 |
| 阅读页下翻到底 | 触发 `vm.loadNext()` | 无相邻页、加载中或失败时不重复请求，与自动追加去重 |
| 阅读页上翻到顶 | 保存可见位置后 `vm.loadPrevious()` | 仅在存在上一页时加载 |
| 话题列表上翻到顶 | 停在顶部 | 列表页没有“上一页”能力 |
| 话题列表下翻到底 | 沿用现有自动追加 | 不重复发页请求 |

### 3.3 滚动与对齐策略（最终版）

1. 可视区高度 = 列表视口高度 − 顶栏遮挡 − 底栏/停靠栏遮挡（`readableScrollPx` / `readableTurnPx`）。
2. 向下翻页：取“起点在内容区底边之外”的第一条帖子/主题，**一次滚动**把它对齐到内容区顶端，滚动距离为 `max(可视区高度, 该条 offset)`；**不回滚**，避免抵消翻页本身。
3. 向上翻页：只按可视区高度回退，不做二次滚动。
4. 已到列表末尾且无更多内容时停在底部，不全量回滚。
5. `LazyListItemInfo.offset` 是相对内容区起点（已扣除顶栏）的偏移，`offset = 0` 即内容区顶端——这是对齐计算的关键前提。

### 3.4 浮层门控

页码跳转面板、排版面板、回复编辑、图片查看器、分享卡片、排序菜单、子板块/同组版块抽屉、发帖浮层打开时，翻页按钮不可操作；刷新/加载中同样禁用。

### 3.5 视觉与无障碍

- 热区 ≥ 48dp；底板为半透明白色 `Color.White.copy(alpha = 0.3f)`，下方正文/主题内容可透出，灰阶描边 + 黑色箭头保证辨识度。
- 使用墨水屏静态材质：无模糊/渐变/阴影/按压动画。
- 提供 `Role.Button`、`contentDescription = "向下翻一屏"`、`onClickLabel`、`CustomAccessibilityAction("向上翻一屏")`。

## 4. 代码改动清单

| 文件 | 状态 | 改动摘要 |
|:---|:---:|:---|
| `app/src/main/java/dev/nagi/app/ui/components/PageTurnCapsule.kt` | 新增 | 共享翻页按钮组件，供阅读页与话题列表复用；半透明底板、单击/双击、无障碍语义 |
| `app/src/main/java/dev/nagi/app/ui/post/ReaderChrome.kt` | 修改 | 底部槽改为两行：上方左右镜像翻页按钮，下方右侧回复胶囊；隐藏时保持槽高恒定 |
| `app/src/main/java/dev/nagi/app/ui/post/ReaderScreen.kt` | 修改 | 接线 `onPageDown/onPageUp`，实现可视区高度滚动、下翻一次对齐、边界加载与浮层门控 |
| `app/src/main/java/dev/nagi/app/ui/topic/TopicsScreen.kt` | 修改 | 停靠栏上方左右按钮；双栏仅左栏显示；滚动/对齐/到底追加/门控逻辑 |
| `app/src/main/java/dev/nagi/app/ui/topic/TopicsSheets.kt` | 修改 | `TopicSortMenu` 增加 `onExpandedChange` 回调，供排序菜单展开时门控按钮 |
| `app/src/test/java/dev/nagi/app/ReaderChromeTest.kt` | 修改 | 新增按钮显隐、左右布局、48dp、无障碍动作、单击/双击、半透明像素采样用例 |
| `app/src/test/java/dev/nagi/app/ReaderPresentationTest.kt` | 修改 | 新增整屏滚动、双击返回、浮层门控、边界加载、顶部对齐、单击确实前进用例 |
| `app/src/test/java/dev/nagi/app/TopicListPageTurnTest.kt` | 新增 | 话题列表 7 项翻页测试（范围/布局/滚动/边界/门控/窄屏大字/无障碍） |
| `docs/design/README.md`、`screens.md`、`review.md` | 修改 | 同步左右分置、透明底、可视区高度与一次对齐的规格和验收项 |
| `openspec/changes/archive/2026-11-30-add-eink-page-turn/` | 新增 | 归档的 proposal / design / tasks / 两份 change spec |
| `openspec/specs/reader-page-turn/spec.md` | 新增 | 主规范：阅读页翻页按钮规格 |
| `openspec/specs/topic-list-page-turn/spec.md` | 新增 | 主规范：话题列表翻页按钮规格 |

Tracked 文件净变化：9 个文件、+448 / −38 行；另有 5 个新增文件/目录。

## 5. 关键问题与修复

### 5.1 下翻后顶部内容被顶栏遮盖

- **现象**：点击下一页后，第一条可见帖子的开头被顶栏盖住（诊断到首项 `offset = -222px`）。
- **根因**：滚动步长使用整个视口高度，落点把某条内容开头裁进顶栏覆盖区。
- **修复**：步长改为可视内容区高度（视口减顶栏、底栏），并在滚动后做顶端对齐。

### 5.2 单击失效、双击有效

- **现象**：单击按钮看似无反应，双击正常。
- **根因**：上一轮顶端对齐把第一条可见项**往回滚**到内容区顶端，正好抵消刚翻过去的一屏；同时把 `offset` 误认为相对视口顶端，对齐目标多算了一个顶栏高度；二次 `scroll {}` 还可能被合并丢弃。
- **修复**：取消回滚，改为下翻时**一次滚动**把内容区底边之外的第一条内容对齐到内容区顶端；上翻只按可视区高度回退；明确 `offset = 0` 为内容区顶端。
- **验证**：新增 `einkSingleClickAdvancesToLaterFloor`，修正 `einkPageTurnKeepsTopPostBelowChrome` 的断言；两处页面同步处理。

## 6. 测试说明

### 6.1 测试用例

| 测试类 | 数量 | 覆盖重点 |
|:---|:---:|:---|
| `ReaderChromeTest` | 4 | 按钮显隐、左右镜像布局、48dp 热区、两种无障碍动作、半透明像素采样、快速切换几何稳定 |
| `ReaderPresentationTest` | 25 | 整屏滚动与双击返回、页码/排版/回复/图片/分享浮层门控、上下边界加载去重、窄屏大字布局、顶部对齐、单击确实前进、截图矩阵 |
| `TopicListPageTurnTest` | 7 | 仅版块列表显示、左右停靠布局、单击/双击滚动、到顶不请求上一页、到底不重复追加、浮层门控、320dp/2x 字号与无障碍动作 |

三处测试类共 36 项，全部通过。

### 6.2 验证结果

| 验证项 | 结果 |
|:---|:---|
| `:nga-sdk:check` | 通过 |
| `:app:assembleDebug` / `:app:assembleRelease` | 通过 |
| `:app:lintDebug` | 0 错误 / 12 警告 |
| `:app:testDebugUnitTest` | 456 项，454 通过；2 项失败为既有 `PostShareCardTest` 导出超时（干净基线同样失败，非本次改动引入） |
| `openspec validate --all` | 通过，3 份规范 |
| Release APK 签名 | SHA-256 `76305522…caa3`，与旧包一致，可覆盖安装 |

## 7. 交付物与遗留事项

- Release APK：`D:\projects\nagi\app\build\outputs\apk\release\app-arm64-v8a-release.apk`。
- **未在本次本地验证**：真机 E-Ink 残影表现、实际左右手持握舒适度、TalkBack 实机朗读。
- 所有改动已提交为 `b9b3dc9` 并推送至 `origin/master`。
