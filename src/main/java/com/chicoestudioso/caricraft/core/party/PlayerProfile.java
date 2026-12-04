package com.chicoestudioso.caricraft.core.party;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Datos personales de un jugador: grupo, cosméticos y tema. */
public final class PlayerProfile {
    public static final String DEFAULT_THEME = "classic";

    private final UUID uuid;
    private String name;
    private UUID partyId;
    private final Set<String> ownedCosmetics = new LinkedHashSet<>();
    private String theme = DEFAULT_THEME;
    /** Hasta cuándo no puede vincularse (tras desvincular). */
    private long linkCooldownUntil;
    private boolean starterPhoneGiven;
    /** Número de serie del CariPhone vigente (0 = aún no tiene ninguno vinculado). */
    private int phoneSerial;
    /** Recibir consejos del CariPhone en el chat. */
    private boolean tipsEnabled = true;
    /** Ver el HUD de bloques (nombre, mod, cultivos y energía de lo que mira). */
    private boolean hudEnabled = true;
    /** Guardar lo que cae al morir en una lápida (app Lápidas). */
    private boolean gravesEnabled = true;
    private boolean refillEnabled = true;
    /** Día (índice) del último regalo misterioso abierto; -1 si nunca. */
    private long giftDay = -1;
    /** Regalos abiertos el día {@link #giftDay} (los guardados antes de contar valen como 1). */
    private int giftsToday;
    /** Última cura desde el Centro Pokémon de bolsillo (epoch ms). */
    private long lastHealAt;
    /** CobbleDollars ganados estando desconectado (caza del día): se pagan al volver. */
    private long pendingDollars;
    /** Brújula del aviso de variocolor en la barra de acción. */
    private boolean shinyCompass = true;
    /** Día al que se refieren los contadores de la tienda Cobbleverse. */
    private long cobbleverseDay = -1;
    private int salesToday;
    private int wondersToday;
    private final java.util.Map<String, Integer> boughtToday = new java.util.HashMap<>();
    /** Momento de la primera pulsación de "desvincular" (no se persiste). */
    private transient long leaveRequestedAt;
    /** Pareja: otro jugador o un compañero ({@code spouseNpc}); {@code null} si no está casado. */
    private java.util.UUID spouse;
    private String spouseName = "";
    private boolean spouseNpc;
    private long marriedAt;
    /** Último bebé con su pareja (ms). */
    private long lastBabyAt;
    /** Infusor mecánico: tipo de herramienta → id de la que tiene mecanizada (una por tipo). */
    private final java.util.Map<String, String> mechSlots = new java.util.LinkedHashMap<>();
    /** Mini Liga de CobbleCari: categoría (no se reinicia), semana y su ficha, premio por cobrar y último puesto. */
    private String leagueTier = "bronze";
    private long leagueWeek = Long.MIN_VALUE;
    private int leaguePoints = 0;
    private long leagueDay = Long.MIN_VALUE;
    private int leagueBattles = 0;
    private int leagueTotalWins = 0;
    private long leaguePending = 0;
    private int leagueLastRank = 0;
    private long leagueClosed = Long.MIN_VALUE;
    private final java.util.Set<String> leagueBeaten = new java.util.LinkedHashSet<>();
    private long leaguePendingDollars;
    private final java.util.List<String> leaguePendingItems = new java.util.ArrayList<>();
    /** Paneles destacados de CobbleCari: tiradas desde el último destacado, por panel. */
    private final java.util.Map<String, Integer> bannerPity = new java.util.LinkedHashMap<>();
    /** Energía guardada en el depósito del Gigaconstructor (Caritech). */
    private long gigaEnergy;
    /** Acuñadoras que ha puesto («dimensión|x|y|z»): el dúo tiene un tope entre todos sus miembros. */
    private final java.util.Set<String> minters = new java.util.LinkedHashSet<>();

    public PlayerProfile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name == null ? "" : name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public UUID partyId() {
        return partyId;
    }

    public void setPartyId(UUID partyId) {
        this.partyId = partyId;
    }

    public Set<String> ownedCosmetics() {
        return ownedCosmetics;
    }

