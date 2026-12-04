package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.caritech.SoulType;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Destilador de pociones de Caritech: con energía hace pociones arrojadizas con <b>solo cristal</b> (no frascos), agua y
 * almas de los mobs del Desafío Dúo. El agua sale de una fuente al lado, de un caldero con agua o de cualquier tanque o
 * tubería de fluidos (API de Fabric: Oritech incluido). 3 almas dan la poción normal, 6 la larga y 9 la de nivel II.
 * Huecos: 0 cristal, 1 almas y 2 a 5 pociones (por abajo).
 */
public class PotionDistillerBlockEntity extends WorkerBlockEntity implements WorldlyContainer {
    private static final int[] TOP = {0, 1};
    private static final int[] BOTTOM = {2, 3, 4, 5};
    private static final long WATER = FluidConstants.BUCKET / 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
    private long progress;
    private boolean water;

    public PotionDistillerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POTION_DISTILLER, pos, state, 30_000, 1_024);
    }

    private long cost() {
        return rules().efficient(rules().config().distillerEnergy, efficiencyUpgrades);
    }

    private int freeOutput() {
        for (int slot = 2; slot < items.size(); slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected void work(ServerLevel level) {
        SoulType type = CaritechItems.soul(items.get(1));
        SoulType.Brew brew = type == null ? null : type.brew(items.get(1).getCount());
        if (brew == null || !items.get(0).is(Items.GLASS) || freeOutput() < 0) {
            progress = 0;
            return;
        }
        if (level.getGameTime() % 20 == 0 || progress == 0) {
            water = drawWater(level, true);
        }
        if (!water) {
            return;
        }
        progress += draw(Math.min(rules().boosted(rules().config().distillerRate, speedUpgrades), cost() - progress));
        if (progress < cost()) {
            return;
        }
        if (!drawWater(level, false)) {
            water = false;
            return;
        }
        progress = 0;
        ItemStack potion = new ItemStack(Items.SPLASH_POTION);
        BuiltInRegistries.POTION.getHolder(ResourceLocation.parse(brew.potion()))
                .ifPresent(holder -> potion.set(DataComponents.POTION_CONTENTS, new PotionContents(holder)));
        items.get(0).shrink(1);
        items.get(1).shrink(brew.souls());
        items.set(freeOutput(), potion);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** Agua para una poción: fuente al lado (no se gasta), caldero con agua (baja un nivel) o un tanque (250 mB). */
    private boolean drawWater(ServerLevel level, boolean simulate) {
        for (Direction side : Direction.values()) {
            BlockPos at = worldPosition.relative(side);
            if (!level.isLoaded(at)) {
                continue;
            }
            FluidState fluid = level.getFluidState(at);
            if (fluid.is(Fluids.WATER) && fluid.isSource()) {
                return true;
            }
            BlockState state = level.getBlockState(at);
            if (state.is(Blocks.WATER_CAULDRON)) {
                if (!simulate) {
                    LayeredCauldronBlock.lowerFillLevel(state, level, at);
                }
                return true;
            }
            Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, at, side.getOpposite());
            if (storage != null && storage.supportsExtraction()) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (storage.extract(FluidVariant.of(Fluids.WATER), WATER, transaction) == WATER) {
                        if (!simulate) {
                            transaction.commit();
                        }
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean acceptsOnClient(ItemStack stack) {
        return stack.is(Items.GLASS) || CaritechItems.soul(stack) != null;
    }

    @Override
    public boolean useHeld(ServerPlayer player, ItemStack stack) {
        int slot = stack.is(Items.GLASS) ? 0 : CaritechItems.soul(stack) != null ? 1 : -1;
        if (slot < 0) {
            return false;
        }
        ItemStack current = items.get(slot);
        if (current.isEmpty()) {
            items.set(slot, stack.split(stack.getMaxStackSize()));
        } else if (ItemStack.isSameItemSameComponents(current, stack)) {
            int move = Math.min(stack.getCount(), current.getMaxStackSize() - current.getCount());
            current.grow(move);
            stack.shrink(move);
        } else {
            player.displayClientMessage(Component.translatable("caricraft.caritech.distiller.other_soul").withStyle(ChatFormatting.YELLOW), true);
            return true;
        }
        setChanged();
        player.displayClientMessage(info(), true);
        return true;
    }

    @Override
    public void useEmpty(ServerPlayer player) {
        int given = 0;
        for (int slot = 2; slot < items.size(); slot++) {
            ItemStack potion = items.get(slot);
            if (!potion.isEmpty()) {
                items.set(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(potion)) {
                    player.drop(potion, false);
                }
                given++;
            }
        }
        if (given > 0) {
            setChanged();
            player.displayClientMessage(Component.translatable("caricraft.caritech.distiller.taken", given), true);
            return;
        }
        player.displayClientMessage(info(), true);
    }

    @Override
    public Component info() {
        if (level instanceof ServerLevel server) {
            water = drawWater(server, true);
        }
        SoulType type = CaritechItems.soul(items.get(1));
        int potions = 0;
        for (int slot = 2; slot < items.size(); slot++) {
            potions += items.get(slot).isEmpty() ? 0 : 1;
        }
        return Component.translatable("block.caricraft.potion_distiller").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("caricraft.caritech.info.distiller", items.get(0).is(Items.GLASS) ? items.get(0).getCount() : 0,
                        items.get(1).getCount(), type == null ? Component.translatable("caricraft.caritech.nothing")
                                : Component.translatable("item.caricraft.soul_" + type.id()),
                        Component.translatable(water ? "caricraft.caritech.distiller.water_yes" : "caricraft.caritech.distiller.water_no"),
                        potions, CaritechText.number(energy.amount), CaritechText.number(energy.capacity), speedUpgrades,
                        rules().config().upgradeMax).withStyle(ChatFormatting.WHITE));
    }

    // ------------------------------------------------------------------ inventario

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? BOTTOM : TOP;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= 2;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case 0 -> stack.is(Items.GLASS);
            case 1 -> CaritechItems.soul(stack) != null
                    && (items.get(1).isEmpty() || ItemStack.isSameItemSameComponents(items.get(1), stack));
            default -> false;
        };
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
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putLong("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getLong("Progress");
    }
}
