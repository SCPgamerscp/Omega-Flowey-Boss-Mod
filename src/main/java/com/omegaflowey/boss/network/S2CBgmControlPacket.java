package com.omegaflowey.boss.network;

import com.omegaflowey.boss.client.sound.BossBgmManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CBgmControlPacket {
    public enum Track {
        STOP,
        INTRO,
        NORMAL,
        SOUL,
        FINALE,
        GAMEOVER_MERCY
    }

    private final Track track;

    public S2CBgmControlPacket(Track track) {
        this.track = track;
    }

    public static void encode(S2CBgmControlPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.track);
    }

    public static S2CBgmControlPacket decode(FriendlyByteBuf buf) {
        return new S2CBgmControlPacket(buf.readEnum(Track.class));
    }

    public static void handle(S2CBgmControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                BossBgmManager.playTrack(msg.track)));
        ctx.get().setPacketHandled(true);
    }
}
