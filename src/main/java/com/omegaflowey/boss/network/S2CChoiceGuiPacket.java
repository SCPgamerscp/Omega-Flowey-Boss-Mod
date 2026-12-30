package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.gui.ClientGuiOpener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CChoiceGuiPacket {
    private final int entityId;

    public S2CChoiceGuiPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(S2CChoiceGuiPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
    }

    public static S2CChoiceGuiPacket decode(FriendlyByteBuf buf) {
        return new S2CChoiceGuiPacket(buf.readInt());
    }

    public static void handle(S2CChoiceGuiPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientGuiOpener.openFinalChoice(msg.entityId)));
        ctx.get().setPacketHandled(true);
    }
}
