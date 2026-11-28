package com.namelesstinkers.jvt.Register;

import com.namelesstinkers.jvt.Jvt;
import com.namelesstinkers.jvt.modifiers.MerorRangedModifier;
import com.namelesstinkers.jvt.modifiers.AncientSecondRounderArmorModifier;
import com.namelesstinkers.jvt.modifiers.AncientSecondRounderModifier;
import com.namelesstinkers.jvt.modifiers.BigWitchHatModifier;
import com.namelesstinkers.jvt.modifiers.BitterColdHammerModifier;
import com.namelesstinkers.jvt.modifiers.BrightLandBeastHornModifier;
import com.namelesstinkers.jvt.modifiers.BrightLandHeartModifier;
import com.namelesstinkers.jvt.modifiers.CelestialCoilvineArmorModifier;
import com.namelesstinkers.jvt.modifiers.CelestialCoilvineMeleeModifier;
import com.namelesstinkers.jvt.modifiers.CelestialCoilvineRangedModifier;
import com.namelesstinkers.jvt.modifiers.ChainBindModifier;
import com.namelesstinkers.jvt.modifiers.ChainsawModifier;
import com.namelesstinkers.jvt.modifiers.CorrosiverArmorModifier;
import com.namelesstinkers.jvt.modifiers.CorrosiverMeleeModifier;
import com.namelesstinkers.jvt.modifiers.CorrosiverRangedModifier;
import com.namelesstinkers.jvt.modifiers.DroughtWildfireShieldModifier;
import com.namelesstinkers.jvt.modifiers.FirepowerModifier;
import com.namelesstinkers.jvt.modifiers.GiantMonsterHairArmorModifier;
import com.namelesstinkers.jvt.modifiers.GiantMonsterHairMeleeModifier;
import com.namelesstinkers.jvt.modifiers.HagEyeModifier;
import com.namelesstinkers.jvt.modifiers.MagickaScaleUpgradeModifier;
import com.namelesstinkers.jvt.modifiers.MerorResistanceModifier;
import com.namelesstinkers.jvt.modifiers.MerorStandardModifier;
import com.namelesstinkers.jvt.modifiers.MountainRealmArmorModifier;
import com.namelesstinkers.jvt.modifiers.MountainRealmMeleeModifier;
import com.namelesstinkers.jvt.modifiers.MountainRealmModifier;
import com.namelesstinkers.jvt.modifiers.MountainRealmRangedModifier;
import com.namelesstinkers.jvt.modifiers.NobleUpgradeModifier;
import com.namelesstinkers.jvt.modifiers.ProsperousEnvoyModifier;
import com.namelesstinkers.jvt.modifiers.PurpleSandHagEyeModifier;
import com.namelesstinkers.jvt.modifiers.QoaikuMetalModifier;
import com.namelesstinkers.jvt.modifiers.ScalyBearScaleArmorModifier;
import com.namelesstinkers.jvt.modifiers.ScalyBearScaleModifier;
import com.namelesstinkers.jvt.modifiers.SeawaveTridentModifier;
import com.namelesstinkers.jvt.modifiers.SedimentLordArmorModifier;
import com.namelesstinkers.jvt.modifiers.SedimentLordMeleeModifier;
import com.namelesstinkers.jvt.modifiers.SedimentLordRangedModifier;
import com.namelesstinkers.jvt.modifiers.SerponAlloyArmorModifier;
import com.namelesstinkers.jvt.modifiers.SerponAlloyMeleeModifier;
import com.namelesstinkers.jvt.modifiers.SerponAlloyModifier;
import com.namelesstinkers.jvt.modifiers.SerponArmorModifier;
import com.namelesstinkers.jvt.modifiers.SerponMeleeModifier;
import com.namelesstinkers.jvt.modifiers.SerponPowerhouseArmorModifier;
import com.namelesstinkers.jvt.modifiers.SerponPowerhouseMeleeModifier;
import com.namelesstinkers.jvt.modifiers.SerponRangedModifier;
import com.namelesstinkers.jvt.modifiers.TestModifier;
import com.namelesstinkers.jvt.modifiers.VillagerMetalArmorModifier;
import com.namelesstinkers.jvt.modifiers.VillagerMetalMeleeModifier;
import com.namelesstinkers.jvt.modifiers.VillagerMetalModifier;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.StaticModifier;

/** 修饰器注册位。scroll_cast = 卷轴·法术刻印(联动 Jerotes仓库 魔法体系)。 */
public class JvtModifier {
    public static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(Jvt.MODID);

