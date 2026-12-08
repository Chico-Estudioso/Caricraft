package com.chicoestudioso.caricraft.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.List;
import java.util.Map;

/**
 * Lo que el CariPhone necesita para pintar todas sus pantallas. Lo construye el servidor; el cliente
 * nunca lo modifica ni decide nada a partir de él salvo cómo mostrarlo.
 */
public record PhoneSnapshot(
        int protocolVersion,
        long serverTime,
        String viewerUuid,
        long balance,
        String theme,
        List<String> ownedCosmetics,
        PartyView party,
        List<AppView> apps,
        List<MissionView> missions,
        List<LedgerView> ledger,
        List<ChronicleView> chronicle,
        ExplorationView exploration,
        Map<String, Long> stats,
        List<InviteView> incomingInvites,
        List<InviteView> outgoingInvites,
        boolean leavePending,
        boolean cobblemonLoaded,
        boolean tipsEnabled,
        Boolean hudEnabled,
        Boolean refillEnabled,
        ChallengeView challenge,
        MarketView market,
        CobbleverseView cobbleverse,
        CampView camp,
        DuoTravelView tpduo,
        LensView lens,
        BoxView box,
        RoutineView routine,
        SavingsView savings,
        EliteView elite,
        TrashView trash,
        WorkshopView workshop,
        CompanyView company,
        MechView mech,
        CaritechView caritech,
        ClubView club,
        CommunalView communal,
        ForeignView foreign,
        XpBankView xpBank,
        GravesView graves,
        List<String> partial) {

    /**
     * Partes que no se han enviado en este snapshot (las de las apps que no están abiertas, para no gastar servidor ni red):
     * el cliente se queda con las que ya tenía. Vacío = snapshot completo.
     */
    public PhoneSnapshot {
        partial = partial == null ? List.of() : List.copyOf(partial);
    }

    /**
     * Completa las partes que no han venido ({@link #partial()}) con las del snapshot anterior. El resultado ya no es parcial.
     * Sin anterior (o si este ya es completo) devuelve este mismo.
     */
    public PhoneSnapshot withPrevious(PhoneSnapshot previous) {
        if (partial.isEmpty() || previous == null) {
            return this;
        }
        java.lang.reflect.RecordComponent[] components = PhoneSnapshot.class.getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] values = new Object[components.length];
        try {
            for (int i = 0; i < components.length; i++) {
                java.lang.reflect.RecordComponent component = components[i];
                types[i] = component.getType();
                if ("partial".equals(component.getName())) {
                    values[i] = List.of();
                } else {
                    values[i] = component.getAccessor().invoke(partial.contains(component.getName()) ? previous : this);
                }
            }
            return PhoneSnapshot.class.getDeclaredConstructor(types).newInstance(values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo completar el snapshot por partes", e);
        }
    }

    /**
     * Casino de la aldea con el club de entrenadores Pokémon.
     *
     * @param status    {@code disabled}, {@code no_casino}, {@code level}, {@code no_croupier}, {@code no_power} u {@code open}
     * @param known     especies capturadas por el dúo (las que se pueden recomendar)
     * @param last      último combate visto (para reproducirlo), o {@code null}
     */
    public record ClubView(String status, int minLevel, int townLevel, long minBet, long maxBet, long totalBet, long totalWon,
                           int battles, int maxTrainers, List<ClubTrainerView> trainers, List<ClubCandidateView> candidates,
                           List<ClubMatchView> card, List<String> known, ClubReplayView last) {
    }

    public record ClubTrainerView(String id, String name, boolean female, int level, List<ClubMonView> team, int wins, int losses,
                                  long trainCost, boolean trainedToday) {
    }

    /** Vecino adulto que aún no está en el club. */
    public record ClubCandidateView(String id, String name, boolean female) {
    }

    /** Combate de la cartelera (cuotas ×100; {@code winner} -1 si no se ha jugado). */
    public record ClubMatchView(int index, String trainerId, String trainerName, int trainerLevel, List<ClubMonView> home,
                                String rivalName, int rivalClub, List<ClubMonView> away, int rivalLevel, int oddsHome, int oddsAway,
                                int winner, String betSide, long bet, long payout) {
    }

    public record ClubMonView(String species, int level, int maxHp, List<String> types) {
    }

    public record ClubReplayView(long id, String homeName, String awayName, int awayClub, List<ClubMonView> home, List<ClubMonView> away,
                                 List<ClubEventView> events, int winner, String betSide, long bet, long payout, boolean levelUp) {
    }

    /** Lo que pasa en el combate ({@code kind}: SEND, MOVE, MISS, FAINT o END). */
    public record ClubEventView(String kind, int side, int slot, String move, String type, int damage, int hp, int maxHp, int effect,
                                boolean crit) {
    }

    /** Sección Caritech: acuñadoras del dúo y si ahora es de noche (cuando se recogen). */
    public record CaritechView(boolean enabled, boolean night, List<MinterView> minters, int maxMinters) {
    }

    /**
     * Una acuñadora del dúo.
     *
     * @param loaded su zona está cargada (si no, no se sabe lo que tiene)
     */
    public record MinterView(String key, String dimension, int x, int y, int z, String placer, boolean loaded, long minted, long cap,
                             long rate, boolean working) {
    }

    /**
     * Infusor mecánico de Caritech.
     *
     * @param owned     el dúo ha pagado la app
     * @param ready     ya se entregaron los bloques de diamante y esmeralda
     * @param slots     tipo → nivel de la herramienta que el jugador tiene mecanizada de ese tipo (-1 si no la lleva encima)
     * @param items     herramientas del inventario que se pueden mecanizar o que ya lo están
     */
    public record MechView(boolean enabled, boolean owned, boolean ready, int diamondBlocks, int emeraldBlocks, int needDiamond,
                           int needEmerald, int orbs, long orbPrice, long orbPackPrice, long runePrice, int maxLevel,
                           Map<String, Integer> slots, List<MechItem> items) {
        public static MechView closed() {
            return new MechView(false, false, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, Map.of(), List.of());
        }
    }

    /**
     * Herramienta del inventario en el Infusor mecánico.
     *
     * @param slot     hueco del inventario
     * @param kind     tipo (sword, pickaxe…)
     * @param mine     está mecanizada y ocupa el hueco de su tipo del jugador
     * @param blocked  no se puede mecanizar porque el jugador ya tiene otra de ese tipo
     * @param picks    elecciones hechas ({@code estadística:rareza})
     * @param pending  opciones pagadas sin elegir
     * @param nextCost orbes de la siguiente infusión (0 en el nivel máximo)
     * @param refund   orbes que se devuelven al desmontar
     * @param rune     color de la runa ("" sin runa)
     */
    public record MechItem(int slot, String item, String kind, boolean mechanized, boolean mine, boolean blocked, int level,
                           List<String> picks, List<String> pending, int rerollCost, int nextCost, int refund, String rune) {
    }

    /**
     * Papelera del inventario.
     *
     * @param currency   {@code carins}, {@code cobbledollars} o {@code none}
     * @param lastItem   id del último objeto tirado ("" si no hay nada que recuperar)
     * @param remaining  lo que el dúo aún puede sacar en este periodo (−1 sin tope)
     * @param cap        tope del periodo en la moneda elegida (0 sin tope)
     */
    /**
     * Taller del CariPhone (Infusor y Desencantador). Los objetos solo se mandan si hay una mesa o un afilador cerca.
     *
     * @param table      hay una mesa de encantamientos a {@code range} bloques o menos
     * @param grindstone hay un afilador a {@code range} bloques o menos
     * @param specialMultiplier lo que multiplica el coste de un encantamiento especial (Reparación)
     * @param specialShelves    estanterías que hacen falta para un encantamiento especial
     */
    public record WorkshopView(boolean enabled, int range, boolean table, int shelves, boolean grindstone, int xpLevel, int lapis,
                               int books, double costMultiplier, boolean useLapis, boolean creative, List<WorkshopItem> items,
                               InfuserLock infuserLock, double specialMultiplier, int specialShelves) {
        public static WorkshopView closed() {
            return new WorkshopView(false, 0, false, 0, false, 0, 0, 0, 1.0, true, false, List.of(), null, 1.0, 0);
        }
    }

    /**
     * Un objeto del inventario para el Taller.
     *
     * @param slot         hueco del inventario (0-35, 40 la mano secundaria)
     * @param enchantments lo que tiene: «id=nivel=rareza»
     * @param curses       ids de sus maldiciones (no se pueden pasar a un libro)
     * @param options      lo que se le puede poner en la mesa
     */
    public record WorkshopItem(int slot, String item, int count, List<String> enchantments, List<String> curses,
                               List<WorkshopOption> options) {
    }

    /**
     * Requisito del Infusor que el dúo aún no cumple ({@code null} si está abierto).
     *
     * @param tier       clave de la categoría que hace falta (o vacía si no se exige)
     * @param level      nivel de desafío que hace falta
     * @param tierNow    clave de la categoría actual
     * @param levelNow   nivel actual
     */
    public record InfuserLock(String tier, int level, String tierNow, int levelNow) {
    }

    /**
     * @param max       nivel máximo del encantamiento
     * @param allowed   nivel máximo que dejan elegir las estanterías
     * @param anvilCost rareza (1, 2, 4 u 8)
     * @param current   nivel que ya tiene el objeto (0 = ninguno)
     * @param special   encantamiento especial (de tesoro, como Reparación): cuesta más y pide todas las estanterías
     */
    public record WorkshopOption(String id, int max, int allowed, int anvilCost, int current, boolean special) {
    }

    /**
     * Caricraft & Compañía: aldea del dúo, compañeros, gobierno de la aldea, familia de quien mira y CariChat.
     *
     * @param marryHearts   corazones para que acepte casarse
     * @param interactRange bloques para interactuar en persona
     * @param hasRing       quien mira lleva un anillo de boda sin grabar
     */
    public record CompanyView(boolean enabled, VillageView village, long hireCost, int max, int jobHearts, List<CompanionView> companions,
                              TownView town, FamilyView family, ChatView chat, int marryHearts, int interactRange, boolean hasRing,
                              int maxChildren, DefenseView defense, ManageView manage, CommerceView commerce) {
    }

    /**
     * App Cari &amp; Company (gestión): vecinos con su puesto, herramienta y casa; construcciones con su tamaño y capacidad;
     * camas de las casas y los tipos que se pueden declarar.
     */
    public record ManageView(boolean cobblemon, List<ResidentView> residents, List<PlaceView> places, List<BedView> beds,
                             List<String> types, boolean recruitment, List<CandidateView> candidates, long adCost, int room) {
    }

    /**
     * Alguien del tablón «Buscan aldea».
     *
     * @param state    looking, coming o gone
     * @param revealed temas que le importan y ya ha contado
     * @param arriveIn ticks hasta que llega (si viene de camino)
     */
    public record CandidateView(String id, String name, boolean female, long seed, String wish, String personality, int interest,
                                String state, List<String> revealed, int talksLeft, long daysLeft, long arriveIn) {
    }

    /**
     * Comercio de la aldea.
     *
     * @param wages        sueldos e impuestos activados
     * @param buyerPrices  lo que paga el comprador por cada 64 (ya con su extra), «objeto=precio»
     * @param blackLeft    ticks que le quedan abierto al mercado negro
     */
    /** @param bankBonus extra del banco sobre las ganancias del dúo, en porcentaje (0 si el banco no está abierto) */
    public record CommerceView(boolean wages, long withdrawRoom, long withdrawLimit, List<StallView> stalls, boolean buyerToday,
                               long buyerRoom, double buyerBonus, List<String> buyerPrices, boolean blackOpen, long blackLeft,
                               boolean blackFlawless, List<BlackOfferView> black, int bankBonus) {
    }

    public record StallView(String id, String name, boolean female, String profession, int discount, List<GoodView> goods) {
    }

    public record GoodView(String item, int count, long price, long basePrice, int left) {
    }

    public record BlackOfferView(String kind, String item, int count, long price, long basePrice, String extra, boolean sold) {
    }

    /**
     * Un vecino en la gestión.
     *
     * @param workplace tipo de construcción de su puesto ("" si su oficio no necesita)
     * @param tool      herramienta que necesita ({@code hoe}, {@code axe}…) o ""
     * @param toolState {@code ok}, {@code missing}, {@code none} o {@code unknown} (zona sin cargar)
     */
    public record ResidentView(String id, String name, boolean female, String profession, String workplace, boolean workplaceOk,
                               String tool, String toolState, String home, boolean loaded, boolean injured) {
    }

    public record PlaceView(String key, String type, String dimension, int x, int y, int z, boolean ok, int size, int radius, int capacity,
                            int workers, long expandCost) {
    }

    public record BedView(String key, int x, int y, int z, String owner) {
    }

    /**
     * Defensa de la aldea: asedios, aldeanos (vida, equipo, caídos) y construcciones declaradas.
     *
     * @param nightsUntilRaid noches de desafío que faltan para el asedio (0 si la próxima lo es)
     * @param healCost        Carins de «curar a todos» ahora (0 si nadie está herido)
     */
    public record DefenseView(boolean inaugurated, int nightsUntilRaid, boolean raidNext, boolean raidActive, int raidWaves, int raidDeaths,
                              long lastRaidDay, boolean lastRaidWon, boolean lastRaidFlawless, long healCost, List<DefenderView> defenders,
                              List<BuildingView> buildings) {
    }

    /** Un aldeano en la defensa. {@code where} es «x, y, z» de su lápida si ha caído. */
    public record DefenderView(String id, String name, boolean female, float hp, float maxHp, boolean loaded, boolean equipped,
                               boolean defending, boolean fallen, String where, boolean staying) {
    }

    public record BuildingView(String type, String dimension, int x, int y, int z, boolean ok) {
    }

    /** @param distance bloques hasta el centro, o -1 si está en otra dimensión */
    public record VillageView(String name, String dimension, int x, int y, int z, int radius, boolean chest, int distance) {
    }

    /**
     * @param band           confianza: angry, stranger, acquaintance, friend o close
     * @param followingMe    te sigue a ti
     * @param followingOther sigue al otro miembro del dúo
     * @param distance       bloques hasta donde se le vio por última vez, o -1 si no se sabe o está en otra dimensión
     * @param mood           ánimo de -10 a 10
     * @param personality    forma de ser (friendly, funny, shy, grumpy, flirty, confident)
     * @param spouseName     con quién está casado ("" si con nadie)
     * @param marriedToMe    está casado con quien mira
     * @param child          aún es un niño (se hace mayor en {@code adultAt})
     * @param born           nació en el dúo
     * @param parents        nombres de sus padres
     * @param workUnits      tareas hechas hoy
     * @param lastWage       último sueldo
     * @param parentSeed     semilla del padre o madre compañero (para su aspecto), o 0
     */
    public record CompanionView(String id, String name, boolean female, long seed, String profession, int hearts, String band,
                                boolean followingMe, boolean followingOther, boolean injured, long recoversAt, int distance, int mood,
                                String personality, String spouseName, boolean marriedToMe, boolean child, long adultAt, boolean born,
                                List<String> parents, int workUnits, long lastWage, long parentSeed) {
    }

    /**
     * Gobierno de la aldea (app Aldea).
     *
     * @param mayorIsMe      quien mira es el alcalde
     * @param level          1 aldea, 2 pueblo, 3 villa, 4 ciudad
     * @param estimatedTaxes impuestos que dejaría hoy lo trabajado hasta ahora
     */
    public record TownView(boolean inaugurated, String mayorName, boolean mayorIsMe, long inauguratedAt, int level, int population,
                           int adults, int beds, int taxRate, int maxTax, long treasury, long treasuryCap, long debt, long maxLoan,
                           boolean bank, long salesToday, long merchantCap, long estimatedTaxes, long totalTaxes, double loanFee,
                           List<DayLogView> log, List<JobView> jobs, String partnerName, StoreView store) {
    }

    /**
     * Resumen del cofre comunitario y del trabajo fuera de carga para la app Aldea.
     *
     * @param offlineDay día del último reparto de producción calculada ({@code Long.MIN_VALUE} si nunca)
     * @param pending    objetos calculados que esperan a entrar en el cofre de la aldea
     */
    public record StoreView(int types, long total, int percent, long offlineDay, long offlineCommunal, long offlineMarket, long pending,
                            boolean offlineWork) {
    }

    /**
     * Pantalla del cofre comunitario (solo con ella abierta).
     *
     * @param status {@code ok}, {@code far} (no hay un cofre abierto cerca), {@code no_village} o {@code not_owner}
     * @param items  lo que hay, de más a menos (vacío si no es {@code ok})
     */
    /**
     * Banco de experiencia del dúo.
     *
     * @param points      puntos guardados
     * @param levels      niveles que serían esos puntos empezando de cero
     * @param playerLevel nivel del jugador que mira
     * @param playerPoints puntos totales del jugador que mira
     */
    public record XpBankView(boolean enabled, long points, int levels, int playerLevel, long playerPoints, long max, long deposited,
                             long withdrawn) {
    }

    /**
     * App Lápidas: si el servidor las pone, si este jugador las tiene encendidas y sus lápidas (y las de su compañero de dúo si
     * puede abrirlas), de la más nueva a la más vieja.
     */
    public record GravesView(boolean enabled, boolean on, boolean duoAccess, List<GraveEntryView> graves) {
    }

    /** Una lápida: de quién ({@code mine} si es del que mira), dónde, cuándo (epoch ms) y cuántos objetos guarda. */
    public record GraveEntryView(String owner, boolean mine, String dimension, int x, int y, int z, long time, int items) {
    }

    /**
     * Mercader extranjero de la app Compañía.
     *
     * @param penalty        lo que cobra de más al comprarle, en % (0 con el mercado y el comerciante de la aldea)
     * @param sellPenalty    lo que paga de menos al venderle, en % (de serie 0: el precio justo)
     * @param villageMerchant la aldea tiene su mercado y un comerciante
     * @param room           Carins que aún paga hoy
     */
    public record ForeignView(boolean enabled, int penalty, int sellPenalty, boolean villageMerchant, long room, long cap, List<ForeignLotView> lots) {
    }

    /**
     * Un lote: unidades, lo que cuesta comprarlo (0 si no lo vende), lo que paga por él y su precio justo.
     *
     * @param extra es un mineral de otro mod (con precio estimado), no un lote de la configuración
     */
    public record ForeignLotView(String item, int count, long buy, long sell, long fair, boolean extra) {
    }

    public record CommunalView(String status, String village, int types, int maxTypes, long total, List<CommunalItemView> items) {
    }

    /** @param data el objeto con sus datos (SNBT) si los tiene; vacío si es un objeto normal */
    public record CommunalItemView(String key, String item, long count, String data) {
    }

    public record DayLogView(long day, long wages, long taxes, long sales, long repaid) {
    }

    public record JobView(String profession, int workers, int units) {
    }

    /**
     * Familia de quien mira.
     *
     * @param spouseId      id del compañero o del jugador
     * @param pendingFrom   quién le ha pedido algo (boda o bebé) y aún no ha contestado ("" si nadie)
     * @param pendingKind   «marry» o «baby»
     * @param babyWait      minutos que faltan para poder tener otro bebé (0 = ya)
     */
    public record FamilyView(String spouseName, boolean spouseNpc, String spouseId, long marriedAt, List<BabyView> babies,
                             String pendingFrom, String pendingKind, long babyWait, long familySize) {
    }

    /** @param minutesLeft minutos para poder dejarlo en el suelo (0 = ya puede) */
    public record BabyView(String id, String name, boolean female, long minutesLeft, String parents) {
    }

    /**
     * CariChat: lista de conversaciones y la abierta por quien mira.
     *
     * @param typing nombres de quien está escribiendo en la conversación abierta
     */
    public record ChatView(List<ThreadView> threads, String open, List<MessageView> messages, List<String> typing) {
    }

    /** @param preview último mensaje (texto del jugador o clave de traducción si {@code previewNpc}) */
    /** @param candidate es alguien del tablón «Buscan aldea» (aún no vive en la aldea) */
    public record ThreadView(String id, String title, boolean group, long seed, boolean female, String profession, long parentSeed,
                             String preview, boolean previewNpc, List<String> previewArgs, String previewFrom, long time, int unread,
                             boolean candidate) {
    }

    /** @param text texto del jugador, o clave de traducción si {@code npc} */
    public record MessageView(String from, String fromName, boolean npc, boolean mine, String text, List<String> args, long time) {
    }

    public record TrashView(boolean enabled, String currency, String lastItem, long lastCount, long lastPaid, long remaining,
                            long cap) {
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public String toJson() {
        return GSON.toJson(this);
    }

    public static PhoneSnapshot fromJson(String json) {
        return GSON.fromJson(json, PhoneSnapshot.class);
    }

    /**
     * Tienda Élite. {@code offers} solo se envía si el grupo tiene la app.
     *
     * @param resetAt momento en que se renuevan los límites semanales
     */
    /** @param unlockedTier nivel más alto abierto: 0 superficie, 1 infierno, 2 fin */
    public record EliteView(boolean enabled, boolean owned, long resetAt, List<EliteOfferView> offers, ExchangeView exchange,
                            int unlockedTier) {
    }

    /**
     * Cambio de monedas de la Tienda Élite.
     *
     * @param cobbleDollars saldo del jugador, o -1 si CobbleDollars no está instalado
     * @param dailyCap      Carins que se pueden sacar al día cambiando (0 = sin tope)
     */
    public record ExchangeView(boolean enabled, long emeraldBuy, long emeraldSell, long pack, long packBuy, long packSell,
                               long emeralds, long cobbleDollars, long dailyCap, long earnedToday, long resetAt) {
    }

    /**
     * Artículo de la Tienda Élite.
     *
     * @param stockLeft    compras que quedan esta semana, o -1 si no tiene límite
     * @param enchantments {@code id=nivel} de cada encantamiento
     */
    /**
     * @param tier   {@code overworld}, {@code nether} o {@code end}
     * @param locked el dúo aún no ha llegado a esa categoría del Desafío
     * @param potion poción del objeto, o {@code null}
     */
    public record EliteOfferView(String id, String category, String item, int count, long price, int weeklyStock,
                                 int stockLeft, List<String> enchantments, String tier, boolean locked, String potion) {
    }

    /** Grupo del jugador. {@code duo} es verdadero si hay más de un miembro. */
    public record PartyView(String id, boolean duo, int maxSize, List<MemberView> members, long cooldownEndsAt) {
    }

    public record MemberView(String uuid, String name, boolean online, boolean self) {
    }

    /**
     * Artículo del catálogo.
     *
     * @param kind      {@code APP} o {@code COSMETIC}
     * @param ownership {@code PARTY} o {@code PERSONAL}
     * @param state     {@code BUILTIN}, {@code OWNED}, {@code AVAILABLE}, {@code LOCKED} o {@code COMING_SOON}
     * @param icon      id de ítem que el cliente dibuja como icono
     */
    public record AppView(String id, String kind, String ownership, long price, String state, List<String> requires,
                          String icon, int color, int level, int maxLevel) {
    }

    /** CariBox: filas y huecos ocupados. */
    public record BoxView(boolean enabled, int rows, int usedSlots) {
    }

    /** Álbum de CariLens (vacío si el grupo no tiene la app). */
    /**
     * Álbum de CariLens. {@code photos} son solo las de la página {@code page} (de {@code pages});
     * {@code capacity} es -1 si no hay límite.
     */
    public record LensView(boolean enabled, int capacity, List<PhotoView> photos, int total, int page, int pages) {
    }

    public record PhotoView(String id, String author, long time, String caption, int width, int height) {
    }

    /**
     * Misión visible.
     *
     * @param title       texto literal para misiones personalizadas sin traducción (puede ser {@code null})
     * @param description idem
     */
    public record MissionView(String id, String scope, String category, String status, long reward,
                              boolean requireAllMembers, List<ObjectiveView> objectives,
                              Map<String, Long> contributions, long expiresAt, String title, String description) {
    }

    public record ObjectiveView(String type, String target, long required, long progress) {
    }

    public record LedgerView(long time, long delta, long balanceAfter, String reason, String detail) {
    }

    public record ChronicleView(long time, String type, String actor, List<String> args) {
    }

    public record ExplorationView(int discovered, int total, List<String> biomes) {
    }

    public record InviteView(String uuid, String name, long expiresAt) {
    }

    /**
     * CariCamp: campamento del grupo.
     *
     * @param camp          campamento o {@code null}
     * @param warmupSeconds cuenta atrás hacia el campamento en marcha (0 si no hay)
     * @param gps           GPS de biomas del jugador
     */
    public record CampView(PositionView camp, long cooldownEndsAt, long cost, boolean challengeBlocked,
                           int warmupSeconds, BiomeGpsView gps) {
    }

    /**
     * GPS de biomas de CariCamp (personal).
     *
     * @param target    bioma encontrado ({@code biome} lleva su id) o {@code null}
     * @param searching hay una búsqueda en marcha
     * @param cost      Carins por búsqueda que lo encuentra
     * @param radius    bloques a la redonda que busca
     * @param biomes    ids de los biomas que pueden salir en la dimensión del jugador (solo con CariCamp abierto)
     */
    public record BiomeGpsView(boolean enabled, PositionView target, boolean searching, long cooldownEndsAt, long cost, int radius,
                               List<String> biomes) {
    }

    /**
     * TP Dúo: dónde está el compañero y peticiones de viaje estilo /tpa. Las posiciones solo se envían a
     * miembros del grupo que tienen la app.
     *
     * @param partners           demás miembros conectados
     * @param warmupSeconds      cuenta atrás hacia el compañero en marcha (0 si no hay)
     * @param requestSeconds     lo que dura una petición sin respuesta
     * @param warmupTotalSeconds duración total de la cuenta atrás
     */
    public record DuoTravelView(List<PositionView> partners, long cooldownEndsAt, long cost, boolean challengeBlocked,
                                TravelView incoming, TravelView outgoing, int warmupSeconds, int requestSeconds,
                                int warmupTotalSeconds) {
    }

    /** Petición de viaje estilo /tpa: {@code kind} es {@code GO} (ir hacia) o {@code BRING} (traer). */
    public record TravelView(String name, String kind, long expiresAt) {
    }

    /** Posición de un jugador o del campamento. {@code uuid}, {@code name} y {@code biome} pueden ir vacíos. */
    public record PositionView(String uuid, String name, String dimension, String biome, double x, double y, double z) {
    }

    /** Mercado del día. */
    public record MarketView(boolean enabled, long refreshAt, List<OfferView> offers) {
    }

    public record OfferView(String id, String item, int count, long price, int stockLeft, int dailyStock, String source) {
    }

    /**
     * Desafío Dúo.
     *
     * @param tonight          hay desafío programado para esta noche (aún no ha empezado)
     * @param nightsUntilForced noches hasta el próximo desafío obligatorio (0 = esta noche)
     * @param blockedMobs      mobs que MobsBeGone sigue bloqueando (el servidor debe prepararse)
     */
    public record ChallengeView(boolean enabled, boolean active, boolean tonight, boolean forced, boolean night,
                                long nightsUntilForced, int intervalNights, int level, int maxLevel,
                                int nightsCompleted, long totalKills, long totalCarins, int nightKills,
                                long nightCarins, long killReward, long nightReward, boolean blockSleep,
                                List<String> blockedMobs, int wave, int effectiveLevel, boolean waves,
                                List<CacheView> caches, long xp, long xpLevelStart, long xpNextLevel, List<ChestView> chests,
                                BossesView bosses, TierView tier, PowerView power, RatingView rating) {
    }

    /**
     * Valoración de las noches: si falta valorar la última, el ajuste de dificultad acumulado y la última valoración.
     *
     * @param adjust niveles que se suman (o restan) al de los mobs
     * @param skip   parte de los mobs que no aparece (0 a 0,5)
     */
    public record RatingView(boolean pending, int adjust, int minAdjust, int maxAdjust, String last, String by, double skip) {
    }

    /**
     * Incrementos de poder del desafío y pases para saltar noches.
     *
     * @param next        lo que habrá al subir de nivel ({@code null} en el nivel máximo)
     * @param pokemonNow  escala del daño de los Pokémon (CobbleCari) a este nivel; 0 sin Cobblemon
     * @param raidNext    la próxima noche de desafío es un asedio a la aldea (no se puede saltar)
     */
    public record PowerView(PowerStep now, PowerStep next, double pokemonNow, double pokemonNext, int passes, int maxPasses,
                            int passProgress, int passEvery, long skipCost, boolean raidNext, int skipped) {
    }

    /** Refuerzo de los mobs a un nivel. */
    public record PowerStep(int level, double health, double damage, int gear, int effects, int absorption, boolean fireResistance,
                            double elite, double horde, int squads, int squadSize) {
    }

    /**
     * Categoría del desafío y cuánto se refuerzan ahora los mobs (al nivel efectivo de esta oleada).
     *
     * @param tier          {@code overworld}, {@code nether} o {@code end}
     * @param graceDaysLeft días de gracia que quedan (0 = ninguno)
     * @param graceCap      nivel máximo de los mobs durante la gracia
     */
    public record TierView(boolean enabled, String tier, int graceDaysLeft, int graceDays, int graceCap, int overworldCap,
                           double health, double damage, double rewards) {
    }

    /**
     * Jefes del desafío ({@code null} si están desactivados).
     *
     * @param pendingLevel nivel del jefe que saldrá en la próxima noche de desafío (0 si ninguno)
     * @param nextLevel    siguiente nivel con jefe aún no alcanzado (0 si ninguno)
     */
    public record BossesView(int every, int pendingLevel, String pendingBoss, int nextLevel, String nextBoss,
                             List<BossRecordView> defeated, BossFightView fight, long reward) {
    }

    public record BossRecordView(int level, String boss, long time, String players) {
    }

    /** Jefe en combate ahora mismo. */
    public record BossFightView(String boss, int level, float health, float maxHealth, double x, double y, double z) {
    }

    /** Hucha del dúo ({@code null} si está desactivada). {@code preview}: lo que crecerá mañana si no se saca nada. */
    public record SavingsView(long balance, double dailyRate, long dailyCap, long preview, long totalInterest, long lastInterest,
                              long maxBalance) {
    }

    /** Racha diaria, evento semanal y vitrina de medallas. */
    public record RoutineView(StreakView streak, WeeklyView weekly, List<MedalView> medals, List<BossRecordView> trophies) {
    }

    /**
     * @param cycleDay   día de la semana de racha que toca hoy o mañana (1–7)
     * @param partnerActive el compañero ya ha jugado hoy
     */
    public record StreakView(int days, int best, boolean doneToday, boolean alive, boolean shieldAvailable, boolean duo,
                             boolean partnerActive, boolean duoPaid, long reward, long duoBonus, int cycleDay, List<Long> rewards,
                             long nextDayAt) {
    }

    /** @param paid tramos cobrados (bit 0 mitad, bit 1 completo) */
    public record WeeklyView(String id, String icon, String stat, long goal, long progress, int paid, long halfReward,
                             long fullReward, long endsAt, double bonus, String effect) {
    }

    /** @param tier 0 sin conseguir, 1 bronce, 2 plata, 3 oro */
    public record MedalView(String id, String icon, int tier, long value, List<Long> tiers, List<Long> rewards) {
    }

    /**
     * Cofre del desafío por el mundo.
     *
     * @param kind     AMBUSH (emboscada de mobs) o GUARDIAN (Pokémon guardián)
     * @param fighting el combate ha empezado
     * @param guardian especie del guardián ({@code cobblemon:…}) o vacío
     * @param expiresAt cuándo se desvanece si nadie lo conquista (hora del servidor)
     */
    public record ChestView(String dimension, double x, double y, double z, String kind, boolean fighting, int wave, int waves,
                            String guardian, int guardianLevel, int level, long expiresAt) {
    }

    /**
     * Parte Cobbleverse del Mercado ({@code null} si está desactivada o falta Cobblemon).
     *
     * @param cobbleDollars saldo del jugador, o -1 si CobbleDollars no está instalado
     * @param nextDayAt     cuándo vuelve el regalo y cambian las ofertas
     */
    public record CobbleverseView(boolean cobbleDollarsInstalled, long cobbleDollars, boolean giftEnabled, boolean giftAvailable,
                                  long nextDayAt, boolean shopEnabled, List<CvOfferView> offers, boolean sellEnabled,
                                  List<SellView> party, int salesToday, int maxSales, boolean wonderEnabled, int wondersLeft,
                                  int wondersPerDay, int wonderPool, WonderView lastWonder, LuckView luck, int giftsLeft,
                                  int giftsPerDay, HealView heal, HuntView hunt, ExpeditionView expedition, DexView dex,
                                  List<ShinyAlertView> shinyAlerts, boolean shinyCompass, int levelCap, boolean levelCapSpawns,
                                  int legendaryMinLevelCap, TrainerView trainer, BannerView banner, LeagueView league, PcView pc,
                                  List<String> marked, long markedTotal) {
    }

    /**
     * Caja del PC que se está mirando en la pestaña Vender del CobbleCentro.
     *
     * @param box   índice de la caja (desde 0)
     * @param boxes cajas que tiene el PC
     */
    public record PcView(int box, int boxes, List<SellView> mons) {
    }

    /**
     * Mini Liga de CobbleCari.
     *
     * @param lock      clave de por qué no puede combatir en su categoría (vacía si puede) y sus datos
     * @param levelCap  level cap de COBBLEVERSE (0 sin RCT)
     * @param position  su puesto esta semana (0 si aún no ha puntuado)
     * @param table     tabla de recompensas de todas las categorías
     */
    /**
     * Mini Liga. {@code winPurse}/{@code lossPurse}: bolsa de cada combate de la semana al ganar o perder. {@code training}: si
     * hay zona de entrenamiento; {@code trainingTrainers}: todos los de la categoría; {@code trainingPaidLeft} de
     * {@code trainingPaidPerDay}: combates de entrenamiento que aún pagan hoy, con {@code trainingWin}/{@code trainingLoss}.
     */
    public record LeagueView(String tier, int maxLevel, String lock, List<String> lockArgs, int levelCap, boolean champions,
                             List<LeagueTrainerView> trainers, List<LeagueStandingView> standings, int position, int points,
                             int battlesLeft, int minTeam, List<LeagueMonView> team, LeagueRewardView pending, int lastRank,
                             int totalWins, List<LeagueTierView> table, LeagueRewardView winPurse, LeagueRewardView lossPurse,
                             boolean training, List<LeagueTrainerView> trainingTrainers, int trainingPaidLeft, int trainingPaidPerDay,
                             LeagueRewardView trainingWin, LeagueRewardView trainingLoss) {
    }

    public record LeagueTrainerView(String id, String character, String name, List<String> team, boolean beaten) {
    }

    public record LeagueStandingView(int position, String name, int points, int wins, boolean me) {
    }

    /** @param stageMinLevel nivel mínimo al que existe su etapa */
    public record LeagueMonView(String species, int level, int battleLevel, int stageMinLevel, boolean eligible) {
    }

    /** @param items {@code "id*cantidad"} */
    public record LeagueRewardView(long carins, long dollars, List<String> items) {
    }

    /** Fila de la tabla de recompensas: victoria, top 4 de la semana y ascenso. */
    public record LeagueTierView(String tier, int maxLevel, LeagueRewardView win, List<LeagueRewardView> podium,
                                 LeagueRewardView promotion) {
    }

    /**
     * Panel destacado de CobbleCari (gacha).
     *
     * @param pity        tiradas desde el último destacado en este panel
     * @param nextChance  probabilidad del destacado en la próxima tirada
     */
    public record BannerView(String id, String species, String move, String nature, List<String> evs, int daysLeft, int pity,
                             double nextChance, int softPity, int hardPity, int pullsLeft, int dailyPulls, long singlePrice,
                             long tenPrice, double shinyChance, List<BannerPrizeView> prizes, BannerPullsView last) {
    }

    public record BannerPrizeView(String id, String tier, String item, int count, String species, int level, int perfectIvs) {
    }

    /** Últimas tiradas (para la animación). */
    public record BannerPullsView(long time, String banner, List<BannerResultView> results) {
    }

    /** @param tier featured, epic, rare o common; {@code count} es el nivel si es un Pokémon */
    public record BannerResultView(String tier, String item, int count, String species, boolean shiny) {
    }

    /**
     * Entrenador personal: cada nivel cuesta {@code basePrice + nivel} Carins; cada sesión de EV, {@code evPrice}.
     *
     * @param cap   level cap de RCT (0 si no hay)
     * @param evs   EV de cada Pokémon del equipo (vacío si el entrenamiento de EV está apagado)
     */
    public record TrainerView(long basePrice, int levelsLeft, int levelsPerDay, int cap, boolean evEnabled, long evPrice, int evPerSession,
                              int evSessionsLeft, int evSessionsPerDay, List<TrainerEvView> evs) {
    }

    /** EV de un Pokémon del equipo, en el orden vida, ataque, defensa, ataque especial, defensa especial y velocidad. */
    public record TrainerEvView(String uuid, List<Integer> evs) {
    }

    /** Centro Pokémon de bolsillo ({@code null} si está desactivado). {@code readyAt}: hora del servidor. */
    public record HealView(long price, long readyAt, boolean needed, boolean inBattle) {
    }

    /**
     * Caza del día ({@code null} si está desactivada).
     *
     * @param contrib capturas que ha aportado hoy cada miembro (por nombre)
     */
    public record HuntView(List<HuntTargetView> targets, Map<String, Integer> contrib, int duoMinEach, boolean duo, boolean cleared,
                           boolean duoBonus, int weekClears, int weeklyClears, boolean weekPaid, long clearDollars, long clearCarins,
                           long duoDollars, long duoCarins, long weeklyDollars, long weeklyCarins) {
    }

    /** Objetivo de la caza: {@code kind} SPECIES (value = especie), TYPE (value = tipo) o ANY. */
    public record HuntTargetView(String kind, String value, int count, int progress, boolean done, long dollars, long carins) {
    }

    /** Expediciones ({@code null} si están desactivadas). {@code away}: las que están en marcha. */
    public record ExpeditionView(List<DestinationView> destinations, List<ExpTierView> tiers, int perDay, int startedToday, List<AwayView> away,
                                 int slots) {
    }

    public record DestinationView(String id, String icon, List<String> types, List<String> loot) {
    }

    /**
     * Nivel de expedición: días de Minecraft, nivel mínimo del Pokémon, dinero que trae seguro (con un Pokémon de nivel
     * 1 sin tipo afín) y tiradas de botín normales y raras.
     */
    public record ExpTierView(String id, int days, int minLevel, long dollars, long carins, int rolls, int rareRolls) {
    }

    /** {@code ticksLeft}: ticks de juego que le faltan al enviar el snapshot; {@code totalTicks}: lo que dura. */
    public record AwayView(String species, List<String> aspects, boolean shiny, int level, String destination, int tier, int days,
                           long ticksLeft, long totalTicks, boolean ready) {
    }

    /** Pokédex del dúo ({@code null} si está desactivada). */
    public record DexView(int species, long captures, int shinies, int legends, List<DexEntryView> shinyList, List<DexEntryView> rares,
                          List<DexEntryView> legendList, List<GoalView> goals, Map<String, Integer> types) {
    }

    public record DexEntryView(String species, String player, int level, boolean shiny, int catchRate, long time) {
    }

    public record GoalView(String id, String kind, String type, int count, int progress, boolean done, long carins, long dollars) {
    }

    /** Variocolor salvaje cerca del dúo. {@code near}: junto a quién apareció. */
    public record ShinyAlertView(String species, int level, String dimension, double x, double y, double z, long expiresAt, String near) {
    }

    /** Cajas, tragaperras, mejoras y fusiones del CobbleCentro. Las partes desactivadas llegan vacías o {@code null}. */
    public record LuckView(List<CrateView> crates, SlotsView slots, List<UpgradeView> upgrades, List<FusionView> fusions,
                           LuckResultView last) {
    }

    public record CrateView(String id, long price, String icon, int opened, int dailyLimit, List<RewardView> rewards) {
    }

    /**
     * Premio posible de una caja.
     *
     * @param kind   ITEM, POKEMON, CARINS o COBBLEDOLLARS
     * @param chance probabilidad (0–1)
     */
    public record RewardView(String id, String kind, String icon, String item, int min, int max, List<String> species, int level,
                             boolean shiny, int perfectIvs, String rarity, double chance) {
    }

    /** @param returnToPlayer lo que devuelve la máquina a la larga por cada CobbleDollar apostado (calculado en el servidor) */
    public record SlotsView(List<Long> bets, int spinsLeft, int spinsPerDay, List<SymbolView> symbols, double returnToPlayer) {
    }

    public record SymbolView(String id, String icon, double pay3, double pay2) {
    }

    /** Mejora de Pokémon: {@code kind} iv, level o shiny. */
    public record UpgradeView(String id, String kind, long price, int amount, double chance) {
    }

    public record FusionView(String id, List<IngredientView> inputs, long price, String output, int count, double chance) {
    }

    public record IngredientView(String item, int count) {
    }

    /**
     * Último resultado de suerte del jugador, para la animación.
     *
     * @param kind    crate, spin, upgrade o fusion
     * @param id      caja, mejora o fusión
     * @param reward  índice del premio de la caja
     * @param species Pokémon recibido (caja) o mejorado
     * @param amount  cantidad recibida (objetos, dinero) o valor nuevo (nivel)
     * @param reels   símbolos de la tragaperras
     * @param payout  lo que ha pagado la tragaperras
     */
    public record LuckResultView(String kind, String id, long time, int reward, String species, List<String> aspects, boolean shiny,
                                 int amount, List<Integer> reels, long payout, boolean success) {
    }

    /**
     * Último intercambio prodigioso del jugador (para la animación). {@code from} vacío = Pokémon generado.
     *
     * @param time momento del intercambio (la animación se lanza cuando cambia)
     */
    public record WonderView(String species, List<String> aspects, int level, boolean shiny, String from, String sent, long time) {
    }

    /** Oferta de la tienda Cobbleverse: un objeto ({@code item}) o un Pokémon ({@code species} no vacía). */
    public record CvOfferView(String id, String icon, String item, int count, List<String> species, int level, boolean shiny,
                              int perfectIvs, List<String> moves, long price, int boughtToday, int dailyLimit) {
    }

    /** Pokémon del equipo que se puede vender. {@code blocked} es el motivo si no se puede, o {@code null}. */
    public record SellView(String uuid, String species, String nickname, int level, boolean shiny, int ivTotal, long price,
                           String blocked, List<String> aspects, int evTotal) {
    }

    /** Botín protegido por un escuadrón: dónde está, cuántos guardias quedan y si ya se puede abrir. */
    public record CacheView(String dimension, double x, double y, double z, int guardsLeft, boolean open) {
    }
}
