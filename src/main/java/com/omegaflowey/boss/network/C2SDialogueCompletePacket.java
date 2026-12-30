package com.omegaflowey.boss.network;

import com.omegaflowey.boss.entity.WildFloweyEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SDialogueCompletePacket {
    private final int entityId;

    public C2SDialogueCompletePacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(C2SDialogueCompletePacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
    }

    public static C2SDialogueCompletePacket decode(FriendlyByteBuf buf) {
        return new C2SDialogueCompletePacket(buf.readInt());
    }

    public static void handle(C2SDialogueCompletePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity ent = player.serverLevel().getEntity(msg.entityId);
            if (ent instanceof WildFloweyEntity wf && wf.distanceToSqr(player) < 64 * 64) {
                wf.startTransformation(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
