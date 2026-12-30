package com.omegaflowey.boss.item;

import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.network.S2CSaveLoadBannerPacket;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Meta SAVE/LOAD Star item (stored purely in item NBT, never alters real world saves).
 * Shift+Right-click = SAVE position & HP; Right-click = LOAD back with cooldown!
 */
public class SaveStarItem extends Item {
    public SaveStarItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            CompoundTag tag = stack.getOrCreateTag();
            if (player.isShiftKeyDown()) {
                tag.putDouble("SaveX", sp.getX());
                tag.putDouble("SaveY", sp.getY());
                tag.putDouble("SaveZ", sp.getZ());
                tag.putFloat("SaveHp", sp.getHealth());
                tag.putString("SaveDim", sp.level().dimension().location().toString());
                tag.putBoolean("HasSave", true);
                ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE SAVED", false, 30));
                level.playSound(null, sp.blockPosition(), ModSounds.SAVE_SOUND.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                sp.displayClientMessage(Component.literal("§e* 決意がみなぎった！（位置とHPを記憶）"), true);
            } else if (tag.getBoolean("HasSave") && sp.level().dimension().location().toString().equals(tag.getString("SaveDim"))) {
                sp.teleportTo(tag.getDouble("SaveX"), tag.getDouble("SaveY"), tag.getDouble("SaveZ"));
                sp.setHealth(Math.max(1.0f, Math.min(sp.getMaxHealth(), tag.getFloat("SaveHp"))));
                ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE LOADED", true, 30));
                level.playSound(null, sp.blockPosition(), ModSounds.LOAD_SOUND.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                player.getCooldowns().addCooldown(this, 20 * 25);
            } else {
                sp.displayClientMessage(Component.literal("§7スニーク右クリックで現在の位置とHPをSAVEできます。"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§eスニーク右クリック: SAVE / 右クリック: LOAD（CD25秒）"));
    }
}
