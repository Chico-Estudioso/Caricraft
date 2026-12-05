package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.StructureGeneratorBlock;
import com.chicoestudioso.caricraft.core.energy.CubeStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Generador multibloque de Caritech 6 (caldera de vapor y núcleo estelar): el controlador va en el centro de una cara de un
 * cubo de 3×3×3 de su carcasa ({@link CubeStructure}). Quema lo que tiene en su hueco de combustible (entra por arriba y los
 * lados, con tolvas o tuberías, o con clic derecho); lo que sobra (cubos vacíos) sale por abajo.
 */
public abstract class StructureGeneratorBlockEntity extends GeneratorBlockEntity implements WorldlyContainer {
    public static final int FUEL = 0;
    public static final int LEFTOVER = 1;
    private static final int[] TOP_AND_SIDES = {FUEL};
    private static final int[] BOTTOM = {LEFTOVER};
    protected final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    /** Si el cubo está completo (se mira cada segundo). */
    protected boolean formed;
    /** Carcasas que faltan como poco (para el aviso). */
    protected int missing = 26;
    /** Centro del cubo formado. */
    protected BlockPos center;

    protected StructureGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long baseCapacity, long maxOutput) {
        super(type, pos, state, baseCapacity, maxOutput);
    }

    /** El bloque de carcasa de este multibloque. */
    protected abstract Block casing();

    /** Si vale como combustible. */
    public abstract boolean isFuel(ItemStack stack);

    /** Mira si el cubo está formado. */
    protected boolean checkStructure(ServerLevel level) {
        Block casing = casing();
        CubeStructure.Lookup lookup = (x, y, z) -> {
            BlockPos p = new BlockPos(x, y, z);
            return level.isLoaded(p) && level.getBlockState(p).is(casing);
        };
        int[] found = CubeStructure.find(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), lookup);
        formed = found != null;
        center = found == null ? null : new BlockPos(found[0], found[1], found[2]);
        missing = formed ? 0 : CubeStructure.missing(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), lookup);
        return formed;
    }

    public boolean formed() {
        return formed;
    }

    /** Enciende o apaga la luz del controlador (solo si cambia). */
    protected void setLit(ServerLevel level, boolean lit) {
        BlockState state = getBlockState();
        if (state.hasProperty(StructureGeneratorBlock.LIT) && state.getValue(StructureGeneratorBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(StructureGeneratorBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected double speedBonus() {
        return rules().config().heavySpeedBonus;
    }

    /** Clic derecho con combustible: lo mete en el hueco (lo que quepa). Devuelve si ha metido algo. */
    public boolean insertHeld(ServerPlayer player, ItemStack held) {
        if (!isFuel(held)) {
            return false;
        }
        ItemStack slot = items.get(FUEL);
        if (!slot.isEmpty() && !ItemStack.isSameItemSameComponents(slot, held)) {
            return false;
        }
        int room = held.getMaxStackSize() - slot.getCount();
        int moved = Math.min(room, held.getCount());
        if (moved <= 0) {
            return false;
        }
        if (slot.isEmpty()) {
            items.set(FUEL, held.copyWithCount(moved));
        } else {
            slot.grow(moved);
        }
        if (!player.isCreative()) {
            held.shrink(moved);
        }
        setChanged();
        return true;
    }

    /** Clic derecho con la mano vacía: devuelve lo que sobra (cubos vacíos) si hay. */
    public boolean giveLeftover(ServerPlayer player) {
        ItemStack left = items.get(LEFTOVER);
        if (left.isEmpty()) {
            return false;
        }
        items.set(LEFTOVER, ItemStack.EMPTY);
        if (!player.getInventory().add(left)) {
            player.drop(left, false);
        }
        setChanged();
        return true;
    }

    /** Gasta un combustible del hueco y guarda lo que deja (un cubo de lava deja un cubo vacío). */
    protected ItemStack consumeFuel() {
        ItemStack slot = items.get(FUEL);
        if (slot.isEmpty() || !isFuel(slot)) {
            return ItemStack.EMPTY;
        }
        ItemStack used = slot.copyWithCount(1);
        ItemStack remainder = slot.getItem().hasCraftingRemainingItem() ? new ItemStack(slot.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
        slot.shrink(1);
        if (!remainder.isEmpty()) {
            ItemStack left = items.get(LEFTOVER);
            if (left.isEmpty()) {
                items.set(LEFTOVER, remainder);
            } else if (ItemStack.isSameItemSameComponents(left, remainder) && left.getCount() < left.getMaxStackSize()) {
                left.grow(1);
            } else if (level != null) {
                Block.popResource(level, worldPosition.above(), remainder);
            }
        }
        setChanged();
        return used;
    }

    // ------------------------------------------------------------------ inventario (tolvas y tuberías)

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? BOTTOM : TOP_AND_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index == FUEL && isFuel(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index == LEFTOVER;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return index == FUEL && isFuel(stack);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return false; // no tiene pantalla
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
    }
}
