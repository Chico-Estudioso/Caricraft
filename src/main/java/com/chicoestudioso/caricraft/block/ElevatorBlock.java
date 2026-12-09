package com.chicoestudioso.caricraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Ascensor: saltando encima se sube al siguiente ascensor del mismo color que haya arriba; agachándose, al de abajo. El
 * color se cambia con un tinte (clic derecho) y el bloque lo conserva al romperlo y al cogerlo con la rueda.
 * <p>
 * El cliente solo avisa de que el jugador ha saltado o se ha agachado encima; el servidor busca el destino y lo mueve
 * ({@code server/elevator/Elevators}).
 */
public final class ElevatorBlock extends Block {
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    public ElevatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COLOR, DyeColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }

    public static boolean is(BlockState state) {
        return state.getBlock() instanceof ElevatorBlock;
    }

    /** Si en {@code pos} hay un ascensor de ese color. */
    public static boolean isElevator(BlockGetter level, BlockPos pos, DyeColor color) {
        BlockState state = level.getBlockState(pos);
        return is(state) && state.getValue(COLOR) == color;
    }

    /** Si encima de {@code pos} hay dos bloques por los que pasa el jugador (sin colisión). */
    public static boolean hasRoom(BlockGetter level, BlockPos pos) {
        for (int i = 1; i <= 2; i++) {
            BlockPos above = pos.above(i);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** El objeto de un ascensor de ese color. */
    public static ItemStack stack(Block block, DyeColor color) {
        ItemStack stack = new ItemStack(block);
        if (color != DyeColor.WHITE) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(COLOR, color));
        }
        return stack;
    }

    /** Color de un objeto de ascensor (blanco si no lo dice). */
    public static DyeColor colorOf(ItemStack stack) {
        BlockItemStateProperties props = stack.get(DataComponents.BLOCK_STATE);
        DyeColor color = props == null ? null : props.get(COLOR);
        return color == null ? DyeColor.WHITE : color;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return stack(this, state.getValue(COLOR));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        DyeColor color = dye.getDyeColor();
        if (state.getValue(COLOR) == color) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(COLOR, color), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
