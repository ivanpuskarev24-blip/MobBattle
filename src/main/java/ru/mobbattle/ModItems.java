package ru.mobbattle;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MobBattle.MOD_ID);

    public static final RegistryObject<Item> BATTLE_TOKEN = ITEMS.register(
            "battle_token", () -> new Item(new Item.Properties().stacksTo(16)));

    private ModItems() {}
}
