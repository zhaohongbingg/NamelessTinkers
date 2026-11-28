package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.NamelessTinkers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * 四季花月录软联动网络通道（仅在 {@code lilac_boss} 加载时注册）。
 * <p>
 * 只包含两个客户端到服务端数据包：
 * <ul>
 *   <li>{@link BladeAuraC2SPacket}：花月近战左键空挥释放剑气；</li>
 *   <li>{@link ToggleFlowerGodAuraC2SPacket}：花神凤蝶护甲按快捷键切换星坠/光矛开关。</li>
 * </ul>
 */
public final class LilacBossNetwork {

    private static final String PROTOCOL_VERSION = "1";
    private static SimpleChannel channel;

    private LilacBossNetwork() {
    }

    public static void init() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(
                ResourceLocation.fromNamespaceAndPath(NamelessTinkers.MODID, "lilac_boss_compat"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );
        int id = 0;
        channel.registerMessage(id++, BladeAuraC2SPacket.class,
                BladeAuraC2SPacket::encode, BladeAuraC2SPacket::decode, BladeAuraC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, ToggleFlowerGodAuraC2SPacket.class,
                ToggleFlowerGodAuraC2SPacket::encode, ToggleFlowerGodAuraC2SPacket::decode, ToggleFlowerGodAuraC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, DashStateS2CPacket.class,
                DashStateS2CPacket::encode, DashStateS2CPacket::decode, DashStateS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendBladeAura() {
        if (channel != null) {
            channel.sendToServer(new BladeAuraC2SPacket());
        }
    }

    public static void sendToggleFlowerGodAura() {
        if (channel != null) {
            channel.sendToServer(new ToggleFlowerGodAuraC2SPacket());
        }
    }

    public static void sendDashState(ServerPlayer player, boolean dashing) {
        if (channel != null) {
            channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new DashStateS2CPacket(player.getUUID(), dashing));
        }
    }

    public static final class BladeAuraC2SPacket {
        public static void encode(BladeAuraC2SPacket pkt, FriendlyByteBuf buf) {
        }

        public static BladeAuraC2SPacket decode(FriendlyByteBuf buf) {
            return new BladeAuraC2SPacket();
        }

        public static void handle(BladeAuraC2SPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null) {
                    LilacBossEventHandler.handleBladeAuraRequest(player);
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    public static final class ToggleFlowerGodAuraC2SPacket {
        public static void encode(ToggleFlowerGodAuraC2SPacket pkt, FriendlyByteBuf buf) {
        }

        public static ToggleFlowerGodAuraC2SPacket decode(FriendlyByteBuf buf) {
            return new ToggleFlowerGodAuraC2SPacket();
        }

        public static void handle(ToggleFlowerGodAuraC2SPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null) {
                    LilacBossEventHandler.handleToggleFlowerGodAura(player);
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    public static final class DashStateS2CPacket {
        private final UUID playerId;
        private final boolean dashing;

        public DashStateS2CPacket(UUID playerId, boolean dashing) {
            this.playerId = playerId;
            this.dashing = dashing;
        }

        public static void encode(DashStateS2CPacket pkt, FriendlyByteBuf buf) {
            buf.writeUUID(pkt.playerId);
            buf.writeBoolean(pkt.dashing);
        }

        public static DashStateS2CPacket decode(FriendlyByteBuf buf) {
            return new DashStateS2CPacket(buf.readUUID(), buf.readBoolean());
        }

        public static void handle(DashStateS2CPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> LilacBossClientEvents.setPlayerDashing(pkt.playerId, pkt.dashing)));
            ctx.setPacketHandled(true);
        }
    }
}