    /** 贵族强化的 ID，供 {@code NobleFactionEvents} 的阵营判定使用。 */
    public static final ModifierId NOBLE_UPGRADE = new ModifierId(Jvt.MODID, "noble_upgrade");

    /** 互为排斥的武器能力强化 ID（火力倾泻 / 苦寒之锤 已改为兼容，不再参与判定）。 */
    public static final ModifierId CHAINSAW = new ModifierId(Jvt.MODID, "chainsaw");
    public static final ModifierId SEAWAVE_TRIDENT = new ModifierId(Jvt.MODID, "seawave_trident");
    public static final ModifierId DROUGHT_WILDFIRE_SHIELD = new ModifierId(Jvt.MODID, "drought_wildfire_shield");

    // 注：scroll_cast / fire_apostle 由 galtc2 的 compat.jerotes.JerotesModifiers 注册
    //（那份是 jvt 实现的 galtc2 适配版，且只在装了 J村 时加载），这里不再重复注册。
    /** 占位测试特性(材料通用，后续替换)。 */
    public static final StaticModifier<TestModifier> test =
            MODIFIERS.register("test", TestModifier::new);

    /** 莫厄减伤(普通莫厄=莫厄金属套特性): 非莫厄伤害减伤, 穿戴件数叠加等级(1-4)。 */
    public static final StaticModifier<MerorResistanceModifier> merorResistance =
            MODIFIERS.register("meror_resistance", MerorResistanceModifier::new);

    /** 莫厄制式(精炼莫厄特性): 全套夜视/真视/力量/隐身/加速 + 减伤/免疫。 */
    public static final StaticModifier<MerorStandardModifier> merorStandard =
            MODIFIERS.register("meror_standard", MerorStandardModifier::new);

    /** 巨怪毛·护甲特性(御寒): 冰冻类伤害按件数减伤。 */
    public static final StaticModifier<GiantMonsterHairArmorModifier> giantMonsterHairArmor =
            MODIFIERS.register("giant_monster_hair_armor", GiantMonsterHairArmorModifier::new);

    /** 巨怪毛·近战特性(霜噬): 命中附加等量冰冻伤害。 */
    public static final StaticModifier<GiantMonsterHairMeleeModifier> giantMonsterHairMelee =
            MODIFIERS.register("giant_monster_hair_melee", GiantMonsterHairMeleeModifier::new);

    /** 贵族强化: 前置古二轮金属, 护甲阵营免疫, 近战命中召唤复魂尸。 */
    public static final StaticModifier<NobleUpgradeModifier> nobleUpgrade =
            MODIFIERS.register("noble_upgrade", NobleUpgradeModifier::new);

    /** 魔鳞升级: 前置鳞熊鳞片, 护甲元素/魔法减伤与全套效果。 */
    public static final StaticModifier<MagickaScaleUpgradeModifier> magickaScaleUpgrade =
            MODIFIERS.register("magicka_scale_upgrade", MagickaScaleUpgradeModifier::new);

    /** 鳞熊鳞片·特性: 对友好生物造成的伤害 +20%(每级)。 */
    public static final StaticModifier<ScalyBearScaleModifier> scalyBearScale =
            MODIFIERS.register("scaly_bear_scale", ScalyBearScaleModifier::new);
    /** 村民金属·特性(村民之力): 附近每只村民 +5% 攻击/防御。原词条保留注册，供旧存档里的工具继续生效。 */
    public static final StaticModifier<VillagerMetalModifier> villagerMetal =
            MODIFIERS.register("villager_metal", VillagerMetalModifier::new);
    /** 村民金属·乡勇(攻击侧): 附近每只村民 +5% 近战伤害。 */
    public static final StaticModifier<VillagerMetalMeleeModifier> villagerMetalMelee =
            MODIFIERS.register("villager_metal_melee", VillagerMetalMeleeModifier::new);
    /** 村民金属·庇护(防御侧): 附近每只村民 -5% 承伤(封顶 80%)。 */
    public static final StaticModifier<VillagerMetalArmorModifier> villagerMetalArmor =
            MODIFIERS.register("villager_metal_armor", VillagerMetalArmorModifier::new);

    /** 奴制监督者·捆缚: 近战命中几率给目标施加麻醉。 */
    public static final StaticModifier<ChainBindModifier> chainBind =
            MODIFIERS.register("chain_bind", ChainBindModifier::new);

