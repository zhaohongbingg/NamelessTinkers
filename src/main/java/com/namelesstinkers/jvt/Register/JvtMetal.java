package com.namelesstinkers.jvt.Register;

import com.namelesstinkers.jvt.Jvt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import slimeknights.mantle.registration.deferred.BlockDeferredRegister;
import slimeknights.mantle.registration.object.MetalItemObject;

import java.util.List;
import java.util.function.Function;

/**
 * JV Tinkers 自有金属的注册位：金属块 / 锭 / 粒三件套。
 * <p>
 * 走的是和 {@link galtcMetal} 同一套匠魂官方写法（{@code BlockDeferredRegister#registerMetal}），
 * 用具工厂直接复用 {@link galtcMetal#metalBuilder} / {@link galtcMetal#BLOCK_ITEM} /
 * {@link galtcMetal#ITEM_PROPS}，不再重复一份。
 * <p>
 * 与 galtc2 主材料的一个区别：这 3 种金属的<b>锭本来就是独立彩色贴图</b>
 * （{@code item/<名>_ingot}，而不是共享灰度 + tintindex 着色），
 * 所以它们的块与粒也各配一张独立贴图（{@code block/<名>_block}、{@code item/<名>_nugget}），
 * 不走 {@code IngotItemColor} / {@code BlockColor} 那套着色。
 * 粒的高光层仍然复用共享的 {@code item/nugget_highlight}。
 * <p>
 * 另外这里的注册是有条件的 —— 整个 JV 部分都建立在 J村 之上，
 * {@link Jvt#init} 在未安装 J村 时会整段跳过，参见 {@link Jvt} 的类注释。
 */
public final class JvtMetal {

    /** 本模块的金属注册器（block 与 item 两张表由它一并管理）。 */
    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Jvt.MODID);

    public static final Item.Properties ITEM_PROPS = new Item.Properties();
    public static final Function<Block, ? extends BlockItem> BLOCK_ITEM =
            block -> new BlockItem(block, ITEM_PROPS);

    public static BlockBehaviour.Properties metalBuilder(MapColor color) {
        return BlockBehaviour.Properties.of()
                .sound(SoundType.METAL)
                .mapColor(color)
                .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                .requiresCorrectToolForDrops()
                .strength(5.0F);
    }

    /** 古二轮金属（铁 + 钴合金，青蓝） */
    public static final MetalItemObject ancient_second_rounder =
            BLOCKS.registerMetal("ancient_second_rounder", metalBuilder(MapColor.COLOR_CYAN),
                    BLOCK_ITEM, ITEM_PROPS);
    /** 火焰使徒金属（橙） */
    public static final MetalItemObject fire_apostle =
            BLOCKS.registerMetal("fire_apostle", metalBuilder(MapColor.COLOR_ORANGE),
                    BLOCK_ITEM, ITEM_PROPS);
    /** 镇山金属（土黄） */
    public static final MetalItemObject mountain_realm =
            BLOCKS.registerMetal("mountain_realm", metalBuilder(MapColor.TERRACOTTA_ORANGE),
                    BLOCK_ITEM, ITEM_PROPS);
    /** 仙蔓金属（盘罗仙蔓，青翠） */
    public static final MetalItemObject celestial_coilvine =
            BLOCKS.registerMetal("celestial_coilvine", metalBuilder(MapColor.COLOR_GREEN),
                    BLOCK_ITEM, ITEM_PROPS);
    /** 贵族金属（沉降领主，暗金） */
    public static final MetalItemObject sediment_lord =
            BLOCKS.registerMetal("sediment_lord", metalBuilder(MapColor.GOLD),
                    BLOCK_ITEM, ITEM_PROPS);
    /** 魔鳞金属（鳞熊魔鳞，紫） */
    public static final MetalItemObject magicka_scale =
            BLOCKS.registerMetal("magicka_scale", metalBuilder(MapColor.COLOR_PURPLE),
                    BLOCK_ITEM, ITEM_PROPS);

    /** 创造栏按这个顺序遍历。 */
    public static final List<MetalItemObject> ALL_METALS = List.of(
            ancient_second_rounder, fire_apostle, mountain_realm,
            celestial_coilvine, sediment_lord, magicka_scale
    );

    private JvtMetal() {
    }

    public static void register() {
    }
}
