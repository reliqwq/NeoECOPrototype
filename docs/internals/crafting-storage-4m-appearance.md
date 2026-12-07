# 4M 合成存储的外观：为什么成型后会变暗，亮面该怎么保住

4M 存储同一套贴图分两个状态走，差别是这次"脚本方块比原版亮"的全部原因。量自 2026-12-07 的 AE2 19.2.17 和项目现有素材。

## 两条渲染路径

- **未成型**走 JSON `blockstates/simplify_crafting_storage_4m.json` → `cube_all` → `simplify_crafting_storage_4m.png`。这张是 16×32 的动画图（两帧上下叠，`mcmeta` 里 `index:0 time:32` / `index:1 time:4`），整面亮蓝绿带白框。背包图标同一张。
- **已成型**的 blockstate 指向 `simplify_crafting_storage_4m_formed`，这个模型文件是空的 `{}`——真正的几何由 `NeoECOPrototypeClient.onClientSetup` 里 `BuiltInModelHooks.addBuiltInModel` 注册。`CraftingCubeModel` 套 `CraftingStorage4MModelProvider`，后者用 AE2 的 `LightBakedModel` 叠三层：ring 边框（暗蓝灰）、base（内层面）、light（蓝绿十字，动画）。

`LightBakedModel.addInnerCube` 的字节码里，base 用普通材质画一次，light 层在 `POWERED=true` 时才 `setEmissiveMaterial(true)` 再画一次。所以 CPU 不在合成时，十字不发光，成型方块的整体亮度全靠 base 那层。

## 变暗的成因与修法

原来 base 指向 `simplify_crafting_storage_4m_base.png`——16×16 的暗灰白十字，比未成型的亮蓝绿面暗得多。原本这么设计是想让"工作中才亮"，但 KubeJS 的 `crafting_unit` builder 造的方块（如 `mega_storage`）从不真正加入 cluster，`formed` 永远是 false，一直停在亮蓝绿贴图上——于是同样的字节数，脚本方块看着比原版 4M 亮。

修法是把 `STORAGE_BASE` 改指向 `simplify_crafting_storage_4m.png`（未成型那张亮面），light 层不动。成型后 base 亮、十字仍按 `POWERED` 发光，视觉上不会糊：做过像素级叠加预览，暗灰白 + 光层、亮面、亮面 + 光层三者并排比对，亮面 + 光层明显更亮且颜色协调。守卫 `ScriptedCraftingUnitTest.formedStorageKeepsTheBrightFace` 钉住这行常量，防止改回暗壳。

`simplify_crafting_storage_4m_base.png` 现在没有代码引用，但作为美术素材留着不删。纯协处理器走 `UNIT_BASE`（`simplify_crafting_unit_base`），不受这次改动影响。

## 一条通用判据

判断"两块方块看起来亮度不同"时，先分开**未成型 JSON 面**和**成型 baked 面**两条路径，再查成型面的 base/light 两层各用哪张贴图、`POWERED` 有没有点亮 light。脚本方块几乎都卡在未成型分支——它没有真正的 cluster，不会切到成型态。