    public String theme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme == null || theme.isBlank() ? DEFAULT_THEME : theme;
    }

    public long linkCooldownUntil() {
        return linkCooldownUntil;
    }

    public void setLinkCooldownUntil(long linkCooldownUntil) {
        this.linkCooldownUntil = linkCooldownUntil;
    }

    public boolean starterPhoneGiven() {
        return starterPhoneGiven;
    }

    public void setStarterPhoneGiven(boolean starterPhoneGiven) {
        this.starterPhoneGiven = starterPhoneGiven;
    }

    public int phoneSerial() {
        return phoneSerial;
    }

    public void setPhoneSerial(int phoneSerial) {
        this.phoneSerial = Math.max(0, phoneSerial);
    }

    public boolean tipsEnabled() {
        return tipsEnabled;
    }

    public void setTipsEnabled(boolean tipsEnabled) {
        this.tipsEnabled = tipsEnabled;
    }

    public boolean hudEnabled() {
        return hudEnabled;
    }

    public void setHudEnabled(boolean hudEnabled) {
        this.hudEnabled = hudEnabled;
    }

    public boolean gravesEnabled() {
        return gravesEnabled;
    }

    public void setGravesEnabled(boolean gravesEnabled) {
        this.gravesEnabled = gravesEnabled;
    }

    /** Relleno de la mano (personal, encendido de serie). */
    public boolean refillEnabled() {
        return refillEnabled;
    }

    public void setRefillEnabled(boolean refillEnabled) {
        this.refillEnabled = refillEnabled;
    }

    public long lastHealAt() {
        return lastHealAt;
    }

    public void setLastHealAt(long lastHealAt) {
        this.lastHealAt = lastHealAt;
    }

    public long pendingDollars() {
        return pendingDollars;
    }

    public void setPendingDollars(long pendingDollars) {
        this.pendingDollars = Math.max(0, pendingDollars);
    }

    public boolean shinyCompass() {
        return shinyCompass;
    }

    public void setShinyCompass(boolean shinyCompass) {
        this.shinyCompass = shinyCompass;
    }

    public int giftsToday() {
        return giftsToday;
    }

    public void setGiftsToday(int giftsToday) {
        this.giftsToday = Math.max(0, giftsToday);
    }

    public long giftDay() {
        return giftDay;
    }

    public void setGiftDay(long giftDay) {
        this.giftDay = giftDay;
    }

    public long cobbleverseDay() {
        return cobbleverseDay;
    }

    public void setCobbleverseDay(long cobbleverseDay) {
        this.cobbleverseDay = cobbleverseDay;
    }

    public int salesToday() {
        return salesToday;
    }

    public void setSalesToday(int salesToday) {
        this.salesToday = Math.max(0, salesToday);
    }

    public int wondersToday() {
        return wondersToday;
    }

    public void setWondersToday(int wondersToday) {
        this.wondersToday = Math.max(0, wondersToday);
    }

    /** Compras de hoy en la tienda Cobbleverse, por oferta. */
    public java.util.Map<String, Integer> boughtToday() {
        return boughtToday;
    }

    public long leaveRequestedAt() {
        return leaveRequestedAt;
    }

    public void setLeaveRequestedAt(long leaveRequestedAt) {
        this.leaveRequestedAt = leaveRequestedAt;
    }

    public java.util.UUID spouse() {
        return spouse;
    }

    public String spouseName() {
        return spouseName;
    }

    public boolean spouseNpc() {
        return spouseNpc;
    }

    public long marriedAt() {
        return marriedAt;
    }

    public boolean married() {
        return spouse != null;
    }

    public void marry(java.util.UUID spouse, String spouseName, boolean npc, long at) {
        this.spouse = spouse;
        this.spouseName = spouseName == null ? "" : spouseName;
        this.spouseNpc = npc;
        this.marriedAt = at;
    }

    public void divorce() {
        this.spouse = null;
        this.spouseName = "";
        this.spouseNpc = false;
        this.marriedAt = 0;
    }

    public long lastBabyAt() {
        return lastBabyAt;
    }

    public void setLastBabyAt(long lastBabyAt) {
        this.lastBabyAt = lastBabyAt;
    }

    public String leagueTier() {
        return leagueTier;
    }

    public void setLeagueTier(String value) {
        this.leagueTier = value;
    }

    public long leagueWeek() {
        return leagueWeek;
    }

    public void setLeagueWeek(long value) {
        this.leagueWeek = value;
    }

    public int leaguePoints() {
        return leaguePoints;
    }

    public void setLeaguePoints(int value) {
        this.leaguePoints = value;
    }

    public long leagueDay() {
        return leagueDay;
    }

    public void setLeagueDay(long value) {
        this.leagueDay = value;
    }

    public int leagueBattles() {
        return leagueBattles;
    }

    public void setLeagueBattles(int value) {
        this.leagueBattles = value;
    }

    public int leagueTotalWins() {
        return leagueTotalWins;
    }

    public void setLeagueTotalWins(int value) {
        this.leagueTotalWins = value;
    }

    public long leaguePending() {
        return leaguePending;
    }

    public void setLeaguePending(long value) {
        this.leaguePending = value;
    }

    public int leagueLastRank() {
        return leagueLastRank;
    }

    public void setLeagueLastRank(int value) {
        this.leagueLastRank = value;
    }

    public long leagueClosed() {
        return leagueClosed;
    }

    public void setLeagueClosed(long value) {
        this.leagueClosed = value;
    }

    public long leaguePendingDollars() {
        return leaguePendingDollars;
    }

    public void setLeaguePendingDollars(long value) {
        this.leaguePendingDollars = value;
    }

    /** Objetos de la liga por cobrar ({@code "id*cantidad"}). */
    public java.util.List<String> leaguePendingItems() {
        return leaguePendingItems;
    }

    /** Entrenadores de la liga ganados esta semana. */
    public java.util.Set<String> leagueBeaten() {
        return leagueBeaten;
    }

    public long gigaEnergy() {
        return gigaEnergy;
    }

    public void setGigaEnergy(long value) {
        this.gigaEnergy = Math.max(0, value);
    }

    public java.util.Map<String, Integer> bannerPity() {
        return bannerPity;
    }

    public java.util.Map<String, String> mechSlots() {
        return mechSlots;
    }

    public java.util.Set<String> minters() {
        return minters;
    }
}
