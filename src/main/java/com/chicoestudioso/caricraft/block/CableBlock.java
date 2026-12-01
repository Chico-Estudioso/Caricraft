package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.server.caritech.CableNetworks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import team.reborn.energy.api.EnergyStorage;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Cable de Caritech (cobre, hierro, oro o diamante). Se conecta a otros cables y a cualquier bloque con energía de la API
 * común. Los cables unidos forman una red que reparte entre las máquinas lo que le entra; la red mueve como mucho lo que
 * aguanta su cable más flojo.
 */
public class CableBlock extends Block {
    public static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);

    static {
        ARMS.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5));
        ARMS.put(Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16));
        ARMS.put(Direction.WEST, Block.box(0, 5, 5, 5, 11, 11));
        ARMS.put(Direction.EAST, Block.box(11, 5, 5, 16, 11, 11));
        ARMS.put(Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11));
        ARMS.put(Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
    }

    private final EnergyTier tier;
    private final MapCodec<CableBlock> codec;

    public CableBlock(EnergyTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        this.codec = simpleCodec(p -> new CableBlock(tier, p));
        BlockState state = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) {
            state = state.setValue(side, false);
        }
        registerDefaultState(state);
    }

    public EnergyTier tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet()) {
            if (state.getValue(side.getValue())) {
                shape = Shapes.or(shape, ARMS.get(side.getKey()));
            }
        }
        return shape;
    }

    /** Se conecta a otro cable o a un bloque que tenga energía por ese lado. */
    public static boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockPos other = pos.relative(side);
        BlockState state = level.getBlockState(other);
        if (state.getBlock() instanceof CableBlock) {
            return true;
        }
        return level instanceof Level real && EnergyStorage.SIDED.find(real, other, side.getOpposite()) != null;
    }

    private BlockState connected(LevelAccessor level, BlockPos pos, BlockState state) {
        for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet()) {
            state = state.setValue(side.getValue(), connects(level, pos, side.getKey()));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean now = connects(level, pos, side);
        // Solo cambia la red si cambia una conexión (un cultivo que crece al lado no la toca).
        if (now != state.getValue(SIDES.get(side)) && level instanceof ServerLevel server) {
            CableNetworks.invalidate(server);
        }
        return state.setValue(SIDES.get(side), now);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (level instanceof ServerLevel server && !old.is(state.getBlock())) {
            // Puesto con comandos o por otro mod: se conecta igual que si lo pusiera un jugador.
            BlockState connected = connected(level, pos, state);
            if (connected != state) {
                level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
            }
            CableNetworks.invalidate(server);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        if (level instanceof ServerLevel server && !now.is(state.getBlock())) {
            CableNetworks.invalidate(server);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (level instanceof ServerLevel server) {
            BlockState updated = connected(level, pos, state);
            if (updated != state) {
                level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
                CableNetworks.invalidate(server);
            }
        }
    }

    /** Con algo en la mano manda el objeto (mejoras, llave, kits o poner un bloque al lado); la información, con la mano vacía. */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                                  net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(CableNetworks.info(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip.cable", tier.transfer()).withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
