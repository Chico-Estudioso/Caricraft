package com.chicoestudioso.caricraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/**
 * Cofre comunitario de la aldea. No guarda nada dentro: es la ventanilla del almacén comunitario del dúo, que vive en el
 * servidor, así que romperlo no suelta nada y varios cofres en la aldea abren el mismo almacén. Solo lo abren los dueños de
 * la aldea (dentro de ella).
 */
public class CommunalChestBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Lo pone el cliente: abre la pantalla del cofre. */
    private static Consumer<BlockPos> clientOpener = pos -> {
    };
    /** Lo pone el servidor: apunta que el jugador lo ha abierto (y comprueba si es dueño). */
    private static java.util.function.BiConsumer<ServerPlayer, BlockPos> serverOpener = (player, pos) -> {
    };

    public CommunalChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static void setClientOpener(Consumer<BlockPos> opener) {
        clientOpener = opener;
    }

    public static void setServerOpener(java.util.function.BiConsumer<ServerPlayer, BlockPos> opener) {
        serverOpener = opener;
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            clientOpener.accept(pos);
        } else if (player instanceof ServerPlayer serverPlayer) {
            serverOpener.accept(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
