package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.AnvilPlus;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModChineseLanguageProvider extends LanguageProvider {
    public ModChineseLanguageProvider(PackOutput output) {
        super(output, AnvilPlus.MODID, "zh_cn");
    }

    @Override
    protected void addTranslations() {
        add("advancements.anvil_plus.hard_landing.title", "硬！着！陆！");
        add("advancements.anvil_plus.hard_landing.description", "直接跳入锻星砧中的星球，从高空降落到星球表面。");
        add("advancements.anvil_plus.soft_landing.title", "软着陆");
        add("advancements.anvil_plus.soft_landing.description", "穿过锻星砧传送门，抵达星球地表的返程门。");
        add("biome.anvil_plus.wind_scoured_flats", "风蚀荒原");
        add("biome.anvil_plus.scree_belt", "碎岩带");
        add("biome.anvil_plus.crystal_fields", "晶簇原野");
        add("itemGroup.anvil_plus.blocks", "砧空|方块");
        for (var pillar : PlanetPillar.values()) add(pillar.block.get(), pillar.zh);
        for (var stone : PlanetStone.values()) {
            add(stone.block.get(), stone.zh);
            add(stone.slab.get(), stone.zh + "台阶");
            add(stone.stairs.get(), stone.zh + "楼梯");
            add(stone.wall.get(), stone.zh + "墙");
        }
        add("item.anvil_plus.pearl_cannon", "手持珍珠炮");
        add("item.anvil_plus.gravity_crystal", "重力水晶");
        add("item.anvil_plus.gravity_crystal_amulet", "重力水晶护符");
        add("tooltip.anvil_plus.gravity_crystal_amulet", "携带时抑制重力水晶，佩戴时将自身重力稳定在 1g。");
        add("tooltip.anvil_plus.pearl_ammo", "按住右键蓄力 1.2 秒，满格后松开消耗 1 颗末影珍珠。");
        add("tooltip.anvil_plus.pearl_sky", "仰角 ≥ 75° 高速发射，月当空时登月，在行星地表返航。");
        add("tooltip.anvil_plus.pearl_energy", "电量 %s / %s FE，每发 %s FE，剩余 %s 发");
        add("tooltip.anvil_plus.pearl_power", "放入充电器，或手持此炮并在背包中携带满电电容器。");
        add("message.anvil_plus.recharging", "珍珠炮正在充能");
        add("message.anvil_plus.no_pearl", "需要末影珍珠");
        add("message.anvil_plus.surface", "请在行星地表露天发射");
        add("message.anvil_plus.missed", "未能进入轨道，请检查发射地点和时机");
        add("anvil_plus.creative.section.forging", "锻造");
        add("biome.anvil_plus.deathly_planet", "死寂星球");
        add("screen.anvilcraft.cfa.class.special.resource_flat", "方块资源星球");
        add("screen.anvilcraft.cfa.class.special.resource_ocean", "流体资源星球");
        add("message.anvil_plus.missing_material", "无法进入资源星球，缺少对应的方块或流体。");
        add("message.anvil_plus.arrive", "%s · 维度 %s · 输入 /anvilplus return 返回锻星砧附近");
        add("message.anvil_plus.unsafe", "找不到安全的落脚点");
        add("message.anvil_plus.outside", "只能在行星维度使用此命令");
        add("landform.anvil_plus.arch", "天然石拱");
        add("landform.anvil_plus.canyon", "阶梯峡谷");
        add("landform.anvil_plus.crater", "环形坑");
        add("landform.anvil_plus.peak", "刃脊山群");
        add("landform.anvil_plus.spires", "巨石林");
        add("message.anvil_plus.landform", "%s · 中心 X %s，Z %s");
        add("message.anvil_plus.no_landforms", "请在新版地形的普通行星、生命行星或文明行星上定位地貌");
        add("message.anvil_plus.not_found", "附近没有找到这种地貌");
        add("message.anvil_plus.viewpoint", "[填入观景传送指令]");
        add("itemGroup.anvil_plus", "铁砧工艺：砧空");
        add("tooltip.anvil_plus.ore", "在粉碎台上粉碎石头，随机获得 1 个粗铁、粗铜或粗金");
        add("tooltip.anvil_plus.deep_ore", "在粉碎台上粉碎深板岩，随机获得 1 个标签矿物或粗矿");
        add("jei.anvil_plus.random_one", "随机获得 1 件");
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            add(anvil.block.get(), anvil.chinese);
        }
    }
}

