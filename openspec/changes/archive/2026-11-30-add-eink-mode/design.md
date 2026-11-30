# Design

## Context

参见 `proposal.md` 的 Why。项目已有三套语义色（`LightSemanticColors`、`DarkSemanticColors`、`PaperSemanticColors`）与 `LocalNagiColors`；`NagiTheme` 接受 `theme` / `lightTheme` 字符串。`PreferenceStore` 通过 DataStore 保存外观偏好。`ProgressiveBlurScaffold` 已有 `LocalNagiBlurEnabled` 和基于系统动画 / 省电模式的静态回退。`SmileText` 负责正文命名颜色的对比度解析。设置页“外观”分组已使用 `SegmentedCapsuleControl`。

## Goals / Non-Goals

**Goals:**

- 用最小侵入方式增加统一的黑白高对比视图。
- 复用现有语义色、偏好存储与模糊回退，不逐页改造业务代码。
- 保持既有浅色 / 深色 / 暖纸偏好在关闭墨水屏模式后原样恢复。

**Non-Goals:**

- 不尝试控制 EPD 硬件刷新率、残影或局部刷新策略；这是设备驱动能力，App 层无法保证。
- 不把远程图片、头像或表情转为灰阶；仅处理界面语义色与正文文字颜色。
- 不新增电子书式翻页或分页阅读；Nagi 保持论坛无限滚动阅读。

## Decisions

1. **用独立布尔偏好 `eink_mode`，而不是给 `theme` 增加第四种取值。**
   理由：用户可能在深色偏好下临时开启墨水屏视图，关闭后要恢复原状。独立布尔值无需改写 `theme` / `light_theme`，也不会破坏冷启动主题解析。备选方案是 `theme = "eink"`，被否决，因为它会覆盖原偏好并需要迁移旧值。

2. **新增 `EinkSemanticColors` 并注入 `LocalNagiColors`，而不是在整棵 composable 树上叠加去色 ColorFilter。**
   理由：语义色可逐项验证对比度，且不会把正文图片和表情一并灰化。备选方案是全局 `ColorMatrix` 滤镜，被否决，因为它会改变图片内容并让无障碍与对比度测试失真。

3. **墨水屏模式作为最高优先级外观开关，通过 `LocalNagiEink` 和 `LocalNagiBlurEnabled = false` 向子树传播。**
   理由：`NagiMaterials` 与 `ProgressiveBlurScaffold` 已读 `LocalNagiBlurEnabled`，只需在应用入口覆盖即可让所有磨砂控件走静态回退。按压反馈与渐隐通过新增 `LocalNagiReduceMotion` 在 `NagiPressIndication` 和回复胶囊处读取，避免散落修改。

4. **正文命名颜色在 `SmileText.contentTextColor` / `resolveStyledTextColor` 内按亮度映射为灰阶，并对低于 4.5:1 的结果向黑色收敛。**
   理由：颜色解析已有集中入口和缓存，扩展成本最低。链接保留下划线，避免只靠颜色区分。

5. **排版 token 在墨水屏模式下使用更粗字重，但不改用户已设置的字号 / 行高。**
   理由：静读天下的“字体加粗”能提升 E-Ink 可读性，但 Nagi 已有独立的阅读排版设置，覆盖用户设置会造成冲突。仅提升字重，不改字号与行高。

## Risks / Trade-offs

- [风险] 个别 composable 可能硬编码颜色或动画，绕过语义色与 `LocalNagiReduceMotion` → 缓解：按 `AGENTS.md` 增加 UI 契约测试，检查关键页面在墨水屏模式下不出现金色 / 彩色与动画。
- [风险] 灰阶映射后部分命名颜色视觉差异消失 → 缓解：保留下划线与字重差异，不依赖颜色区分语义。
- [风险] 真机 E-Ink 刷新表现无法在本地验证 → 缓解：在 `docs/design/review.md` 明确标注“未验证”，不声称硬件级残影改善。
- [权衡] 独立布尔偏好增加一条 DataStore 键，但不改变现有 schema，无需 Room 迁移。

## Migration Plan

1. `PreferenceStore` 新增 `eink_mode` 键，默认 `false`；旧安装升级后自动关闭墨水屏模式。
2. 应用启动时读取偏好并传给 `NagiTheme`；墨水屏模式开启时覆盖模糊与动画相关局部变量。
3. 回滚方式：关闭开关或删除 `eink_mode` 键，外观立即恢复原偏好，无数据迁移。

## Open Questions

无。灰阶图片、硬件刷新与分页阅读已在 Non-Goals 中明确排除。
