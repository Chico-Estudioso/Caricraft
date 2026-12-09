package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.quests.QuestIds;
import com.chicoestudioso.caricraft.client.ClientPhoneState;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.function.BooleanSupplier;

/**
 * Herramienta de QA solo para desarrollo (no se incluye en el JAR): juega un guion contra un servidor
 * dedicado y guarda capturas del CariPhone. Se activa con {@code -Dcaricraft.qa.role=A|B}.
 */
public final class QaAutomation implements ClientModInitializer {
    private record Step(int delay, BooleanSupplier until, Runnable action) {
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait;
    private boolean started;

    @Override
    public void onInitializeClient() {
        String role = System.getProperty("caricraft.qa.role");
        if (role == null) {
            return;
        }
        if (!"OP".equals(role) && !Boolean.getBoolean("caricraft.qa.partial")) {
            // Las pruebas leen datos de apps que no están abiertas: snapshot entero salvo que se pruebe el envío por partes.
            com.chicoestudioso.caricraft.client.ClientPhoneState.alwaysFullSnapshots();
        }
        if ("A".equals(role)) {
            scriptA();
        } else if ("C".equals(role)) {
            scriptChallenge();
        } else if ("N".equals(role)) {
            scriptNewApps();
        } else if ("K".equals(role)) {
            scriptCampOnly();
        } else if ("M".equals(role)) {
            scriptNewAppsPartner();
        } else if ("P".equals(role)) {
            scriptPhone();
        } else if ("T".equals(role)) {
            scriptNotices();
        } else if ("S".equals(role)) {
            scriptSquads();
        } else if ("V".equals(role)) {
            scriptCobbleverseUi();
        } else if ("W".equals(role)) {
            scriptCobblemonReal();
        } else if ("L".equals(role)) {
            scriptLuck();
        } else if ("G".equals(role)) {
            scriptChests();
        } else if ("I".equals(role)) {
            scriptPhoneItem();
        } else if ("D".equals(role)) {
            scriptDuoCobbleverse();
        } else if ("R".equals(role)) {
            scriptRoutine();
        } else if ("Z".equals(role)) {
            scriptCleaner();
        } else if ("H".equals(role)) {
            scriptSavingsTrainer();
        } else if ("Q".equals(role)) {
            scriptQuests();
        } else if ("X".equals(role)) {
            scriptElite();
        } else if ("J".equals(role)) {
            scriptTiers();
        } else if ("F".equals(role)) {
            scriptPhotosWonder();
        } else if ("U".equals(role)) {
            scriptTrash();
        } else if ("O".equals(role)) {
            scriptSort();
        } else if ("E".equals(role)) {
            scriptWorkshop();
        } else if ("B".equals(role)) {
            scriptCompany();
        } else if ("Y".equals(role)) {
            scriptLife();
        } else if ("CT".equals(role)) {
            scriptCaritech();
        } else if ("MI".equals(role)) {
            scriptMechInfuser();
        } else if ("CM".equals(role)) {
            scriptCaritechMachines();
        } else if ("PK".equals(role)) {
            scriptPokemonFight();
        } else if ("DF".equals(role)) {
            scriptVillageDefense();
        } else if ("AP".equals(role)) {
            scriptVillageWork();
        } else if ("RC".equals(role)) {
            scriptRecruitCommerce();
        } else if ("CP".equals(role)) {
            scriptChallengePasses();
        } else if ("GA".equals(role)) {
            scriptBanners();
        } else if ("LG".equals(role)) {
            scriptLeague();
        } else if ("MA".equals(role)) {
            scriptMechArmor();
        } else if ("GG".equals(role)) {
            scriptGadgets();
        } else if ("CB".equals(role)) {
            scriptClub();
        } else if ("HC".equals(role)) {
            scriptHearts();
        } else if ("OP".equals(role)) {
            scriptOptimization();
        } else if ("CO".equals(role)) {
            scriptCommunal();
        } else if ("EC".equals(role)) {
            scriptEconomyStart();
        } else if ("MM".equals(role)) {
            scriptModMinerals();
        } else if ("HU".equals(role)) {
            scriptBlockHud();
        } else if ("HF".equals(role)) {
            scriptFurnaces();
        } else if ("AV".equals(role)) {
            scriptAnvil();
        } else if ("GR".equals(role)) {
            scriptGraves();
        } else if ("BT".equals(role)) {
            scriptBatteries();
        } else if ("BC".equals(role)) {
            scriptCompressed();
        } else if ("GP".equals(role)) {
            scriptBiomeGps();
        } else if ("RF".equals(role)) {
            scriptRefill();
        } else if ("CD".equals(role)) {
            scriptCobbleBank();
        } else if ("DS".equals(role)) {
            scriptDepartmentStore();
        } else if ("PB".equals(role)) {
            scriptBallBag();
        } else if ("TB".equals(role)) {
            scriptToolBelt();
        } else if ("EL".equals(role)) {
            scriptElevator();
        } else if ("BG".equals(role)) {
            scriptApricornPicker();
        } else if ("PL".equals(role)) {
            scriptPlanner();
        } else if ("RB".equals(role)) {
            scriptRanchEggs();
        } else if ("RN".equals(role)) {
            scriptRanchCollector();
        } else if ("C6".equals(role)) {
            scriptCaritech6();
        } else if ("PS".equals(role)) {
            scriptPcSell();
        } else if ("CH".equals(role)) {
            scriptChallengeArmor();
        } else {
            scriptB();
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.START_CLIENT_TICK.register(mc -> keepFakeCobbleverse());
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) {
            return;
        }
        if (!started) {
            started = true;
            wait = 300; // deja pasar los avisos del juego al entrar
        }
        if (wait > 0) {
            wait--;
            return;
        }
        Step step = steps.peekFirst();
        if (step == null) {
            return;
        }
        if (step.until != null && !step.until.getAsBoolean()) {
            return;
        }
        steps.removeFirst();
        try {
            step.action.run();
        } catch (RuntimeException e) {
            System.err.println("[QA] Paso fallido: " + e);
            e.printStackTrace();
        }
        Step next = steps.peekFirst();
        wait = next == null ? 0 : next.delay;
    }

    // ------------------------------------------------------------------ utilidades

    private void then(int delay, Runnable action) {
        steps.addLast(new Step(delay, null, action));
    }

    private void when(BooleanSupplier until, Runnable action) {
        steps.addLast(new Step(5, until, action));
    }

    private static void cmd(String command) {
        Minecraft.getInstance().getConnection().sendCommand(command);
    }

    private static void act(PhoneAction action, String arg) {
        ClientPlayNetworking.send(PhoneActionPayload.of(action, arg));
    }

    private static PhoneScreen phone() {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof PhoneScreen)) {
            mc.setScreen(new PhoneScreen());
        }
        return (PhoneScreen) mc.screen;
    }

    private void page(PhonePage page, int tab) {
        then(10, () -> {
            PhoneScreen phone = phone();
            phone.navigate(page);
            phone.missionTab = tab;
        });
    }

    private void lockedPage(String appId) {
        then(10, () -> {
            phone().openApp(appId, "LOCKED");
        });
    }

    private void shot(String name) {
        // Quita los avisos emergentes del juego (recetas, logros) para que no tapen el teléfono.
        then(15, () -> Minecraft.getInstance().getToasts().clear());
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[QA] " + msg.getString()));
        });
    }

    private void closePhone() {
        then(5, () -> Minecraft.getInstance().setScreen(null));
    }

    private void travel(int hops) {
        for (int i = 0; i < hops; i++) {
            int dir = i % 8 < 4 ? 1 : -1;
            then(45, () -> cmd("tp @s ~" + (55 * dir) + " ~ ~" + 20));
        }
    }

    private static PhoneSnapshot snap() {
        return ClientPhoneState.snapshot();
    }

    private static boolean status(String mission, String status) {
        PhoneSnapshot s = snap();
        return s != null && s.missions().stream().anyMatch(m -> m.id().equals(mission) && m.status().equals(status));
    }

    // ------------------------------------------------------------------ guiones

    private void scriptA() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set day");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s ~ 120 ~");
        });
        then(20, () -> phone().navigate(PhonePage.HOME));
        when(() -> snap() != null, () -> {
        });
        shot("01_inicio_solo");
        lockedPage("chronicles");
        shot("02_app_bloqueada");
        closePhone();
        then(10, () -> {
            cmd("carins give @s 1500");
            act(PhoneAction.ACCEPT_MISSION, "first_steps");
            act(PhoneAction.ACCEPT_MISSION, "lumberjack");
        });
        then(10, () -> {
            act(PhoneAction.ACCEPT_MISSION, "craftsman");
            act(PhoneAction.ACCEPT_MISSION, "daily_walk");
        });
        travel(12);
        page(PhonePage.MISSIONS, 0);
        shot("03_misiones_activas");
        page(PhonePage.MISSIONS, 1);
        shot("04_misiones_nuevas");
        page(PhonePage.SHOP, 0);
        shot("05_tienda");
        then(5, () -> {
            act(PhoneAction.BUY_ITEM, "chronicles");
        });
        then(10, () -> act(PhoneAction.BUY_ITEM, "explorer"));
        then(10, () -> act(PhoneAction.BUY_ITEM, "stats"));
        then(10, () -> act(PhoneAction.ADD_NOTE, "Primera base junto al río, cerca del pueblo"));
        // Esperar al compañero e invitarle
        when(() -> Minecraft.getInstance().getConnection().getOnlinePlayers().size() >= 2, () -> act(PhoneAction.INVITE_PLAYER, "Dev2"));
        when(() -> snap() != null && snap().party().duo(), () -> {
            act(PhoneAction.ACCEPT_MISSION, "duo_expedition");
            act(PhoneAction.ACCEPT_MISSION, "duo_supplies");
        });
        travel(10);
        then(10, () -> {
            cmd("give @s minecraft:oak_log 64");
            cmd("give @s minecraft:iron_ingot 20");
        });
        page(PhonePage.MISSIONS, 0);
        shot("06_misiones_duo");
        then(10, () -> act(PhoneAction.DELIVER_MISSION, "duo_supplies"));
        when(() -> status("duo_supplies", "COMPLETED"), () -> {
        });
        page(PhonePage.HOME, 0);
        shot("07_inicio_duo");
        page(PhonePage.MISSIONS, 0);
        shot("08_misiones_reclamables");
        then(10, () -> {
            for (String id : new String[]{"first_steps", "daily_walk", "duo_supplies", "new_horizons", "duo_expedition"}) {
                act(PhoneAction.CLAIM_MISSION, id);
            }
        });
        page(PhonePage.MISSIONS, 2);
        shot("09_misiones_hechas");
        page(PhonePage.WALLET, 0);
        shot("10_cartera");
        page(PhonePage.DUO, 0);
        shot("11_duo");
        page(PhonePage.CHRONICLES, 0);
        shot("12_cronicas");
        page(PhonePage.EXPLORER, 0);
        shot("13_exploracion");
        page(PhonePage.STATS, 0);
        shot("14_estadisticas");
        then(10, () -> act(PhoneAction.BUY_ITEM, "theme_ocean"));
        then(10, () -> act(PhoneAction.SELECT_THEME, "theme_ocean"));
        page(PhonePage.SETTINGS, 0);
        shot("15_ajustes_oceano");
        page(PhonePage.HOME, 0);
        shot("16_inicio_oceano");
        then(10, () -> {
            act(PhoneAction.BUY_ITEM, "theme_sunset");
        });
        then(10, () -> act(PhoneAction.SELECT_THEME, "theme_sunset"));
        page(PhonePage.MISSIONS, 1);
        shot("17_misiones_atardecer");
        then(10, () -> act(PhoneAction.LEAVE_PARTY, ""));
        page(PhonePage.DUO, 0);
        shot("18_desvincular_confirmar");
        closePhone();
        shot("19_juego");
        then(100, () -> Minecraft.getInstance().stop());
    }

    private static int count(String entityId) {
        Minecraft mc = Minecraft.getInstance();
        int n = 0;
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
            if (net.minecraft.world.entity.EntityType.getKey(e.getType()).toString().equals(entityId)) {
                n++;
            }
        }
        return n;
    }

    private static void log(String message) {
        System.out.println("[QA] " + message);
    }

    /** Guion del Desafío Dúo: programar, empezar, mobs equipados, recompensa, amanecer y filtro. */
    private void scriptChallenge() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("effect give @s minecraft:night_vision 99999 0 true");
            cmd("tp @s ~ 120 ~ 0 10");
        });
        then(40, () -> cmd("summon minecraft:zombie ~ ~ ~4"));
        then(20, () -> log("zombis fuera del desafío (deben ser 0): " + count("minecraft:zombie")));
        page(PhonePage.CHALLENGE, 0);
        shot("c01_desafio_pendiente");
        then(10, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        page(PhonePage.CHALLENGE, 0);
        shot("c02_desafio_esta_noche");
        closePhone();
        then(10, () -> cmd("time set 14000"));
        then(40, () -> {
            // Plataforma despejada para ver bien a los mobs (quietos con NoAI).
            cmd("tp @s ~ 200 ~ 0 15");
        });
        then(20, () -> {
            cmd("fill ~-6 ~-1 ~-3 ~6 ~-1 ~12 minecraft:grass_block");
            cmd("summon minecraft:zombie ~-1 ~ ~4 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:skeleton ~1.5 ~ ~5 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:husk ~-3 ~ ~5 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:spider ~3.5 ~ ~7 {NoAI:1b,Rotation:[180f,0f]}");
        });
        then(40, () -> log("mobs en desafío: zombie=" + count("minecraft:zombie") + " skeleton=" + count("minecraft:skeleton")
                + " husk=" + count("minecraft:husk") + " spider=" + count("minecraft:spider")));
        shot("c03_mobs_equipados");
        // Nivel alto en la última oleada: equipo de netherita, efectos y élites.
        then(10, () -> {
            cmd("caricraft desafio nivel 20");
            cmd("time set 21000");
            cmd("kill @e[type=!minecraft:player,distance=..40]");
        });
        then(40, () -> {
            cmd("summon minecraft:zombie ~-1 ~ ~4 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:skeleton ~1.5 ~ ~5 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:husk ~-3 ~ ~5 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:zombie ~3.5 ~ ~6 {NoAI:1b,Rotation:[180f,0f]}");
            cmd("summon minecraft:stray ~0 ~ ~8 {NoAI:1b,Rotation:[180f,0f]}");
        });
        then(60, () -> log("mobs a nivel alto (con hordas): " + count("minecraft:zombie") + " zombis, "
                + count("minecraft:skeleton") + " esqueletos"));
        shot("c03b_mobs_nivel_alto");
        then(10, () -> cmd("damage @e[type=minecraft:zombie,limit=1,sort=nearest] 200 minecraft:player_attack by @s"));
        then(30, () -> cmd("damage @e[type=minecraft:husk,limit=1,sort=nearest] 200 minecraft:player_attack by @s"));
        page(PhonePage.CHALLENGE, 0);
        shot("c04_desafio_activo");
        closePhone();
        then(20, () -> cmd("time set 23500"));
        then(60, () -> log("mobs tras el amanecer (deben ser 0): skeleton=" + count("minecraft:skeleton") + " spider=" + count("minecraft:spider")));
        page(PhonePage.CHALLENGE, 0);
        shot("c05_desafio_superado");
        page(PhonePage.WALLET, 0);
        shot("c06_cartera_desafio");
        closePhone();
        then(10, () -> cmd("summon minecraft:skeleton ~ ~ ~4"));
        then(20, () -> log("esqueletos tras el desafío (deben ser 0): " + count("minecraft:skeleton")));
        then(40, () -> Minecraft.getInstance().stop());
    }

    private static double distanceTo(String playerName) {
        Minecraft mc = Minecraft.getInstance();
        for (net.minecraft.world.entity.player.Player p : mc.level.players()) {
            if (p.getGameProfile().getName().equals(playerName)) {
                return Math.sqrt(p.distanceToSqr(mc.player));
            }
        }
        return -1;
    }

    private static int inventoryCount(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            var stack = mc.player.getInventory().getItem(i);
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    /** Guion de Mercado, CariCamp y CariLens (jugador A). */
    private void scriptNewApps() {
        final String[] boughtItem = new String[1];
        final double[] camp = new double[3];
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 120 0 -90 15");
            cmd("fill -4 119 -4 4 119 4 minecraft:grass_block");
            cmd("setblock 2 120 0 minecraft:campfire[lit=true]");
            cmd("tp @s 0 120 0 -90 15");
            cmd("carins give @s 5000");
        });
        then(20, () -> phone().goHome());
        shot("n00_inicio_secciones");
        page(PhonePage.MARKET, 0);
        shot("n01_mercado");
        then(10, () -> {
            var offer = snap().market().offers().getFirst();
            boughtItem[0] = offer.item();
            log("compro en el mercado " + offer.count() + " x " + offer.item() + " (antes: " + inventoryCount(offer.item()) + ")");
            act(PhoneAction.MARKET_BUY, offer.id());
        });
        then(20, () -> log("tras comprar: " + inventoryCount(boughtItem[0]) + " x " + boughtItem[0]));
        page(PhonePage.MARKET, 0);
        shot("n02_mercado_comprado");
        then(5, () -> act(PhoneAction.BUY_ITEM, "caricamp"));
        then(10, () -> act(PhoneAction.BUY_ITEM, "tpduo"));
        then(10, () -> act(PhoneAction.BUY_ITEM, "carilens"));
        then(10, () -> act(PhoneAction.BUY_ITEM, "carilens_album"));
        then(10, () -> act(PhoneAction.BUY_ITEM, "caribox"));
        page(PhonePage.SHOP, 0);
        shot("n03_tienda_mejoras");
        then(10, () -> phone().goHome());
        shot("n03b_inicio_con_apps");
        // Navegación: inicio → CariCamp → TP Dúo (desde el aviso) → atrás → atrás.
        then(10, () -> {
            PhoneScreen phone = phone();
            phone.navigate(PhonePage.CARICAMP);
            phone.navigate(PhonePage.TPDUO);
            phone.back();
            log("NAV atrás desde TP Dúo → " + phone.page + " (debe ser CARICAMP)");
            phone.keyPressed(256, 0, 0);
            log("NAV Esc desde CariCamp → " + phone.page + " (debe ser HOME)");
            phone.navigate(PhonePage.SHOP);
            phone.openApp("stats", "AVAILABLE");
            phone.navigate(PhonePage.SHOP);
            phone.mouseClicked(0, 0, 3);
            log("NAV botón lateral desde Tienda → " + phone.page + " / " + phone.lockedAppId + " (debe ser LOCKED / stats)");
            phone.mouseClicked(0, 0, 3);
            log("NAV botón lateral → " + phone.page + " (debe ser SHOP)");
            phone.goHome();
            log("NAV inicio → " + phone.page + "; Esc en inicio cierra: " + !phone.back());
        });
        // Campamento
        then(10, () -> {
            var mc = Minecraft.getInstance();
            log("bloque en 2,120,0: " + mc.level.getBlockState(new net.minecraft.core.BlockPos(2, 120, 0))
                    + " · jugador en " + mc.player.blockPosition());
            act(PhoneAction.CAMP_SET, "");
        });
        then(20, () -> {
            var n = com.chicoestudioso.caricraft.client.ClientPhoneState.notifications().peekFirst();
            log("último aviso: " + (n == null ? "-" : n.key() + " " + n.args()));
        });
        then(5, () -> {
            var c = snap().camp().camp();
            log("campamento: " + (c == null ? "ninguno" : c.x() + "," + c.y() + "," + c.z()));
            if (c != null) {
                camp[0] = c.x();
                camp[1] = c.y();
                camp[2] = c.z();
            }
        });
        // Dúo con Dev2
        when(() -> Minecraft.getInstance().getConnection().getOnlinePlayers().size() >= 2, () -> act(PhoneAction.INVITE_PLAYER, "Dev2"));
        when(() -> snap() != null && snap().party().duo(), () -> cmd("tp @s 300 120 40 -90 15"));
        then(60, () -> {
        });
        page(PhonePage.CARICAMP, 0);
        shot("n04_caricamp_lejos");
        then(10, () -> act(PhoneAction.CAMP_TRAVEL, "camp"));
        page(PhonePage.CARICAMP, 0);
        shot("n04b_cuenta_atras");
        then(80, () -> {
            var me = Minecraft.getInstance().player;
            double d = Math.sqrt(me.distanceToSqr(camp[0], camp[1], camp[2]));
            log("distancia al campamento tras viajar (debe ser < 4): " + String.format("%.1f", d));
        });
        page(PhonePage.CARICAMP, 0);
        shot("n05_caricamp_en_campamento");
        // Viajes estilo /tpa con TP Dúo: Dev2 tiene que aceptar.
        then(10, () -> cmd("tp @s 0 120 0 -90 15"));
        page(PhonePage.TPDUO, 0);
        then(40, () -> {
        });
        shot("n05a_tpduo_companero");
        then(100, () -> act(PhoneAction.TRAVEL_REQUEST, "go"));
        page(PhonePage.TPDUO, 0);
        shot("n05b_tpduo_peticion_enviada");
        then(10, () -> phone().goHome());
        shot("n05c_inicio_aviso_enviado");
        when(() -> distanceTo("Dev2") >= 0 && distanceTo("Dev2") < 3, () ->
                log("IR: distancia a Dev2 tras aceptar y esperar (debe ser < 3): " + String.format("%.1f", distanceTo("Dev2"))));
        closePhone();
        then(140, () -> cmd("tp @s 0 120 -30 0 10"));
        then(20, () -> act(PhoneAction.TRAVEL_REQUEST, "bring"));
        when(() -> distanceTo("Dev2") >= 0 && distanceTo("Dev2") < 3, () ->
                log("TRAER: Dev2 ha llegado hasta mí: " + String.format("%.1f", distanceTo("Dev2"))));
        // Foto
        then(20, () -> {
            cmd("tp @s 0 121 -6 0 10");
        });
        then(40, () -> phone().takePhoto());
        when(com.chicoestudioso.caricraft.client.ClientPhotos::hasPending, () -> {
        });
        page(PhonePage.CARILENS, 0);
        shot("n06_carilens_vista_previa");
        then(10, () -> {
            log("foto pendiente: " + com.chicoestudioso.caricraft.client.ClientPhotos.pendingSize() + " bytes");
            com.chicoestudioso.caricraft.client.ClientPhotos.uploadPending("Primera foto del dúo");
        });
        when(() -> snap() != null && snap().lens() != null && !snap().lens().photos().isEmpty(), () -> {
        });
        page(PhonePage.CARILENS, 0);
        then(40, () -> {
        });
        shot("n07_carilens_album");
        then(10, () -> phone().openPhoto(snap().lens().photos().getFirst().id()));
        shot("n08_carilens_foto");
        page(PhonePage.CHRONICLES, 0);
        shot("n09_cronicas_foto");
        // CariBox: guardar diamantes desde cualquier sitio.
        then(10, () -> cmd("give @s minecraft:diamond 16"));
        page(PhonePage.CARIBOX, 0);
        shot("n09b_caribox_app");
        then(10, () -> act(PhoneAction.CARIBOX_OPEN, ""));
        when(() -> Minecraft.getInstance().player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, () -> {
            var mc = Minecraft.getInstance();
            var menu = mc.player.containerMenu;
            for (int i = 27; i < menu.slots.size(); i++) {
                if (menu.slots.get(i).getItem().is(net.minecraft.world.item.Items.DIAMOND)) {
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
                    break;
                }
            }
        });
        then(20, () -> {
            var menu = Minecraft.getInstance().player.containerMenu;
            int diamonds = 0;
            for (int i = 0; i < 27; i++) {
                if (menu.slots.get(i).getItem().is(net.minecraft.world.item.Items.DIAMOND)) {
                    diamonds += menu.slots.get(i).getItem().getCount();
                }
            }
            log("CariBox de Dev1: " + diamonds + " diamantes guardados");
        });
        shot("n09c_caribox_abierto");
        closePhone();
        // Desafío: los viajes quedan bloqueados
        then(10, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(10, () -> cmd("time set 14000"));
        then(60, () -> act(PhoneAction.CAMP_TRAVEL, "camp"));
        page(PhonePage.CARICAMP, 0);
        shot("n10_caricamp_desafio");
        page(PhonePage.TPDUO, 0);
        shot("n10b_tpduo_desafio");
        then(5, () -> phone().goHome());
        shot("n10c_inicio_desafio");
        then(10, () -> cmd("time set 23500"));
        page(PhonePage.WALLET, 0);
        shot("n11_cartera");
        then(100, () -> Minecraft.getInstance().stop());
    }

    /** Compañero del guion de apps nuevas (jugador B). */
    private void scriptNewAppsPartner() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("tp @s -40 120 25 90 15");
        });
        then(10, () -> cmd("fill -43 119 22 -37 119 28 minecraft:stone"));
        when(() -> snap() != null && !snap().incomingInvites().isEmpty(),
                () -> act(PhoneAction.ACCEPT_INVITE, snap().incomingInvites().getFirst().uuid()));
        // Petición "ir": la vemos en el chat (botones clicables) y en el teléfono, y aceptamos.
        when(() -> snap() != null && snap().tpduo() != null && snap().tpduo().incoming() != null, () -> {
        });
        shot("m00_chat_peticion");
        then(5, () -> phone().goHome());
        shot("m00a_inicio_aviso");
        page(PhonePage.TPDUO, 0);
        shot("m00b_peticion_recibida");
        then(10, () -> act(PhoneAction.TRAVEL_ACCEPT, ""));
        closePhone();
        // Petición "traer": aceptamos y nos quedamos quietos durante la cuenta atrás.
        when(() -> snap() != null && snap().tpduo() != null && snap().tpduo().incoming() != null, () -> {
            log("petición recibida: " + snap().tpduo().incoming().kind());
            act(PhoneAction.TRAVEL_ACCEPT, "");
        });
        page(PhonePage.TPDUO, 0);
        then(10, () -> {
        });
        shot("m00c_cuenta_atras_traer");
        when(() -> snap() != null && snap().lens() != null && !snap().lens().photos().isEmpty(), () -> {
        });
        page(PhonePage.CARILENS, 0);
        then(60, () -> {
        });
        shot("m01_carilens_companero");
        then(10, () -> phone().openPhoto(snap().lens().photos().getFirst().id()));
        shot("m02_foto_companero");
        // El compañero ve en su CariBox lo que guardó Dev1.
        when(() -> snap() != null && snap().box() != null && snap().box().usedSlots() > 0,
                () -> act(PhoneAction.CARIBOX_OPEN, ""));
        when(() -> Minecraft.getInstance().player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, () -> {
        });
        then(20, () -> {
            var menu = Minecraft.getInstance().player.containerMenu;
            int diamonds = 0;
            for (int i = 0; i < 27; i++) {
                if (menu.slots.get(i).getItem().is(net.minecraft.world.item.Items.DIAMOND)) {
                    diamonds += menu.slots.get(i).getItem().getCount();
                }
            }
            log("CariBox visto por Dev2: " + diamonds + " diamantes");
        });
        shot("m03_caribox_companero");
        closePhone();
        then(1200, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ cobbleverse con Cobblemon real

    private static String mons(java.util.List<PhoneSnapshot.SellView> list) {
        return list.stream().map(m -> m.species().replace("cobblemon:", "") + " nv" + m.level() + " iv" + m.ivTotal() + " ev" + m.evTotal()
                + " ₽" + m.price() + (m.blocked() == null ? "" : "(" + m.blocked() + ")")).toList().toString();
    }

    private static void logSell(String when) {
        var cv = snap().cobbleverse();
        var pc = cv.pc();
        log("PS " + when + ": ₽" + cv.cobbleDollars() + " ventas=" + cv.salesToday() + "/" + cv.maxSales() + " marcados=" + cv.marked()
                + " total=₽" + cv.markedTotal() + " equipo=" + mons(cv.party())
                + " pc=" + (pc == null ? "null" : "caja " + pc.box() + "/" + pc.boxes() + " " + mons(pc.mons())));
    }

    /** Vender desde el PC del CobbleCentro: marcar en el equipo y en una caja, vender todo junto y la mejora «Más ventas» (rol PS). */
    /**
     * Tope a la armadura del desafío: el mismo zombi (diamante con Protección III y Resistencia I) con la etiqueta de tope
     * del 40 % y sin ella, y un espadazo de diamante con Filo III a cada uno. Con tope debe perder ~5,4; sin él, ~1,1.
     */
    private void scriptChallengeArmor() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("difficulty normal");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("item replace entity @s weapon.mainhand with minecraft:diamond_sword[enchantments={levels:{\"minecraft:sharpness\":3}}]");
        });
        for (String tag : new String[]{"caricraft_guard_40", "qa_sin_tope"}) {
            then(40, () -> {
                cmd("kill @e[tag=qa_ch]");
                StringBuilder armor = new StringBuilder();
                for (String piece : new String[]{"boots", "leggings", "chestplate", "helmet"}) {
                    armor.append(armor.isEmpty() ? "" : ",").append("{id:\"minecraft:diamond_").append(piece)
                            .append("\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:protection\":3}}}}");
                }
                // Aldeano: los zombis solo pueden existir cerca de un dúo en noche de desafío (filtro del Desafío).
                cmd("summon minecraft:villager 0 -60 3 {NoAI:1b,Silent:1b,PersistenceRequired:1b,CustomName:'\"QA " + tag
                        + "\"',Health:200f,Tags:[\"qa_ch\",\"" + tag
                        + "\"],attributes:[{id:\"minecraft:generic.max_health\",base:200d}],ArmorItems:[" + armor
                        + "],active_effects:[{id:\"minecraft:resistance\",amplifier:0b,duration:-1,show_particles:0b}]}");
            });
            then(2, () -> {
                cmd("execute if entity @e[tag=" + tag + "]");
                cmd("data get entity @e[tag=" + tag + ",limit=1] Health");
            });
            then(10, () -> {
                cmd("execute if entity @e[tag=" + tag + "]");
                cmd("data get entity @e[tag=" + tag + ",limit=1] Health");
                // Golpe de jugador de 9 de daño (espada de diamante con Afilado III), atribuido al jugador.
                cmd("damage @e[tag=" + tag + ",limit=1] 9 minecraft:player_attack by @s");
            });
            then(5, () -> {
                cmd("data get entity @e[tag=" + tag + ",limit=1] Health");
                Minecraft mc = Minecraft.getInstance();
                for (net.minecraft.world.entity.LivingEntity z : mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        mc.player.getBoundingBox().inflate(8), e -> e != mc.player)) {
                    log("CH " + tag + " " + z.getType().getDescriptionId() + " vida=" + z.getHealth() + " armadura=" + z.getArmorValue());
                }
            });
            shot("ch_" + tag);
        }
        then(20, () -> log("CH fin"));
        then(10, () -> Minecraft.getInstance().stop());
    }

    private void scriptPcSell() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doPokemonSpawning false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("carins give @s 2000");
        });
        // Seis en el equipo y los siguientes al PC.
        then(60, () -> {
            cmd("pokegive magikarp level=10");
            cmd("pokegive pidgey level=100 min_perfect_ivs=6 hp_ev=252 attack_ev=252 speed_ev=6");
            cmd("pokegive rattata level=5");
            cmd("pokegive caterpie level=3");
            cmd("pokegive weedle level=3");
            cmd("pokegive zubat level=8");
        });
        then(40, () -> {
            cmd("pokegive pidgey level=100");
            cmd("pokegive geodude level=31 hp_ev=252");
            cmd("pokegive gible level=20 shiny");
            cmd("pokegive abra level=12");
        });
        then(60, () -> {
            phone().openCobbleCentro();
        });
        then(40, () -> {
            CobbleCentroScreen.sellPc = false;
            cc().select(CobbleCentroScreen.Tab.SELL);
        });
        then(40, () -> logSell("equipo"));
        shot("ps01_vender_equipo");
        then(10, () -> CobbleCentroScreen.sellPc = true);
        then(60, () -> logSell("pc abierto"));
        shot("ps02_vender_pc");
        then(10, () -> {
            var cv = snap().cobbleverse();
            var pc = cv.pc();
            if (pc != null) {
                pc.mons().stream().filter(m -> m.species().endsWith("pidgey") || m.species().endsWith("geodude"))
                        .forEach(m -> act(PhoneAction.CV_SELL_MARK, m.uuid()));
            }
            cv.party().stream().filter(m -> m.species().endsWith("magikarp")).findFirst()
                    .ifPresent(m -> act(PhoneAction.CV_SELL_MARK, m.uuid()));
        });
        then(40, () -> {
            logNotices();
            logSell("tres marcados");
        });
        shot("ps03_marcados");
        // Desmarcar y volver a marcar uno: el segundo toque quita la marca.
        then(10, () -> snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("magikarp")).findFirst()
                .ifPresent(m -> act(PhoneAction.CV_SELL_MARK, m.uuid())));
        then(30, () -> logSell("magikarp desmarcado"));
        then(10, () -> snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("magikarp")).findFirst()
                .ifPresent(m -> act(PhoneAction.CV_SELL_MARK, m.uuid())));
        then(30, () -> logSell("magikarp marcado otra vez"));
        then(10, () -> act(PhoneAction.CV_SELL_MARKED, ""));
        then(60, () -> {
            logNotices();
            logSell("tras vender");
        });
        shot("ps04_tras_vender");
        // Equipo: marcar los cinco que quedan; vende cuatro y se queda uno en el equipo.
        then(10, () -> CobbleCentroScreen.sellPc = false);
        then(30, () -> snap().cobbleverse().party().forEach(m -> act(PhoneAction.CV_SELL_MARK, m.uuid())));
        then(40, () -> {
            logNotices();
            logSell("equipo marcado entero");
        });
        then(10, () -> act(PhoneAction.CV_SELL_MARKED, ""));
        then(60, () -> {
            logNotices();
            logSell("tras vender el equipo");
        });
        // Ya van 7 de 10: marcar 4 del PC solo deja 3.
        then(10, () -> CobbleCentroScreen.sellPc = true);
        then(40, () -> {
            var pc = snap().cobbleverse().pc();
            if (pc != null) {
                pc.mons().forEach(m -> act(PhoneAction.CV_SELL_MARK, m.uuid()));
            }
        });
        then(40, () -> {
            logNotices();
            logSell("pc lleno de marcas");
        });
        // La mejora «Más ventas» sube el límite a 15, 20 y 30.
        then(10, () -> act(PhoneAction.BUY_ITEM, "cc_sales"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_sales"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_sales"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_sales"));
        then(40, () -> {
            logNotices();
            log("PS mejora cc_sales=" + upgrades() + " monedero=" + snap().balance());
            logSell("con la mejora");
        });
        then(10, () -> cc().select(CobbleCentroScreen.Tab.WORKSHOP));
        then(10, () -> cc().mouseScrolled(0, 0, 0, -100));
        shot("ps05_mejoras");
        then(10, () -> cc().select(CobbleCentroScreen.Tab.SELL));
        shot("ps06_pc_con_mejora");
        then(10, () -> {
            CobbleCentroScreen.pcBox = 1;
        });
        then(60, () -> logSell("caja 2"));
        shot("ps07_caja_vacia");
        then(10, () -> Minecraft.getInstance().stop());
    }

    private static void logNotices() {
        var n = ClientPhoneState.notifications().peekFirst();
        log("aviso: " + (n == null ? "-" : n.key() + " " + n.args()));
    }

    /** Pestaña Cobbleverse con Cobblemon y CobbleDollars de verdad (cliente de producción, rol W). */
    private void scriptCobblemonReal() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("cobbledollars give @s 200000");
            cmd("pokegive pikachu level=24");
            cmd("pokegive gible level=31 shiny");
            cmd("pokegive magikarp level=10");
        });
        then(60, () -> {
        });
        page(PhonePage.MARKET, 0);
        then(30, () -> phone().marketTab = 1);
        then(40, () -> {
            var cv = snap().cobbleverse();
            log("CV vista: " + (cv == null ? "null" : "₽" + cv.cobbleDollars() + ", regalo=" + cv.giftAvailable()
                    + ", ofertas=" + cv.offers().stream().map(PhoneSnapshot.CvOfferView::id).toList()
                    + ", equipo=" + cv.party().stream().map(m -> m.species() + ":" + m.price() + (m.blocked() == null ? "" : "(" + m.blocked() + ")")).toList()));
        });
        shot("w01_cobbleverse_real");
        then(10, () -> act(PhoneAction.CV_GIFT, ""));
        then(40, QaAutomation::logNotices);
        shot("w02_regalo");
        then(10, () -> {
            var cv = snap().cobbleverse();
            var offer = cv.offers().stream().filter(o -> !o.species().isEmpty()).findFirst()
                    .orElse(cv.offers().getFirst());
            log("CV compro " + offer.id() + " por ₽" + offer.price());
            act(PhoneAction.CV_BUY, offer.id());
        });
        then(40, () -> {
            logNotices();
            log("CV saldo tras comprar: ₽" + snap().cobbleverse().cobbleDollars() + " · equipo="
                    + snap().cobbleverse().party().stream().map(PhoneSnapshot.SellView::species).toList());
        });
        then(10, () -> {
            var mon = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("magikarp")).findFirst().orElse(null);
            if (mon != null) {
                log("CV vendo magikarp por ₽" + mon.price());
                act(PhoneAction.CV_SELL, mon.uuid());
            }
        });
        then(40, () -> {
            logNotices();
            log("CV saldo tras vender: ₽" + snap().cobbleverse().cobbleDollars() + " · equipo="
                    + snap().cobbleverse().party().stream().map(PhoneSnapshot.SellView::species).toList());
        });
        then(5, () -> phone().mouseScrolled(0, 0, 0, -40));
        shot("w03_tras_vender");
        // CobbleCentro: la pantalla grande con modelos 3D.
        then(10, () -> {
            phone().mouseScrolled(0, 0, 0, 40);
            phone().openCobbleCentro();
        });
        then(40, () -> cc().select(CobbleCentroScreen.Tab.HOME));
        shot("w04_cc_inicio");
        then(10, () -> cc().select(CobbleCentroScreen.Tab.SHOP));
        shot("w05_cc_tienda");
        then(10, () -> cc().select(CobbleCentroScreen.Tab.SELL));
        shot("w06_cc_vender");
        then(10, () -> {
            CobbleCentroScreen cc = cc();
            cc.select(CobbleCentroScreen.Tab.WONDER);
            var mon = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("pikachu")).findFirst().orElse(null);
            log("CC prodigioso: quedan " + snap().cobbleverse().wondersLeft() + ", bolsa=" + snap().cobbleverse().wonderPool()
                    + ", elijo " + (mon == null ? "-" : mon.species()));
            if (mon != null) {
                cc.wonderPick = mon.uuid();
            }
        });
        shot("w07_cc_prodigioso_elegido");
        then(5, () -> cc().startWonder());
        then(4, () -> {
        });
        shot("w08_cc_prodigioso_buscando");
        then(60, () -> {
            logNotices();
            var cv = snap().cobbleverse();
            log("CC recibido: " + (cv.lastWonder() == null ? "-" : cv.lastWonder().species() + " Nv." + cv.lastWonder().level()
                    + (cv.lastWonder().shiny() ? " shiny" : "") + " de '" + cv.lastWonder().from() + "'")
                    + " · quedan " + cv.wondersLeft() + " · equipo=" + cv.party().stream().map(PhoneSnapshot.SellView::species).toList());
        });
        shot("w09_cc_prodigioso_recibido");
        then(10, () -> {
            cc().dismissReveal();
            act(PhoneAction.CV_WONDER, snap().cobbleverse().party().getFirst().uuid());
        });
        then(30, QaAutomation::logNotices);
        shot("w10_cc_prodigioso_agotado");
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static long dollars() {
        return snap().cobbleverse().cobbleDollars();
    }

    private static int itemCount(String item) {
        int total = 0;
        for (var stack : Minecraft.getInstance().player.getInventory().items) {
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void logLuck(String what) {
        var luck = snap().cobbleverse().luck();
        var last = luck == null ? null : luck.last();
        log("SUERTE " + what + ": ₽" + dollars() + " · último=" + (last == null ? "-" : last.kind() + "/" + last.id() + " premio="
                + last.reward() + " especie=" + last.species() + " shiny=" + last.shiny() + " cantidad=" + last.amount() + " rodillos="
                + last.reels() + " pago=" + last.payout() + " éxito=" + last.success()));
        logNotices();
    }

    /** Cajas, tragaperras, mejoras y fusiones con Cobblemon y CobbleDollars reales (rol L). */
    private void scriptLuck() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("cobbledollars give @s 600000");
            cmd("give @s cobblemon:poke_ball 12");
            cmd("give @s cobblemon:ultra_ball 16");
            cmd("pokegive eevee level=20");
        });
        then(80, () -> phone().openCobbleCentro());
        then(40, () -> {
            var luck = snap().cobbleverse().luck();
            log("SUERTE vista: cajas=" + luck.crates().stream().map(c -> c.id() + ":" + c.rewards().size()).toList()
                    + " apuestas=" + luck.slots().bets() + " retorno=" + luck.slots().returnToPlayer()
                    + " mejoras=" + luck.upgrades().stream().map(u -> u.id()).toList()
                    + " fusiones=" + luck.fusions().stream().map(f -> f.id()).toList());
            cc().select(CobbleCentroScreen.Tab.CRATES);
        });
        shot("l01_cajas");
        then(5, () -> cc().luck.start("crate", PhoneAction.CV_CRATE, "crate_master", ""));
        then(25, () -> {
        });
        shot("l02_caja_ruleta");
        then(70, () -> logLuck("caja maestra"));
        shot("l03_caja_premio");
        then(5, () -> {
            cc().luck.dismiss();
            cc().luck.start("crate", PhoneAction.CV_CRATE, "crate_poke", "");
        });
        then(100, () -> logLuck("caja poké"));
        then(5, () -> {
            cc().luck.dismiss();
            cc().select(CobbleCentroScreen.Tab.SLOTS);
        });
        shot("l04_tragaperras");
        then(5, () -> {
            cc().luck.betIndex = 1;
            cc().luck.start("spin", PhoneAction.CV_SPIN, "1", "");
        });
        then(8, () -> {
        });
        shot("l05_girando");
        then(50, () -> logLuck("tirada 1"));
        shot("l06_tirada");
        for (int i = 2; i <= 8; i++) {
            int n = i;
            then(5, () -> {
                cc().luck.dismiss();
                cc().luck.start("spin", PhoneAction.CV_SPIN, "0", "");
            });
            then(20, () -> logLuck("tirada " + n));
        }
        then(5, () -> {
            cc().luck.dismiss();
            cc().select(CobbleCentroScreen.Tab.UPGRADES);
            var eevee = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("eevee")).findFirst().orElse(null);
            if (eevee != null) {
                cc().luck.upgradePick = eevee.uuid();
                log("SUERTE eevee antes: nv." + eevee.level() + " IV=" + eevee.ivTotal() + " shiny=" + eevee.shiny());
            }
            log("SUERTE inventario: poké=" + itemCount("cobblemon:poke_ball") + " super=" + itemCount("cobblemon:great_ball")
                    + " ultra=" + itemCount("cobblemon:ultra_ball") + " master=" + itemCount("cobblemon:master_ball"));
        });
        shot("l07_mejoras");
        then(5, () -> cc().luck.start("upgrade", PhoneAction.CV_UPGRADE, "level_boost", cc().luck.upgradePick));
        then(40, () -> logLuck("subida de nivel"));
        shot("l08_mejora_nivel");
        then(5, () -> {
            cc().luck.dismiss();
            cc().luck.start("upgrade", PhoneAction.CV_UPGRADE, "iv_training", cc().luck.upgradePick);
        });
        then(30, () -> logLuck("IV"));
        then(5, () -> {
            cc().luck.dismiss();
            cc().luck.start("upgrade", PhoneAction.CV_UPGRADE, "shiny_charm", cc().luck.upgradePick);
        });
        then(12, () -> {
        });
        shot("l09_variocolor_suspense");
        then(40, () -> logLuck("amuleto variocolor"));
        shot("l10_variocolor_resultado");
        then(5, () -> {
            cc().luck.dismiss();
            var eevee = snap().cobbleverse().party().stream().filter(m -> m.uuid().equals(cc().luck.upgradePick)).findFirst().orElse(null);
            log("SUERTE eevee después: " + (eevee == null ? "-" : "nv." + eevee.level() + " IV=" + eevee.ivTotal() + " shiny=" + eevee.shiny()));
            cc().luck.start("fusion", PhoneAction.CV_FUSE, "great_balls", "");
        });
        then(30, () -> logLuck("fusión super balls"));
        shot("l11_fusion");
        then(5, () -> {
            cc().luck.dismiss();
            cc().luck.start("fusion", PhoneAction.CV_FUSE, "master_ball", "");
        });
        then(40, () -> {
            logLuck("fusión master ball");
            log("SUERTE inventario: poké=" + itemCount("cobblemon:poke_ball") + " super=" + itemCount("cobblemon:great_ball")
                    + " ultra=" + itemCount("cobblemon:ultra_ball") + " master=" + itemCount("cobblemon:master_ball"));
        });
        shot("l12_fusion_master");
        then(5, () -> {
            cc().luck.dismiss();
            cc().luck.start("fusion", PhoneAction.CV_FUSE, "ability_patch", "");
        });
        then(30, () -> logLuck("fusión sin ingredientes"));
        then(5, () -> cc().mouseScrolled(0, 0, 0, -20));
        shot("l13_fusiones_lista");
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ cofres del desafío (rol C, con Cobblemon real)

    private static java.util.List<PhoneSnapshot.ChestView> chests() {
        var c = snap() == null ? null : snap().challenge();
        return c == null || c.chests() == null ? java.util.List.of() : c.chests();
    }

    private static int nearby(String typeId, double radius) {
        var mc = Minecraft.getInstance();
        int count = 0;
        for (var entity : mc.level.entitiesForRendering()) {
            if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals(typeId)
                    && entity.distanceTo(mc.player) <= radius) {
                count++;
            }
        }
        return count;
    }

    private static String mobsNear() {
        return "zombis=" + nearby("minecraft:zombie", 48) + " husks=" + nearby("minecraft:husk", 48)
                + " esqueletos=" + nearby("minecraft:skeleton", 48) + " strays=" + nearby("minecraft:stray", 48)
                + " arañas=" + nearby("minecraft:spider", 48) + " pokémon=" + nearby("cobblemon:pokemon", 48);
    }

    private static double[] chestPos;

    private void scriptChests() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("caricraft desafio nivel 6");
        });
        then(60, () -> cmd("caricraft desafio cofre emboscada"));
        then(40, () -> {
            log("COFRES tras crear: " + chests().stream().map(c -> c.kind() + "@" + (int) c.x() + "," + (int) c.y() + "," + (int) c.z()
                    + " oleadas=" + c.waves() + " nivel=" + c.level()).toList());
            logNotices();
        });
        page(PhonePage.CHALLENGE, 0);
        then(20, () -> phone().mouseScrolled(0, 0, 0, -6));
        shot("c01_app_cofre");
        closePhone();
        then(5, () -> {
            var chest = chests().getFirst();
            chestPos = new double[]{chest.x(), chest.y(), chest.z()};
            cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f 135 15", chest.x() + 5, chest.y(), chest.z() + 5));
        });
        then(80, () -> {
            log("COFRE emboscada empezada: " + chests().stream().map(c -> "combate=" + c.fighting() + " oleada=" + c.wave()).toList()
                    + " · " + mobsNear());
            logNotices();
        });
        shot("c02_emboscada");
        for (int i = 1; i <= 4; i++) {
            int n = i;
            then(20, () -> cmd("kill @e[tag=caricraft_ambush]"));
            then(100, () -> {
                log("COFRE tras matar " + n + ": " + chests().stream().map(c -> "oleada=" + c.wave() + "/" + c.waves()).toList()
                        + " · " + mobsNear());
                logNotices();
            });
        }
        then(10, () -> {
            cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f -135 30", chestPos[0] + 1.5, chestPos[1], chestPos[2] + 1.5));
        });
        then(30, () -> {
            var mc = Minecraft.getInstance();
            var pos = net.minecraft.core.BlockPos.containing(chestPos[0], chestPos[1], chestPos[2]);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
        });
        then(30, () -> {
            var menu = Minecraft.getInstance().player.containerMenu;
            java.util.List<String> items = new java.util.ArrayList<>();
            for (int i = 0; i < Math.min(27, menu.slots.size()); i++) {
                var stack = menu.slots.get(i).getItem();
                if (!stack.isEmpty()) {
                    items.add(stack.getCount() + "x" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())
                            + (stack.isEnchanted() ? "(encantado)" : ""));
                }
            }
            log("COFRE botín: " + items);
        });
        shot("c03_botin");
        then(5, () -> Minecraft.getInstance().setScreen(null));

        // Guardián
        then(20, () -> cmd("tp @s 0 -60 0 0 10"));
        then(40, () -> cmd("caricraft desafio cofre guardian"));
        then(40, () -> {
            logNotices();
            var chest = chests().stream().filter(c -> c.kind().equals("GUARDIAN")).findFirst().orElse(null);
            log("COFRE guardián: " + (chest == null ? "-" : chest.guardian() + " nv." + chest.guardianLevel()));
            if (chest != null) {
                chestPos = new double[]{chest.x(), chest.y(), chest.z()};
                cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f -90 15", chest.x() - 7, chest.y(), chest.z()));
            }
        });
        then(80, () -> {
            log("COFRE guardián cerca: " + mobsNear() + " · " + chests().stream().map(c -> "combate=" + c.fighting()).toList());
            logNotices();
        });
        shot("c04_guardian");
        then(5, () -> cmd("kill @e[tag=caricraft_ambush]"));
        then(60, () -> log("COFRE guardián tras matarlo sin combate (debe volver): " + mobsNear()));
        then(5, () -> cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f", chestPos[0] + 150, chestPos[1], chestPos[2])));
        then(520, () -> cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f -90 15", chestPos[0] - 7, chestPos[1], chestPos[2])));
        then(20, () -> log("COFRE guardián al volver (se había retirado; está esperando): " + mobsNear() + " · "
                + chests().stream().map(c -> "combate=" + c.fighting()).toList()));
        then(60, () -> log("COFRE guardián otra vez: " + mobsNear()));
        page(PhonePage.CHALLENGE, 0);
        then(20, () -> phone().mouseScrolled(0, 0, 0, -6));
        shot("c05_app_guardian");
        closePhone();

        // Limpieza al amanecer
        then(5, () -> {
            cmd("tp @s 0 -60 0 0 10");
            cmd("time set 14000");
        });
        then(40, () -> cmd("caricraft desafio iniciar"));
        then(40, () -> {
            for (int i = 0; i < 3; i++) {
                cmd("summon zombie ~" + (i * 2 + 3) + " ~ ~3");
            }
        });
        then(40, () -> log("AMANECER zombis del desafío de noche: " + mobsNear()));
        then(5, () -> cmd("tp @s 600 -60 600"));
        then(40, () -> cmd("time set 23500"));
        then(300, () -> cmd("tp @s 0 -60 0 0 10"));
        then(80, () -> {
            log("AMANECER al volver de día (deben ser 0): " + mobsNear());
            logNotices();
        });
        page(PhonePage.CHALLENGE, 0);
        shot("c06_app_nivel");
        closePhone();

        // Regalo misterioso: dos al día
        then(5, () -> act(PhoneAction.CV_GIFT, ""));
        then(30, QaAutomation::logNotices);
        then(5, () -> act(PhoneAction.CV_GIFT, ""));
        then(30, QaAutomation::logNotices);
        then(5, () -> act(PhoneAction.CV_GIFT, ""));
        then(30, () -> {
            logNotices();
            var cv = snap().cobbleverse();
            log("REGALOS quedan " + cv.giftsLeft() + "/" + cv.giftsPerDay());
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static CobbleCentroScreen cc() {
        return (CobbleCentroScreen) Minecraft.getInstance().screen;
    }

    // ------------------------------------------------------------------ bloque Cobbleverse del dúo (rol D)

    /** Una especie de cada tipo de la caza del día, para simular capturas que cuenten. */
    private static final java.util.Map<String, String> SPECIES_OF_TYPE = java.util.Map.ofEntries(
            java.util.Map.entry("normal", "rattata"), java.util.Map.entry("water", "magikarp"), java.util.Map.entry("grass", "oddish"),
            java.util.Map.entry("bug", "caterpie"), java.util.Map.entry("flying", "pidgey"), java.util.Map.entry("rock", "geodude"),
            java.util.Map.entry("ground", "diglett"), java.util.Map.entry("poison", "ekans"), java.util.Map.entry("electric", "pikachu"),
            java.util.Map.entry("fire", "growlithe"), java.util.Map.entry("fighting", "machop"), java.util.Map.entry("psychic", "abra"));

    private static void logTrashResult() {
        var notice = ClientPhoneState.lastTrashResult();
        log("papelera: " + (notice == null ? "nada" : notice.key() + " " + notice.args()));
    }

    private static void logRecentNotices(int n) {
        var list = new ArrayList<>(ClientPhoneState.notifications());
        for (int i = Math.min(n, list.size()) - 1; i >= 0; i--) {
            var notice = list.get(i);
            log("aviso: " + notice.key() + " " + notice.args());
        }
    }

    private static void logHunt(String label) {
        var hunt = snap().cobbleverse().hunt();
        log("CAZA " + label + ": " + hunt.targets().stream().map(t -> t.kind() + ":" + t.value() + " " + t.progress() + "/" + t.count()
                + (t.done() ? "✔" : "")).toList() + " completa=" + hunt.cleared() + " duo=" + hunt.duoBonus() + " semana="
                + hunt.weekClears() + "/" + hunt.weeklyClears() + " aportes=" + hunt.contrib() + " ₽" + snap().cobbleverse().cobbleDollars()
                + " carins=" + snap().balance());
    }

    private void scriptDuoCobbleverse() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("cobbledollars give @s 50000");
            cmd("pokegive geodude level=18");
            cmd("pokegive pidgey level=12");
            cmd("pokegive magikarp level=8");
        });
        then(40, () -> {
            cmd("caricraft cobbleverse herir");
            cmd("caricraft cobbleverse cap");
        });
        then(60, () -> phone().openCobbleCentro());
        then(40, () -> {
            var cv = snap().cobbleverse();
            log("DUO vista: cap=" + cv.levelCap() + " capSpawns=" + cv.levelCapSpawns() + " heal=" + cv.heal() + " brújula=" + cv.shinyCompass());
        });
        shot("d01_inicio_curar");
        then(5, () -> cc().send(PhoneAction.CV_HEAL, ""));
        then(45, () -> {
            logRecentNotices(1);
            log("CURA después: " + snap().cobbleverse().heal() + " ₽" + snap().cobbleverse().cobbleDollars());
        });
        shot("d02_curado");
        then(5, () -> cc().send(PhoneAction.CV_HEAL, ""));
        then(30, () -> logRecentNotices(1));

        // Caza del día
        then(5, () -> {
            cc().select(CobbleCentroScreen.Tab.HUNT);
            logHunt("inicio");
        });
        shot("d03_caza_inicio");
        then(5, () -> {
            var hunt = snap().cobbleverse().hunt();
            var first = hunt.targets().getFirst();
            cmd("caricraft cobbleverse captura " + species(first));
        });
        then(40, () -> logHunt("una captura"));
        shot("d04_caza_progreso");
        then(5, () -> {
            for (var target : snap().cobbleverse().hunt().targets()) {
                for (int i = target.progress(); i < target.count(); i++) {
                    cmd("caricraft cobbleverse captura " + species(target));
                }
            }
        });
        then(60, () -> {
            logHunt("completa");
            logRecentNotices(6);
        });
        shot("d05_caza_completa");

        // Pokédex del dúo
        then(5, () -> {
            cmd("caricraft cobbleverse captura gible variocolor");
            cmd("caricraft cobbleverse captura magikarp variocolor");
            cmd("caricraft cobbleverse captura mewtwo");
            cmd("caricraft cobbleverse captura dratini");
            cc().select(CobbleCentroScreen.Tab.DEX);
        });
        then(50, () -> {
            var dex = snap().cobbleverse().dex();
            log("DEX: especies=" + dex.species() + " capturas=" + dex.captures() + " shinies=" + dex.shinyList().stream()
                    .map(e -> e.species() + "@" + e.player()).toList() + " legendarios=" + dex.legendList().stream().map(e -> e.species()).toList()
                    + " raras=" + dex.rares().stream().map(e -> e.species() + ":" + e.catchRate()).toList() + " metas="
                    + dex.goals().stream().filter(g -> g.done()).map(g -> g.id()).toList());
            logRecentNotices(5);
        });
        shot("d06_dex");
        then(5, () -> cc().mouseScrolled(0, 0, 0, -12));
        shot("d07_dex_metas");

        // Expedición
        then(5, () -> cc().select(CobbleCentroScreen.Tab.EXPEDITION));
        shot("d08_expedicion_elegir");
        then(5, () -> {
            var geodude = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("geodude")).findFirst().orElseThrow();
            log("EXP mando " + geodude.species() + " nv." + geodude.level() + " a la cueva (paseo, 1 día); ₽" + snap().cobbleverse().cobbleDollars());
            cc().send(PhoneAction.CV_EXP_START, "cave:0", geodude.uuid());
        });
        then(45, () -> {
            logRecentNotices(1);
            log("EXP fuera: " + snap().cobbleverse().expedition().away() + " equipo=" + snap().cobbleverse().party().size());
        });
        shot("d09_expedicion_fuera");
        then(5, () -> cc().send(PhoneAction.CV_EXP_CLAIM, ""));
        then(30, () -> logRecentNotices(1));
        then(5, () -> cmd("caricraft cobbleverse expediciones"));
        then(50, () -> log("EXP lista: " + snap().cobbleverse().expedition().away()));
        shot("d10_expedicion_vuelta");
        then(5, () -> {
            log("EXP antes de recoger: ₽" + snap().cobbleverse().cobbleDollars() + " carbón=" + itemCount("minecraft:coal")
                    + " hierro=" + itemCount("minecraft:raw_iron") + " amatista=" + itemCount("minecraft:amethyst_shard"));
            cc().send(PhoneAction.CV_EXP_CLAIM, "");
        });
        then(45, () -> {
            logRecentNotices(1);
            log("EXP recogida: ₽" + snap().cobbleverse().cobbleDollars() + " monedero=" + snap().balance() + " equipo=" + snap().cobbleverse().party().size()
                    + " hoy=" + snap().cobbleverse().expedition().startedToday());
        });
        shot("d11_expedicion_recogida");

        // Aviso de variocolor con brújula
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("caricraft cobbleverse variocolor gible");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("VARIOCOLOR avisos: " + snap().cobbleverse().shinyAlerts());
        });
        shot("d12_brujula");
        then(5, () -> {
            var player = Minecraft.getInstance().player;
            var alert = snap().cobbleverse().shinyAlerts().getFirst();
            // Mira hacia el sur (yaw 0) para comprobar la flecha.
            log("VARIOCOLOR jugador en " + Math.round(player.getX()) + "," + Math.round(player.getZ()) + " → " + Math.round(alert.x()) + ","
                    + Math.round(alert.z()));
            cmd("tp @s ~ ~ ~ 0 10");
        });
        then(25, () -> {
        });
        shot("d13_brujula_sur");
        then(5, () -> phone().openCobbleCentro());
        then(20, () -> cc().select(CobbleCentroScreen.Tab.HOME));
        shot("d14_aviso_inicio");
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            var alert = snap().cobbleverse().shinyAlerts().getFirst();
            cmd("tp @s " + (alert.x() + 2) + " " + (alert.y() + 1) + " " + alert.z());
        });
        then(30, () -> {
        });
        shot("d15_aqui");
        then(5, () -> cmd("kill @e[type=cobblemon:pokemon,distance=..12]"));
        then(60, () -> log("VARIOCOLOR tras desaparecer: " + snap().cobbleverse().shinyAlerts()));

        // Level cap con RCT: un Pokémon de nivel alto sube el rango de apariciones; el cap las frena.
        then(5, () -> {
            cmd("tp @s 0 -60 0 0 10");
            cmd("pokegive charizard level=70");
        });
        then(1200, () -> cmd("caricraft cobbleverse cap"));
        then(40, () -> {
            phone().openCobbleCentro();
        });
        then(30, () -> cc().select(CobbleCentroScreen.Tab.HOME));
        shot("d16_level_cap");
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ bloque normal (rol R)

    private static void logRoutine(String label) {
        var r = snap().routine();
        if (r == null) {
            log("RUTINA " + label + ": null");
            return;
        }
        log("RUTINA " + label + ": racha=" + r.streak() + " evento=" + r.weekly() + " medallas="
                + r.medals().stream().filter(m -> m.tier() > 0).map(m -> m.id() + ":" + m.tier()).toList()
                + " trofeos=" + r.trophies().size() + " carins=" + snap().balance());
    }

    /** Racha diaria, evento semanal, medallas, vitrina y un jefe del desafío con su trofeo. */
    private void scriptRoutine() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("caricraft desafio nivel 6");
        });
        then(60, () -> {
            logRoutine("inicio");
            act(PhoneAction.ACCEPT_MISSION, "daily_walk");
        });
        travel(22);
        then(40, () -> act(PhoneAction.CLAIM_MISSION, "daily_walk"));
        then(40, () -> {
            logRecentNotices(3);
            logRoutine("tras misión");
        });
        page(PhonePage.HOME, 0);
        shot("r01_inicio_racha");
        then(5, () -> {
            var weekly = snap().routine().weekly();
            cmd("caricraft rutina evento " + (weekly.goal() / 2));
        });
        then(140, () -> {
            logRecentNotices(3);
            logRoutine("mitad del evento");
        });
        then(5, () -> cmd("caricraft rutina evento " + snap().routine().weekly().goal()));
        then(140, () -> {
            logRecentNotices(4);
            logRoutine("evento completo");
            cmd("caricraft rutina");
        });
        page(PhonePage.HOME, 0);
        shot("r02_inicio_evento");
        page(PhonePage.SHOWCASE, 0);
        shot("r03_vitrina");
        // Jefe del desafío
        closePhone();
        then(5, () -> {
            cmd("time set 13500");
            cmd("caricraft desafio iniciar");
        });
        then(60, () -> cmd("caricraft desafio jefe"));
        then(60, () -> {
            logRecentNotices(2);
            var b = snap().challenge().bosses();
            log("JEFE vista: " + b);
        });
        page(PhonePage.CHALLENGE, 0);
        shot("r04_desafio_jefe");
        closePhone();
        then(5, () -> {
            var fight = snap().challenge().bosses().fight();
            if (fight != null) {
                cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f", fight.x() + 9, fight.y() + 1, fight.z() + 9));
            }
        });
        then(10, () -> cmd("tp @s ~ ~ ~ facing entity @e[tag=caricraft_boss,limit=1] eyes"));
        then(30, () -> {
        });
        shot("r05_jefe");
        then(5, () -> cmd("damage @e[tag=caricraft_boss,limit=1] 5000 minecraft:player_attack by @s"));
        then(60, () -> {
            logRecentNotices(3);
            log("JEFE tras derrota: " + snap().challenge().bosses() + " trofeos en inventario=" + itemCount("caricraft:challenge_trophy")
                    + " diamantes en el suelo=" + Minecraft.getInstance().level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    Minecraft.getInstance().player.getBoundingBox().inflate(16)).size());
            logRoutine("final");
        });
        shot("r06_jefe_derrotado");
        page(PhonePage.SHOWCASE, 0);
        then(10, () -> phone().mouseScrolled(0, 0, 0, -20));
        shot("r07_vitrina_trofeo");
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ limpieza del suelo (rol Z)

    private static String groundAt(double x, double z, double radius) {
        var level = Minecraft.getInstance().level;
        var box = new net.minecraft.world.phys.AABB(x - radius, -64, z - radius, x + radius, 320, z + radius);
        var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream()
                .map(e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath()
                        + (e.getItem().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? "(nombre)" : "")).sorted().toList();
        int orbs = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).size();
        int arrows = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, box).size();
        int mobs = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).size();
        return "objetos=" + items + " orbes=" + orbs + " flechas=" + arrows + " mobs=" + mobs;
    }

    private static void summonGround() {
        cmd("summon item 3 -60 3 {Item:{id:\"minecraft:dirt\",count:64},Age:600}");
        cmd("summon item 3 -60 4 {Item:{id:\"minecraft:cobblestone\",count:64},Age:600}");
        cmd("summon item 4 -60 3 {Item:{id:\"minecraft:diamond\",count:1,components:{\"minecraft:custom_name\":'\"Regalo\"'}},Age:600}");
        cmd("summon item 4 -60 4 {Item:{id:\"minecraft:elytra\",count:1},Age:600}");
        cmd("summon item 5 -60 5 {Item:{id:\"minecraft:stick\",count:3},Age:0}");
        cmd("summon experience_orb 3 -60 5 {Value:7}");
        cmd("summon arrow 5 -59 3");
        cmd("summon cow 6 -60 6");
    }

    /** Limpieza del suelo: qué se borra, qué se protege, la zona de una muerte y los avisos de la limpieza automática. */
    private void scriptCleaner() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doImmediateRespawn true");
            cmd("tp @s 0 -60 0 0 30");
            cmd("clear @s");
            cmd("caricraft limpieza");
            summonGround();
        });
        then(60, () -> log("LIMPIEZA antes: " + groundAt(4, 4, 4)));
        then(5, () -> cmd("caricraft limpieza ahora"));
        then(40, () -> {
            log("LIMPIEZA después: " + groundAt(4, 4, 4));
            logRecentNotices(1);
        });
        // Zona de una muerte
        then(5, () -> cmd("tp @s 40 -60 40"));
        then(30, () -> cmd("kill @s"));
        then(40, () -> {
            cmd("tp @s 0 -60 0 0 30");
            cmd("summon item 41 -60 41 {Item:{id:\"minecraft:iron_ingot\",count:20},Age:600}");
            cmd("summon item 60 -60 60 {Item:{id:\"minecraft:gold_ingot\",count:20},Age:600}");
        });
        then(40, () -> log("LIMPIEZA muerte antes: junto a la muerte " + groundAt(41, 41, 3) + " · lejos " + groundAt(60, 60, 3)));
        then(5, () -> cmd("caricraft limpieza ahora"));
        then(40, () -> log("LIMPIEZA muerte después: junto a la muerte " + groundAt(41, 41, 3) + " · lejos " + groundAt(60, 60, 3)));
        // Limpieza automática (en QA cada minuto) con sus avisos
        then(5, () -> {
            summonGround();
            cmd("caricraft limpieza");
        });
        when(() -> Minecraft.getInstance().gui.getChat() != null && ClientPhoneState.notifications().stream()
                .anyMatch(n -> n.key().equals("caricraft.notify.cleaner_soon")), () -> logRecentNotices(1));
        then(560, () -> {
        });
        shot("z01_aviso_limpieza");
        when(() -> ClientPhoneState.notifications().stream().anyMatch(n -> n.key().equals("caricraft.notify.cleaner_done")
                && System.currentTimeMillis() - n.createdAt() < 5000), () -> {
            logRecentNotices(1);
            log("LIMPIEZA automática después: " + groundAt(4, 4, 4));
        });
        shot("z02_limpieza_hecha");
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ hucha, entrenador y mejoras del CobbleCentro (rol H)

    private static void logSavings(String label) {
        log("HUCHA " + label + ": " + snap().savings() + " monedero=" + snap().balance());
    }

    private static String upgrades() {
        return snap().apps().stream().filter(a -> a.id().startsWith("cc_")).map(a -> a.id() + ":" + a.level() + "/" + a.maxLevel()).toList()
                .toString();
    }

    private void scriptSavingsTrainer() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("cobbledollars give @s 50000");
            cmd("pokegive pidgey level=10");
            cmd("pokegive geodude level=18");
            cmd("pokegive magikarp level=8");
        });
        then(60, () -> {
            logSavings("inicio");
            act(PhoneAction.BUY_ITEM, "savings");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.SAVINGS_DEPOSIT, "500");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.SAVINGS_WITHDRAW, "100");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.SAVINGS_WITHDRAW, "9999");
        });
        then(30, () -> {
            logRecentNotices(1);
            logSavings("tras meter 500 y sacar 100");
        });
        page(PhonePage.SAVINGS, 0);
        shot("h01_hucha");
        // Mejoras del CobbleCentro
        then(5, () -> {
            log("MEJORAS antes: " + upgrades());
            act(PhoneAction.BUY_ITEM, "cc_heal");
        });
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_heal"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_heal"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_expedition"));
        then(20, () -> act(PhoneAction.BUY_ITEM, "cc_radar"));
        then(30, () -> {
            logRecentNotices(3);
            log("MEJORAS después: " + upgrades() + " monedero=" + snap().balance());
        });
        then(5, () -> phone().openCobbleCentro());
        then(30, () -> cc().select(CobbleCentroScreen.Tab.WORKSHOP));
        then(20, () -> log("ENTRENADOR vista: " + snap().cobbleverse().trainer() + " equipo=" + snap().cobbleverse().party().stream()
                .map(m -> m.species() + ":" + m.level()).toList()));
        shot("h02_taller");
        then(5, () -> {
            var pidgey = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("pidgey")).findFirst().orElseThrow();
            cc().send(PhoneAction.CV_TRAIN, pidgey.uuid());
        });
        then(30, () -> {
            logRecentNotices(1);
            var pidgey = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("pidgey")).findFirst().orElseThrow();
            cc().send(PhoneAction.CV_TRAIN, pidgey.uuid());
        });
        then(30, () -> {
            logRecentNotices(1);
            log("ENTRENADOR después: " + snap().cobbleverse().trainer() + " equipo=" + snap().cobbleverse().party().stream()
                    .map(m -> m.species() + ":" + m.level()).toList() + " monedero=" + snap().balance());
        });
        shot("h03_entrenado");
        // Dos expediciones a la vez
        then(5, () -> {
            cc().select(CobbleCentroScreen.Tab.EXPEDITION);
            var geodude = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("geodude")).findFirst().orElseThrow();
            cc().send(PhoneAction.CV_EXP_START, "cave:0", geodude.uuid());
        });
        then(30, () -> {
            logRecentNotices(1);
            var magikarp = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("magikarp")).findFirst().orElseThrow();
            cc().send(PhoneAction.CV_EXP_START, "coast:0", magikarp.uuid());
        });
        then(40, () -> {
            logRecentNotices(1);
            var exp = snap().cobbleverse().expedition();
            log("EXPEDICIONES: plazas=" + exp.slots() + " fuera=" + exp.away().stream().map(a -> a.species() + "@" + a.destination()).toList()
                    + " hoy=" + exp.startedToday() + "/" + exp.perDay());
        });
        shot("h04_dos_expediciones");
        then(5, () -> cmd("caricraft cobbleverse expediciones"));
        then(50, () -> cc().send(PhoneAction.CV_EXP_CLAIM, "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("EXPEDICIONES tras recoger la 2.ª: " + snap().cobbleverse().expedition().away().stream().map(a -> a.species()).toList());
        });
        // Centro Pokémon con la mejora a tope: espera de 5 min
        then(5, () -> cmd("caricraft cobbleverse herir"));
        then(20, () -> cc().send(PhoneAction.CV_HEAL, ""));
        then(40, () -> {
            logRecentNotices(1);
            var heal = snap().cobbleverse().heal();
            log("CURA con mejora: espera " + Math.round((heal.readyAt() - snap().serverTime()) / 60000.0) + " min");
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ libro de misiones de FTB Quests (rol Q)

    /** Papelera (rol U): teclas, todos los de un tipo, ratón, recuperar, protegidos, moneda, tope y mochila de Sophisticated. */
    private void scriptTrash() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("effect give @s minecraft:resistance infinite 255 true");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 -60 0 -90 15");
            cmd("clear @s");
            cmd("give @s minecraft:netherrack 640");
            cmd("give @s minecraft:dirt 320");
            cmd("give @s minecraft:diamond 3");
            cmd("give @s sophisticatedbackpacks:backpack");
        });
        then(30, () -> act(PhoneAction.REQUEST_SNAPSHOT, ""));
        when(() -> snap() != null && snap().trash() != null, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            log("PAPELERA inicio: " + snap().trash() + " monedero=" + snap().balance());
        });
        shot("u01_inventario_papelera");
        // Supr sobre el Netherrack (tecla de verdad, con el hueco «bajo el ratón»).
        then(10, () -> pressTrashOn("minecraft:netherrack"));
        then(30, () -> {
            logTrashResult();
            log("PAPELERA tras Supr: netherrack=" + inventoryCount("minecraft:netherrack") + " monedero=" + snap().balance()
                    + " último=" + snap().trash().lastItem() + " x" + snap().trash().lastCount());
        });
        // Recuperar (como el clic en el hueco vacío de ratón): vuelve el Netherrack y se devuelven los Carins.
        then(10, () -> act(PhoneAction.TRASH_UNDO, ""));
        then(30, () -> {
            logTrashResult();
            log("PAPELERA tras recuperar: netherrack=" + inventoryCount("minecraft:netherrack") + " monedero=" + snap().balance());
        });
        // Todos los de ese tipo (Mayús+Supr): las 10 pilas de Netherrack de una vez.
        then(10, () -> {
            var slot = slotWith(menuScreen(), "minecraft:netherrack", true);
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.TRASH_SLOT, menuScreen().getMenu().containerId + ":" + slot.index, "all"));
        });
        then(15, () -> { });
        shot("u01b_venta_barra");
        then(30, () -> {
            logTrashResult();
            log("PAPELERA tras Mayús+Supr: netherrack=" + inventoryCount("minecraft:netherrack") + " monedero=" + snap().balance());
        });
        // Diamantes en el ratón y clic en la papelera: se tiran sin cobrar (no son basura).
        then(10, () -> {
            var screen = menuScreen();
            var slot = slotWith(screen, "minecraft:diamond", true);
            Minecraft.getInstance().gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slot.index, 0,
                    net.minecraft.world.inventory.ClickType.PICKUP, Minecraft.getInstance().player);
        });
        then(10, () -> act(PhoneAction.TRASH_CURSOR, String.valueOf(menuScreen().getMenu().containerId)));
        then(30, () -> {
            logTrashResult();
            log("PAPELERA ratón: diamantes=" + inventoryCount("minecraft:diamond") + " monedero=" + snap().balance());
        });
        then(10, () -> act(PhoneAction.TRASH_UNDO, ""));
        then(30, () -> {
            logTrashResult();
            log("PAPELERA diamantes recuperados=" + inventoryCount("minecraft:diamond"));
        });
        // El CariPhone no se puede tirar.
        then(10, () -> pressTrashOn("caricraft:cariphone"));
        then(30, () -> logTrashResult());
        // Moneda: CobbleDollars.
        then(10, () -> cmd("caricraft papelera moneda cobbledollars"));
        then(20, () -> pressTrashOn("minecraft:dirt"));
        then(30, () -> {
            logTrashResult();
            var cv = snap().cobbleverse();
            log("PAPELERA en ₽: tierra=" + inventoryCount("minecraft:dirt") + " ₽=" + (cv == null ? "?" : cv.cobbleDollars())
                    + " monedero=" + snap().balance() + " vista=" + snap().trash());
        });
        then(10, () -> cmd("caricraft papelera moneda carins"));
        // Tope (10 Carins en este rol): mucha piedra de golpe.
        then(10, () -> cmd("give @s minecraft:cobblestone 1024"));
        then(20, () -> {
            var slot = slotWith(menuScreen(), "minecraft:cobblestone", true);
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.TRASH_SLOT, menuScreen().getMenu().containerId + ":" + slot.index, "all"));
        });
        then(30, () -> {
            logTrashResult();
            log("PAPELERA tope: piedra=" + inventoryCount("minecraft:cobblestone") + " monedero=" + snap().balance() + " vista=" + snap().trash());
        });
        then(10, () -> cmd("caricraft papelera"));
        // Mochila de Sophisticated Backpacks: meter tierra y tirarla desde la mochila con Supr.
        then(20, () -> {
            cmd("give @s minecraft:dirt 192");
            Minecraft.getInstance().setScreen(null);
        });
        then(20, () -> {
            cmd("item replace entity @s hotbar.8 with sophisticatedbackpacks:backpack");
            Minecraft.getInstance().player.getInventory().selected = 8;
        });
        then(20, () -> Minecraft.getInstance().gameMode.useItem(Minecraft.getInstance().player, net.minecraft.world.InteractionHand.MAIN_HAND));
        then(40, () -> {
            var screen = Minecraft.getInstance().screen;
            log("MOCHILA pantalla=" + (screen == null ? "null" : screen.getClass().getName()));
            if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c) {
                var slot = slotWith(c, "minecraft:dirt", true);
                if (slot != null) {
                    Minecraft.getInstance().gameMode.handleInventoryMouseClick(c.getMenu().containerId, slot.index, 0,
                            net.minecraft.world.inventory.ClickType.QUICK_MOVE, Minecraft.getInstance().player);
                }
            }
        });
        then(20, () -> {
            var screen = Minecraft.getInstance().screen;
            if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c) {
                var inBackpack = slotWith(c, "minecraft:dirt", false);
                log("MOCHILA tierra en la mochila: " + (inBackpack == null ? "no" : inBackpack.getItem().getCount() + " en el hueco " + inBackpack.index));
                if (inBackpack != null) {
                    ((com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor) c).caricraft$setHoveredSlot(inBackpack);
                    pressDelete();
                }
            }
        });
        shot("u02_mochila");
        then(30, () -> {
            logTrashResult();
            var screen = Minecraft.getInstance().screen;
            if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c) {
                log("MOCHILA tras Supr: tierra en la mochila=" + (slotWith(c, "minecraft:dirt", false) == null ? "0" : "sigue"));
            }
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        then(10, () -> {
            // Ratón encima de la papelera para la captura del tooltip.
            var screen = menuScreen();
            var a = (com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor) screen;
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            moveMouse((a.caricraft$leftPos() - 15) * scale, (a.caricraft$topPos() + a.caricraft$imageHeight() - 15) * scale);
        });
        shot("u03_tooltip");
        then(20, () -> Minecraft.getInstance().stop());
    }

    /**
     * Mueve el ratón «de mentira»: con xvfb, GLFW no avisa al juego. Los dos primeros campos double de MouseHandler
     * son su posición (xpos, ypos); se buscan por tipo porque en producción los nombres están ofuscados.
     */
    private static void moveMouse(double x, double y) {
        try {
            var handler = Minecraft.getInstance().mouseHandler;
            int found = 0;
            for (var field : handler.getClass().getDeclaredFields()) {
                if (field.getType() == double.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    field.setDouble(handler, found == 0 ? x : y);
                    if (++found == 2) {
                        break;
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            log("no se pudo mover el ratón: " + e);
        }
    }

    /** Ordenar inventario (rol O): el del jugador y un cofre, con el botón, el clic central y sin tocar la barra rápida. */
    private void scriptSort() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 -90 15");
            cmd("clear @s");
            // Desordenado a propósito (inventory.N es el hueco 9 + N).
            cmd("item replace entity @s inventory.3 with minecraft:dirt 10");
            cmd("item replace entity @s inventory.20 with minecraft:dirt 30");
            cmd("item replace entity @s inventory.7 with minecraft:cobblestone 64");
            cmd("item replace entity @s inventory.25 with minecraft:cobblestone 5");
            cmd("item replace entity @s inventory.15 with minecraft:diamond_sword");
            cmd("item replace entity @s inventory.11 with minecraft:bread 5");
            cmd("item replace entity @s inventory.18 with minecraft:oak_log 12");
            cmd("item replace entity @s inventory.26 with minecraft:diamond 3");
            cmd("item replace entity @s inventory.2 with minecraft:dirt 50");
            cmd("item replace entity @s hotbar.4 with minecraft:torch 7");
        });
        then(30, () -> act(PhoneAction.REQUEST_SNAPSHOT, ""));
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            logInventory("ORDEN antes");
        });
        shot("o01_inventario_desordenado");
        then(10, () -> {
            var screen = menuScreen();
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.SORT_INVENTORY, screen.getMenu().containerId + ":9", ""));
        });
        then(20, () -> logInventory("ORDEN después"));
        then(5, () -> {
            // Ratón sobre el botón de ordenar para la captura del tooltip.
            var a = (com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor) menuScreen();
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            moveMouse((a.caricraft$leftPos() + 8 + 8 * 18 + 16 - 5) * scale, (a.caricraft$topPos() + 84 - 7) * scale);
        });
        shot("o02_inventario_ordenado");
        // Con algo en el ratón no se ordena.
        then(10, () -> {
            var screen = menuScreen();
            var slot = slotWith(screen, "minecraft:diamond", true);
            Minecraft.getInstance().gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slot.index, 0,
                    net.minecraft.world.inventory.ClickType.PICKUP, Minecraft.getInstance().player);
        });
        then(10, () -> ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.SORT_INVENTORY, menuScreen().getMenu().containerId + ":9", "")));
        then(20, () -> {
            logTrashResult();
            var screen = menuScreen();
            Minecraft.getInstance().gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 35, 0,
                    net.minecraft.world.inventory.ClickType.PICKUP, Minecraft.getInstance().player);
        });
        // Un cofre desordenado.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("setblock 2 -60 0 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:sand\",count:20},{Slot:5b,id:\"minecraft:iron_ingot\",count:7},"
                    + "{Slot:9b,id:\"minecraft:sand\",count:50},{Slot:13b,id:\"minecraft:apple\",count:3},{Slot:21b,id:\"minecraft:iron_ingot\",count:60},"
                    + "{Slot:26b,id:\"minecraft:stone_bricks\",count:9}]}");
        });
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(2.5, -59.5, 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(2, -60, 0), false));
        });
        then(20, () -> {
            var screen = Minecraft.getInstance().screen;
            log("ORDEN cofre pantalla=" + (screen == null ? "null" : screen.getClass().getSimpleName()));
            logChest("ORDEN cofre antes");
        });
        shot("o03_cofre_desordenado");
        then(10, () -> ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.SORT_INVENTORY, menuScreen().getMenu().containerId + ":0", "")));
        then(20, () -> logChest("ORDEN cofre después"));
        shot("o04_cofre_ordenado");
        then(20, () -> Minecraft.getInstance().stop());
    }

    /**
     * Taller (rol E): Infusor con estanterías, libros, Reparación como especial (libro y sin estanterías), límite por
     * estanterías, clic derecho con el móvil y Desencantador.
     */
    private void scriptWorkshop() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 -90 15");
            cmd("clear @s");
            cmd("xp set @s 100 levels");
            cmd("give @s minecraft:diamond_sword");
            cmd("give @s minecraft:iron_pickaxe");
            cmd("give @s minecraft:book 4");
            cmd("give @s minecraft:lapis_lazuli 64");
            cmd("give @s minecraft:diamond_helmet[enchantments={levels:{\"minecraft:protection\":2,\"minecraft:unbreaking\":2}}]");
            cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:sharpness\":3,\"minecraft:mending\":1}}]");
            // Mesa con estanterías alrededor (anillo a 2 bloques, con aire entre medias) y un afilador.
            cmd("fill 1 -60 -2 5 -59 2 minecraft:bookshelf");
            cmd("fill 2 -60 -1 4 -59 1 minecraft:air");
            cmd("setblock 3 -60 0 minecraft:enchanting_table");
            cmd("setblock -3 -60 0 minecraft:grindstone[face=floor]");
        });
        then(40, () -> act(PhoneAction.REQUEST_SNAPSHOT, ""));
        then(20, () -> {
            var v = snap().workshop();
            log("TALLER vista: mesa=" + v.table() + " estanterías=" + v.shelves() + " afilador=" + v.grindstone() + " xp=" + v.xpLevel()
                    + " lapis=" + v.lapis() + " libros=" + v.books() + " objetos=" + v.items().size());
            var lock = v.infuserLock();
            log("TALLER candado: " + (lock == null ? "abierto" : lock.tier() + " nivel " + lock.level() + " (ahora " + lock.tierNow()
                    + " nivel " + lock.levelNow() + ")"));
            PhoneScreen screen = new PhoneScreen();
            screen.openWorkshop("infuser");
            Minecraft.getInstance().setScreen(screen);
            // Con el Infusor cerrado, el servidor lo rechaza.
            act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:diamond_sword")), "minecraft:sharpness|5");
        });
        shot("n00_infusor_bloqueado");
        then(10, () -> {
            logRecentNotices(1);
            log("TALLER espada sin abrir: " + enchants("minecraft:diamond_sword"));
            cmd("caricraft desafio categoria infierno");
            cmd("caricraft desafio nivel 10");
            cmd("caricraft desafio gracia 20");
        });
        then(40, () -> act(PhoneAction.REQUEST_SNAPSHOT, ""));
        then(20, () -> log("TALLER candado tras nivel 10 en el Infierno: " + (snap().workshop().infuserLock() == null ? "abierto" : "cerrado")));
        shot("n01_infusor_lista");
        then(10, () -> phone().workshopSlot = slotOf("minecraft:diamond_sword"));
        then(5, () -> phone().scrollTo(60));
        shot("n02_infusor_espada");
        then(10, () -> act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:diamond_sword")), "minecraft:sharpness|5"));
        then(30, () -> {
            logTrashResult();
            logRecentNotices(1);
            log("TALLER espada: " + enchants("minecraft:diamond_sword") + " xp=" + Minecraft.getInstance().player.experienceLevel
                    + " lapis=" + itemCount("minecraft:lapis_lazuli"));
            act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:book")), "minecraft:efficiency|5");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER libro: libros=" + itemCount("minecraft:book") + " encantados=" + enchants("minecraft:enchanted_book"));
            act(PhoneAction.REQUEST_SNAPSHOT, "");
        });
        // Reparación: especial, arriba de la lista del libro.
        then(20, () -> {
            for (var item : snap().workshop().items()) {
                if (item.item().equals("minecraft:book") || item.item().equals("minecraft:iron_pickaxe")) {
                    var first = item.options().isEmpty() ? null : item.options().get(0);
                    log("TALLER " + item.item() + " primera opción: " + (first == null ? "ninguna" : first.id() + " especial=" + first.special()
                            + " permitido=" + first.allowed()) + " especiales=" + item.options().stream().filter(o -> o.special()).count()
                            + " multiplicador=" + snap().workshop().specialMultiplier() + " estanterías=" + snap().workshop().specialShelves());
                }
            }
            phone().workshopSlot = slotOf("minecraft:book");
        });
        then(80, () -> phone().scrollTo(150));
        shot("n02b_infusor_reparacion");
        then(10, () -> {
            log("TALLER antes de Reparación: xp=" + Minecraft.getInstance().player.experienceLevel + " lapis=" + itemCount("minecraft:lapis_lazuli"));
            act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:book")), "minecraft:mending|1");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER libro de Reparación: libros=" + itemCount("minecraft:book") + " encantados=" + enchants("minecraft:enchanted_book")
                    + " xp=" + Minecraft.getInstance().player.experienceLevel + " lapis=" + itemCount("minecraft:lapis_lazuli"));
            // Sin estanterías, solo nivel I y nada de especiales.
            cmd("fill 1 -60 -2 5 -59 2 minecraft:air");
            cmd("setblock 3 -60 0 minecraft:enchanting_table");
        });
        then(20, () -> act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:iron_pickaxe")), "minecraft:mending|1"));
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER pico tras Reparación sin estanterías: " + enchants("minecraft:iron_pickaxe"));
        });
        then(20, () -> act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:iron_pickaxe")), "minecraft:unbreaking|3"));
        then(30, () -> {
            logRecentNotices(1);
            act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:iron_pickaxe")), "minecraft:unbreaking|1");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER pico: " + enchants("minecraft:iron_pickaxe") + " xp=" + Minecraft.getInstance().player.experienceLevel);
            // Clic derecho con el CariPhone en la mano sobre el afilador: se abre el Desencantador.
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
            int phoneSlot = -1;
            for (int i = 0; i < 9; i++) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(mc.player.getInventory().getItem(i).getItem()).toString()
                        .equals("caricraft:cariphone")) {
                    phoneSlot = i;
                }
            }
            log("TALLER móvil en la barra rápida: " + phoneSlot);
            if (phoneSlot >= 0) {
                mc.player.getInventory().selected = phoneSlot;
            }
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(-2.5, -59.5, 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(-3, -60, 0), false));
        });
        then(20, () -> {
            var screen = Minecraft.getInstance().screen;
            log("TALLER clic derecho en el afilador: pantalla=" + (screen == null ? "null" : screen.getClass().getSimpleName())
                    + (screen instanceof PhoneScreen p ? " pestaña=" + p.workshopTab : ""));
            if (screen instanceof PhoneScreen p) {
                p.workshopSlot = slotOf("minecraft:diamond_helmet");
            }
        });
        shot("n03_desencantador_casco");
        then(10, () -> act2(PhoneAction.WORKSHOP_DISENCHANT, String.valueOf(slotOf("minecraft:diamond_helmet")), "minecraft:protection"));
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER casco: " + enchants("minecraft:diamond_helmet") + " libros=" + itemCount("minecraft:book")
                    + " encantados=" + enchants("minecraft:enchanted_book"));
            act2(PhoneAction.WORKSHOP_DISENCHANT, String.valueOf(slotOfEnchantedBookWith("minecraft:mending")), "minecraft:mending");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("TALLER libro separado: encantados=" + enchants("minecraft:enchanted_book") + " xp=" + Minecraft.getInstance().player.experienceLevel);
            cmd("tp @s 40 -60 0");
        });
        then(30, () -> act2(PhoneAction.WORKSHOP_INFUSE, String.valueOf(slotOf("minecraft:diamond_sword")), "minecraft:looting|3"));
        then(30, () -> logRecentNotices(1));
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Caricraft & Compañía (rol B): aldea, cofre, contratar, confianza, oficios, trabajo, seguir, guardia y despedir. */
    private void scriptCompany() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("effect give @s minecraft:resistance infinite 255 true");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 -60 0 0 15");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("give @s minecraft:diamond 6");
            // Campo de trigo maduro, cofre y unas manzanas tiradas.
            cmd("fill -7 -61 3 -3 -61 7 minecraft:farmland");
            cmd("fill -7 -60 3 -3 -60 7 minecraft:wheat[age=7]");
            cmd("setblock 4 -60 4 minecraft:chest");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa QA"));
        then(30, () -> {
            logRecentNotices(1);
            // Elegir el cofre con clic derecho del CariPhone.
            Minecraft mc = Minecraft.getInstance();
            for (int i = 0; i < 9; i++) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(mc.player.getInventory().getItem(i).getItem()).toString()
                        .equals("caricraft:cariphone")) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(4.5, -59.5, 4.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(4, -60, 4), false));
        });
        then(20, () -> {
            logRecentNotices(1);
            log("COMPAÑIA pantalla tras clic en el cofre=" + (Minecraft.getInstance().screen == null ? "ninguna" : Minecraft.getInstance().screen.getClass().getSimpleName()));
            Minecraft.getInstance().setScreen(null);
            cmd("caricraft compania contratar");
        });
        then(25, () -> {
            logRecentNotices(1);
            cmd("caricraft compania contratar");
        });
        then(25, () -> {
            logRecentNotices(1);
            cmd("caricraft compania contratar");
        });
        then(30, () -> {
            logRecentNotices(1);
            var v = snap().company();
            log("COMPAÑIA aldea=" + (v.village() == null ? "-" : v.village().name() + " cofre=" + v.village().chest()) + " compañeros="
                    + v.companions().stream().map(c -> c.name() + "(" + (c.female() ? "f" : "m") + ", " + c.hearts() + "♥)").toList()
                    + " monedero=" + snap().balance());
            // Hablar con el primero: +3 corazones (aún no basta para un oficio).
            act(PhoneAction.COMPANY_TALK, v.companions().get(0).id());
        });
        then(25, () -> {
            logRecentNotices(1);
            act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(0).id(), "farmer");
        });
        then(25, () -> {
            logRecentNotices(1);
            // Regalar un diamante a cada uno (clic derecho con el diamante en la mano).
            Minecraft mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 0;
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getItem(i).is(net.minecraft.world.item.Items.DIAMOND)) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        for (int n = 0; n < 6; n++) {
            final int index = n % 3;
            // Se le acerca (el clic derecho llega a pocos bloques) y se le regala un diamante; dos por cabeza.
            then(15, () -> {
                var list = snap().company().companions();
                if (index < list.size()) {
                    cmd("tp " + list.get(index).id() + " 1.5 -60 1.5");
                }
                cmd("tp @s 0 -60 0");
            });
            then(15, () -> {
                Minecraft mc = Minecraft.getInstance();
                var target = companion(index);
                if (target != null) {
                    mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
                    mc.gameMode.interact(mc.player, target, net.minecraft.world.InteractionHand.MAIN_HAND);
                } else {
                    log("COMPAÑIA no se ve al compañero " + index);
                }
            });
            then(15, () -> logRecentNotices(1));
        }
        then(20, () -> {
            var list = snap().company().companions();
            log("COMPAÑIA corazones tras los regalos=" + list.stream().map(c -> c.name() + "=" + c.hearts()).toList());
            act2(PhoneAction.COMPANY_JOB, list.get(0).id(), "farmer");
        });
        then(20, () -> act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(1).id(), "gatherer"));
        then(20, () -> act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(2).id(), "guard"));
        then(20, () -> {
            log("COMPAÑIA oficios=" + snap().company().companions().stream().map(c -> c.name() + "=" + c.profession()).toList());
            cmd("summon item 6 -59 -6 {Item:{id:\"minecraft:apple\",count:5}}");
            cmd("summon item -4 -59 -8 {Item:{id:\"minecraft:bone\",count:3}}");
            cmd("tp @s 0 -59 -12 0 20");
        });
        shot("b01_aldea_compañeros");
        then(10, () -> {
            PhoneScreen screen = new PhoneScreen();
            screen.openPage(PhonePage.COMPANY);
            Minecraft.getInstance().setScreen(screen);
        });
        shot("b02_app_compañia");
        then(5, () -> phone().scrollTo(160));
        shot("b03_app_fichas");
        then(10, () -> Minecraft.getInstance().setScreen(null));
        // Un minuto de trabajo.
        then(1200, () -> {
            cmd("data get block 4 -60 4 Items");
            for (var c : snap().company().companions()) {
                cmd("data get entity " + c.id() + " CaricraftInventory");
            }
            cmd("execute if block -5 -60 5 minecraft:wheat[age=0] run say trigo replantado");
            var list = snap().company().companions();
            log("COMPAÑIA tras un minuto=" + list.stream().map(c -> c.name() + " " + c.profession() + " a " + c.distance()).toList());
        });
        shot("b04_trabajando");
        // El guardia nos sigue y defiende de un zombi.
        then(20, () -> act(PhoneAction.COMPANY_FOLLOW, snap().company().companions().get(2).id()));
        then(20, () -> cmd("tp @s 0 -60 -30"));
        then(200, () -> {
            var guard = snap().company().companions().get(2);
            log("COMPAÑIA guardia sigue=" + guard.followingMe() + " a " + guard.distance() + " bloques");
            // De noche, para que el zombi no arda: lo tiene que derrotar el guardia.
            cmd("time set 18000");
            cmd("summon minecraft:zombie 3 -60 -30");
        });
        then(300, () -> cmd("execute if entity @e[type=minecraft:zombie] run say zombi vivo"));
        then(10, () -> cmd("execute unless entity @e[type=minecraft:zombie] run say zombi derrotado"));
        shot("b05_guardia");
        // Despedir al segundo.
        then(20, () -> act(PhoneAction.COMPANY_DISMISS, snap().company().companions().get(1).id()));
        then(30, () -> {
            logRecentNotices(1);
            log("COMPAÑIA tras despedir=" + snap().company().companions().stream().map(c -> c.name()).toList());
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** El compañero número {@code index} de la app, si está cargado cerca. */
    private static net.minecraft.world.entity.Entity companion(int index) {
        var list = snap().company().companions();
        if (index >= list.size()) {
            return null;
        }
        java.util.UUID id = java.util.UUID.fromString(list.get(index).id());
        for (var entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity.getUUID().equals(id)) {
                return entity;
            }
        }
        return null;
    }

    private static void act2(PhoneAction action, String arg1, String arg2) {
        ClientPlayNetworking.send(new PhoneActionPayload(action, arg1, arg2));
    }

    private static int slotOf(String itemId) {
        var inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(inventory.getItem(i).getItem()).toString().equals(itemId)) {
                return i;
            }
        }
        return -1;
    }

    private static int slotOfEnchantedBookWith(String enchantment) {
        var inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < 36; i++) {
            var stack = inventory.getItem(i);
            if (stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)
                    && net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
                    .anyMatch(h -> h.getRegisteredName().equals(enchantment))) {
                return i;
            }
        }
        return -1;
    }

    /** Encantamientos de todos los objetos de ese tipo: «[sharpness=5] [efficiency=5]». */
    private static String enchants(String itemId) {
        var inventory = Minecraft.getInstance().player.getInventory();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 36; i++) {
            var stack = inventory.getItem(i);
            if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
                continue;
            }
            sb.append(" [");
            var e = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack);
            for (var entry : e.entrySet()) {
                sb.append(entry.getKey().getRegisteredName().replace("minecraft:", "")).append("=").append(entry.getIntValue()).append(" ");
            }
            sb.append("]");
        }
        return sb.toString();
    }

    private static void logInventory(String label) {
        var inventory = Minecraft.getInstance().player.getInventory();
        StringBuilder sb = new StringBuilder(label).append(":");
        for (int i = 0; i < 36; i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                sb.append(" [").append(i).append("] ").append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                        .append("×").append(stack.getCount());
            }
        }
        log(sb.toString());
    }

    private static void logChest(String label) {
        if (!(Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen)) {
            return;
        }
        StringBuilder sb = new StringBuilder(label).append(":");
        for (var slot : screen.getMenu().slots) {
            if (!(slot.container instanceof net.minecraft.world.entity.player.Inventory) && slot.hasItem()) {
                sb.append(" [").append(slot.index).append("] ")
                        .append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).getPath())
                        .append("×").append(slot.getItem().getCount());
            }
        }
        log(sb.toString());
    }

    private static net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> menuScreen() {
        return (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) Minecraft.getInstance().screen;
    }

    /** Primer hueco del menú con ese objeto: del inventario del jugador ({@code player}) o de otro contenedor. */
    private static net.minecraft.world.inventory.Slot slotWith(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen,
                                                               String itemId, boolean player) {
        for (var slot : screen.getMenu().slots) {
            boolean isPlayer = slot.container instanceof net.minecraft.world.entity.player.Inventory;
            if (isPlayer == player && slot.hasItem()
                    && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString().equals(itemId)) {
                return slot;
            }
        }
        return null;
    }

    /** Pone el «ratón» sobre el hueco con ese objeto y pulsa Supr como lo haría el teclado. */
    private static void pressTrashOn(String itemId) {
        var screen = menuScreen();
        var slot = slotWith(screen, itemId, true);
        if (slot == null) {
            log("PAPELERA: no hay " + itemId);
            return;
        }
        ((com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor) screen).caricraft$setHoveredSlot(slot);
        pressDelete();
    }

    private static void pressDelete() {
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().getWindow();
        int scancode = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE);
        mc.keyboardHandler.keyPress(window, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE, scancode, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0);
        mc.keyboardHandler.keyPress(window, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE, scancode, org.lwjgl.glfw.GLFW.GLFW_RELEASE, 0);
    }

    /** Álbum sin límite y paginado, y pool grande del intercambio prodigioso (rol F). */
    private void scriptPhotosWonder() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 120 0 -90 15");
            cmd("carins give @s 5000");
        });
        then(40, () -> act(PhoneAction.BUY_ITEM, "carilens"));
        // 14 fotos: más de una página (12 por página).
        for (int i = 1; i <= 14; i++) {
            final int n = i;
            then(15, () -> {
                Minecraft.getInstance().setScreen(null);
                cmd("tp @s " + (n * 7) + " 120 " + (n * 3) + " " + (n * 25) + " 10");
            });
            then(25, () -> phone().takePhoto());
            when(com.chicoestudioso.caricraft.client.ClientPhotos::hasPending, () ->
                    com.chicoestudioso.caricraft.client.ClientPhotos.uploadPending("Foto " + n));
            when(() -> snap() != null && snap().lens() != null && snap().lens().total() >= n, () -> {
            });
        }
        then(10, () -> {
            var lens = snap().lens();
            log("ALBUM total=" + lens.total() + " capacidad=" + lens.capacity() + " página=" + (lens.page() + 1) + "/" + lens.pages()
                    + " en esta página=" + lens.photos().size() + " primera=" + lens.photos().getFirst().caption());
        });
        page(PhonePage.CARILENS, 0);
        then(40, () -> {
        });
        then(5, () -> phone().scrollTo(400));
        shot("f01_album_pagina1");
        then(10, () -> act(PhoneAction.PHOTO_PAGE, "1"));
        then(20, () -> {
            var lens = snap().lens();
            log("ALBUM tras pasar página: página=" + (lens.page() + 1) + "/" + lens.pages() + " en esta página=" + lens.photos().size()
                    + " fotos=" + lens.photos().stream().map(PhoneSnapshot.PhotoView::caption).toList());
        });
        then(40, () -> phone().scrollTo(0));
        shot("f02_album_pagina2");
        closePhone();
        // Intercambio prodigioso: 6 seguidos con Pokémon de niveles distintos (el equipo cabe en 6).
        int[] levels = {5, 10, 18, 28, 40, 60};
        for (int i = 0; i < levels.length; i++) {
            final int level = levels[i];
            then(20, () -> cmd("pokegive magikarp level=" + level));
            // Fuerza un snapshot nuevo (pokegive no lo manda): pedir la página 0 del álbum lo hace.
            then(20, () -> act(PhoneAction.PHOTO_PAGE, "0"));
            then(30, () -> {
                var mon = snap().cobbleverse().party().stream().filter(m -> m.species().endsWith("magikarp") && m.level() == level)
                        .findFirst().orElse(null);
                if (mon != null) {
                    act(PhoneAction.CV_WONDER, mon.uuid());
                } else {
                    log("PRODIGIOSO: no encuentro el Magikarp de nivel " + level);
                }
            });
            then(40, () -> {
                var w = snap().cobbleverse().lastWonder();
                log("PRODIGIOSO Nv." + level + " -> " + (w == null ? "-" : w.species() + " Nv." + w.level() + (w.shiny() ? " shiny" : "")
                        + " de '" + w.from() + "'"));
            });
        }
        then(20, () -> cmd("caricraft cobbleverse prueba"));
        then(200, () -> {
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Categorías del desafío (rol J): gracia, superficie, Infierno y Fin, con la vida y los efectos de los mobs. */
    private void scriptTiers() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 200 0 0 15");
            cmd("fill -6 199 -3 6 199 12 minecraft:grass_block");
            cmd("caricraft desafio nivel 8");
            cmd("caricraft desafio gracia 0");
        });
        then(40, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(20, () -> cmd("time set 14000"));
        then(40, () -> log("TIER inicio: " + snap().challenge().tier()));
        // Que se vayan los avisos (medalla, inicio de la noche) antes de la captura.
        then(120, () -> {
        });
        page(PhonePage.CHALLENGE, 0);
        then(5, () -> phone().scrollTo(125));
        shot("j01_gracia");
        closePhone();
        measure("gracia, nivel 8");
        then(10, () -> cmd("caricraft desafio gracia 10"));
        measure("superficie sin gracia, nivel 8");
        // Al Nether: la categoría sube sola y sale el título.
        then(10, () -> cmd("execute in minecraft:the_nether run tp @s 0 120 0"));
        // El título sale cuando termina de cargar la dimensión.
        when(() -> Minecraft.getInstance().screen == null && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.dimension() == net.minecraft.world.level.Level.NETHER, () -> {
        });
        then(15, () -> {
        });
        shot("j02_titulo_infierno");
        then(60, () -> cmd("execute in minecraft:overworld run tp @s 0 200 0 0 15"));
        then(40, () -> log("TIER tras el Nether: " + snap().challenge().tier()));
        measure("Infierno, nivel 8");
        page(PhonePage.CHALLENGE, 0);
        then(5, () -> phone().scrollTo(125));
        shot("j03_infierno");
        closePhone();
        then(10, () -> cmd("execute in minecraft:the_end run tp @s 0 120 0"));
        when(() -> Minecraft.getInstance().screen == null && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.dimension() == net.minecraft.world.level.Level.END, () -> {
        });
        then(15, () -> {
        });
        shot("j04_titulo_fin");
        then(60, () -> cmd("execute in minecraft:overworld run tp @s 0 200 0 0 15"));
        then(40, () -> log("TIER tras el End: " + snap().challenge().tier()));
        measure("Fin, nivel 8");
        then(10, () -> cmd("caricraft desafio nivel 20"));
        measure("Fin, nivel 20");
        page(PhonePage.CHALLENGE, 0);
        then(5, () -> phone().scrollTo(125));
        shot("j05_fin_nivel_20");
        closePhone();
        // Recompensa en el Fin: el doble de Carins.
        then(10, () -> {
            cmd("kill @e[tag=qa_target]");
            cmd("summon minecraft:zombie ~ ~ ~3 {NoAI:1b}");
        });
        then(20, () -> cmd("damage @e[type=minecraft:zombie,limit=1,sort=nearest] 1000 minecraft:player_attack by @s"));
        then(30, () -> logRecentNotices(2));
        // Volver a la superficie a mano (administración) para comprobar que baja y el techo de fuerza.
        then(10, () -> cmd("caricraft desafio categoria superficie"));
        measure("superficie, nivel 20 (techo 15)");
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Saca un zombi quieto delante y escribe su vida máxima, sus efectos y sus etiquetas (los lee el servidor). */
    private void measure(String label) {
        then(10, () -> {
            cmd("kill @e[tag=qa_target]");
            log("MEDIDA " + label);
        });
        then(10, () -> cmd("summon minecraft:zombie ~ ~ ~4 {NoAI:1b,Rotation:[180f,0f]}"));
        then(20, () -> {
            cmd("attribute @e[type=minecraft:zombie,limit=1,sort=nearest] minecraft:generic.max_health get");
            cmd("data get entity @e[type=minecraft:zombie,limit=1,sort=nearest] active_effects");
            cmd("data get entity @e[type=minecraft:zombie,limit=1,sort=nearest] Tags");
            cmd("data get entity @e[type=minecraft:zombie,limit=1,sort=nearest] ArmorItems");
        });
        then(20, () -> {
        });
    }

    private void scriptElite() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("carins give Dev1 60000");
        });
        // Sin la app: se ve bloqueada y la compra se rechaza.
        then(60, () -> {
            log("ELITE inicio: owned=" + snap().elite().owned() + " monedero=" + snap().balance());
            act(PhoneAction.ELITE_BUY, "granel_hierro");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.BUY_ITEM, "elite");
        });
        // Aunque haya Carins de sobra, faltan las demás apps.
        then(30, () -> {
            logRecentNotices(1);
            snap().apps().stream().filter(app -> app.id().equals("elite"))
                    .forEach(app -> log("ELITE requisitos: estado=" + app.state() + " faltan=" + app.requires()));
        });
        lockedPage("elite");
        shot("e01_bloqueada_faltan_apps");
        then(10, () -> phone().navigate(PhonePage.SHOP));
        shot("e01b_tienda_faltan_apps");
        closePhone();
        // Compra las otras 8 apps de una en una.
        String[] others = {"chronicles", "explorer", "stats", "carilens", "tpduo", "caricamp", "caribox", "savings"};
        for (String app : others) {
            then(25, () -> act(PhoneAction.BUY_ITEM, app));
        }
        then(30, () -> {
            logRecentNotices(1);
            snap().apps().stream().filter(app -> app.id().equals("elite"))
                    .forEach(app -> log("ELITE requisitos tras las apps: estado=" + app.state() + " faltan=" + app.requires()));
            act(PhoneAction.BUY_ITEM, "elite");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("ELITE tras comprar la app: owned=" + snap().elite().owned() + " artículos=" + snap().elite().offers().size()
                    + " monedero=" + snap().balance());
        });
        then(10, () -> {
            PhoneScreen phone = phone();
            phone.navigate(PhonePage.ELITE);
            phone.eliteTab = 0;
        });
        shot("e02_equipo");
        // Superficie: lo del Fin está bloqueado (no cobra); lo de hierro, a la venta.
        then(10, () -> act(PhoneAction.ELITE_BUY, "espada_netherita"));
        then(30, () -> {
            logRecentNotices(1);
            log("ELITE superficie: monedero=" + snap().balance() + " nivel abierto=" + snap().elite().unlockedTier());
            act(PhoneAction.ELITE_BUY, "espada_hierro");
        });
        then(30, () -> {
            logRecentNotices(1);
            phone().scrollTo(700);
        });
        shot("e02b_equipo_bloqueado");
        then(10, () -> cmd("caricraft desafio categoria fin"));
        then(30, () -> {
            log("ELITE tras llegar al Fin: nivel abierto=" + snap().elite().unlockedTier());
            phone().scrollTo(0);
            act(PhoneAction.ELITE_BUY, "espada_netherita");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.ELITE_BUY, "libro_reparacion");
        });
        then(30, () -> {
            logRecentNotices(1);
            act(PhoneAction.ELITE_BUY, "especial_faro");
        });
        then(30, () -> logRecentNotices(1));
        then(10, () -> phone().eliteTab = 1);
        shot("e03_libros");
        then(10, () -> {
            phone().eliteTab = 3;
            act(PhoneAction.ELITE_BUY, "pocion_resistencia_fuego");
        });
        then(30, () -> {
            logRecentNotices(1);
            int potions = 0;
            for (var stack : Minecraft.getInstance().player.getInventory().items) {
                if (stack.has(net.minecraft.core.component.DataComponents.POTION_CONTENTS)) {
                    potions += stack.getCount();
                    log("POCION " + stack.getHoverName().getString());
                }
            }
            log("ELITE pociones en el inventario=" + potions);
            phone().scrollTo(500);
        });
        shot("e04_especiales");

        // Cambio de monedas: esmeraldas y CobbleDollars, en los dos sentidos.
        then(10, () -> cmd("give @s minecraft:emerald 20"));
        then(30, () -> {
            phone().eliteTab = 4;
            log("CAMBIO inicio: " + snap().elite().exchange() + " monedero=" + snap().balance());
        });
        shot("e05_cambio");
        then(5, () -> phone().scrollTo(150));
        shot("e05b_cambio_botones");
        exchange("BUY_EMERALD", 16);
        exchange("SELL_EMERALD", 10);
        exchange("SELL_EMERALD", 64);
        exchange("BUY_COBBLEDOLLARS", 50);
        exchange("SELL_COBBLEDOLLARS", 1);
        // 100 paquetes darían 800 Carins: más que el tope diario que queda.
        exchange("SELL_COBBLEDOLLARS", 100);
        then(10, () -> log("CAMBIO final: " + snap().elite().exchange() + " monedero=" + snap().balance()));
        then(5, () -> phone().scrollTo(150));
        shot("e06_cambio_hecho");
        then(10, () -> {
            var inv = Minecraft.getInstance().player.getInventory();
            log("CAMBIO esmeraldas en el inventario=" + inv.countItem(net.minecraft.world.item.Items.EMERALD));
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void exchange(String direction, int amount) {
        then(30, () -> {
            long before = snap().balance();
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.ELITE_EXCHANGE, direction, String.valueOf(amount)));
            log("CAMBIO " + direction + " " + amount + " (monedero antes=" + before + ")");
        });
        then(30, () -> {
            logRecentNotices(1);
            var x = snap().elite().exchange();
            log("CAMBIO tras " + direction + ": monedero=" + snap().balance() + " esmeraldas=" + x.emeralds() + " ₽=" + x.cobbleDollars()
                    + " hoy=" + x.earnedToday() + "/" + x.dailyCap());
        });
    }

    private void scriptQuests() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
        });
        // El mod ha instalado el libro al arrancar: el estado debe decir «instalado y al día».
        then(40, () -> cmd("caricraft misiones estado"));
        then(40, () -> {
        });
        shot("q01_estado");
        openBook("chapter/bienvenida", "q02_bienvenida");
        // Completa la bienvenida, cobra su premio dos veces (la segunda no paga) y llena el monedero.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("ftbquests change_progress @s complete " + QuestIds.hex("bienvenida/hola"));
        });
        then(20, () -> cmd("caricraft misiones premio Dev1 bienvenida.hola 25"));
        then(20, () -> cmd("caricraft misiones premio Dev1 bienvenida.hola 25"));
        then(10, () -> cmd("carins give @s 200"));
        // v8: funda la aldea (estadística «Aldea fundada») y da objetos de Caritech para sus misiones de inventario.
        then(10, () -> {
            act(PhoneAction.COMPANY_FOUND, "Villa QA");
            cmd("give @s caricraft:cable_copper 8");
            cmd("give @s caricraft:solar_panel 1");
        });
        // El espejo de estadísticas copia cada 5 s: tras él, «Los primeros Carins» ya cuenta 100.
        then(140, () -> {
        });
        openBook("bienvenida/ahorro", "q03_progreso");
        openBook("chapter/kanto", "q04_kanto");
        openBook("chapter/pokemon_kanto", "q05_pokemon_kanto");
        openBook("chapter/iniciales", "q06_iniciales");
        openBook("chapter/piedras", "q07_piedras");
        openBook("chapter/monstruos", "q08_monstruos");
        openBook("chapter/granja", "q09_granja");
        openBook("chapter/muebles", "q10_muebles");
        // v8: capítulos nuevos (Compañía, Caritech, Taller, Paneles y Mini Liga).
        openBook("chapter/aldea", "q20_aldea");
        openBook("chapter/vecinos", "q21_vecinos");
        openBook("chapter/defensa_comercio", "q22_defensa_comercio");
        openBook("chapter/energia", "q23_energia");
        openBook("chapter/maquinas", "q24_maquinas");
        openBook("chapter/taller", "q25_taller");
        openBook("chapter/paneles_liga", "q26_paneles_liga");
        openBook("aldea/fundar", "q27_aldea_fundada");
        // Guía generada: escalera sin texto propio, misión de objeto y la Tienda Élite (depende de «Todas las apps»).
        openBook("combate/derrota_100", "q12_guia_escalera");
        openBook("piedras/water_stone", "q13_guia_objeto");
        openBook("tienda_elite/abierta", "q14_guia_elite");
        // Aviso de misiones completadas sin recoger: completa dos más y lo lanza a mano.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("ftbquests change_progress @s complete " + QuestIds.hex("piedras/water_stone"));
            cmd("ftbquests change_progress @s complete " + QuestIds.hex("kanto/rumbo"));
        });
        then(40, () -> cmd("caricraft misiones recordar"));
        // La barra de acción dura unos 3 s: la captura va justo después.
        then(10, () -> Minecraft.getInstance().getToasts().clear());
        then(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, "q15_aviso_barra.png", mc.getMainRenderTarget(), msg -> System.out.println("[QA] " + msg.getString()));
        });
        then(20, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        shot("q16_aviso_chat");
        closePhone();
        // FTB Quests reescribe el libro con su formato al guardar el mundo: debe seguir «al día».
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("save-all");
        });
        then(60, () -> cmd("caricraft misiones estado"));
        then(40, () -> {
        });
        shot("q11_estado_tras_guardar");
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void openBook(String key, String shot) {
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("ftbquests open_book " + QuestIds.hex(key));
        });
        then(60, () -> {
        });
        shot(shot);
    }

    private static String species(PhoneSnapshot.HuntTargetView target) {
        return switch (target.kind()) {
            case "SPECIES" -> target.value();
            case "TYPE" -> SPECIES_OF_TYPE.getOrDefault(target.value(), "rattata");
            default -> "rattata";
        };
    }

    // ------------------------------------------------------------------ modelo del CariPhone

    /** Cómo se ve el ítem del CariPhone: barra, mano, tercera persona e inventario (rol I). */
    private void scriptPhoneItem() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("fill -3 119 -3 3 119 3 minecraft:grass_block");
            cmd("tp @s 0 120 0 0 10");
        });
        then(40, () -> Minecraft.getInstance().player.getInventory().selected = phoneSlot());
        then(20, () -> {
        });
        shot("i01_primera_persona");
        then(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        then(20, () -> {
        });
        shot("i02_tercera_persona_frente");
        then(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        then(20, () -> {
        });
        shot("i03_tercera_persona_espalda");
        then(5, () -> {
            var mc = Minecraft.getInstance();
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        then(20, () -> {
        });
        shot("i04_inventario");
        closePhone();
        then(40, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ cobbleverse (solo interfaz)

    /** Mientras no sea null, se vuelve a poner el snapshot de ejemplo cada vez que el servidor manda uno nuevo. */
    private static Boolean fakeCobbleverseGift;

    private static void keepFakeCobbleverse() {
        if (fakeCobbleverseGift != null && snap() != null && snap().cobbleverse() == null) {
            injectCobbleverse(fakeCobbleverseGift);
        }
    }

    /** Snapshot de ejemplo con la parte Cobbleverse (en desarrollo no hay Cobblemon). */
    private static void injectCobbleverse(boolean giftAvailable) {
        fakeCobbleverseGift = giftAvailable;
        com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(snap().toJson()).getAsJsonObject();
        String cv = """
                {"cobbleDollarsInstalled":true,"cobbleDollars":42350,"giftEnabled":true,"giftAvailable":%s,
                 "nextDayAt":%d,"shopEnabled":true,"offers":[
                  {"id":"shiny_mystery","icon":"minecraft:ender_eye","count":1,"species":["eevee","dratini","gible"],"level":15,"shiny":true,"perfectIvs":2,"moves":[],"price":80000,"boughtToday":0,"dailyLimit":1},
                  {"id":"eevee_extremespeed","icon":"minecraft:snowball","count":1,"species":["eevee"],"level":15,"shiny":false,"perfectIvs":2,"moves":["extremespeed","quickattack","bite","protect"],"price":30000,"boughtToday":0,"dailyLimit":1},
                  {"id":"ditto_6iv","icon":"minecraft:slime_ball","count":1,"species":["ditto"],"level":20,"shiny":false,"perfectIvs":6,"moves":[],"price":60000,"boughtToday":1,"dailyLimit":1},
                  {"id":"rare_candy","icon":"minecraft:sugar","item":"minecraft:sugar","count":5,"species":[],"level":0,"shiny":false,"perfectIvs":0,"moves":[],"price":12500,"boughtToday":0,"dailyLimit":2}],
                 "sellEnabled":true,"party":[
                  {"uuid":"11111111-1111-1111-1111-111111111111","species":"cobblemon:pikachu","nickname":"Chispa","level":24,"shiny":false,"ivTotal":112,"price":1700},
                  {"uuid":"22222222-2222-2222-2222-222222222222","species":"cobblemon:gible","nickname":"","level":31,"shiny":true,"ivTotal":140,"price":57870},
                  {"uuid":"33333333-3333-3333-3333-333333333333","species":"cobblemon:mewtwo","nickname":"","level":70,"shiny":false,"ivTotal":150,"price":0,"blocked":"legendary"}],
                 "salesToday":3,"maxSales":10}
                """.formatted(giftAvailable, snap().serverTime() + 5L * 3_600_000L + 1_200_000L);
        json.add("cobbleverse", com.google.gson.JsonParser.parseString(cv));
        com.chicoestudioso.caricraft.client.ClientPhoneState.acceptSnapshot(json.toString());
    }

    /** Pestaña Cobbleverse del Mercado con datos de ejemplo (rol V). */
    private void scriptCobbleverseUi() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 120 0 -90 15");
        });
        page(PhonePage.MARKET, 0);
        then(20, () -> {
            injectCobbleverse(true);
            phone().marketTab = 1;
        });
        then(5, () -> {
        });
        shot("v01_cobbleverse_regalo");
        then(5, () -> {
            injectCobbleverse(true);
            phone().mouseScrolled(0, 0, 0, -12);
        });
        then(5, () -> {
        });
        shot("v02_cobbleverse_tienda");
        then(5, () -> {
            injectCobbleverse(false);
            phone().mouseScrolled(0, 0, 0, -30);
            phone().sellArmed = "11111111-1111-1111-1111-111111111111";
            phone().sellArmedAt = System.currentTimeMillis();
        });
        then(5, () -> {
        });
        shot("v03_cobbleverse_vender");
        then(5, () -> {
            injectCobbleverse(false);
            phone().mouseScrolled(0, 0, 0, 100);
        });
        then(5, () -> {
        });
        shot("v04_cobbleverse_regalo_abierto");
        then(5, () -> {
            injectCobbleverse(true);
            phone().goHome();
            phone().navigate(PhonePage.MARKET);
            phone().marketTab = 0;
        });
        then(5, () -> {
        });
        shot("v05_mercado_pestanas");
        then(40, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ escuadrones con botín

    private static net.minecraft.core.BlockPos cachePos(int index) {
        var caches = snap().challenge().caches();
        if (caches.size() <= index) {
            return null;
        }
        var c = caches.get(index);
        return net.minecraft.core.BlockPos.containing(c.x(), c.y(), c.z());
    }

    private static void useBlock(net.minecraft.core.BlockPos pos) {
        var mc = Minecraft.getInstance();
        mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                        net.minecraft.core.Direction.UP, pos, false));
    }

    /** Escuadrón con botín: aparece, el cofre está bloqueado, se abre al derrotarlo y desaparece al amanecer (rol S). */
    private void scriptSquads() {
        final net.minecraft.core.BlockPos[] chest = new net.minecraft.core.BlockPos[2];
        final long[] balance = new long[1];
        then(0, () -> {
            cmd("gamemode creative");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("time set 1000");
            cmd("weather clear");
            cmd("fill -45 119 -45 45 119 45 minecraft:stone");
            cmd("tp @s 0 120 0 -90 15");
            cmd("give @s minecraft:diamond_sword");
        });
        then(40, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(20, () -> cmd("time set 13000"));
        then(40, () -> cmd("time set 13700"));
        when(() -> snap() != null && snap().challenge() != null && !snap().challenge().caches().isEmpty(), () -> {
            chest[0] = cachePos(0);
            balance[0] = snap().balance();
            log("SQUAD aparece en " + chest[0] + " · guardias=" + snap().challenge().caches().getFirst().guardsLeft()
                    + " · bloque=" + Minecraft.getInstance().level.getBlockState(chest[0]).getBlock());
        });
        then(10, () -> {
        });
        shot("s01_escuadron_aviso");
        page(PhonePage.CHALLENGE, 0);
        then(20, () -> {
        });
        shot("s02_app_botin");
        closePhone();
        // Cerca del cofre, mirándolo.
        then(10, () -> {
            var p = chest[0];
            cmd("tp @s " + (p.getX() + 7) + " " + (p.getY() + 1) + " " + (p.getZ() + 0.5) + " facing " + (p.getX() + 0.5) + " "
                    + (p.getY() + 0.5) + " " + (p.getZ() + 0.5));
        });
        then(30, () -> {
        });
        shot("s03_escuadron_cerca");
        // Bloqueado mientras quedan guardias (al lado del cofre, al alcance de la mano).
        then(10, () -> {
            var p = chest[0];
            cmd("tp @s " + (p.getX() + 2.5) + " " + p.getY() + " " + (p.getZ() + 0.5) + " facing " + (p.getX() + 0.5) + " "
                    + (p.getY() + 0.5) + " " + (p.getZ() + 0.5));
        });
        then(20, () -> useBlock(chest[0]));
        then(20, () -> log("SQUAD abrir bloqueado (false): " + (Minecraft.getInstance().player.containerMenu
                instanceof net.minecraft.world.inventory.ChestMenu)));
        shot("s04_cofre_bloqueado");
        // Se derrota al escuadrón.
        then(10, () -> cmd("kill @e[tag=caricraft_squad]"));
        when(() -> snap().challenge().caches().stream().allMatch(PhoneSnapshot.CacheView::open), () ->
                log("SQUAD derrotado · Carins +" + (snap().balance() - balance[0])));
        then(10, () -> {
        });
        shot("s05_escuadron_derrotado");
        then(10, () -> useBlock(chest[0]));
        when(() -> Minecraft.getInstance().player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, () -> {
            var menu = Minecraft.getInstance().player.containerMenu;
            java.util.List<String> loot = new java.util.ArrayList<>();
            for (int i = 0; i < 27; i++) {
                var stack = menu.slots.get(i).getItem();
                if (!stack.isEmpty()) {
                    loot.add(stack.getCount() + "x" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
                }
            }
            log("SQUAD botín (" + loot.size() + "): " + loot);
        });
        then(10, () -> {
        });
        shot("s06_botin");
        then(10, () -> Minecraft.getInstance().player.closeContainer());
        // Amanece; otra noche, y esta vez no se derrota: el cofre desaparece al amanecer.
        then(10, () -> cmd("time set 23100"));
        then(60, () -> log("SQUAD cofre abierto tras amanecer sigue (chest): "
                + Minecraft.getInstance().level.getBlockState(chest[0]).getBlock()));
        then(10, () -> cmd("tp @s 0 120 0 -90 15"));
        // «time set» es absoluto: la noche siguiente es 24000 + 13000.
        then(20, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(20, () -> cmd("time set 37000"));
        then(40, () -> cmd("time set 37700"));
        when(() -> snap() != null && !snap().challenge().caches().isEmpty(), () -> {
            chest[1] = cachePos(0);
            log("SQUAD segunda noche en " + chest[1]);
        });
        then(20, () -> cmd("time set 47100"));
        then(60, () -> {
            var mc = Minecraft.getInstance();
            int guards = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(96),
                    m -> m.getTags().contains("caricraft_squad")).size();
            log("SQUAD al amanecer sin derrotar: bloque=" + mc.level.getBlockState(chest[1]).getBlock()
                    + " (aire) · guardias=" + guards + " (0) · botines en el teléfono=" + snap().challenge().caches().size() + " (0)");
        });
        then(60, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ avisos, consejos y barra

    /** Consejo en el chat, notificación emergente y barra de jefe del desafío (rol T). */
    private void scriptNotices() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("gamerule doDaylightCycle false");
            cmd("time set 1000");
            cmd("weather clear");
            cmd("fill -4 119 -4 4 119 4 minecraft:stone");
            cmd("tp @s 0 120 0 -90 15");
        });
        // El primer consejo llega al entrar; pedimos otro para la captura.
        then(40, () -> cmd("caricraft consejo"));
        then(20, () -> {
        });
        shot("t01_consejo_chat");
        // Desafío adelantado: aviso amarillo antes de anochecer.
        then(10, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(20, () -> cmd("time set 11800"));
        then(40, () -> {
        });
        shot("t02_barra_aviso");
        // Empieza: notificación emergente y barra roja.
        then(10, () -> cmd("time set 13000"));
        then(30, () -> {
        });
        shot("t03_notificacion_y_barra");
        then(10, () -> cmd("time set 18000"));
        then(40, () -> {
        });
        shot("t04_barra_oleada");
        // Ajustes: desactivar consejos.
        then(10, () -> act(PhoneAction.TOGGLE_TIPS, ""));
        page(PhonePage.SETTINGS, 0);
        then(30, () -> {
        });
        shot("t05_ajustes_consejos");
        then(5, () -> log("TIPS activados tras desactivar (false): " + snap().tipsEnabled()));
        closePhone();
        // Amanece: notificación de noche superada y la barra desaparece.
        then(10, () -> cmd("time set 23100"));
        then(30, () -> {
        });
        shot("t06_amanecer");
        then(60, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ CariPhone personal

    /** Teléfonos del inventario: cuántos y de quién (dueño#serie@hueco). */
    private static String phones() {
        var player = Minecraft.getInstance().player;
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (com.chicoestudioso.caricraft.item.PhoneBinding.isPhone(stack)) {
                var tag = com.chicoestudioso.caricraft.item.PhoneBinding.read(stack);
                out.add((tag.bound() ? tag.ownerName() + "#" + tag.serial() : "sin-dueño") + "@" + i);
            }
        }
        return out.size() + " " + out;
    }

    private static int groundPhones() {
        var mc = Minecraft.getInstance();
        return mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                mc.player.getBoundingBox().inflate(32), e -> com.chicoestudioso.caricraft.item.PhoneBinding.isPhone(e.getItem())).size();
    }

    private static int phoneSlot() {
        var player = Minecraft.getInstance().player;
        for (int i = 0; i < 36; i++) {
            if (com.chicoestudioso.caricraft.item.PhoneBinding.isPhone(player.getInventory().getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    /** CariPhone personal: único, no se tira ni se guarda, vuelve al morir y se repone (rol P). */
    private void scriptPhone() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("fill -4 119 -4 4 119 4 minecraft:stone");
            cmd("tp @s 0 120 0 -90 15");
        });
        then(40, () -> {
            log("PHONE inicial (1 propio): " + phones());
            var stack = Minecraft.getInstance().player.getInventory().getItem(phoneSlot());
            var lines = stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(Minecraft.getInstance().level),
                    Minecraft.getInstance().player, net.minecraft.world.item.TooltipFlag.NORMAL);
            log("PHONE descripción: " + lines.stream().map(net.minecraft.network.chat.Component::getString).toList());
        });
        // 1. Tecla de tirar con el teléfono en la mano
        then(10, () -> {
            var player = Minecraft.getInstance().player;
            player.getInventory().selected = phoneSlot();
        });
        then(10, () -> Minecraft.getInstance().player.drop(false));
        then(5, () -> {
        });
        shot("p01_no_se_tira");
        then(20, () -> log("PHONE tras Q (1, 0 en el suelo): " + phones() + " · suelo=" + groundPhones()));
        // 2. Tirarlo desde el inventario
        then(10, () -> {
            var mc = Minecraft.getInstance();
            int slot = phoneSlot();
            int menuSlot = slot < 9 ? 36 + slot : slot;
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, menuSlot, 1,
                    net.minecraft.world.inventory.ClickType.THROW, mc.player);
        });
        then(30, () -> log("PHONE tras tirarlo desde el inventario (1, 0 en el suelo): " + phones() + " · suelo=" + groundPhones()));
        // 3. Cofre: mayúsculas+clic y colocarlo a mano
        then(10, () -> cmd("setblock 2 120 0 minecraft:chest"));
        then(20, () -> {
            var mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 8;
            var pos = new net.minecraft.core.BlockPos(2, 120, 0);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                            net.minecraft.core.Direction.WEST, pos, false));
        });
        when(() -> Minecraft.getInstance().player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, () -> {
            var mc = Minecraft.getInstance();
            var menu = mc.player.containerMenu;
            int slot = phoneSlot();
            int menuSlot = slot < 9 ? 54 + slot : 27 + slot - 9;
            mc.gameMode.handleInventoryMouseClick(menu.containerId, menuSlot, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
            mc.gameMode.handleInventoryMouseClick(menu.containerId, menuSlot, 0, net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
            mc.gameMode.handleInventoryMouseClick(menu.containerId, 4, 0, net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
        });
        then(10, () -> {
        });
        shot("p02_cofre");
        then(10, () -> {
            var mc = Minecraft.getInstance();
            var menu = mc.player.containerMenu;
            int inChest = 0;
            for (int i = 0; i < 27; i++) {
                if (com.chicoestudioso.caricraft.item.PhoneBinding.isPhone(menu.slots.get(i).getItem())) {
                    inChest++;
                }
            }
            boolean carried = com.chicoestudioso.caricraft.item.PhoneBinding.isPhone(menu.getCarried());
            log("PHONE en el cofre (0): " + inChest + " · en el cursor: " + carried);
            // Lo devolvemos a un hueco libre del inventario.
            for (int i = 27; i < 63 && carried; i++) {
                if (menu.slots.get(i).getItem().isEmpty()) {
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
                    break;
                }
            }
        });
        then(10, () -> Minecraft.getInstance().player.closeContainer());
        then(30, () -> log("PHONE tras el cofre (1): " + phones()));
        // 4. Uno de más y uno de otro jugador
        then(10, () -> cmd("give @s caricraft:cariphone"));
        then(10, () -> cmd("give @s caricraft:cariphone[minecraft:custom_data={caricraft_phone:{owner:[I;1,2,3,4],name:\"Otro\",serial:1}}]"));
        then(50, () -> log("PHONE tras /give extra y ajeno (1, el mismo): " + phones()));
        // 5. Desaparece: vuelve con la serie siguiente
        then(10, () -> cmd("clear @s caricraft:cariphone"));
        then(10, () -> log("PHONE justo tras /clear (0): " + phones()));
        then(100, () -> log("PHONE tras esperar (1, serie +1): " + phones()));
        // 6. Morir sin keepInventory
        then(10, () -> {
            cmd("gamerule keepInventory false");
            cmd("give @s minecraft:dirt 5");
        });
        then(10, () -> cmd("kill @s"));
        then(40, () -> Minecraft.getInstance().player.respawn());
        then(10, () -> cmd("tp @s 0 120 0 -90 15"));
        then(30, () -> {
        });
        shot("p03_tras_morir");
        then(10, () -> log("PHONE tras morir (1, misma serie, 0 en el suelo): " + phones() + " · suelo=" + groundPhones()));
        // 7. La tecla abre el teléfono
        then(10, () -> {
            var mc = Minecraft.getInstance();
            mc.setScreen(new PhoneScreen());
        });
        then(30, () -> log("PHONE la pantalla se abre: " + (Minecraft.getInstance().screen instanceof PhoneScreen)));
        closePhone();
        then(60, () -> Minecraft.getInstance().stop());
    }

    /** Guion corto solo para el campamento. */
    private void scriptCampOnly() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("tp @s 0 120 0 -90 15");
        });
        then(20, () -> {
            cmd("fill -4 119 -4 4 119 4 minecraft:grass_block");
            cmd("setblock 2 120 0 minecraft:campfire[lit=true]");
            cmd("carins give @s 1000");
        });
        then(10, () -> act(PhoneAction.BUY_ITEM, "caricamp"));
        then(20, () -> {
            var mc = Minecraft.getInstance();
            log("bloque en 2,120,0: " + mc.level.getBlockState(new net.minecraft.core.BlockPos(2, 120, 0))
                    + " · jugador en " + mc.player.blockPosition());
            act(PhoneAction.CAMP_SET, "");
        });
        then(20, () -> {
            var n = com.chicoestudioso.caricraft.client.ClientPhoneState.notifications().peekFirst();
            log("último aviso: " + (n == null ? "-" : n.key() + " " + n.args()));
            log("campamento: " + snap().camp().camp());
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void scriptB() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("tp @s ~ 120 ~");
        });
        when(() -> snap() != null && !snap().incomingInvites().isEmpty(), () -> {
        });
        page(PhonePage.DUO, 0);
        shot("b01_invitacion");
        then(10, () -> act(PhoneAction.ACCEPT_INVITE, snap().incomingInvites().getFirst().uuid()));
        closePhone();
        travel(8);
        page(PhonePage.HOME, 0);
        shot("b02_inicio_duo");
        then(1200, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ rol Y: Compañía 2

    private static void selectHotbar(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < 9; i++) {
            ItemStackLike stack = new ItemStackLike(mc.player.getInventory().getItem(i));
            if (itemId == null ? stack.empty() : stack.id().equals(itemId)) {
                mc.player.getInventory().selected = i;
                return;
            }
        }
    }

    private record ItemStackLike(net.minecraft.world.item.ItemStack stack) {
        boolean empty() {
            return stack.isEmpty();
        }

        String id() {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }
    }

    private static com.chicoestudioso.caricraft.client.company.CompanionScreen companionScreen() {
        return Minecraft.getInstance().screen instanceof com.chicoestudioso.caricraft.client.company.CompanionScreen screen ? screen : null;
    }

    private static String firstId() {
        return snap().company().companions().get(0).id();
    }

    private void openCompanion(int index) {
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
            selectHotbar(null);
            var list = snap().company().companions();
            cmd("tp " + list.get(index).id() + " 0.5 -60 2.5 180 0");
            cmd("tp @s 0.5 -60 0.5 0 10");
        });
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            var entity = companion(index);
            if (entity != null) {
                mc.gameMode.interact(mc.player, entity, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        });
        then(20, () -> log("VIDA pantalla=" + (Minecraft.getInstance().screen == null ? "ninguna" : Minecraft.getInstance().screen.getClass().getSimpleName())));
    }

    private void scriptLife() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("gamerule doMobSpawning false");
            cmd("effect give @s minecraft:resistance infinite 255 true");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("weather clear");
            cmd("tp @s 0 -60 0 0 15");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("give @s caricraft:wedding_ring");
            cmd("give @s minecraft:diamond 3");
            cmd("fill -7 -61 3 -3 -61 7 minecraft:farmland");
            cmd("fill -7 -60 3 -3 -60 7 minecraft:wheat[age=7]");
            cmd("setblock 4 -60 4 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:wheat\",count:64},{Slot:1b,id:\"minecraft:wheat\",count:64},"
                    + "{Slot:2b,id:\"minecraft:wheat\",count:64},{Slot:3b,id:\"minecraft:oak_log\",count:64},{Slot:4b,id:\"minecraft:oak_log\",count:64}]}");
            cmd("fill 9 -60 -3 9 -58 3 minecraft:stone");
            cmd("setblock -2 -60 -3 minecraft:red_bed[facing=north,part=foot]");
            cmd("setblock -2 -60 -4 minecraft:red_bed[facing=north,part=head]");
        });
        then(30, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa QA"));
        then(30, () -> {
            logRecentNotices(1);
            selectHotbar("caricraft:cariphone");
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(4.5, -59.5, 4.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(4, -60, 4), false));
        });
        for (int i = 0; i < 4; i++) {
            then(25, () -> {
                Minecraft.getInstance().setScreen(null);
                cmd("caricraft compania contratar");
            });
        }
        then(30, () -> {
            logRecentNotices(4);
            cmd("caricraft compania corazones 85");
        });
        then(20, () -> {
            var list = snap().company().companions();
            log("VIDA compañeros=" + list.stream().map(c -> c.name() + "(" + c.personality() + ", ánimo " + c.mood() + ")").toList());
            act2(PhoneAction.COMPANY_JOB, list.get(0).id(), "farmer");
        });
        then(15, () -> act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(1).id(), "merchant"));
        then(15, () -> act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(2).id(), "banker"));
        then(15, () -> act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(3).id(), "miner"));
        then(20, () -> {
            logRecentNotices(4);
            log("VIDA oficios=" + snap().company().companions().stream().map(c -> c.name() + ":" + c.profession()).toList());
            act(PhoneAction.TOWN_TAX, "10");
        });

        // Pantalla de interacción
        openCompanion(0);
        shot("y01_pantalla_interactuar");
        then(10, () -> act2(PhoneAction.COMPANY_INTERACT, firstId(), "joke"));
        then(25, () -> log("VIDA bocadillo=" + (com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult() == null ? "-"
                : com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().key() + " "
                + com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().args())));
        shot("y02_bromear");
        then(10, () -> act2(PhoneAction.COMPANY_INTERACT, firstId(), "hug"));
        then(25, () -> log("VIDA abrazo=" + com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().args()));
        then(5, () -> companionScreen().selectTab("work"));
        shot("y03_trabajo");
        then(5, () -> companionScreen().selectTab("info"));
        shot("y04_info");
        then(5, () -> companionScreen().selectTab("family"));
        shot("y05_familia_anillo");
        then(10, () -> act2(PhoneAction.COMPANY_PROPOSE, firstId(), ""));
        then(30, () -> {
            log("VIDA boda=" + com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().key() + " pareja="
                    + snap().company().family().spouseName() + " casado conmigo=" + snap().company().companions().get(0).marriedToMe());
        });
        shot("y06_casados");
        then(10, () -> act2(PhoneAction.FAMILY_BABY, firstId(), ""));
        then(30, () -> {
            log("VIDA bebé=" + com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().key() + " "
                    + com.chicoestudioso.caricraft.client.ClientPhoneState.lastCompanionResult().args()
                    + " bebés=" + snap().company().family().babies().stream().map(b -> b.name() + " " + b.minutesLeft() + "min").toList()
                    + " objetos=" + (itemCount("caricraft:baby_boy") + itemCount("caricraft:baby_girl")));
            Minecraft.getInstance().setScreen(null);
            cmd("caricraft compania crecer");
        });
        then(20, () -> {
            selectHotbar(itemCount("caricraft:baby_boy") > 0 ? "caricraft:baby_boy" : "caricraft:baby_girl");
            cmd("tp @s 0.5 -60 0.5 0 40");
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(0.5, -61, 2.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(0, -61, 2), false));
        });
        then(40, () -> {
            logRecentNotices(1);
            var kids = snap().company().companions().stream().filter(c -> c.child()).toList();
            log("VIDA niños=" + kids.stream().map(c -> c.name() + " padres " + c.parents()).toList()
                    + " objetos bebé=" + (itemCount("caricraft:baby_boy") + itemCount("caricraft:baby_girl")));
            cmd("tp @s 0.5 -60 -1.5 0 20");
            if (!kids.isEmpty()) {
                cmd("tp " + kids.get(0).id() + " 1.5 -60 1.5 180 0");
                cmd("tp " + firstId() + " -0.5 -60 1.5 180 0");
            }
        });
        shot("y07_familia_nino");
        then(10, () -> cmd("caricraft compania crecer"));
        then(30, () -> log("VIDA mayor=" + snap().company().companions().stream().filter(c -> c.born()).map(c -> c.name() + " niño=" + c.child())
                .toList()));

        // Aldea: el comerciante vende del cofre, se cierra el día y el banco presta.
        then(400, () -> {
            log("VIDA ventas hoy=" + snap().company().town().salesToday() + " tesorería=" + snap().company().town().treasury()
                    + " tareas=" + snap().company().companions().stream().map(c -> c.name() + ":" + c.workUnits()).toList());
            cmd("caricraft compania cerrar_dia");
        });
        then(30, () -> {
            var town = snap().company().town();
            log("VIDA aldea nivel=" + town.level() + " impuesto=" + town.taxRate() + " tesorería=" + town.treasury() + " banco=" + town.bank()
                    + " préstamo máx=" + town.maxLoan() + " historial=" + town.log().size());
            act(PhoneAction.TOWN_LOAN, "200");
        });
        then(25, () -> {
            logRecentNotices(1);
            PhoneScreen screen = new PhoneScreen();
            screen.openPage(PhonePage.VILLAGE);
            screen.townTab = "summary";
            Minecraft.getInstance().setScreen(screen);
        });
        shot("y08_aldea_resumen");
        then(5, () -> phone().townTab = "taxes");
        shot("y09_aldea_impuestos");
        then(5, () -> phone().townTab = "bank");
        shot("y10_aldea_banco");
        then(5, () -> phone().townTab = "jobs");
        shot("y11_aldea_oficios");
        then(5, () -> act(PhoneAction.TOWN_COLLECT, ""));
        then(25, () -> logRecentNotices(1));

        // CariChat
        then(10, () -> phone().openChat(firstId()));
        then(20, () -> {
            PhoneScreen screen = phone();
            screen.selectChat(firstId());
        });
        then(20, () -> act2(PhoneAction.CHAT_SEND, firstId(), "¡Hola, cariño! ¿Qué tal?"));
        then(120, () -> act2(PhoneAction.CHAT_SEND, firstId(), "¿Cómo va el trabajo?"));
        then(120, () -> act2(PhoneAction.CHAT_SEND, firstId(), "Mañana te traigo una tarta"));
        then(40, () -> act2(PhoneAction.CHAT_SEND, firstId(), "ven aquí, porfa"));
        then(120, () -> {
            var chat = snap().company().chat();
            log("VIDA chat=" + chat.messages().stream().map(m -> (m.npc() ? "[npc] " : "[yo] ") + m.text() + " " + m.args()).toList());
            log("VIDA me sigue=" + snap().company().companions().get(0).followingMe());
        });
        shot("y12_carichat");
        then(5, () -> phone().selectChat("village"));
        then(30, () -> {
            log("VIDA grupo=" + snap().company().chat().messages().stream().map(m -> m.fromName() + ": " + m.text() + " " + m.args()).toList());
        });
        shot("y13_grupo");
        then(5, () -> phone().selectChat(null));
        shot("y14_chats");
        then(5, () -> {
            PhoneScreen screen = new PhoneScreen();
            screen.openPage(PhonePage.COMPANY);
            Minecraft.getInstance().setScreen(screen);
        });
        shot("y15_compania");
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("tp @s 0.5 -60 -4 0 15");
        });
        shot("y16_mundo");
        then(20, () -> log("VIDA fin"));
    }

    // ------------------------------------------------------------------ rol CT: Caritech

    private static void useOn(int x, int y, int z, net.minecraft.core.Direction face) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(x + 0.5, y + 0.5, z + 0.5), face, new net.minecraft.core.BlockPos(x, y, z), false));
    }

    private static void holdHotbar(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        cmd("item replace entity @s hotbar.8 with " + itemId);
        mc.player.getInventory().selected = 8;
    }

    private void energy(String label, int x, int y, int z) {
        then(2, () -> {
            log("CARITECH " + label + ":");
            cmd("data get block " + x + " " + y + " " + z + " Energy");
        });
    }

    /** Texto de la barra de acción (la información de Caritech sale ahí). */
    private static String overlay() {
        Minecraft mc = Minecraft.getInstance();
        StringBuilder text = new StringBuilder();
        for (java.lang.reflect.Field field : mc.gui.getClass().getDeclaredFields()) {
            if (net.minecraft.network.chat.Component.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(mc.gui);
                    if (value != null) {
                        text.append(((net.minecraft.network.chat.Component) value).getString()).append(" | ");
                    }
                } catch (ReflectiveOperationException ignored) {
                    // sin acceso: se ignora
                }
            }
        }
        return text.toString();
    }

    /** Se acerca, mira la máquina con la mano vacía y apunta su información. */
    private void info(String label, int x, int y, int z, double sx, double sy, double sz) {
        then(5, () -> {
            cmd("tp @s " + sx + " " + sy + " " + sz);
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(10, () -> useOn(x, y, z, net.minecraft.core.Direction.UP));
        then(10, () -> log("CARITECH info " + label + ": " + overlay()));
    }

    private void scriptCaritech() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("tp @s 0 -60 -7 0 25");
            cmd("clear @s");
            cmd("carins give @s 2000");
            // Paneles solares al norte de una línea de cables de cobre que acaba en una batería (salida al este).
            cmd("setblock -2 -60 2 caricraft:solar_panel");
            cmd("setblock -1 -60 2 caricraft:solar_panel_advanced");
            cmd("setblock 0 -60 2 caricraft:solar_panel");
            cmd("fill -4 -60 3 2 -60 3 caricraft:cable_copper");
            cmd("setblock 3 -60 3 caricraft:battery_copper[facing=east]");
            cmd("setblock 4 -60 3 caricraft:cable_iron");
            cmd("setblock 5 -60 3 caricraft:battery_iron[facing=south]");
            // Generador de rancho y aerogenerador en una torre; resonador de sculk aparte (sin cables, para medirlo).
            cmd("setblock -5 -60 3 caricraft:ranch_generator");
            cmd("fill -5 -59 3 -5 -50 3 caricraft:cable_copper");
            cmd("setblock -5 -49 3 caricraft:wind_turbine[facing=south]");
            cmd("setblock -9 -60 0 caricraft:sculk_resonator");
            // Molino unido a la línea por un cable.
            cmd("fill 0 -60 4 0 -60 6 caricraft:cable_copper");
            cmd("setblock 0 -60 7 caricraft:village_mill");
        });
        // Aldea con un molinero.
        then(30, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Caritech"));
        then(25, () -> cmd("caricraft compania contratar"));
        then(25, () -> cmd("caricraft compania corazones 50"));
        then(20, () -> {
            logRecentNotices(2);
            act2(PhoneAction.COMPANY_JOB, snap().company().companions().get(0).id(), "miller");
        });
        then(20, () -> logRecentNotices(1));
        // Vibraciones junto al resonador: el jugador pone bloques con la mano (/setblock no hace vibraciones).
        energy("resonador antes", -9, -60, 0);
        then(5, () -> {
            cmd("tp @s -9 -60 3 180 60");
            holdHotbar("minecraft:stone");
        });
        for (int i = 0; i < 6; i++) {
            final int x = -11 + i;
            then(6, () -> useOn(x, -61, 2, net.minecraft.core.Direction.UP));
        }
        energy("resonador después de poner 6 bloques", -9, -60, 0);
        info("resonador", -9, -60, 0, -9, -60, 3);
        // Diez segundos de sol, viento y molino.
        then(200, () -> log("CARITECH tras 10 s"));
        energy("batería de cobre", 3, -60, 3);
        energy("batería de hierro", 5, -60, 3);
        energy("aerogenerador (sin consumo)", -5, -49, 3);
        info("panel avanzado", -1, -60, 2, 0, -60, 0);
        info("molino", 0, -60, 7, 1, -60, 5);
        info("generador de rancho", -5, -60, 3, -3, -60, 1);
        info("cable", 1, -60, 3, 0, -60, 0);
        info("batería de hierro", 5, -60, 3, 3, -60, 1);
        then(5, () -> log("CARITECH molinero=" + snap().company().companions().get(0).profession()));
        then(5, () -> cmd("tp @s 0 -60 -7 0 25"));
        shot("ct01_caritech");
        // Mejora de velocidad en el panel avanzado.
        then(5, () -> {
            cmd("tp @s 0 -60 0");
            holdHotbar("caricraft:speed_upgrade");
        });
        then(10, () -> useOn(-1, -60, 2, net.minecraft.core.Direction.UP));
        then(20, () -> cmd("data get block -1 -60 2 SpeedUpgrades"));
        // Llave inglesa: girar la batería.
        then(10, () -> holdHotbar("caricraft:wrench"));
        then(10, () -> useOn(3, -60, 3, net.minecraft.core.Direction.UP));
        then(20, () -> cmd("execute if block 3 -60 3 caricraft:battery_copper[up=output] run say cara de arriba de la batería: salida"));
        // Kit de cable de hierro sobre la línea de cobre.
        then(10, () -> holdHotbar("caricraft:cable_kit_iron"));
        then(10, () -> useOn(-2, -60, 3, net.minecraft.core.Direction.UP));
        then(20, () -> cmd("execute if block -4 -60 3 caricraft:cable_iron run say cables mejorados a hierro"));
        // Desmontar el generador de rancho con Mayús + llave.
        then(10, () -> {
            cmd("tp @s -3 -60 1");
            holdHotbar("caricraft:wrench");
            Minecraft.getInstance().options.keyShift.setDown(true);
        });
        then(10, () -> useOn(-5, -60, 3, net.minecraft.core.Direction.UP));
        then(10, () -> {
            Minecraft.getInstance().options.keyShift.setDown(false);
            cmd("execute unless block -5 -60 3 caricraft:ranch_generator run say generador de rancho desmontado");
            log("CARITECH generadores de rancho en el inventario=" + itemCount("caricraft:ranch_generator"));
        });
        then(20, () -> {
            cmd("tp @s 0 -60 -5 0 20");
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        shot("ct03_vista");
        then(20, () -> log("CARITECH fin"));
    }
    /** Infusor mecánico: compra en dos pasos, orbes, mecanizar, elegir, runa, «una por tipo» y desmontar. */
    private void scriptMechInfuser() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 6000");
            cmd("item replace entity @s hotbar.0 with minecraft:iron_sword");
            cmd("item replace entity @s hotbar.1 with minecraft:diamond_pickaxe");
            cmd("item replace entity @s hotbar.2 with minecraft:bow");
            cmd("give @s minecraft:diamond_block 3");
            cmd("give @s minecraft:emerald_block 2");
        });
        then(30, () -> act(PhoneAction.BUY_ITEM, "mech_infuser"));
        then(20, () -> {
            logRecentNotices(1);
            phone().navigate(PhonePage.MECH_INFUSER);
        });
        shot("mi01_materiales");
        then(10, () -> act(PhoneAction.MECH_DELIVER, ""));
        then(20, () -> {
            logRecentNotices(1);
            cmd("give @s minecraft:emerald_block 1");
        });
        then(20, () -> act(PhoneAction.MECH_DELIVER, ""));
        then(20, () -> {
            logRecentNotices(1);
            log("MECH listo=" + snap().mech().ready() + " bloques diamante=" + itemCount("minecraft:diamond_block")
                    + " esmeralda=" + itemCount("minecraft:emerald_block"));
        });
        for (int i = 0; i < 6; i++) {
            then(6, () -> act(PhoneAction.MECH_BUY_ORBS, "16"));
        }
        then(20, () -> log("MECH orbes=" + itemCount("caricraft:mechanical_orb") + " saldo=" + snap().balance()));
        then(5, () -> phone().navigate(PhonePage.MECH_INFUSER));
        shot("mi02_lista");
        // Espada: primera infusión, volver a tirar y elegir; luego varios niveles más.
        then(10, () -> act(PhoneAction.MECH_INFUSE, "0"));
        then(20, () -> {
            logRecentNotices(1);
            phone().mechSlot = 0;
            log("MECH opciones=" + snap().mech().items().get(0).pending());
        });
        then(90, () -> log("MECH espera al aviso"));
        shot("mi03_opciones");
        then(10, () -> act(PhoneAction.MECH_REROLL, "0"));
        then(20, () -> {
            logRecentNotices(1);
            log("MECH tras tirar=" + snap().mech().items().get(0).pending() + " orbes=" + itemCount("caricraft:mechanical_orb"));
            act2(PhoneAction.MECH_CHOOSE, "0", "0");
        });
        for (int i = 0; i < 7; i++) {
            then(12, () -> act(PhoneAction.MECH_INFUSE, "0"));
            then(12, () -> {
                var item = snap().mech().items().get(0);
                int best = 0;
                for (int k = 0; k < item.pending().size(); k++) {
                    if (item.pending().get(k).startsWith("damage:")) {
                        best = k;
                    }
                }
                act2(PhoneAction.MECH_CHOOSE, "0", String.valueOf(best));
            });
        }
        then(20, () -> {
            var item = snap().mech().items().get(0);
            log("MECH espada nivel=" + item.level() + " elecciones=" + item.picks() + " gastado→devolvería=" + item.refund()
                    + " orbes=" + itemCount("caricraft:mechanical_orb"));
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        then(20, () -> cmd("attribute @s minecraft:generic.attack_damage get"));
        then(10, () -> cmd("attribute @s minecraft:generic.entity_interaction_range get"));
        then(90, () -> phone().mechSlot = 0);
        shot("mi04_detalle");
        // Runa roja
        then(10, () -> act2(PhoneAction.MECH_RUNE, "0", "red"));
        then(20, () -> {
            logRecentNotices(1);
            var stack = Minecraft.getInstance().player.getInventory().getItem(0);
            log("MECH nombre=" + stack.getHoverName().getString() + " color=" + stack.getHoverName().getStyle().getColor());
        });
        shot("mi05_runa");
        // Una por tipo: otra espada sale bloqueada.
        then(10, () -> cmd("item replace entity @s hotbar.3 with minecraft:diamond_sword"));
        then(20, () -> act(PhoneAction.MECH_INFUSE, "3"));
        then(20, () -> {
            logRecentNotices(1);
            snap().mech().items().forEach(i -> log("MECH objeto hueco=" + i.slot() + " " + i.item() + " bloqueado=" + i.blocked()
                    + " mia=" + i.mine()));
        });
        // Pico: mecanizar y dejar una mejora sin elegir (para la descripción).
        then(10, () -> act(PhoneAction.MECH_INFUSE, "1"));
        then(20, () -> {
            phone().mechSlot = -1;
            log("MECH pico opciones=" + snap().mech().items().stream().filter(i -> i.slot() == 1).findFirst().get().pending());
        });
        shot("mi06_lista_final");
        // Ataque a un zombi con la espada mecanizada (crítico y partículas de la runa).
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("summon minecraft:villager ~ ~ ~2 {NoAI:1b,Health:200f,Tags:[\"qa_target\"],attributes:[{id:\"minecraft:generic.max_health\",base:200d}]}");
            cmd("tp @s ~ ~ ~ 0 10");
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        for (int i = 0; i < 6; i++) {
            then(14, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) {
                    mc.gameMode.attack(mc.player, hit.getEntity());
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            });
        }
        then(10, () -> cmd("data get entity @e[tag=qa_target,limit=1] Health"));
        shot("mi07_golpe");
        // Desmontar la espada.
        then(10, () -> {
            log("MECH orbes antes de desmontar=" + itemCount("caricraft:mechanical_orb"));
            act(PhoneAction.MECH_DISASSEMBLE, "0");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("MECH orbes después=" + itemCount("caricraft:mechanical_orb") + " huecos=" + snap().mech().slots());
            cmd("kill @e[tag=qa_target]");
        });
        then(20, () -> cmd("attribute @s minecraft:generic.attack_damage get"));
        then(20, () -> act(PhoneAction.MECH_INFUSE, "3"));
        then(20, () -> {
            logRecentNotices(1);
            log("MECH fin");
        });
    }
    /** Caritech 3: acuñadora (tope por dúo, de noche), procesador de menas, técnico y terminal, destilador y tótem. */
    private void scriptCaritechMachines() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 3000");
            cmd("tp @s 0 -60 -4 0 40");
            cmd("fill -6 -60 -2 8 -55 8 minecraft:air");
            // Baterías de diamante llenas que alimentan cada máquina
            cmd("setblock -4 -60 1 caricraft:battery_diamond[facing=east]");
            cmd("setblock 2 -60 1 caricraft:battery_diamond[facing=east]");
            cmd("setblock 6 -60 1 caricraft:battery_diamond[facing=east]");
        });
        then(10, () -> {
            cmd("data merge block -4 -60 1 {Energy:10000000L}");
            cmd("data merge block 2 -60 1 {Energy:10000000L}");
            cmd("data merge block 6 -60 1 {Energy:10000000L}");
        });
        // Acuñadoras: dos a mano (la tercera no cabe en el dúo)
        then(10, () -> holdHotbar("caricraft:minter"));
        then(10, () -> useOn(-3, -61, 1, net.minecraft.core.Direction.UP));
        then(10, () -> cmd("tp @s 0 -60 0 0 40"));
        then(10, () -> useOn(-1, -61, 3, net.minecraft.core.Direction.UP));
        then(10, () -> useOn(1, -61, 3, net.minecraft.core.Direction.UP));
        then(20, () -> {
            log("CM acuñadoras: " + overlay());
            cmd("execute if block -3 -60 1 caricraft:minter run say acuñadora 1 puesta");
            cmd("execute if block -1 -60 3 caricraft:minter run say acuñadora 2 puesta");
            cmd("execute unless block 1 -60 3 caricraft:minter run say la tercera no cabe");
            log("CM acuñadoras en el inventario=" + itemCount("caricraft:minter"));
            cmd("tp @s 0 -60 -4 0 40");
        });
        // Mejoras de velocidad para que acuñe deprisa en la prueba
        then(5, () -> cmd("item replace entity @s hotbar.8 with caricraft:speed_upgrade 4"));
        for (int i = 0; i < 4; i++) {
            then(6, () -> useOn(-3, -60, 1, net.minecraft.core.Direction.UP));
        }
        // Procesador de menas al lado de la segunda batería
        then(10, () -> cmd("setblock 3 -60 1 caricraft:ore_processor"));
        then(10, () -> cmd("item replace entity @s hotbar.8 with minecraft:iron_ore 4"));
        then(6, () -> {
            Minecraft.getInstance().player.getInventory().selected = 8;
            cmd("tp @s 3 -60 -2 0 40");
        });
        then(10, () -> useOn(3, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> log("CM procesador tras meter: " + overlay()));
        // Destilador con fuente de agua al lado
        then(10, () -> {
            cmd("setblock 7 -60 1 caricraft:potion_distiller");
            cmd("setblock 7 -60 2 minecraft:water");
            cmd("tp @s 7 -60 -2 0 40");
            cmd("item replace entity @s hotbar.8 with minecraft:glass 4");
        });
        then(10, () -> useOn(7, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> cmd("item replace entity @s hotbar.8 with caricraft:soul_zombie 12"));
        then(10, () -> useOn(7, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> log("CM destilador: " + overlay()));
        // Técnico de Caritech con su terminal
        then(10, () -> {
            cmd("setblock 0 -60 6 caricraft:caritech_terminal");
            cmd("summon minecraft:villager 1 -60 6 {NoAI:1b,Tags:[\"qa_tech\"],VillagerData:{profession:\"caricraft:caritech_technician\",level:5,type:\"minecraft:plains\"}}");
        });
        then(200, () -> log("CM tras 10 s"));
        then(10, () -> {
            cmd("tp @s 3 -60 -2 0 40");
            Minecraft.getInstance().player.getInventory().selected = 5;
        });
        then(10, () -> useOn(3, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> {
            logRecentNotices(1);
            log("CM procesador: " + overlay() + " concentrados de hierro=" + itemCount("caricraft:concentrate_iron"));
        });
        then(10, () -> {
            cmd("tp @s 7 -60 -2 0 40");
            Minecraft.getInstance().player.getInventory().selected = 5;
        });
        then(10, () -> useOn(7, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> {
            log("CM destilador: " + overlay() + " pociones=" + itemCount("minecraft:splash_potion"));
            for (var stack : Minecraft.getInstance().player.getInventory().items) {
                if (stack.is(net.minecraft.world.item.Items.SPLASH_POTION)) {
                    log("CM poción: " + stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS));
                }
            }
        });
        // Vender concentrados en el terminal
        then(10, () -> {
            cmd("tp @s 0 -60 3 0 40");
            log("CM saldo antes de vender=" + snap().balance());
            cmd("item replace entity @s hotbar.7 with caricraft:concentrate_diamond 3");
            Minecraft.getInstance().player.getInventory().selected = 7;
        });
        then(10, () -> useOn(0, -60, 6, net.minecraft.core.Direction.NORTH));
        then(20, () -> {
            log("CM terminal: " + overlay() + " saldo=" + snap().balance() + " diamante=" + itemCount("caricraft:concentrate_diamond"));
            Minecraft.getInstance().player.getInventory().selected = 5;
        });
        then(10, () -> useOn(0, -60, 6, net.minecraft.core.Direction.NORTH));
        then(20, () -> log("CM vender todo: " + overlay() + " saldo=" + snap().balance() + " hierro=" + itemCount("caricraft:concentrate_iron")));
        then(10, () -> cmd("tp @s 1 -60 3.5 0 15"));
        shot("cm01_tecnico");
        // Acuñadora: de día no se recoge; de noche, sí
        then(10, () -> {
            cmd("tp @s -3 -60 -2 0 40");
            Minecraft.getInstance().player.getInventory().selected = 5;
        });
        then(10, () -> useOn(-3, -60, 1, net.minecraft.core.Direction.NORTH));
        then(10, () -> log("CM acuñadora de día: " + overlay()));
        then(10, () -> {
            cmd("time set 18000");
            phone().navigate(PhonePage.MINTERS);
        });
        then(20, () -> snap().caritech().minters().forEach(m -> log("CM app acuñadora " + m.key() + " " + m.minted() + "/" + m.cap()
                + " " + m.rate() + " cargada=" + m.loaded() + " noche=" + snap().caritech().night())));
        shot("cm02_acunadoras");
        then(10, () -> {
            log("CM saldo antes de recoger=" + snap().balance());
            act(PhoneAction.MINTER_COLLECT, snap().caritech().minters().get(0).key());
        });
        then(20, () -> {
            logRecentNotices(1);
            log("CM saldo después=" + snap().balance());
            Minecraft.getInstance().setScreen(null);
        });
        // Tótem mecanizado (Infusor mecánico)
        then(10, () -> {
            cmd("give @s minecraft:diamond_block 3");
            cmd("give @s minecraft:emerald_block 3");
            cmd("give @s caricraft:mechanical_orb 64");
            cmd("item replace entity @s hotbar.6 with minecraft:totem_of_undying");
            act(PhoneAction.BUY_ITEM, "mech_infuser");
        });
        then(20, () -> act(PhoneAction.MECH_DELIVER, ""));
        then(20, () -> act(PhoneAction.MECH_TOTEM, "6"));
        then(20, () -> act(PhoneAction.MECH_TOTEM, "6"));
        then(20, () -> {
            logRecentNotices(2);
            var totem = Minecraft.getInstance().player.getInventory().getItem(6);
            log("CM tótem nivel=" + com.chicoestudioso.caricraft.server.caritech.MechItems.totemLevel(totem)
                    + " orbes=" + itemCount("caricraft:mechanical_orb"));
            phone().navigate(PhonePage.MECH_INFUSER);
            phone().mechSlot = 6;
        });
        shot("cm03_totem");
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("tp @s 3 -59 -3 0 25");
        });
        shot("cm04_maquinas");
        then(20, () -> log("CM fin"));
    }
    /** Pokémon en el desafío: Charizard de nivel 50 contra mobs del desafío de nivel 10 (ataque, kills y PS que pierde). */
    private void scriptPokemonFight() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("effect give @s minecraft:night_vision 99999 0 true");
            cmd("tp @s 0 -60 0 0 20");
            cmd("pokegive charizard level=50");
        });
        then(20, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(10, () -> {
            cmd("caricraft desafio nivel 10");
            cmd("caricraft desafio gracia 20");
            cmd("time set 14000");
        });
        then(40, () -> cmd("caricraft desafio pokemon"));
        then(60, () -> {
            cmd("kill @e[type=!minecraft:player,type=!cobblemon:pokemon,distance=..80]");
            cmd("summon minecraft:zombie 0 -60 8 {NoAI:1b,Tags:[\"qa1\"],Rotation:[180f,0f]}");
        });
        then(20, () -> {
            cmd("data get entity @e[tag=qa1,limit=1] Health");
            cmd("data get entity @e[type=cobblemon:pokemon,distance=..12,limit=1,sort=nearest] Pokemon.Health");
        });
        shot("pk01_rayo");
        then(100, () -> cmd("data get entity @e[tag=qa1,limit=1] Health"));
        then(100, () -> {
            cmd("data get entity @e[tag=qa1,limit=1] Health");
            log("PK tras 10 s: bajas=" + snap().challenge().nightKills() + " total=" + snap().challenge().totalKills());
            cmd("execute unless entity @e[tag=qa1] run say el zombi ha caido");
        });
        // Zombi con IA: el Charizard le ataca, va a por él y le pega (la defensa cuenta).
        then(20, () -> cmd("summon minecraft:zombie 3 -60 6 {Tags:[\"qa2\"],Rotation:[180f,0f]}"));
        then(10, () -> cmd("data get entity @e[type=cobblemon:pokemon,distance=..12,limit=1,sort=nearest] Pokemon.Health"));
        shot("pk02_pelea");
        for (int i = 0; i < 4; i++) {
            then(60, () -> {
                cmd("data get entity @e[type=cobblemon:pokemon,distance=..12,limit=1,sort=nearest] Pokemon.Health");
                cmd("data get entity @e[tag=qa2,limit=1] Health");
            });
        }
        then(20, () -> log("PK final: bajas=" + snap().challenge().nightKills()));
        then(20, () -> log("PK fin"));
    }

    private static String companionId(int index) {
        var list = snap().company().companions();
        return list.size() > index ? list.get(index).id() : "";
    }

    private static void menuClick(int slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, 0,
                net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
    }

    /** Defensa de la aldea: equipo, cementerio, defender, asedio, lápida, revivir, curar y quedarse. */
    private void scriptVillageDefense() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("tp @s 0 -60 0 0 20");
            cmd("fill -12 -60 -12 12 -55 12 minecraft:air");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Defensa"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Defensa"));
        then(20, () -> cmd("caricraft compania contratar"));
        then(20, () -> cmd("caricraft compania contratar"));
        then(40, () -> {
            logRecentNotices(3);
            log("DF compañeros=" + snap().company().companions().size());
            cmd("tp " + companionId(0) + " 2 -60 2");
            cmd("tp " + companionId(1) + " -6 -60 -6");
            cmd("item replace entity @s hotbar.0 with minecraft:iron_chestplate");
            cmd("item replace entity @s hotbar.1 with minecraft:iron_sword");
            cmd("item replace entity @s hotbar.2 with minecraft:dirt");
        });
        // Equipo: cofre de una fila; peto al hueco 1 y espada al 4; la tierra en el casco vuelve al jugador.
        then(20, () -> act2(PhoneAction.COMPANY_EQUIP, companionId(0), ""));
        then(20, () -> log("DF menú abierto=" + Minecraft.getInstance().player.containerMenu.getClass().getSimpleName()));
        then(5, () -> { menuClick(36); });
        then(5, () -> { menuClick(1); });
        then(5, () -> { menuClick(37); });
        then(5, () -> { menuClick(4); });
        then(5, () -> { menuClick(38); });
        then(5, () -> { menuClick(0); });
        shot("df01_equipo");
        then(10, () -> Minecraft.getInstance().player.closeContainer());
        then(20, () -> {
            cmd("data get entity " + companionId(0) + " ArmorItems");
            log("DF tierra devuelta=" + itemCount("minecraft:dirt"));
        });
        then(10, () -> snap().company().defense().defenders().forEach(v -> log("DF defensor " + v.name() + " equipado=" + v.equipped()
                + " vida=" + v.hp() + "/" + v.maxHp())));
        // Cementerio: primero sin vallas (falta), luego completo.
        then(10, () -> {
            cmd("fill -8 -61 -8 -4 -61 -4 minecraft:grass_block");
            cmd("tp @s -6 -60 -6");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "graveyard"));
        then(20, () -> {
            logRecentNotices(1);
            cmd("fill -9 -60 -9 -9 -60 -3 minecraft:oak_fence");
            cmd("setblock -3 -60 -9 minecraft:lantern");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "graveyard"));
        then(20, () -> logRecentNotices(1));
        // Noche de desafío: el equipado defiende (arma en la mano).
        then(10, () -> act(PhoneAction.CHALLENGE_BRING_FORWARD, ""));
        then(10, () -> {
            cmd("caricraft desafio gracia 20");
            cmd("caricraft compania asedio");
            cmd("time set 14000");
        });
        then(140, () -> {
            logRecentNotices(2);
            cmd("data get entity " + companionId(0) + " HandItems");
            snap().company().defense().defenders().forEach(v -> log("DF noche " + v.name() + " defendiendo=" + v.defending()));
            log("DF asedio activo=" + snap().company().defense().raidActive());
        });
        then(260, () -> {
            cmd("execute if entity @e[tag=caricraft_raid] run say hay monstruos del asedio");
            log("DF oleadas=" + snap().company().defense().raidWaves());
        });
        // Muere el segundo aldeano dentro del cementerio: lápida.
        then(20, () -> {
            cmd("tp " + companionId(1) + " -6 -60 -6");
            cmd("kill @e[tag=caricraft_raid]");
        });
        then(10, () -> cmd("kill " + companionId(1)));
        then(30, () -> {
            logRecentNotices(2);
            cmd("execute if block -6 -60 -6 caricraft:tombstone run say lápida en su sitio");
            snap().company().defense().defenders().forEach(v -> log("DF tras morir " + v.name() + " caído=" + v.fallen() + " " + v.where()));
            cmd("tp @s -6 -60 -8 0 30");
            cmd("item replace entity @s hotbar.3 with minecraft:totem_of_undying[minecraft:custom_data={caricraft_totem:2}]");
            Minecraft.getInstance().player.getInventory().selected = 3;
        });
        shot("df02_lapida");
        then(10, () -> useOn(-6, -60, -6, net.minecraft.core.Direction.NORTH));
        then(30, () -> {
            logRecentNotices(1);
            cmd("execute unless block -6 -60 -6 caricraft:tombstone run say lápida usada");
            snap().company().defense().defenders().forEach(v -> log("DF tras revivir " + v.name() + " caído=" + v.fallen() + " vida=" + v.hp()));
            log("DF tótems=" + itemCount("minecraft:totem_of_undying"));
        });
        // Curar a todos y quedarse aquí.
        then(10, () -> {
            log("DF coste curar=" + snap().company().defense().healCost() + " saldo=" + snap().balance());
            act(PhoneAction.TOWN_HEAL, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            act2(PhoneAction.COMPANY_STAY, companionId(0), "here");
        });
        then(20, () -> {
            logRecentNotices(1);
            snap().company().defense().defenders().forEach(v -> log("DF quieto " + v.name() + "=" + v.staying()));
            phone().navigate(PhonePage.VILLAGE);
            phone().townTab = "defense";
        });
        shot("df03_defensa");
        then(20, () -> log("DF fin"));
    }

    /** Aldea 3: puesto de cada oficio, herramienta, casas con cama, convocar y ampliar (app Cari & Company). */
    private void scriptVillageWork() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("tp @s 0 -60 0 0 20");
            cmd("fill -14 -60 -14 14 -55 14 minecraft:air");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Oficios"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Oficios"));
        then(20, () -> cmd("caricraft compania contratar"));
        then(20, () -> cmd("caricraft compania contratar"));
        then(40, () -> {
            logRecentNotices(3);
            log("AP vecinos=" + snap().company().companions().size());
            cmd("caricraft compania corazones 20");
            cmd("tp " + companionId(0) + " 6 -60 10");
            cmd("tp " + companionId(1) + " -2 -60 -2");
        });
        // Sin granja declarada no hay oficio de granjero.
        then(10, () -> act2(PhoneAction.COMPANY_JOB, companionId(0), "farmer"));
        then(20, () -> {
            logRecentNotices(1);
            // Granja: 24 de cultivo, agua en el centro, cofre al lado y trigo maduro en dos filas.
            cmd("fill 4 -61 4 8 -61 8 minecraft:farmland");
            cmd("setblock 6 -61 6 minecraft:water");
            cmd("setblock 10 -60 8 minecraft:chest");
            cmd("fill 4 -60 4 8 -60 5 minecraft:wheat[age=7]");
            cmd("tp @s 10 -60 6");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "farm"));
        then(20, () -> {
            logRecentNotices(1);
            act2(PhoneAction.COMPANY_JOB, companionId(0), "farmer");
        });
        then(20, () -> {
            logRecentNotices(1);
            snap().company().manage().residents().forEach(r -> log("AP vecino " + r.name() + " oficio=" + r.profession() + " puesto="
                    + r.workplace() + "/" + r.workplaceOk() + " herramienta=" + r.tool() + ":" + r.toolState() + " casa='" + r.home() + "'"));
        });
        // Sin azada no trabaja: el trigo sigue maduro.
        then(300, () -> log("AP trigo maduro sin azada=" + ripeWheat()));
        then(10, () -> {
            cmd("item replace entity @s hotbar.4 with minecraft:iron_hoe");
            act2(PhoneAction.COMPANY_SUMMON, companionId(0), "");
        });
        then(10, () -> act2(PhoneAction.COMPANY_EQUIP, companionId(0), ""));
        then(15, () -> {
            logRecentNotices(1);
            log("AP menú abierto=" + Minecraft.getInstance().player.containerMenu.getClass().getSimpleName());
            menuClick(40);
        });
        then(5, () -> menuClick(5));
        shot("ap01_azada");
        then(10, () -> Minecraft.getInstance().player.closeContainer());
        then(20, () -> snap().company().manage().residents().stream().filter(r -> r.id().equals(companionId(0)))
                .forEach(r -> log("AP con azada herramienta=" + r.toolState())));
        then(500, () -> {
            log("AP trigo maduro con azada=" + ripeWheat());
            cmd("data get entity " + companionId(0) + " HandItems");
        });
        // Casa: cama, puerta y luz; se asigna la cama a un vecino y el otro no puede quitársela.
        then(10, () -> {
            cmd("setblock -6 -60 6 minecraft:red_bed[part=foot,facing=south]");
            cmd("setblock -6 -60 7 minecraft:red_bed[part=head,facing=south]");
            cmd("setblock -4 -60 6 minecraft:oak_door[half=lower]");
            cmd("setblock -4 -59 6 minecraft:oak_door[half=upper]");
            cmd("setblock -8 -60 8 minecraft:lantern");
            cmd("tp @s -6 -60 4");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "house"));
        then(20, () -> {
            logRecentNotices(1);
            snap().company().manage().beds().forEach(b -> log("AP cama " + b.key() + " dueño='" + b.owner() + "'"));
            act2(PhoneAction.COMPANY_HOME, companionId(0), snap().company().manage().beds().get(0).key());
        });
        then(20, () -> {
            logRecentNotices(1);
            act2(PhoneAction.COMPANY_HOME, companionId(1), snap().company().manage().beds().get(0).key());
        });
        then(20, () -> {
            logRecentNotices(1);
            snap().company().manage().beds().forEach(b -> log("AP cama tras asignar dueño='" + b.owner() + "'"));
        });
        // Convocar: el segundo vecino está lejos y viene al lado.
        then(10, () -> cmd("tp " + companionId(1) + " 40 -60 40"));
        then(20, () -> act2(PhoneAction.COMPANY_SUMMON, companionId(1), ""));
        then(20, () -> {
            logRecentNotices(1);
            Minecraft mc = Minecraft.getInstance();
            mc.level.getEntitiesOfClass(com.chicoestudioso.caricraft.entity.CompanionEntity.class, mc.player.getBoundingBox().inflate(64))
                    .forEach(e -> log("AP distancia " + e.getName().getString() + "=" + Math.round(e.distanceTo(mc.player))));
        });
        // Ampliar la granja: tamaño 2, radio 8, 150 Carins.
        then(10, () -> {
            log("AP saldo antes=" + snap().balance());
            snap().company().manage().places().stream().filter(p -> p.type().equals("farm")).findFirst()
                    .ifPresent(p -> act2(PhoneAction.TOWN_EXPAND, p.key(), ""));
        });
        then(20, () -> {
            logRecentNotices(1);
            log("AP saldo después=" + snap().balance());
            snap().company().manage().places().forEach(p -> log("AP sitio " + p.type() + " tamaño=" + p.size() + " radio=" + p.radius()
                    + " capacidad=" + p.capacity() + " trabajan=" + p.workers() + " ampliar=" + p.expandCost()));
        });
        then(10, () -> {
            phone().navigate(PhonePage.MANAGE);
            phone().manageTab = "residents";
            phone().manageFocus = null;
        });
        then(120, () -> { });
        shot("ap02_vecinos");
        then(10, () -> phone().manageTab = "places");
        shot("ap03_construcciones");
        then(20, () -> log("AP fin"));
    }

    /** Cofre comunitario y trabajo fuera de carga (rol CO). */
    private void scriptCommunal() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("tp @s 0 -60 0 0 20");
            cmd("fill -14 -60 -14 14 -55 14 minecraft:air");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Comunal"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Comunal"));
        then(20, () -> cmd("caricraft compania contratar"));
        then(40, () -> {
            cmd("caricraft compania corazones 20");
            cmd("tp " + companionId(0) + " 6 -60 10");
            // Granja de 24 de trigo maduro con agua y cofre (el cofre de la aldea).
            cmd("fill 4 -61 4 8 -61 8 minecraft:farmland");
            cmd("setblock 6 -61 6 minecraft:water");
            cmd("setblock 10 -60 8 minecraft:chest");
            cmd("fill 4 -60 4 8 -60 8 minecraft:wheat[age=7]");
            cmd("setblock 6 -60 6 minecraft:air");
            cmd("tp @s 10 -60 6");
            Minecraft mc = Minecraft.getInstance();
            for (int i = 0; i < 9; i++) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(mc.player.getInventory().getItem(i).getItem()).toString()
                        .equals("caricraft:cariphone")) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        // El cofre de la aldea: clic derecho con el CariPhone.
        then(10, () -> useBlock(new net.minecraft.core.BlockPos(10, -60, 8)));
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            act(PhoneAction.TOWN_BUILD, "farm");
        });
        then(20, () -> act2(PhoneAction.COMPANY_JOB, companionId(0), "farmer"));
        then(10, () -> {
            cmd("item replace entity @s hotbar.4 with minecraft:iron_hoe");
            act2(PhoneAction.COMPANY_SUMMON, companionId(0), "");
        });
        then(10, () -> act2(PhoneAction.COMPANY_EQUIP, companionId(0), ""));
        then(15, () -> menuClick(40));
        then(5, () -> menuClick(5));
        then(10, () -> {
            Minecraft.getInstance().player.closeContainer();
            logRecentNotices(4);
        });
        // A trabajar un rato (el trigo vuelve a madurar cada poco para que no pare).
        for (int i = 0; i < 6; i++) {
            then(100, () -> cmd("fill 4 -60 4 8 -60 8 minecraft:wheat[age=7] replace minecraft:wheat"));
        }
        then(100, () -> log("CO trigo maduro tras trabajar=" + ripeWheat()));
        // Cofre comunitario dentro de la aldea, con la mano vacía.
        then(10, () -> {
            cmd("setblock 0 -60 3 caricraft:communal_chest[facing=south]");
            cmd("tp @s 0 -60 1 0 30");
            Minecraft.getInstance().player.getInventory().selected = 8;
            cmd("item replace entity @s hotbar.8 with minecraft:air");
        });
        then(20, () -> useBlock(new net.minecraft.core.BlockPos(0, -60, 3)));
        then(40, () -> {
            logCommunal("abierto");
            log("CO pantalla=" + (Minecraft.getInstance().screen == null ? "ninguna" : Minecraft.getInstance().screen.getClass().getSimpleName()));
        });
        shot("co01_cofre_comunitario");
        then(10, () -> {
            log("CO trigo en el inventario antes=" + itemCount("minecraft:wheat"));
            act2(PhoneAction.COMMUNAL_TAKE, "minecraft:wheat", "half");
        });
        then(30, () -> {
            logRecentNotices(1);
            log("CO trigo en el inventario después=" + itemCount("minecraft:wheat"));
            logCommunal("tras sacar");
        });
        then(10, () -> Minecraft.getInstance().setScreen(null));
        // Lejos del cofre no se puede sacar.
        then(10, () -> cmd("tp @s 0 -60 -20"));
        then(20, () -> act2(PhoneAction.COMMUNAL_TAKE, "minecraft:wheat", "stack"));
        then(20, () -> logRecentNotices(1));
        // Un cofre comunitario fuera de la aldea no es de nadie.
        then(10, () -> {
            cmd("setblock 0 -60 -70 caricraft:communal_chest");
            cmd("tp @s 0 -60 -68");
        });
        then(20, () -> useBlock(new net.minecraft.core.BlockPos(0, -60, -70)));
        then(20, () -> {
            logRecentNotices(1);
            Minecraft.getInstance().setScreen(null);
            cmd("tp @s 10 -60 6");
        });
        // Fuera de carga: una hora calculada y cierre del día.
        then(20, () -> {
            logStore("antes de fuera");
            cmd("caricraft compania fuera 60");
        });
        then(20, () -> cmd("caricraft compania cerrar_dia"));
        then(30, () -> {
            logRecentNotices(2);
            logStore("tras cerrar el día");
        });
        then(240, () -> act(PhoneAction.REQUEST_SNAPSHOT, ""));
        then(20, () -> logStore("tras entregar al cofre de la aldea"));
        then(10, () -> phone().navigate(PhonePage.VILLAGE));
        then(10, () -> phone().townTab = "summary");
        then(40, () -> { });
        shot("co02_aldea_resumen");
        closePhone();
        then(10, () -> {
            cmd("tp @s 0 -60 1 0 30");
        });
        then(20, () -> useBlock(new net.minecraft.core.BlockPos(0, -60, 3)));
        then(40, () -> logCommunal("con la producción calculada"));
        shot("co03_cofre_tras_fuera");
        then(10, () -> Minecraft.getInstance().setScreen(null));
        then(20, () -> log("CO fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void logCommunal(String label) {
        PhoneSnapshot s = snap();
        PhoneSnapshot.CommunalView v = s == null ? null : s.communal();
        if (v == null) {
            log("CO " + label + ": sin vista");
            return;
        }
        log("CO " + label + ": estado=" + v.status() + " aldea=" + v.village() + " cosas=" + v.types() + "/" + v.maxTypes() + " total=" + v.total()
                + " " + v.items().stream().map(i -> i.item() + "x" + i.count()).toList());
    }

    private void logStore(String label) {
        PhoneSnapshot s = snap();
        var store = s == null || s.company() == null ? null : s.company().town().store();
        log("CO " + label + ": " + store);
    }

    private int ripeWheat() {
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        int ripe = 0;
        for (int x = 4; x <= 8; x++) {
            for (int z = 4; z <= 8; z++) {
                net.minecraft.world.level.block.state.BlockState state = level.getBlockState(new net.minecraft.core.BlockPos(x, -60, z));
                if (state.is(net.minecraft.world.level.block.Blocks.WHEAT) && state.getValue(net.minecraft.world.level.block.CropBlock.AGE) == 7) {
                    ripe++;
                }
            }
        }
        return ripe;
    }

    /** Aldea 3, parte 2: tablón «Buscan aldea» por CariChat, llegada sin cama, puestos, comprador y mercado negro. */
    private void scriptRecruitCommerce() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 20000");
            cmd("tp @s 0 -60 0 0 20");
            cmd("fill -16 -60 -16 16 -55 16 minecraft:air");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Mercado"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Mercado"));
        then(20, () -> {
            logRecentNotices(2);
            cmd("caricraft compania contratar");
            cmd("caricraft compania contratar");
            cmd("caricraft compania contratar");
        });
        then(20, () -> {
            cmd("caricraft compania corazones 25");
            // Casa con una cama libre, granja, cuartel y banco: lo que puede respaldar la aldea.
            cmd("setblock -8 -60 6 minecraft:red_bed[part=foot,facing=south]");
            cmd("setblock -8 -60 7 minecraft:red_bed[part=head,facing=south]");
            cmd("setblock -6 -60 6 minecraft:oak_door[half=lower]");
            cmd("setblock -6 -59 6 minecraft:oak_door[half=upper]");
            cmd("setblock -10 -60 8 minecraft:lantern");
            cmd("fill 4 -61 4 8 -61 8 minecraft:farmland");
            cmd("setblock 6 -61 6 minecraft:water");
            cmd("setblock 10 -60 8 minecraft:chest");
            cmd("fill 4 -60 4 8 -60 5 minecraft:wheat[age=7]");
            cmd("setblock 6 -60 -8 minecraft:white_bed[part=foot,facing=south]");
            cmd("setblock 6 -60 -7 minecraft:white_bed[part=head,facing=south]");
            cmd("setblock 8 -60 -8 minecraft:white_bed[part=foot,facing=south]");
            cmd("setblock 8 -60 -7 minecraft:white_bed[part=head,facing=south]");
            cmd("setblock 7 -60 -10 minecraft:bell");
            cmd("setblock -8 -60 -8 minecraft:lectern");
            cmd("setblock -9 -60 -8 minecraft:gold_block");
            cmd("setblock -10 -60 -8 minecraft:chest");
        });
        then(10, () -> cmd("tp @s -8 -60 4"));
        then(10, () -> act(PhoneAction.TOWN_BUILD, "house"));
        then(10, () -> cmd("tp @s 10 -60 6"));
        then(10, () -> act(PhoneAction.TOWN_BUILD, "farm"));
        then(10, () -> cmd("tp @s 7 -60 -6"));
        then(10, () -> act(PhoneAction.TOWN_BUILD, "barracks"));
        then(10, () -> cmd("tp @s -9 -60 -6"));
        then(10, () -> act(PhoneAction.TOWN_BUILD, "bank"));
        then(20, () -> {
            logRecentNotices(4);
            snap().company().manage().places().forEach(p -> log("RC sitio " + p.type() + " ok=" + p.ok()));
            cmd("tp @s 0 -60 0");
        });
        // El tablón se llena en el siguiente repaso (cada 10 s).
        then(240, () -> {
            logRecentNotices(1);
            snap().company().manage().candidates().forEach(c -> log("RC candidato " + c.name() + " busca=" + c.wish() + " forma="
                    + c.personality() + " interés=" + c.interest() + " estado=" + c.state()));
            log("RC hilos=" + snap().company().chat().threads().stream().filter(t -> t.candidate()).count());
            phone().navigate(PhonePage.MANAGE);
            phone().manageTab = "board";
        });
        shot("rc01_tablon");
        then(10, () -> {
            phone().navigate(PhonePage.CARICHAT);
            phone().selectChat(candidateId());
        });
        recruitSay("¡Hola! ¿Qué tal?");
        recruitSay("¿Qué buscas en una aldea?");
        recruitSay("¿Y qué más te importa?");
        then(10, () -> {
            var c = candidate();
            String pitch = String.join(" y ", c.revealed().stream().map(QaAutomation::topicWord).toList());
            log("RC le importa " + c.revealed() + " → «" + pitch + "»");
            act2(PhoneAction.CHAT_SEND, c.id(), "Aquí tenemos " + pitch);
        });
        then(100, () -> logCandidateReply());
        then(10, () -> act2(PhoneAction.CHAT_SEND, candidateId(), "Somos muchos vecinos"));
        then(100, () -> logCandidateReply());
        then(10, () -> act2(PhoneAction.CHAT_SEND, candidateId(), "Hay campo y un río precioso"));
        then(100, () -> logCandidateReply());
        shot("rc02_carichat");
        // Si no se ha convencido del todo hoy, se fuerza para probar la llegada.
        then(10, () -> {
            var c = candidate();
            log("RC tras hablar interés=" + c.interest() + " estado=" + c.state());
            if (!"coming".equals(c.state())) {
                cmd("caricraft compania convencer");
            }
        });
        then(20, () -> {
            logRecentNotices(1);
            arriving = candidate().id();
            cmd("caricraft compania llegar");
        });
        then(240, () -> {
            logRecentNotices(2);
            var arrived = snap().company().manage().residents().stream().filter(r -> r.id().equals(arriving)).findFirst();
            log("RC llegada vecino=" + arrived.map(r -> r.name() + " casa='" + r.home() + "' cargado=" + r.loaded()).orElse("no"));
            log("RC vecinos=" + snap().company().companions().size());
        });
        // Puestos: la primera vecina pasa a granjera y vende lo suyo.
        then(10, () -> act2(PhoneAction.COMPANY_JOB, companionId(0), "farmer"));
        then(20, () -> {
            logRecentNotices(1);
            snap().company().commerce().stalls().forEach(st -> log("RC puesto " + st.name() + " -" + st.discount() + "% " + st.goods().stream()
                    .map(g -> g.count() + "x" + g.item() + "=" + g.price() + "(" + g.basePrice() + ") quedan " + g.left()).toList()));
            log("RC saldo antes=" + snap().balance());
            act2(PhoneAction.GOODS_BUY, companionId(0), "0");
        });
        then(20, () -> {
            logRecentNotices(1);
            var g = snap().company().commerce().stalls().get(0).goods().get(0);
            log("RC comprado " + g.item() + " en inventario=" + itemCount(g.item()) + " saldo=" + snap().balance() + " quedan=" + g.left());
        });
        // Comprador: hoy viene (comando), vende trigo del inventario y del cofre.
        then(10, () -> {
            cmd("caricraft compania comprador");
            cmd("give @s minecraft:wheat 64");
            cmd("give @s minecraft:oak_log 32");
        });
        then(20, () -> {
            var c = snap().company().commerce();
            log("RC comprador hoy=" + c.buyerToday() + " tope=" + c.buyerRoom() + " extra=" + c.buyerBonus() + " tesorería="
                    + snap().company().town().treasury());
            phone().navigate(PhonePage.VILLAGE);
            phone().townTab = "commerce";
        });
        shot("rc03_comercio");
        then(10, () -> act2(PhoneAction.BUYER_SELL, "minecraft:wheat", "inventory"));
        then(20, () -> {
            logRecentNotices(1);
            log("RC tras vender trigo=" + itemCount("minecraft:wheat") + " tesorería=" + snap().company().town().treasury()
                    + " tope=" + snap().company().commerce().buyerRoom());
            act2(PhoneAction.BUYER_SELL, "*", "inventory");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("RC tras vender todo troncos=" + itemCount("minecraft:oak_log") + " tesorería=" + snap().company().town().treasury());
            log("RC retirar hoy=" + snap().company().commerce().withdrawRoom() + " saldo=" + snap().balance());
            act(PhoneAction.TOWN_COLLECT, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("RC tras retirar saldo=" + snap().balance() + " tesorería=" + snap().company().town().treasury());
            act(PhoneAction.TOWN_COLLECT, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            cmd("caricraft compania mercado_negro");
        });
        then(20, () -> {
            logRecentNotices(1);
            var c = snap().company().commerce();
            log("RC mercado negro abierto=" + c.blackOpen() + " quedan ticks=" + c.blackLeft());
            for (int i = 0; i < c.black().size(); i++) {
                var o = c.black().get(i);
                log("RC rareza " + i + " " + o.kind() + " " + o.count() + "x" + o.item() + " " + o.extra() + " = " + o.price());
            }
            act2(PhoneAction.BLACK_BUY, "0", "");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("RC tótems=" + itemCount("minecraft:totem_of_undying") + " pokémon antes=" + snap().cobbleverse().party().size());
            var c = snap().company().commerce();
            for (int i = 0; i < c.black().size(); i++) {
                if ("pokemon".equals(c.black().get(i).kind()) || "book".equals(c.black().get(i).kind())) {
                    act2(PhoneAction.BLACK_BUY, String.valueOf(i), "");
                }
            }
        });
        then(30, () -> {
            logRecentNotices(2);
            log("RC libros=" + itemCount("minecraft:enchanted_book") + " pokémon después=" + snap().cobbleverse().party().size());
            snap().company().commerce().black().forEach(o -> log("RC rareza " + o.kind() + " vendida=" + o.sold()));
            phone().navigate(PhonePage.VILLAGE);
            phone().townTab = "commerce";
        });
        then(100, () -> phone().scrollTo(330));
        shot("rc04_mercado_negro");
        then(10, () -> phone().scrollTo(100_000));
        shot("rc05_puestos");
        // Banco: con la construcción declarada y un banquero, las ganancias llevan un +2 % (un premio de 100 da 102).
        then(10, () -> {
            log("RC banco antes extra=" + snap().company().commerce().bankBonus() + " saldo=" + snap().balance());
            LG_BEFORE[0] = String.valueOf(snap().balance());
            cmd("caricraft misiones premio Dev1 banco.sin_banquero 100");
        });
        then(20, () -> {
            log("RC premio sin banquero: +" + (snap().balance() - Long.parseLong(LG_BEFORE[0])));
            act2(PhoneAction.COMPANY_JOB, companionId(1), "banker");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("RC banco con banquero extra=" + snap().company().commerce().bankBonus());
            LG_BEFORE[0] = String.valueOf(snap().balance());
            cmd("caricraft misiones premio Dev1 banco.con_banquero 100");
        });
        then(20, () -> {
            log("RC premio con banquero: +" + (snap().balance() - Long.parseLong(LG_BEFORE[0])));
            phone().navigate(PhonePage.VILLAGE);
            phone().townTab = "commerce";
        });
        then(40, () -> phone().scrollTo(0));
        shot("rc06_banco");
        then(20, () -> log("RC fin"));
    }

    private String arriving = "";

    private static PhoneSnapshot.CandidateView candidate() {
        return snap().company().manage().candidates().stream().filter(c -> c.id().equals(chatTarget)).findFirst()
                .orElse(snap().company().manage().candidates().get(0));
    }

    private static String chatTarget = "";

    private static String candidateId() {
        if (chatTarget.isEmpty()) {
            chatTarget = snap().company().manage().candidates().get(0).id();
        }
        return chatTarget;
    }

    private void recruitSay(String text) {
        then(10, () -> act2(PhoneAction.CHAT_SEND, candidateId(), text));
        then(100, () -> logCandidateReply());
    }

    private static void logCandidateReply() {
        var chat = snap().company().chat();
        if (!chat.messages().isEmpty()) {
            var last = chat.messages().get(chat.messages().size() - 1);
            log("RC respuesta " + (last.npc() ? last.text() + " " + last.args() : "(sin respuesta) " + last.text()));
        }
        var c = candidate();
        log("RC interés=" + c.interest() + " estado=" + c.state() + " pistas=" + c.revealed() + " mensajes=" + c.talksLeft());
    }

    private static String topicWord(String topic) {
        return switch (topic) {
            case "home" -> "una casa con cama libre";
            case "work" -> "trabajo";
            case "safety" -> "guardias y un cuartel";
            case "money" -> "un banco";
            case "friends" -> "muchos vecinos";
            case "nature" -> "campo y granjas";
            default -> "pokemon";
        };
    }

    /** App Desafío: incrementos de poder y pases para saltar noches (los asedios no se saltan). */
    private void scriptChallengePasses() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 1000");
            cmd("gamerule doDaylightCycle false");
            cmd("carins give Dev1 3000");
            cmd("caricraft desafio gracia 0");
        });
        then(40, () -> {
            var c = snap().challenge();
            var p = c.power();
            log("CP nivel=" + c.level() + " faltan=" + c.nightsUntilForced() + " pases=" + p.passes() + "/" + p.maxPasses() + " progreso="
                    + p.passProgress() + "/" + p.passEvery() + " coste=" + p.skipCost());
            log("CP ahora vida=" + p.now().health() + " daño=" + p.now().damage() + " élite=" + p.now().elite() + " escuadrones="
                    + p.now().squads() + "x" + p.now().squadSize() + " pokémon=" + p.pokemonNow());
            log("CP siguiente " + (p.next() == null ? "máximo" : "vida=" + p.next().health() + " daño=" + p.next().damage()
                    + " pokémon=" + p.pokemonNext()));
            act(PhoneAction.CHALLENGE_SKIP, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            cmd("caricraft desafio pases 2");
        });
        then(20, () -> {
            phone().navigate(PhonePage.CHALLENGE);
        });
        then(100, () -> phone().scrollTo(215));
        shot("cp01_poder");
        then(10, () -> phone().scrollTo(640));
        shot("cp02_pases");
        then(10, () -> {
            log("CP antes saldo=" + snap().balance() + " faltan=" + snap().challenge().nightsUntilForced());
            act(PhoneAction.CHALLENGE_SKIP, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            var c = snap().challenge();
            log("CP después saldo=" + snap().balance() + " faltan=" + c.nightsUntilForced() + " pases=" + c.power().passes()
                    + " saltadas=" + c.power().skipped());
            // Con un asedio pendiente no se puede saltar.
            act(PhoneAction.COMPANY_FOUND, "Villa Pases");
        });
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Pases"));
        then(20, () -> cmd("caricraft compania asedio"));
        then(20, () -> {
            log("CP asedio pendiente=" + snap().challenge().power().raidNext());
            act(PhoneAction.CHALLENGE_SKIP, "");
        });
        then(20, () -> {
            logRecentNotices(1);
            log("CP pases tras asedio=" + snap().challenge().power().passes());
        });
        then(20, () -> log("CP fin"));
    }

    /** CobbleCari: paneles destacados (gacha) con garantizado, destacado con aura y premios. */
    private void scriptBanners() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clear @s");
            cmd("cobbledollars give @s 1000000");
        });
        then(80, () -> phone().openCobbleCentro());
        then(40, () -> {
            var b = snap().cobbleverse().banner();
            log("GA panel=" + b.id() + " especie=" + b.species() + " mov=" + b.move() + " naturaleza=" + b.nature() + " quedan días="
                    + b.daysLeft() + " pity=" + b.pity() + " próxima=" + b.nextChance() + " tiradas hoy=" + b.pullsLeft());
            cc().select(CobbleCentroScreen.Tab.BANNERS);
        });
        shot("ga01_panel");
        // Primero el garantizado (con el equipo vacío, sale el primero), luego 10 tiradas normales.
        then(10, () -> cmd("caricraft panel pity 79"));
        then(20, () -> act(PhoneAction.CV_BANNER_PULL, "1"));
        then(40, () -> {
            logRecentNotices(1);
            var cv = snap().cobbleverse();
            log("GA tras garantizado: pity=" + cv.banner().pity() + " último=" + cv.banner().last().results());
            act(PhoneAction.CV_BANNER_PULL, "10");
        });
        then(40, () -> {
            logRecentNotices(1);
            var b = snap().cobbleverse().banner();
            log("GA tras 10: pity=" + b.pity() + " quedan=" + b.pullsLeft() + " resultados=" + b.last().results().stream()
                    .map(r -> r.tier() + ":" + (r.species().isEmpty() ? r.count() + "x" + r.item() : r.species() + (r.shiny() ? "*" : ""))).toList());
            snap().cobbleverse().party().forEach(m -> log("GA equipo " + m.species() + " mote='" + m.nickname() + "' nivel=" + m.level()
                    + " IV=" + m.ivTotal() + " aspectos=" + m.aspects()));
        });
        shot("ga02_resultado");
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("caricraft desafio pokemon");
        });
        then(60, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.level.entitiesForRendering().forEach(e -> {
                String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
                if ("cobblemon:pokemon".equals(type) && e.distanceTo(mc.player) < 16) {
                    double dx = e.getX() - mc.player.getX();
                    double dz = e.getZ() - mc.player.getZ();
                    float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
                    cmd("tp @s " + (e.getX() - Math.cos(Math.toRadians(yaw + 90)) * 3.5) + " " + e.getY() + " "
                            + (e.getZ() - Math.sin(Math.toRadians(yaw + 90)) * 3.5) + " " + yaw + " 15");
                    log("GA fuera " + e.getName().getString());
                }
            });
        });
        then(40, () -> { });
        shot("ga03_aura");
        then(20, () -> log("GA fin"));
    }


    private static void logLeague(String label) {
        var l = snap().cobbleverse().league();
        if (l == null) {
            log("LG " + label + ": sin liga");
            return;
        }
        log("LG " + label + ": categoría=" + l.tier() + " máx=" + l.maxLevel() + " bloqueo='" + l.lock() + "' " + l.lockArgs()
                + " levelCap=" + l.levelCap() + " campeones=" + l.champions() + " puntos=" + l.points() + " puesto=" + l.position()
                + " combatesHoy=" + l.battlesLeft() + " victoriasTotales=" + l.totalWins() + " pendiente=" + l.pending());
        l.trainers().forEach(t -> log("LG   rival " + t.id() + " '" + t.name() + "' " + t.team() + (t.beaten() ? " (vencido)" : "")));
        l.team().forEach(m -> log("LG   mío " + m.species() + " nivel=" + m.level() + " combate=" + m.battleLevel() + " etapaDesde="
                + m.stageMinLevel() + " vale=" + m.eligible()));
        l.standings().forEach(st -> log("LG   clasif #" + st.position() + " " + st.name() + " " + st.points() + "pts " + st.wins() + "v"));
    }

    private static String partyLevels() {
        return snap().cobbleverse().party().stream().map(m -> m.species() + ":" + m.level()).toList().toString();
    }

    private static final String[] LG_BEFORE = {""};

    /** Pokémon del jugador que hay fuera cerca (las copias de la liga deben recogerse al acabar el combate). */
    private static String ownedPokemonOut() {
        var mc = Minecraft.getInstance();
        var mine = mc.level.getEntitiesOfClass(com.cobblemon.mod.common.entity.pokemon.PokemonEntity.class,
                mc.player.getBoundingBox().inflate(48), e -> mc.player.getUUID().equals(e.getOwnerUUID()));
        return mine.size() + " " + mine.stream().map(e -> e.getPokemon().getSpecies().getName()).toList();
    }

    private void scriptLeague() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> QaAutoBattle.tick());
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 0 10");
            cmd("clearparty @s");
            cmd("caricraft liga categoria bronze");
        });
        then(20, () -> {
            cmd("pokegive alakazam level=40");
            cmd("pokegive gengar level=40");
            cmd("pokegive arcanine level=40");
            cmd("pokegive gyarados level=40");
            cmd("pokegive charmeleon level=30");
            cmd("pokegive charizard level=50");
        });
        then(40, () -> cmd("caricraft liga recargar"));
        then(60, () -> phone().openCobbleCentro());
        then(40, () -> {
            logLeague("inicio");
            LG_BEFORE[0] = partyLevels();
            log("LG equipo real antes: " + LG_BEFORE[0]);
            cc().select(CobbleCentroScreen.Tab.LEAGUE);
        });
        shot("lg01_liga");
        then(10, () -> {
            var l = snap().cobbleverse().league();
            if (l != null && !l.trainers().isEmpty()) {
                log("LG reto a " + l.trainers().get(0).id());
                act(PhoneAction.CV_LEAGUE_CHALLENGE, l.trainers().get(0).id());
            }
        });
        then(60, () -> {
            logRecentNotices(1);
            log("LG en combate=" + QaAutoBattle.inBattle());
        });
        then(80, () -> { });
        shot("lg02_combate");
        when(() -> QaAutoBattle.seenBattle && !QaAutoBattle.inBattle() || QaAutoBattle.turns > 300, () -> log("LG combate terminado tras "
                + QaAutoBattle.turns + " turnos; míos fuera: " + ownedPokemonOut()));
        then(60, () -> {
            log("LG míos fuera 3 s después: " + ownedPokemonOut());
            logRecentNotices(2);
            String after = partyLevels();
            log("LG equipo real después: " + after + (after.equals(LG_BEFORE[0]) ? " (igual)" : " (CAMBIÓ)"));
            Minecraft.getInstance().setScreen(null);
        });
        then(20, () -> phone().openCobbleCentro());
        then(40, () -> {
            logLeague("tras combate");
            cc().select(CobbleCentroScreen.Tab.LEAGUE);
        });
        shot("lg03_tras_combate");
        then(10, () -> cmd("caricraft liga semana"));
        then(60, () -> {
            logRecentNotices(1);
            logLeague("semana cerrada");
        });
        shot("lg04_premios");
        then(10, () -> act(PhoneAction.CV_LEAGUE_CLAIM, ""));
        then(40, () -> {
            logRecentNotices(1);
            logLeague("tras cobrar");
            cc().league.showTable = true;
            for (int i = 0; i < 40; i++) {
                cc().mouseScrolled(640, 360, 0, -1);
            }
        });
        shot("lg05_tabla");
        then(20, () -> log("LG fin"));
    }


    private static String armorAttrs() {
        var p = Minecraft.getInstance().player;
        return "armadura=" + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)
                + " dureza=" + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS)
                + " vidaMax=" + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                + " empuje=" + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)
                + " velocidad=" + String.format(java.util.Locale.ROOT, "%.4f",
                p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
    }

    /** Elige, de las opciones pendientes de la pieza del hueco {@code slot}, la que empiece por alguno de {@code wanted}. */
    private static void chooseArmor(int slot, String... wanted) {
        var item = snap().mech().items().stream().filter(i -> i.slot() == slot).findFirst().orElse(null);
        if (item == null || item.pending().isEmpty()) {
            log("MA sin opciones en " + slot);
            return;
        }
        int pick = 0;
        outer:
        for (String w : wanted) {
            for (int k = 0; k < item.pending().size(); k++) {
                if (item.pending().get(k).startsWith(w + ":")) {
                    pick = k;
                    break outer;
                }
            }
        }
        log("MA hueco " + slot + " opciones=" + item.pending() + " elijo=" + item.pending().get(pick));
        act2(PhoneAction.MECH_CHOOSE, String.valueOf(slot), String.valueOf(pick));
    }

    private void scriptMechArmor() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("clear @s");
            cmd("carins give Dev1 9000");
            cmd("item replace entity @s armor.chest with minecraft:diamond_chestplate");
            cmd("item replace entity @s armor.feet with minecraft:diamond_boots");
            cmd("give @s minecraft:diamond_block 3");
            cmd("give @s minecraft:emerald_block 3");
        });
        then(30, () -> act(PhoneAction.BUY_ITEM, "mech_infuser"));
        then(20, () -> act(PhoneAction.MECH_DELIVER, ""));
        for (int i = 0; i < 8; i++) {
            then(6, () -> act(PhoneAction.MECH_BUY_ORBS, "16"));
        }
        then(30, () -> {
            logRecentNotices(1);
            log("MA antes: " + armorAttrs());
            snap().mech().items().forEach(i -> log("MA objeto hueco=" + i.slot() + " " + i.item() + " tipo=" + i.kind()));
        });
        // Peto (hueco 38): seis infusiones eligiendo vida máxima o armadura.
        for (int i = 0; i < 6; i++) {
            then(12, () -> act(PhoneAction.MECH_INFUSE, "38"));
            then(12, () -> chooseArmor(38, "max_health", "armor", "toughness"));
        }
        // Botas (hueco 36): cuatro infusiones eligiendo velocidad.
        for (int i = 0; i < 4; i++) {
            then(12, () -> act(PhoneAction.MECH_INFUSE, "36"));
            then(12, () -> chooseArmor(36, "move_speed", "armor", "max_health"));
        }
        then(40, () -> {
            logRecentNotices(2);
            log("MA después (puesta): " + armorAttrs());
            snap().mech().items().stream().filter(i -> i.slot() == 38 || i.slot() == 36)
                    .forEach(i -> log("MA pieza " + i.kind() + " nivel=" + i.level() + " estadísticas=" + i.picks()));
            phone().navigate(PhonePage.MECH_INFUSER);
            phone().mechSlot = 38;
        });
        shot("ma01_peto");
        // Quitar el peto: sus atributos tienen que desaparecer.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("item replace entity @s hotbar.4 from entity @s armor.chest");
            cmd("item replace entity @s armor.chest with minecraft:air");
        });
        then(40, () -> log("MA sin peto (en la barra): " + armorAttrs()));
        then(10, () -> {
            cmd("item replace entity @s armor.chest from entity @s hotbar.4");
            cmd("item replace entity @s hotbar.4 with minecraft:air");
        });
        then(40, () -> log("MA peto puesto otra vez: " + armorAttrs()));
        then(10, () -> log("MA fin"));
    }


    // ------------------------------------------------------------------ rol GG: Caritech 4 (gadgets)

    /** Gigaconstructor, portabaterías y los cuatro gadgets en supervivencia (materiales y energía de verdad). */
    private void scriptGadgets() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("effect give @s minecraft:saturation 99999 1 true");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("fill -12 -60 -10 12 -45 20 air");
            cmd("gamerule sendCommandFeedback false");
            cmd("tp @s 0 -60 -7 0 30");
            cmd("clear @s");
            cmd("carins give @s 2000");
            cmd("setblock 2 -60 -6 minecraft:crafting_table");
            cmd("give @s caricraft:circuit 11");
            cmd("give @s caricraft:copper_coil 6");
            cmd("give @s minecraft:iron_ingot 28");
            cmd("give @s minecraft:redstone 8");
            cmd("give @s minecraft:diamond 2");
            cmd("give @s minecraft:iron_pickaxe");
            cmd("give @s minecraft:gold_ingot 4");
            cmd("give @s minecraft:leather 2");
            cmd("give @s minecraft:chest");
            cmd("give @s caricraft:battery_iron[team_reborn_energy:energy=1000000] 3");
        });
        then(30, () -> act(PhoneAction.BUY_ITEM, "gigaconstructor"));
        then(20, () -> act(PhoneAction.GIGA_OPEN, ""));
        then(20, () -> {
            logRecentNotices(2);
            log("GG menú: " + Minecraft.getInstance().player.containerMenu.getClass().getSimpleName());
        });
        for (int i = 0; i < 5; i++) {
            final int recipe = i;
            then(6, () -> Minecraft.getInstance().gameMode.handleInventoryButtonClick(Minecraft.getInstance().player.containerMenu.containerId, recipe));
        }
        then(20, () -> logGadgetItems("GG tras fabricar"));
        then(5, () -> quickMove("caricraft:battery_iron"));
        then(5, () -> quickMove("caricraft:building_gadget"));
        then(45, () -> log("GG energía: Gigaconstructor=" + gigaEnergy() + " constructor=" + energyOf("caricraft:building_gadget")));
        shot("gg01_gigaconstructor");
        then(5, () -> quickMoveSlot(1));
        then(5, () -> quickMove("caricraft:copy_paste_gadget"));
        then(45, () -> log("GG energía: Gigaconstructor=" + gigaEnergy() + " copiar=" + energyOf("caricraft:copy_paste_gadget")));
        then(5, () -> quickMoveSlot(1));
        then(5, () -> Minecraft.getInstance().player.closeContainer());
        // Portabaterías: dos baterías dentro y la carga encendida (carga los otros dos gadgets).
        then(10, () -> {
            bring("caricraft:battery_pack");
        });
        then(5, () -> Minecraft.getInstance().gameMode.useItem(Minecraft.getInstance().player, net.minecraft.world.InteractionHand.MAIN_HAND));
        then(15, () -> {
            log("GG menú portabaterías: " + Minecraft.getInstance().player.containerMenu.getClass().getSimpleName());
            quickMove("caricraft:battery_iron");
        });
        then(5, () -> quickMove("caricraft:battery_iron"));
        then(5, () -> Minecraft.getInstance().gameMode.handleInventoryButtonClick(Minecraft.getInstance().player.containerMenu.containerId, 0));
        shot("gg02_portabaterias");
        then(5, () -> Minecraft.getInstance().player.closeContainer());
        then(50, () -> log("GG carga del portabaterías: intercambio=" + energyOf("caricraft:exchanging_gadget") + " destrucción="
                + energyOf("caricraft:destruction_gadget") + " pack=" + energyOf("caricraft:battery_pack")));

        // Construcción: material, columna vertical, suelo y deshacer.
        then(5, () -> {
            cmd("tp @s 0 -60 -7 0 30");
            cmd("setblock 1 -60 -4 minecraft:stone_bricks");
            cmd("give @s minecraft:stone_bricks 64");
            bring("caricraft:building_gadget");
        });
        sneakUse(1, -60, -4, net.minecraft.core.Direction.UP);
        then(10, () -> {
            log("GG material: " + overlay());
            act2(PhoneAction.GADGET_SET, "mode", "vertical_column");
        });
        then(8, () -> {
            act2(PhoneAction.GADGET_SET, "range", "5");
            cmd("tp @s 0 -60 -3 0 30");
        });
        then(8, () -> useOn(0, -61, 0, net.minecraft.core.Direction.UP));
        then(20, () -> log("GG columna: bloques=" + count("minecraft:stone_bricks", 0, -60, 0, 0, -50, 0) + " inventario="
                + itemCount("minecraft:stone_bricks") + " energía=" + energyOf("caricraft:building_gadget") + " | " + overlay()));
        then(5, () -> act2(PhoneAction.GADGET_SET, "mode", "horizontal_wall"));
        then(8, () -> {
            act2(PhoneAction.GADGET_SET, "range", "3");
            cmd("tp @s -3 -60 -1 0 30");
        });
        then(8, () -> useOn(-3, -61, 3, net.minecraft.core.Direction.UP));
        then(20, () -> log("GG suelo: bloques=" + count("minecraft:stone_bricks", -6, -60, 0, 0, -60, 6) + " inventario="
                + itemCount("minecraft:stone_bricks") + " | " + overlay()));
        then(5, () -> act(PhoneAction.GADGET_UNDO, ""));
        then(20, () -> {
            logRecentNotices(1);
            log("GG deshacer suelo: bloques=" + count("minecraft:stone_bricks", -6, -60, 0, 0, -60, 6) + " inventario="
                    + itemCount("minecraft:stone_bricks"));
        });
        // Vista previa de un muro vertical de 5.
        then(5, () -> {
            act2(PhoneAction.GADGET_SET, "mode", "vertical_wall");
            cmd("tp @s -1 -60 -7 0 35");
        });
        then(8, () -> act2(PhoneAction.GADGET_SET, "range", "5"));
        shot("gg03_vista_previa");

        // Intercambio: superficie de 3×3 de hierba a tablones (devuelve la hierba).
        then(5, () -> {
            cmd("tp @s 0 -60 -7 0 30");
            cmd("setblock -1 -60 -4 minecraft:oak_planks");
            cmd("give @s minecraft:oak_planks 20");
            bring("caricraft:exchanging_gadget");
        });
        sneakUse(-1, -60, -4, net.minecraft.core.Direction.UP);
        then(8, () -> {
            act2(PhoneAction.GADGET_SET, "range", "3");
            cmd("tp @s -3 -60 -1 0 30");
        });
        then(8, () -> useOn(-3, -61, 3, net.minecraft.core.Direction.UP));
        then(20, () -> log("GG intercambio: tablones en el suelo=" + count("minecraft:oak_planks", -6, -61, 0, 0, -61, 6) + " tablones="
                + itemCount("minecraft:oak_planks") + " hierba devuelta=" + itemCount("minecraft:grass_block") + " | " + overlay()));

        // Destrucción: caja 3×3×1 contra la columna (quita 3) y deshacer.
        then(5, () -> {
            bring("caricraft:destruction_gadget");
            cmd("tp @s 0 -60 -3 0 0");
        });
        then(8, () -> useOn(0, -58, 0, net.minecraft.core.Direction.NORTH));
        then(20, () -> log("GG destrucción: columna=" + count("minecraft:stone_bricks", 0, -60, 0, 0, -50, 0) + " | " + overlay()));
        then(5, () -> act(PhoneAction.GADGET_UNDO, ""));
        then(20, () -> log("GG deshacer destrucción: columna=" + count("minecraft:stone_bricks", 0, -60, 0, 0, -50, 0)));

        // Copiar y pegar: caseta 3×3×3 de tablones con puerta y antorcha dentro.
        then(5, () -> {
            cmd("fill 6 -60 6 8 -58 8 minecraft:oak_planks hollow");
            cmd("setblock 7 -59 7 minecraft:torch");
            cmd("setblock 7 -60 6 minecraft:oak_door[half=lower,facing=north]");
            cmd("setblock 7 -59 6 minecraft:oak_door[half=upper,facing=north]");
            bring("caricraft:copy_paste_gadget");
            cmd("tp @s 7 -60 3 0 20");
        });
        then(10, () -> useOn(6, -60, 6, net.minecraft.core.Direction.UP));
        then(10, () -> log("GG esquina 1: " + overlay()));
        sneakUse(8, -58, 8, net.minecraft.core.Direction.UP);
        then(15, () -> log("GG copiado: " + overlay() + " materiales=" + com.chicoestudioso.caricraft.item.GadgetData.materials(held())));
        then(5, () -> Minecraft.getInstance().setScreen(new com.chicoestudioso.caricraft.client.caritech.GadgetScreen(
                net.minecraft.world.InteractionHand.MAIN_HAND)));
        shot("gg04_materiales");
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("give @s minecraft:oak_door");
            cmd("give @s minecraft:torch");
            act2(PhoneAction.GADGET_SET, "mode", "paste");
            // Pegar de lejos (10 bloques): sin bloque al alcance de la mano, el servidor traza el rayo del gadget.
            cmd("tp @s 5 -60 -2 facing 0 -61 8");
        });
        then(10, () -> {
            log("GG mirando a: " + Minecraft.getInstance().hitResult.getType());
            Minecraft.getInstance().gameMode.useItem(Minecraft.getInstance().player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        then(25, () -> log("GG pegado: tablones=" + count("minecraft:oak_planks", -1, -60, 1, 5, -58, 7) + " puerta="
                + count("minecraft:oak_door", -1, -60, 1, 5, -58, 7) + " antorcha=" + count("minecraft:torch", -1, -60, 1, 5, -58, 7)
                + " tablones en inventario=" + itemCount("minecraft:oak_planks") + " | " + overlay()));
        then(5, () -> cmd("tp @s 6 -58 -3 facing 2 -59 4"));
        shot("gg05_pegado");
        then(5, () -> act(PhoneAction.GADGET_UNDO, ""));
        then(20, () -> {
            logRecentNotices(1);
            log("GG deshacer pegado: tablones=" + count("minecraft:oak_planks", -1, -60, 1, 5, -58, 7) + " inventario="
                    + itemCount("minecraft:oak_planks") + " puertas=" + itemCount("minecraft:oak_door"));
        });

        // Aventura: no se puede construir.
        then(5, () -> {
            cmd("gamemode adventure");
            cmd("tp @s -6 -60 -5 0 30");
            bring("caricraft:building_gadget");
        });
        then(10, () -> useOn(-6, -61, -2, net.minecraft.core.Direction.UP));
        then(20, () -> log("GG aventura: bloques=" + count("minecraft:stone_bricks", -9, -60, -5, -3, -50, 1)));
        then(5, () -> {
            cmd("gamemode survival");
            Minecraft.getInstance().setScreen(new PhoneScreen());
            phone().navigate(PhonePage.GIGACONSTRUCTOR);
        });
        shot("gg06_app");
        then(10, () -> log("GG fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void sneakUse(int x, int y, int z, net.minecraft.core.Direction face) {
        then(5, () -> Minecraft.getInstance().options.keyShift.setDown(true));
        then(6, () -> useOn(x, y, z, face));
        then(6, () -> Minecraft.getInstance().options.keyShift.setDown(false));
    }

    private static net.minecraft.world.item.ItemStack held() {
        return Minecraft.getInstance().player.getMainHandItem();
    }

    /** Pone el objeto en la mano (si está en la mochila, lo cambia al último hueco de la barra). */
    private static void bring(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (new ItemStackLike(inv.getItem(i)).id().equals(itemId)) {
                inv.selected = i;
                return;
            }
        }
        for (int i = 9; i < 36; i++) {
            if (new ItemStackLike(inv.getItem(i)).id().equals(itemId)) {
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, i, 8,
                        net.minecraft.world.inventory.ClickType.SWAP, mc.player);
                inv.selected = 8;
                return;
            }
        }
        log("GG no encuentro " + itemId);
    }

    private static void quickMove(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        var menu = mc.player.containerMenu;
        int best = -1;
        long bestEnergy = -1;
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (slot.container == mc.player.getInventory() && slot.hasItem() && new ItemStackLike(slot.getItem()).id().equals(itemId)) {
                long e = team.reborn.energy.api.base.SimpleEnergyItem.getStoredEnergyUnchecked(slot.getItem());
                if (e > bestEnergy) {
                    best = i;
                    bestEnergy = e;
                }
            }
        }
        if (best < 0) {
            log("GG sin " + itemId + " en el menú");
            return;
        }
        quickMoveSlot(best);
    }

    private static void quickMoveSlot(int index) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, index, 0,
                net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
    }

    private static long gigaEnergy() {
        return Minecraft.getInstance().player.containerMenu instanceof com.chicoestudioso.caricraft.menu.GigaconstructorMenu m ? m.energy() : -1;
    }

    private static String energyOf(String itemId) {
        var inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            if (!stack.isEmpty() && new ItemStackLike(stack).id().equals(itemId)) {
                if (stack.getItem() instanceof com.chicoestudioso.caricraft.item.BatteryPackItem) {
                    return com.chicoestudioso.caricraft.item.BatteryPackItem.stored(stack) + "";
                }
                return team.reborn.energy.api.base.SimpleEnergyItem.getStoredEnergyUnchecked(stack) + "";
            }
        }
        return "(no está)";
    }

    private static int count(String blockId, int x1, int y1, int z1, int x2, int y2, int z2) {
        var level = Minecraft.getInstance().level;
        int n = 0;
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
            if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString().equals(blockId)) {
                n++;
            }
        }
        return n;
    }

    private static void logGadgetItems(String label) {
        StringBuilder b = new StringBuilder(label).append(":");
        for (String id : new String[]{"caricraft:building_gadget", "caricraft:exchanging_gadget", "caricraft:destruction_gadget",
                "caricraft:copy_paste_gadget", "caricraft:battery_pack", "caricraft:circuit", "caricraft:copper_coil", "minecraft:iron_ingot"}) {
            b.append(' ').append(id.substring(id.indexOf(':') + 1)).append('=').append(itemCount(id));
        }
        log(b.toString());
    }

    // ------------------------------------------------------------------ rol CB: casino y club de entrenadores

    private static PhoneSnapshot.ClubView club() {
        return snap() == null ? null : snap().club();
    }

    private static void logClub(String label) {
        PhoneSnapshot.ClubView v = club();
        if (v == null) {
            log("CB " + label + ": sin vista");
            return;
        }
        log("CB " + label + ": estado=" + v.status() + " nivel=" + v.townLevel() + "/" + v.minLevel() + " apuestas=" + v.minBet() + "-" + v.maxBet()
                + " entrenadores=" + v.trainers().size() + " candidatos=" + v.candidates().size() + " cartelera=" + v.card().size()
                + " conocidas=" + v.known() + " saldo=" + snap().balance());
        for (var t : v.trainers()) {
            log("CB   entrenador " + t.name() + " nv" + t.level() + " equipo=" + t.team().stream().map(m -> m.species() + "(" + String.join("/", m.types())
                    + ",hp" + m.maxHp() + ")").toList() + " " + t.wins() + "-" + t.losses() + " entrenar=" + t.trainCost() + (t.trainedToday() ? " (hoy ya)" : ""));
        }
        for (var m : v.card()) {
            log("CB   combate " + m.index() + ": " + m.trainerName() + " nv" + m.trainerLevel() + " " + m.home().stream().map(x -> x.species()).toList()
                    + " vs " + m.rivalName() + " (club " + m.rivalClub() + ") nv" + m.rivalLevel() + " " + m.away().stream().map(x -> x.species()).toList()
                    + " cuotas " + m.oddsHome() + "/" + m.oddsAway() + " ganador=" + m.winner() + " apuesta=" + m.betSide() + ":" + m.bet()
                    + " cobro=" + m.payout());
        }
    }

    /** Snapshot por partes (solo lo de la app abierta) y copias de seguridad del guardado (rol OP). */
    private void scriptOptimization() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("carins give Dev1 5000");
            cmd("tp @s 0 -60 0 0 20");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Rápida"));
        then(30, () -> cmd("caricraft compania contratar"));
        then(40, () -> logParts("antes de abrir"));
        then(10, () -> phone().navigate(PhonePage.HOME));
        then(40, () -> logParts("inicio"));
        then(10, () -> phone().navigate(PhonePage.MARKET));
        then(40, () -> logParts("mercado"));
        then(10, () -> phone().navigate(PhonePage.COMPANY));
        then(40, () -> logParts("compañía"));
        closePhone();
        then(40, () -> logParts("cerrado"));
        // Con el teléfono cerrado la Compañía no se actualiza; al abrirla vuelve a llegar al día.
        then(10, () -> cmd("caricraft compania contratar"));
        then(40, () -> logParts("cerrado tras contratar"));
        then(10, () -> phone().navigate(PhonePage.COMPANY));
        then(40, () -> logParts("compañía otra vez"));
        // Muchas peticiones en el mismo tick: un solo snapshot.
        then(10, () -> {
            snapshotsSeen = ClientPhoneState.snapshotVersion();
            for (int i = 0; i < 8; i++) {
                act(PhoneAction.REQUEST_SNAPSHOT, "");
            }
        });
        then(40, () -> log("OP ráfaga de 8 peticiones: " + (ClientPhoneState.snapshotVersion() - snapshotsSeen) + " snapshots"));
        closePhone();
        then(10, () -> cmd("caricraft copia"));
        then(20, () -> cmd("caricraft copia"));
        then(40, () -> cmd("caricraft copia lista"));
        then(40, () -> log("OP fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static long snapshotsSeen;

    private static void logParts(String label) {
        PhoneSnapshot s = snap();
        log("OP " + label + ": partial=" + ClientPhoneState.lastPartial()
                + " market=" + (s != null && s.market() != null)
                + " company=" + (s != null && s.company() != null)
                + " companeros=" + (s == null || s.company() == null ? -1 : s.company().companions().size())
                + " carins=" + (s == null ? -1 : s.balance()));
    }

    /** Corazones de colores con más de 20 de vida, absorción y veneno (rol HC). */
    private void scriptHearts() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("tp @s 0 -60 0 0 10");
        });
        then(20, () -> {
            cmd("attribute @s minecraft:generic.max_health base set 20");
            cmd("effect give @s minecraft:instant_health 1 10 true");
        });
        then(40, () -> log("HC vida=" + Minecraft.getInstance().player.getHealth() + "/" + Minecraft.getInstance().player.getMaxHealth()));
        shot("hc01_vanilla_20");
        then(10, () -> {
            cmd("attribute @s minecraft:generic.max_health base set 76");
            cmd("effect give @s minecraft:instant_health 1 20 true");
        });
        then(40, () -> log("HC vida=" + Minecraft.getInstance().player.getHealth() + "/" + Minecraft.getInstance().player.getMaxHealth()));
        shot("hc02_colores_76");
        then(10, () -> cmd("damage @s 21 minecraft:generic"));
        then(60, () -> log("HC vida tras daño=" + Minecraft.getInstance().player.getHealth()));
        shot("hc03_colores_tras_dano");
        then(10, () -> cmd("effect give @s minecraft:absorption 120 9 true"));
        then(40, () -> log("HC absorción=" + Minecraft.getInstance().player.getAbsorptionAmount()));
        shot("hc04_absorcion");
        then(10, () -> cmd("effect give @s minecraft:poison 30 0 true"));
        then(30, () -> { });
        shot("hc05_veneno");
        then(20, () -> log("HC fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Mercader extranjero (sin aldea) y Banco XP. */
    /** Mira un bloque desde (px, pz), espera a que llegue la energía y lo apunta en el registro con una captura. */
    private void look(String label, double px, double pz, double tx, double ty, double tz, String shotName) {
        then(5, () -> cmd("tp @s " + px + " -60 " + pz));
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(tx, ty, tz)));
        then(40, () -> {
            var hit = Minecraft.getInstance().hitResult;
            String block = hit instanceof net.minecraft.world.phys.BlockHitResult b
                    ? Minecraft.getInstance().level.getBlockState(b.getBlockPos()).getBlock().getDescriptionId() : "nada";
            var info = com.chicoestudioso.caricraft.client.hud.BlockHud.info();
            log("HU " + label + " mira=" + block + " hud=" + com.chicoestudioso.caricraft.client.hud.BlockHud.enabled()
                    + " info=" + (info == null ? "ninguna" : "kind=" + info.kind() + " amount=" + info.amount() + "/" + info.capacity()
                    + " rate=" + info.rate() + " max=" + info.max() + " net=" + (info.hasNet() ? info.net() : "?") + " extra=" + info.extra()));
        });
        shot(shotName);
    }

    private void scriptBlockHud() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            // Paneles solares que cargan una batería de cobre por cables; la batería da a un procesador de menas.
            cmd("setblock -2 -60 2 caricraft:solar_panel");
            cmd("setblock -1 -60 2 caricraft:solar_panel_advanced");
            cmd("setblock 0 -60 2 caricraft:solar_panel");
            cmd("fill -2 -60 3 2 -60 3 caricraft:cable_copper");
            cmd("setblock 3 -60 3 caricraft:battery_copper[facing=east]");
            cmd("setblock 4 -60 3 caricraft:cable_iron");
            cmd("setblock 5 -60 3 caricraft:ore_processor");
            // Cultivos y un cofre con cosas (el HUD no debe enseñarlas).
            cmd("setblock -4 -61 0 minecraft:farmland");
            cmd("setblock -4 -60 0 minecraft:wheat[age=3]");
            cmd("setblock -5 -61 0 minecraft:farmland");
            cmd("setblock -5 -60 0 minecraft:carrots[age=7]");
            cmd("setblock -8 -60 0 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:20}]}");
        });
        // Diez segundos para que los paneles carguen algo.
        then(200, () -> log("HU listo"));
        look("panel avanzado", -0.5, -0.5, -0.5, -59.8, 2.5, "hu01_panel");
        look("cable", 1.5, 0.5, 1.5, -59.6, 3.5, "hu02_cable");
        look("bateria", 3.5, 0.8, 3.5, -59.5, 3.5, "hu03_bateria");
        look("procesador", 5.5, 0.8, 5.5, -59.5, 3.5, "hu04_maquina");
        look("trigo a medias", -3.5, -2.0, -3.5, -59.9, 0.5, "hu05_trigo");
        look("zanahorias maduras", -4.5, -2.0, -4.5, -59.9, 0.5, "hu06_zanahorias");
        look("cofre", -7.5, -2.0, -7.5, -59.5, 0.5, "hu07_cofre");
        // Apagar desde Ajustes: ya no sale nada.
        then(5, () -> act(PhoneAction.TOGGLE_HUD, ""));
        then(20, () -> logRecentNotices(1));
        look("bateria con el HUD apagado", 3.5, 0.8, 3.5, -59.5, 3.5, "hu08_apagado");
        page(PhonePage.SETTINGS, 0);
        then(5, () -> phone().mouseScrolled(640, 400, 0, -8));
        shot("hu09_ajustes");
        closePhone();
        then(5, () -> act(PhoneAction.TOGGLE_HUD, ""));
        then(20, () -> logRecentNotices(1));
        look("bateria con el HUD otra vez encendido", 3.5, 0.8, 3.5, -59.5, 3.5, "hu10_encendido");
        then(10, () -> log("HU fin"));
    }

    // ------------------------------------------------------------------ Caritech 5: hornos y módulos

    /** Clic derecho con lo que haya en la mano sobre la cara {@code face} del bloque. */
    private void useAt(int x, int y, int z, net.minecraft.core.Direction face) {
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
            net.minecraft.world.phys.Vec3 hit = net.minecraft.world.phys.Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5,
                    face.getStepZ() * 0.5);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(hit, face, pos, false));
        });
    }

    private void hold(String item) {
        then(5, () -> cmd("item replace entity @s weapon.mainhand with " + item));
    }

    private static void logBlock(String label, int x, int y, int z) {
        var state = Minecraft.getInstance().level.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
        log("HF " + label + " bloque=" + state.getBlock().getDescriptionId() + " estado=" + state);
    }

    /** Lo que se ve en la pantalla del horno abierta. */
    private static void logFurnaceMenu(String label) {
        var screen = Minecraft.getInstance().screen;
        if (!(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> container)
                || !(container.getMenu() instanceof com.chicoestudioso.caricraft.menu.CaritechFurnaceMenu menu)) {
            log("HF " + label + " pantalla=" + (screen == null ? "null" : screen.getClass().getSimpleName()));
            return;
        }
        StringBuilder lanes = new StringBuilder();
        for (int lane = 0; lane < menu.tierLanes(); lane++) {
            var in = menu.slots.get(1 + lane).getItem();
            var out = menu.slots.get(9 + lane).getItem();
            lanes.append(" [").append(lane).append(": ").append(in.getCount()).append("x").append(in.isEmpty() ? "-" : in.getItem().toString())
                    .append(" -> ").append(out.getCount()).append("x").append(out.isEmpty() ? "-" : out.getItem().toString())
                    .append(" ").append(menu.progress(lane) / 10).append("%]");
        }
        var fuel = menu.slots.get(0).getItem();
        log("HF " + label + " pantalla=" + screen.getClass().getSimpleName() + " nivel=" + menu.tier() + " modo=" + menu.function()
                + " lineas=" + menu.activeLanes() + "/" + menu.tierLanes() + " energia=" + menu.energy() + "/" + menu.capacity()
                + " ritmo=" + menu.rate() + " llama=" + menu.burn() + " combustible=" + fuel.getCount() + "x" + fuel.getItem()
                + " vel=" + menu.speedUpgrades() + " efi=" + menu.efficiencyUpgrades() + " cap=" + menu.capacityUpgrades() + lanes);
    }

    private static void logHud(String label) {
        var info = com.chicoestudioso.caricraft.client.hud.BlockHud.info();
        log("HF " + label + " hud=" + (info == null ? "ninguna" : "kind=" + info.kind() + " amount=" + info.amount() + "/" + info.capacity()
                + " rate=" + info.rate() + " detalle=" + info.detail().key() + " " + info.detail().args()));
    }

    /**
     * Yunque (rol AV): encantamientos por encima del máximo. Fortuna III + III → IV por 30, IV + IV → V por 35, Eficiencia
     * IX + IX → X por 50 (sin «¡Demasiado caro!»), un pico con Fortuna V no baja con un libro de Fortuna III, y por debajo
     * del máximo manda Minecraft (Fortuna II + II → III).
     */
    private void scriptAnvil() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule fallDamage false");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("tp @s 0 -60 0 -90 15");
            cmd("clear @s");
            cmd("xp set @s 200 levels");
            cmd("setblock 2 -60 0 minecraft:anvil");
            for (int i = 0; i < 2; i++) {
                cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:fortune\":3}}]");
            }
        });
        anvilStep("III+III", "av01_fortuna_3_3", "fortune", 3);
        then(5, () -> {
            for (int i = 0; i < 2; i++) {
                cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:fortune\":4}}]");
            }
        });
        anvilStep("IV+IV", "av02_fortuna_4_4", "fortune", 4);
        then(5, () -> {
            for (int i = 0; i < 2; i++) {
                cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:efficiency\":9}}]");
            }
        });
        anvilStep("Eficiencia IX+IX", "av03_eficiencia_9_9", "efficiency", 9);
        then(5, () -> {
            cmd("give @s minecraft:diamond_pickaxe[enchantments={levels:{\"minecraft:fortune\":5}}]");
            cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:fortune\":3,\"minecraft:unbreaking\":3}}]");
        });
        then(20, this::openAnvil);
        then(20, () -> {
            anvilInput("minecraft:diamond_pickaxe", 0, null);
            anvilInput("minecraft:enchanted_book", 3, "unbreaking");
        });
        then(30, () -> logAnvil("pico Fortuna V + libro Fortuna III e Irrompibilidad III"));
        shot("av04_pico_fortuna_5");
        then(10, this::takeAnvilResult);
        then(20, () -> {
            Minecraft.getInstance().setScreen(null);
            log("YUNQUE pico: " + enchants("minecraft:diamond_pickaxe"));
            for (int i = 0; i < 2; i++) {
                cmd("give @s minecraft:enchanted_book[stored_enchantments={levels:{\"minecraft:fortune\":2}}]");
            }
        });
        anvilStep("II+II (Minecraft)", "av05_fortuna_2_2", "fortune", 2);
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Junta en el yunque los dos libros con {@code enchantment} a {@code level}, apunta coste y resultado, y lo recoge. */
    private void anvilStep(String label, String shotName, String enchantment, int level) {
        then(20, this::openAnvil);
        then(20, () -> {
            anvilInput("minecraft:enchanted_book", level, enchantment);
            anvilInput("minecraft:enchanted_book", level, enchantment);
        });
        then(30, () -> logAnvil(label));
        shot(shotName);
        then(10, this::takeAnvilResult);
        then(20, () -> {
            Minecraft.getInstance().setScreen(null);
            log("YUNQUE tras " + label + ": libros=" + enchants("minecraft:enchanted_book") + " xp=" + Minecraft.getInstance().player.experienceLevel);
        });
    }

    private void openAnvil() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(null);
        mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(2.5, -59.5, 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(2, -60, 0), false));
    }

    /** Mueve con mayúsculas al yunque el primer objeto del inventario con ese id (y ese encantamiento a ese nivel, si se da). */
    private void anvilInput(String itemId, int level, String enchantment) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.player.containerMenu instanceof net.minecraft.world.inventory.AnvilMenu menu)) {
            log("YUNQUE no está abierto: " + mc.player.containerMenu.getClass().getSimpleName());
            return;
        }
        for (net.minecraft.world.inventory.Slot slot : menu.slots) {
            if (!(slot.container instanceof net.minecraft.world.entity.player.Inventory) || !slot.hasItem()) {
                continue;
            }
            var stack = slot.getItem();
            if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
                continue;
            }
            if (enchantment != null) {
                var e = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack);
                boolean match = e.entrySet().stream().anyMatch(en -> en.getKey().getRegisteredName().equals("minecraft:" + enchantment)
                        && en.getIntValue() == level);
                if (!match) {
                    continue;
                }
            }
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
            return;
        }
        log("YUNQUE no encuentro " + itemId + (enchantment == null ? "" : " " + enchantment + "=" + level));
    }

    private void logAnvil(String label) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.player.containerMenu instanceof net.minecraft.world.inventory.AnvilMenu menu)) {
            log("YUNQUE " + label + ": no está abierto");
            return;
        }
        var result = menu.getSlot(2).getItem();
        StringBuilder sb = new StringBuilder();
        for (var entry : net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(result).entrySet()) {
            sb.append(entry.getKey().getRegisteredName().replace("minecraft:", "")).append("=").append(entry.getIntValue()).append(" ");
        }
        log("YUNQUE " + label + ": coste=" + menu.getCost() + " resultado=" + (result.isEmpty() ? "(vacío)" : "[" + sb.toString().trim() + "]")
                + " xp=" + mc.player.experienceLevel);
    }

    private void takeAnvilResult() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player.containerMenu instanceof net.minecraft.world.inventory.AnvilMenu menu && menu.getSlot(2).hasItem()) {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, 2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
        }
    }

    private void scriptFurnaces() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("tp @s 0.5 -60 1.5 0 20");
            // Horno normal con hierro en bruto y carbón: se mejora en el sitio a cobre y luego a hierro.
            cmd("setblock 0 -60 4 minecraft:furnace[facing=north]{Items:[{Slot:0b,id:\"minecraft:raw_iron\",count:16},"
                    + "{Slot:1b,id:\"minecraft:coal\",count:8}]}");
        });
        then(20, () -> logBlock("antes del kit", 0, -60, 4));
        hold("caricraft:furnace_kit_iron");
        useAt(0, -60, 4, net.minecraft.core.Direction.NORTH);
        then(10, () -> logBlock("kit de hierro sobre un horno normal (no vale)", 0, -60, 4));
        hold("caricraft:furnace_kit_copper");
        useAt(0, -60, 4, net.minecraft.core.Direction.NORTH);
        then(10, () -> logBlock("con el kit de cobre", 0, -60, 4));
        hold("caricraft:furnace_kit_iron");
        useAt(0, -60, 4, net.minecraft.core.Direction.NORTH);
        then(10, () -> logBlock("con el kit de hierro", 0, -60, 4));
        hold("air");
        then(120, () -> log("HF esperando que funda"));
        useAt(0, -60, 4, net.minecraft.core.Direction.NORTH);
        then(20, () -> logFurnaceMenu("horno de hierro con combustible"));
        shot("hf01_hierro_combustible");
        closePhone();

        // Horno de netherita con módulo de fábrica, 2 de velocidad y una batería llena al lado.
        then(5, () -> {
            cmd("tp @s 4.5 -60 1.5 0 20");
            cmd("setblock 4 -60 4 caricraft:caritech_furnace_netherite[facing=north]");
            cmd("setblock 5 -60 4 caricraft:battery_diamond[facing=west]{Energy:5000000L}");
        });
        hold("caricraft:factory_module");
        useAt(4, -60, 4, net.minecraft.core.Direction.NORTH);
        hold("caricraft:speed_upgrade 4");
        useAt(4, -60, 4, net.minecraft.core.Direction.NORTH);
        useAt(4, -60, 4, net.minecraft.core.Direction.NORTH);
        hold("caricraft:efficiency_upgrade 4");
        useAt(4, -60, 4, net.minecraft.core.Direction.NORTH);
        then(5, () -> {
            cmd("item replace block 4 -60 4 container.1 with minecraft:raw_iron 64");
            cmd("item replace block 4 -60 4 container.2 with minecraft:sand 64");
        });
        hold("air");
        then(30, () -> log("HF fabrica en marcha"));
        useAt(4, -60, 4, net.minecraft.core.Direction.NORTH);
        then(10, () -> logFurnaceMenu("netherita con fabrica (al poco)"));
        shot("hf02_fabrica");
        then(60, () -> logFurnaceMenu("netherita con fabrica (3 s despues)"));
        shot("hf03_fabrica_despues");
        closePhone();
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(4.5, -59.5, 4.0)));
        then(40, () -> logHud("hud del horno con fabrica"));
        shot("hf04_hud_fabrica");

        // Horno de cobre con módulo generador y carbón: da energía.
        then(5, () -> {
            cmd("tp @s 8.5 -60 1.5 0 20");
            cmd("setblock 8 -60 4 caricraft:caritech_furnace_copper[facing=north]");
        });
        hold("caricraft:generator_module");
        useAt(8, -60, 4, net.minecraft.core.Direction.NORTH);
        then(5, () -> cmd("item replace block 8 -60 4 container.0 with minecraft:coal 16"));
        hold("air");
        then(60, () -> log("HF generador en marcha"));
        useAt(8, -60, 4, net.minecraft.core.Direction.NORTH);
        then(10, () -> logFurnaceMenu("cobre con generador"));
        shot("hf05_generador");
        // Sacar los módulos desde la pantalla.
        then(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.handleInventoryButtonClick(menuScreen().getMenu().containerId, com.chicoestudioso.caricraft.menu.CaritechFurnaceMenu.BUTTON_TAKE_MODULES);
        });
        then(20, () -> {
            logFurnaceMenu("cobre tras sacar modulos");
            log("HF modulos en el inventario: generador=" + itemCount("caricraft:generator_module"));
        });
        closePhone();
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(8.5, -59.5, 4.0)));
        then(40, () -> logHud("hud del horno de cobre sin modulo"));

        // Módulo de eficiencia en una batería: no vale. Alcance en el resonador: 8 -> 12.
        then(5, () -> {
            cmd("tp @s 12.5 -60 1.5 0 20");
            cmd("setblock 12 -60 4 caricraft:sculk_resonator");
            cmd("setblock 14 -60 4 caricraft:battery_copper[facing=north]");
        });
        hold("caricraft:range_upgrade 4");
        useAt(12, -60, 4, net.minecraft.core.Direction.NORTH);
        useAt(12, -60, 4, net.minecraft.core.Direction.NORTH);
        hold("caricraft:efficiency_upgrade 4");
        useAt(14, -60, 4, net.minecraft.core.Direction.NORTH);
        then(5, () -> log("HF eficiencia en la bateria: quedan " + itemCount("caricraft:efficiency_upgrade") + " (no se gasta)"));
        hold("air");
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(12.5, -59.5, 4.0)));
        then(40, () -> logHud("resonador con 2 de alcance"));
        shot("hf06_resonador");

        // Aerogenerador alto: su altura y desde dónde capta el máximo.
        then(5, () -> {
            cmd("setblock 0 149 17 minecraft:glass");
            cmd("setblock 0 150 20 caricraft:wind_turbine");
            cmd("tp @s 0.5 150 17.5 0 10");
        });
        then(40, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(0.5, 150.5, 20.0)));
        then(60, () -> logHud("aerogenerador en Y 150"));
        shot("hf07_aerogenerador");
        hold("caricraft:efficiency_upgrade 4");
        useAt(0, 150, 20, net.minecraft.core.Direction.NORTH);
        useAt(0, 150, 20, net.minecraft.core.Direction.NORTH);
        hold("air");
        then(60, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(0.5, 150.5, 20.0)));
        then(40, () -> logHud("aerogenerador en Y 150 con 2 de eficiencia"));
        shot("hf08_aerogenerador_eficiencia");
        then(10, () -> log("HF fin"));
    }

    /**
     * Minerales de otros mods en el mercader extranjero. El servidor de prueba no tiene mods con minerales, así que
     * {@code cobblemon_qa.py} pone a unas piedras evolutivas de Cobblemon las etiquetas comunes (solo en el mundo de prueba):
     * piedra alba = lingote de platino, piedra noche = platino en bruto, piedra hielo = polvo de uranio, piedra lunar = gema de
     * un material desconocido con mena, piedra trueno = bloque de biomasa (no es mineral) y piedra fuego = polvo desconocido
     * (no se extrae: no cuenta).
     */
    private void scriptModMinerals() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("tp @s 0 -60 0 0 10");
            cmd("give @s cobblemon:dawn_stone 6");
            cmd("give @s cobblemon:dusk_stone 20");
            cmd("give @s cobblemon:ice_stone 9");
            cmd("give @s cobblemon:moon_stone 3");
            cmd("give @s cobblemon:thunder_stone 5");
            cmd("give @s cobblemon:fire_stone 5");
        });
        then(40, () -> logModLots("MM al entrar"));
        page(PhonePage.MANAGE, 0);
        shot("mm01_mercader_vender");
        then(5, () -> phone().mouseScrolled(640, 400, 0, -8));
        shot("mm02_mercader_vender_abajo");
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "cobblemon:dusk_stone", "all"));
        then(30, () -> {
            logRecentNotices(1);
            log("MM tras vender platino en bruto: piedras noche=" + itemCount("cobblemon:dusk_stone") + " saldo=" + snap().balance()
                    + " room=" + snap().foreign().room());
        });
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "cobblemon:thunder_stone", "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("MM biomasa sin vender: piedras trueno=" + itemCount("cobblemon:thunder_stone"));
        });
        then(10, () -> act2(PhoneAction.FOREIGN_BUY, "cobblemon:dusk_stone", "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("MM comprar en bruto (no lo vende): piedras noche=" + itemCount("cobblemon:dusk_stone") + " saldo=" + snap().balance());
        });
        then(10, () -> act2(PhoneAction.FOREIGN_BUY, "cobblemon:dawn_stone", "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("MM comprar lingotes: piedras alba=" + itemCount("cobblemon:dawn_stone") + " saldo=" + snap().balance());
        });
        then(10, () -> {
            phone().foreignMode = "buy";
            phone().mouseScrolled(640, 400, 0, 20);
        });
        shot("mm03_mercader_comprar");
        then(5, () -> phone().mouseScrolled(640, 400, 0, -30));
        shot("mm04_mercader_comprar_abajo");
        // /reload vuelve a buscar en las etiquetas (el registro del servidor lo dice).
        then(10, () -> cmd("reload"));
        then(80, () -> logModLots("MM tras /reload"));
        then(10, () -> log("MM fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void logModLots(String when) {
        var f = snap().foreign();
        if (f == null) {
            log(when + ": sin mercader");
            return;
        }
        long extra = f.lots().stream().filter(PhoneSnapshot.ForeignLotView::extra).count();
        log(when + ": lotes=" + f.lots().size() + " de otros mods=" + extra + " saldo=" + snap().balance());
        f.lots().stream().filter(PhoneSnapshot.ForeignLotView::extra)
                .forEach(l -> log("MM lote " + l.item() + " x" + l.count() + " compra=" + l.buy() + " vende=" + l.sell() + " justo=" + l.fair()));
    }

    private void scriptEconomyStart() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("effect give @s minecraft:resistance 99999 4 true");
            cmd("tp @s 0 -60 0 0 10");
            cmd("give @s minecraft:raw_iron 40");
            cmd("give @s minecraft:diamond 5");
            cmd("give @s minecraft:coal 10");
        });
        then(40, () -> {
            var f = snap().foreign();
            log("EC mercader enabled=" + f.enabled() + " penalty=" + f.penalty() + " aldea=" + f.villageMerchant() + " room=" + f.room()
                    + "/" + f.cap() + " lotes=" + f.lots().size() + " saldo=" + snap().balance());
            f.lots().stream().filter(l -> l.item().equals("minecraft:raw_iron") || l.item().equals("minecraft:diamond"))
                    .forEach(l -> log("EC lote " + l.item() + " x" + l.count() + " compra=" + l.buy() + " vende=" + l.sell() + " justo=" + l.fair()));
        });
        page(PhonePage.MANAGE, 0);
        shot("ec01_mercader_vender");
        then(5, () -> phone().mouseScrolled(640, 400, 0, -6));
        shot("ec01b_mercader_lista");
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "minecraft:raw_iron", "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC tras vender 1 lote: hierro=" + itemCount("minecraft:raw_iron") + " saldo=" + snap().balance() + " room=" + snap().foreign().room());
        });
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "minecraft:raw_iron", "all"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC tras vender todo: hierro=" + itemCount("minecraft:raw_iron") + " saldo=" + snap().balance());
        });
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "minecraft:diamond", "all"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC diamantes=" + itemCount("minecraft:diamond") + " saldo=" + snap().balance() + " room=" + snap().foreign().room());
        });
        then(10, () -> act2(PhoneAction.FOREIGN_SELL, "minecraft:coal", "1"));
        then(30, () -> logRecentNotices(1));
        then(10, () -> act2(PhoneAction.FOREIGN_BUY, "minecraft:iron_ingot", "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC tras comprar: lingotes=" + itemCount("minecraft:iron_ingot") + " saldo=" + snap().balance());
        });
        then(10, () -> phone().foreignMode = "buy");
        shot("ec02_mercader_comprar");
        // Banco XP
        then(10, () -> cmd("xp set @s 50 levels"));
        then(20, () -> log("EC xp nivel=" + Minecraft.getInstance().player.experienceLevel));
        page(PhonePage.XPBANK, 0);
        shot("ec03_banco_xp");
        then(10, () -> act(PhoneAction.XP_DEPOSIT, "1"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC tras guardar 1: nivel=" + Minecraft.getInstance().player.experienceLevel + " banco=" + snap().xpBank().points());
        });
        then(10, () -> act(PhoneAction.XP_DEPOSIT, "10"));
        then(30, () -> log("EC tras guardar 10: nivel=" + Minecraft.getInstance().player.experienceLevel + " banco=" + snap().xpBank().points()));
        then(10, () -> act(PhoneAction.XP_DEPOSIT, "all"));
        then(30, () -> log("EC tras guardar todo: nivel=" + Minecraft.getInstance().player.experienceLevel + " barra="
                + Minecraft.getInstance().player.experienceProgress + " banco=" + snap().xpBank().points() + " niveles=" + snap().xpBank().levels()));
        then(10, () -> act(PhoneAction.XP_WITHDRAW, "to30"));
        then(30, () -> log("EC tras sacar hasta 30: nivel=" + Minecraft.getInstance().player.experienceLevel + " barra="
                + Minecraft.getInstance().player.experienceProgress + " banco=" + snap().xpBank().points()));
        shot("ec04_banco_xp_30");
        then(10, () -> act(PhoneAction.XP_WITHDRAW, "all"));
        then(30, () -> {
            logRecentNotices(1);
            log("EC tras sacar todo: nivel=" + Minecraft.getInstance().player.experienceLevel + " barra="
                    + Minecraft.getInstance().player.experienceProgress + " banco=" + snap().xpBank().points());
        });
        then(10, () -> act(PhoneAction.XP_WITHDRAW, "1"));
        then(30, () -> logRecentNotices(1));
        page(PhonePage.HOME, 0);
        shot("ec05_inicio");
        then(20, () -> log("EC fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void scriptClub() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule sendCommandFeedback false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 30000");
            cmd("tp @s 0 -60 0 0 20");
            cmd("fill -16 -60 -16 16 -52 16 minecraft:air");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Casino"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Casino"));
        for (int i = 0; i < 6; i++) {
            then(8, () -> cmd("caricraft compania contratar"));
        }
        then(20, () -> {
            cmd("caricraft compania corazones 50");
            // Casa con 6 camas, puerta y luz.
            for (int i = 0; i < 6; i++) {
                int x = -12 + i * 2;
                cmd("setblock " + x + " -60 6 minecraft:red_bed[part=foot,facing=south]");
                cmd("setblock " + x + " -60 7 minecraft:red_bed[part=head,facing=south]");
            }
            cmd("setblock -6 -60 4 minecraft:oak_door[half=lower]");
            cmd("setblock -6 -59 4 minecraft:oak_door[half=upper]");
            cmd("setblock -10 -60 4 minecraft:lantern");
            // Casino: terminal del club con una batería de diamante llena al lado, 4 luces y un cartel.
            cmd("setblock 6 -60 -6 caricraft:club_terminal");
            cmd("setblock 5 -60 -6 caricraft:battery_diamond[facing=east]{Energy:10000000L}");
            cmd("setblock 4 -60 -9 minecraft:lantern");
            cmd("setblock 8 -60 -9 minecraft:lantern");
            cmd("setblock 4 -60 -3 minecraft:lantern");
            cmd("setblock 8 -60 -3 minecraft:lantern");
            cmd("setblock 6 -60 -10 minecraft:oak_sign");
            for (String species : new String[]{"squirtle", "pikachu", "bulbasaur", "charmander", "geodude", "gyarados", "machop", "gastly"}) {
                cmd("caricraft cobbleverse captura " + species);
            }
        });
        then(40, () -> {
            logClub("sin casino");
            cmd("tp @s -8 -60 2");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "house"));
        then(20, () -> {
            logRecentNotices(1);
            cmd("tp @s 6 -60 -4");
        });
        then(10, () -> act(PhoneAction.TOWN_BUILD, "casino"));
        then(30, () -> {
            logRecentNotices(1);
            logClub("casino sin crupier");
            act2(PhoneAction.COMPANY_JOB, companionId(0), "croupier");
        });
        then(30, () -> {
            logRecentNotices(1);
            logClub("con crupier");
            act(PhoneAction.CLUB_ENROLL, companionId(1));
        });
        then(10, () -> act(PhoneAction.CLUB_ENROLL, companionId(2)));
        then(10, () -> act(PhoneAction.CLUB_ENROLL, companionId(3)));
        then(15, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(1), "0:squirtle"));
        then(10, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(1), "1:pikachu"));
        then(10, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(2), "0:charmander"));
        then(10, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(2), "1:gastly"));
        then(10, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(3), "0:gyarados"));
        then(10, () -> act2(PhoneAction.CLUB_RECOMMEND, companionId(3), "1:mewtwo"));
        then(15, () -> {
            logRecentNotices(6);
            act(PhoneAction.CLUB_TRAIN, companionId(1));
        });
        then(15, () -> act(PhoneAction.CLUB_TRAIN, companionId(1)));
        then(20, () -> {
            logRecentNotices(2);
            logClub("club listo");
            Minecraft.getInstance().setScreen(new PhoneScreen());
            phone().navigate(PhonePage.CLUB);
            phone().clubTab = "card";
        });
        shot("cb01_cartelera");
        then(5, () -> phone().clubTab = "trainers");
        shot("cb02_entrenadores");
        // Apostar 200 al del club en el primer combate y ver el combate.
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            act2(PhoneAction.CLUB_PLAY, "0", "home:200");
        });
        then(30, () -> {
            logRecentNotices(1);
            logClub("tras apostar");
            var last = club().last();
            log("CB combate: ganador=" + last.winner() + " apuesta=" + last.betSide() + ":" + last.bet() + " cobro=" + last.payout() + " eventos="
                    + last.events().size() + " sube=" + last.levelUp());
            last.events().stream().limit(12).forEach(e -> log("CB   " + e.kind() + " lado" + e.side() + " " + e.move() + " daño=" + e.damage()
                    + " vida=" + e.hp() + "/" + e.maxHp() + " ef=" + e.effect() + (e.crit() ? " crítico" : "")));
            snap().ledger().stream().limit(3).forEach(l -> log("CB   historial " + l.reason() + " " + l.delta() + " " + l.detail()));
            Minecraft.getInstance().setScreen(new com.chicoestudioso.caricraft.client.club.ClubBattleScreen(null, last));
        });
        then(70, () -> log("CB visor a mitad"));
        shot("cb03_combate");
        then(5, () -> ((com.chicoestudioso.caricraft.client.club.ClubBattleScreen) Minecraft.getInstance().screen).skipForQa());
        shot("cb04_final");
        // Apostar al rival en el segundo y solo mirar el tercero.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            act2(PhoneAction.CLUB_PLAY, "1", "away:50");
        });
        then(30, () -> {
            logRecentNotices(1);
            act2(PhoneAction.CLUB_PLAY, "2", "");
        });
        then(30, () -> {
            logRecentNotices(1);
            act2(PhoneAction.CLUB_PLAY, "0", "home:100");
        });
        then(20, () -> {
            logRecentNotices(1);
            act2(PhoneAction.CLUB_PLAY, "1", "home:5000");
        });
        then(20, () -> {
            logRecentNotices(1);
            logClub("tras tres combates");
            // Sin energía, el casino cierra.
            cmd("setblock 5 -60 -6 minecraft:air");
        });
        then(160, () -> {
            act(PhoneAction.REQUEST_SNAPSHOT, "");
        });
        then(20, () -> {
            logClub("sin energía");
            Minecraft.getInstance().setScreen(new PhoneScreen());
            phone().navigate(PhonePage.CLUB);
        });
        shot("cb05_cerrado");
        then(10, () -> log("CB fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ baterías con caras configurables

    /**
     * Baterías (rol BT): una batería llena da energía por su salida a otra por un cable, la llave inglesa pone una segunda
     * salida (dos baterías a la vez), cambia las caras en orden (entrada, salida, entrada y salida, nada), las baterías de
     * antes salen por su frente, una batería cuyo cable vuelve a una de sus entradas no se alimenta a sí misma, y una batería
     * con entrada y salida en la misma red que unos paneles solares y una máquina guarda lo que sobra y da lo que falta.
     */
    // ------------------------------------------------------------------ bloques comprimidos

    /**
     * Bloques comprimidos (rol BC): un muro con los 9 niveles de cada bloque, las recetas de comprimir y descomprimir, la
     * descripción del objeto, la dureza y picar uno en supervivencia (lo suelta y se recoge).
     */
    // ------------------------------------------------------------------ rol C6: Caritech 6

    /**
     * Caritech 6: paneles de élite y lunar, termoeléctrico, turbina hidráulica, dinamo Voltio con Pokémon eléctricos en un
     * rancho, caldera de vapor y núcleo estelar (cubos de 3×3×3), cables y baterías de netherita y estelares, y las recetas.
     * Todo cabe en unos pocos chunks para que no se descargue mientras se mira.
     */
    private void scriptCaritech6() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("tp @s 607.5 -60 600.5 0 20");
        });
        // Con los chunks ya cargados: paneles, termoeléctricos y turbina.
        then(60, () -> {
            // Paneles: solar normal, de élite y lunar (de día el lunar no genera).
            cmd("setblock 598 -60 596 caricraft:solar_panel");
            cmd("setblock 600 -60 596 caricraft:solar_panel_elite");
            cmd("setblock 602 -60 596 caricraft:lunar_panel");
            // Termoeléctrico equilibrado (6 magmas = 12 de calor, 2 hielos azules = 12 de frío) y otro con la mitad de calor.
            cmd("setblock 606 -60 596 caricraft:thermo_generator");
            cmd("fill 605 -61 595 607 -61 596 minecraft:magma_block");
            cmd("setblock 605 -59 596 minecraft:blue_ice");
            cmd("setblock 607 -59 596 minecraft:blue_ice");
            cmd("setblock 612 -60 596 caricraft:thermo_generator");
            cmd("fill 611 -61 596 613 -61 596 minecraft:magma_block");
            cmd("setblock 611 -59 596 minecraft:blue_ice");
            cmd("setblock 613 -59 596 minecraft:blue_ice");
            // Turbina hidráulica bajo una cascada de 19 bloques.
            cmd("setblock 620 -60 604 caricraft:hydro_turbine");
            cmd("setblock 620 -40 604 minecraft:water");
        });
        // Dinamo Voltio: seis Magikarp llenan el equipo y los eléctricos van al PC (el rancho solo acepta Pokémon del PC).
        then(20, () -> {
            for (int i = 0; i < 6; i++) {
                cmd("pokegive magikarp level=5");
            }
        });
        then(20, () -> {
            cmd("pokegive raichu level=100");
            cmd("pokegive jolteon level=80");
            cmd("pokegive pikachu level=50");
            cmd("pokegive electrode level=40");
            cmd("pokegive magnemite level=30");
        });
        then(20, () -> {
            cmd("tp @s 600.5 -60 601.5 0 20");
            holdHotbar("cobblemon:pasture");
        });
        then(5, () -> useOn(600, -61, 605, net.minecraft.core.Direction.UP));
        then(5, () -> cmd("setblock 603 -60 605 caricraft:volt_dynamo"));
        then(10, () -> {
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(5, () -> useOn(600, -60, 605, net.minecraft.core.Direction.UP));
        then(30, () -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof com.cobblemon.mod.common.client.gui.pc.PCGUI gui
                    && gui.getConfiguration() instanceof com.cobblemon.mod.common.client.gui.pasture.PasturePCGUIConfiguration pasture) {
                int sent = 0;
                for (var box : gui.getPc().getBoxes()) {
                    for (var pokemon : box) {
                        if (pokemon != null) {
                            new com.cobblemon.mod.common.net.messages.server.pasture.PasturePokemonPacket(pokemon.getUuid(),
                                    pasture.getPastureId()).sendToServer();
                            sent++;
                        }
                    }
                }
                log("C6 eléctricos atados al rancho=" + sent + " (límite " + pasture.getLimit() + ")");
            } else {
                log("C6 el rancho no se abrió: " + mc.screen);
            }
        });
        then(20, () -> Minecraft.getInstance().setScreen(null));
        // Caldera de vapor: primero el controlador solo (cubo sin terminar), luego las carcasas, el agua y el carbón.
        then(10, () -> {
            cmd("tp @s 607.5 -60 606.5 0 20");
            cmd("setblock 607 -59 609 caricraft:steam_boiler[facing=north]");
        });
        info("caldera sola", 607, -59, 609, 607.5, -60, 606.5);
        then(5, () -> cmd("fill 606 -60 609 608 -58 611 caricraft:boiler_casing replace minecraft:air"));
        then(30, () -> log("C6 caldera con carcasas"));
        info("caldera sin agua ni combustible", 607, -59, 609, 607.5, -60, 606.5);
        then(5, () -> cmd("setblock 609 -60 610 minecraft:water"));
        then(5, () -> holdHotbar("minecraft:coal_block 64"));
        then(5, () -> useOn(607, -59, 609, net.minecraft.core.Direction.NORTH));
        then(5, () -> cmd("data get block 607 -59 609 Items"));
        // Núcleo estelar con dos cables estelares hasta una batería estelar que da por abajo a un cable de netherita y otra batería.
        then(10, () -> {
            cmd("fill 612 -60 609 614 -58 611 caricraft:stellar_casing");
            cmd("setblock 613 -59 609 caricraft:stellar_core[facing=north]");
            cmd("fill 613 -59 607 613 -59 608 caricraft:cable_stellar");
            cmd("setblock 613 -59 606 caricraft:battery_stellar[down=output]");
            cmd("setblock 613 -60 606 caricraft:cable_netherite");
            cmd("setblock 613 -60 605 caricraft:battery_netherite");
            cmd("tp @s 614.5 -60 605.5 0 20");
        });
        then(10, () -> holdHotbar("minecraft:nether_star 2"));
        then(5, () -> useOn(613, -59, 609, net.minecraft.core.Direction.NORTH));
        then(5, () -> cmd("data get block 613 -59 609 Items"));
        // Diez segundos generando.
        then(200, () -> log("C6 tras 10 s de día"));
        info("panel solar", 598, -60, 596, 598.5, -60, 593.5);
        info("panel de élite", 600, -60, 596, 600.5, -60, 593.5);
        info("panel lunar de día", 602, -60, 596, 602.5, -60, 593.5);
        info("termoeléctrico equilibrado", 606, -60, 596, 606.5, -60, 593.5);
        info("termoeléctrico con la mitad de calor", 612, -60, 596, 612.5, -60, 593.5);
        info("turbina hidráulica", 620, -60, 604, 620.5, -60, 600.5);
        info("dinamo Voltio", 603, -60, 605, 603.5, -60, 602.5);
        info("caldera", 607, -59, 609, 607.5, -60, 606.5);
        info("núcleo estelar", 613, -59, 609, 614.5, -60, 605.5);
        energy("panel de élite", 600, -60, 596);
        energy("termoeléctrico equilibrado", 606, -60, 596);
        energy("turbina hidráulica", 620, -60, 604);
        energy("dinamo Voltio", 603, -60, 605);
        energy("caldera", 607, -59, 609);
        energy("núcleo estelar", 613, -59, 609);
        energy("batería estelar", 613, -59, 606);
        energy("batería de netherita", 613, -60, 605);
        then(5, () -> {
            cmd("execute if block 607 -59 609 caricraft:steam_boiler[lit=true] run say caldera encendida");
            cmd("execute if block 613 -59 609 caricraft:stellar_core[lit=true] run say núcleo estelar encendido");
            cmd("data get block 607 -59 609 Items");
            cmd("data get block 613 -59 609 StarTicks");
        });
        info("batería estelar", 613, -59, 606, 614.5, -60, 603.5);
        info("cable estelar", 613, -59, 607, 614.5, -60, 603.5);
        info("batería de netherita", 613, -60, 605, 614.5, -60, 602.5);
        // Romper una carcasa apaga la caldera; al ponerla, vuelve.
        then(5, () -> cmd("setblock 608 -58 611 minecraft:air"));
        then(30, () -> log("C6 caldera sin una carcasa"));
        info("caldera rota", 607, -59, 609, 607.5, -60, 606.5);
        then(5, () -> {
            cmd("execute if block 607 -59 609 caricraft:steam_boiler[lit=false] run say caldera apagada");
            cmd("setblock 608 -58 611 caricraft:boiler_casing");
        });
        // Recetas nuevas.
        then(10, () -> {
            var recipes = Minecraft.getInstance().level.getRecipeManager();
            String[] ids = {"advanced_circuit", "cable_netherite", "cable_stellar", "cable_kit_netherite", "cable_kit_stellar",
                    "battery_netherite", "battery_stellar", "solar_panel_elite", "lunar_panel", "thermo_generator", "hydro_turbine",
                    "volt_dynamo", "boiler_casing", "steam_boiler", "stellar_casing", "stellar_core"};
            int found = 0;
            for (String id : ids) {
                if (recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("caricraft", id)).isPresent()) {
                    found++;
                } else {
                    log("C6 falta la receta " + id);
                }
            }
            log("C6 recetas nuevas=" + found + "/" + ids.length);
        });
        // Fotos de día.
        then(30, () -> {
            cmd("tp @s 605.5 -57 589.5 0 25");
            Minecraft.getInstance().player.getInventory().selected = 7;
        });
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("c601_paneles_termo");
        then(5, () -> cmd("tp @s 601.5 -57 599.5 0 30"));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("c602_dinamo");
        then(5, () -> cmd("tp @s 620.5 -55 594.5 0 15"));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("c603_turbina");
        then(5, () -> cmd("tp @s 610.5 -57 601.5 0 20"));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("c604_caldera_nucleo");
        // De noche con luna llena y con luna nueva.
        then(5, () -> cmd("time set 18000"));
        then(60, () -> log("C6 medianoche, luna llena"));
        info("panel lunar (llena)", 602, -60, 596, 602.5, -60, 593.5);
        info("panel de élite de noche", 600, -60, 596, 600.5, -60, 593.5);
        then(5, () -> cmd("time set 114000"));
        then(60, () -> log("C6 medianoche, luna nueva"));
        info("panel lunar (nueva)", 602, -60, 596, 602.5, -60, 593.5);
        then(5, () -> cmd("tp @s 610.5 -57 601.5 0 20"));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("c605_noche");
        then(20, () -> log("C6 fin"));
    }

    // ------------------------------------------------------------------ rol RN: Recolector del rancho

    /**
     * Recolector del rancho (rol RN, con PastureLoot a 600 tiradas por hora): un rancho con cuatro Pokémon del PC, un
     * Recolector al lado (se vincula solo), la llave para vincular uno más lejano, desvincular y volver a vincular, lo que
     * sueltan los Pokémon (lo recoge) frente a un cultivo y unos diamantes dentro del rancho (se quedan en el suelo), y
     * una ausencia de un minuto lejos con su aviso y la energía de vuelta del generador de rancho. Todo lejos del spawn
     * para que los chunks de verdad se descarguen.
     */
    private void scriptRanchCollector() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("gamerule spawnChunkRadius 0");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("tp @s 400.5 -60 395.5 0 20");
        });
        // Seis Magikarp llenan el equipo; los cuatro siguientes van al PC (el rancho solo acepta Pokémon del PC).
        then(60, () -> {
            for (int i = 0; i < 6; i++) {
                cmd("pokegive magikarp level=5");
            }
        });
        then(20, () -> {
            // Su botín no está en la lista negra del modpack: bayas, piedra, huesos y champiñones.
            cmd("pokegive vulpix level=20 friendship=255");
            cmd("pokegive onix level=20 friendship=255");
            cmd("pokegive marowak level=20 friendship=255");
            cmd("pokegive parasect level=20 friendship=255");
        });
        // Rancho A (al lado), C (a 12 bloques: solo con la llave) y D (a 25: demasiado lejos), puestos a mano.
        then(20, () -> holdHotbar("cobblemon:pasture"));
        then(5, () -> useOn(400, -61, 400, net.minecraft.core.Direction.UP));
        then(5, () -> cmd("tp @s 403.5 -60 409.5 0 20"));
        then(5, () -> useOn(403, -61, 412, net.minecraft.core.Direction.UP));
        then(5, () -> cmd("tp @s 403.5 -60 422.5 0 20"));
        then(5, () -> useOn(403, -61, 425, net.minecraft.core.Direction.UP));
        // Recolector a 3 bloques del rancho A y generador de rancho al otro lado.
        then(5, () -> {
            cmd("tp @s 400.5 -60 395.5 0 20");
            holdHotbar("caricraft:ranch_collector");
        });
        then(5, () -> useOn(403, -61, 400, net.minecraft.core.Direction.UP));
        then(5, () -> cmd("setblock 397 -60 400 caricraft:ranch_generator"));
        // Abrir el rancho A con la mano vacía y atar los cuatro Pokémon del PC.
        then(10, () -> {
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(5, () -> useOn(400, -60, 400, net.minecraft.core.Direction.UP));
        then(30, () -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof com.cobblemon.mod.common.client.gui.pc.PCGUI gui
                    && gui.getConfiguration() instanceof com.cobblemon.mod.common.client.gui.pasture.PasturePCGUIConfiguration pasture) {
                int sent = 0;
                for (var box : gui.getPc().getBoxes()) {
                    for (var pokemon : box) {
                        if (pokemon != null) {
                            new com.cobblemon.mod.common.net.messages.server.pasture.PasturePokemonPacket(pokemon.getUuid(),
                                    pasture.getPastureId()).sendToServer();
                            sent++;
                        }
                    }
                }
                log("RN atados al rancho A=" + sent + " (límite " + pasture.getLimit() + ")");
            } else {
                log("RN el rancho A no se abrió: " + mc.screen);
            }
        });
        then(20, () -> Minecraft.getInstance().setScreen(null));
        then(60, () -> log("RN montado"));
        ranchHud("recolector", 403.5, 396.5, 403.5, -59.5, 400.5, "rn01_recolector");
        ranchHud("rancho A", 400.5, 396.5, 400.5, -59.5, 400.5, "rn02_rancho");
        ranchHud("rancho C (lejos)", 403.5, 409.5, 403.5, -59.5, 412.5, null);
        // Llave: C se vincula a mano; D está demasiado lejos.
        then(5, () -> holdHotbar("caricraft:wrench"));
        wrench("elegir C", 403.5, 409.5, 403, -60, 412);
        wrench("vincular C", 403.5, 396.5, 403, -60, 400);
        wrench("elegir D", 403.5, 422.5, 403, -60, 425);
        wrench("vincular D (lejos)", 403.5, 396.5, 403, -60, 400);
        // Desvincular A a mano y volver a vincularlo.
        wrench("elegir A", 400.5, 396.5, 400, -60, 400);
        wrench("desvincular A", 403.5, 396.5, 403, -60, 400);
        then(50, () -> log("RN tras desvincular A"));
        ranchHud("recolector sin A", 403.5, 396.5, 403.5, -59.5, 400.5, null);
        ranchHud("rancho A suelto", 400.5, 396.5, 400.5, -59.5, 400.5, null);
        then(5, () -> holdHotbar("caricraft:wrench"));
        wrench("elegir A otra vez", 400.5, 396.5, 400, -60, 400);
        wrench("vincular A otra vez", 403.5, 396.5, 403, -60, 400);
        wrench("resumen (sin rancho elegido)", 403.5, 396.5, 403, -60, 400);
        // Aspirado: lo que sueltan los Pokémon entra; un trigo maduro roto y tres diamantes dentro del rancho se quedan.
        then(10, () -> {
            cmd("setblock 401 -61 402 minecraft:farmland");
            cmd("setblock 401 -60 402 minecraft:wheat[age=7]");
        });
        then(5, () -> {
            cmd("setblock 401 -60 402 minecraft:air destroy");
            cmd("summon item 399.5 -60 401.5 {Item:{id:\"minecraft:diamond\",count:3}}");
            // Lo mismo que hacen Cobblemon y PastureLoot: un objeto justo en la posición de cada Pokémon atado.
            cmd("execute at @e[type=cobblemon:pokemon,x=400,y=-60,z=400,distance=..32] run summon item ~ ~ ~ "
                    + "{Item:{id:\"minecraft:sweet_berries\",count:2}}");
        });
        then(400, () -> {
            log("RN tras 20 s en casa, en el suelo del rancho: " + groundItems(380, -64, 380, 420, -50, 420));
            cmd("data get block 403 -60 400 Items");
        });
        // Ausencia: un minuto lejos (los chunks del rancho se paran) y vuelta.
        then(20, () -> {
            log("RN generador de rancho antes de irse:");
            cmd("data get block 397 -60 400 Energy");
        });
        then(5, () -> cmd("tp @s 3000 -60 3000"));
        then(1200, () -> {
            log("RN de vuelta tras un minuto fuera");
            cmd("tp @s 400.5 -60 395.5 0 20");
        });
        then(100, () -> {
            logRecentNotices(2);
            log("RN en el suelo del rancho al volver: " + groundItems(380, -64, 380, 420, -50, 420));
            log("RN generador de rancho al volver:");
            cmd("data get block 397 -60 400 Energy");
            cmd("data get block 403 -60 400 Items");
        });
        ranchHud("recolector al volver", 403.5, 396.5, 403.5, -59.5, 400.5, "rn03_vuelta");
        // Abrirlo como un cofre grande.
        then(5, () -> {
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(5, () -> useOn(403, -60, 400, net.minecraft.core.Direction.UP));
        then(20, () -> log("RN pantalla=" + Minecraft.getInstance().screen));
        shot("rn04_cofre");
        then(5, () -> Minecraft.getInstance().setScreen(null));
        // Una tolva debajo lo vacía en un cofre.
        then(5, () -> {
            cmd("setblock 403 -62 400 minecraft:chest");
            cmd("setblock 403 -61 400 minecraft:hopper[facing=down]");
        });
        then(100, () -> {
            log("RN cofre bajo la tolva:");
            cmd("data get block 403 -62 400 Items");
        });
        then(20, () -> log("RN fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Objetos en el suelo dentro de esa caja (lo que ve el cliente), por tipo. */
    private static String groundItems(double x1, double y1, double z1, double x2, double y2, double z2) {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (var e : Minecraft.getInstance().level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(x1, y1, z1, x2, y2, z2))) {
            counts.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath(),
                    e.getItem().getCount(), Integer::sum);
        }
        return counts.toString();
    }

    /** Mira un bloque del rancho desde (px, pz) con la mano vacía y apunta lo que dice el HUD. */
    private void ranchHud(String label, double px, double pz, double tx, double ty, double tz, String shotName) {
        then(5, () -> {
            cmd("tp @s " + px + " -60 " + pz);
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(tx, ty, tz)));
        then(40, () -> {
            var info = com.chicoestudioso.caricraft.client.hud.BlockHud.info();
            log("RN " + label + " hud=" + (info == null ? "ninguna" : "kind=" + info.kind() + " huecos=" + info.amount() + "/"
                    + info.capacity() + " ranchos=" + info.rate() + "/" + info.max() + " net=" + info.net() + " pokemon=" + info.extra()
                    + " detalle=" + info.detail().key() + " " + info.detail().args()));
        });
        if (shotName != null) {
            shot(shotName);
        }
    }

    /** Clic con la llave inglesa (en la mano) en un bloque desde (px, pz) y apunta el mensaje de la barra de acción. */
    private void wrench(String label, double px, double pz, int x, int y, int z) {
        then(5, () -> cmd("tp @s " + px + " -60 " + pz));
        then(5, () -> useOn(x, y, z, net.minecraft.core.Direction.UP));
        then(10, () -> log("RN llave " + label + ": " + overlay()));
    }

    private void scriptCompressed() {
        java.util.List<String> bases = com.chicoestudioso.caricraft.core.compress.Compression.BASES;
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("clear @s");
            cmd("tp @s 10.5 -60 -5.5 0 -6");
        });
        for (int i = 0; i < bases.size(); i++) {
            int x = i;
            String base = bases.get(i);
            then(2, () -> {
                for (int tier = 1; tier <= 9; tier++) {
                    cmd("setblock " + x + " " + (-61 + tier) + " 12 caricraft:" + com.chicoestudioso.caricraft.core.compress.Compression.id(base, tier));
                }
            });
        }
        then(5, () -> {
            for (int tier = 1; tier <= 9; tier++) {
                cmd("item replace entity @s hotbar." + (tier - 1) + " with caricraft:compressed_cobblestone_" + tier);
            }
        });
        then(40, () -> {
            var mc = Minecraft.getInstance();
            var level = mc.level;
            var recipes = level.getRecipeManager();
            java.util.function.BiFunction<net.minecraft.world.item.ItemStack, Integer, String> craft = (stack, n) -> {
                java.util.List<net.minecraft.world.item.ItemStack> grid = new java.util.ArrayList<>();
                for (int k = 0; k < 9; k++) {
                    grid.add(k < n ? stack.copy() : net.minecraft.world.item.ItemStack.EMPTY);
                }
                var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
                return recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                        .map(h -> h.id() + " -> " + h.value().assemble(input, level.registryAccess()).getCount() + " x "
                                + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(h.value().assemble(input, level.registryAccess()).getItem()))
                        .orElse("sin receta");
            };
            var item = (java.util.function.Function<String, net.minecraft.world.item.ItemStack>) id ->
                    new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));
            log("BC 9 roca: " + craft.apply(item.apply("minecraft:cobblestone"), 9));
            log("BC 8 roca: " + craft.apply(item.apply("minecraft:cobblestone"), 8));
            log("BC 1 roca I: " + craft.apply(item.apply("caricraft:compressed_cobblestone_1"), 1));
            log("BC 9 obsidiana VIII: " + craft.apply(item.apply("caricraft:compressed_obsidian_8"), 9));
            log("BC 1 nieve IX: " + craft.apply(item.apply("caricraft:compressed_snow_block_9"), 1));
            long count = recipes.getRecipes().stream().filter(h -> h.id().getNamespace().equals("caricraft") && h.id().getPath().startsWith("compressed/")).count();
            log("BC recetas de comprimidos: " + count);
            var nine = item.apply("caricraft:compressed_cobblestone_9");
            for (var line : nine.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(level), mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL)) {
                log("BC descripción: " + line.getString());
            }
            var deep = item.apply("caricraft:compressed_basalt_4");
            log("BC nombre: " + deep.getHoverName().getString() + " / " + item.apply("caricraft:compressed_sand_1").getHoverName().getString());
            for (int tier : new int[] {1, 9}) {
                var pos = new net.minecraft.core.BlockPos(0, -61 + tier, 12);
                var state = level.getBlockState(pos);
                log("BC dureza " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()) + ": " + state.getDestroySpeed(level, pos));
            }
        });
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("bc01_muro");
        then(5, () -> cmd("tp @s 3.5 -57 9.5 0 10"));
        then(30, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("bc02_detalle");
        // Picar uno en supervivencia con un pico de netherita.
        then(5, () -> {
            cmd("setblock 30 -60 12 caricraft:compressed_cobblestone_1");
            cmd("setblock 31 -60 12 caricraft:compressed_obsidian_1");
            cmd("tp @s 30.5 -60 10.5 0 30");
            cmd("clear @s");
            cmd("item replace entity @s weapon.mainhand with minecraft:netherite_pickaxe");
            cmd("gamemode survival");
        });
        then(20, () -> Minecraft.getInstance().gameMode.startDestroyBlock(new net.minecraft.core.BlockPos(30, -60, 12), net.minecraft.core.Direction.NORTH));
        int[] ticks = {0};
        for (int k = 0; k < 40; k++) {
            then(1, () -> {
                var mc = Minecraft.getInstance();
                var pos = new net.minecraft.core.BlockPos(30, -60, 12);
                if (!mc.level.getBlockState(pos).isAir()) {
                    ticks[0]++;
                    mc.gameMode.continueDestroyBlock(pos, net.minecraft.core.Direction.NORTH);
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            });
        }
        then(5, () -> {
            var mc = Minecraft.getInstance();
            var drops = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(29, -61, 11, 32, -58, 14));
            log("BC picado en " + ticks[0] + " ticks; en el suelo: "
                    + drops.stream().map(e -> e.getItem().getCount() + " x " + e.getItem().getHoverName().getString()).toList());
            cmd("tp @s 30.5 -60 12.5");
        });
        then(30, () -> {
            var mc = Minecraft.getInstance();
            log("BC tras picar: bloque=" + mc.level.getBlockState(new net.minecraft.core.BlockPos(30, -60, 12)).getBlock()
                    + " en el inventario=" + mc.player.getInventory().countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    com.chicoestudioso.caricraft.CaricraftConstants.id("compressed_cobblestone_1"))));
            log("BC fin");
        });
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void scriptBatteries() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("tp @s 30.5 -60 14.5 0 30");
            cmd("clear @s");
            // A: llena, sale por el este hacia B por un cable.
            cmd("setblock 20 -60 20 caricraft:battery_diamond[north=input,east=output]{Energy:5000000L,Ports:1b}");
            cmd("fill 21 -60 20 23 -60 20 caricraft:cable_iron");
            cmd("setblock 24 -60 20 caricraft:battery_copper");
            // Cable al sur de A hacia C (de momento la cara sur de A es entrada).
            cmd("fill 20 -60 21 20 -60 23 caricraft:cable_iron");
            cmd("setblock 20 -60 24 caricraft:battery_copper[north=input,south=output]");
            // Baterías de antes: con energía y sin la marca de caras, y sin nada.
            cmd("setblock 28 -60 20 caricraft:battery_iron[facing=east]{Energy:1000000L}");
            cmd("setblock 30 -60 20 caricraft:battery_iron[facing=west]");
            // E: su cable sale por el este y vuelve a su cara sur (entrada); F se alimenta de ese cable.
            cmd("setblock 40 -60 20 caricraft:battery_iron[north=input,east=output]{Energy:1000000L,Ports:1b}");
            cmd("setblock 41 -60 20 caricraft:cable_iron");
            cmd("setblock 41 -60 21 caricraft:cable_iron");
            cmd("setblock 40 -60 21 caricraft:cable_iron");
            cmd("setblock 42 -60 21 caricraft:battery_copper");
        });
        then(20, () -> {
            logBattery("A", 20, -60, 20);
            logBattery("B", 24, -60, 20);
            logBattery("C", 20, -60, 24);
            logBattery("antigua con energia (miraba al este)", 28, -60, 20);
            logBattery("antigua sin nada (miraba al oeste)", 30, -60, 20);
            logBattery("E", 40, -60, 20);
        });
        energy("A al empezar", 20, -60, 20);
        energy("B al empezar", 24, -60, 20);
        energy("C al empezar", 20, -60, 24);
        then(100, () -> log("BT tras 5 s con una salida"));
        energy("A", 20, -60, 20);
        energy("B (debe subir)", 24, -60, 20);
        energy("C (sigue a 0: la cara sur de A es entrada)", 20, -60, 24);

        // Segunda salida con la llave: cara sur de A, de entrada a salida.
        then(5, () -> cmd("tp @s 20.5 -60 17.5 0 30"));
        hold("caricraft:wrench");
        useAt(20, -60, 20, net.minecraft.core.Direction.SOUTH);
        then(10, () -> {
            logBattery("A tras la llave en la cara sur", 20, -60, 20);
            log("BT barra de accion: " + overlay());
        });
        then(100, () -> log("BT tras 5 s con dos salidas"));
        energy("A", 20, -60, 20);
        energy("B (sigue subiendo)", 24, -60, 20);
        energy("C (ahora sube)", 20, -60, 24);

        // La llave da la vuelta: entrada, salida, entrada y salida, nada, entrada (cara de arriba de B).
        then(5, () -> cmd("tp @s 24.5 -60 17.5 0 30"));
        for (int i = 0; i < 4; i++) {
            final int n = i + 1;
            useAt(24, -60, 20, net.minecraft.core.Direction.UP);
            then(5, () -> logBattery("B tras " + n + " clic(s) arriba", 24, -60, 20));
        }

        // Batería que no se alimenta a sí misma; F sí recibe.
        energy("E al empezar el bucle", 40, -60, 20);
        energy("F al empezar el bucle", 42, -60, 21);
        then(60, () -> log("BT tras 3 s del bucle"));
        energy("E (baja: no se recarga sola)", 40, -60, 20);
        energy("F (sube)", 42, -60, 21);

        // Red 1 (la de antes, como la pone el jugador): paneles, un procesador y una batería sin tocar cuya salida (norte)
        // y una entrada (oeste) dan a la misma red. Red 2: dos baterías con una cara verde (entrada y salida), J2 ya cargada.
        then(5, () -> {
            cmd("tp @s 63.5 -58 46.5 0 30");
            cmd("fill 60 -60 40 62 -60 40 caricraft:solar_panel_advanced");
            cmd("fill 60 -60 41 65 -60 41 caricraft:cable_copper");
            cmd("setblock 65 -60 40 caricraft:cable_copper");
            cmd("setblock 66 -60 40 caricraft:cable_copper");
            cmd("setblock 63 -60 42 caricraft:ore_processor");
            cmd("setblock 66 -60 41 caricraft:battery_copper");
            cmd("fill 60 -60 50 62 -60 50 caricraft:solar_panel_advanced");
            cmd("fill 60 -60 51 65 -60 51 caricraft:cable_copper");
            cmd("setblock 63 -60 52 caricraft:ore_processor");
            cmd("setblock 66 -60 51 caricraft:battery_copper[west=both,north=none,south=none,east=none,up=none,down=none]{Ports:1b}");
            cmd("setblock 64 -60 52 caricraft:battery_copper[north=both,west=none,south=none,east=none,up=none,down=none]{Energy:50000L,Ports:1b}");
        });
        then(10, () -> {
            logBattery("H (sin tocar)", 66, -60, 41);
            logBattery("J (verde al oeste)", 66, -60, 51);
            logBattery("J2 (verde al norte)", 64, -60, 52);
        });
        then(400, () -> log("BT tras 20 s de sol: las maquinas primero y lo que sobra a las baterias"));
        energy("procesador 1 (lleno, 20000)", 63, -60, 42);
        energy("H (sube: guarda lo que sobra)", 66, -60, 41);
        energy("procesador 2 (lleno, 20000)", 63, -60, 52);
        energy("J (sube)", 66, -60, 51);
        energy("J2 (sube desde 50000)", 64, -60, 52);
        // Sin generadores (fuera los paneles, que guardan energía) y con las máquinas llenas: nada se mueve.
        then(5, () -> {
            cmd("time set 18000");
            cmd("fill 60 -60 40 62 -60 40 minecraft:air");
            cmd("fill 60 -60 50 62 -60 50 minecraft:air");
        });
        then(40, () -> log("BT de noche sin paneles"));
        energy("H noche A", 66, -60, 41);
        energy("J noche A", 66, -60, 51);
        energy("J2 noche A", 64, -60, 52);
        then(100, () -> log("BT 5 s despues: igual (no se devuelven su energia ni se la pasan)"));
        energy("H noche B", 66, -60, 41);
        energy("J noche B", 66, -60, 51);
        energy("J2 noche B", 64, -60, 52);
        // Procesadores vacíos: las baterías dan lo que falta.
        then(5, () -> {
            cmd("setblock 63 -60 42 minecraft:air");
            cmd("setblock 63 -60 52 minecraft:air");
        });
        then(5, () -> {
            cmd("setblock 63 -60 42 caricraft:ore_processor");
            cmd("setblock 63 -60 52 caricraft:ore_processor");
        });
        then(100, () -> log("BT 5 s con los procesadores vacios"));
        energy("procesador 1 (sube)", 63, -60, 42);
        energy("H (baja lo mismo)", 66, -60, 41);
        energy("procesador 2 (sube)", 63, -60, 52);
        energy("J (baja)", 66, -60, 51);
        energy("J2 (baja)", 64, -60, 52);
        then(5, () -> {
            cmd("time set 6000");
            cmd("tp @s 68.5 -58 55.5 135 30");
        });
        then(30, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(65.0, -60, 51.5)));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("bt03_verdes");
        then(5, () -> cmd("tp @s 64.5 -60 53.8 180 20"));
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(64.5, -59.5, 52.0)));
        then(40, () -> logHud("J2 mirando su cara sur (nada)"));

        // HUD al mirar las caras de A.
        hold("air");
        then(5, () -> cmd("tp @s 20.5 -60 16.5 0 20"));
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(20.5, -59.5, 20.0)));
        then(40, () -> logHud("A mirando su cara norte (entrada)"));
        then(5, () -> cmd("tp @s 22.5 -60 17.5 0 20"));
        then(5, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(21.0, -59.2, 20.1)));
        then(40, () -> logHud("A mirando su cara este (salida)"));

        // Fotos: las caras con su marco (azul entrada, naranja salida).
        then(5, () -> cmd("tp @s 25.5 -58 16.5 135 30"));
        then(30, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(21.5, -60, 21.5)));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("bt01_caras");
        then(5, () -> cmd("tp @s 33.5 -58 24.5 180 30"));
        then(30, () -> Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new net.minecraft.world.phys.Vec3(29.5, -60, 20.5)));
        then(5, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("bt02_antiguas");
        then(10, () -> log("BT fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ GPS de biomas

    /**
     * GPS de biomas (rol GP): en el Overworld plano solo sale la llanura y un bioma de otra dimensión se rechaza; en el Nether
     * se elige el bosque distorsionado, se busca fuera del hilo del servidor, la brújula de la app apunta al resultado, una
     * segunda búsqueda seguida espera, una brújula de la mano pasa a apuntar al bioma y se quita el destino.
     */
    private void scriptBiomeGps() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("clear @s");
            cmd("carins give @s 2000");
        });
        then(20, () -> act(PhoneAction.BUY_ITEM, "caricamp"));
        then(20, () -> logRecentNotices(1));
        page(PhonePage.CARICAMP, 0);
        then(30, () -> {
            var gps = snap().camp().gps();
            log("GP Overworld: activo=" + gps.enabled() + " biomas=" + gps.biomes() + " radio=" + gps.radius() + " coste=" + gps.cost());
            act(PhoneAction.CAMP_GPS_FIND, "minecraft:warped_forest");
        });
        then(20, () -> logRecentNotices(1));
        // Nether: generación normal aunque el Overworld sea plano.
        then(5, () -> {
            cmd("effect give @s minecraft:fire_resistance infinite 0 true");
            cmd("effect give @s minecraft:resistance infinite 4 true");
            cmd("execute in minecraft:the_nether run tp @s 0 100 0");
        });
        then(80, () -> Minecraft.getInstance().setScreen(null));
        page(PhonePage.CARICAMP, 0);
        then(30, () -> {
            var gps = snap().camp().gps();
            log("GP Nether: biomas=" + gps.biomes() + " destino=" + gps.target());
            phone().campBiomeList = true;
        });
        then(10, () -> phone().scrollTo(120));
        shot("gp01_lista_nether");
        then(5, () -> {
            log("GP busco el bosque distorsionado desde " + Minecraft.getInstance().player.blockPosition());
            act(PhoneAction.CAMP_GPS_FIND, "minecraft:warped_forest");
        });
        then(3, () -> act(PhoneAction.CAMP_GPS_FIND, "minecraft:crimson_forest"));
        then(100, () -> {
            logRecentNotices(3);
            act(PhoneAction.REQUEST_SNAPSHOT, "caricamp");
        });
        then(20, () -> {
            var gps = snap().camp().gps();
            log("GP destino: " + gps.target() + " buscando=" + gps.searching() + " espera_ms=" + (gps.cooldownEndsAt() - snap().serverTime()));
            phone().campBiomeList = false;
            phone().scrollTo(0);
        });
        then(10, () -> phone().scrollTo(40));
        shot("gp02_destino");
        then(5, () -> phone().scrollTo(90));
        shot("gp02b_destino");
        // Brújula de la mano.
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("item replace entity @s weapon.mainhand with minecraft:compass 3");
        });
        then(20, () -> act(PhoneAction.CAMP_GPS_COMPASS, ""));
        then(20, () -> {
            logRecentNotices(1);
            var player = Minecraft.getInstance().player;
            var held = player.getMainHandItem();
            log("GP mano: " + held.getCount() + " x " + held.getHoverName().getString() + " imán=" + held.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER));
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                var stack = player.getInventory().getItem(i);
                if (stack.is(net.minecraft.world.item.Items.COMPASS) && stack != held) {
                    log("GP hueco " + i + ": " + stack.getCount() + " x " + stack.getHoverName().getString() + " imán="
                            + stack.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER));
                }
            }
        });
        then(5, () -> {
            var player = Minecraft.getInstance().player;
            for (int i = 0; i < 9; i++) {
                if (player.getInventory().getItem(i).has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER)) {
                    player.getInventory().selected = i;
                }
            }
        });
        then(20, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("gp03_brujula");
        then(5, () -> act(PhoneAction.CAMP_GPS_CLEAR, ""));
        then(20, () -> {
            logRecentNotices(1);
            act(PhoneAction.REQUEST_SNAPSHOT, "caricamp");
        });
        then(20, () -> log("GP tras quitar: destino=" + snap().camp().gps().target()));
        then(10, () -> log("GP fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static void logBattery(String label, int x, int y, int z) {
        var state = Minecraft.getInstance().level.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
        StringBuilder faces = new StringBuilder();
        if (state.getBlock() instanceof com.chicoestudioso.caricraft.block.BatteryBlock) {
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                faces.append(d.getSerializedName()).append('=').append(com.chicoestudioso.caricraft.block.BatteryBlock.mode(state, d)).append(' ');
            }
        }
        log("BT " + label + " " + state.getBlock().getDescriptionId() + " caras: " + faces);
    }

    // ------------------------------------------------------------------ relleno de la mano

    /**
     * Relleno de la mano (rol RF): al poner la última piedra de la mano llega el montón de la mochila (antes que el de la
     * barra rápida); una piedra con nombre no se rellena con piedra normal; apagado en Ajustes no rellena; la mano secundaria
     * con antorchas y una bola de nieve lanzada también se rellenan.
     */
    private void scriptRefill() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("tp @s 0.5 -60 0.5 0 40");
            cmd("clear @s");
        });
        then(10, () -> {
            cmd("item replace entity @s hotbar.0 with minecraft:stone 2");
            cmd("item replace entity @s hotbar.4 with minecraft:stone 64");
            cmd("item replace entity @s inventory.11 with minecraft:stone 64");
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        then(20, () -> logRefill("al empezar"));
        then(5, () -> useOn(0, -61, 2, net.minecraft.core.Direction.UP));
        then(20, () -> logRefill("tras poner 1 piedra (queda 1 en la mano)"));
        then(5, () -> useOn(1, -61, 2, net.minecraft.core.Direction.UP));
        then(20, () -> logRefill("tras poner la ultima: la mano trae las 64 del hueco 20 y el 4 sigue igual"));

        // Piedra con nombre: no se mezcla con la normal.
        then(5, () -> cmd("item replace entity @s hotbar.0 with minecraft:stone[custom_name='\"Piedra rara\"'] 1"));
        then(10, () -> useOn(2, -61, 2, net.minecraft.core.Direction.UP));
        then(20, () -> logRefill("tras poner la piedra con nombre: la mano se queda vacia"));

        // Apagado en Ajustes.
        then(5, () -> act(PhoneAction.TOGGLE_REFILL, ""));
        then(20, () -> logRecentNotices(1));
        then(5, () -> cmd("item replace entity @s hotbar.0 with minecraft:stone 1"));
        then(10, () -> useOn(3, -61, 2, net.minecraft.core.Direction.UP));
        then(20, () -> logRefill("apagado: la mano se queda vacia y el hueco 4 sigue con 64"));
        then(5, () -> act(PhoneAction.TOGGLE_REFILL, ""));
        then(20, () -> logRecentNotices(1));

        // Mano secundaria: antorchas.
        then(5, () -> {
            Minecraft.getInstance().player.getInventory().selected = 1;
            cmd("item replace entity @s weapon.offhand with minecraft:torch 1");
            cmd("item replace entity @s inventory.0 with minecraft:torch 16");
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(0.5, -60, 3.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(0, -61, 3), false));
        });
        then(20, () -> logRefill("tras poner la ultima antorcha con la mano secundaria"));

        // Bola de nieve lanzada (usar en el aire).
        then(5, () -> {
            Minecraft.getInstance().player.getInventory().selected = 2;
            cmd("item replace entity @s hotbar.2 with minecraft:snowball 1");
            cmd("item replace entity @s inventory.1 with minecraft:snowball 16");
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        then(20, () -> logRefill("tras lanzar la ultima bola de nieve"));

        // Ajustes del CariPhone.
        page(PhonePage.SETTINGS, 0);
        then(5, () -> phone().mouseScrolled(640, 400, 0, -8));
        shot("rf01_ajustes");
        closePhone();
        then(10, () -> log("RF fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ mochila de Poké Balls

    /** Mochila de Poké Balls (rol PB): meter, sacar, lanzar, cambiar de tipo, recoger del suelo y rellenar la mano. */
    private void scriptBallBag() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("tp @s 0.5 -60 0.5 0 35");
            cmd("clear @s");
            cmd("kill @e[type=minecraft:item]");
        });
        then(10, () -> {
            // inventory.N es el hueco 9 + N; en el menú del inventario, los huecos 9 a 35 tienen el mismo número y la barra rápida es 36 + N.
            cmd("item replace entity @s hotbar.0 with caricraft:poke_ball_bag");
            cmd("item replace entity @s inventory.0 with cobblemon:poke_ball 64");
            cmd("item replace entity @s inventory.4 with cobblemon:poke_ball 36");
            cmd("item replace entity @s inventory.1 with cobblemon:great_ball 10");
            cmd("item replace entity @s inventory.2 with cobblemon:ultra_ball 3");
            cmd("item replace entity @s inventory.5 with minecraft:stone 16");
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            logBag("al empezar");
        });
        // 1. Coger las 64 Poké Balls y soltarlas encima de la mochila.
        then(10, () -> click(9, 0));
        then(5, () -> click(36, 0));
        then(15, () -> logBag("tras soltar 64 Poke Ball encima"));
        // 2. Clic derecho sobre la mochila con el ratón vacío: se abre su ventana de cofre.
        then(5, () -> click(36, 1));
        then(15, () -> logBag("tras clic derecho sobre la mochila en el inventario (se abre)"));
        // En la ventana de la mochila: tipos 0-53; inventario N (9-35) = 45 + N; barra rápida K = 81 + K.
        // 3. Mayús + clic en las Great Ball del inventario (inventario 10): se guardan.
        then(5, () -> clickType(55, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE));
        then(10, () -> logBag("tras Mayus + clic en las 10 Great Ball del inventario"));
        // 4. «Guardar todas»: las 36 Poké Balls y las 3 Ultra Ball; la piedra se queda.
        then(5, () -> button(0));
        then(10, () -> logBag("tras Guardar todas"));
        shot("pb01_abierta");
        // 5. Mayús + clic en las Poké Balls (100): salen 64 al inventario; otra vez, las 36 que quedan y el tipo desaparece.
        then(5, () -> clickType(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE));
        then(10, () -> logBag("tras Mayus + clic en las Poke Ball (salen 64)"));
        then(5, () -> clickType(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE));
        then(10, () -> logBag("tras otro Mayus + clic (salen las 36 que quedaban)"));
        // 6. Clic izquierdo en las Great Ball (ahora el primer tipo): al ratón; se devuelven con clic en un hueco vacío de arriba.
        then(5, () -> click(0, 0));
        then(10, () -> logBag("tras clic izquierdo en las Great Ball (al raton)"));
        then(5, () -> click(10, 0));
        then(10, () -> logBag("tras devolverlas con clic en un hueco vacio de arriba"));
        // 7. Clic derecho en las Ultra Ball (3, el primer tipo): medio montón (2) al ratón; se dejan en el inventario 20.
        then(5, () -> click(0, 1));
        then(10, () -> logBag("tras clic derecho en las Ultra Ball (medio monton)"));
        then(5, () -> click(65, 0));
        then(10, () -> logBag("Ultra Ball dejadas en el inventario 20"));
        // 8. La mochila no se mueve: clic en su hueco (barra rápida 0) y tecla 1 sobre otro hueco.
        then(5, () -> click(81, 0));
        then(10, () -> logBag("tras clic en el hueco de la propia mochila (no se coge)"));
        then(5, () -> clickType(60, 0, net.minecraft.world.inventory.ClickType.SWAP));
        then(10, () -> logBag("tras tecla 1 sobre el inventario 15 (la mochila no se mueve)"));
        // 9. Tecla 3 sobre las Great Ball (segundo tipo): un montón a la barra rápida 2 (la 1 es el CariPhone: ahí no se deja nada).
        then(5, () -> clickType(1, 1, net.minecraft.world.inventory.ClickType.SWAP));
        then(10, () -> logBag("tras tecla 2 sobre las Great Ball (el CariPhone no se toca)"));
        then(5, () -> clickType(1, 2, net.minecraft.world.inventory.ClickType.SWAP));
        then(10, () -> logBag("tras tecla 3 sobre las Great Ball (a la barra rapida 2)"));
        then(5, () -> {
            var a = (com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor) menuScreen();
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            moveMouse((a.caricraft$leftPos() + 8 + 8) * scale, (a.caricraft$topPos() + 18 + 8) * scale);
        });
        shot("pb02_descripcion");
        then(5, () -> Minecraft.getInstance().player.closeContainer());

        // 10. Clic derecho con la mochila en la mano: se abre.
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 0;
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        then(15, () -> logBag("tras clic derecho con la mochila en la mano"));
        then(5, () -> Minecraft.getInstance().player.closeContainer());

        // 11. Recoger del suelo: 5 Great Ball a los pies entran solas.
        then(10, () -> cmd("summon minecraft:item ~ ~ ~ {Item:{id:\"cobblemon:great_ball\",count:5},PickupDelay:0}"));
        then(20, () -> logBag("tras recoger 5 Great Ball del suelo"));

        // 12. Relleno de la mano: la última Poké Ball de la mano se lanza y sale un montón de la mochila.
        then(5, () -> {
            cmd("clear @s cobblemon:poke_ball");
            cmd("give @s cobblemon:poke_ball 20");
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        then(10, () -> click(36, 1));
        then(15, () -> button(0));
        then(10, () -> {
            logBag("20 Poke Ball guardadas de nuevo");
            Minecraft.getInstance().player.closeContainer();
        });
        then(5, () -> {
            cmd("tp @s 0.5 -60 0.5 0 -5");
            cmd("item replace entity @s hotbar.2 with cobblemon:poke_ball 1");
            Minecraft.getInstance().player.getInventory().selected = 2;
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        then(15, () -> logBag("tras lanzar la ultima Poke Ball de la mano (se rellena desde la mochila)"));

        // 13. Más de 54 tipos: páginas. Poké Balls con nombres distintos cuentan como tipos distintos.
        then(10, () -> {
            cmd("kill @e[type=minecraft:item]");
            cmd("kill @e[type=cobblemon:empty_pokeball]");
            for (int i = 0; i < 30; i++) {
                cmd("give @s cobblemon:poke_ball[minecraft:custom_name='\"T" + i + "\"'] 2");
            }
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 0;
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        then(15, () -> button(0));
        then(10, () -> {
            for (int i = 30; i < 60; i++) {
                cmd("give @s cobblemon:poke_ball[minecraft:custom_name='\"T" + i + "\"'] 2");
            }
        });
        then(15, () -> button(0));
        then(15, () -> logBag("con mas de 54 tipos (pagina 1)"));
        then(5, () -> button(2));
        then(10, () -> logBag("tras pasar a la pagina 2"));
        then(5, () -> moveMouse(0, 0));
        shot("pb03_paginas");
        then(5, () -> button(1));
        then(10, () -> logBag("tras volver a la pagina 1"));
        then(5, () -> Minecraft.getInstance().player.closeContainer());
        then(5, () -> cmd("data get entity @s Inventory[{Slot:0b}].components"));
        then(10, () -> log("PB fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    /** Cinturón de herramientas: cambio con la mano, rechazo y apartado, menú radial, mejora con bolsa, ponérselo, dibujo y muerte. */
    private void scriptToolBelt() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("gamerule keepInventory false");
            cmd("clear @s");
            cmd("tp @s 0 -60 0 0 10");
        });
        then(20, () -> {
            cmd("item replace entity @s hotbar.0 with minecraft:stone_sword");
            cmd("item replace entity @s hotbar.1 with caricraft:tool_belt[caricraft:tool_belt_slots=4,minecraft:container=["
                    + "{slot:0,item:{id:\"minecraft:diamond_pickaxe\",count:1}},{slot:1,item:{id:\"minecraft:iron_axe\",count:1}},"
                    + "{slot:2,item:{id:\"minecraft:shears\",count:1}}]]");
            cmd("item replace entity @s hotbar.2 with caricraft:belt_pouch");
            cmd("item replace entity @s hotbar.3 with minecraft:cobblestone 32");
            Minecraft.getInstance().player.getInventory().selected = 0;
        });
        then(20, () -> logBelt("inicio"));
        then(5, () -> ClientPlayNetworking.send(new com.chicoestudioso.caricraft.network.ToolBeltPayload(
                com.chicoestudioso.caricraft.network.ToolBeltPayload.SWAP, 0)));
        then(10, () -> logBelt("tras cambiar el hueco 1 (espera pico en la mano y espada en el cinturón)"));
        then(5, () -> Minecraft.getInstance().player.getInventory().selected = 3);
        then(5, () -> ClientPlayNetworking.send(new com.chicoestudioso.caricraft.network.ToolBeltPayload(
                com.chicoestudioso.caricraft.network.ToolBeltPayload.SWAP, 3)));
        then(10, () -> logBelt("adoquines al hueco vacío (espera rechazo)"));
        then(5, () -> ClientPlayNetworking.send(new com.chicoestudioso.caricraft.network.ToolBeltPayload(
                com.chicoestudioso.caricraft.network.ToolBeltPayload.SWAP, 1)));
        then(10, () -> logBelt("adoquines por el hacha (espera hacha en la mano y adoquines apartados)"));
        then(5, () -> Minecraft.getInstance().setScreen(new com.chicoestudioso.caricraft.client.belt.ToolBeltRadialScreen(
                com.chicoestudioso.caricraft.client.belt.ToolBeltClient.radialKey())));
        shot("tb_radial");
        then(5, () -> Minecraft.getInstance().setScreen(null));
        // Mejora: cinturón + bolsa en la cuadrícula del inventario.
        then(5, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        then(10, () -> {
            click(37, 0);
            click(1, 0);
            click(38, 0);
            click(2, 0);
        });
        then(10, () -> {
            var result = Minecraft.getInstance().player.inventoryMenu.getSlot(0).getItem();
            log("TB resultado de la mejora: " + result.getItem() + " huecos=" + com.chicoestudioso.caricraft.item.ToolBeltData.slots(result)
                    + " dentro=" + com.chicoestudioso.caricraft.item.ToolBeltData.contents(result));
        });
        then(5, () -> click(0, 0));
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            var carried = mc.player.inventoryMenu.getCarried();
            log("TB en el ratón: " + carried.getItem() + " huecos=" + com.chicoestudioso.caricraft.item.ToolBeltData.slots(carried)
                    + " bolsas que quedan=" + mc.player.getInventory().countItem(com.chicoestudioso.caricraft.item.ModItems.BELT_POUCH));
            ClientPlayNetworking.send(new com.chicoestudioso.caricraft.network.ToolBeltPayload(
                    com.chicoestudioso.caricraft.network.ToolBeltPayload.CURSOR, mc.player.inventoryMenu.containerId));
        });
        then(10, () -> logBelt("puesto desde el hueco del inventario"));
        shot("tb_inventario");
        then(5, () -> Minecraft.getInstance().player.closeContainer());
        then(5, () -> ClientPlayNetworking.send(new com.chicoestudioso.caricraft.network.ToolBeltPayload(
                com.chicoestudioso.caricraft.network.ToolBeltPayload.OPEN_WORN, 0)));
        then(15, () -> {
            Minecraft mc = Minecraft.getInstance();
            log("TB ventana abierta: " + (mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName())
                    + " huecos=" + (mc.player.containerMenu instanceof com.chicoestudioso.caricraft.menu.ToolBeltMenu belt ? belt.beltSlots() : -1));
        });
        shot("tb_ventana");
        then(5, () -> Minecraft.getInstance().player.closeContainer());
        then(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 4;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        shot("tb_jugador");
        then(5, () -> {
            cmd("item replace entity @s armor.chest with minecraft:iron_chestplate");
            cmd("item replace entity @s armor.legs with minecraft:iron_leggings");
        });
        shot("tb_jugador_armadura");
        then(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        shot("tb_jugador_espalda");
        then(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        then(5, () -> cmd("kill @s"));
        then(40, () -> Minecraft.getInstance().player.respawn());
        then(40, () -> {
            Minecraft mc = Minecraft.getInstance();
            int belts = 0;
            for (net.minecraft.world.entity.item.ItemEntity item : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    mc.player.getBoundingBox().inflate(16))) {
                if (item.getItem().getItem() instanceof com.chicoestudioso.caricraft.item.ToolBeltItem) {
                    belts++;
                }
            }
            log("TB tras morir: puesto=" + com.chicoestudioso.caricraft.item.ToolBeltData.worn(mc.player).getItem()
                    + " cinturones en el suelo=" + belts);
        });
        then(10, () -> log("TB fin"));
        then(10, () -> Minecraft.getInstance().stop());
    }

    /**
     * Ascensor: blancos en y=-61, -53 (con un suelo de piedra en medio), -43 (sin sitio encima) y -38, y uno rojo en -48.
     * Saltar sube de -61 a -53 y de -53 a -38 (se salta el rojo y el que no tiene sitio); agacharse baja de -38 a -53.
     * Después: tinte rojo con clic derecho, objeto que suelta al romperlo (con su color) y captura.
     */
    /** Planificador de construcciones de la aldea: requisitos en vivo, fijar el centro, declarar de lejos y el máximo. */
    /**
     * Rol RB: ranchos vinculados en el CobbleCentro (solo con Cobblemon: sin Cobbreeding no hay huevos). Pone un rancho con
     * dos Pokémon, lo vincula mirándolo, lo ve en la pestaña Ranchos, se aleja hasta descargarlo, prueba a sacar un huevo
     * (sin Cobbreeding no deja) y lo desvincula.
     */
    private void scriptRanchEggs() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("gamerule spawnChunkRadius 0");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("weather clear");
            cmd("clear @s");
            cmd("tp @s 500.5 -60 500.5 0 20");
        });
        // Seis en el equipo; Ditto y Charmander van al PC (el rancho solo acepta Pokémon del PC).
        then(60, () -> {
            for (int i = 0; i < 6; i++) {
                cmd("pokegive magikarp level=5");
            }
        });
        then(20, () -> {
            cmd("pokegive ditto level=40");
            cmd("pokegive charmander level=12 shiny");
        });
        then(20, () -> holdHotbar("cobblemon:pasture"));
        then(5, () -> useOn(500, -61, 503, net.minecraft.core.Direction.UP));
        then(10, () -> {
            Minecraft.getInstance().player.getInventory().selected = 7;
            cmd("item replace entity @s hotbar.7 with minecraft:air");
        });
        then(5, () -> useOn(500, -60, 503, net.minecraft.core.Direction.NORTH));
        then(30, () -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof com.cobblemon.mod.common.client.gui.pc.PCGUI gui
                    && gui.getConfiguration() instanceof com.cobblemon.mod.common.client.gui.pasture.PasturePCGUIConfiguration pasture) {
                int sent = 0;
                for (var box : gui.getPc().getBoxes()) {
                    for (var pokemon : box) {
                        if (pokemon != null) {
                            new com.cobblemon.mod.common.net.messages.server.pasture.PasturePokemonPacket(pokemon.getUuid(),
                                    pasture.getPastureId()).sendToServer();
                            sent++;
                        }
                    }
                }
                log("RB atados al rancho=" + sent);
            } else {
                log("RB el rancho no se abrió: " + mc.screen);
            }
        });
        then(20, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("tp @s 500.5 -60 500.5 0 25");
        });
        then(40, () -> phone().openCobbleCentro());
        then(30, () -> cc().select(CobbleCentroScreen.Tab.RANCH));
        then(30, () -> logRanches("sin vincular"));
        then(5, () -> act2(PhoneAction.CV_RANCH, "link", ""));
        then(30, () -> {
            logRecentNotices(1);
            logRanches("vinculado");
        });
        then(5, () -> act2(PhoneAction.CV_RANCH, "link", ""));
        then(30, () -> logRecentNotices(1));
        then(30, () -> logRanches("cargado"));
        shot("rb01_ranchos");
        // Lejos: el chunk del rancho se descarga y queda lo último que se vio.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            cmd("tp @s 2500.5 -60 2500.5 0 20");
        });
        then(200, () -> phone().openCobbleCentro());
        then(30, () -> cc().select(CobbleCentroScreen.Tab.RANCH));
        then(60, () -> logRanches("lejos"));
        shot("rb02_ranchos_lejos");
        then(5, () -> {
            var data = CobbleRanchPages.latest();
            if (data != null && !data.ranches().isEmpty()) {
                act2(PhoneAction.CV_RANCH, "take", data.ranches().get(0).key() + "#0");
            }
        });
        then(30, () -> logRecentNotices(1));
        // Aquí no se mira ningún rancho.
        then(5, () -> act2(PhoneAction.CV_RANCH, "link", ""));
        then(30, () -> logRecentNotices(1));
        then(5, () -> {
            var data = CobbleRanchPages.latest();
            if (data != null && !data.ranches().isEmpty()) {
                act2(PhoneAction.CV_RANCH, "unlink", data.ranches().get(0).key());
            }
        });
        then(30, () -> {
            logRecentNotices(1);
            logRanches("desvinculado");
        });
        then(10, () -> log("RB fin"));
    }

    private static void logRanches(String label) {
        var data = CobbleRanchPages.latest();
        if (data == null) {
            log("RB " + label + ": sin datos");
            return;
        }
        StringBuilder out = new StringBuilder("RB " + label + ": cobbreeding=" + data.available() + " cifrado=" + data.encrypted()
                + " ranchos=" + data.ranches().size() + "/" + data.max());
        for (var r : data.ranches()) {
            out.append(" | ").append(r.key()).append(" fuente=").append(r.source()).append(" flags=").append(r.flags())
                    .append(" dueño='").append(r.owner()).append("' distancia=").append(r.distance()).append(" huecos=").append(r.capacity())
                    .append(" próximo=").append(r.next()).append(" huevos=").append(r.eggs().size()).append(" pokémon=");
            r.mons().forEach(m -> out.append(m.species()).append(m.shiny() ? "*" : "").append("(").append(m.gender()).append(",")
                    .append(m.level()).append(") "));
        }
        log(out.toString());
    }

    private void scriptPlanner() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("gamerule randomTickSpeed 0");
            cmd("weather clear");
            cmd("clear @s");
            cmd("carins give Dev1 5000");
            cmd("fill -30 -60 -12 46 -50 12 minecraft:air");
            cmd("tp @s 0 -60 0 0 20");
        });
        then(30, () -> act(PhoneAction.COMPANY_FOUND, "Villa Planes"));
        then(20, () -> act(PhoneAction.TOWN_INAUGURATE, "Villa Planes"));
        // Mina: piedra bajo el suelo, un cofre arriba y otro enterrado; sin luz al principio.
        then(20, () -> {
            cmd("fill 15 -63 -5 25 -61 5 minecraft:stone");
            cmd("setblock 23 -60 2 minecraft:chest");
            cmd("setblock 22 -62 -2 minecraft:chest");
            cmd("tp @s 20 -60 0 0 20");
        });
        then(20, () -> act2(PhoneAction.TOWN_PLAN, "start", "mine"));
        then(25, () -> logPlan("mina siguiendo"));
        then(5, () -> act2(PhoneAction.TOWN_PLAN, "fix", ""));
        then(10, () -> cmd("tp @s 30 -60 10"));
        then(25, () -> logPlan("mina fijada y lejos"));
        then(5, () -> act2(PhoneAction.TOWN_PLAN, "declare", ""));
        then(20, () -> {
            logRecentNotices(1);
            cmd("setblock 17 -60 -3 minecraft:lantern");
        });
        then(25, () -> logPlan("mina con luz"));
        then(5, () -> act2(PhoneAction.TOWN_PLAN, "declare", ""));
        then(25, () -> {
            logRecentNotices(1);
            logPlan("mina declarada");
            snap().company().manage().places().forEach(p -> log("PL sitio " + p.type() + " en " + p.x() + "," + p.y() + "," + p.z()
                    + " tamaño=" + p.size() + " capacidad=" + p.capacity() + " ok=" + p.ok()));
        });
        // Granja con más tierra de cultivo que su máximo (80 con el tamaño 1).
        then(10, () -> {
            cmd("fill -26 -61 -6 -14 -61 6 minecraft:farmland");
            cmd("setblock -17 -61 0 minecraft:water");
            cmd("setblock -20 -60 3 minecraft:chest");
            cmd("tp @s -20 -60 0 0 20");
        });
        then(20, () -> act2(PhoneAction.TOWN_PLAN, "start", "farm"));
        then(25, () -> logPlan("granja"));
        then(5, () -> act2(PhoneAction.TOWN_PLAN, "declare", ""));
        then(25, () -> {
            logRecentNotices(1);
            logPlan("granja declarada");
        });
        then(10, () -> {
            // Una barrera bajo los pies para que la cámara no caiga al suelo.
            cmd("setblock -20 -39 20 minecraft:barrier");
            cmd("tp @s -20 -38 20 180 48");
        });
        shot("pl01_granja_maximo");
        then(10, () -> snap().company().manage().places().stream().filter(p -> p.type().equals("farm")).findFirst()
                .ifPresent(p -> act2(PhoneAction.TOWN_EXPAND, p.key(), "")));
        then(30, () -> {
            logRecentNotices(1);
            logPlan("granja ampliada");
            snap().company().manage().places().forEach(p -> log("PL sitio " + p.type() + " tamaño=" + p.size() + " radio=" + p.radius()
                    + " capacidad=" + p.capacity()));
        });
        // Ver la mina declarada: el cofre enterrado se ve a través de la piedra.
        then(10, () -> snap().company().manage().places().stream().filter(p -> p.type().equals("mine")).findFirst()
                .ifPresent(p -> act2(PhoneAction.TOWN_PLAN, "view", p.key())));
        then(10, () -> cmd("tp @s 20 -56 10 180 30"));
        then(25, () -> logPlan("viendo la mina"));
        shot("pl02_mina_xray");
        then(10, () -> {
            phone().navigate(PhonePage.VILLAGE);
            phone().townTab = "builds";
        });
        then(30, () -> { });
        shot("pl03_obras");
        // Bonguriera: 10 árboles (troncos de bonguri) y un máximo de 8.
        then(10, () -> {
            Minecraft.getInstance().setScreen(null);
            for (int i = 0; i < 10; i++) {
                int x = 36 + (i % 5) * 2;
                int z = -2 + (i / 5) * 4;
                cmd("fill " + x + " -60 " + z + " " + x + " -58 " + z + " cobblemon:apricorn_log");
            }
            cmd("setblock 40 -60 4 minecraft:chest");
            cmd("tp @s 40 -60 0 0 20");
        });
        then(20, () -> act2(PhoneAction.TOWN_PLAN, "start", "apricorn_grove"));
        then(25, () -> logPlan("bonguriera"));
        then(5, () -> act2(PhoneAction.TOWN_PLAN, "stop", ""));
        then(20, () -> log("PL cerrado activo=" + com.chicoestudioso.caricraft.client.company.TownPlanClient.active()));
        then(10, () -> log("PL fin"));
    }

    private static void logPlan(String label) {
        var plan = com.chicoestudioso.caricraft.client.company.TownPlanClient.current();
        if (!plan.active()) {
            log("PL " + label + ": sin plan");
            return;
        }
        long excess = plan.marks().stream().filter(com.chicoestudioso.caricraft.network.TownPlanPayload::markExcess).count();
        StringBuilder needs = new StringBuilder();
        for (var need : plan.needs()) {
            needs.append(' ').append(need.group()).append('=').append(need.have()).append('/').append(need.need())
                    .append(need.found() ? "@" + need.dx() + "," + need.dy() + "," + need.dz() : "@-");
        }
        log("PL " + label + ": tipo=" + plan.building() + " centro=" + plan.center().toShortString() + " sigue=" + plan.following()
                + " tamaño=" + plan.size() + " aldea=" + plan.has(com.chicoestudioso.caricraft.network.TownPlanPayload.IN_VILLAGE)
                + " cargada=" + plan.has(com.chicoestudioso.caricraft.network.TownPlanPayload.LOADED)
                + " lista=" + plan.has(com.chicoestudioso.caricraft.network.TownPlanPayload.READY)
                + " sustituye=" + plan.has(com.chicoestudioso.caricraft.network.TownPlanPayload.REPLACES)
                + " clave='" + plan.key() + "' capacidad=" + plan.counted() + "/" + plan.cap() + " total=" + plan.total()
                + " anillo=" + plan.ring() + " marcas=" + plan.marks().size() + " sobran=" + excess + " |" + needs);
    }

    private void scriptElevator() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("clear @s");
            cmd("fill -3 -61 -3 8 -30 8 minecraft:air");
            cmd("fill -3 -62 -3 8 -62 8 minecraft:stone");
        });
        then(10, () -> {
            cmd("setblock 2 -61 2 caricraft:elevator");
            cmd("setblock 2 -57 2 minecraft:stone");
            cmd("setblock 2 -53 2 caricraft:elevator");
            cmd("setblock 2 -48 2 caricraft:elevator[color=red]");
            cmd("setblock 2 -43 2 caricraft:elevator");
            cmd("setblock 2 -42 2 minecraft:stone");
            cmd("setblock 2 -38 2 caricraft:elevator");
            cmd("setblock 4 -61 2 caricraft:elevator[color=lime]");
            cmd("setblock 5 -61 2 caricraft:elevator[color=light_blue]");
            cmd("setblock 6 -61 2 caricraft:elevator[color=purple]");
            cmd("tp @s 2.5 -60 2.5 0 0");
        });
        then(30, () -> logElevator("inicio (espera y=-60)"));
        pressFor(() -> Minecraft.getInstance().options.keyJump, 3);
        then(20, () -> logElevator("tras saltar (espera y=-52)"));
        pressFor(() -> Minecraft.getInstance().options.keyJump, 3);
        then(20, () -> logElevator("tras saltar otra vez (espera y=-37: se salta el rojo y el que no tiene sitio)"));
        then(10, () -> logElevator("sin moverse"));
        pressFor(() -> Minecraft.getInstance().options.keyShift, 3);
        then(20, () -> logElevator("tras agacharse (espera y=-52)"));
        pressFor(() -> Minecraft.getInstance().options.keyShift, 3);
        then(20, () -> logElevator("tras agacharse otra vez (espera y=-60)"));
        then(5, () -> cmd("item replace entity @s weapon.mainhand with minecraft:red_dye 2"));
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(4, -61, 2);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.5, 0), net.minecraft.core.Direction.UP, pos, false));
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            var state = mc.level.getBlockState(new net.minecraft.core.BlockPos(4, -61, 2));
            log("EL tinte: color=" + state.getValue(com.chicoestudioso.caricraft.block.ElevatorBlock.COLOR)
                    + " tintes que quedan=" + mc.player.getMainHandItem().getCount());
        });
        then(5, () -> cmd("setblock 4 -61 2 minecraft:air destroy"));
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            StringBuilder drops = new StringBuilder();
            for (net.minecraft.world.entity.item.ItemEntity item : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    mc.player.getBoundingBox().inflate(16))) {
                drops.append(item.getItem().getHoverName().getString()).append(" color=")
                        .append(com.chicoestudioso.caricraft.block.ElevatorBlock.colorOf(item.getItem())).append("; ");
            }
            log("EL al romperlo suelta: " + drops);
        });
        then(5, () -> {
            cmd("setblock 4 -61 2 caricraft:elevator[color=red]");
            cmd("tp @s 4.5 -60 -2.5 0 35");
        });
        shot("el_ascensores");
        then(10, () -> log("EL fin"));
        then(10, () -> Minecraft.getInstance().stop());
    }

    /**
     * Recogebonguris: un muro de hojas de bonguri con 8 bonguris maduros cerca, 2 verdes y uno maduro lejos. Recoge la zona,
     * luego uno agachado y, con la herramienta casi rota, comprueba que para al romperse.
     */
    private void scriptApricornPicker() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doPokemonSpawning false");
            cmd("gamerule randomTickSpeed 0");
            cmd("clear @s");
            cmd("fill 14 -61 14 40 -50 30 minecraft:air");
            cmd("fill 14 -62 14 40 -62 30 minecraft:grass_block");
        });
        then(10, () -> {
            cmd("fill 18 -60 20 30 -57 20 cobblemon:apricorn_leaves");
            cmd("setblock 38 -58 20 cobblemon:apricorn_leaves");
        });
        then(5, () -> {
            for (int x : new int[] {20, 22, 24, 26, 28}) {
                cmd("setblock " + x + " -58 21 cobblemon:red_apricorn[facing=north,age=3]");
            }
            for (int x : new int[] {21, 25, 29}) {
                cmd("setblock " + x + " -60 21 cobblemon:white_apricorn[facing=north,age=3]");
            }
            for (int x : new int[] {23, 27}) {
                cmd("setblock " + x + " -60 21 cobblemon:red_apricorn[facing=north,age=1]");
            }
            cmd("setblock 38 -58 21 cobblemon:red_apricorn[facing=north,age=3]");
            cmd("item replace entity @s weapon.mainhand with caricraft:apricorn_picker");
            cmd("tp @s 24.5 -61 25.5 180 -22");
        });
        then(30, () -> logApricorns("inicio (8 maduros cerca, 2 verdes, 1 lejos)"));
        shot("ap01_contorno");
        then(5, () -> useOn(new net.minecraft.core.BlockPos(24, -58, 21)));
        then(15, () -> logApricorns("tras recoger la zona (espera 0 maduros cerca, el lejano sigue, 8 de desgaste)"));
        shot("ap02_recogidos");
        then(5, () -> {
            cmd("setblock 22 -58 21 cobblemon:red_apricorn[facing=north,age=3]");
            cmd("setblock 24 -58 21 cobblemon:red_apricorn[facing=north,age=3]");
        });
        then(5, () -> Minecraft.getInstance().options.keyShift.setDown(true));
        then(15, () -> useOn(new net.minecraft.core.BlockPos(24, -58, 21)));
        then(15, () -> {
            Minecraft.getInstance().options.keyShift.setDown(false);
            logApricorns("agachado (espera solo el de 24: queda 1 maduro cerca, desgaste 9)");
        });
        then(10, () -> {
            for (int x : new int[] {20, 24, 26, 28}) {
                cmd("setblock " + x + " -58 21 cobblemon:red_apricorn[facing=north,age=3]");
            }
            cmd("item replace entity @s weapon.mainhand with caricraft:apricorn_picker[damage=510]");
        });
        then(15, () -> logApricorns("casi rota (2 usos, 5 maduros cerca)"));
        then(5, () -> useOn(new net.minecraft.core.BlockPos(24, -58, 21)));
        then(15, () -> logApricorns("tras romperse (espera mano vacía y 3 maduros cerca)"));
        then(10, () -> log("BG fin"));
        then(10, () -> Minecraft.getInstance().stop());
    }

    private static void useOn(net.minecraft.core.BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        var result = mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.SOUTH, pos, false));
        log("BG clic en " + pos.toShortString() + " -> " + result + " agachado=" + mc.player.isSecondaryUseActive());
    }

    private static void logApricorns(String label) {
        Minecraft mc = Minecraft.getInstance();
        var inv = mc.player.getInventory();
        java.util.Map<String, Integer> items = new java.util.TreeMap<>();
        for (var stack : inv.items) {
            if (!stack.isEmpty()) {
                items.merge(new ItemStackLike(stack).id(), stack.getCount(), Integer::sum);
            }
        }
        int ripeNear = 0;
        StringBuilder ages = new StringBuilder();
        for (int x = 18; x <= 30; x++) {
            for (int y = -61; y <= -56; y++) {
                var pos = new net.minecraft.core.BlockPos(x, y, 21);
                var state = mc.level.getBlockState(pos);
                if (com.chicoestudioso.caricraft.item.ApricornPickerItem.isApricorn(state)) {
                    if (com.chicoestudioso.caricraft.item.ApricornPickerItem.ripe(state)) {
                        ripeNear++;
                    }
                    ages.append(x).append(',').append(y).append('=')
                            .append(state.getProperties().stream().filter(p -> "age".equals(p.getName())).findFirst()
                                    .map(p -> String.valueOf(state.getValue(p))).orElse("?")).append(' ');
                }
            }
        }
        var far = mc.level.getBlockState(new net.minecraft.core.BlockPos(38, -58, 21));
        var hand = mc.player.getMainHandItem();
        int preview = com.chicoestudioso.caricraft.item.ApricornPickerItem.targets(mc.level, new net.minecraft.core.BlockPos(24, -58, 21), false,
                com.chicoestudioso.caricraft.core.apricorn.PickArea.MAX_PER_USE).size();
        log("BG " + label + ": mano=" + (hand.isEmpty() ? "-" : new ItemStackLike(hand).id() + " desgaste=" + hand.getDamageValue() + "/" + hand.getMaxDamage())
                + " enfriando=" + (!hand.isEmpty() && mc.player.getCooldowns().isOnCooldown(hand.getItem()))
                + " maduros_cerca=" + ripeNear + " marcados=" + preview + " lejano_maduro=" + com.chicoestudioso.caricraft.item.ApricornPickerItem.ripe(far)
                + " edades=[" + ages.toString().trim() + "] inventario=" + items);
    }

    /** Mantiene pulsada una tecla unos ticks (el juego la lee como si la pulsara el jugador). */
    private void pressFor(java.util.function.Supplier<net.minecraft.client.KeyMapping> key, int ticks) {
        then(2, () -> key.get().setDown(true));
        then(ticks, () -> key.get().setDown(false));
    }

    private static void logElevator(String label) {
        Minecraft mc = Minecraft.getInstance();
        log(String.format(java.util.Locale.ROOT, "EL %s: y=%.2f suelo=%s", label, mc.player.getY(), mc.player.onGround()));
    }

    private static void logBelt(String label) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        int source = com.chicoestudioso.caricraft.item.ToolBeltData.findSource(player);
        var belt = com.chicoestudioso.caricraft.item.ToolBeltData.beltAt(player, source);
        StringBuilder text = new StringBuilder("TB " + label + ": mano=" + player.getMainHandItem().getItem()
                + " fuente=" + source + " puesto=" + com.chicoestudioso.caricraft.item.ToolBeltData.worn(player).getItem() + " cinturón=[");
        for (var tool : com.chicoestudioso.caricraft.item.ToolBeltData.contents(belt)) {
            text.append(tool.isEmpty() ? "-" : tool.getItem().toString()).append(' ');
        }
        text.append("] adoquines=").append(player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE));
        log(text.toString());
    }

    private static void clickType(int menuSlot, int button, net.minecraft.world.inventory.ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, menuSlot, button, type, mc.player);
    }

    private static void button(int id) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, id);
    }

    private static void click(int menuSlot, int button) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, menuSlot, button,
                net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
    }

    private static void logBag(String label) {
        Minecraft mc = Minecraft.getInstance();
        var inv = mc.player.getInventory();
        StringBuilder text = new StringBuilder("PB " + label + ":");
        for (int slot = 0; slot < inv.items.size(); slot++) {
            var stack = inv.items.get(slot);
            if (stack.getItem() instanceof com.chicoestudioso.caricraft.item.BallBagItem) {
                var ledger = com.chicoestudioso.caricraft.item.BallBagData.get(stack);
                text.append(" mochila[hueco ").append(slot).append("]=");
                for (int i = 0; i < ledger.entries().size() && i < 6; i++) {
                    var e = ledger.entries().get(i);
                    text.append(e.key().id().getPath()).append('x').append(e.count()).append(' ');
                }
                if (ledger.types() > 6) {
                    text.append("(+").append(ledger.types() - 6).append(" tipos) ");
                }
            }
        }
        for (int slot : new int[]{7, 8, 9, 10, 11, 12, 13, 14, 15, 20}) {
            var stack = inv.items.get(slot);
            text.append(" | ").append(slot).append('=').append(stack.isEmpty() ? "-" : stack.getCount() + " " + new ItemStackLike(stack).id());
        }
        var carried = mc.player.containerMenu.getCarried();
        text.append(" | raton=").append(carried.isEmpty() ? "-" : carried.getCount() + " " + new ItemStackLike(carried).id());
        text.append(" | mano=").append(inv.selected);
        text.append(" | hotbar1=").append(inv.items.get(1).isEmpty() ? "-" : inv.items.get(1).getCount() + " " + new ItemStackLike(inv.items.get(1)).id());
        text.append(" | hotbar2=").append(inv.items.get(2).isEmpty() ? "-" : inv.items.get(2).getCount() + " " + new ItemStackLike(inv.items.get(2)).id());
        text.append(" | ventana=").append(mc.screen == null ? "-" : mc.screen.getClass().getSimpleName());
        if (mc.player.containerMenu instanceof com.chicoestudioso.caricraft.menu.BallBagMenu menu) {
            text.append(" | hueco_mochila=").append(menu.bagSlot()).append(" pagina=").append(menu.page() + 1).append('/').append(menu.pages())
                    .append(" arriba=");
            for (int i = 0; i < 4; i++) {
                var shown = menu.getSlot(i).getItem();
                text.append(shown.isEmpty() ? "-" : new ItemStackLike(shown).id() + "x" + menu.stored(shown)).append(' ');
            }
        }
        log(text.toString());
    }

    private static void logRefill(String label) {
        var inv = Minecraft.getInstance().player.getInventory();
        StringBuilder text = new StringBuilder("RF " + label + ": mano=" + inv.selected);
        for (int slot : new int[]{0, 2, 4, 9, 10, 20}) {
            var stack = inv.items.get(slot);
            text.append(" | ").append(slot).append('=').append(stack.isEmpty() ? "-" : stack.getCount() + " " + stack.getHoverName().getString());
        }
        var off = inv.offhand.get(0);
        text.append(" | secundaria=").append(off.isEmpty() ? "-" : off.getCount() + " " + off.getHoverName().getString());
        log(text.toString());
    }

    // ------------------------------------------------------------------ banco de CobbleDollars (diagnóstico)

    /** Vender monedas reliquia a un mercader de CobbleDollars: qué cuenta su banco y si las acepta. */
    private void scriptCobbleBank() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("tp @s 0.5 -60 0.5 0 10");
            cmd("clear @s");
            cmd("kill @e[type=minecraft:villager]");
            cmd("summon minecraft:villager 0.5 -60 2.5 {NoAI:1b,Invulnerable:1b,VillagerData:{profession:\"cobbledollars:cobble_merchant\",level:2,type:\"minecraft:plains\"}}");
        });
        then(20, () -> {
            cmd("give @s cobblemon:relic_coin 2");
            cmd("give @s minecraft:emerald 1");
            cmd("give @s cobblemon:potion 1");
        });
        then(20, () -> logCobbleBank("antes de abrir"));
        then(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.keyShift.setDown(true);
            mc.player.setShiftKeyDown(true);
        });
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            var villager = mc.level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, mc.player.getBoundingBox().inflate(6)).stream().findFirst();
            log("CD aldeano=" + villager.map(v -> v.getVillagerData().getProfession().toString()).orElse("ninguno"));
            villager.ifPresent(v -> mc.gameMode.interact(mc.player, v, net.minecraft.world.InteractionHand.MAIN_HAND));
        });
        then(20, () -> {
            Minecraft.getInstance().options.keyShift.setDown(false);
            var screen = Minecraft.getInstance().screen;
            log("CD pantalla=" + (screen == null ? "ninguna" : screen.getClass().getName()));
        });
        then(5, () -> quickMove("cobblemon:relic_coin"));
        then(20, () -> logCobbleBank("con 2 monedas reliquia en el banco"));
        shot("cd01_monedas");
        then(5, () -> quickMove("minecraft:emerald"));
        then(5, () -> quickMove("cobblemon:potion"));
        then(20, () -> logCobbleBank("con monedas, esmeralda y poción"));
        shot("cd02_todo");
        then(10, () -> log("CD fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static void logCobbleBank(String label) {
        Minecraft mc = Minecraft.getInstance();
        StringBuilder text = new StringBuilder("CD " + label + ":");
        try {
            Class<?> config = Class.forName("fr.harmex.cobbledollars.common.client.config.ClientShopConfig");
            Object instance = config.getField("INSTANCE").get(null);
            Object bank = config.getMethod("getBank").invoke(instance);
            if (bank == null) {
                text.append(" banco del cliente=null");
            } else {
                java.util.List<?> offers = (java.util.List<?>) bank;
                text.append(" banco del cliente=").append(offers.size()).append(" ofertas");
                for (Object offer : offers) {
                    var item = (net.minecraft.world.item.ItemStack) offer.getClass().getMethod("getItem").invoke(offer);
                    String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                    if (id.contains("relic_coin") || id.equals("minecraft:emerald") || id.equals("cobblemon:potion")) {
                        text.append(" | oferta ").append(id).append(" precio=").append(offer.getClass().getMethod("getPrice").invoke(offer))
                                .append(" parche=").append(item.getComponentsPatch());
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            text.append(" sin acceso al banco: ").append(e);
        }
        for (var slot : mc.player.containerMenu.slots) {
            var stack = slot.getItem();
            if (!stack.isEmpty() && (stack.getItem().toString().contains("relic_coin") || stack.is(net.minecraft.world.item.Items.EMERALD))) {
                text.append(" | hueco ").append(slot.index).append(slot.container == mc.player.getInventory() ? " (jugador) " : " (banco) ")
                        .append(stack.getCount()).append(' ').append(stack.getItem()).append(" parche=").append(stack.getComponentsPatch());
            }
        }
        log(text.toString());
    }

    // ------------------------------------------------------------------ centro comercial del modpack (diagnóstico)

    /** Genera el centro comercial de Cobblemon Additions (con el datapack de COBBLEVERSE) y apunta qué tenderos aparecen. */
    private void scriptDepartmentStore() {
        then(0, () -> {
            cmd("gamemode creative");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("datapack list enabled");
            cmd("tp @s 215 -30 215 0 60");
            cmd("forceload add 40 40 360 199");
            cmd("forceload add 40 200 360 360");
        });
        then(400, () -> cmd("place structure bca:village/default_large 200 -60 200"));
        then(100, () -> cmd("tp @s 215 -30 215 0 60"));
        then(100, () -> log("DS generado"));
        listMerchants("al generarlo");
        then(400, () -> log("DS 20 s despues"));
        listMerchants("20 s despues");
        // Reponerlo a mano: quitarlo y volver a ponerlo con /place template donde estaba (y el suelo de cuarzo de nuevo).
        then(5, () -> cmd("kill @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\"]"));
        then(20, () -> log("DS quitado"));
        then(5, () -> cmd("execute unless entity @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\"] run say DS quitado: ya no esta"));
        then(5, () -> cmd("execute at @e[type=cobbledollars:cobble_merchant,name=\"Battle Master\",limit=1] run setblock ~18 ~-1 ~ minecraft:smooth_quartz"));
        then(5, () -> cmd("execute at @e[type=cobbledollars:cobble_merchant,name=\"Battle Master\",limit=1] run place template bca:stores/store_workers/shopkeeper_ds_held_items_2 ~18 ~-1 ~"));
        then(5, () -> cmd("execute at @e[type=cobbledollars:cobble_merchant,name=\"Battle Master\",limit=1] run setblock ~18 ~-1 ~ minecraft:smooth_quartz"));
        then(20, () -> log("DS repuesto"));
        listMerchants("tras reponerlo");
        then(5, () -> cmd("data get entity @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\",limit=1] CobbleMerchantShop[0].Category"));
        then(5, () -> cmd("data get entity @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\",limit=1] VillagerData"));
        then(5, () -> cmd("tp @s 215 -45 245 180 30"));
        then(40, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        shot("ds01_centro");
        then(10, () -> log("DS fin"));
        then(20, () -> Minecraft.getInstance().stop());
    }

    private void listMerchants(String label) {
        then(1, () -> log("DS tenderos " + label + ":"));
        then(2, () -> cmd("execute as @e[type=cobbledollars:cobble_merchant,x=200,y=-60,z=200,distance=..200] run tellraw @a "
                + "[\"DS tendero \",{\"selector\":\"@s\"},\" en \",{\"nbt\":\"Pos\",\"entity\":\"@s\"},\" oficio \",{\"nbt\":\"VillagerData.profession\",\"entity\":\"@s\"}]"));
        then(2, () -> cmd("execute if entity @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\"] run say DS el Wilderness Trader esta"));
        then(2, () -> cmd("execute unless entity @e[type=cobbledollars:cobble_merchant,name=\"Wilderness Trader\"] run say DS el Wilderness Trader NO esta"));
    }

    // ------------------------------------------------------------------ lápidas del jugador

    /** Lápidas: morir con cosas, ver la lápida y la app, recogerla (cada cosa a su hueco), apagarlas y morir otra vez. */
    private void scriptGraves() {
        then(0, () -> {
            cmd("gamemode survival");
            cmd("gamerule doImmediateRespawn true");
            cmd("gamerule keepInventory false");
            cmd("time set 6000");
            cmd("gamerule doDaylightCycle false");
            cmd("kill @e[type=minecraft:item]");
            cmd("tp @s 10 -60 10 0 30");
        });
        then(20, () -> {
            cmd("clear @s");
            cmd("item replace entity @s hotbar.3 with minecraft:diamond_sword[enchantments={levels:{\"minecraft:sharpness\":5}}]");
            cmd("item replace entity @s armor.chest with minecraft:iron_chestplate");
            cmd("item replace entity @s weapon.offhand with minecraft:shield");
            cmd("item replace entity @s inventory.5 with minecraft:cobblestone 64");
            cmd("item replace entity @s hotbar.7 with minecraft:golden_apple 5");
        });
        then(40, () -> logGraveInventory("antes de morir"));
        then(10, () -> cmd("kill @s"));
        then(80, () -> {
            logGraveInventory("tras morir");
            logGraveBlock("tras morir", 10, -60, 10);
            logGroundItems("suelo tras morir");
        });
        page(PhonePage.GRAVES, 0);
        then(20, () -> logGravesView("app"));
        shot("gr01_app");
        closePhone();
        then(10, () -> cmd("tp @s 10.5 -60 7.5 0 25"));
        shot("gr02_lapida");
        then(10, () -> cmd("tp @s 10.5 -60 8.5 0 40"));
        useAt(10, -60, 10, net.minecraft.core.Direction.NORTH);
        then(40, () -> {
            logGraveInventory("tras recoger");
            logGraveBlock("tras recoger", 10, -60, 10);
            logGravesView("app tras recoger");
        });
        // Apagadas: al morir, todo al suelo.
        then(10, () -> act(PhoneAction.GRAVES_TOGGLE, ""));
        then(40, () -> logGravesView("tras apagar"));
        then(10, () -> cmd("tp @s 20 -60 10 0 30"));
        then(20, () -> cmd("kill @s"));
        then(80, () -> {
            logGraveBlock("apagadas", 20, -60, 10);
            logGroundItems("suelo con lápidas apagadas");
        });
        then(10, () -> cmd("kill @e[type=minecraft:item]"));
        then(10, () -> act(PhoneAction.GRAVES_TOGGLE, ""));
        // Muerte dentro de un bloque (asfixia): la lápida va al hueco libre más cercano.
        then(30, () -> {
            cmd("item replace entity @s hotbar.0 with minecraft:iron_pickaxe");
            cmd("fill 29 -60 9 31 -59 11 minecraft:stone");
            cmd("tp @s 30.5 -60 10.5");
        });
        then(10, () -> cmd("kill @s"));
        then(80, () -> {
            logGraveBlock("asfixia (dentro de piedra)", 30, -60, 10);
            logGravesView("tras morir en piedra");
        });
        page(PhonePage.GRAVES, 0);
        shot("gr03_app_dos");
        closePhone();
        then(10, () -> log("LAPIDA fin"));
    }

    private static void logGraveInventory(String label) {
        var inventory = Minecraft.getInstance().player.getInventory();
        StringBuilder sb = new StringBuilder("LAPIDA inventario ").append(label).append(":");
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                sb.append(" [").append(i).append("] ").append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                        .append("×").append(stack.getCount());
            }
        }
        log(sb.toString());
    }

    private static void logGraveBlock(String label, int x, int y, int z) {
        var level = Minecraft.getInstance().level;
        StringBuilder sb = new StringBuilder("LAPIDA bloque ").append(label).append(":");
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    var pos = new net.minecraft.core.BlockPos(x + dx, y + dy, z + dz);
                    if (level.getBlockState(pos).is(com.chicoestudioso.caricraft.block.ModBlocks.PLAYER_GRAVE)) {
                        sb.append(" lápida en ").append(pos.toShortString());
                    }
                }
            }
        }
        log(sb.toString());
    }

    private static void logGroundItems(String label) {
        var mc = Minecraft.getInstance();
        var items = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(40));
        StringBuilder sb = new StringBuilder("LAPIDA ").append(label).append(": ").append(items.size()).append(" objetos");
        items.forEach(e -> sb.append(" ").append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath())
                .append("×").append(e.getItem().getCount()));
        log(sb.toString());
    }

    private static void logGravesView(String label) {
        PhoneSnapshot.GravesView v = snap() == null ? null : snap().graves();
        if (v == null) {
            log("LAPIDA app " + label + ": sin datos");
            return;
        }
        StringBuilder sb = new StringBuilder("LAPIDA app ").append(label).append(": servidor=").append(v.enabled()).append(" encendidas=")
                .append(v.on()).append(" dúo=").append(v.duoAccess()).append(" lápidas=").append(v.graves().size());
        v.graves().forEach(g -> sb.append(" {").append(g.owner()).append(" ").append(g.x()).append(",").append(g.y()).append(",").append(g.z())
                .append(" ").append(g.dimension()).append(" objetos=").append(g.items()).append("}"));
        log(sb.toString());
    }
}
