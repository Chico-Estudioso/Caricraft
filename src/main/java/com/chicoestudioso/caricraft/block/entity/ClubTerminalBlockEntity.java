package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Terminal del club (casino de la aldea): gasta energía sin parar ({@code club.terminalEnergy} E/t). Mientras la tiene, el
 * casino está abierto; si se queda sin ella, cierra hasta que vuelva. Se apunta en una lista para que el servidor sepa qué
 * terminales tienen energía sin tener que buscarlas.
 */
public class ClubTerminalBlockEntity extends WorkerBlockEntity {
    /** Terminales con energía: posición → último tick del juego en que la tuvieron. */
    private static final Map<GlobalPos, Long> POWERED = new ConcurrentHashMap<>();
    /** Ticks que aguanta abierto el casino tras el último tick con energía. */
    public static final long GRACE = 40;

    private boolean powered;

    public ClubTerminalBlockEntity(BlockPos pos, BlockState state) {
        // Poca reserva (unos 2 s a 32 E/t): el casino necesita energía constante, no una batería escondida dentro.
        super(ModBlockEntities.CLUB_TERMINAL, pos, state, 1_280, 1_024);
    }

    private static long rate() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null ? 32 : mod.core().config().club.terminalEnergy;
    }

    @Override
    public boolean acceptsSpeed() {
        return false;
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected void work(ServerLevel level) {
        long need = rules().efficient(rate(), efficiencyUpgrades);
        boolean now = need <= 0 || energy.amount >= need;
        if (now && need > 0) {
            draw(need);
        }
        if (now) {
            POWERED.put(GlobalPos.of(level.dimension(), worldPosition.immutable()), level.getGameTime());
        }
        if (now != powered) {
            powered = now;
            setChanged();
        }
    }

    /** Al cerrar el mundo (en un jugador se puede abrir otro en la misma sesión). */
    public static void clearAll() {
        POWERED.clear();
    }

    /** Si hay algún terminal con energía en esa dimensión a {@code radius} bloques (en horizontal y vertical) o menos. */
    public static boolean poweredNear(ServerLevel level, BlockPos center, int radius) {
        long time = level.getGameTime();
        for (Map.Entry<GlobalPos, Long> e : POWERED.entrySet()) {
            GlobalPos at = e.getKey();
            if (!at.dimension().equals(level.dimension()) || time - e.getValue() > GRACE) {
                continue;
            }
            BlockPos p = at.pos();
            if (Math.abs(p.getX() - center.getX()) <= radius && Math.abs(p.getY() - center.getY()) <= radius
                    && Math.abs(p.getZ() - center.getZ()) <= radius) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onRemoved(ServerLevel level) {
        POWERED.remove(GlobalPos.of(level.dimension(), worldPosition));
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            POWERED.remove(GlobalPos.of(level.dimension(), worldPosition));
        }
    }

    @Override
    public Component info() {
        return Component.translatable("block.caricraft.club_terminal").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.translatable(powered ? "caricraft.club.terminal_on" : "caricraft.club.terminal_off",
                        CaritechText.number(rate()), CaritechText.number(energy.amount), CaritechText.number(energy.capacity))
                        .withStyle(powered ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
}
