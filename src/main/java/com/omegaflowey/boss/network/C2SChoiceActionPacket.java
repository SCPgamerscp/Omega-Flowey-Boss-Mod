package com.omegaflowey.boss.network;

import com.omegaflowey.boss.entity.WildFloweyEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SChoiceActionPacket {
    private final int entityId;
    private final boolean mercy;

    public C2SChoiceActionPacket(int entityId, boolean mercy) {
        this.entityId = entityId;
        this.mercy = mercy;
    }

    public static void encode(C2SChoiceActionPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeBoolean(msg.mercy);
    }

    public static C2SChoiceActionPacket decode(FriendlyByteBuf buf) {
        return new C2SChoiceActionPacket(buf.readInt(), buf.readBoolean());
    }

    public static void handle(C2SChoiceActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity ent = player.serverLevel().getEntity(msg.entityId);
            if (ent instanceof WildFloweyEntity wf && wf.distanceToSqr(player) < 64 * 64) {
                wf.resolveFinalChoice(player, msg.mercy);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
