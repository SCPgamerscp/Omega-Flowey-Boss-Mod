package com.omegaflowey.boss.item;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.boss.SoulBuffManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SoulArmorItem extends ArmorItem {
    public static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        private final int[] dur = {440, 620, 580, 480};
        private final int[] prot = {4, 9, 7, 4};

        @Override public int getDurabilityForType(Type t) { return dur[t.getSlot().getIndex()]; }
        @Override public int getDefenseForType(Type t) { return prot[t.getSlot().getIndex()]; }
        @Override public int getEnchantmentValue() { return 22; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHERITE_INGOT); }
        @Override public String getName() { return OmegaFloweyMod.MOD_ID + ":soul"; }
        @Override public float getToughness() { return 3.5f; }
        @Override public float getKnockbackResistance() { return 0.15f; }
    };

    public SoulArmorItem(Type type, Properties props) {
        super(MATERIAL, type, props);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && this.type == Type.CHESTPLATE && entity instanceof Player player
                && player.getItemBySlot(EquipmentSlot.CHEST) == stack && player.tickCount % 40 == 0) {
            if (isFullSet(player)) {
                SoulBuffManager.applySoulBuffs(player, 6, true);
            }
        }
    }

    private static boolean isFullSet(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SoulArmorItem
                && p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SoulArmorItem
                && p.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof SoulArmorItem
                && p.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof SoulArmorItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§dフルセット装備で全6ソウルのビーコンLv2祝福が常時発動。"));
    }
}
