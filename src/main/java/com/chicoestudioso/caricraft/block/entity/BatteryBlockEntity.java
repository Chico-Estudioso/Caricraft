package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.chicoestudioso.caricraft.core.energy.PortMode;
import com.chicoestudioso.caricraft.core.energy.BatteryFlow;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

/**
 * Batería de Caritech: guarda energía. Cada cara es entrada, salida, entrada y salida o nada (propiedades del bloque, la llave
 * inglesa las cambia). Por las de entrada acepta energía; por las de salida la empuja a lo que tenga al lado y deja sacarla;
 * las de nada no se conectan. Entre todas las salidas no pasa de {@link #rate} por tick, y lo mismo al cargarse desde las
 * redes de cables.
 *
 * <p>A los cables de Caritech no les empuja: la red le pide lo que falta y le da lo que sobra según su papel en ella
 * ({@link BatteryFlow}). Así una batería con entrada y salida en la misma red guarda lo que sobra de los generadores y da lo
 * que falta a las máquinas, sin devolverse su propia energía.</p>
 */
public class BatteryBlockEntity extends MachineBlockEntity {
    private final EnergyTier tier;
    private final EnergyStorage input;
    private final EnergyStorage output;
    private final EnergyStorage both;
    /** Lo que ha dado y lo que ha recibido de las redes en el tick {@link #flowTick}, para no pasar de {@link #rate}. */
    private long flowTick = Long.MIN_VALUE;
    private long givenThisTick;
    private long takenThisTick;
    /**
     * Si las caras del bloque ya están puestas. Las baterías de antes de las caras configurables no lo traen guardado: en su
     * primer tick se ponen como eran (salida por la cara de la luz roja y entrada por las demás).
     */
    private boolean portsReady;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, state.getBlock() instanceof BatteryBlock battery ? battery.tier() : EnergyTier.COPPER);
    }

    private BatteryBlockEntity(BlockPos pos, BlockState state, EnergyTier tier) {
        super(ModBlockEntities.BATTERY, pos, state, capacity(tier), rate(tier), rate(tier));
        this.tier = tier;
        this.portsReady = !BatteryBlock.looksLegacy(state);
        this.input = new LimitingEnergyStorage(energy, rate(tier), 0);
        this.output = new LimitingEnergyStorage(energy, 0, rate(tier));
        this.both = new LimitingEnergyStorage(energy, rate(tier), rate(tier));
    }

    public EnergyTier tier() {
        return tier;
    }

    /** Al recogerla (botín), la batería se lleva su energía en el objeto. */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (energy.amount > 0) {
            components.set(EnergyStorage.ENERGY_COMPONENT, energy.amount);
        }
    }

    /** Al ponerla, recupera la energía que traía el objeto. */
    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        Long stored = components.get(EnergyStorage.ENERGY_COMPONENT);
        if (stored != null) {
            energy.set(stored);
        }
    }

    /**
     * Capacidad base (Caritech 6, cuatro veces la de antes): cobre 400.000, hierro 4.000.000, diamante 40.000.000, netherita
     * 400.000.000 y estelar 4.000.000.000.
     */
    public static long capacity(EnergyTier tier) {
        return switch (tier) {
            case COPPER -> 400_000L;
            case IRON, GOLD -> 4_000_000L;
            case DIAMOND -> 40_000_000L;
            case NETHERITE -> 400_000_000L;
            case STELLAR -> 4_000_000_000L;
        };
    }

    /** Entrada y salida por tick: el doble de lo que pasa por un cable de su nivel. */
    public static long rate(EnergyTier tier) {
        return tier.transfer() * 2;
    }

    @Override
    public boolean acceptsSpeed() {
        return false;
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return switch (BatteryBlock.mode(getBlockState(), side)) {
            case INPUT -> input;
            case OUTPUT -> output;
            case BOTH -> both;
            case NONE -> null;
        };
    }

    // ------------------------------------------------------------------ redes de cables (las llama CableNetworks)

    private void resetFlow(long gameTime) {
        if (flowTick != gameTime) {
            flowTick = gameTime;
            givenThisTick = 0;
            takenThisTick = 0;
        }
    }

    /** Lo que aún puede dar este tick. */
    public long supplyRoom(long gameTime) {
        resetFlow(gameTime);
        return Math.max(0, Math.min(energy.amount, rate(tier) - givenThisTick));
    }

    /** Lo que aún puede guardar este tick. */
    public long chargeRoom(long gameTime) {
        resetFlow(gameTime);
        return Math.max(0, Math.min(energy.capacity - energy.amount, rate(tier) - takenThisTick));
    }

    /** Da energía a una red: la saca y devuelve cuánta ha salido. */
    public long supply(long amount, long gameTime) {
        long out = Math.min(Math.max(0, amount), supplyRoom(gameTime));
        if (out > 0) {
            energy.amount -= out;
            givenThisTick += out;
            setChanged();
        }
        return out;
    }

    /** Recibe energía de una red y devuelve cuánta ha entrado. */
    public long charge(long amount, long gameTime) {
        long in = Math.min(Math.max(0, amount), chargeRoom(gameTime));
        if (in > 0) {
            energy.amount += in;
            takenThisTick += in;
            setChanged();
        }
        return in;
    }

    /** Devuelve lo que una red le había pedido y al final no ha usado. */
    public void refund(long amount, long gameTime) {
        long back = Math.min(Math.max(0, amount), energy.capacity - energy.amount);
        if (back > 0) {
            energy.amount += back;
            resetFlow(gameTime);
            givenThisTick = Math.max(0, givenThisTick - back);
            setChanged();
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BatteryBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!be.portsReady) {
            be.portsReady = true;
            be.setChanged();
            if (state.hasProperty(BatteryBlock.FACING)) {
                level.setBlock(pos, BatteryBlock.withOutput(state, state.getValue(BatteryBlock.FACING)), net.minecraft.world.level.block.Block.UPDATE_ALL);
                com.chicoestudioso.caricraft.server.caritech.CableNetworks.invalidate(server);
            }
            return;
        }
        if (be.energy.amount <= 0) {
            return;
        }
        // Empuja por cada cara que da, empezando cada tick por una distinta, sin pasar del límite entre todas. A los cables de
        // Caritech no: la red le pide lo que falta (aquí solo se asegura de que la red exista, porque las redes se calculan al
        // usarlas). Por una cara de entrada y salida tampoco a otra batería de Caritech, que se la devolvería.
        long gameTime = level.getGameTime();
        long budget = be.supplyRoom(gameTime);
        int start = (int) Math.floorMod(gameTime, 6L);
        for (int k = 0; k < 6 && be.energy.amount > 0; k++) {
            Direction side = Direction.from3DDataValue((start + k) % 6);
            PortMode mode = BatteryBlock.mode(state, side);
            if (!mode.gives()) {
                continue;
            }
            BlockPos next = pos.relative(side);
            if (!level.isLoaded(next)) {
                continue;
            }
            BlockState neighbour = level.getBlockState(next);
            if (neighbour.getBlock() instanceof com.chicoestudioso.caricraft.block.CableBlock) {
                com.chicoestudioso.caricraft.server.caritech.CableNetworks.network(server, next);
                continue;
            }
            if (budget <= 0 || mode == PortMode.BOTH && neighbour.getBlock() instanceof BatteryBlock) {
                continue;
            }
            long pushed = be.pushTo(server, side, be.output, budget);
            if (pushed > 0) {
                budget -= pushed;
                be.givenThisTick += pushed;
            }
        }
    }

    /** Línea del HUD para la cara que se mira: entrada, salida o nada, y cuántas salidas tiene. */
    public Component portDetail(Direction face) {
        int outputs = 0;
        int inputs = 0;
        for (Direction side : Direction.values()) {
            PortMode mode = BatteryBlock.mode(getBlockState(), side);
            outputs += mode.gives() ? 1 : 0;
            inputs += mode.accepts() ? 1 : 0;
        }
        String mode = face == null ? "none" : BatteryBlock.mode(getBlockState(), face).name().toLowerCase(java.util.Locale.ROOT);
        return Component.translatable("caricraft.blockhud.battery_face." + mode, outputs, inputs);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Ports", portsReady);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        portsReady = tag.getBoolean("Ports");
    }

    @Override
    public Component info() {
        return CaritechText.battery("block.caricraft.battery_" + tier.id(), energy.amount, energy.capacity, rate(tier), capacityUpgrades,
                rules().config().upgradeMax);
    }
}
