package com.namelesstinkers.compat.lilacboss.modifiers;

import slimeknights.tconstruct.library.modifiers.Modifier;

/**
 * 蛰兰·防御 (orchid_armor)：
 * <ul>
 *   <li>自然亲和性：站在草方块或植物方块上获得抗性提升与生命恢复（随等级提升）；</li>
 *   <li>抗倒伏性：免疫超过 30 格的弹射物攻击；</li>
 *   <li>负面：受到的火焰伤害 ×2。</li>
 * </ul>
 * 实际效果在 {@code LilacBossEventHandler} 中统一按全身护甲等级汇总结算。
 */
public class OrchidArmorModifier extends Modifier {
}
