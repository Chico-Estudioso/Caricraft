package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.TombstoneBlockEntity;
import com.chicoestudioso.caricraft.server.company.VillageDefense;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lápida de un aldeano de la Compañía. Sale donde muere; se puede romper (se recoge con su nombre y sus datos) y poner en el
 * cementerio de la aldea. Clic derecho con un tótem mecanizado II, en el cementerio, lo revive.
 */
public class TombstoneBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<TombstoneBlock> CODEC = simpleCodec(TombstoneBlock::new);
    private static final VoxelShape NS = Block.box(2, 0, 5, 14, 15, 11);
    private static final VoxelShape EW = Block.box(5, 0, 2, 11, 15, 14);

    public TombstoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TombstoneBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        if (!stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof TombstoneBlockEntity grave) {
            VillageDefense.revive(serverPlayer, pos, grave, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TombstoneBlockEntity grave) {
            player.displayClientMessage(Component.translatable("caricraft.company.grave_info", grave.name()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Al romperla (fuera del creativo) sale la lápida con su nombre y sus datos; la tabla de botín no suelta nada. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && !player.isCreative() && level.getBlockEntity(pos) instanceof TombstoneBlockEntity grave) {
            ItemStack item = item(grave.party(), grave.companion(), grave.name());
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, item);
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** La lápida como objeto, con el nombre de quien yace y sus datos para volver a ponerla. */
    public static ItemStack item(java.util.UUID party, java.util.UUID companion, String name) {
        ItemStack item = new ItemStack(ModBlocks.TOMBSTONE);
        item.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(TombstoneBlockEntity.data(party, companion, name)));
        item.set(DataComponents.ITEM_NAME, Component.translatable("caricraft.company.grave_name", name));
        return item;
    }
}
