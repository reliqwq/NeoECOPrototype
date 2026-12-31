# ME 箱子前左竖槽底端的透底洞

盈能 ME 箱子和 ECO-L1 ME 箱子的前左竖槽底端会露出脚下的地板，看着像贴图缺了一块。根因在模型不在贴图：`energized_me_chest_base.json` 的 `body_east` 西面（x=9，驱动槽右侧内壁）绑了 `#details`，而 `details.png` 是 AE2 `chest/details.png` 的带镂空副本，112 个像素 alpha=0。上游 eco 的 `eco_drive_empty.json` 同一面绑的是不透明的 `#0 = neoecoae:block/storage/casing`，我们照 AE2 箱子外壳改槽位时把它换成了带镂空的 `details`，镂空就落到了槽壁上。

具体漏点在 `details.png` 第 14 行（v=14..15，对应方块 y=1..2）、u=0..3（对应 z=0..3），也就是前左竖槽最底部。从这个角度透过 alpha=0 的 4×2 像素，槽内已经没有别的面挡着：底下的 `body_east` down 面带 `cullface: down`，被脚下的方块剔掉，于是直接看到地板。其余大面积镂空同理会把箱子东侧的外界透进来，只是正对地面时才显眼。

修法是把 `body_east` 西面改绑 `#4`（`storage_recolor/drive/drive_inside`），和 `body_west` 东面、`body_connector` 西面保持一致，三面槽壁都是不透明的内胆贴图。两只箱子的模型都继承 `energized_me_chest_base`，一处改动同时修好蓝箱和绿箱，也不用动交接包里已经定稿并钉死 sha256 的 `details.png`。`ec1_me_chest_base.json` 仍覆写 `details` 槽位，保留原贴图交接口径。

`EnergizedMEChestResourceContractTest.everyChestModelFaceUsesAnOpaqueTexture` 逐个面检查绑定贴图是否全不透明，并钉住 `body_east/west = #4`。这个洞之所以能漏出来，条件是「内壁面绑了带 cutout 的贴图 + 底面 cullface 被地板剔掉」，以后给槽壁换贴图时不能只看颜色像不像，alpha 通道也要一起过。
