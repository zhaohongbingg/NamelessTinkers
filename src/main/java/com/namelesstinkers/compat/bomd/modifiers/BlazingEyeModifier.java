package com.namelesstinkers.compat.bomd.modifiers;

import com.cerbon.bosses_of_mass_destruction.entity.custom.gauntlet.LaserAction;
import com.cerbon.bosses_of_mass_destruction.sound.BMDSounds;
import com.cerbon.bosses_of_mass_destruction.util.BMDUtils;
import com.namelesstinkers.compat.bomd.entity.BlazingBeamEntity;
import com.namelesstinkers.compat.bomd.entity.BomdEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 祐天寺美汐 (blazing_eye) —— 祸乱鬼魅 联动强化。
 * <p>
 * 按住右键射出一道激光，照下界铁掌那套来做：射线打到哪就结算到哪，
 * 而不是"发射一个会飞的弹丸"。
 * <ul>
 *   <li>射线从玩家眼睛沿视线出发，长度走 BOMD 的口径
 *       （{@link LaserAction#extendLaser}：眼睛 + 单位方向 × 30 格），被方块挡住就<b>截断</b>；</li>
 *   <li>每 {@value #DAMAGE_INTERVAL} tick 结算一次，所以按住不放是持续掉血；</li>
 *   <li>命中判定仍用 BOMD 的 {@link BMDUtils#findEntitiesInLine} 找线段上的实体
 *       （穿透式，线上所有活体都会吃）；伤害源换成了 {@code nameless_tinkers:linkage}
 *       （见 {@link BomdHelper#linkageHit}）—— BOMD 的 {@code shield_piercing} 没带
 *       {@code bypasses_cooldown}，会被 20 tick 无敌帧吃掉，导致整段持续射击只生效第一下；</li>
 *   <li>起手放 BOMD 的蓄力音效 {@link BMDSounds#GAUNTLET_LASER_CHARGE}。</li>
 * </ul>
 * <b>光束视觉（直接用 BOMD 现成的激光，染红）</b>：{@code nameless_tinkers:blazing_beam}（{@link BlazingBeamEntity}）
 * 作为渲染载体，客户端 {@code BlazingBeamRenderer} 调 BOMD 的 {@code VanillaCopies.renderBeam}
 * + 它 jar 内的 {@code gauntlet_beam.png}（白/灰贴图，颜色由顶点色决定），和下界铁掌手炮激光同一套，
 * 只把颜色传成红色。服务端这里只负责每 tick 刷新
 * <ul>
 *   <li>一个玩家同时只有一束（{@link #ACTIVE_BEAMS} 按 UUID 复用一个实体）；</li>
 *   <li>实体位置 = 玩家<b>脚底</b>（{@code renderBeam} 内部自己抬 eyeHeight），终点是命中点；</li>
 *   <li>停手后没人再刷新，实体 {@value BlazingBeamEntity#DEFAULT_LIFETIME} tick 内自然 {@code discard()}。</li>
 * </ul>
 * <p>
 * 伤害仍每 {@value #DAMAGE_INTERVAL} tick 结算一次。
 * <p>
 * <b>关于资源</b>：直接调用 BOMD 的渲染方法，不复制资源；没装 BOMD 时这些类不会被加载。
 * <p>
 * 下界铁掌的 {@link LaserAction} 本身是实例类、构造要 {@code GauntletEntity}，
 * 且 {@code applyLaser} / {@code applyLaserToEntities} 都是 private，外部调不动；
 * 但它依赖的零件（{@code extendLaser} / {@code BMDUtils.findEntitiesInLine} /
 * {@code BMDUtils.shieldPiercing}）全是 public static，所以这里直接拿它们拼一条同款射线。
 */
public class BlazingEyeModifier extends Modifier implements GeneralInteractionModifierHook {

    /** 一次右键最多持续多久（tick） */
    private static final int USE_DURATION = 40;
    /** 每隔几 tick 结算一次伤害 */
    private static final int DAMAGE_INTERVAL = 2;
    /** 瞄点取视线前方多少格；真正的激光长度由 {@link LaserAction#extendLaser} 固定为 30 格 */
    private static final double AIM_DISTANCE = 30.0;
    /**
     * 每次结算的伤害 = 施法者攻击力面板 × 这个系数。
     * <p>
     * BOMD 的激光用的是 {@code gauntletLaserDamage} 这种固定值，这里改成跟着武器面板走
     * （一半，和地刺同一个口径），换成更好的工具时激光也会更疼。
     */
    private static final float DAMAGE_SCALE = 0.5f;

    /**
     * 每个施法者当前那束激光的渲染载体实体。
     * <p>
     * 只在服务端主线程的 {@link #onUsingTick} 里读写，不需要并发容器。
     * 停手后实体自己按寿命 discard，这里不主动清理：下次开火时 {@code !isAlive()} 会替换掉旧引用。
     */
    private static final Map<UUID, BlazingBeamEntity> ACTIVE_BEAMS = new HashMap<>();

    public BlazingEyeModifier() {
    }

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.GENERAL_INTERACT);
    }

    @Override
    public InteractionResult onToolUse(IToolStackView tool, ModifierEntry modifier, Player player,
                                       InteractionHand hand, InteractionSource source) {
        if (source == InteractionSource.RIGHT_CLICK && !tool.isBroken()) {
            GeneralInteractionModifierHook.startUsing(tool, modifier.getId(), player, hand);
            // 蓄力音效：BOMD 的下界铁掌开激光时放的就是这个
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    BMDSounds.GAUNTLET_LASER_CHARGE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public int getUseDuration(IToolStackView tool, ModifierEntry modifier) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAction(IToolStackView tool, ModifierEntry modifier) {
        return UseAnim.CUSTOM;
    }

    @Override
    public void onUsingTick(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        // 光束几何每 tick 都算并刷给渲染载体；伤害仍每 DAMAGE_INTERVAL 结算
        Vec3 start = player.getEyePosition();
        Vec3 end = computeBeamEnd(level, player, start);
        spawnOrRefreshBeam(level, player, end);

        if (timeLeft % DAMAGE_INTERVAL != 0) {
            return;
        }
        fire(level, player, start, end, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * DAMAGE_SCALE);
    }

    /**
     * 取（或新建）该玩家的光束载体实体并刷新。
     * <p>
     * 实体位置放<b>玩家脚底</b>{@code player.position()} —— {@code VanillaCopies.renderBeam} 内部会自己
     * {@code translate(0, actor.getEyeHeight(), 0)}；终点相对脚底同步，同时把<b>上一 tick 的终点</b>
     * 一起发下去供渲染端插值（否则快速转视角时光束会一卡一卡）。
     * <p>
     * 复用条件：同一维度 && 实体仍存活。换维度 / 实体被回收（停手 3 tick 后 discard）就重新生成一个。
     */
    private static void spawnOrRefreshBeam(ServerLevel level, Player player, Vec3 end) {
        UUID playerId = player.getUUID();
        BlazingBeamEntity beam = ACTIVE_BEAMS.get(playerId);
        if (beam == null || !beam.isAlive() || beam.level() != level) {
            beam = new BlazingBeamEntity(BomdEntities.BLAZING_BEAM.get(), level);
            beam.refresh(player.position(), end, end, playerId);
            if (level.addFreshEntity(beam)) {
                ACTIVE_BEAMS.put(playerId, beam);
            }
        } else {
            beam.refresh(player.position(), end, beam.getBeamEnd(), playerId);
        }
    }

    /** 光束终点：沿视线 {@value #AIM_DISTANCE} 格（长度口径交给 BOMD 的 {@code extendLaser}），被方块截断 */
    private static Vec3 computeBeamEnd(ServerLevel level, Player player, Vec3 start) {
        // 长度口径交给 BOMD：extendLaser 内部就是「眼睛 + 单位方向 × 30 格」
        Vec3 aim = start.add(player.getLookAngle().scale(AIM_DISTANCE));
        Vec3 farEnd = LaserAction.extendLaser(player, aim);
        // 被方块挡住就截断（BOMD 的激光也是这么做的）
        BlockHitResult blockHit = level.clip(new ClipContext(start, farEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return blockHit.getType() == HitResult.Type.MISS ? farEnd : blockHit.getLocation();
    }

    /**
     * 沿光束结算伤害（每 {@value #DAMAGE_INTERVAL} tick 一次）。
     * <p>视觉由 {@code nameless_tinkers:blazing_beam} + {@code BlazingBeamRenderer}（BOMD 现成激光、红色）负责，
     * 这里只做判定与伤害。
     */
    private static void fire(ServerLevel level, Player player, Vec3 start, Vec3 beamEnd, float damage) {
        // 沿线找实体：用 BOMD 激光同款的 BMDUtils.findEntitiesInLine（穿透式，线上所有活体都吃）
        for (Entity candidate : BMDUtils.findEntitiesInLine(level, start, beamEnd, player)) {
            if (candidate instanceof LivingEntity living && living.isAlive()) {
                // 伤害源换成联动伤害类型（带 bypasses_cooldown）。BOMD 自己的 shield_piercing 会被
                // 20 tick 无敌帧吃掉，而这里是每 2 tick 结算一次 —— 用它的话整段持续射击只会生效
                // 第一下，表现就是"伤害恒定 1.5"。
                BomdHelper.linkageHit(level, player, living, damage);
            }
        }
    }
}
