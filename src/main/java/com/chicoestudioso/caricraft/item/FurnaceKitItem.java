package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.CaritechFurnaceBlock;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.block.entity.CaritechFurnaceBlockEntity;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Kit de mejora de horno: clic derecho sobre un horno del nivel anterior (el de cobre, sobre un horno normal) y lo sube de
 * nivel sin quitarlo, con lo que tenga dentro, sus módulos y su energía. También se puede juntar con el horno en la mesa
 * de crafteo.
 */
public class FurnaceKitItem extends Item {
    private final FurnaceTier tier;

    public FurnaceKitItem(FurnaceTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public FurnaceTier tier() {
        return tier;
    }

    /** Si el kit vale para ese bloque (el horno del nivel anterior). */
    public boolean fits(BlockState state) {
        FurnaceTier previous = tier.previous();
        if (previous == null) {
            return state.is(Blocks.FURNACE);
        }
        return state.getBlock() instanceof CaritechFurnaceBlock furnace && furnace.tier() == previous;
    }

    /**
     * Clic derecho con un kit sobre un horno normal: el horno de Minecraft abriría su pantalla antes de que el kit actúe,
     * así que se adelanta. En el cliente solo deja pasar la petición; el servidor decide.
     */
    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || !(stack.getItem() instanceof FurnaceKitItem) || !level.getBlockState(hit.getBlockPos()).is(Blocks.FURNACE)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        return stack.useOn(new UseOnContext(player, hand, hit));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        boolean furnaceLike = state.is(Blocks.FURNACE) || state.getBlock() instanceof CaritechFurnaceBlock;
        if (!furnaceLike) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return fits(state) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (!fits(state)) {
            FurnaceTier previous = tier.previous();
            Component needed = previous == null ? Blocks.FURNACE.getName() : ModBlocks.FURNACES.get(previous).getName();
            player.displayClientMessage(Component.translatable("caricraft.caritech.kit.wrong", needed).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        upgrade(level, pos, state, player);
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 0.9F);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.3F, 1.6F);
        player.displayClientMessage(Component.translatable("caricraft.caritech.kit.done", ModBlocks.FURNACES.get(tier).getName())
                .withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.SUCCESS;
    }

    /** Cambia el horno por el del nivel del kit, con su contenido. */
    private void upgrade(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        CaritechFurnaceBlock next = ModBlocks.FURNACES.get(tier);
        Direction facing = state.hasProperty(AbstractFurnaceBlock.FACING) ? state.getValue(AbstractFurnaceBlock.FACING) : Direction.NORTH;
        BlockState nextState = next.defaultBlockState().setValue(CaritechFurnaceBlock.FACING, facing);
        if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity vanilla) {
            // Horno normal: la experiencia guardada para el jugador; entrada, combustible y salida pasan al nuevo.
            vanilla.awardUsedRecipesAndPopExperience(player);
            ItemStack input = vanilla.getItem(0).copy();
            ItemStack fuel = vanilla.getItem(1).copy();
            ItemStack result = vanilla.getItem(2).copy();
            vanilla.clearContent();
            level.setBlock(pos, nextState, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof CaritechFurnaceBlockEntity furnace) {
                furnace.setItem(CaritechFurnaceBlockEntity.INPUT, input);
                furnace.setItem(CaritechFurnaceBlockEntity.FUEL, fuel);
                furnace.setItem(CaritechFurnaceBlockEntity.OUTPUT, result);
            }
            return;
        }
        if (level.getBlockEntity(pos) instanceof CaritechFurnaceBlockEntity old) {
            // Horno de Caritech: se guarda todo (objetos, módulos, energía, progreso) y se carga en el del nivel nuevo.
            CompoundTag saved = old.detachForUpgrade(level.registryAccess());
            level.setBlock(pos, nextState.setValue(CaritechFurnaceBlock.LIT, state.getValue(CaritechFurnaceBlock.LIT)), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof CaritechFurnaceBlockEntity furnace) {
                furnace.loadWithComponents(saved, level.registryAccess());
                furnace.setChanged();
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        FurnaceTier previous = tier.previous();
        Component from = previous == null ? Component.translatable("block.minecraft.furnace")
                : Component.translatable("block.caricraft.caritech_furnace_" + previous.id());
        lines.add(Component.translatable("caricraft.caritech.tooltip.furnace_kit", from,
                Component.translatable("block.caricraft.caritech_furnace_" + tier.id())).withStyle(ChatFormatting.GRAY));
    }
}
