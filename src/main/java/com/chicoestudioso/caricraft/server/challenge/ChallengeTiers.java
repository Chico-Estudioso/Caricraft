package com.chicoestudioso.caricraft.server.challenge;

import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.UUID;

/**
 * Sube la categoría del Desafío Dúo la primera vez que alguien del dúo entra en el Nether o en el End, y lo
 * anuncia a todo el dúo: título en pantalla, recuadro en el chat, sonido y aviso del CariPhone.
 */
public final class ChallengeTiers {
    private ChallengeTiers() {
    }

    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            CaricraftServer mod = CaricraftServer.get();
            if (mod != null) {
                check(mod, player);
            }
        });
    }

    /** Comprueba la dimensión del jugador (al cambiar de mundo y al entrar en el servidor). */
    public static void check(CaricraftServer mod, ServerPlayer player) {
        ChallengeTier tier = ChallengeTier.ofDimension(player.level().dimension().location().toString());
        Party party = mod.core().partyOf(player.getUUID());
        if (tier == null || party == null) {
            return;
        }
        if (mod.core().challenge().reachTier(party, tier, player.getUUID(), player.getGameProfile().getName())) {
            announce(mod, party, tier, player.getGameProfile().getName());
            mod.markDirty();
            mod.sendPartySnapshots(player.getUUID());
        }
    }

    /** Pone una categoría exacta (comando de administración, también para bajarla). Anuncia solo si sube. */
    public static void set(CaricraftServer mod, Party party, ChallengeTier tier) {
        boolean up = tier.ordinal() > mod.core().challenge().tier(party).ordinal();
        mod.core().challenge().setTier(party, tier);
        if (up && tier != ChallengeTier.OVERWORLD) {
            announce(mod, party, tier, "");
        }
        mod.markDirty();
        mod.sendPartySnapshots(party.members().iterator().next());
    }

    private static void announce(CaricraftServer mod, Party party, ChallengeTier tier, String who) {
        ChatFormatting color = tier == ChallengeTier.END ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED;
        Component name = Component.translatable(tier.key()).withStyle(color, ChatFormatting.BOLD);
        Component border = Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(color);
        for (UUID member : party.members()) {
            ServerPlayer player = mod.server().getPlayerList().getPlayer(member);
            if (player == null) {
                continue;
            }
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            // Título corto (el nombre de la categoría): los títulos se ven muy grandes.
            player.connection.send(new ClientboundSetTitleTextPacket(name.copy()));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("caricraft.challenge.tier.title")
                    .withStyle(ChatFormatting.WHITE)));
            player.sendSystemMessage(border);
            player.sendSystemMessage(Component.literal("☠ ").withStyle(color)
                    .append(Component.translatable("caricraft.challenge.tier.reached", name).withStyle(ChatFormatting.WHITE)));
            player.sendSystemMessage(Component.translatable("caricraft.challenge.tier.desc." + tier.id()).withStyle(ChatFormatting.GRAY));
            player.sendSystemMessage(border);
            player.playNotifySound(tier == ChallengeTier.END ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.WITHER_SPAWN,
                    SoundSource.HOSTILE, 0.6f, 1.0f);
        }
        mod.notifyParty(party.members().iterator().next(), "caricraft.challenge.tier.toast", List.of(tier.key()));
    }
}
