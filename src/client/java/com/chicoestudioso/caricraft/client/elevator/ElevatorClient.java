package com.chicoestudioso.caricraft.client.elevator;

import com.chicoestudioso.caricraft.block.ElevatorBlock;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.elevator.ElevatorRules;
import com.chicoestudioso.caricraft.network.ElevatorPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/**
 * Cliente del ascensor: si el jugador salta (o mantiene el salto) o se agacha encima de un ascensor, se lo dice al
 * servidor, que es quien busca el destino y lo mueve. También el color de los ascensores (tinte del modelo).
 */
public final class ElevatorClient {
    /** Ticks entre dos avisos (mantener el salto sigue subiendo, piso a piso). */
    private static final int COOLDOWN_TICKS = 6;
    private static final double TOLERANCE = 1.4;

    private static int cooldown;
    private static boolean wasSneaking;

    private ElevatorClient() {
    }

    public static void register() {
        ColorProviderRegistry.BLOCK.register((state, level, pos, tintIndex) ->
                tintIndex == 0 ? 0xFF000000 | state.getValue(ElevatorBlock.COLOR).getTextureDiffuseColor() : -1, ModBlocks.ELEVATOR);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) ->
                tintIndex == 0 ? 0xFF000000 | ElevatorBlock.colorOf(stack).getTextureDiffuseColor() : -1, ModBlocks.ELEVATOR);
        ClientTickEvents.END_CLIENT_TICK.register(ElevatorClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            cooldown = 0;
            wasSneaking = false;
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        boolean sneaking = player.input.shiftKeyDown;
        if (cooldown == 0 && !player.isPassenger() && !player.isSpectator() && !player.getAbilities().flying) {
            if (player.input.jumping && onElevator(player)) {
                ClientPlayNetworking.send(new ElevatorPayload(true));
                cooldown = COOLDOWN_TICKS;
            } else if (sneaking && !wasSneaking && player.onGround() && onElevator(player)) {
                ClientPlayNetworking.send(new ElevatorPayload(false));
                cooldown = COOLDOWN_TICKS;
            }
        }
        wasSneaking = sneaking;
    }

    private static boolean onElevator(LocalPlayer player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.01, player.getZ());
        for (int i = 1; i <= 2; i++) {
            BlockPos pos = feet.below(i);
            if (ElevatorBlock.is(player.level().getBlockState(pos)) && ElevatorRules.standingOn(player.getY(), pos.getY() + 1, TOLERANCE)) {
                return true;
            }
        }
        return false;
    }
}
