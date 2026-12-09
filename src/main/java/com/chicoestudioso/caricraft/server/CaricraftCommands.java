package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.challenge.ChallengeManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Comandos:
 * <ul>
 *   <li>{@code /carins}: saldo propio.</li>
 *   <li>{@code /carins give|take|set <jugadores> <cantidad>}: administración (nivel 2).</li>
 *   <li>{@code /caricraft duo invite|accept|decline <jugador>}, {@code /caricraft duo leave}.</li>
 *   <li>{@code /caricraft info <jugador>} y {@code /caricraft reload} (nivel 2).</li>
 *   <li>{@code /tpduo [ir|traer|aceptar|rechazar|campamento]} y {@code /caricraft viaje ...}: viajes de CariCamp.</li>
 *   <li>{@code /caricraft desafio [estado]}; {@code preparar} (nivel 3), {@code iniciar|terminar|cofre|nivel <n>} (nivel 2).</li>
 * </ul>
 */
public final class CaricraftCommands {
    private CaricraftCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("carins")
                .executes(CaricraftCommands::balance)
                .then(Commands.literal("give").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, EconomyService.MAX_BALANCE))
                                        .executes(ctx -> adjust(ctx, Mode.GIVE)))))
                .then(Commands.literal("take").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, EconomyService.MAX_BALANCE))
                                        .executes(ctx -> adjust(ctx, Mode.TAKE)))))
                .then(Commands.literal("set").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", LongArgumentType.longArg(0, EconomyService.MAX_BALANCE))
                                        .executes(ctx -> adjust(ctx, Mode.SET))))));

        // Viajes estilo /tpa con el compañero (requiere TP Dúo; el campamento, CariCamp).
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> travel = Commands.literal("tpduo")
                .executes(ctx -> travel(ctx, "ir"))
                .then(Commands.literal("ir").executes(ctx -> travel(ctx, "ir")))
                .then(Commands.literal("traer").executes(ctx -> travel(ctx, "traer")))
                .then(Commands.literal("aceptar").executes(ctx -> travel(ctx, "aceptar")))
                .then(Commands.literal("rechazar").executes(ctx -> travel(ctx, "rechazar")))
                .then(Commands.literal("campamento").executes(ctx -> travel(ctx, "campamento")));
        dispatcher.register(travel);

        // Familia al estilo /marry: pedir matrimonio, aceptar o rechazar, divorcio y bebé con la pareja jugador.
        dispatcher.register(Commands.literal("marry")
                .then(Commands.argument("jugador", net.minecraft.commands.arguments.EntityArgument.player())
                        .executes(ctx -> marry(ctx, "propose")))
                .then(Commands.literal("aceptar").executes(ctx -> marry(ctx, "accept")))
                .then(Commands.literal("accept").executes(ctx -> marry(ctx, "accept")))
                .then(Commands.literal("rechazar").executes(ctx -> marry(ctx, "decline")))
                .then(Commands.literal("deny").executes(ctx -> marry(ctx, "decline")))
                .then(Commands.literal("divorcio").executes(ctx -> marry(ctx, "divorce")))
                .then(Commands.literal("divorce").executes(ctx -> marry(ctx, "divorce")))
                .then(Commands.literal("bebe").executes(ctx -> marry(ctx, "baby")))
                .then(Commands.literal("baby").executes(ctx -> marry(ctx, "baby"))));

        dispatcher.register(Commands.literal("caricraft")
                .then(Commands.literal("viaje")
                        .then(Commands.literal("ir").executes(ctx -> travel(ctx, "ir")))
                        .then(Commands.literal("traer").executes(ctx -> travel(ctx, "traer")))
                        .then(Commands.literal("aceptar").executes(ctx -> travel(ctx, "aceptar")))
                        .then(Commands.literal("rechazar").executes(ctx -> travel(ctx, "rechazar")))
                        .then(Commands.literal("campamento").executes(ctx -> travel(ctx, "campamento"))))
                .then(Commands.literal("consejo").executes(CaricraftCommands::tip))
                .then(Commands.literal("cobbleverse").requires(src -> src.hasPermission(4))
                        .then(Commands.literal("prueba").executes(CaricraftCommands::cobbleverseDiagnostics))
                        .then(Commands.literal("expediciones").executes(CaricraftCommands::finishExpeditions))
                        .then(Commands.literal("variocolor").executes(ctx -> shinyTest(ctx, "cobblemon:gible"))
                                .then(Commands.argument("especie", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> shinyTest(ctx, com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "especie")))))
                        .then(Commands.literal("cap").executes(CaricraftCommands::levelCap))
                        .then(Commands.literal("herir").executes(CaricraftCommands::hurtParty))
                        .then(Commands.literal("captura")
                                .then(Commands.argument("especie", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> fakeCapture(ctx, false))
                                        .then(Commands.literal("variocolor").executes(ctx -> fakeCapture(ctx, true))))))
                .then(Commands.literal("reload").requires(src -> src.hasPermission(2))
                        .executes(CaricraftCommands::reload))
                // Copias de seguridad del guardado de Caricraft (docs/BACKUPS.md).
                .then(Commands.literal("copia").requires(src -> src.hasPermission(3))
                        .executes(CaricraftCommands::backupNow)
                        .then(Commands.literal("lista").executes(CaricraftCommands::backupList)))
                // Papelera: estado y moneda con la que se paga la basura.
                .then(Commands.literal("papelera").requires(src -> src.hasPermission(2))
                        .executes(CaricraftCommands::trashStatus)
                        .then(Commands.literal("moneda")
                                .then(Commands.literal("carins").executes(ctx -> trashCurrency(ctx, "carins")))
                                .then(Commands.literal("cobbledollars").executes(ctx -> trashCurrency(ctx, "cobbledollars")))
                                .then(Commands.literal("ninguna").executes(ctx -> trashCurrency(ctx, "none")))))
                .then(Commands.literal("compania").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("corazones")
                                .then(Commands.argument("valor", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-50, 100))
                                        .executes(ctx -> {
                                            int n = com.chicoestudioso.caricraft.server.company.CompanyManager.adminHearts(CaricraftServer.get(),
                                                    ctx.getSource().getPlayerOrException(),
                                                    com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "valor"));
                                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] Corazones cambiados a " + n + " compañeros."), true);
                                            return n;
                                        })))
                        .then(Commands.literal("crecer").executes(ctx -> {
                            int n = com.chicoestudioso.caricraft.server.company.CompanyManager.adminGrow(CaricraftServer.get(),
                                    ctx.getSource().getPlayerOrException());
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] Bebés listos; " + n + " niños se han hecho mayores."), true);
                            return 1;
                        }))
                        .then(Commands.literal("fuera")
                                .then(Commands.argument("minutos", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 24 * 60))
                                        .executes(ctx -> {
                                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                                            int minutes = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "minutos");
                                            int n = com.chicoestudioso.caricraft.server.company.VillageWork.simulate(CaricraftServer.get(), party, minutes);
                                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] " + n + " trabajadores han producido "
                                                    + minutes + " min fuera de carga (se reparte al cerrar el día)."), true);
                                            return n;
                                        })))
                        .then(Commands.literal("cerrar_dia").executes(ctx -> {
                            var payday = com.chicoestudioso.caricraft.server.company.CompanyManager.adminPayday(CaricraftServer.get(),
                                    ctx.getSource().getPlayerOrException());
                            ctx.getSource().sendSuccess(() -> Component.literal(payday == null ? "[Compañía] Sin dúo."
                                    : "[Compañía] Día cerrado: sueldos " + payday.wages() + ", impuestos " + payday.taxes() + ", ventas "
                                    + payday.sales() + ", devuelto " + payday.repaid()), true);
                            return 1;
                        }))
                        .then(Commands.literal("asedio").executes(ctx -> {
                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                            party.company().town().defense.raidNext = true;
                            CaricraftServer.get().markDirty();
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] La próxima noche de desafío será un asedio."), true);
                            return 1;
                        }))
                        .then(Commands.literal("contratar").executes(ctx -> {
                            var result = com.chicoestudioso.caricraft.server.company.CompanyManager.hireNow(CaricraftServer.get(),
                                    ctx.getSource().getPlayerOrException());
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] Contratar: " + result.key()), true);
                            return result.success() ? 1 : 0;
                        }))
                        .then(Commands.literal("llegar").executes(ctx -> {
                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                            int n = 0;
                            for (var c : party.company().candidates()) {
                                if (c.state() == com.chicoestudioso.caricraft.core.company.Candidate.State.COMING) {
                                    c.restore(c.interest(), c.state(), 0, Long.MIN_VALUE, 0, c.hints(), new java.util.HashSet<>(c.told()),
                                            c.greetDay(), c.remindDay());
                                    n++;
                                }
                            }
                            int arriving = n;
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] Llegan ya " + arriving + " vecinos convencidos."), true);
                            return 1;
                        }))
                        .then(Commands.literal("convencer").executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                            for (var c : party.company().candidates()) {
                                if (c.state() == com.chicoestudioso.caricraft.core.company.Candidate.State.LOOKING) {
                                    c.restore(com.chicoestudioso.caricraft.core.company.Candidate.CONVINCED,
                                            com.chicoestudioso.caricraft.core.company.Candidate.State.COMING,
                                            com.chicoestudioso.caricraft.core.company.RecruitService.nextNightfall(server.overworld().getGameTime(),
                                                    server.overworld().getDayTime()), c.talkDay(), c.talkCount(), c.hints(), new java.util.HashSet<>(c.told()),
                                            c.greetDay(), c.remindDay());
                                    CaricraftServer.get().markDirty();
                                    ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] " + c.name() + " viene esta noche."), true);
                                    return 1;
                                }
                            }
                            return 0;
                        }))
                        .then(Commands.literal("comprador").executes(ctx -> {
                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                            party.company().town().market.buyerVisitDay = CaricraftServer.get().core().day();
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] El comprador de mercancías viene hoy."), true);
                            return 1;
                        }))
                        .then(Commands.literal("mercado_negro").executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            var party = CaricraftServer.get().core().partyOf(player.getUUID());
                            com.chicoestudioso.caricraft.server.company.VillageCommerce.openBlackMarket(CaricraftServer.get(), party, false);
                            ctx.getSource().sendSuccess(() -> Component.literal("[Compañía] Mercado negro abierto."), true);
                            return 1;
                        })))
                .then(Commands.literal("desafio")
                        .executes(CaricraftCommands::challengeStatus)
                        .then(Commands.literal("estado").executes(CaricraftCommands::challengeStatus))
                        // Valorar la última noche (los botones del chat al amanecer usan esto).
                        .then(Commands.literal("valorar")
                                .then(Commands.literal("muy_facil").executes(ctx -> rateNight(ctx, "muy_facil")))
                                .then(Commands.literal("facil").executes(ctx -> rateNight(ctx, "facil")))
                                .then(Commands.literal("normal").executes(ctx -> rateNight(ctx, "normal")))
                                .then(Commands.literal("dificil").executes(ctx -> rateNight(ctx, "dificil")))
                                .then(Commands.literal("muy_dificil").executes(ctx -> rateNight(ctx, "muy_dificil"))))
                        .then(Commands.literal("preparar").requires(src -> src.hasPermission(3))
                                .executes(CaricraftCommands::challengePrepare))
                        .then(Commands.literal("iniciar").requires(src -> src.hasPermission(2))
                                .executes(CaricraftCommands::challengeStart))
                        .then(Commands.literal("terminar").requires(src -> src.hasPermission(2))
                                .executes(CaricraftCommands::challengeStop))
                        .then(Commands.literal("jefe").requires(src -> src.hasPermission(2))
                                .executes(CaricraftCommands::challengeBoss))
                        .then(Commands.literal("pokemon").requires(src -> src.hasPermission(2))
                                .executes(CaricraftCommands::challengePokemon))
                        .then(Commands.literal("cofre").requires(src -> src.hasPermission(2))
                                .executes(ctx -> challengeChest(ctx, null))
                                .then(Commands.literal("emboscada").executes(ctx -> challengeChest(ctx,
                                        com.chicoestudioso.caricraft.server.challenge.ChallengeChests.Kind.AMBUSH)))
                                .then(Commands.literal("guardian").executes(ctx -> challengeChest(ctx,
                                        com.chicoestudioso.caricraft.server.challenge.ChallengeChests.Kind.GUARDIAN))))
                        .then(Commands.literal("nivel").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("nivel", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100))
                                        .executes(CaricraftCommands::challengeLevel)))
                        // Categoría del desafío (para probar o corregir): superficie, infierno o fin.
                        .then(Commands.literal("categoria").requires(src -> src.hasPermission(2))
                                .then(Commands.literal("superficie").executes(ctx -> challengeTier(ctx,
                                        com.chicoestudioso.caricraft.core.challenge.ChallengeTier.OVERWORLD)))
                                .then(Commands.literal("infierno").executes(ctx -> challengeTier(ctx,
                                        com.chicoestudioso.caricraft.core.challenge.ChallengeTier.NETHER)))
                                .then(Commands.literal("fin").executes(ctx -> challengeTier(ctx,
                                        com.chicoestudioso.caricraft.core.challenge.ChallengeTier.END))))
                        // Días de gracia ya pasados (0 = empieza ahora la gracia).
                        .then(Commands.literal("gracia").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("dias", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 1000))
                                        .executes(CaricraftCommands::challengeGrace)))
                        .then(Commands.literal("pases").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("pases", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 10))
                                        .executes(ctx -> {
                                            var party = CaricraftServer.get().core().partyOf(ctx.getSource().getPlayerOrException().getUUID());
                                            int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "pases");
                                            party.challenge().restorePasses(n, party.challenge().passProgress(), party.challenge().skipped());
                                            CaricraftServer.get().markDirty();
                                            ctx.getSource().sendSuccess(() -> Component.literal("[Desafío] Pases para saltar noche: " + n), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("liga").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("recargar").executes(ctx -> {
                            var report = com.chicoestudioso.caricraft.server.cobbleverse.LeagueManager.reload(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal("[Mini Liga] " + report.loaded() + " entrenadores cargados de "
                                    + report.source() + (report.problems().isEmpty() ? "." : ". Avisos: " + report.problems().size())), true);
                            report.problems().stream().limit(20).forEach(p -> ctx.getSource().sendSystemMessage(
                                    Component.literal(" • " + p).withStyle(net.minecraft.ChatFormatting.YELLOW)));
                            if (report.problems().size() > 20) {
                                ctx.getSource().sendSystemMessage(Component.literal(" … y " + (report.problems().size() - 20)
                                        + " más en el registro del servidor (logs/latest.log)."));
                                report.problems().forEach(p -> com.chicoestudioso.caricraft.CaricraftMod.LOGGER.warn("Mini Liga: {}", p));
                            }
                            return report.loaded();
                        }))
                        .then(Commands.literal("categoria")
                                .then(Commands.argument("categoria", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(ctx -> {
                                            var player = ctx.getSource().getPlayerOrException();
                                            var profile = CaricraftServer.get().core().state().profiles().get(player.getUUID());
                                            var tier = com.chicoestudioso.caricraft.core.cobbleverse.LeagueService.Tier.byId(
                                                    com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "categoria"));
                                            profile.setLeagueTier(tier.id());
                                            CaricraftServer.get().markDirty();
                                            ctx.getSource().sendSuccess(() -> Component.literal("[Mini Liga] Categoría: " + tier.id()), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("semana").executes(ctx -> {
                            // Pruebas: la semana actual pasa a ser la anterior y se cierra ya.
                            var core = CaricraftServer.get().core();
                            long week = core.week();
                            for (var p : core.state().profiles().values()) {
                                if (p.leagueWeek() == week) {
                                    p.setLeagueWeek(week - 1);
                                }
                            }
                            com.chicoestudioso.caricraft.server.cobbleverse.LeagueManager.closeWeeksNow(CaricraftServer.get());
                            ctx.getSource().sendSuccess(() -> Component.literal("[Mini Liga] Semana cerrada."), true);
                            return 1;
                        })))
                .then(Commands.literal("panel").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("pity")
                                .then(Commands.argument("tiradas", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 79))
                                        .executes(ctx -> {
                                            var player = ctx.getSource().getPlayerOrException();
                                            var core = CaricraftServer.get().core();
                                            var profile = core.state().profiles().get(player.getUUID());
                                            var banner = com.chicoestudioso.caricraft.core.cobbleverse.BannerService.current(core.cobbleverse().day());
                                            int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tiradas");
                                            profile.bannerPity().put(banner.id(), n);
                                            CaricraftServer.get().markDirty();
                                            ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] Panel " + banner.id() + ": " + n
                                                    + " tiradas sin el destacado."), true);
                                            return 1;
                                        }))))
                .then(com.chicoestudioso.caricraft.server.quests.QuestCommands.node())
                .then(Commands.literal("limpieza").requires(src -> src.hasPermission(2))
                        .executes(CaricraftCommands::cleanerStatus)
                        .then(Commands.literal("ahora").executes(CaricraftCommands::cleanerNow)))
                .then(Commands.literal("rutina").requires(src -> src.hasPermission(2))
                        .executes(CaricraftCommands::routineStatus)
                        .then(Commands.literal("evento")
                                .then(Commands.argument("cantidad", LongArgumentType.longArg(1, 1_000_000))
                                        .executes(CaricraftCommands::routineEvent)))
                        .then(Commands.literal("racha")
                                .then(Commands.argument("dias", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 3650))
                                        .executes(CaricraftCommands::routineStreak))))
                .then(Commands.literal("info").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(CaricraftCommands::info)))
                .then(Commands.literal("duo")
                        .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> duo(ctx, DuoAction.INVITE))))
                        .then(Commands.literal("accept").then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> duo(ctx, DuoAction.ACCEPT))))
                        .then(Commands.literal("decline").then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> duo(ctx, DuoAction.DECLINE))))
                        .then(Commands.literal("leave").executes(ctx -> duo(ctx, DuoAction.LEAVE)))));
    }

    private enum Mode { GIVE, TAKE, SET }

    private enum DuoAction { INVITE, ACCEPT, DECLINE, LEAVE }

    private static CaricraftServer mod(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.not_ready"));
        }
        return mod;
    }

    private static int balance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        long balance = mod.core().partyOf(player.getUUID()).wallet().balance();
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.balance", balance)
                .withStyle(ChatFormatting.GOLD), false);
        return (int) Math.min(Integer.MAX_VALUE, balance);
    }

    private static int adjust(CommandContext<CommandSourceStack> ctx, Mode mode) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        long amount = LongArgumentType.getLong(ctx, "amount");
        CaricraftCore core = mod.core();
        String admin = ctx.getSource().getTextName();
        int done = 0;
        for (ServerPlayer target : targets) {
            core.onPlayerJoin(target.getUUID(), target.getGameProfile().getName());
            Party party = core.partyOf(target.getUUID());
            EconomyService.Result result = switch (mode) {
                case GIVE -> core.economy().credit(party.wallet(), amount, "admin_give", admin, null);
                case TAKE -> core.economy().debit(party.wallet(), Math.min(amount, party.wallet().balance()), "admin_take", admin);
                case SET -> core.economy().set(party.wallet(), amount, "admin_set", admin);
            };
            if (result == EconomyService.Result.OK || (mode == Mode.TAKE && party.wallet().balance() == 0)) {
                done++;
                long balance = party.wallet().balance();
                ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.adjusted",
                        target.getDisplayName(), balance), true);
                mod.sendPartySnapshots(target.getUUID());
            } else {
                ctx.getSource().sendFailure(Component.translatable("caricraft.command.adjust_failed",
                        target.getDisplayName(), result.name()));
            }
        }
        mod.markDirty();
        return done;
    }

    /** Comprueba la integración con Cobblemon y CobbleDollars con un jugador ficticio. */
    private static int cobbleverseDiagnostics(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        java.util.List<String> lines = com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseDiagnostics.run(mod);
        lines.forEach(line -> ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] " + line), false));
        return lines.stream().anyMatch(line -> line.startsWith("FALLO")) ? 0 : 1;
    }

    /** Administración/QA: las expediciones en marcha terminan ya. */
    private static int finishExpeditions(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        int n = com.chicoestudioso.caricraft.server.cobbleverse.ExpeditionManager.finishAll(mod.server());
        ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] Expediciones terminadas: " + n), true);
        return n;
    }

    /** Administración/QA: aparece un variocolor salvaje a unos 40 bloques y salta el aviso con brújula. */
    private static int shinyTest(CommandContext<CommandSourceStack> ctx, String species)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CaricraftServer mod = CaricraftServer.get();
        var backend = com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat.backend();
        if (mod == null || backend == null) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] Cobblemon no está instalado."));
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = species.contains(":") ? species : "cobblemon:" + species;
        if (!backend.speciesExists(id)) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] Especie desconocida: " + id));
            return 0;
        }
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        int x = net.minecraft.util.Mth.floor(player.getX() + Math.cos(angle) * 40);
        int z = net.minecraft.util.Mth.floor(player.getZ() + Math.sin(angle) * 40);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        net.minecraft.world.entity.Entity entity = backend.spawnWild(level, id, 20, true, x + 0.5, y, z + 0.5);
        if (entity == null) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] No se pudo crear el Pokémon."));
            return 0;
        }
        com.chicoestudioso.caricraft.server.cobbleverse.ShinyAlerts.onShinySpawn(mod, level, entity, id, 20);
        ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] Variocolor de prueba en " + x + " " + y + " " + z), true);
        return 1;
    }

    /** Administración/QA: level cap de RCT del jugador. */
    private static int levelCap(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        com.chicoestudioso.caricraft.integration.rct.RctBridge.forget(player.getUUID());
        var cap = com.chicoestudioso.caricraft.integration.rct.RctBridge.levelCap(player);
        String text = !com.chicoestudioso.caricraft.integration.rct.RctBridge.available() ? "RCT no está instalado"
                : cap.isPresent() ? "level cap " + cap.getAsInt() : "sin level cap";
        String line = player.getGameProfile().getName() + ": " + text + " · apariciones: "
                + com.chicoestudioso.caricraft.server.cobbleverse.LevelCapStats.summary();
        com.chicoestudioso.caricraft.CaricraftMod.LOGGER.info("[CobbleCari] {}", line);
        ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] " + line), false);
        return cap.orElse(0);
    }

    /** Administración/QA: deja al equipo a media vida (para probar el Centro Pokémon de bolsillo). */
    private static int hurtParty(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var backend = com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat.backend();
        if (backend == null) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] Cobblemon no está instalado."));
            return 0;
        }
        backend.hurtParty(ctx.getSource().getPlayerOrException());
        ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] Equipo a media vida."), false);
        return 1;
    }

    /**
     * Administración/QA: como si el jugador capturase un Pokémon salvaje de esa especie (se le da y cuenta para la
     * caza del día y la Pokédex del dúo).
     */
    private static int fakeCapture(CommandContext<CommandSourceStack> ctx, boolean shiny)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CaricraftServer mod = CaricraftServer.get();
        var backend = com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat.backend();
        if (mod == null || backend == null) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] Cobblemon no está instalado."));
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String species = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "especie");
        String id = species.contains(":") ? species : "cobblemon:" + species;
        if (!backend.speciesExists(id)) {
            ctx.getSource().sendFailure(Component.literal("[CobbleCari] Especie desconocida: " + id));
            return 0;
        }
        Object pokemon = backend.create(id, 15, shiny, 0, java.util.List.of());
        var info = backend.captureInfo(pokemon);
        backend.restore(player, pokemon);
        com.chicoestudioso.caricraft.server.cobbleverse.DuoPokemonManager.onCapture(mod, player, info);
        ctx.getSource().sendSuccess(() -> Component.literal("[CobbleCari] Captura simulada: " + info), false);
        return 1;
    }

    /** Cuánto falta para la próxima limpieza del suelo. */
    private static int cleanerStatus(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        long left = com.chicoestudioso.caricraft.server.cleaner.ItemCleaner.secondsLeft(mod);
        if (left < 0) {
            ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.cleaner_off"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.cleaner_status", left / 60, left % 60,
                mod.core().config().cleaner.intervalMinutes), false);
        return (int) left;
    }

    /** Limpia el suelo ya. */
    private static int cleanerNow(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        var result = com.chicoestudioso.caricraft.server.cleaner.ItemCleaner.cleanNow(mod);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.cleaner_done", result.items(), result.orbs(),
                result.arrows(), result.kept()), true);
        return result.total();
    }

    /** Racha, evento de la semana y medallas del grupo del jugador. */
    private static int routineStatus(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        var routine = party.routine();
        var event = core.weekly().eventOf(core.week());
        String line = "racha " + core.streak().current(routine, core.day()) + " (récord " + routine.streakBest() + ")"
                + " · evento " + (event == null ? "-" : event.id() + " " + core.weekly().progress(party, core.week()) + "/" + event.goal())
                + " · medallas " + routine.medals() + " · jefes " + party.challenge().bosses().size();
        com.chicoestudioso.caricraft.CaricraftMod.LOGGER.info("[Rutina] {}: {}", player.getGameProfile().getName(), line);
        ctx.getSource().sendSuccess(() -> Component.literal("[Rutina] " + line), false);
        return 1;
    }

    /** Administración/QA: suma progreso a la meta del evento de esta semana (a la estadística que mide). */
    private static int routineEvent(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        var event = core.weekly().eventOf(core.week());
        if (event == null) {
            ctx.getSource().sendFailure(Component.literal("[Rutina] Los eventos semanales están desactivados."));
            return 0;
        }
        Party party = core.partyOf(player.getUUID());
        core.weekly().progress(party, core.week()); // fija la estadística de partida si es la primera vez esta semana
        long amount = LongArgumentType.getLong(ctx, "cantidad");
        party.incrementStat(event.stat(), amount);
        mod.markDirty();
        ctx.getSource().sendSuccess(() -> Component.literal("[Rutina] +" + amount + " a " + event.stat()), true);
        return 1;
    }

    /** Administración/QA: fija la racha del grupo (como si el último día cumplido fuera ayer). */
    private static int routineStreak(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        int days = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "dias");
        var r = party.routine();
        r.restoreStreak(days > 0 ? core.day() - 1 : -1, days, Math.max(r.streakBest(), days), r.shieldWeek(), r.duoPaidDay(),
                new java.util.LinkedHashMap<>(r.activeDay()));
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal("[Rutina] Racha: " + days + " días"), true);
        return 1;
    }

    /** Administración/QA: saca ya el jefe del desafío (con el desafío en marcha). */
    /** {@code /caricraft desafio pokemon}: saca al primer Pokémon del equipo para probar el combate del desafío. */
    private static int challengePokemon(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String name = com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat.sendOutFirst(ctx.getSource().getPlayerOrException());
        if (name.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.pokemon_none"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.pokemon_out", name), false);
        return 1;
    }

    private static int challengeBoss(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        String result = com.chicoestudioso.caricraft.server.challenge.ChallengeBosses.spawnNow(mod, ctx.getSource().getPlayerOrException());
        if (!"ok".equals(result)) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.boss_" + result));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.boss_ok"), true);
        return 1;
    }

    /** Muestra un consejo del CariPhone ahora mismo (aunque estén desactivados). */
    private static int tip(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        return com.chicoestudioso.caricraft.server.tips.TipManager.send(mod, ctx.getSource().getPlayerOrException(), true) ? 1 : 0;
    }

    private static int trashStatus(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        var trash = mod.core().trash();
        var currency = Component.translatable(com.chicoestudioso.caricraft.server.trash.TrashManager.currencyKey(trash.currency()));
        ServerPlayer player = ctx.getSource().getPlayer();
        Party party = player == null ? null : mod.core().partyOf(player.getUUID());
        long remaining = party == null ? -1 : trash.remainingThisPeriod(party);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.trash.status",
                Component.translatable(trash.enabled() ? "options.on" : "options.off"), currency,
                remaining < 0 ? "—" : String.valueOf(remaining), String.valueOf(trash.periodCap())), false);
        return 1;
    }

    private static int trashCurrency(CommandContext<CommandSourceStack> ctx, String currency) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        mod.core().config().trash.currency = currency;
        mod.core().config().save(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        var name = Component.translatable(com.chicoestudioso.caricraft.server.trash.TrashManager.currencyKey(mod.core().trash().currency()));
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.trash.currency_set", name), true);
        mod.server().getPlayerList().getPlayers().forEach(mod::sendSnapshot);
        return 1;
    }

    private static int rateNight(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> ctx, String rating)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        com.chicoestudioso.caricraft.core.ActionResult result = com.chicoestudioso.caricraft.server.challenge.ChallengeManager.rate(mod, player, rating);
        if (!result.success()) {
            mod.notify(player, false, result.key(), result.args());
        }
        return result.success() ? 1 : 0;
    }

    private static int backupNow(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> ctx) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        String name = SaveBackups.backup(ctx.getSource().getServer(), mod, false);
        if (name == null) {
            ctx.getSource().sendFailure(Component.literal("[Caricraft] No se pudo hacer la copia; mira el log del servidor."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("[Caricraft] Copia de seguridad en " + SaveBackups.FOLDER + "/" + name
                + " (se conservan " + mod.core().config().backups.keep + ")."), true);
        return 1;
    }

    private static int backupList(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> ctx) {
        java.util.List<String> names = SaveBackups.list(ctx.getSource().getServer());
        if (names.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("[Caricraft] Aún no hay copias de seguridad."), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("[Caricraft] " + names.size() + " copias en " + SaveBackups.FOLDER
                + " (la más reciente primero): " + String.join(", ", names.subList(0, Math.min(10, names.size())))
                + (names.size() > 10 ? "…" : "")), false);
        return names.size();
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        mod.reload();
        ChallengeManager.onServerStarted(mod);
        int missions = mod.core().missions().catalog().size();
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.reloaded", missions), true);
        mod.server().getPlayerList().getPlayers().forEach(mod::sendSnapshot);
        return 1;
    }

    private static int challengeStatus(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        Party party = core.partyOf(player.getUUID());
        long day = ChallengeManager.day(mod.server());
        var state = party.challenge();
        Component status;
        if (!core.config().challenge.enabled) {
            status = Component.translatable("caricraft.command.challenge.disabled");
        } else if (state.active()) {
            status = Component.translatable("caricraft.command.challenge.active", state.nightKills());
        } else {
            status = Component.translatable("caricraft.command.challenge.next", core.challenge().nightsUntilForced(party, day));
        }
        ctx.getSource().sendSuccess(() -> status.copy().withStyle(ChatFormatting.DARK_RED), false);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.level",
                core.challenge().level(party), state.nightsCompleted(), state.totalKills()), false);
        if (!ChallengeManager.blockedByModpack().isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.challenge.blocked",
                    String.join(", ", ChallengeManager.blockedByModpack())));
        }
        return 1;
    }

    private static int challengePrepare(CommandContext<CommandSourceStack> ctx) {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        try {
            int removed = ChallengeManager.prepareMobsBeGone(mod.core().config().challenge);
            if (removed < 0) {
                ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.no_mobsbegone"), false);
            } else {
                ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.prepared", removed)
                        .withStyle(ChatFormatting.GREEN), true);
            }
            return Math.max(0, removed);
        } catch (java.io.IOException | RuntimeException e) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.challenge.prepare_failed", e.getMessage()));
            return 0;
        }
    }

    private static int challengeStart(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        ActionResult result = core.challenge().bringForward(core.partyOf(player.getUUID()),
                ChallengeManager.day(mod.server()), ChallengeManager.night(mod.server()));
        Component message = Component.translatable(result.key(), result.args().toArray());
        if (result.success()) {
            ctx.getSource().sendSuccess(() -> message, true);
        } else {
            ctx.getSource().sendFailure(message);
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return result.success() ? 1 : 0;
    }

    private static int travel(CommandContext<CommandSourceStack> ctx, String what) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        ActionResult result = switch (what) {
            case "traer" -> com.chicoestudioso.caricraft.server.camp.TravelManager.request(mod, player,
                    com.chicoestudioso.caricraft.core.camp.TravelRequest.Kind.BRING);
            case "aceptar" -> com.chicoestudioso.caricraft.server.camp.TravelManager.accept(mod, player);
            case "rechazar" -> com.chicoestudioso.caricraft.server.camp.TravelManager.decline(mod, player);
            case "campamento" -> com.chicoestudioso.caricraft.server.camp.TravelManager.travelToCamp(mod, player);
            default -> com.chicoestudioso.caricraft.server.camp.TravelManager.request(mod, player,
                    com.chicoestudioso.caricraft.core.camp.TravelRequest.Kind.GO);
        };
        Component message = Component.translatable(result.key(), result.args().toArray());
        if (result.success()) {
            ctx.getSource().sendSuccess(() -> message, false);
        } else {
            ctx.getSource().sendFailure(message);
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return result.success() ? 1 : 0;
    }

    private static int challengeLevel(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        Party party = core.partyOf(player.getUUID());
        int wanted = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "nivel");
        party.challenge().restoreXp(core.challenge().xpForLevel(wanted), false);
        int level = core.challenge().level(party);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.level_set", level), true);
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return level;
    }

    private static int challengeTier(CommandContext<CommandSourceStack> ctx,
                                     com.chicoestudioso.caricraft.core.challenge.ChallengeTier tier) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        Party party = mod.core().partyOf(player.getUUID());
        com.chicoestudioso.caricraft.server.challenge.ChallengeTiers.set(mod, party, tier);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.tier_set",
                Component.translatable(tier.key())), true);
        return tier.ordinal() + 1;
    }

    private static int challengeGrace(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        Party party = mod.core().partyOf(player.getUUID());
        int elapsed = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "dias");
        long today = com.chicoestudioso.caricraft.core.challenge.ChallengeService.dayIndex(mod.server().overworld().getDayTime());
        party.challenge().restoreTier(party.challenge().tier(), today - elapsed);
        int left = mod.core().challenge().graceDaysLeft(party);
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.grace_set", left), true);
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return left;
    }

    /** Hace aparecer ya un cofre del desafío cerca del jugador (para probar o para un evento). */
    private static int challengeChest(CommandContext<CommandSourceStack> ctx,
                                      com.chicoestudioso.caricraft.server.challenge.ChallengeChests.Kind kind) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        boolean spawned = com.chicoestudioso.caricraft.server.challenge.ChallengeChests.spawnNear(mod, player, kind);
        ctx.getSource().sendSuccess(() -> Component.translatable(spawned ? "caricraft.command.challenge.chest_spawned"
                : "caricraft.command.challenge.chest_failed"), true);
        return spawned ? 1 : 0;
    }

    private static int challengeStop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null || mod.core().challenge().forceEnd(party) == null) {
            ctx.getSource().sendFailure(Component.translatable("caricraft.command.challenge.not_active"));
            return 0;
        }
        com.chicoestudioso.caricraft.server.challenge.ChallengeSquads.endNight(mod, party);
        for (java.util.UUID member : party.members()) {
            ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
            if (online != null) {
                ChallengeManager.despawnAround(online, mod.core().config().challenge.radius);
            }
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("caricraft.command.challenge.stopped"), true);
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        CaricraftCore core = mod.core();
        core.onPlayerJoin(target.getUUID(), target.getGameProfile().getName());
        Party party = core.partyOf(target.getUUID());
        String members = party.members().stream().map(core.state()::nameOf).collect(Collectors.joining(", "));
        CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.translatable("caricraft.command.info.header", target.getDisplayName())
                .withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.translatable("caricraft.command.info.party", members, party.wallet().balance()), false);
        source.sendSuccess(() -> Component.translatable("caricraft.command.info.apps",
                String.join(", ", party.ownedApps()), party.claimedEver().size(), party.discoveredBiomes().size()), false);
        party.chronicle().stream().limit(5).forEach(entry -> source.sendSuccess(() -> Component.literal(" • ")
                .append(Component.translatable("caricraft.chronicle." + entry.type(), chronicleArgs(entry))), false));
        return 1;
    }

    private static Object[] chronicleArgs(ChronicleEntry entry) {
        Object[] args = new Object[entry.args().size() + 1];
        args[0] = entry.actorName();
        for (int i = 0; i < entry.args().size(); i++) {
            args[i + 1] = entry.args().get(i);
        }
        return args;
    }

    private static int duo(CommandContext<CommandSourceStack> ctx, DuoAction action) throws CommandSyntaxException {
        CaricraftServer mod = mod(ctx);
        if (mod == null) {
            return 0;
        }
        ServerPlayer self = ctx.getSource().getPlayerOrException();
        CaricraftCore core = mod.core();
        core.onPlayerJoin(self.getUUID(), self.getGameProfile().getName());
        ServerPlayer other = action == DuoAction.LEAVE ? null : EntityArgument.getPlayer(ctx, "player");
        if (other != null) {
            core.onPlayerJoin(other.getUUID(), other.getGameProfile().getName());
        }
        UUID uuid = self.getUUID();
        Party before = core.partyOf(uuid);
        java.util.List<UUID> previousMembers = java.util.List.copyOf(before.members());
        ActionResult result = switch (action) {
            case INVITE -> core.parties().invite(core.state(), uuid, other.getUUID());
            case ACCEPT -> {
                UUID sourceParty = core.partyOf(uuid).id();
                ActionResult accepted = core.parties().accept(core.state(), uuid, other.getUUID());
                if (accepted.success()) {
                    com.chicoestudioso.caricraft.server.box.CariBoxManager.onMerge(mod, sourceParty, core.partyOf(uuid), self);
                }
                yield accepted;
            }
            case DECLINE -> core.parties().decline(core.state(), uuid, other.getUUID());
            case LEAVE -> core.parties().leavePending(core.state(), uuid)
                    ? core.parties().confirmLeave(core.state(), uuid)
                    : core.parties().requestLeave(core.state(), uuid);
        };
        Component message = Component.translatable(result.key(), result.args().toArray());
        if (result.success()) {
            ctx.getSource().sendSuccess(() -> message, false);
        } else {
            ctx.getSource().sendFailure(message);
        }
        if (result.success() && action == DuoAction.INVITE) {
            mod.notify(other, true, "caricraft.notify.invite_received", java.util.List.of(self.getGameProfile().getName()));
        }
        mod.markDirty();
        mod.sendPartySnapshots(uuid);
        if (other != null) {
            mod.sendPartySnapshots(other.getUUID());
        }
        for (UUID member : previousMembers) {
            ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
            if (online != null) {
                mod.sendSnapshot(online);
            }
        }
        return result.success() ? 1 : 0;
    }

    private static int marry(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, String what)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return 0;
        }
        com.chicoestudioso.caricraft.core.ActionResult result = switch (what) {
            case "propose" -> com.chicoestudioso.caricraft.server.company.CompanyManager.requestMarriage(mod, player,
                    net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "jugador"));
            case "accept" -> com.chicoestudioso.caricraft.server.company.CompanyManager.accept(mod, player);
            case "decline" -> com.chicoestudioso.caricraft.server.company.CompanyManager.decline(mod, player);
            case "divorce" -> com.chicoestudioso.caricraft.server.company.CompanyManager.divorce(mod, player);
            default -> com.chicoestudioso.caricraft.server.company.CompanyManager.baby(mod, player, "");
        };
        mod.notify(player, result.success(), result.key(), result.args());
        Component text = Component.translatable(result.key(), result.args().toArray());
        if (result.success()) {
            ctx.getSource().sendSuccess(() -> text, false);
        } else {
            ctx.getSource().sendFailure(text);
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return result.success() ? 1 : 0;
    }
}
