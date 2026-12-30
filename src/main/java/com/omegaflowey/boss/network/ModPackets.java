package com.omegaflowey.boss.network;

import com.omegaflowey.boss.OmegaFloweyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModPackets {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static int id = 0;

    public static void register() {
        CHANNEL.registerMessage(id++, S2CBossOverlayPacket.class,
                S2CBossOverlayPacket::encode, S2CBossOverlayPacket::decode, S2CBossOverlayPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CDialoguePacket.class,
                S2CDialoguePacket::encode, S2CDialoguePacket::decode, S2CDialoguePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CFakeGameOverPacket.class,
                S2CFakeGameOverPacket::encode, S2CFakeGameOverPacket::decode, S2CFakeGameOverPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CChoiceGuiPacket.class,
                S2CChoiceGuiPacket::encode, S2CChoiceGuiPacket::decode, S2CChoiceGuiPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CSaveLoadBannerPacket.class,
                S2CSaveLoadBannerPacket::encode, S2CSaveLoadBannerPacket::decode, S2CSaveLoadBannerPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CBgmControlPacket.class,
                S2CBgmControlPacket::encode, S2CBgmControlPacket::decode, S2CBgmControlPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2SChoiceActionPacket.class,
                C2SChoiceActionPacket::encode, C2SChoiceActionPacket::decode, C2SChoiceActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, C2SDialogueCompletePacket.class,
                C2SDialogueCompletePacket::encode, C2SDialogueCompletePacket::decode, C2SDialogueCompletePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
