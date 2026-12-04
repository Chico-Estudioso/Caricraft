package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.caritech.Concentrate;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;
import java.util.Map;

/**
 * Procesador de menas de Caritech: con energía convierte cada mena (2 concentrados) o mineral en bruto (1) en
 * concentrados, que se venden al Técnico de Caritech. Hueco 0 de entrada (por arriba y los lados) y 1 de salida (por
 * abajo), así que funciona con tolvas y tuberías. Clic derecho con menas para meterlas; con la mano vacía, se recoge lo
 * hecho.
 */
public class OreProcessorBlockEntity extends WorkerBlockEntity implements WorldlyContainer {
    private static final int[] INPUT = {0};
    private static final int[] OUTPUT = {1};
    private static final Map<Concentrate, TagKey<Item>> ORE_TAGS = new EnumMap<>(Concentrate.class);
    private static final Map<Concentrate, TagKey<Item>> RAW_TAGS = new EnumMap<>(Concentrate.class);

    static {
        for (Concentrate c : Concentrate.values()) {
            ORE_TAGS.put(c, TagKey.create(Registries.ITEM, ResourceLocation.parse(c.oreTag())));
            if (c.rawTag() != null) {
                RAW_TAGS.put(c, TagKey.create(Registries.ITEM, ResourceLocation.parse(c.rawTag())));
            }
        }
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private long progress;

    public OreProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ORE_PROCESSOR, pos, state, 20_000, 1_024);
    }

    /** Lo que sale de un objeto: el concentrado y cuántos, o {@code null} si no es una mena. */
    public record Output(Concentrate concentrate, int count) {
        ItemStack stack() {
            return new ItemStack(CaritechItems.CONCENTRATES.get(concentrate), count);
        }
    }

    public static Output recipe(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (Concentrate c : Concentrate.values()) {
            if (stack.is(ORE_TAGS.get(c))) {
                return new Output(c, 2);
            }
            TagKey<Item> raw = RAW_TAGS.get(c);
            if (raw != null && stack.is(raw)) {
                return new Output(c, 1);
            }
        }
        return null;
    }

    private long cost() {
        return rules().efficient(rules().config().processorEnergy, efficiencyUpgrades);
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected void work(ServerLevel level) {
        Output out = recipe(items.get(0));
        if (out == null) {
            progress = 0;
            return;
        }
        ItemStack result = items.get(1);
        if (!result.isEmpty() && (!ItemStack.isSameItemSameComponents(result, out.stack())
                || result.getCount() + out.count() > result.getMaxStackSize())) {
            return;
        }
        progress += draw(Math.min(rules().boosted(rules().config().processorRate, speedUpgrades), cost() - progress));
        if (progress < cost()) {
            return;
        }
        progress = 0;
        items.get(0).shrink(1);
        if (result.isEmpty()) {
            items.set(1, out.stack());
        } else {
            result.grow(out.count());
        }
        setChanged();
        if (level.getGameTime() % 4 == 0) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25F, 1.4F);
        }
    }

    @Override
    public boolean acceptsOnClient(ItemStack stack) {
        return recipe(stack) != null;
    }

    @Override
    public boolean useHeld(ServerPlayer player, ItemStack stack) {
        if (recipe(stack) == null) {
            return false;
        }
        ItemStack input = items.get(0);
        if (input.isEmpty()) {
            items.set(0, stack.split(stack.getMaxStackSize()));
        } else if (ItemStack.isSameItemSameComponents(input, stack)) {
            int move = Math.min(stack.getCount(), input.getMaxStackSize() - input.getCount());
            input.grow(move);
            stack.shrink(move);
        } else {
            player.displayClientMessage(Component.translatable("caricraft.caritech.processor.busy").withStyle(ChatFormatting.YELLOW), true);
            return true;
        }
        setChanged();
        player.displayClientMessage(info(), true);
        return true;
    }

    @Override
    public void useEmpty(ServerPlayer player) {
        ItemStack result = items.get(1);
        if (!result.isEmpty()) {
            int count = result.getCount();
            ItemStack give = result.copy();
            items.set(1, ItemStack.EMPTY);
            if (!player.getInventory().add(give) && !give.isEmpty()) {
                player.drop(give, false);
            }
            setChanged();
            player.displayClientMessage(Component.translatable("caricraft.caritech.processor.taken", count, give.isEmpty()
                    ? result.getHoverName() : give.getHoverName()), true);
            return;
        }
        player.displayClientMessage(info(), true);
    }

    @Override
    public Component info() {
        ItemStack input = items.get(0);
        ItemStack result = items.get(1);
        return Component.translatable("block.caricraft.ore_processor").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("caricraft.caritech.info.processor",
                        input.isEmpty() ? Component.translatable("caricraft.caritech.nothing") : Component.literal(input.getCount() + " × ").append(input.getHoverName()),
                        result.isEmpty() ? Component.translatable("caricraft.caritech.nothing") : Component.literal(result.getCount() + " × ").append(result.getHoverName()),
                        CaritechText.number(energy.amount), CaritechText.number(energy.capacity), speedUpgrades, rules().config().upgradeMax)
                        .withStyle(ChatFormatting.WHITE));
    }

    // ------------------------------------------------------------------ inventario (tolvas y tuberías)

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT : INPUT;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 0 && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && recipe(stack) != null;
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
