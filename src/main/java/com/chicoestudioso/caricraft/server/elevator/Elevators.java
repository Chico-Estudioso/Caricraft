package com.chicoestudioso.caricraft.server.elevator;

import com.chicoestudioso.caricraft.block.ElevatorBlock;
import com.chicoestudioso.caricraft.core.elevator.ElevatorRules;
import com.chicoestudioso.caricraft.network.ElevatorPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servidor del ascensor: recibe «he saltado / me he agachado» y, si el jugador de verdad está encima de un ascensor, lo
 * lleva al siguiente del mismo color en esa dirección ({@link ElevatorRules}).
 */
public final class Elevators {
    /** Ticks mínimos entre dos viajes del mismo jugador (evita repetir con el mismo salto). */
    private static final int COOLDOWN_TICKS = 5;
    /** Hasta cuánto por encima de la cara de arriba del ascensor se acepta (el salto ya ha empezado en el cliente). */
    private static final double TOLERANCE = 1.4;

    private static final Map<UUID, Long> LAST_TRIP = new ConcurrentHashMap<>();

    private Elevators() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ElevatorPayload.TYPE, (payload, context) -> travel(context.player(), payload.up()));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                LAST_TRIP.remove(handler.player.getUUID()));
    }

    /** Ascensor sobre el que está el jugador (el bloque bajo sus pies o el de debajo, si acaba de saltar), o {@code null}. */
    public static BlockPos under(ServerLevel level, double x, double y, double z) {
        BlockPos feet = BlockPos.containing(x, y + 0.01, z);
        for (int i = 1; i <= 2; i++) {
            BlockPos pos = feet.below(i);
            if (ElevatorBlock.is(level.getBlockState(pos)) && ElevatorRules.standingOn(y, pos.getY() + 1, TOLERANCE)) {
                return pos;
            }
        }
        return null;
    }

    static void travel(ServerPlayer player, boolean up) {
        com.chicoestudioso.caricraft.server.CaricraftServer mod = com.chicoestudioso.caricraft.server.CaricraftServer.get();
        if (mod == null || !mod.core().config().elevator.enabled || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long last = LAST_TRIP.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }
        BlockPos from = under(level, player.getX(), player.getY(), player.getZ());
        if (from == null) {
            return;
        }
        BlockState state = level.getBlockState(from);
        DyeColor color = state.getValue(ElevatorBlock.COLOR);
        int x = from.getX();
        int z = from.getZ();
        int targetY = ElevatorRules.target(from.getY(), up, mod.core().config().elevator.range, level.getMinBuildHeight(),
                level.getMaxBuildHeight() - 2,
                y -> ElevatorBlock.isElevator(level, new BlockPos(x, y, z), color),
                y -> ElevatorBlock.hasRoom(level, new BlockPos(x, y, z)));
        if (targetY == ElevatorRules.NONE) {
            return;
        }
        LAST_TRIP.put(player.getUUID(), now);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.4F, 1.6F);
        player.connection.teleport(player.getX(), targetY + 1, player.getZ(), player.getYRot(), player.getXRot());
        player.setDeltaMovement(player.getDeltaMovement().x, 0, player.getDeltaMovement().z);
        player.resetFallDistance();
        level.playSound(null, player.getX(), targetY + 1, player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.4F, 1.6F);
    }
}
