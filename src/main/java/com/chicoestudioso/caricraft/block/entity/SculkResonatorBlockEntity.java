package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

/**
 * Resonador de sculk: capta las vibraciones de alrededor (pasos, minar, puertas, mobs, Pokémon…) como un sensor de sculk
 * y las convierte en energía según su frecuencia. Una energía renovable que sale de la vida que hay cerca.
 */
public class SculkResonatorBlockEntity extends GeneratorBlockEntity implements GameEventListener.Provider<SculkResonatorBlockEntity.Listener> {
    /** Bloques a la redonda en los que capta vibraciones. */
    public static final int RADIUS = 8;
    private final Listener listener;
    /** Lo captado en el segundo actual (con su tope) y lo captado el segundo anterior (para la información). */
    private long thisSecond;
    private long lastSecond;
    private long secondStart;
    private int events;
    private int lastEvents;

    public SculkResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCULK_RESONATOR, pos, state, 20_000);
        this.listener = new Listener(new BlockPositionSource(pos));
    }

    @Override
    public Listener getListener() {
        return listener;
    }

    @Override
    protected long production(ServerLevel level) {
        return 0; // la energía llega con cada vibración
    }

    private void roll(long time) {
        if (time - secondStart >= 20) {
            lastSecond = thisSecond;
            lastEvents = events;
            thisSecond = 0;
            events = 0;
            secondStart = time;
        }
    }

    @Override
    public long rate() {
        return lastSecond / 20;
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.sculk_resonator";
    }

    @Override
    public Component info() {
        roll(level == null ? 0 : level.getGameTime());
        return com.chicoestudioso.caricraft.server.caritech.CaritechText.generator(nameKey(), lastSecond / 20, energy.amount, energy.capacity,
                speedUpgrades, capacityUpgrades, rules().config().upgradeMax,
                Component.translatable("caricraft.caritech.detail.vibrations", lastEvents));
    }

    /** Escucha las vibraciones como un sensor de sculk. */
    public final class Listener implements GameEventListener {
        private final PositionSource source;

        Listener(PositionSource source) {
            this.source = source;
        }

        @Override
        public PositionSource getListenerSource() {
            return source;
        }

        @Override
        public int getListenerRadius() {
            return RADIUS;
        }

        @Override
        public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 origin) {
            int frequency = VibrationSystem.getGameEventFrequency(event);
            if (frequency <= 0 || isRemoved()) {
                return false;
            }
            roll(level.getGameTime());
            long room = Math.max(0, rules().vibrationCap() - thisSecond);
            long gain = Math.min(room, rules().boosted(rules().vibration(frequency), speedUpgrades));
            if (gain <= 0) {
                return false;
            }
            thisSecond += gain;
            events++;
            energy.add(gain);
            setChanged();
            return true;
        }
    }
}
