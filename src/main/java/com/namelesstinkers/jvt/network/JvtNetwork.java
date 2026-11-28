package com.namelesstinkers.jvt.network;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.jvt.Register.JvtModifier;
import com.namelesstinkers.jvt.modifiers.CelestialCoilvineMeleeModifier;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * J村联动网络通道（仅在 {@code jerotesvillage} 加载时注册）。
 */
public final class JvtNetwork {

    private static final String PROTOCOL_VERSION = "1";
    private static SimpleChannel channel;

    private JvtNetwork() {
    }

    public static void register() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(
                NamelessTinkers.loc("jvt_net"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );
        channel.registerMessage(0, CoilvineSweepPacket.class,
                CoilvineSweepPacket::encode,
                CoilvineSweepPacket::decode,
                CoilvineSweepPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendCoilvineSweep() {
        if (channel != null) {
            channel.sendToServer(new CoilvineSweepPacket());
        }
    }

    public static final class CoilvineSweepPacket {
        public static void encode(CoilvineSweepPacket pkt, FriendlyByteBuf buf) {
        }

        public static CoilvineSweepPacket decode(FriendlyByteBuf buf) {
            return new CoilvineSweepPacket();
        }

        public static void handle(CoilvineSweepPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || !player.isAlive() || player.isSpectator()) {
                    return;
                }
                int level = TraitLevels.heldLevel(player, JvtModifier.celestialCoilvineMelee.getId());
                if (level <= 0) {
                    return;
                }
                if (player.level() instanceof ServerLevel serverLevel) {
                    CelestialCoilvineMeleeModifier.performLeafSweep(
                            serverLevel, player, player.getMainHandItem(), level, null);
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
