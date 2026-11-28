package com.namelesstinkers;

import com.mojang.logging.LogUtils;
import com.namelesstinkers.compat.aetherbedrock.AetherBedrockCompat;
import com.namelesstinkers.compat.aetherdragon.AetherDragonCompat;
import com.namelesstinkers.compat.bomd.BomdCompat;
import com.namelesstinkers.compat.bomd.client.BlazingBeamRenderer;
import com.namelesstinkers.compat.bomd.entity.BomdEntities;
import com.namelesstinkers.compat.jerotes.JerotesCompat;
import com.namelesstinkers.compat.lilacboss.LilacBossCompat;
import com.namelesstinkers.compat.meetyourfight.MeetYourFightCompat;
import com.namelesstinkers.compat.relicward.RelicWardCompat;
import com.namelesstinkers.dataGen.NamelessFluidGen;
import com.namelesstinkers.jvt.Jvt;
import com.namelesstinkers.jvt.Register.JvtCreativeTabs;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(NamelessTinkers.MODID)
public class NamelessTinkers {

    public static final String MODID = "nameless_tinkers";
    private static final Logger LOGGER = LogUtils.getLogger();

    public NamelessTinkers(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        // J村(Jerotes Village) 软联动
        JerotesCompat.init(modEventBus);
        // 迎战(Meet Your Fight) 软联动
        MeetYourFightCompat.init(modEventBus);
        // 祸乱鬼魅(Bosses of Mass Destruction) 软联动
        BomdCompat.init(modEventBus);
        // 遗境守望(Relic Ward) 软联动
        RelicWardCompat.init(modEventBus);
        // 天境基石生物重制(Aether Bedrock Mobs Reborn) 软联动
        AetherBedrockCompat.init(modEventBus);
        // 天境巨龙(Aether Dragon) 软联动（天镜龙魂）
        AetherDragonCompat.init(modEventBus);
        // 四季花月录(Four Seasons: Chronicle of Huayue) 软联动
        LilacBossCompat.init(modEventBus);
        // JV Tinkers（J村金属 / 流体 / 强化 / 阵营事件）
        Jvt.init(modEventBus);
        // 创造栏统一注册（根据已安装的联动模组动态填充）
        JvtCreativeTabs.CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(Jvt::commonSetup);

        LOGGER.info("[nameless_tinkers] Nameless Tinkers initialized.");
    }

    public static ResourceLocation loc(String s) {
        return ResourceLocation.fromNamespaceAndPath(MODID, s);
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
            if (BomdCompat.isLoaded()) {
                event.registerEntityRenderer(BomdEntities.BLAZING_BEAM.get(), BlazingBeamRenderer::new);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent
        public static void gatherData(GatherDataEvent event) {
            DataGenerator gen = event.getGenerator();
            PackOutput output = gen.getPackOutput();
            ExistingFileHelper helper = event.getExistingFileHelper();
            if (event.includeClient()) {
                gen.addProvider(true, new NamelessFluidGen(output, helper));
            }
        }
    }
}
