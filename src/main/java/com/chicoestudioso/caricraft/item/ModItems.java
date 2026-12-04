package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.CaricraftConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** Registro de ítems del mod. */
public final class ModItems {
    /** Resistente al fuego y la lava; el servidor impide tirarlo, guardarlo o perderlo (ver {@link PhoneBinding}). */
    public static final Item CARIPHONE = new CariPhoneItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());
    /** Trofeo por derrotar a un jefe del desafío (decorativo: nombre del jefe, nivel y quién lo derrotó). */
    public static final Item CHALLENGE_TROPHY = new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    /** Anillo de boda: pedir matrimonio a un compañero o a otro jugador. */
    public static final Item WEDDING_RING = new WeddingRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    /** Bebés del dúo: se llevan hasta que pueden dejarse en el suelo. */
    public static final Item BABY_BOY = new BabyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());
    public static final Item BABY_GIRL = new BabyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());

    /** Mochila de Poké Balls: guarda las que quieras, sin límite, y se lanzan desde ella. Resiste el fuego y la lava. */
    public static final Item POKE_BALL_BAG = new BallBagItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());

    private ModItems() {
    }

    public static void register() {
        // No está en las pestañas del modo creativo: el servidor da a cada jugador el suyo.
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("cariphone"), CARIPHONE);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("challenge_trophy"), CHALLENGE_TROPHY);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("wedding_ring"), WEDDING_RING);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("baby_boy"), BABY_BOY);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("baby_girl"), BABY_GIRL);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("poke_ball_bag"), POKE_BALL_BAG);
        // El anillo y la mochila de Poké Balls se fabrican; salen en la pestaña de herramientas del modo creativo.
        net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> {
                    entries.accept(WEDDING_RING);
                    entries.accept(POKE_BALL_BAG);
                });
    }
}
