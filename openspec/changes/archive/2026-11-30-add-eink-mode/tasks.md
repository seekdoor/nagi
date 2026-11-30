# Tasks

## 1. 环境与偏好基础

- [x] 1.1 安装 Android SDK 命令行工具及 `platforms;android-36`、`build-tools;36.0.0`、`platform-tools`，设置 `ANDROID_HOME` 并生成项目 `local.properties`；验证 `sdkmanager --list_installed` 列出三项且 `./gradlew -PsdkOnly :nga-sdk:build` 通过
- [x] 1.2 在 `PreferenceStore` 增加 `eink_mode` Flow 与 setter，默认 `false`；验证新增单测覆盖默认值、开启/关闭与重新读取
- [x] 1.3 在 `NagiApp` 读取 `eink_mode` 并传入 `NagiTheme`；验证偏好链路有测试覆盖，且默认关闭时行为不变

## 2. 主题与动画降级

- [x] 2.1 新增 `EinkSemanticColors`，在 `NagiTheme` 中按墨水屏模式优先选择语义色；验证 UI 测试断言纯白背景、纯黑主文字且无金色 / 红色强调
- [x] 2.2 新增 `LocalNagiEink` 与 `LocalNagiReduceMotion`，在 `NagiTheme` 注入并在 `NagiPressIndication` / ripple 处降级为静态；验证 UI 测试断言模糊被禁用且按压反馈无过渡动画
- [x] 2.3 更新 `docs/design/README.md` 的色彩与共享组件章节；验证文档包含 E-Ink 语义色表格、静态材质规则与对比度说明

## 3. 材质与正文渲染

- [x] 3.1 在 `NagiMaterials` 与 `ProgressiveBlurScaffold` 中让墨水屏模式强制走静态回退；验证 UI 测试断言 `blurEnabled = false`、阴影/高光关闭且控件仍可点击
- [x] 3.2 在 `SmileText` 中实现命名颜色灰阶化与 4.5:1 对比度下限；验证单测覆盖低对比颜色上收敛到黑色、链接下划线保留
- [x] 3.3 让阅读器回复胶囊在墨水屏模式下常显且不做淡入淡出；验证 UI 测试断言显隐不依赖动画、热区不小于 48dp
- [x] 3.4 更新 `docs/design/screens.md` 的设置页与阅读器章节；验证文档描述与 `eink-mode` 规范一致

## 4. 设置入口与验收清单

- [x] 4.1 在 `SettingsScreen` 外观分组新增“墨水屏模式”开关并复用共享控件；验证 Robolectric UI 测试覆盖开关角色 / 状态、320dp 与 2x 字号不裁切
- [x] 4.2 更新 `docs/design/review.md` 增加墨水屏验收项与验证边界；验证包含真机 E-Ink 刷新未验证的明确声明

## 5. 集成验证

- [x] 5.1 运行 `./gradlew --no-daemon --max-workers=1 -PchinaMirror :nga-sdk:check :app:assembleDebug :app:lintDebug :app:testDebugUnitTest`；验证构建成功、lint 0 错误、新增墨水屏测试通过，并记录 2 项在干净 HEAD 上同样失败的既有分享卡片超时
- [x] 5.2 运行 `openspec validate add-eink-mode` 与 `openspec status --change add-eink-mode`；验证结构校验通过且 4 个制品全部完成

## Workflow follow-up

- 在用户审阅通过并确认实现结果后归档该变更。
- 归档后核对 `openspec/specs/eink-mode/spec.md` 与主规范一致。
