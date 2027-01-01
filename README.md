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

## Workshop anvils

Use a crafting table. Fill the top row, centre slot and bottom row for the two starter anvils.

| Workshop | Top row | Centre and bottom | Block ID |
| --- | --- | --- | --- |
| Heartwood Anvil · 橡木心材砧 | Any logs | Any planks | `anvil_plus:heartwood_anvil` |
| Deepslate Anvil · 深板岩砧 | Polished deepslate | Cobbled deepslate | `anvil_plus:ruins_anvil` |

For the other anvils, place four AnvilCraft brass ingots in the corners and an intact
vanilla anvil in the middle. The top centre ingredient selects the workshop.
Leave the remaining three slots empty.

| Workshop | Top centre | Block ID |
| --- | --- | --- |
| Keel · 龙骨罗盘砧 | Compass | `anvil_plus:keel_anvil` |
| Vesper · 暮钟砧 | Bell | `anvil_plus:vesper_anvil` |
| Apiary · 蜂房砧 | Honeycomb block | `anvil_plus:apiary_anvil` |
| Scriptorium · 墨契砧 | Book and quill | `anvil_plus:scriptorium_anvil` |
| Twin Piston · 双缸锻压砧 | Piston | `anvil_plus:compressor_anvil` |
| Induction Anvil · 感应线圈砧 | Lightning rod | `anvil_plus:dynamo_anvil` |
| Clockwork Anvil · 擒纵齿轮砧 | Clock | `anvil_plus:escapement_anvil` |
| Lightning Anvil · 闪电铁砧 | Cherry log | `anvil_plus:sakura_anvil` |
| Sunstone Anvil · 砂岩日轮砧 | Chiseled sandstone | `anvil_plus:dune_anvil` |
| Ore Anvil · 矿石砧 | Diamond ore | `anvil_plus:diamond_vein_anvil` |
| Deep Ore Anvil · 深层矿砧 | Deepslate redstone ore | `anvil_plus:redstone_vein_anvil` |

闪电铁砧从上方落在避雷针上时，每次落地会召唤一道原版闪电并使避雷针通电。
晴天也能触发。直接把铁砧放在避雷针上不会触发。闪电可能伤害附近实体或引燃方块。

All thirteen use the standard anvil menu and falling behaviour. They belong to the
Minecraft anvil tags and AnvilCraft's `cant_broken_anvil` block tag.

## 手持珍珠炮

在创造栏「锻造」分组取出 `anvil_plus:pearl_cannon`，或在工作台按下表合成。

| 左 | 中 | 右 |
|---|---|---|
| 黄铜锭 | 黄铜锭 | 黄铜锭 |
| 加速环 | 末影珍珠 | 末影之眼 |
| 空 | 空 | 铁锭 |

工作台合成的珍珠炮初始电量为零。将炮放进接通电网的铁砧工艺充电器，或手持珍珠炮并在背包中携带满电的电容器或超级电容器。换装由铁砧工艺处理，完成后返还空电容器。物品栏蓝条显示剩余电量，悬停可查看电量和可用发数。旧存档中没有电量记录的炮沿用本体武器的默认初始电量。

默认容量为 640,000,000 FE，跟随铁砧工艺配置 `energy_weapon_max_energy`。普通射击与垂直发射均消耗一颗末影珍珠和 2,000,000 FE，普通满电容器能提供 4 发，满电超级电容器能提供 80 发。如果配置容量低于单发耗电量，每发消耗一整管电。创造模式免弹药和电量。

充能完成后，按住右键蓄力 1.2 秒（24 刻）。准星下方的铜框蓄力条亮满并出现两侧箭头后，松手发射。提前松手不消耗电量和珍珠，也不进入冷却。发射冷却 24 刻。普通射击初速为每刻 3.5 格，按末影珍珠命中规则传送。发射时的青白色电弧为视觉效果，不引雷或点火。

仰角达到 75° 时自动竖直发射，初速每刻 44 格。请避开树冠、屋檐等障碍。珍珠越过 Y=512 且上升速度足够时触发旅行。

