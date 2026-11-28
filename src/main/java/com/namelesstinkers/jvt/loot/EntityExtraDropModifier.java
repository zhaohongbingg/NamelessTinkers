package com.namelesstinkers.jvt.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/**
 * 让指定实体额外掉落本模组物品（一次给 min..max 个）。
 * 用于「盘罗仙蔓掉落仙蔓锭 3-8 个」，不改动 jerotesvillage 自己的战利品表。
 */
public class EntityExtraDropModifier extends LootModifier {
    public static final Supplier<Codec<EntityExtraDropModifier>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).and(inst.group(
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getCodec()
                            .fieldOf("drop_item").forGetter(m -> m.dropItem),
                    Codec.INT.fieldOf("min").forGetter(m -> m.min),
                    Codec.INT.fieldOf("max").forGetter(m -> m.max)
            )).apply(inst, EntityExtraDropModifier::new)));

    private final net.minecraft.world.item.Item dropItem;
    private final int min;
    private final int max;

    public EntityExtraDropModifier(LootItemCondition[] conditions, net.minecraft.world.item.Item dropItem, int min, int max) {
        super(conditions);
        this.dropItem = dropItem;
        this.min = Math.max(1, min);
        this.max = Math.max(this.min, max);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        int count = this.min + context.getRandom().nextInt(this.max - this.min + 1);
        generatedLoot.add(new ItemStack(this.dropItem, count));
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return com.namelesstinkers.jvt.Register.JvtLootModifiers.ENTITY_EXTRA_DROP.get();
    }
}
