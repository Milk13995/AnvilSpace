# 铁砧工艺：砧空

《铁砧工艺：砧空》是铁砧工艺（AnvilCraft）的附属模组，需要与铁砧工艺一起安装。

> **开发中** · 当前仅开放源代码，尚未发布可用版本。内容与玩法可能调整。

## 许可与发布

《砧空》原创代码（含着色器程序）采用 [LGPL-3.0-only](LICENSE)，配套 [GPL 第 3 版全文](COPYING)。
原创贴图、模型等美术资源[保留所有权利](ASSETS_LICENSE)。铁砧工艺等第三方内容遵循各自的许可，见 [NOTICE.md](NOTICE.md)。

开发环境使用 JDK 21、Minecraft 1.21.1 和 NeoForge。详见 [构建配置](build.gradle)。

AnvilSpace is an [AnvilCraft](https://github.com/Anvil-Dev/AnvilCraft) add-on for Minecraft 1.21.1 on NeoForge.
Development snapshot. No playable release is available yet. Requires [AnvilCraft 1.6.0](https://modrinth.com/mod/anvilcraft/version/lD0A4Phq).

For development, Gradle uses `libs/anvilcraft-neoforge-1.21.1-1.6.0.jar` when present
and otherwise resolves the pinned release from Modrinth. Keep the development run's
`mods` folder free of duplicate AnvilCraft copies.


## 特殊行星与文明

### 第三方特殊星球

在 `data/<模组 ID>/recipe/special_celestial_body/<星球名>.json` 中使用铁砧工艺的 `anvilcraft:special_celestial_body` 配方。砧空按配方 ID 查询服务端配方管理器，不依赖目录名。使用自己的命名空间，避开 `anvilcraft` 和保留的 `anvil_plus:resource/`。已有 `landing` 或旧版 `travel` 的第三方配方沿用原着陆规则。

没有指定着陆维度时，触碰星球即可创建独立维度。普通星球使用深板岩地形，`resources.minerals` 尝试匹配深层矿，`resources.fluids` 和 `liquid_coverage` 决定可生成的流体及其覆盖范围。生物资源触发生命地貌，文明标记或供奉物优先触发文明地貌。四槽均为 64 时，匹配成功的第三方特殊配方优先于通用资源星球。

将 [示例数据包](examples/azure_planet) 目录复制到存档的 `datapacks`，执行 `/reload`。按时间、空间、质量、能量依次放入 37、10、13、16 个砧子，种子使用青金石块。示例复用铁砧工艺的星球外观。客户端可在语言文件中提供 `screen.anvilcraft.cfa.class.special.azure_planet` 译名。修改配方后重新锻造，已创建的维度保留生成时的参数和资源快照。

### 资源星球

必须先装好锻星砧增幅器。时间、空间、质量、能量四槽各放 64 个对应砧子，种子槽放一个完整方块或装有流体的容器，供电并搜索。开始搜索和生成时都要求增幅器结构完整。缺少增幅器时保留种子，成功生成后消耗种子物品（含容器）。

已生成的资源星球在拆除增幅器后仍可触碰进入。使用珍珠炮或 `/anvilplus return` 返回。

- 锻星砧上的资源星球模型及接触范围缩小至原来的 75%。星球参数、维度编号和维度内重力不变。
- 普通方块星球从 Y=0 到 64 全部铺设目标方块的默认状态。岩浆块星球另在出生点上方放置石台。方块的默认轮廓和碰撞体都必须填满一格，半砖、楼梯、栅栏等无法触发。
- 铁砧工艺负体积方块（`INegativeShapeBlock`）和带方块实体的完整方块改用浮岛。每 32×32 格有一座岛，岛间为虚空。出生岛中央有 5×5 石台。普通负体积材料构成岛体，机器和容器则间隔镶在深板岩岛表面。旧区块保留，重新锻造可创建全新的浮岛维度。
- 流体星球从 Y=0 到 15 为石头，Y=16 到 64 为目标流体源，原点海面有 7×7 石台。优先读取容器内的流体，要求流体能在世界中放置。空桶和仅存在于机器内的化学品无法生成海洋。
- 原版与模组内容使用相同规则。按注册名保存材料，缺少对应模组时跳过该星球。


## 锻星砧行星维度

同一台锻星砧上的同一颗行星有两种进入方式，目的地共用同一个维度。

- **硬！着！陆！** 直接触碰行星会从地表上方 300 格下落，着地或入水后获得进度。生存模式保留摔落伤害，请准备缓降或其他着陆手段。直接进入不会创建返程门。
- **软着陆** 装好增幅器后，使用铁砧工艺的锻星砧传送门，贴着锻星砧底层任意一边的正中放置，留出 3 宽、3 高、1 厚的空间。穿门抵达地表后获得进度。铁砧工艺在落点建立或复用返程门，等冷却结束后穿过它可返回原入口。

两项进度位于「冒险」页。恒星、黑洞、月球和虚空星球沿用铁砧工艺的行为。输入 `/anvilplus return` 可返回锻星砧引力范围外，若原位置不可用则尝试主世界出生点。行星内部不会递归开启新维度。

每个存档从 `anvil_plus:planet/3000` 开始分配编号，首次接触时登记。编号与锻星砧实例、所在维度、坐标、天体种子及天体数据绑定。原位置的同一台砧切回同一个历史天体和阶段会回到原编号。不同砧即便种子与参数完全相同、初始地形一致，也分别保存区块和建筑。拆掉并重放锻星砧可能产生新编号。

- 星环直接使用铁砧工艺虚空星球的渲染器，遵循本体客户端的 `render_overworld_like_sky_rings` 开关和 `overworld_like_sky_ring_scale` 缩放。砧空行星上的转速为本体的 4 倍。大气、云层、太阳和阴影独立于星环转速。
- 采用锻星砧的 `bodySeed` 做基础种子。大小、质量、年龄、大气和巨行星风速影响柏林噪声地形。各星球入口在原点附近，保留永夜和体素星环。未启用本体光照时沿用全亮显示。
- 行星重力按锻星砧的基础质量和半径档位计算，不计界面显示偏移。以地球质量和半径为单位，重力倍率等于质量除以半径的平方，游戏内限制在 0.1～4 倍。进入时显示实际倍率。低重力下按倍率折算生物的摔落距离，避免普通跳跃造成摔伤。高重力保留原版摔伤规则。已登记的行星直接使用原存档参数。
- 天空和远雾从锻星砧显示的星球表面贴图取色。资源星球从方块或流体的贴图与染色信息取色，资源包可影响结果。无大气时只保留微弱的星空底色。有大气时，液体覆盖率影响云量，巨行星的云带沿用星球主色，风速控制云带流动。云纹由天体种子决定。已有星球无需重新生成，多人游戏请同步更新服务端和客户端。
- 首次进入时保存资源快照。按矿物权重在深板岩中生成矿脉，优先使用同名深层矿并兼容通用矿物标签。权重表示矿脉抽取比例，实际方块数会波动。

备份时同时保留存档下的 `data/anvil_plus_planets.dat`、`dimensions/anvil_plus/planet/` 和原锻星砧所在区块。旧版 `anvil_plus:deathly_planet` 维度仍保留，旧区块不会迁移或重写。已登记的行星在服务器启动时恢复，行星数量增加会占用更多内存。

## AnvilCraft 兼容参考

兼容目标为 [官方 1.6.0 提交](https://github.com/Anvil-Dev/AnvilCraft/tree/fec2f2000b826b5d53a68440addee3460994ba79)。
本仓库不包含铁砧工艺的源码和 JAR。

| 兼容检查 | 主模组源码入口 |
| --- | --- |
| 注册与初始化 | [AnvilCraft.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/AnvilCraft.java) |
| 方块与物品 | [ModBlocks.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/init/block/ModBlocks.java) · [ModItems.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/init/item/ModItems.java) |
| 铁砧标签 | [ModBlockTags.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/init/block/ModBlockTags.java) |
| 铁砧事件 | [AnvilEventListener.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/event/anvil/AnvilEventListener.java) |
| 铁砧行为和界面 | [AnvilBlockMixin.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/mixin/AnvilBlockMixin.java) · [AnvilMenuMixin.java](https://github.com/Anvil-Dev/AnvilCraft/blob/fec2f2000b826b5d53a68440addee3460994ba79/src/main/java/dev/dubhe/anvilcraft/mixin/AnvilMenuMixin.java) |
