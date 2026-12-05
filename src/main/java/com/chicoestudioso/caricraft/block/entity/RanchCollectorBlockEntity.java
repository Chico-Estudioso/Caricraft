package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.ranch.RanchMath;
import com.chicoestudioso.caricraft.server.ranch.RanchCollectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Recolector del rancho: un cofre de 54 huecos que se queda con lo que sueltan los Pokémon de sus ranchos. Cada segundo
 * aspira los objetos de la zona de sus ranchos; lo de cuando no estabais lo mete {@link RanchCollectors}. Las tolvas y
 * tuberías pueden sacar por cualquier lado, pero no meter (es un recolector, no un almacén).
 */
public class RanchCollectorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SIZE = 54;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private UUID owner;
    /** Ranchos vinculados a mano con la llave (posiciones empaquetadas). */
    private final Set<Long> manual = new HashSet<>();
    /** Ranchos que se le quitaron con la llave: ya no se vinculan solos a este Recolector. */
    private final Set<Long> excluded = new HashSet<>();
    /** Objetos que guardó la última vez que calculó una ausencia, y cuándo (tick de juego). */
    private int lastAway;
    private long lastAwayTime;

    // Lo que cuenta el reparto de ranchos (no se guarda: se recalcula cada pocos segundos).
    private List<BlockPos> linked = List.of();
    private int pokemon;
    private final int offset;

    public RanchCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RANCH_COLLECTOR, pos, state);
        this.offset = Math.floorMod(pos.hashCode(), 20);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RanchCollectorBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (server.getGameTime() + be.offset) % 20 != 0) {
            return;
        }
        RanchCollectors.tickCollector(server, be);
    }

    // ================================================================ estado

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public Set<Long> manual() {
        return manual;
    }

    public Set<Long> excluded() {
        return excluded;
    }

    /** Vincula a mano: deja de estar excluido. */
    public void linkManually(long pasture) {
        excluded.remove(pasture);
        manual.add(pasture);
        setChanged();
    }

    /** Desvincula a mano: no se vuelve a vincular solo a este Recolector. */
    public void unlinkManually(long pasture) {
        manual.remove(pasture);
        excluded.add(pasture);
        setChanged();
    }

    public List<BlockPos> linked() {
        return linked;
    }

    public int pokemon() {
        return pokemon;
    }

    public void setLinked(List<BlockPos> linked, int pokemon) {
        this.linked = List.copyOf(linked);
        this.pokemon = pokemon;
    }

    public int lastAway() {
        return lastAway;
    }

    public long lastAwayTime() {
        return lastAwayTime;
    }

    public void recordAway(int collected, long time) {
        lastAway = collected;
        lastAwayTime = time;
        setChanged();
    }

    /** Huecos ocupados. */
    public int usedSlots() {
        int used = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                used++;
            }
        }
        return used;
    }

    public int fillPercent() {
        return RanchMath.fillPercent(usedSlots(), SIZE);
    }

    /** Si ya no cabe nada nuevo (todos los huecos ocupados y llenos). */
    public boolean isFull() {
        for (ItemStack stack : items) {
            if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Mete el objeto donde quepa (primero junto a los iguales). Devuelve lo que sobra (vacío si ha cabido todo). No toca
     * {@code stack}.
     */
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack rest = stack.copy();
        for (int i = 0; i < SIZE && !rest.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, rest)) {
                int move = Math.min(rest.getCount(), slot.getMaxStackSize() - slot.getCount());
                if (move > 0) {
                    slot.grow(move);
                    rest.shrink(move);
                }
            }
        }
        for (int i = 0; i < SIZE && !rest.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                int move = Math.min(rest.getCount(), rest.getMaxStackSize());
                items.set(i, rest.split(move));
            }
        }
        if (rest.getCount() != stack.getCount()) {
            setChanged();
        }
        return rest;
    }

    // ================================================================ cofre

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.caricraft.ranch_collector");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.sixRows(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    // ================================================================ guardado

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.put("Manual", longs(manual));
        tag.put("Excluded", longs(excluded));
        tag.putInt("LastAway", lastAway);
        tag.putLong("LastAwayTime", lastAwayTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        manual.clear();
        manual.addAll(readLongs(tag.getList("Manual", Tag.TAG_LONG)));
        excluded.clear();
        excluded.addAll(readLongs(tag.getList("Excluded", Tag.TAG_LONG)));
        lastAway = tag.getInt("LastAway");
        lastAwayTime = tag.getLong("LastAwayTime");
    }

    private static ListTag longs(Set<Long> values) {
        ListTag list = new ListTag();
        for (long value : values) {
            list.add(LongTag.valueOf(value));
        }
        return list;
    }

    private static List<Long> readLongs(ListTag list) {
        List<Long> values = new ArrayList<>();
        for (Tag tag : list) {
            if (tag instanceof LongTag value) {
                values.add(value.getAsLong());
            }
        }
        return values;
    }
}
