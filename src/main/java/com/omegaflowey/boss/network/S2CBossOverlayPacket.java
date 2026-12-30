package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.gui.MetaOverlayRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CBossOverlayPacket {
    public enum Kind {
        STATIC_NOISE,
        RED_SILHOUETTE,
        GLITCH_CRASH_FLASH,
        WHITE_OUT,
        SHAKE,
        SUBTITLE,
        COLOR_FLASH,
        SOUL_WARNING_BANNER
    }

    private final Kind kind;
    private final int durationTicks;
    private final float intensity;
    private final String text;

    public S2CBossOverlayPacket(Kind kind, int durationTicks, float intensity, String text) {
        this.kind = kind;
        this.durationTicks = durationTicks;
        this.intensity = intensity;
        this.text = text == null ? "" : text;
    }

    public static void encode(S2CBossOverlayPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.kind);
        buf.writeInt(msg.durationTicks);
        buf.writeFloat(msg.intensity);
        buf.writeUtf(msg.text, 256);
    }

    public static S2CBossOverlayPacket decode(FriendlyByteBuf buf) {
        return new S2CBossOverlayPacket(buf.readEnum(Kind.class), buf.readInt(), buf.readFloat(), buf.readUtf(256));
    }

    public static void handle(S2CBossOverlayPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                MetaOverlayRenderer.trigger(msg.kind, msg.durationTicks, msg.intensity, msg.text)));
        ctx.get().setPacketHandled(true);
    }
}
