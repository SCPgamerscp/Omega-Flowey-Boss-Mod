package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.gui.ClientGuiOpener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CFakeGameOverPacket {
    private final boolean allowSkip;

    public S2CFakeGameOverPacket(boolean allowSkip) {
        this.allowSkip = allowSkip;
    }

    public static void encode(S2CFakeGameOverPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.allowSkip);
    }

    public static S2CFakeGameOverPacket decode(FriendlyByteBuf buf) {
        return new S2CFakeGameOverPacket(buf.readBoolean());
    }

    public static void handle(S2CFakeGameOverPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientGuiOpener.openFakeGameOver(msg.allowSkip)));
        ctx.get().setPacketHandled(true);
    }
}
