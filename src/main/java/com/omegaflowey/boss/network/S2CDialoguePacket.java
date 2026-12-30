package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.gui.ClientGuiOpener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CDialoguePacket {
    private final int entityId;
    private final boolean canSkip;

    public S2CDialoguePacket(int entityId, boolean canSkip) {
        this.entityId = entityId;
        this.canSkip = canSkip;
    }

    public static void encode(S2CDialoguePacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeBoolean(msg.canSkip);
    }

    public static S2CDialoguePacket decode(FriendlyByteBuf buf) {
        return new S2CDialoguePacket(buf.readInt(), buf.readBoolean());
    }

    public static void handle(S2CDialoguePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientGuiOpener.openIntroDialogue(msg.entityId, msg.canSkip)));
        ctx.get().setPacketHandled(true);
    }
}
