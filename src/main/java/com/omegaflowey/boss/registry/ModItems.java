package com.omegaflowey.boss.registry;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.item.*;
import net.minecraft.world.item.*;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OmegaFloweyMod.MOD_ID);

    // Weapons & Mega Gear
    public static final RegistryObject<Item> DETERMINATION_KNIFE = ITEMS.register("determination_knife",
            () -> new DeterminationKnifeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> JUSTICE_REVOLVER = ITEMS.register("justice_revolver",
            () -> new JusticeRevolverItem(new Item.Properties().stacksTo(1).durability(600).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> OMEGA_SEED = ITEMS.register("omega_seed",
            () -> new OmegaSeedItem(new Item.Properties().stacksTo(1).durability(500).rarity(Rarity.EPIC).fireResistant()));

    // Meta Save/Load item
    public static final RegistryObject<Item> SAVE_STAR = ITEMS.register("save_star",
            () -> new SaveStarItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // 6-Soul consumables
    public static final RegistryObject<Item> SOUL_BANDAGE = ITEMS.register("soul_bandage",
            () -> new SoulConsumableItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE), SoulConsumableItem.Kind.BANDAGE));
    public static final RegistryObject<Item> KINDNESS_DISH = ITEMS.register("kindness_dish",
            () -> new SoulConsumableItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE), SoulConsumableItem.Kind.DISH));
    public static final RegistryObject<Item> HOPE_CLOVER = ITEMS.register("hope_clover",
            () -> new SoulConsumableItem(new Item.Properties().stacksTo(8).rarity(Rarity.EPIC), SoulConsumableItem.Kind.CLOVER));
    public static final RegistryObject<Item> BUTTERSCOTCH_PIE = ITEMS.register("butterscotch_pie",
            () -> new ButterscotchPieItem(new Item.Properties()
                    .durability(ButterscotchPieItem.MAX_DURABILITY)
                    .rarity(Rarity.EPIC)
                    .fireResistant()));

    // Soul Armor Set
    public static final RegistryObject<Item> SOUL_HELMET = ITEMS.register("soul_helmet",
            () -> new SoulArmorItem(ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> SOUL_CHESTPLATE = ITEMS.register("soul_chestplate",
            () -> new SoulArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> SOUL_LEGGINGS = ITEMS.register("soul_leggings",
            () -> new SoulArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> SOUL_BOOTS = ITEMS.register("soul_boots",
            () -> new SoulArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    // Trophy BlockItem
    public static final RegistryObject<Item> FLOWEY_POT_ITEM = ITEMS.register("flowey_pot",
            () -> new BlockItem(ModBlocks.FLOWEY_POT.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    // Spawn Eggs
    public static final RegistryObject<Item> WILD_FLOWEY_SPAWN_EGG = ITEMS.register("wild_flowey_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WILD_FLOWEY, 0xF5D224, 0x39A82C, new Item.Properties()));
    public static final RegistryObject<Item> OMEGA_FLOWEY_SPAWN_EGG = ITEMS.register("omega_flowey_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OMEGA_FLOWEY, 0x262626, 0xC92626, new Item.Properties()));
}