    /** 火力倾泻者·链锯: 长按范围劈砍并造成流血。 */
    public static final StaticModifier<ChainsawModifier> chainsaw =
            MODIFIERS.register("chainsaw", ChainsawModifier::new);

    /** 火力倾泻者·弩: 5倍蓄力速度 + 弹射物无视受击冷却。 */
    public static final StaticModifier<FirepowerModifier> firepower =
            MODIFIERS.register("firepower", FirepowerModifier::new);

    /** 苦寒之锤: 按下落高度追加近战伤害。 */
    public static final StaticModifier<BitterColdHammerModifier> bitterColdHammer =
            MODIFIERS.register("bitter_cold_hammer", BitterColdHammerModifier::new);

    /** 大巫婆之帽(升级槽): 魔法减伤30% + 魔法吸收。 */
    public static final StaticModifier<BigWitchHatModifier> bigWitchHat =
            MODIFIERS.register("big_witchs_hat", BigWitchHatModifier::new);

    /** 鬼婆之眼(能力槽): 夜视 + 清失明/黑暗。 */
    public static final StaticModifier<HagEyeModifier> hagEye =
            MODIFIERS.register("hag_eye", HagEyeModifier::new);

    /** 紫沙鬼婆之眼(能力槽): 夜视 + 清失明/黑暗 + 看穿目标隐身。 */
    public static final StaticModifier<PurpleSandHagEyeModifier> purpleSandHagEye =
            MODIFIERS.register("purple_sand_hag_eye", PurpleSandHagEyeModifier::new);

    /** 鲙酷金属·特性: 佩戴/手持时水下呼吸。 */
    public static final StaticModifier<QoaikuMetalModifier> qoaikuMetal =
            MODIFIERS.register("qoaiku_metal", QoaikuMetalModifier::new);

    /** 骇浪三叉戟(能力槽): 蓄力施放宝石海浪法术。 */
    public static final StaticModifier<SeawaveTridentModifier> seawaveTrident =
            MODIFIERS.register("seawave_trident", SeawaveTridentModifier::new);

    /** 蛇龙合金·特性: 火系承伤-10%/输出+15%(每件)。原词条保留注册。 */
    public static final StaticModifier<SerponAlloyModifier> serponAlloy =
            MODIFIERS.register("serpon_alloy", SerponAlloyModifier::new);
    /** 蛇龙合金·龙炎(攻击侧): 只提升火系输出。 */
    public static final StaticModifier<SerponAlloyMeleeModifier> serponAlloyMelee =
            MODIFIERS.register("serpon_alloy_melee", SerponAlloyMeleeModifier::new);
    /** 蛇龙合金·龙鳞(防御侧): 只降低火系承伤。 */
    public static final StaticModifier<SerponAlloyArmorModifier> serponAlloyArmor =
            MODIFIERS.register("serpon_alloy_armor", SerponAlloyArmorModifier::new);

    /** 蛇龙强者·极炎(攻击侧): 只提升火系输出。 */
    public static final StaticModifier<SerponPowerhouseMeleeModifier> serponPowerhouseMelee =
            MODIFIERS.register("serpon_powerhouse_melee", SerponPowerhouseMeleeModifier::new);
    /** 蛇龙强者·极御(防御侧): 只降低火系承伤。 */
    public static final StaticModifier<SerponPowerhouseArmorModifier> serponPowerhouseArmor =
            MODIFIERS.register("serpon_powerhouse_armor", SerponPowerhouseArmorModifier::new);

    /** 旱火野火盾牌(能力槽): 蓄力施放蛇龙火舌法术。 */
    public static final StaticModifier<DroughtWildfireShieldModifier> droughtWildfireShield =
            MODIFIERS.register("drought_wildfire_shield", DroughtWildfireShieldModifier::new);

    /** 明路巨兽角(无槽位): 近战伤害随目标体型增大。 */
    public static final StaticModifier<BrightLandBeastHornModifier> brightLandBeastHorn =
            MODIFIERS.register("bright_land_beast_horn", BrightLandBeastHornModifier::new);

    /** 明路之心(无槽位): 佩戴时提升最大生命值。 */
    public static final StaticModifier<BrightLandHeartModifier> brightLandHeart =
            MODIFIERS.register("bright_land_heart", BrightLandHeartModifier::new);


    /** 镇山·特性: 震慑/击飞/虚弱/清状态。 */
    public static final StaticModifier<MountainRealmModifier> mountainRealm =
            MODIFIERS.register("mountain_realm", MountainRealmModifier::new);