- 在主世界，登月由铁砧工艺判定。默认天空需在午夜前后 1000 刻内发射，特殊天空以月亮当空为准。在月球返回主世界同样遵循铁砧工艺规则。
- 在本模组的行星地表露天发射，无需等待午夜。返回原锻星砧引力范围外，原位置不可用时尝试主世界出生点。未能进入轨道的高速珍珠会自动消散。

[手持珍珠炮模型](src/main/resources/assets/anvil_plus/models/item/pearl_cannon.json) · [物品贴图](src/main/resources/assets/anvil_plus/textures/item/pearl_cannon.png)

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

以下为铁砧工艺 1.6.0 默认配方。将种子物品放入锻星砧，按表格设置四项砧子数量，搜索成功后触碰天体进入。自定义数据包改动配方时以游戏内数据为准。

| 行星 | 种子物品 | 时间 | 空间 | 质量 | 能量 | 地貌和天空 |
|---|---|---:|---:|---:|---:|---|
| 血肉星球 | 腐肉块 | 40 | 10 | 9 | 17 | 赤色丘陵、骨质岩脊、锈红云雾 |
| 中空星球 | 负物质块 | 60 | 10 | 1 | 17 | 黑石与黑曜石地壳、天坑、地下空腔、紫色光弧 |
| 智慧星球 | 时空超算 | 58 | 12 | 12 | 18 | 经验流体海、网格台地、青绿色极光 |
| 错误星球 | 创造发电机 | 64 | 64 | 64 | 64 | 错位台阶、黑紫断层、闪动的方形光斑 |

类主世界（草方块，32、14、20、16）使用铁砧工艺本体的着陆门前往 `anvilcraft:overworld_like`。砧空不再接管触碰或为它分配编号。已登记的旧编号维度继续随存档加载，建筑不会自动迁移到本体维度。管理员可用 `/execute in anvil_plus:planet/3000 run tp @s X Y Z` 回到旧建筑，请替换成实际编号和安全坐标。

普通行星按锻星砧实际产生的资源判定。时间 34、空间 10、质量 11、能量 16 可用于搜索温和的中等液体覆盖岩石行星，仍需随机生成大气和生命。

- 生物物品或生物流体列表非空时，采用生命地形。大陆有草地、橡树和白桦，海岸有沙滩。牛肉、羊肉、鸡蛋、鳕鱼等常见资源分别对应陆生或水生生物。无法映射到实体的物品沿用地下补给桶。
- 低等文明标记或供奉物品优先于普通生命。新建文明维度在 X=24、Z=24 附近有木屋、村民和小路，远处合适的平地也可能生成聚落。
- 同一锻星砧上的同一颗星球切换普通、生命、文明阶段时分别保存维度。恢复同一种子、天体参数和阶段可回到原编号。升级前已生成的区块不补建聚落，继续探索新区块即可。
- 特殊地貌使用独立大陆、山带、河道和地表规则，保留自定义天空、巨构星环、行星重力与珍珠炮返航。客户端和服务端需要同步更新。

## 星球岩层

普通行星的冷热岩面连续覆盖一层。极寒和寒冷行星使用附霜深板岩，灼热和炎热行星使用灼热深板岩。坡面台阶本身就是覆盖层。原来的裂缝分布只决定少量原版雪块和岩浆块的位置，下面保留一层对应岩石。温和行星保持原貌。旧区块会显示新贴图，地形分布只在新生成的区块生效。

附霜深板岩使用手绘冰晶顶面和霜沿，灼热深板岩使用三帧插值动画和熔岩沿。两者的底面都保留深板岩，台阶和楼梯沿用对应的顶面。埋藏的岩块显示冰纹或热裂纹，挖开或重新覆盖时随上方方块更新。灼热深板岩不会造成踩踏伤害。地表点缀的原版岩浆块仍保留原版行为。

霜沿、熔岩沿和裂纹会在加载方块图集时叠加到资源包中的深板岩上。

