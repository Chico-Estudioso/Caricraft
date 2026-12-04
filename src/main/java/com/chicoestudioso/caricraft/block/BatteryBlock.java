package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import com.chicoestudioso.caricraft.core.energy.PortMode;

/**
 * Batería de Caritech (cobre, hierro o diamante). Cada cara es entrada (marco azul), salida (marco naranja), entrada y
 * salida (marco verde) o nada; la llave inglesa cambia la cara que se toca. Al ponerla, sale por la cara que mira a quien la pone y entra por las demás.
 *
 * <p>{@link #FACING} ya no se pinta: se queda para saber, en las baterías de antes, cuál era su salida.
 */
public class BatteryBlock extends MachineBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<BatteryPort> DOWN = EnumProperty.create("down", BatteryPort.class);
    public static final EnumProperty<BatteryPort> UP = EnumProperty.create("up", BatteryPort.class);
    public static final EnumProperty<BatteryPort> NORTH = EnumProperty.create("north", BatteryPort.class);
    public static final EnumProperty<BatteryPort> SOUTH = EnumProperty.create("south", BatteryPort.class);
    public static final EnumProperty<BatteryPort> WEST = EnumProperty.create("west", BatteryPort.class);
    public static final EnumProperty<BatteryPort> EAST = EnumProperty.create("east", BatteryPort.class);
    private final EnergyTier tier;
    private final MapCodec<BatteryBlock> codec;

    public BatteryBlock(EnergyTier tier, Properties properties) {
        super(properties, "caricraft.caritech.tooltip.battery");
        this.tier = tier;
        this.codec = simpleCodec(p -> new BatteryBlock(tier, p));
        registerDefaultState(withOutput(stateDefinition.any(), Direction.NORTH));
    }

    /** La propiedad de esa cara. */
    public static EnumProperty<BatteryPort> port(Direction side) {
        return switch (side) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    /** Qué hace esa cara de la batería. */
    public static PortMode mode(BlockState state, Direction side) {
        EnumProperty<BatteryPort> property = port(side);
        return state.hasProperty(property) ? state.getValue(property).mode() : PortMode.NONE;
    }

    /** Sale por {@code front} y entra por las demás caras (como al ponerla, o como eran las baterías de antes). */
    public static BlockState withOutput(BlockState state, Direction front) {
        PortMode[] modes = PortMode.withOutput(front.get3DDataValue());
        BlockState out = state.setValue(FACING, front);
        for (Direction side : Direction.values()) {
            out = out.setValue(port(side), BatteryPort.of(modes[side.get3DDataValue()]));
        }
        return out;
    }

    /**
     * Si las caras están como las de una batería sin configurar (sale por el norte) pero la batería mira a otro lado: pasa
     * con las de antes de las caras configurables y con {@code /setblock ...[facing=east]}. Entonces la salida es su frente.
     */
    public static boolean looksLegacy(BlockState state) {
        return state.hasProperty(FACING) && state.getValue(FACING) != Direction.NORTH
                && withOutput(state, Direction.NORTH).setValue(FACING, state.getValue(FACING)).equals(state);
    }

    /** Pasa esa cara al siguiente modo (entrada → salida → entrada y salida → nada → entrada). */
    public static BlockState cycle(BlockState state, Direction side) {
        return state.setValue(port(side), BatteryPort.of(mode(state, side).next()));
    }

    public EnergyTier tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DOWN, UP, NORTH, SOUTH, WEST, EAST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // La salida mira hacia quien la pone (como un dispensador); las demás caras, de entrada.
        return withOutput(defaultBlockState(), context.getNearestLookingDirection().getOpposite());
    }

    /** Al girar (estructuras, gadgets de copiar y pegar), las caras giran con la batería. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            out = out.setValue(port(rotation.rotate(side)), state.getValue(port(side)));
        }
        return out;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != ModBlockEntities.BATTERY ? null
                : (lvl, pos, st, be) -> BatteryBlockEntity.tick(lvl, pos, st, (BatteryBlockEntity) be);
    }
}
