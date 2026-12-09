package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import java.util.List;

/**
 * Datos del cinturón de herramientas: cuántos huecos tiene (componente propio), lo que lleva (el componente de contenedor de
 * Minecraft, el mismo que usan las cajas de shulker), el cinturón que el jugador lleva puesto (dato adjunto al jugador, se
 * guarda con él, pasa a la reaparición y lo ven los demás para dibujarlo) y la receta que añade huecos con una bolsa.
 */
public final class ToolBeltData {
    /** Huecos del cinturón (2-9). Sin el componente, un cinturón tiene 2. */
    public static final DataComponentType<Integer> SLOTS = DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(BeltRules.MIN_SLOTS, BeltRules.MAX_SLOTS))
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build();

    /** Objetos que caben aunque se apilen (vacía de serie: los servidores la pueden llenar con un datapack). */
    public static final TagKey<Item> ALLOWED = TagKey.create(Registries.ITEM, CaricraftConstants.id("tool_belt_allowed"));
    /** Objetos que nunca caben aunque no se apilen. */
    public static final TagKey<Item> DENIED = TagKey.create(Registries.ITEM, CaricraftConstants.id("tool_belt_denied"));

    /** El cinturón que lleva puesto el jugador (sin el dato: ninguno). */
    public static final AttachmentType<ItemStack> WORN = AttachmentRegistry.create(CaricraftConstants.id("worn_tool_belt"),
            builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
                    .copyOnDeath()
                    .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Cinturón + bolsa en la mesa de trabajo: un hueco más, con todo lo que llevaba dentro. */
    public static final RecipeSerializer<ToolBeltUpgradeRecipe> UPGRADE_SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(ToolBeltUpgradeRecipe::new);

    private ToolBeltData() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CaricraftConstants.id("tool_belt_slots"), SLOTS);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, CaricraftConstants.id("tool_belt_upgrade"), UPGRADE_SERIALIZER);
    }

    /** Huecos de ese cinturón (0 si no es un cinturón). */
    public static int slots(ItemStack belt) {
        if (!(belt.getItem() instanceof ToolBeltItem)) {
            return 0;
        }
        return BeltRules.clampSlots(belt.getOrDefault(SLOTS, BeltRules.MIN_SLOTS));
    }

    /** Pone los huecos de un cinturón (2-9). */
    public static void setSlots(ItemStack belt, int slots) {
        belt.set(SLOTS, BeltRules.clampSlots(slots));
    }

    /** Lo que lleva el cinturón, hueco a hueco (copias; tantos como huecos tenga). */
    public static NonNullList<ItemStack> contents(ItemStack belt) {
        NonNullList<ItemStack> items = NonNullList.withSize(slots(belt), ItemStack.EMPTY);
        ItemContainerContents data = belt.get(DataComponents.CONTAINER);
        if (data != null && !items.isEmpty()) {
            data.copyInto(items);
        }
        return items;
    }

    /** Guarda lo que lleva el cinturón (lo que sobre de sus huecos no se guarda: quien llama ya lo ha sacado). */
    public static void setContents(ItemStack belt, List<ItemStack> items) {
        int slots = slots(belt);
        if (slots <= 0) {
            return;
        }
        NonNullList<ItemStack> copy = NonNullList.withSize(slots, ItemStack.EMPTY);
        for (int i = 0; i < slots && i < items.size(); i++) {
            copy.set(i, items.get(i).copy());
        }
        belt.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(copy));
    }

    /**
     * Si ese montón cabe en un cinturón: lo que no se apila (herramientas, armas, cubos, varas…) o está en
     * {@code #caricraft:tool_belt_allowed}; nunca otro cinturón, lo de {@code #caricraft:tool_belt_denied}, ni lo que guarda
     * otros objetos dentro (cajas de shulker, saquitos, la mochila de Poké Balls) o el CariPhone.
     */
    public static boolean fits(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        boolean denied = stack.is(DENIED)
                || !item.canFitInsideContainerItems()
                || item instanceof BundleItem
                || item instanceof BallBagItem
                || item instanceof CariPhoneItem
                || holdsItems(stack);
        return BeltRules.fits(stack.getMaxStackSize(), item instanceof ToolBeltItem, denied, stack.is(ALLOWED));
    }

    /** Si ese objeto lleva otros dentro (no se meten almacenes dentro del cinturón). */
    private static boolean holdsItems(ItemStack stack) {
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyStream().findAny().isPresent()) {
            return true;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle != null && !bundle.isEmpty();
    }

    /** El cinturón que lleva puesto ese jugador (vacío si ninguno). */
    public static ItemStack worn(Player player) {
        ItemStack worn = player.getAttached(WORN);
        return worn == null ? ItemStack.EMPTY : worn;
    }

    /** Se pone (o se quita, con un montón vacío) el cinturón. Solo en el servidor: el dato viaja solo a los clientes. */
    public static void setWorn(Player player, ItemStack belt) {
        if (belt.isEmpty()) {
            player.removeAttached(WORN);
        } else {
            player.setAttached(WORN, belt.copy());
        }
    }

    /**
     * El cinturón que se usa con la tecla: el puesto y, si no hay, el primero del inventario (barra rápida, mochila y mano
     * izquierda). Devuelve -1 si el puesto, el hueco del inventario, o -2 si no hay ninguno.
     */
    public static int findSource(Player player) {
        if (!worn(player).isEmpty()) {
            return SOURCE_WORN;
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            if (inventory.items.get(i).getItem() instanceof ToolBeltItem) {
                return i;
            }
        }
        if (inventory.offhand.get(0).getItem() instanceof ToolBeltItem) {
            return net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND;
        }
        return SOURCE_NONE;
    }

    /** El cinturón de esa fuente ({@link #findSource}); vacío si ya no está. */
    public static ItemStack beltAt(Player player, int source) {
        if (source == SOURCE_WORN) {
            return worn(player);
        }
        if (source < 0 || source >= player.getInventory().getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = player.getInventory().getItem(source);
        return stack.getItem() instanceof ToolBeltItem ? stack : ItemStack.EMPTY;
    }

    /** Fuente: el cinturón puesto. */
    public static final int SOURCE_WORN = -1;
    /** Fuente: ningún cinturón. */
    public static final int SOURCE_NONE = -2;
}
