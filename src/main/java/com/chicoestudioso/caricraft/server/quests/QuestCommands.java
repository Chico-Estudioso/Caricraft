package com.chicoestudioso.caricraft.server.quests;

import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestRewardService;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** {@code /caricraft misiones}: estado e instalación del libro de FTB Quests y cobro de sus Carins. */
public final class QuestCommands {
    private QuestCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("misiones").requires(src -> src.hasPermission(2))
                .executes(QuestCommands::status)
                .then(Commands.literal("estado").executes(QuestCommands::status))
                .then(Commands.literal("instalar").requires(src -> src.hasPermission(3)).executes(QuestCommands::install))
                // Lanza ya el aviso de misiones por recoger a todos los conectados (para probarlo).
                .then(Commands.literal("recordar").executes(QuestCommands::remindNow))
                // Lo usa el propio libro (recompensa de comando con permiso 2): abona los Carins una vez por dúo.
                .then(Commands.literal("premio")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("clave", StringArgumentType.string())
                                        .then(Commands.argument("carins", LongArgumentType.longArg(1, QuestRewardService.MAX_PER_QUEST))
                                                .executes(QuestCommands::reward)))));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        QuestBook book = QuestBookInstaller.book();
        Path dir = QuestBookInstaller.questsDir();
        QuestBookInstaller.Status status = QuestBookInstaller.status(dir, book);
        int quests = book.allQuests().size();
        say(ctx, "Libro de Caricraft v" + book.version() + ": " + book.chapters().size() + " capítulos, " + quests + " misiones.");
        say(ctx, "FTB Quests: " + (QuestBookInstaller.ftbQuestsLoaded() ? "instalado" : "NO instalado")
                + " · Cobblemon Quests: " + (QuestBookInstaller.cobblemonQuestsLoaded() ? "instalado" : "NO instalado"));
        say(ctx, "Estado en config/ftbquests/quests: " + switch (status) {
            case NOT_INSTALLED -> "sin libro (usa /caricraft misiones instalar)";
            case CURRENT -> "instalado y al día";
            case OUTDATED -> "versión anterior sin tocar (se actualiza al reiniciar o con /caricraft misiones instalar)";
            case MODIFIED -> "editado; no se actualiza solo (instalar hace copia de seguridad y lo sustituye)";
            case FOREIGN -> "hay otro libro (instalar hace copia de seguridad y lo sustituye)";
        });
        return 1;
    }

    private static int remindNow(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        int total = 0;
        for (ServerPlayer player : ctx.getSource().getServer().getPlayerList().getPlayers()) {
            int count = QuestReminder.remind(mod, player, true);
            say(ctx, player.getGameProfile().getName() + ": " + (count < 0 ? "no se puede leer FTB Quests" : count + " por recoger"));
            total += Math.max(0, count);
        }
        return total;
    }

    private static int install(CommandContext<CommandSourceStack> ctx) {
        if (!QuestBookInstaller.requirementsMet()) {
            ctx.getSource().sendFailure(Component.literal("[Misiones] Faltan mods: el libro necesita FTB Quests y Cobblemon Quests Reloaded."));
            return 0;
        }
        try {
            QuestBook book = QuestBookInstaller.book();
            Path backup = QuestBookInstaller.install(QuestBookInstaller.questsDir(), book);
            ctx.getSource().sendSuccess(() -> Component.literal("[Misiones] Libro v" + book.version() + " instalado"
                    + (backup == null ? "." : "; el anterior está en config/ftbquests/" + backup.getFileName() + ".")), true);
            // Recarga FTB Quests para que lo lean el servidor y los jugadores conectados.
            var server = ctx.getSource().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "ftbquests reload");
            return 1;
        } catch (IOException | RuntimeException e) {
            ctx.getSource().sendFailure(Component.literal("[Misiones] No se pudo instalar: " + e.getMessage()));
            return 0;
        }
    }

    private static int reward(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        String key = StringArgumentType.getString(ctx, "clave");
        long amount = LongArgumentType.getLong(ctx, "carins");
        CaricraftCore core = mod.core();
        core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        Party party = core.partyOf(player.getUUID());
        QuestRewardService.Claim claim = core.questRewards().claim(party, key, amount);
        switch (claim.outcome()) {
            case PAID -> {
                mod.markDirty();
                mod.sendPartySnapshots(player.getUUID());
                mod.notifyParty(player.getUUID(), "caricraft.quests.reward", List.of(String.valueOf(claim.amount()), player.getGameProfile().getName()));
                QuestStatsMirror.sync(player, mod);
            }
            case ALREADY_CLAIMED -> mod.notify(player, false, "caricraft.quests.reward_claimed", List.of());
            case INVALID -> {
                ctx.getSource().sendFailure(Component.literal("[Misiones] Premio no válido: " + key));
                return 0;
            }
        }
        return 1;
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String line) {
        ctx.getSource().sendSuccess(() -> Component.literal("[Misiones] " + line), false);
    }
}
