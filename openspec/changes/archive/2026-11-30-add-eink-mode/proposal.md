# Proposal

## Why

电子墨水屏设备对半透明、灰度渐变、模糊和动画非常敏感，这些效果会造成残影、闪屏和对比度不足。Nagi 已有暖纸配色和模糊静态回退，但缺少一个统一的“墨水屏视图”开关，用户只能逐个调排版和颜色，且金色强调、按压反馈与磨砂材质仍会触发不必要的刷新。

## What Changes

- 新增可在设置页切换的“墨水屏模式”偏好，默认关闭，重启后保持。
- 新增纯黑白语义配色：背景纯白、文字纯黑、边框与分隔线使用有限灰阶，金色与警示色退化为黑/深灰，同时保留至少 4.5:1 的文字对比度。
- 开启后全局强制静态材质：关闭磨砂模糊、渐变高光、环境阴影、按压过渡动画与回复胶囊淡入淡出，控件热区和无障碍语义保持不变。
- 正文里的 NGA 命名颜色在墨水屏模式下映射为灰阶；链接仍通过下划线区分，不只依赖颜色。
- 墨水屏模式优先于 `跟随系统` / `浅色` / `深色` / `暖纸`；关闭后恢复原外观偏好。
- 同步更新 `docs/design/README.md`、`docs/design/screens.md`、`docs/design/review.md` 的规格与验收项。

**BREAKING**：无。

## Capabilities

### New Capabilities

- `eink-mode`: 定义墨水屏视图的可观察行为，包括配色、静态材质、正文颜色处理、偏好持久化和与其他外观偏好的优先级。

### Modified Capabilities

无。项目当前没有已归档的规范。

## Impact

- 偏好存储：`app/src/main/java/dev/nagi/app/data/ReadingStore.kt`（DataStore 新增 `eink_mode` 键，默认 `false`）。
- 主题与组合局部变量：`app/src/main/java/dev/nagi/app/ui/theme/NagiTheme.kt`（新增 `EinkSemanticColors`、`LocalNagiEink`、动画降级）。
- 应用入口：`app/src/main/java/dev/nagi/app/navigation/NagiApp.kt`（读取偏好并接线）。
- 材质与模糊：`app/src/main/java/dev/nagi/app/ui/components/NagiMaterials.kt`、`ProgressiveBlurScaffold.kt`（强制静态回退）。
- 正文渲染：`app/src/main/java/dev/nagi/app/ui/post/SmileText.kt`、`ReaderChrome.kt`（灰阶化与去除渐隐）。
- 设置界面：`app/src/main/java/dev/nagi/app/ui/library/SettingsScreen.kt`（外观分组新增开关）。
- 文档：`docs/design/README.md`、`docs/design/screens.md`、`docs/design/review.md`。
- 测试：新增偏好持久化、主题语义、静态材质、灰阶颜色与设置开关的本地单元测试 / Robolectric UI 测试。
- 构建依赖：新增 Android SDK 命令行工具、`platforms;android-36`、`build-tools;36.0.0`、`platform-tools`（不安装 Android Studio）。