    /** 古二轮金属·特性: 复魂尸杀手(对沉降类生物追加伤害)。 */
    public static final StaticModifier<AncientSecondRounderModifier> ancientSecondRounder =
            MODIFIERS.register("ancient_second_rounder", AncientSecondRounderModifier::new);

    /** 古二轮金属·防御特性: 复魂尸/沉降类伤害减免 25%。 */
    public static final StaticModifier<AncientSecondRounderArmorModifier> ancientSecondRounderArmor =
            MODIFIERS.register("ancient_second_rounder_armor", AncientSecondRounderArmorModifier::new);

    /** 鳞熊鳞片·防御特性: 中立生物伤害减免 20%。 */
    public static final StaticModifier<ScalyBearScaleArmorModifier> scalyBearScaleArmor =
            MODIFIERS.register("scaly_bear_scale_armor", ScalyBearScaleArmorModifier::new);

    /** 莫厄箭（莫厄 / 精炼莫厄 远程）：箭矢命中追加伤害。 */
    public static final StaticModifier<MerorRangedModifier> merorBolt =
            MODIFIERS.register("meror_bolt", MerorRangedModifier::new);

    /** 蚀龙兽·近战/防御/远程 */
    public static final StaticModifier<CorrosiverMeleeModifier> corrosiverMelee =
            MODIFIERS.register("corrosiver_melee", CorrosiverMeleeModifier::new);
    public static final StaticModifier<CorrosiverArmorModifier> corrosiverArmor =
            MODIFIERS.register("corrosiver_armor", CorrosiverArmorModifier::new);
    public static final StaticModifier<CorrosiverRangedModifier> corrosiverRanged =
            MODIFIERS.register("corrosiver_ranged", CorrosiverRangedModifier::new);

    /** 贵族金属（沉降领主·近战/防御/远程） */
    public static final StaticModifier<SedimentLordMeleeModifier> sedimentLordMelee =
            MODIFIERS.register("sediment_lord_melee", SedimentLordMeleeModifier::new);
    public static final StaticModifier<SedimentLordArmorModifier> sedimentLordArmor =
            MODIFIERS.register("sediment_lord_armor", SedimentLordArmorModifier::new);
    public static final StaticModifier<SedimentLordRangedModifier> sedimentLordRanged =
            MODIFIERS.register("sediment_lord_ranged", SedimentLordRangedModifier::new);

    /** 蛇龙·近战/防御/远程 */
    public static final StaticModifier<SerponMeleeModifier> serponMelee =
            MODIFIERS.register("serpon_melee", SerponMeleeModifier::new);
    public static final StaticModifier<SerponArmorModifier> serponArmor =
            MODIFIERS.register("serpon_armor", SerponArmorModifier::new);
    public static final StaticModifier<SerponRangedModifier> serponRanged =
            MODIFIERS.register("serpon_ranged", SerponRangedModifier::new);

    /** 繁兴使者（近战/远程） */
    public static final StaticModifier<ProsperousEnvoyModifier> prosperousEnvoy =
            MODIFIERS.register("prosperous_envoy", ProsperousEnvoyModifier::new);

    /** 镇山大王·近战/防御/远程 */
    public static final StaticModifier<MountainRealmMeleeModifier> mountainRealmMelee =
            MODIFIERS.register("mountain_realm_melee", MountainRealmMeleeModifier::new);
    public static final StaticModifier<MountainRealmArmorModifier> mountainRealmArmor =
            MODIFIERS.register("mountain_realm_armor", MountainRealmArmorModifier::new);
    public static final StaticModifier<MountainRealmRangedModifier> mountainRealmRanged =
            MODIFIERS.register("mountain_realm_ranged", MountainRealmRangedModifier::new);

    /** 盘螺仙蔓·近战/防御/远程 */
    public static final StaticModifier<CelestialCoilvineMeleeModifier> celestialCoilvineMelee =
            MODIFIERS.register("celestial_coilvine_melee", CelestialCoilvineMeleeModifier::new);
    public static final StaticModifier<CelestialCoilvineArmorModifier> celestialCoilvineArmor =
            MODIFIERS.register("celestial_coilvine_armor", CelestialCoilvineArmorModifier::new);
    public static final StaticModifier<CelestialCoilvineRangedModifier> celestialCoilvineRanged =
            MODIFIERS.register("celestial_coilvine_ranged", CelestialCoilvineRangedModifier::new);

    public static void register() {
    }
}