在创造模式的「砧空|方块」中可以找到两种岩石的整块、台阶、楼梯和墙。用工作台或切石机可以把整块加工成三种变体。

### 普通行星的生物群系

同一颗普通行星的群系分布由锻星砧生成的种子决定。风蚀荒原保留开阔视野，碎岩带容易出现密集的碎片，晶簇原野更常见立起的晶体和较高的柱群。岸线偏向薄片，坡脚偏向扇形堆积，冷热裂缝附近偏向结晶。入口半径 12 格内不生成这些装饰。

| F3 群系 ID | 名称 |
| --- | --- |
| `anvil_plus:wind_scoured_flats` | 风蚀荒原 |
| `anvil_plus:scree_belt` | 碎岩带 |
| `anvil_plus:crystal_fields` | 晶簇原野 |

可在普通行星内用 `/locate biome anvil_plus:crystal_fields` 等命令寻找。已有区块保留原群系和方块，建议在新星球上查看。特殊主题、资源星球和类主世界沿用各自的生成方式。

地物材质跟随温度。温和行星有板岩碎片、扇状板岩、棱脊板岩和板岩晶洞，寒冷行星有霜鳞、霜花、梳状冰晶和杯状霜晶，炎热行星有硫华薄壳、阶状硫华、硫晶芽和冠状硫晶。均可在「砧空|方块」中找到。

### 柱状地物与空气粒子

普通行星的新区块会在完整、干燥的岩面或冰面上散布小型柱群，避开原点半径 12 格。寒冷与极寒生成冰柱、冰牙柱、簇晶冰柱、刃脊冰柱。温和生成石柱、双峰石柱、断层石柱、伞岩石柱。炎热与灼热生成熔岩柱、裂隙熔岩柱、火口熔岩柱、喷泉熔岩柱。熔岩柱亮度为 10，开口冒烟并溅出火星，不释放流体。12 款均可用镐采集，也在「砧空|方块」中提供。

柱体的渲染和碰撞共用 `PlanetPillar` 中的尺寸。每个坐标单位对应 16×16 贴图的一个像素，修改后运行 `runData` 即可更新模型。

所有砧空星球维度均有本地空气粒子，按星球主题、温度和大气密度变化。无大气时只有少量浮尘或冰晶，镜头浸入液体时暂停生成。

## 行星地貌与取景

**首次进入一颗新星球**即可体验新版地形。已经分配编号的星球继续使用原有生成规则，包括以后探索的区块。要保留老基地又在同一存档里拍新地貌，可以在另一台锻星砧上生成星球。无需删除区块或存档。

首次登记的普通气态巨星使用独立的风切变地形。相邻的东西向急流反向拉伸山脊和沟谷，在交界处卷曲。涡旋中心下陷，周围形成环形高地和旋臂。风速控制扭曲程度，大气密度、质量和年龄影响高差，种子决定细节。地形生成后固定，入口附近保留平缓落脚区。已登记的气态巨星沿用原生成器，避免新旧区块接缝。

普通岩石行星、冰巨星、生命和文明行星以起伏平原为主。无大气行星的山带更稀疏，平原保留缓坡和浅谷。有大气的行星保留较多丘陵。局部仍能找到下表的地貌，极寒行星和炎热行星的首个地标分别偏向山峰和环形坑。资源星球、类主世界和血肉、中空、智慧、错误星球保留各自的生成规则。

