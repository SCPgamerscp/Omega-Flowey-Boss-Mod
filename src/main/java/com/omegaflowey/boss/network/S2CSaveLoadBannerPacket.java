package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.gui.MetaOverlayRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CSaveLoadBannerPacket {
    private final String label;
    private final boolean isLoad;
    private final int durationTicks;

    public S2CSaveLoadBannerPacket(String label, boolean isLoad, int durationTicks) {
        this.label = label;
        this.isLoad = isLoad;
        this.durationTicks = durationTicks;
    }

    public static void encode(S2CSaveLoadBannerPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.label, 64);
        buf.writeBoolean(msg.isLoad);
        buf.writeInt(msg.durationTicks);
    }

    public static S2CSaveLoadBannerPacket decode(FriendlyByteBuf buf) {
        return new S2CSaveLoadBannerPacket(buf.readUtf(64), buf.readBoolean(), buf.readInt());
    }

    public static void handle(S2CSaveLoadBannerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                MetaOverlayRenderer.showSaveLoadBanner(msg.label, msg.isLoad, msg.durationTicks)));
        ctx.get().setPacketHandled(true);
    }
}
