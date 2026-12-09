package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.server.apricorn.ApricornPicking;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.farming.ApricornHarvestEvent;
import com.cobblemon.mod.common.block.ApricornBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.BlockState;

/** Recogebonguris: lanza el evento de Cobblemon de bonguri recogido (como al cogerlo a mano) y usa su sonido. */
final class CobblemonApricorns implements ApricornPicking.Hook {
    @Override
    public void harvested(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState before) {
        if (before.getBlock() instanceof ApricornBlock block) {
            CobblemonEvents.APRICORN_HARVESTED.emit(new ApricornHarvestEvent(player, block.getApricorn(), level, pos));
        }
    }

    @Override
    public SoundEvent sound() {
        return CobblemonSounds.APRICORN_HARVEST;
    }
}