地形设计参考 [Luanti Mapgen V7](https://github.com/luanti-org/luanti/blob/master/src/mapgen/mapgen_v7.cpp) 分开生成基础高度和山地的思路。砧空的山带权重、缓坡和局部地标由行星参数控制。

自定义天空的行星使用铁砧工艺本体的月面光照和阴影，质量随客户端的 `mun_lighting_quality` 设置变化。太阳在原点沿用大气着色器原有的方向，移动到不同位置时使用本体的月面坐标变换，时间流逝不会推动太阳。开启外部光影包时遵循本体的渲染接管规则。光照对已有星球同样生效。

| 在行星内输入（需要 2 级命令权限） | 地貌 | 取景建议 |
| --- | --- | --- |
| `/anvilplus locate arch` | 天然石拱 | 从低处穿过拱洞，让星环从洞口露出来 |
| `/anvilplus locate canyon` | 阶梯峡谷 | 沿河床或干谷贴地飞行，抬升到两侧台地 |
| `/anvilplus locate peak` | 刃脊山群 | 沿山脊斜向掠过，极寒行星可以拍雪线 |
| `/anvilplus locate crater` | 环形坑 | 从坑沿拉高俯拍，地表流体由星球资源决定 |
| `/anvilplus locate spires` | 巨石林 | 低空绕过高低错落的岩柱 |

先正常进入行星，再切换到旁观模式。命令只根据种子查找附近的地貌中心，不会强制加载区块。旁观者可点击消息中的观景链接，在聊天框中检查带朝向的传送指令，按回车执行。机位按原始地形估算，不考虑后来的建筑。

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
- 深板岩表面会露出 1～3 格厚的局部岩层。河床和岸边有砂砾、凝灰岩，极寒行星有方解石，炎热行星有玄武岩与黑石。陆地零星生成碎石堆和石柱，入口半径 8 格内保留原地貌。
- 高地与平原按天体种子分区，断崖沿弯曲的断层线延伸。河道穿越高山时切出深谷，崖壁上能看到随地层起伏的岩带。入口和首个文明聚落附近保留平缓的过渡地带。
- 普通地形的半砖缓坡在一格高差的低侧生成，周围有更低地面时跳过，避免引入一格半的落差。地表材质决定使用深板岩圆石、凝灰岩、安山岩或黑石台阶。入口 8 格内、液体和冰盖上不铺半砖。
- 有大气的星球按行星种子随机确定雾的浓度，重进后保持一致。稀薄大气只在远处起淡雾，气态巨星约在 2～6 格开始起雾，24～46 格外完全遮蔽地形，实际距离受客户端视距限制。无大气时沿用原版视距雾。
- 液体覆盖率控制河谷和海域。无地表液体时保留干河谷，资源表中的流体仍可在地下形成储层。极寒水面结冰。巨行星采用可行走的深板岩地表，按资源表生成冰层或流体。
- 不可放置但有桶的流体、缺少深层矿版本的矿物和其他物品资源进入地下补给桶。没有可用物品或桶的资源会跳过。

备份时同时保留存档下的 `data/anvil_plus_planets.dat`、`dimensions/anvil_plus/planet/` 和原锻星砧所在区块。旧版 `anvil_plus:deathly_planet` 维度仍保留，旧区块不会迁移或重写。已登记的行星在服务器启动时恢复，行星数量增加会占用更多内存。

## 落砧获取资源

从下到上放置空炼药锅、一个原料方块、至少一格空气，再让指定的铁砧落下。原料会在原位变成一个产物方块，铁砧和炼药锅可继续使用。采集矿石按原版挖掘规则结算。树叶需要放成方块，不能只丢一个树叶物品。

| 铁砧 | 原料 → 产物 |
| --- | --- |
| 橡木心材砧 | 橡树、云杉、白桦、丛林、金合欢、深色橡树、红树、樱花的树叶 → 对应原木 |
| 橡木心材砧 | 下界疣块 → 绯红菌柄，诡异疣块 → 诡异菌柄 |
| 深板岩砧 | 石头 → 深板岩，圆石 → 深板岩圆石，石砖 → 深板岩砖 |
| 砂岩日轮砧 | 沙子 → 砂岩，红沙 → 红砂岩 |
| 龙骨罗盘砧 | 干海带块 → 海晶石 |
| 暮钟砧 | 方解石 → 紫水晶块 |
| 蜂房砧 | 干草捆 → 蜜脾块 |

### 掉落矿物物品

将原料物品丢在粉碎台上，让对应的矿砧落下。每次消耗一个原料，向粉碎台下方输出一件随机产物。两种砧都不会产出矿石方块。

| 铁砧 | 原料 | 随机产物 |
| --- | --- | --- |
| 矿石砧 | 石头 | 粗铁、粗铜、粗金，各占三分之一 |
| 深层矿砧 | 深板岩 | 原版和模组粗矿或矿石的非方块采掘掉落，例如钻石、红石粉、煤炭 |

两条配方沿用铁砧工艺的 `anvilcraft:item_crush` 配方类型。`anvil_plus:ore_crush` 序列化器负责专用铁砧条件与随机掉落。旧的空炼药锅上放置原料方块的用法仍可用。
深层矿砧会在服务器加载或重载数据包时收集 `c:raw_materials` 物品标签、
`c:ores` 和 `c:ores_in_ground` 方块与物品标签及它们的子标签。
每种粗矿物品和每种矿石方块各占一个候选位。同一物品或方块命中多个标签只计一次。
抽到矿石时按无附魔下界合金镐计算掉落，排除矿石方块等方块物品，保留红石粉；若没有合适掉落，改抽粗矿。
不处理带方块实体的矿石。未注册这些标签的模组可通过数据包补充标签。
两款铁砧的注册 ID 保留不变。其他铁砧不再通过本附属的配方产出矿石。

其余 18 条 [压榨配方](src/main/resources/data/anvil_plus/recipe/squeezing) 使用铁砧工艺的 `anvilcraft:squeezing` 类型。可在数据包中用同名 JSON 覆盖。

### 可选的 JEI

13 款铁砧会出现在铁砧工艺的方块压合、压榨等 17 个分类的左侧工具栏。固定配方沿用铁砧工艺的压榨分类。按 U 查矿砧用途，或在候选产物上按 R 查铁砧工艺的「物品粉碎」。每次只产出 1 件，产物格轮换显示候选物品。深层矿砧自动读取粗矿标签，其他掉落展示常见示例。数据包可用物品标签 `anvil_plus:deep_ore_previews` 补充示例，实际掉落由服务端决定。

开发环境检测到 `libs/jei-1.21.1-neoforge-19.70.0.469.jar` 时会自动加载。用 `-PwithoutJei` 可临时关闭。发布包不包含 JEI，玩家和服务器无需安装 JEI。

开发环境也会从 `libs/` 加载 Mekanism 及其官方附属 Generators、Tools、Additions（Minecraft 1.21.1，版本 10.7.20.86）。缺少本体时会跳过整组，附属可单独移除。使用 `-PwithoutMek` 临时关闭整组，可与 `-PwithoutJei` 同用。这些模组仅供本地运行测试，发布包不包含它们，玩家和服务器均可选装。


## 模型和贴图

[13 款铁砧模型](src/main/resources/assets/anvil_plus/models/block)由 Blockbench 制作。主体分为砧台、砧腰和底座，
橡木心材砧、深板岩砧、砂岩日轮砧、矿石砧、深层矿砧、感应线圈砧、擒纵齿轮砧不使用描边，其他款式的描边单独分组。砧腰上下接触面不渲染。游戏模型继承 `minecraft:block/template_anvil`。

在 `src/main/resources/assets/anvil_plus/textures/block` 下，每种铁砧分别使用
`<id>.png`、`<id>_side.png`、`<id>_top.png` 和 `<id>_bottom.png` 四张 16×16 贴图。
有描边的款式中，`<id>_outline.png` 是独立的 16×48 三帧描边，同名的 `.png.mcmeta` 使用 0 → 1 → 2 → 1
循环，每帧 5 tick，启用插值。闪电铁砧保留 `sakura_anvil` 文件名及注册 ID。

修改模型后将 Java 方块模型导出到同一命名空间的 `models/block`，保留描边的
`neoforge_data` 亮度设置。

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

旧存档升级前请先备份。模组 ID 已从 `xeno_synthesis` 改为 `anvil_plus`。
13 种铁砧的方块和物品都保留了旧 ID 别名。请移除旧版 JAR，再放入新版。
自定义资源包和数据包请改用新命名空间。
已移除旧武器、材料、祭坛和技能实体。旧存档中这些被移除的内容可能在加载后丢失。
