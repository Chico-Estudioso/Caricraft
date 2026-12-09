package com.chicoestudioso.caricraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuración del servidor ({@code config/caricraft.json}). Los valores se validan al cargar.
 * Los precios y recompensas del cliente siempre vienen del servidor.
 */
public final class CaricraftConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caricraft Mod");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String FILE_NAME = "caricraft.json";
    /** Versión del formato de configuración; permite migrar valores por defecto antiguos. */
    public static final int CURRENT_VERSION = 7;

    /** Versión con la que se escribió el archivo (0 = anterior a las migraciones). */
    public int configVersion = CURRENT_VERSION;

    /**
     * Zona horaria de los reinicios diarios (regalo misterioso, ofertas, misiones diarias y semanales): cambian a las
     * 00:00 de esta zona. Identificador IANA, p. ej. "Europe/Madrid", "America/Mexico_City" o "UTC".
     */
    public String timeZone = "Europe/Madrid";

    /** Entregar un CariPhone la primera vez que un jugador entra al servidor (solo si {@code phone.personal} es falso). */
    public boolean giveStarterPhone = true;
    /** CariPhone personal: uno por jugador (ver docs/PHONE_AND_APPS.md). */
    public PhoneConfig phone = new PhoneConfig();
    /** Consejos del CariPhone en el chat. */
    public TipsConfig tips = new TipsConfig();
    /** Saldo inicial de un grupo nuevo. */
    public long startingBalance = 0;
    /** Tamaño máximo de grupo. El MVP está pensado para dúos (2). */
    public int maxPartySize = 2;
    /** Segundos que dura una invitación. */
    public int inviteExpirySeconds = 300;
    /** Invitaciones salientes pendientes por jugador. */
    public int maxPendingInvites = 3;
    /** Horas de espera tras desvincularse antes de poder unirse a otro grupo. */
    public int unlinkCooldownHours = 24;
    /** Asientos del ledger que se conservan por grupo. */
    public int ledgerSize = 100;
    /** Entradas de crónica que se conservan por grupo. */
    public int chronicleMaxEntries = 300;
    /** Guardar coordenadas exactas en las crónicas. */
    public boolean chronicleRecordCoordinates = false;
    /** Carins por bioma nuevo cuando el grupo tiene la app Exploración. */
    public long biomeDiscoveryReward = 5;
    /** Multiplicador global de recompensas de misiones. */
    public double missionRewardMultiplier = 1.0;
    /** Acciones del teléfono permitidas por segundo y jugador. */
    public int actionsPerSecond = 20;
    /** Cada cuántos ticks se muestrea bioma y distancia de cada jugador. */
    public int progressSampleTicks = 40;
    /** Sobrescritura de precios por id de artículo (p. ej. "chronicles": 300). */
    public Map<String, Long> prices = new LinkedHashMap<>();
    /** Artículos de la tienda desactivados por id. */
    public List<String> disabledItems = new ArrayList<>();
    /** CariLens: álbum de fotos (ver docs/CARILENS.md). */
    public LensConfig lens = new LensConfig();
    /** CariCamp: campamento y viajes (ver docs/CARICAMP.md). */
    public CampConfig camp = new CampConfig();
    /** Mercado: objetos por Carins (ver docs/MARKET.md). */
    public MarketConfig market = new MarketConfig();
    /** Cobbleverse: regalo misterioso, tienda y venta de Pokémon en CobbleDollars (ver docs/COBBLEVERSE.md). */
    public CobbleverseConfig cobbleverse = new CobbleverseConfig();
    /** Desafío Dúo: noches con mobs vanilla equipados (ver docs/CHALLENGE.md). */
    public ChallengeConfig challenge = new ChallengeConfig();
    /** Racha diaria, eventos semanales y vitrina de medallas. */
    public RoutineConfig routine = new RoutineConfig();
    /** Limpieza periódica de objetos del suelo (contra el lag). */
    public CleanerConfig cleaner = new CleanerConfig();
    /** Hucha del dúo (app de pago). */
    public SavingsConfig savings = new SavingsConfig();
    /** Banco de experiencia del dúo (app Banco XP). */
    public XpBankConfig xpBank = new XpBankConfig();
    /** HUD de bloques: nombre, mod, cultivos y energía de lo que se mira (cada jugador lo apaga en Ajustes). */
    public HudConfig hud = new HudConfig();
    /** Lápidas del jugador: al morir, lo que cae se guarda en una lápida (cada jugador las apaga en su app Lápidas). */
    public GravesConfig graves = new GravesConfig();
    /** Relleno de la mano: al gastar el último bloque de la mano, se trae el siguiente montón igual del inventario. */
    public RefillConfig refill = new RefillConfig();
    /** Mochila de Poké Balls: si las Poké Balls que se recogen del suelo entran solas en ella. */
    public BallBagConfig ballBag = new BallBagConfig();
    /** Ascensor: hasta cuántos bloques busca otro ascensor. Ver docs/ELEVATOR.md. */
    public ElevatorConfig elevator = new ElevatorConfig();
    /** Tienda Élite (app de pago). Su precio se cambia en {@code prices} con la clave {@code elite}. */
    public EliteConfig elite = new EliteConfig();
    /** Papelera del inventario: tirar objetos y cobrar un poco por la basura típica (ver docs/TRASH.md). */
    public TrashConfig trash = new TrashConfig();
    public WorkshopConfig workshop = new WorkshopConfig();
    public CompanyConfig company = new CompanyConfig();
    public CaritechConfig caritech = new CaritechConfig();
    /** Recolector del rancho de CobbleCari: guarda el botín de los ranchos y calcula lo de cuando no estabais. Ver docs/RANCH_COLLECTOR.md. */
    public RanchConfig ranch = new RanchConfig();
    /** Casino de la aldea con el club de entrenadores Pokémon (necesita CobbleCari, Compañía y Caritech). Ver docs/CLUB.md. */
    public ClubConfig club = new ClubConfig();
    /** Copias de seguridad del guardado de Caricraft en {@code <mundo>/caricraft_backups}. Ver docs/BACKUPS.md. */
    public BackupConfig backups = new BackupConfig();

    /** Caricraft & Compañía: aldea del dúo y compañeros con oficios. */
    /** Caritech: energía (Team Reborn Energy), cables, baterías y generadores. Ver docs/CARITECH.md. */
    public static final class CaritechConfig {
        private static final int HEAT_TARGET_MIN = 4;
        /** Activa la sección Caritech del CariPhone (Infusor mecánico y orbes). Los bloques existen siempre. */
        public boolean enabled = true;
        /** Bloques de diamante que se entregan dentro de la app para estrenar el Infusor mecánico (tras pagarlo). */
        public int mechDiamondBlocks = 3;
        /** Bloques de esmeralda que se entregan dentro de la app para estrenar el Infusor mecánico. */
        public int mechEmeraldBlocks = 3;
        /** Carins por un orbe mecánico en el Infusor mecánico. */
        public long orbPrice = 20;
        /** Carins por un paquete de 16 orbes. */
        public long orbPackPrice = 280;
        /** Carins por poner (o cambiar) una runa de color a una herramienta mecanizada. */
        public long runePrice = 150;
        /** Acuñadora: E por tick que gasta (más con mejoras de velocidad). */
        public long minterRate = 512;
        /** Acuñadora: E por cada Carin acuñado (con la luna normal). */
        public long minterEnergyPerCarin = 250_000;
        /** Acuñadora: días de acuñado que caben dentro si no se recoge. */
        public int minterMaxDays = 3;
        /** Acuñadoras que puede tener un dúo a la vez. */
        public int mintersPerParty = 2;
        /**
         * Carins que acuña como mucho cada acuñadora en un día de Minecraft (0 = sin tope). Con la energía de Caritech 6 y los
         * módulos de velocidad podría acuñar sin parar; con el tope, la economía de Carins sigue igual.
         */
        public int minterDailyCap = 60;
        /** Procesador de menas: E por mena procesada y E por tick. */
        public long processorEnergy = 1600;
        public long processorRate = 64;
        /** Destilador de pociones: E por poción y E por tick. */
        public long distillerEnergy = 3000;
        public long distillerRate = 64;
        /** Probabilidad de que un mob del desafío suelte su alma (los élites, siempre). */
        public double soulChance = 0.3;
        /** Orbes para mecanizar un tótem de inmortalidad a nivel I y a nivel II. */
        public int totemOrbs1 = 16;
        public int totemOrbs2 = 32;
        /** E por tick a mediodía del panel solar (el avanzado, cuatro veces; el de élite, dieciséis). */
        public long solarRate = 128;
        /** E por tick a medianoche del panel lunar con luna llena (menos con las otras fases). */
        public long lunarRate = 1024;
        /** E por tick del aerogenerador a la altura 110 con todo despejado (sube con la altura y con mal tiempo). */
        public long windRate = 160;
        /** E por cada nivel de frecuencia (1 a 15) de una vibración que capta el resonador de sculk. */
        public long vibrationPerFrequency = 240;
        /** Tope de E por segundo del resonador de sculk. */
        public long vibrationMaxPerSecond = 4800;
        /** E por tick por cada Pokémon en los ranchos de alrededor (eléctricos, el triple). */
        public long ranchPerPokemon = 16;
        /** Pokémon que cuentan como mucho para un generador de rancho. */
        public int ranchMaxPokemon = 16;
        /** Bloques alrededor del generador de rancho en los que se buscan ranchos. */
        public int ranchRadius = 8;
        /** E por tick por cada molinero trabajando en el molino de la aldea (hasta 4). */
        public long millPerWorker = 128;
        /** Generador termoeléctrico: E por tick como mucho (con el calor y el frío equilibrados). */
        public long thermoRate = 4096;
        /** Generador termoeléctrico: puntos de calor y de frío que hacen falta para el máximo (2 menos por módulo de eficiencia). */
        public int thermoTarget = 12;
        /** Turbina hidráulica: E por tick por cada bloque de cascada seguido encima. */
        public long hydroPerBlock = 256;
        /** Turbina hidráulica: bloques de cascada que cuentan (4 más por módulo de eficiencia). */
        public int hydroMaxBlocks = 32;
        /** Dinamo Voltio: E por tick por cada nivel de un Pokémon eléctrico de los ranchos de alrededor. */
        public long dynamoPerLevel = 20;
        /** Dinamo Voltio: Pokémon eléctricos que cuentan (los de más nivel; uno más por módulo de eficiencia). */
        public int dynamoMaxPokemon = 4;
        /** Caldera de vapor: E por tick mientras quema. */
        public long boilerRate = 32_768;
        /** Caldera de vapor: E por cada tick de combustible (un carbón son 1.600 ticks). */
        public long boilerPerBurnTick = 256;
        /** Caldera de vapor: mB de agua por segundo si la saca de un tanque o tubería (con una fuente al lado no gasta). */
        public long boilerWaterPerSecond = 100;
        /** Núcleo estelar: E por tick mientras tiene estrella. */
        public long starCoreRate = 131_072;
        /** Núcleo estelar: ticks de trabajo por estrella del Nether (24.000 = un día de Minecraft). */
        public long starCoreTicksPerStar = 24_000;
        /** Lo que suma cada módulo de velocidad en la caldera de vapor y el núcleo estelar (0.125 = +12,5 %; ×1,5 con cuatro). */
        public double heavySpeedBonus = 0.125;
        /** Mejoras de cada tipo que caben en una máquina. */
        public int upgradeMax = 4;
        /** Lo que suma cada mejora de velocidad a la generación (0.5 = +50 %). */
        public double speedUpgradeBonus = 0.5;
        /** Lo que ahorra cada módulo de eficiencia en las máquinas y hornos (0.15 = 15 % menos energía o combustible; como mucho, 60 %). */
        public double efficiencyStep = 0.15;
        /** Hornos de Caritech con módulo de fábrica: E por objeto fundido (con una receta normal de 200 ticks). */
        public long furnaceEnergyPerItem = 1000;
        /** Hornos de Caritech con módulo generador: E por cada tick de combustible quemado (un carbón son 1.600 ticks). */
        public long furnaceGeneratorPerBurnTick = 16;
        /** Bloques a los que tiene que estar una mesa de crafteo para abrir el Gigaconstructor. */
        public int gigaconstructorTableRange = 4;
        /** Bloques que puede tocar un gadget en una sola acción (construir, intercambiar, destruir o pegar). */
        public int gadgetMaxBlocks = 1024;
        /** Bloques que hace un gadget por tick (el resto, en los ticks siguientes, para no dar lag). */
        public int gadgetBlocksPerTick = 128;
        /** Lado máximo (en bloques) de la zona que puede copiar el gadget de copiar y pegar. */
        public int copyMaxSide = 32;
        /** Bloques (sin contar el aire) que puede guardar una plantilla. */
        public int copyMaxBlocks = 8192;

        /** Caritech 6: los generadores que seguían con el valor por defecto antiguo pasan al nuevo. */
        void migrateCaritech6() {
            CaritechConfig fresh = new CaritechConfig();
            if (solarRate == 16) {
                solarRate = fresh.solarRate;
            }
            if (windRate == 20) {
                windRate = fresh.windRate;
            }
            if (vibrationPerFrequency == 30) {
                vibrationPerFrequency = fresh.vibrationPerFrequency;
            }
            if (vibrationMaxPerSecond == 600) {
                vibrationMaxPerSecond = fresh.vibrationMaxPerSecond;
            }
            if (ranchPerPokemon == 2) {
                ranchPerPokemon = fresh.ranchPerPokemon;
            }
            if (millPerWorker == 16) {
                millPerWorker = fresh.millPerWorker;
            }
            if (furnaceGeneratorPerBurnTick == 4) {
                furnaceGeneratorPerBurnTick = fresh.furnaceGeneratorPerBurnTick;
            }
        }

        CaritechConfig validate() {
            solarRate = Math.max(0, Math.min(100_000, solarRate));
            lunarRate = Math.max(0, Math.min(1_000_000, lunarRate));
            windRate = Math.max(0, Math.min(100_000, windRate));
            thermoRate = Math.max(0, Math.min(10_000_000, thermoRate));
            thermoTarget = clamp(thermoTarget, HEAT_TARGET_MIN, 200);
            hydroPerBlock = Math.max(0, Math.min(1_000_000, hydroPerBlock));
            hydroMaxBlocks = clamp(hydroMaxBlocks, 1, 256);
            dynamoPerLevel = Math.max(0, Math.min(100_000, dynamoPerLevel));
            dynamoMaxPokemon = clamp(dynamoMaxPokemon, 1, 64);
            boilerRate = Math.max(0, Math.min(100_000_000, boilerRate));
            boilerPerBurnTick = Math.max(0, Math.min(1_000_000, boilerPerBurnTick));
            boilerWaterPerSecond = Math.max(0, Math.min(100_000, boilerWaterPerSecond));
            starCoreRate = Math.max(0, Math.min(1_000_000_000, starCoreRate));
            starCoreTicksPerStar = Math.max(20, Math.min(10_000_000, starCoreTicksPerStar));
            if (!(heavySpeedBonus >= 0) || heavySpeedBonus > 10) {
                heavySpeedBonus = 0.125;
            }
            minterDailyCap = clamp(minterDailyCap, 0, 1_000_000);
            vibrationPerFrequency = Math.max(0, Math.min(100_000, vibrationPerFrequency));
            vibrationMaxPerSecond = Math.max(0, Math.min(1_000_000, vibrationMaxPerSecond));
            ranchPerPokemon = Math.max(0, Math.min(100_000, ranchPerPokemon));
            ranchMaxPokemon = clamp(ranchMaxPokemon, 0, 64);
            mechDiamondBlocks = clamp(mechDiamondBlocks, 0, 64);
            mechEmeraldBlocks = clamp(mechEmeraldBlocks, 0, 64);
            orbPrice = Math.max(1, Math.min(100_000, orbPrice));
            orbPackPrice = Math.max(1, Math.min(1_000_000, orbPackPrice));
            runePrice = Math.max(0, Math.min(100_000, runePrice));
            minterRate = Math.max(1, Math.min(1_000_000, minterRate));
            minterEnergyPerCarin = Math.max(1000, Math.min(1_000_000_000L, minterEnergyPerCarin));
            minterMaxDays = clamp(minterMaxDays, 1, 30);
            mintersPerParty = clamp(mintersPerParty, 0, 16);
            processorEnergy = Math.max(1, Math.min(1_000_000, processorEnergy));
            processorRate = Math.max(1, Math.min(100_000, processorRate));
            distillerEnergy = Math.max(1, Math.min(1_000_000, distillerEnergy));
            distillerRate = Math.max(1, Math.min(100_000, distillerRate));
            if (!(soulChance >= 0 && soulChance <= 1)) {
                soulChance = 0.3;
            }
            totemOrbs1 = clamp(totemOrbs1, 0, 10_000);
            totemOrbs2 = clamp(totemOrbs2, 0, 10_000);
            ranchRadius = clamp(ranchRadius, 2, 16);
            millPerWorker = Math.max(0, Math.min(100_000, millPerWorker));
            upgradeMax = clamp(upgradeMax, 0, 16);
            if (!(speedUpgradeBonus >= 0) || speedUpgradeBonus > 10) {
                speedUpgradeBonus = 0.5;
            }
            if (!(efficiencyStep >= 0) || efficiencyStep > 0.5) {
                efficiencyStep = 0.15;
            }
            furnaceEnergyPerItem = Math.max(0, Math.min(1_000_000, furnaceEnergyPerItem));
            furnaceGeneratorPerBurnTick = Math.max(0, Math.min(10_000, furnaceGeneratorPerBurnTick));
            gigaconstructorTableRange = clamp(gigaconstructorTableRange, 1, 16);
            gadgetMaxBlocks = clamp(gadgetMaxBlocks, 1, 32_768);
            gadgetBlocksPerTick = clamp(gadgetBlocksPerTick, 1, 4096);
            copyMaxSide = clamp(copyMaxSide, 1, 64);
            copyMaxBlocks = clamp(copyMaxBlocks, 1, 65_536);
            return this;
        }
    }

    public static final class CompanyConfig {
        /** Activa la app Compañía y los compañeros. */
        public boolean enabled = true;
        /** Carins que cuesta contratar al primer compañero. */
        public long hireCost = 150;
        /** Carins de más por cada compañero que ya tiene el dúo. */
        public long hireCostStep = 50;
        /** Compañeros como mucho por dúo. */
        public int maxCompanions = 8;
        /** Radio de la aldea en bloques: ahí trabajan y pasean. */
        public int villageRadius = 48;
        /** Corazones con los que llega un compañero nuevo. */
        public int startHearts = 5;
        /** Corazones que hacen falta para darle un oficio. */
        public int jobHearts = 10;
        /** Corazones por hablar con él (una vez al día por jugador). */
        public int talkHearts = 3;
        /** Corazones como mucho por un regalo. */
        public int giftMaxHearts = 6;
        /** Regalos que cuentan por jugador, compañero y día. */
        public int giftsPerDay = 3;
        /** Corazones que pierde al caer herido. */
        public int injuryHearts = 5;
        /** Minutos que tarda en volver a la aldea tras caer herido. */
        public int recoverMinutes = 10;
        /** Los aldeanos que mueren dejan una lápida y hay que revivirlos (tótem mecanizado II en el cementerio). Si es falso, vuelven heridos pasado {@code recoverMinutes}. */
        public boolean tombstones = true;
        /** Herramientas de oficio gratis (como antes). Si es falso, cada aldeano usa la que le da el jugador en su equipo y se gasta. */
        public boolean freeTools = false;
        /** Los vecinos nuevos se convencen por CariChat desde el tablón «Buscan aldea» (en vez de contratarlos pagando). */
        public boolean recruitment = true;
        /** Sueldos e impuestos de los trabajadores (desactivados: la aldea gana con el comprador de mercancías). */
        public boolean wages = false;
        /** Parte (en %) de lo que producen los trabajadores que va al cofre comunitario de la aldea. */
        public int communalPercent = 40;
        /** Cosas distintas que caben en el cofre comunitario (de cada una, hasta mil millones). */
        public int communalMaxTypes = 1000;
        /** Los trabajadores siguen produciendo, calculado, cuando su chunk no está cargado. */
        public boolean offlineWork = true;
        /**
         * Minutos que hay que verle trabajar (cargado) antes de que produzca fuera de carga. Con poco tiempo, la primera cosecha
         * de un campo ya maduro daría un ritmo inflado.
         */
        public int offlineMinObservedMinutes = 20;
        /** Tope de objetos por hora y trabajador fuera de carga. */
        public int offlineMaxPerHour = 1200;
        /** Objetos que pueden esperar a entrar en el cofre de la aldea; lo que pase va al cofre comunitario. */
        public int pendingMarketMax = 20_000;
        /** Con sueldos activados, nivel de la aldea desde el que cuentan (3 = villa). */
        public int wagesMinLevel = 3;
        /** Lo más que paga el comprador de mercancías en cada visita, por nivel de la aldea. */
        public long buyerCapPerLevel = 150;
        /** Lo que paga el comprador de mercancías respecto a la tabla del comerciante (compra al por mayor). */
        public double buyerMultiplier = 4.0;
        /** Lo que el alcalde puede sacar al día de la tesorería, por nivel de la aldea (el doble con banquero). */
        public long withdrawPerLevel = 50;
        /** Extra sobre las ganancias de Carins del dúo con el banco construido y un banquero trabajando (0,02 = +2 %; 0 = nada). */
        public double bankerIncomeBonus = 0.02;
        /** Corazones como mucho por jugador, compañero y día con las interacciones en persona. */
        public int interactHeartsPerDay = 15;
        /** Bloques como mucho para interactuar en persona. */
        public int interactRange = 8;
        /** Corazones que hacen falta para que acepte casarse (con un anillo de boda en la mano). */
        public int marryHearts = 80;
        /** Corazones que pierde con un divorcio. */
        public int divorceHearts = 40;
        /** Hijos (bebés, niños y mayores nacidos en el dúo) como mucho por dúo. */
        public int maxChildren = 6;
        /** Minutos entre un bebé y el siguiente de la misma pareja. */
        public int babyCooldownMinutes = 60;
        /** Minutos que hay que llevar al bebé antes de poder dejarlo en el suelo. */
        public int babyGrowMinutes = 20;
        /** Minutos que tarda un niño en hacerse mayor (y poder trabajar). */
        public int childGrowMinutes = 120;
        /** Impuesto máximo (en %) en una ciudad; las aldeas pequeñas tienen menos (10, 15, 20 y este). */
        public int maxTaxRate = 30;
        /** Sueldo máximo de un trabajador al día, en Carins. */
        public int wageCap = 20;
        /** Tope de la tesorería sin banco. */
        public long treasuryCap = 300;
        /** Tope de la tesorería con banco, por nivel de la aldea. */
        public long bankTreasuryPerLevel = 2000;
        /** Préstamo máximo del banco por nivel de la aldea. */
        public long loanPerLevel = 250;
        /** Comisión del préstamo (0.1 = un 10 %). */
        public double loanFee = 0.10;
        /** Lo más que vende el comerciante al día, en Carins, por nivel de la aldea. */
        public long merchantCapPerLevel = 30;
        /** Lo que paga el comerciante por cada 64 unidades, por id de objeto. */
        public Map<String, Double> merchantPrices = new LinkedHashMap<>(defaultMerchantPrices());
        /** Mercader extranjero de la app Compañía: compra y vende minerales y materiales desde el principio. */
        public ForeignConfig foreign = new ForeignConfig();
        /** Minerales de otros mods (Oritech y cualquiera con las etiquetas comunes {@code c:}): los mercaderes los compran y venden. */
        public ModMaterialsConfig modMaterials = new ModMaterialsConfig();

        static Map<String, Double> defaultMerchantPrices() {
            Map<String, Double> prices = new LinkedHashMap<>();
            for (String crop : List.of("wheat", "carrot", "potato", "beetroot", "melon_slice", "sweet_berries", "sugar_cane", "pumpkin")) {
                prices.put("minecraft:" + crop, 3.0);
            }
            for (String wood : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry")) {
                prices.put("minecraft:" + wood + "_log", 4.0);
            }
            prices.put("minecraft:cod", 6.0);
            prices.put("minecraft:salmon", 6.0);
            prices.put("minecraft:tropical_fish", 8.0);
            prices.put("minecraft:pufferfish", 8.0);
            prices.put("minecraft:cobblestone", 1.0);
            prices.put("minecraft:coal", 8.0);
            prices.put("minecraft:raw_copper", 6.0);
            prices.put("minecraft:raw_iron", 16.0);
            prices.put("minecraft:raw_gold", 24.0);
            prices.put("minecraft:egg", 2.0);
            prices.put("minecraft:leather", 6.0);
            prices.put("minecraft:string", 2.0);
            prices.put("minecraft:bone", 1.0);
            return prices;
        }

        CompanyConfig validate() {
            hireCost = Math.max(0, Math.min(100_000, hireCost));
            hireCostStep = Math.max(0, Math.min(10_000, hireCostStep));
            maxCompanions = clamp(maxCompanions, 1, 32);
            villageRadius = clamp(villageRadius, 16, 128);
            startHearts = clamp(startHearts, -50, 100);
            jobHearts = clamp(jobHearts, -50, 100);
            talkHearts = clamp(talkHearts, 0, 50);
            giftMaxHearts = clamp(giftMaxHearts, 1, 50);
            giftsPerDay = clamp(giftsPerDay, 0, 20);
            injuryHearts = clamp(injuryHearts, 0, 100);
            recoverMinutes = clamp(recoverMinutes, 1, 120);
            interactHeartsPerDay = clamp(interactHeartsPerDay, 0, 100);
            interactRange = clamp(interactRange, 3, 32);
            marryHearts = clamp(marryHearts, 0, 100);
            divorceHearts = clamp(divorceHearts, 0, 150);
            maxChildren = clamp(maxChildren, 0, 32);
            babyCooldownMinutes = clamp(babyCooldownMinutes, 0, 10_080);
            babyGrowMinutes = clamp(babyGrowMinutes, 0, 1_440);
            childGrowMinutes = clamp(childGrowMinutes, 1, 10_080);
            maxTaxRate = clamp(maxTaxRate, 0, 50);
            wageCap = clamp(wageCap, 0, 1_000);
            treasuryCap = Math.max(0, Math.min(1_000_000, treasuryCap));
            bankTreasuryPerLevel = Math.max(0, Math.min(1_000_000, bankTreasuryPerLevel));
            loanPerLevel = Math.max(0, Math.min(1_000_000, loanPerLevel));
            if (!(loanFee >= 0) || loanFee > 1) {
                loanFee = 0.10;
            }
            merchantCapPerLevel = Math.max(0, Math.min(100_000, merchantCapPerLevel));
            communalPercent = clamp(communalPercent, 0, 100);
            communalMaxTypes = clamp(communalMaxTypes, 16, 10_000);
            offlineMinObservedMinutes = clamp(offlineMinObservedMinutes, 1, 120);
            offlineMaxPerHour = clamp(offlineMaxPerHour, 0, 100_000);
            pendingMarketMax = clamp(pendingMarketMax, 0, 1_000_000);
            if (merchantPrices == null) {
                merchantPrices = new LinkedHashMap<>(defaultMerchantPrices());
            }
            merchantPrices.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !(e.getValue() >= 0) || e.getValue() > 10_000);
            if (foreign == null) {
                foreign = new ForeignConfig();
            }
            foreign.validate();
            if (modMaterials == null) {
                modMaterials = new ModMaterialsConfig();
            }
            modMaterials.validate();
            return this;
        }
    }

    /**
     * Minerales de otros mods. El servidor los encuentra por las etiquetas comunes ({@code c:ingots/…}, {@code c:ores/…},
     * {@code c:raw_materials/…}…) y les pone un precio con una tabla de materiales conocidos; los que no conoce valen
     * {@code unknownValue} (más si son raros).
     */
    public static final class ModMaterialsConfig {
        /** Los mercaderes compran (y venden lingotes y gemas de) minerales de otros mods. */
        public boolean enabled = true;
        /** Precio de un lingote o gema por material ({@code platinum}, {@code uranium}…), por encima de la tabla del mod. */
        public Map<String, Double> values = new LinkedHashMap<>();
        /** Ids de objeto ({@code oritech:platinum_ingot}) o materiales ({@code uranium}) que los mercaderes no tratan. */
        public List<String> exclude = new ArrayList<>();
        /** Lo que vale un lingote o gema de un material que no está en la tabla (doble si es poco común, ×4 raro, ×8 épico). */
        public double unknownValue = 2.0;
        /** El minero de la aldea vende también, cada día, algún lingote o gema de otro mod. */
        public boolean minerStall = true;

        ModMaterialsConfig validate() {
            if (values == null) {
                values = new LinkedHashMap<>();
            }
            values.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !(e.getValue() > 0) || e.getValue() > 100_000);
            if (exclude == null) {
                exclude = new ArrayList<>();
            }
            exclude.removeIf(e -> e == null || e.isBlank());
            if (!(unknownValue >= 0) || unknownValue > 1_000) {
                unknownValue = 2.0;
            }
            return this;
        }
    }

    /** Un lote del mercader extranjero: unidades y su precio justo en Carins. */
    public static final class ForeignLot {
        public int count;
        public long price;

        public ForeignLot() {
        }

        public ForeignLot(int count, long price) {
            this.count = count;
            this.price = price;
        }
    }

    /**
     * Mercader extranjero (app Compañía). Cobra un {@code penaltyPercent} % más de lo justo y paga un {@code sellPenaltyPercent} %
     * menos, hasta que la aldea tiene su mercado y un comerciante.
     */
    public static final class ForeignConfig {
        public boolean enabled = true;
        /** Lo que cobra de más, en %, cuando le compras. */
        public int penaltyPercent = 10;
        /** Lo que paga de menos, en %, cuando le vendes (0: paga el precio justo). */
        public int sellPenaltyPercent = 0;
        /** Carins como mucho que paga al dúo cada día de juego. */
        public long dailySellCap = 2500;
        /** La desventaja desaparece con el mercado de la aldea construido y un comerciante trabajando. */
        public boolean villageMerchantRemovesPenalty = true;
        /** Lotes por id de objeto: unidades y precio justo del lote. */
        public Map<String, ForeignLot> lots = new LinkedHashMap<>(defaultLots());

        static Map<String, ForeignLot> defaultLots() {
            Map<String, ForeignLot> lots = new LinkedHashMap<>();
            put(lots, "coal", 16, 16);
            put(lots, "raw_copper", 16, 10);
            put(lots, "copper_ingot", 16, 14);
            put(lots, "raw_iron", 8, 18);
            put(lots, "iron_ingot", 8, 24);
            put(lots, "raw_gold", 8, 24);
            put(lots, "gold_ingot", 8, 28);
            put(lots, "redstone", 16, 14);
            put(lots, "lapis_lazuli", 16, 14);
            put(lots, "diamond", 1, 45);
            put(lots, "emerald", 4, 26);
            put(lots, "quartz", 16, 18);
            put(lots, "amethyst_shard", 16, 14);
            put(lots, "glowstone_dust", 16, 18);
            put(lots, "obsidian", 8, 26);
            put(lots, "ancient_debris", 1, 180);
            put(lots, "netherite_scrap", 1, 220);
            put(lots, "ender_pearl", 4, 34);
            put(lots, "blaze_rod", 2, 30);
            put(lots, "slime_ball", 8, 18);
            put(lots, "gunpowder", 8, 18);
            put(lots, "string", 16, 12);
            put(lots, "leather", 8, 14);
            put(lots, "feather", 16, 10);
            put(lots, "bone", 16, 10);
            put(lots, "oak_log", 32, 14);
            put(lots, "spruce_log", 32, 14);
            put(lots, "birch_log", 32, 14);
            return lots;
        }

        private static void put(Map<String, ForeignLot> lots, String item, int count, long price) {
            lots.put("minecraft:" + item, new ForeignLot(count, price));
        }

        ForeignConfig validate() {
            penaltyPercent = clamp(penaltyPercent, 0, 90);
            sellPenaltyPercent = clamp(sellPenaltyPercent, 0, 90);
            dailySellCap = Math.max(0, Math.min(10_000_000, dailySellCap));
            if (lots == null) {
                lots = new LinkedHashMap<>(defaultLots());
            }
            lots.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || e.getValue().count <= 0
                    || e.getValue().count > 64 * 36 || e.getValue().price <= 0 || e.getValue().price > 10_000_000);
            return this;
        }
    }

    /** Taller del CariPhone: Infusor de encantamientos y Desencantador. */
    public static final class WorkshopConfig {
        /** Activa el Taller (app y clic derecho con el CariPhone en la mesa o el afilador). */
        public boolean enabled = true;
        /** Bloques de distancia a la mesa de encantamientos o al afilador para usarlos desde el móvil. */
        public int range = 8;
        /** Multiplicador de los niveles de experiencia que cuesta todo. */
        public double costMultiplier = 1.0;
        /** El Infusor gasta lapislázuli (uno por nivel del encantamiento). */
        public boolean lapis = true;
        /** Activa el Desencantador junto al afilador. */
        public boolean disenchant = true;
        /**
         * Categoría del Desafío Dúo que hace falta para usar el Infusor ({@code overworld}, {@code nether} o {@code end}).
         * Si las categorías están desactivadas, no se exige.
         */
        public String infuserTier = "overworld";
        /** Nivel del Desafío Dúo que hace falta para usar el Infusor (1 = ninguno). Si el desafío está desactivado, no se exige. */
        public int infuserLevel = 1;
        /**
         * Encantamientos especiales que también salen en el Infusor aunque la mesa no los dé (los de tesoro). De serie solo
         * Reparación ({@code minecraft:mending}); se pueden añadir otros, como {@code minecraft:frost_walker}. Las maldiciones
         * nunca salen. Vacío: el Infusor solo da los de la mesa. Ver docs/WORKSHOP.md.
         */
        public List<String> specialEnchantments = new ArrayList<>(List.of("minecraft:mending"));
        /** Lo que multiplica la experiencia y el lapislázuli de un encantamiento especial (Reparación: 18 niveles y 4 lapislázuli). */
        public double specialCostMultiplier = 4.0;
        /** Estanterías que tiene que tener la mesa para infundir un encantamiento especial (15 = la mesa a nivel 30). */
        public int specialShelves = 15;
        /**
         * Encantamientos por encima del máximo con el yunque: dos iguales del mismo nivel (desde el máximo normal) suben uno.
         * Nunca salen del Infusor. Ver docs/WORKSHOP.md.
         */
        public boolean overMaxEnchantments = true;
        /** Niveles de experiencia para pasar del máximo normal al siguiente (p. ej. Fortuna III → IV). */
        public int overMaxBaseCost = 30;
        /** Niveles más por cada nivel después (Fortuna IV → V cuesta 35, V → VI 40…). */
        public int overMaxCostStep = 5;
        /**
         * Tope por encantamiento (id → nivel). Los que no salen usan el de por defecto según su máximo normal: II → IV,
         * III → VII, IV → VIII y V → X. Poner el máximo normal lo deja como en Minecraft. Atracción se queda en V (con más,
         * los peces no pican) y Carga rápida en IV (con V la ballesta no carga).
         */
        public Map<String, Integer> overMaxLevels = defaultOverMaxLevels();

        private static Map<String, Integer> defaultOverMaxLevels() {
            Map<String, Integer> levels = new LinkedHashMap<>();
            levels.put("minecraft:lure", 5);
            levels.put("minecraft:quick_charge", 4);
            return levels;
        }

        WorkshopConfig validate() {
            overMaxBaseCost = clamp(overMaxBaseCost, 1, 1000);
            overMaxCostStep = clamp(overMaxCostStep, 0, 1000);
            if (overMaxLevels == null) {
                overMaxLevels = new LinkedHashMap<>();
            }
            overMaxLevels.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
            range = clamp(range, 2, 16);
            infuserTier = com.chicoestudioso.caricraft.core.enchanting.InfuserGate.tierOf(infuserTier).id();
            infuserLevel = clamp(infuserLevel, 1, 100);
            costMultiplier = Math.max(0.1, Math.min(5.0, costMultiplier));
            return this;
        }
    }

    public static final class TrashConfig {
        /** Activa la papelera (hueco en el inventario y teclas). */
        public boolean enabled = true;
        /** Moneda con la que se paga la basura: {@code carins}, {@code cobbledollars} o {@code none} (no se paga). */
        public String currency = "carins";
        /** CobbleDollars por cada Carin de precio cuando la moneda es {@code cobbledollars}. */
        public long cobbleDollarsPerCarin = 100;
        /**
         * Precio en Carins de 64 unidades de cada objeto (id de objeto). Lo que no esté aquí se tira sin pagar nada.
         * Con rendimiento decreciente: ver {@code fullPriceUnits}.
         */
        public Map<String, Double> pricePerStack = defaultPrices();
        /** Unidades de cada objeto que se pagan a precio completo en cada periodo. */
        public long fullPriceUnits = 1024;
        /** Hasta aquí se pagan a mitad de precio. */
        public long halfPriceUnits = 4096;
        /** Hasta aquí se pagan al 20 %. A partir de aquí ya no se paga nada por ese objeto hasta el siguiente periodo. */
        public long lowPriceUnits = 8192;
        /** Carins que puede sacar un dúo de la papelera por periodo (0 = sin tope). */
        public long maxCarinsPerPeriod = 150;
        /**
         * El periodo se reinicia con cada noche de desafío. Si el Desafío Dúo está desactivado, cada tantos días.
         */
        public int resetDays = 2;
        /** Objetos que nunca se pueden tirar. */
        public List<String> protectedItems = new ArrayList<>(List.of("caricraft:cariphone", "caricraft:challenge_trophy"));

        public static Map<String, Double> defaultPrices() {
            Map<String, Double> prices = new LinkedHashMap<>();
            for (String id : List.of("cobblestone", "cobbled_deepslate", "netherrack", "dirt", "coarse_dirt", "andesite", "diorite",
                    "granite", "tuff", "blackstone", "basalt", "smooth_basalt", "deepslate", "stone", "wheat_seeds", "beetroot_seeds",
                    "pumpkin_seeds", "melon_seeds", "stick", "kelp", "dead_bush", "seagrass")) {
                prices.put("minecraft:" + id, 0.5);
            }
            for (String id : List.of("gravel", "sand", "red_sand", "calcite", "soul_sand", "soul_soil", "dripstone_block",
                    "pointed_dripstone", "mud", "clay_ball", "snowball", "cactus", "sugar_cane", "bamboo")) {
                prices.put("minecraft:" + id, 0.75);
            }
            for (String id : List.of("end_stone", "mossy_cobblestone", "flint", "feather", "arrow", "poisonous_potato", "rotten_flesh",
                    "bone", "string", "spider_eye", "ink_sac", "lily_pad", "vine", "moss_block", "cobweb")) {
                prices.put("minecraft:" + id, 1.0);
            }
            return prices;
        }

        TrashConfig validate() {
            if (currency == null || !List.of("carins", "cobbledollars", "none").contains(currency.toLowerCase(java.util.Locale.ROOT))) {
                currency = "carins";
            }
            currency = currency.toLowerCase(java.util.Locale.ROOT);
            cobbleDollarsPerCarin = Math.max(1, Math.min(100_000, cobbleDollarsPerCarin));
            if (pricePerStack == null) {
                pricePerStack = defaultPrices();
            }
            pricePerStack.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !(e.getValue() >= 0)
                    || e.getValue() > 10_000);
            fullPriceUnits = Math.max(0, Math.min(10_000_000, fullPriceUnits));
            halfPriceUnits = Math.max(fullPriceUnits, Math.min(10_000_000, halfPriceUnits));
            lowPriceUnits = Math.max(halfPriceUnits, Math.min(10_000_000, lowPriceUnits));
            maxCarinsPerPeriod = Math.max(0, Math.min(1_000_000, maxCarinsPerPeriod));
            resetDays = clamp(resetDays, 1, 30);
            if (protectedItems == null) {
                protectedItems = new ArrayList<>();
            }
            return this;
        }
    }

    public static final class EliteConfig {
        /** Activa la Tienda Élite. */
        public boolean enabled = true;
        /** Multiplicador de todos los precios de la tienda. */
        public double priceMultiplier = 1.0;
        /**
         * Los artículos del Infierno y del Fin solo se pueden comprar cuando el dúo ha llegado a esa categoría del
         * Desafío Dúo (ver {@code challenge.tiers}). Falso = todo a la venta desde el principio.
         */
        public boolean tierGating = false;
        /** La Tienda Élite viene de serie (sin comprarla ni tener las demás apps). */
        public boolean unlockedFromStart = true;
        /** Cambio de monedas dentro de la tienda. */
        public ExchangeConfig exchange = new ExchangeConfig();
    }

    /** Cambio de Carins por esmeraldas y CobbleDollars (y al revés) en la Tienda Élite. */
    public static final class ExchangeConfig {
        public boolean enabled = true;
        /** Carins que cuesta una esmeralda. */
        public long emeraldBuy = 15;
        /** Carins que da una esmeralda. */
        public long emeraldSell = 8;
        /** CobbleDollars de cada paquete de cambio. */
        public long cobbleDollarsPack = 1000;
        /** Carins que cuesta un paquete de CobbleDollars. */
        public long cobbleDollarsBuy = 12;
        /** Carins que da un paquete de CobbleDollars. */
        public long cobbleDollarsSell = 8;
        /** Carins que el dúo puede sacar al día cambiando esmeraldas o CobbleDollars (0 = sin tope). */
        public long dailyCarinsCap = 600;
    }

    /** Libro de misiones para FTB Quests + Cobblemon Quests (mods opcionales). */
    public QuestsConfig quests = new QuestsConfig();

    public static final class QuestsConfig {
        /** Instala el libro en config/ftbquests/quests al arrancar si no hay ninguno (o si es una versión anterior sin tocar). */
        public boolean autoInstall = true;
        /** Copia el progreso del dúo a estadísticas caricraft:* que leen las tareas del libro. */
        public boolean statsMirror = true;
        /** Multiplicador de los Carins que dan las misiones del libro. */
        public double rewardMultiplier = 1.0;
        /** Cada cuántos minutos se avisa de las misiones completadas sin recoger (0 = nunca). */
        public int reminderMinutes = 10;
    }

    /** Banco de experiencia: guardar y sacar experiencia sin perderla, compartida por el dúo. */
    public static final class XpBankConfig {
        public boolean enabled = true;
        /** Puntos de experiencia como mucho en el banco de un dúo (por defecto, unos 2.000 millones). */
        public long maxPoints = 2_000_000_000L;

        XpBankConfig validate() {
            maxPoints = Math.max(0, Math.min(1_000_000_000_000L, maxPoints));
            return this;
        }
    }

    public static final class GravesConfig {
        /** Si el servidor pone lápidas (con {@code false} los objetos caen como siempre). */
        public boolean enabled = true;
        /** Si el compañero de dúo también puede abrir la lápida (y llevarse los objetos a su inventario). */
        public boolean duoAccess = true;
        /** Bloques alrededor del sitio de la muerte en los que se busca un hueco para la lápida. */
        public int searchRadius = 6;

        GravesConfig validate() {
            searchRadius = Math.max(1, Math.min(16, searchRadius));
            return this;
        }
    }

    public static final class BallBagConfig {
        /**
         * Si las Poké Balls que se recogen del suelo (también las que fallan al lanzarlas) entran solas en la mochila de
         * Poké Balls que lleve el jugador. Con {@code false}, van al inventario como siempre.
         */
        public boolean autoPickup = true;
    }

    public static final class ElevatorConfig {
        /** Si los ascensores funcionan (con {@code false} son bloques normales). */
        public boolean enabled = true;
        /** Bloques como mucho entre dos ascensores (2-256). */
        public int range = 32;

        ElevatorConfig validate() {
            range = com.chicoestudioso.caricraft.core.elevator.ElevatorRules.clampRange(range);
            return this;
        }
    }

    public static final class RefillConfig {
        /**
         * Si el servidor rellena la mano (con {@code false} no lo hace a nadie). Cada jugador puede apagarlo para sí en los
         * Ajustes del CariPhone.
         */
        public boolean enabled = true;
    }

    public static final class HudConfig {
        /** Si el servidor ofrece el HUD (con {@code false} no sale a nadie). */
        public boolean enabled = true;
        /** Distancia máxima (en bloques) a la que el servidor cuenta la energía de un bloque. */
        public int maxDistance = 12;
        /** Ticks mínimos entre dos consultas de un mismo jugador. */
        public int minProbeTicks = 2;

        HudConfig validate() {
            maxDistance = Math.max(2, Math.min(64, maxDistance));
            minProbeTicks = Math.max(1, Math.min(40, minProbeTicks));
            return this;
        }
    }

    public static final class SavingsConfig {
        public boolean enabled = true;
        /** Lo que crece cada día (0.02 = un 2 % del saldo que hubo todo el día). */
        public double dailyRate = 0.02;
        /** Tope de intereses por día, en Carins. */
        public long dailyCap = 40;
        /** Lo más que cabe en la hucha. */
        public long maxBalance = 100_000;

        SavingsConfig validate() {
            if (!(dailyRate >= 0) || dailyRate > 0.5) {
                dailyRate = 0.02;
            }
            dailyCap = Math.max(0, Math.min(1_000_000, dailyCap));
            maxBalance = Math.max(0, Math.min(1_000_000_000L, maxBalance));
            return this;
        }
    }

    public static final class CleanerConfig {
        /** Activa la limpieza periódica. */
        public boolean enabled = true;
        /** Cada cuántos minutos se limpia (10, 15, 20…). */
        public int intervalMinutes = 15;
        /** Avisar antes (60, 30, 10 y los últimos 5 segundos). */
        public boolean warnings = true;
        /** También orbes de experiencia sueltos. */
        public boolean xpOrbs = true;
        /** También flechas clavadas o perdidas (no tridentes). */
        public boolean arrows = true;
        /** Minutos en los que no se toca lo que hay cerca de donde ha muerto un jugador (Lenient Death los guarda 15). */
        public int protectDeathMinutes = 15;
        /** Radio (bloques) de esa protección. */
        public int protectDeathRadius = 10;
        /** No se tocan los objetos tirados hace menos de estos segundos. */
        public int protectNewSeconds = 20;
        /** No se tocan los objetos con nombre puesto en un yunque (o por un mod). */
        public boolean protectNamed = true;
        /** Objetos que nunca se borran (ids o {@code #etiquetas}). */
        public List<String> protectedItems = new ArrayList<>(List.of(
                "caricraft:cariphone", "caricraft:challenge_trophy", "minecraft:nether_star", "minecraft:elytra",
                "minecraft:totem_of_undying", "minecraft:dragon_egg", "minecraft:beacon", "minecraft:heavy_core",
                "minecraft:netherite_ingot", "minecraft:netherite_block", "cobblemon:master_ball", "#minecraft:shulker_boxes",
                "#c:shulker_boxes"));

        CleanerConfig validate() {
            intervalMinutes = clamp(intervalMinutes, 1, 240);
            protectDeathMinutes = clamp(protectDeathMinutes, 0, 120);
            protectDeathRadius = clamp(protectDeathRadius, 1, 64);
            protectNewSeconds = clamp(protectNewSeconds, 0, 600);
            if (protectedItems == null) {
                protectedItems = new ArrayList<>();
            }
            return this;
        }
    }

    public static final class RoutineConfig {
        /** Racha diaria: cada día en que el dúo reclama una misión. */
        public boolean streak = true;
        public double streakRewardMultiplier = 1.0;
        /** Eventos semanales con ventaja y meta del dúo. */
        public boolean weeklyEvents = true;
        public double weeklyRewardMultiplier = 1.0;
        /** Multiplicador de la ventaja del evento (Carins de misiones, experiencia del desafío, caza del día). */
        public double weeklyBonus = 1.5;
        /** Vitrina de medallas. */
        public boolean medals = true;
        public double medalRewardMultiplier = 1.0;

        RoutineConfig validate() {
            streakRewardMultiplier = multiplier(streakRewardMultiplier);
            weeklyRewardMultiplier = multiplier(weeklyRewardMultiplier);
            medalRewardMultiplier = multiplier(medalRewardMultiplier);
            if (!(weeklyBonus >= 1) || weeklyBonus > 5) {
                weeklyBonus = 1.5;
            }
            return this;
        }

        private static double multiplier(double value) {
            return value >= 0 && value <= 100 ? value : 1.0;
        }
    }

    /** Ajustes del CariPhone personal. */
    /** Copias de seguridad del guardado de Caricraft. */
    public static final class BackupConfig {
        public boolean enabled = true;
        /** Minutos entre copias (también se hace una al cerrar el servidor). */
        public int intervalMinutes = 30;
        /** Copias que se conservan; las más antiguas se borran. */
        public int keep = 24;

        void validate() {
            intervalMinutes = clamp(intervalMinutes, 5, 24 * 60);
            keep = clamp(keep, 1, 500);
        }
    }

    public static final class PhoneConfig {
        /**
         * Cada jugador tiene un único CariPhone ligado a él: no se puede tirar ni guardar en contenedores, no se
         * pierde al morir y, si falta, el servidor da otro y el anterior deja de valer.
         */
        public boolean personal = true;
        /** Segundos sin CariPhone antes de dar uno nuevo (cubre el rato en que está fuera del inventario). */
        public int replaceAfterSeconds = 3;

        void validate() {
            replaceAfterSeconds = clamp(replaceAfterSeconds, 1, 300);
        }
    }

    /** Consejos periódicos en el chat (cada jugador puede desactivarlos en Ajustes del CariPhone). */
    public static final class TipsConfig {
        public boolean enabled = true;
        /** Minutos entre consejos. */
        public int intervalMinutes = 15;
        /** Minutos desde que entra el jugador hasta el primer consejo. */
        public int firstDelayMinutes = 4;

        void validate() {
            intervalMinutes = clamp(intervalMinutes, 1, 24 * 60);
            firstDelayMinutes = clamp(firstDelayMinutes, 0, 24 * 60);
        }
    }

    /** Ajustes de CariLens. */
    public static final class LensConfig {
        /** Fotos que caben en el álbum sin ampliaciones; 0 = sin límite (y entonces no se venden ampliaciones). */
        public int basePhotos = 0;
        /** Fotos extra por cada ampliación de álbum. */
        public int photosPerExpansion = 12;
        /** Tamaño máximo de una foto (bytes). */
        public int maxPhotoBytes = 160 * 1024;
        /** Segundos mínimos entre fotos de un jugador. */
        public int uploadCooldownSeconds = 10;

        LensConfig validate() {
            basePhotos = clamp(basePhotos, 0, 10_000);
            photosPerExpansion = clamp(photosPerExpansion, 0, 200);
            maxPhotoBytes = clamp(maxPhotoBytes, 16 * 1024, 512 * 1024);
            uploadCooldownSeconds = clamp(uploadCooldownSeconds, 0, 3600);
            return this;
        }
    }

    /** Ajustes de CariCamp. */
    public static final class CampConfig {
        /** Carins por viajar al campamento. */
        public long campTravelCost = 30;
        /** Carins por viajar junto al compañero. */
        public long partnerTravelCost = 50;
        /** Espera entre viajes de un mismo jugador. */
        public int cooldownSeconds = 300;
        /** Bloquea los viajes durante la noche de desafío. */
        public boolean blockDuringChallenge = true;
        /** Distancia máxima a la hoguera para fijar el campamento. */
        public int campfireRadius = 3;
        /** Segundos que dura una petición de viaje al compañero sin responder. */
        public int requestSeconds = 60;
        /** Cuenta atrás (sin moverse) antes de viajar. */
        public int warmupSeconds = 3;
        /** GPS de biomas en la brújula de CariCamp. Ver docs/CARICAMP.md. */
        public boolean biomeGps = true;
        /** Bloques a la redonda que busca el GPS (como mucho 6.400, lo mismo que /locate biome). */
        public int biomeGpsRadius = 4000;
        /** Segundos entre búsquedas de un mismo jugador. */
        public int biomeGpsCooldownSeconds = 10;
        /** Carins por búsqueda que encuentra el bioma (0 = gratis; si no lo encuentra, no cobra). */
        public long biomeGpsCost = 0;

        CampConfig validate() {
            campTravelCost = Math.max(0, Math.min(100_000, campTravelCost));
            partnerTravelCost = Math.max(0, Math.min(100_000, partnerTravelCost));
            cooldownSeconds = clamp(cooldownSeconds, 0, 86_400);
            campfireRadius = clamp(campfireRadius, 1, 8);
            requestSeconds = clamp(requestSeconds, 10, 600);
            warmupSeconds = clamp(warmupSeconds, 0, 30);
            biomeGpsRadius = clamp(biomeGpsRadius, 256, 6400);
            biomeGpsCooldownSeconds = clamp(biomeGpsCooldownSeconds, 0, 3600);
            biomeGpsCost = Math.max(0, Math.min(100_000, biomeGpsCost));
            return this;
        }
    }

    /** Parte Cobbleverse del Mercado. Necesita Cobblemon; la tienda y la venta, también CobbleDollars. */
    /** Paneles destacados de CobbleCari (gacha). */
    public static final class BannerConfig {
        public boolean enabled = true;
        /** CobbleDollars por una tirada y por diez. */
        public long singlePrice = 20_000;
        public long tenPrice = 180_000;
        /** Tiradas por jugador y día. */
        public int dailyPulls = 20;
    }

    /** Mini Liga de CobbleCari (necesita rctapi y Cobblemon). */
    public static final class LeagueConfig {
        public boolean enabled = true;
        /** Series de RCT de las cuatro regiones de COBBLEVERSE (completarlas abre la liga de Campeones). */
        public java.util.List<String> championSeries = new java.util.ArrayList<>(java.util.List.of("kanto", "johto", "hoenn", "bdsp"));
        /** Campeón de cada una de esas regiones (vencerlo también cuenta), en el mismo orden. */
        public java.util.List<String> championTrainers = new java.util.ArrayList<>(java.util.List.of("kanto_champion_blue",
                "johto_champion_lance", "hoenn_champion_rocco", "sinnoh_champion_camilla"));
        /** Multiplica la bolsa que paga cada combate de la liga, gane o pierda (aparte del premio de la primera victoria). */
        public double battlePurseMultiplier = 1.0;
        /** Zona de entrenamiento: combates sin clasificación contra todos los entrenadores de tu categoría. */
        public boolean training = true;
        /** Combates de entrenamiento que pagan por jugador y día (después se puede seguir entrenando, sin cobrar). */
        public int trainingPaidPerDay = 25;
        /** Multiplica lo que paga la zona de entrenamiento. */
        public double trainingRewardMultiplier = 1.0;

        LeagueConfig validate() {
            if (!(battlePurseMultiplier >= 0) || battlePurseMultiplier > 100) {
                battlePurseMultiplier = 1.0;
            }
            if (!(trainingRewardMultiplier >= 0) || trainingRewardMultiplier > 100) {
                trainingRewardMultiplier = 1.0;
            }
            trainingPaidPerDay = clamp(trainingPaidPerDay, 0, 500);
            return this;
        }
    }

    public static final class CobbleverseConfig {
        /** Activa la parte Cobbleverse (y los objetos de Cobblemon en el Mercado de Carins). Desactivado por defecto. */
        public boolean enabled = false;
        /** Paneles destacados (gacha) en el CobbleCentro. */
        public BannerConfig banners = new BannerConfig();
        /** Mini Liga semanal contra entrenadores (con rctapi). */
        public LeagueConfig league = new LeagueConfig();
        /** Regalo misterioso diario para cada jugador. */
        public boolean mysteryGift = true;
        /** Tienda en CobbleDollars (Pokémon especiales y objetos raros). */
        public boolean shop = true;
        /**
         * Avisar en la consola y a los operadores al entrar si CobbleDollars arranca con su banco de serie (solo compra
         * esmeraldas) en vez del del COBBLEVERSE: con él no se pueden vender las monedas reliquia a los mercaderes.
         */
        public boolean bankWarning = true;
        /** Vender Pokémon del equipo o del PC por CobbleDollars. */
        public boolean sellPokemon = true;
        /** Ventas de Pokémon por jugador y día sin la mejora «Más ventas». */
        public int maxSalesPerDay = 10;
        /** Ventas al día con cada nivel de la mejora «Más ventas» del CobbleCentro (nivel 1, 2 y 3). */
        public int[] salesPerDayUpgrades = {15, 20, 30};
        /**
         * Lo que se paga por un Pokémon común de nivel 100, con 6 IV perfectos y 510 EV. Nivel, IV y EV cuentan un tercio
         * cada uno; la rareza, el variocolor y los legendarios multiplican encima.
         */
        public long sellMaxPrice = 5_000;
        /** Los EV solo cuentan para el precio si suman más que esto (los de ir subiendo de nivel no cuentan). */
        public int sellEvMinTotal = 200;
        /** Multiplica lo que se paga por cada Pokémon. */
        public double sellPriceMultiplier = 1.0;
        /** Permite vender legendarios, singulares y ultraentes (por defecto no, para evitar sustos). */
        public boolean sellLegendaries = false;
        /** Regalos misteriosos por jugador y día (se reinician a las 00:00 de {@code timeZone}). */
        public int giftsPerDay = 2;
        /** Intercambio prodigioso: un Pokémon del equipo por otro al azar (de otro jugador o generado). */
        public boolean wonderTrade = true;
        /**
         * Si el intercambio prodigioso puede dar Pokémon que han enviado otros jugadores. Con {@code false} siempre llega uno de la
         * pool grande de especies (nunca el de otro entrenador del servidor) y lo que envías no se queda esperando.
         */
        public boolean wonderFromPlayers = false;
        /** Intercambios prodigiosos por jugador y día. */
        public int wonderTradesPerDay = 1;
        /** Probabilidad de que el Pokémon generado (si no hay ninguno de otro jugador) sea variocolor. */
        public double wonderShinyChance = 0.02;
        /** Pokémon de otros jugadores que esperan en el intercambio prodigioso (los más antiguos se van). */
        public int wonderPoolSize = 100;
        /**
         * Probabilidad de recibir el Pokémon que dejó otro jugador (si hay alguno y {@code wonderFromPlayers} está activo). Si no,
         * sale uno de la pool grande de especies de todos los tipos. En un servidor de dos conviene que sea baja.
         */
        public double wonderPlayerChance = 0.25;
        /** Cajas de premios en el CobbleCentro (contenido en {@code caricraft_cobbleverse.json}). */
        public boolean crates = true;
        /** Tragaperras en el CobbleCentro. */
        public boolean slots = true;
        /** Mejoras de Pokémon (IV, nivel, variocolor) por CobbleDollars. */
        public boolean upgrades = true;
        /** Fusiones de objetos (p. ej. Ultra Balls → Master Ball con probabilidad). */
        public boolean fusions = true;
        /** Aviso al dúo con brújula cuando aparece un Pokémon variocolor cerca de uno de los dos. */
        public boolean shinyAlerts = true;
        /** Minutos que dura el aviso de variocolor (si nadie lo captura antes). */
        public int shinyAlertMinutes = 5;
        /** Centro Pokémon de bolsillo: curar el equipo desde el móvil pagando y con espera. */
        public boolean pocketHeal = true;
        /** Precio en CobbleDollars de curar el equipo desde el móvil. */
        public long pocketHealPrice = 1500;
        /** Minutos de espera entre curas desde el móvil. */
        public int pocketHealCooldownMinutes = 15;
        /** Caza del día: tres objetivos de captura con premio y bonus de dúo. */
        public boolean dailyHunt = true;
        /** Capturas que tiene que aportar cada uno del dúo para el bonus de dúo de la caza. */
        public int huntDuoMinEach = 3;
        /** Cazas completas (en dúo) en la semana para el premio semanal. */
        public int huntWeeklyClears = 4;
        /** Multiplica los premios de la caza del día. */
        public double huntRewardMultiplier = 1.0;
        /** Expediciones: mandar un Pokémon unos días de Minecraft a buscar dinero y objetos. */
        public boolean expeditions = true;
        /** Expediciones que puede empezar cada jugador al día. */
        public int expeditionsPerDay = 3;
        /** Multiplica el dinero (CobbleDollars y Carins) de las expediciones. */
        public double expeditionRewardMultiplier = 1.0;
        /**
         * Días de Minecraft que dura cada nivel de expedición (Paseo, Excursión, Travesía y Gran expedición). Un día son
         * 24.000 ticks (20 minutos si nadie duerme; dormir también cuenta).
         */
        public List<Integer> expeditionDays = new ArrayList<>(List.of(1, 2, 4, 7));
        /** Pokédex del dúo: variocolores, capturas raras y metas compartidas. */
        public boolean duoDex = true;
        /** Entrenador personal: Carins a cambio de entrenar los EV de un Pokémon o subirle un nivel (sin pasar del level cap de RCT). */
        public boolean trainer = true;
        /** Entrenamiento de EV en el entrenador personal. */
        public boolean trainerEvs = true;
        /** Carins por sesión de EV. */
        public long trainerEvPrice = 20;
        /** EV que suma cada sesión en la estadística elegida (sin pasar de 252 por estadística ni de 510 en total). */
        public int trainerEvPerSession = 12;
        /** Sesiones de EV por jugador y día. */
        public int trainerEvSessionsPerDay = 12;
        /** Precio por nivel: {@code trainerBasePrice + nivel actual} Carins. */
        public long trainerBasePrice = 10;
        /** Niveles que puede subir cada jugador al día con el entrenador. */
        public int trainerLevelsPerDay = 5;
        /**
         * Opcional y desactivado: apariciones según el level cap de los entrenadores (RCT). Si se activa, los salvajes
         * no salen por encima del cap del jugador cercano con el cap más bajo. Por defecto los niveles quedan como en
         * Cobbleverse (Cobblemon los acerca al Pokémon de más nivel del equipo). Sin RCT instalado no hace nada.
         */
        public boolean levelCapSpawns = false;
        /** Niveles por encima del cap que se corrigen bajando al cap; si se pasa más, esa aparición se cancela. */
        public int levelCapMargin = 5;
        /** Level cap a partir del cual pueden aparecer legendarios, singulares y ultraentes salvajes. */
        public int legendaryMinLevelCap = 60;

        CobbleverseConfig validate() {
            league = league == null ? new LeagueConfig() : league.validate();
            maxSalesPerDay = clamp(maxSalesPerDay, 0, 100);
            if (salesPerDayUpgrades == null || salesPerDayUpgrades.length != 3) {
                salesPerDayUpgrades = new int[]{15, 20, 30};
            }
            int previous = maxSalesPerDay;
            for (int i = 0; i < salesPerDayUpgrades.length; i++) {
                salesPerDayUpgrades[i] = clamp(salesPerDayUpgrades[i], previous, 100);
                previous = salesPerDayUpgrades[i];
            }
            sellMaxPrice = Math.max(0, Math.min(10_000_000, sellMaxPrice));
            sellEvMinTotal = clamp(sellEvMinTotal, 0, 510);
            wonderTradesPerDay = clamp(wonderTradesPerDay, 0, 50);
            giftsPerDay = clamp(giftsPerDay, 0, 20);
            shinyAlertMinutes = clamp(shinyAlertMinutes, 1, 60);
            levelCapMargin = clamp(levelCapMargin, 0, 100);
            trainerBasePrice = Math.max(0, Math.min(100_000, trainerBasePrice));
            trainerLevelsPerDay = clamp(trainerLevelsPerDay, 0, 100);
            trainerEvPrice = Math.max(0, Math.min(100_000, trainerEvPrice));
            trainerEvPerSession = clamp(trainerEvPerSession, 1, 252);
            trainerEvSessionsPerDay = clamp(trainerEvSessionsPerDay, 0, 200);
            legendaryMinLevelCap = clamp(legendaryMinLevelCap, 1, 100);
            pocketHealPrice = Math.max(0, Math.min(10_000_000, pocketHealPrice));
            pocketHealCooldownMinutes = clamp(pocketHealCooldownMinutes, 0, 24 * 60);
            huntDuoMinEach = clamp(huntDuoMinEach, 0, 100);
            huntWeeklyClears = clamp(huntWeeklyClears, 1, 7);
            if (!(huntRewardMultiplier >= 0) || huntRewardMultiplier > 100) {
                huntRewardMultiplier = 1.0;
            }
            expeditionsPerDay = clamp(expeditionsPerDay, 0, 24);
            List<Integer> defaultDays = List.of(1, 2, 4, 7);
            List<Integer> days = new ArrayList<>();
            for (int i = 0; i < defaultDays.size(); i++) {
                Integer value = expeditionDays != null && i < expeditionDays.size() ? expeditionDays.get(i) : null;
                days.add(value == null ? defaultDays.get(i) : clamp(value, 1, 60));
            }
            expeditionDays = days;
            if (!(expeditionRewardMultiplier >= 0) || expeditionRewardMultiplier > 100) {
                expeditionRewardMultiplier = 1.0;
            }
            wonderPoolSize = clamp(wonderPoolSize, 1, 1000);
            if (!(wonderPlayerChance >= 0) || wonderPlayerChance > 1) {
                wonderPlayerChance = 0.25;
            }
            if (!(wonderShinyChance >= 0) || wonderShinyChance > 1) {
                wonderShinyChance = 0.02;
            }
            if (!(sellPriceMultiplier >= 0) || sellPriceMultiplier > 100) {
                sellPriceMultiplier = 1.0;
            }
            return this;
        }
    }

    /** Ajustes del Mercado. */
    public static final class MarketConfig {
        /** Activa el Mercado. */
        public boolean enabled = true;
        /** Incluye objetos de Cobblemon/COBBLEVERSE (Poké Balls, caramelos, piedras…). Desactivado por defecto. */
        public boolean includeCobblemonItems = false;
        /** Ofertas que salen cada día. */
        public int offersPerDay = 8;

        MarketConfig validate() {
            offersPerDay = clamp(offersPerDay, 1, 30);
            return this;
        }
    }

    /** Ajustes del Desafío Dúo. */
    /**
     * Cómo se refuerzan los mobs en una categoría alta del desafío. La vida crece de forma exponencial:
     * {@code healthBase × healthGrowth^nivel} (con tope {@code maxHealthFactor}).
     */
    public static final class TierConfig {
        public double healthBase;
        public double healthGrowth;
        /** Multiplica el aumento de daño normal ({@code 1 + 5 % por nivel}, solo sobre el daño propio del mob). */
        public double damage;
        /** Niveles extra para el equipo y para los efectos de poción. */
        public int gearBonus;
        public int effectBonus;
        /** Un nivel de Absorción cada tantos niveles (0 = sin Absorción). */
        public int absorptionEvery;
        /** Probabilidad extra de élites y de hordas. */
        public double eliteBonus;
        public double hordeBonus;
        /** Multiplica los Carins de cada mob, escuadrón y cofre. */
        public double rewardMultiplier;
        /** Multiplica la vida de los jefes. */
        public double bossHealth;
        public double maxHealthFactor;
        /**
         * Parte del golpe de un jugador que pueden quitar, como mucho, la armadura, la Protección y la Resistencia del mob
         * juntas (0,4: cada golpe hace al menos el 60 %; 1 = sin tope, como en Minecraft).
         */
        public double maxReduction;

        public TierConfig() {
            this(1.2, 1.03, 1.1, 2, 2, 12, 0.05, 0.10, 1.5, 1.6, 4, 0.4);
        }

        private TierConfig(double healthBase, double healthGrowth, double damage, int gearBonus, int effectBonus,
                           int absorptionEvery, double eliteBonus, double hordeBonus, double rewardMultiplier, double bossHealth,
                           double maxHealthFactor) {
            this(healthBase, healthGrowth, damage, gearBonus, effectBonus, absorptionEvery, eliteBonus, hordeBonus, rewardMultiplier,
                    bossHealth, maxHealthFactor, 1);
        }

        private TierConfig(double healthBase, double healthGrowth, double damage, int gearBonus, int effectBonus,
                           int absorptionEvery, double eliteBonus, double hordeBonus, double rewardMultiplier, double bossHealth,
                           double maxHealthFactor, double maxReduction) {
            this.maxReduction = maxReduction;
            this.healthBase = healthBase;
            this.healthGrowth = healthGrowth;
            this.damage = damage;
            this.gearBonus = gearBonus;
            this.effectBonus = effectBonus;
            this.absorptionEvery = absorptionEvery;
            this.eliteBonus = eliteBonus;
            this.hordeBonus = hordeBonus;
            this.rewardMultiplier = rewardMultiplier;
            this.bossHealth = bossHealth;
            this.maxHealthFactor = maxHealthFactor;
        }

        public static TierConfig nether() {
            return new TierConfig();
        }

        public static TierConfig end() {
            return new TierConfig(1.4, 1.035, 1.2, 4, 4, 8, 0.08, 0.15, 2.0, 2.0, 5, 0.5);
        }

        /** Valores por defecto de la configuración v6 (antes del tope de reducción y de bajar la vida). */
        static TierConfig v6Nether() {
            return new TierConfig(1.3, 1.045, 1.1, 2, 2, 12, 0.05, 0.10, 1.5, 1.6, 6);
        }

        static TierConfig v6End() {
            return new TierConfig(1.6, 1.05, 1.2, 4, 4, 8, 0.08, 0.15, 2.0, 2.0, 8);
        }

        /** Valores por defecto de antes del reajuste de las noches (configuración v5 y anteriores). */
        static TierConfig oldNether() {
            return new TierConfig(1.6, 1.07, 1.15, 3, 4, 10, 0.05, 0.10, 1.5, 1.6, 20);
        }

        static TierConfig oldEnd() {
            return new TierConfig(2.4, 1.09, 1.3, 6, 8, 6, 0.10, 0.20, 2.0, 2.5, 20);
        }

        /** Si sigue con todos los valores por defecto de {@code old} (sin contar {@code maxReduction}, nuevo en la v7). */
        boolean same(TierConfig old) {
            return healthBase == old.healthBase && healthGrowth == old.healthGrowth && damage == old.damage && gearBonus == old.gearBonus
                    && effectBonus == old.effectBonus && absorptionEvery == old.absorptionEvery && eliteBonus == old.eliteBonus
                    && hordeBonus == old.hordeBonus && rewardMultiplier == old.rewardMultiplier && bossHealth == old.bossHealth
                    && maxHealthFactor == old.maxHealthFactor;
        }

        private static double valid(double value, double min, double max, double fallback) {
            return Double.isFinite(value) && value >= min && value <= max ? value : fallback;
        }

        TierConfig validate(TierConfig defaults) {
            healthBase = valid(healthBase, 1, 20, defaults.healthBase);
            healthGrowth = valid(healthGrowth, 1, 1.5, defaults.healthGrowth);
            damage = valid(damage, 1, 5, defaults.damage);
            gearBonus = clamp(gearBonus, 0, 30);
            effectBonus = clamp(effectBonus, 0, 30);
            absorptionEvery = clamp(absorptionEvery, 0, 100);
            eliteBonus = valid(eliteBonus, 0, 0.5, defaults.eliteBonus);
            hordeBonus = valid(hordeBonus, 0, 0.5, defaults.hordeBonus);
            rewardMultiplier = valid(rewardMultiplier, 0, 10, defaults.rewardMultiplier);
            bossHealth = valid(bossHealth, 1, 10, defaults.bossHealth);
            maxHealthFactor = valid(maxHealthFactor, 1, 50, defaults.maxHealthFactor);
            maxReduction = valid(maxReduction, 0, 1, defaults.maxReduction);
            return this;
        }
    }

    /** Pokémon que luchan en las noches de desafío (ver docs/CHALLENGE.md). */
    public static final class PokemonFightConfig {
        /** Activado: los Pokémon sacados atacan a los mobs del desafío cercanos y estos les quitan PS. */
        public boolean enabled = true;
        /** Pokémon que luchan como mucho por jugador. */
        public int maxPerPlayer = 2;
        /** Bloques alrededor del entrenador en los que buscan mobs. */
        public int range = 12;
        /** Multiplicador general del daño de los Pokémon (0,4: ayudan, pero el protagonista es el jugador). */
        public double damageMultiplier = 0.4;
        /** Parte del refuerzo de vida de los mobs que acompaña al daño del Pokémon (0,5 = 50 %). */
        public double scaleShare = 0.5;
        /** Un golpe de Pokémon quita como mucho esta parte de la vida máxima del mob (0,2: al menos 5 golpes por mob). */
        public double maxHitShare = 0.2;
        /** Lo mismo contra los jefes (0,04: al menos 25 golpes). */
        public double bossHitShare = 0.04;
        /** Daño contra los jefes del desafío (0,5 = la mitad). */
        public double bossFactor = 0.5;
        /** Multiplicador del daño que reciben los Pokémon de los mobs. */
        public double takenMultiplier = 1.0;
        /** Parte de la armadura de los mobs que ignoran sus ataques. */
        public double armorPierce = 0.25;
        /** Experiencia que gana el Pokémon por cada mob que derrota (más el nivel del mob). */
        public int xpPerKill = 4;

        PokemonFightConfig validate() {
            maxPerPlayer = clamp(maxPerPlayer, 0, 6);
            range = clamp(range, 4, 32);
            damageMultiplier = range(damageMultiplier, 0, 20, 0.4);
            scaleShare = range(scaleShare, 0, 2, 0.5);
            maxHitShare = range(maxHitShare, 0.01, 1, 0.2);
            bossHitShare = range(bossHitShare, 0.005, 1, 0.04);
            bossFactor = range(bossFactor, 0, 5, 0.5);
            takenMultiplier = range(takenMultiplier, 0, 20, 1.0);
            armorPierce = range(armorPierce, 0, 1, 0.25);
            xpPerKill = clamp(xpPerKill, 0, 1000);
            return this;
        }

        private static double range(double value, double min, double max, double fallback) {
            return value >= min && value <= max ? value : fallback;
        }

        public com.chicoestudioso.caricraft.core.challenge.PokemonCombat.Settings settings() {
            return new com.chicoestudioso.caricraft.core.challenge.PokemonCombat.Settings(damageMultiplier, scaleShare, bossFactor, takenMultiplier,
                    maxHitShare, bossHitShare);
        }
    }

    public static final class ChallengeConfig {
        /** Activa el Desafío Dúo. Si es falso, la app y sus misiones desaparecen. */
        public boolean enabled = true;
        /** Pokémon que luchan contra los mobs del desafío (con Cobblemon). */
        public PokemonFightConfig pokemon = new PokemonFightConfig();
        /** Cada cuántas noches hay un desafío obligatorio. */
        public int intervalNights = 3;
        /** Noches superadas para ganar un pase de saltar noche (0 = sin pases). */
        public int skipEveryNights = 3;
        /** Pases que se pueden guardar como mucho. */
        public int maxSkipPasses = 2;
        /** Lo que cuesta además usar un pase: base + por nivel del desafío. */
        public long skipBaseCost = 50;
        public long skipCostPerLevel = 10;
        /** Mobs vanilla que aparecen solo durante el desafío (deben quitarse de la lista de MobsBeGone). */
        public List<String> mobs = new ArrayList<>(List.of(
                "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:skeleton", "minecraft:stray",
                "minecraft:spider", "minecraft:cave_spider", "minecraft:witch", "minecraft:slime", "minecraft:enderman"));
        /** Carins base por mob derrotado (se suma el nivel de desafío - 1). */
        public long killReward = 2;
        /** Carins por sobrevivir una noche de desafío completa. */
        public long nightReward = 50;
        /** Nivel máximo de desafío (equipamiento y fuerza de los mobs). */
        public int maxLevel = 30;
        /** Solo para grupos de versiones anteriores: su nivel inicial era 1 + noches superadas / este valor. */
        public int nightsPerLevel = 1;
        /** Experiencia para pasar del nivel 1 al 2; cada nivel siguiente pide {@code xpGrowth} más. */
        public long xpPerLevel = 150;
        /** Cuánto crece la experiencia necesaria por nivel (0.10 = un 10 % más cada nivel). */
        public double xpGrowth = 0.10;
        /** Experiencia por mob del desafío derrotado (más nivel/5; triple si es élite). */
        public long xpPerKill = 3;
        /** Experiencia por escuadrón derrotado. */
        public long xpPerSquad = 25;
        /** Experiencia por noche de desafío superada. */
        public long xpPerNight = 60;
        /** Experiencia por cofre del desafío conquistado. */
        public long xpPerChest = 40;
        /**
         * Cofres del desafío por el mundo (de día y de noche): aparecen cerca del dúo, lejos de estructuras y
         * construcciones, y se abren tras una emboscada de mobs o venciendo a un Pokémon guardián.
         */
        public boolean worldChests = true;
        /** Cada cuántos minutos se intenta sacar un cofre del desafío para cada grupo conectado. */
        public int chestIntervalMinutes = 20;
        /** Probabilidad de que salga en cada intento. */
        public double chestChance = 0.75;
        /** Minutos que espera un cofre sin conquistar antes de desvanecerse. */
        public int chestLifetimeMinutes = 30;
        /** Con Cobblemon: probabilidad de que lo guarde un Pokémon salvaje fuerte en vez de una emboscada. */
        public double chestGuardianChance = 0.4;
        /** Carins por conquistar un cofre, más 5 por nivel. */
        public long chestReward = 30;
        /** Tres oleadas por noche: la segunda y la tercera suman +1 y +2 niveles. */
        public boolean waves = true;
        /** Mobs élite (con nombre, brillan, +3 niveles de equipo y triple recompensa). */
        public boolean elites = true;
        /** Barra de jefe con lo que queda de noche (y aviso poco antes de que empiece). */
        public boolean bossBar = true;
        /** Hordas: a más nivel, más probable que un mob aparezca acompañado. */
        public boolean hordes = true;
        /** Impide dormir durante la noche de desafío. */
        public boolean blockSleep = true;
        /** Fuera del desafío, impide que aparezcan los mobs de la lista (el mundo queda como sin ellos). */
        public boolean gateMobsOutsideChallenge = true;
        /** Radio (bloques) alrededor de un jugador en desafío donde se permiten los mobs. */
        public int radius = 128;
        /** Escuadrones que protegen un cofre de botín (bloqueado hasta derrotarlos). */
        public boolean squads = true;
        /** Escuadrones como mucho por noche (1, y uno más cada 8 niveles). */
        public int maxSquadsPerNight = 3;
        /** Carins por derrotar un escuadrón, más 5 por nivel. */
        public long squadReward = 40;
        /** Jefes del desafío: uno cada {@code bossEvery} niveles, en la siguiente noche de desafío, con trofeo. */
        public boolean bosses = true;
        public int bossEvery = 5;
        /** Carins por derrotar un jefe, más 20 por nivel. */
        public long bossReward = 150;
        /** Experiencia por derrotar un jefe. */
        public long xpPerBoss = 150;
        /** Categorías: el desafío sube para siempre al entrar el dúo en el Nether y en el End. */
        public boolean tiers = true;
        /** Días de gracia al empezar, en la superficie: los mobs no pasan de nivel 2, 3 y 4. 0 = sin gracia. */
        public int graceDays = 10;
        /** En la superficie (sin haber entrado en el Nether), los mobs no pasan de esta fuerza aunque el nivel siga. */
        public int overworldCap = 15;
        /** En la superficie, vida extra de los mobs por nivel (0,04 = +4 %: ×1,6 al tope de 15). */
        public double overworldHealthPerLevel = 0.04;
        /**
         * En la superficie, daño extra por nivel sobre el daño propio del mob (0,04 = +4 %: un zombi pega 4,8 en vez de 3 al
         * tope). No multiplica el arma ni los efectos.
         */
        public double overworldDamagePerLevel = 0.04;
        /** En la superficie, el equipo de los mobs es como mucho de hierro encantado (sin diamante ni netherita). */
        public boolean overworldIronCap = true;
        /**
         * En la superficie, parte del golpe de un jugador que pueden quitar, como mucho, la armadura y la Protección del mob
         * (0,4: cada golpe hace al menos el 60 %; 1 = sin tope). En el Infierno y el Fin va en su categoría.
         */
        public double overworldMaxReduction = 0.4;
        /** Tras cada noche de desafío se pide al dúo que la valore y la dificultad se ajusta (ver docs/CHALLENGE.md). */
        public boolean nightRatings = true;
        /** Categoría Infierno. */
        public TierConfig nether = TierConfig.nether();
        /** Categoría Fin. */
        public TierConfig end = TierConfig.end();

        /** v6: las categorías y los Pokémon que seguían con el valor por defecto antiguo pasan al nuevo. */
        void migrateNightsV6() {
            if (nether != null && nether.same(TierConfig.oldNether())) {
                nether = TierConfig.nether();
            }
            if (end != null && end.same(TierConfig.oldEnd())) {
                end = TierConfig.end();
            }
            if (pokemon != null) {
                PokemonFightConfig fresh = new PokemonFightConfig();
                if (pokemon.damageMultiplier == 1.0) {
                    pokemon.damageMultiplier = fresh.damageMultiplier;
                }
                if (pokemon.scaleShare == 0.7) {
                    pokemon.scaleShare = fresh.scaleShare;
                }
                if (pokemon.armorPierce == 0.5) {
                    pokemon.armorPierce = fresh.armorPierce;
                }
            }
        }

        /**
         * v7: tope a lo que la armadura, la Protección y la Resistencia quitan del golpe de un jugador (campo nuevo: se pone el
         * de cada categoría) y menos vida en el Infierno y el Fin si seguían con los valores por defecto de la v6.
         */
        void migrateNightsV7() {
            if (nether != null) {
                nether.maxReduction = TierConfig.nether().maxReduction;
                if (nether.same(TierConfig.v6Nether())) {
                    nether = TierConfig.nether();
                }
            }
            if (end != null) {
                end.maxReduction = TierConfig.end().maxReduction;
                if (end.same(TierConfig.v6End())) {
                    end = TierConfig.end();
                }
            }
        }

        ChallengeConfig validate() {
            if (pokemon == null) {
                pokemon = new PokemonFightConfig();
            }
            pokemon.validate();
            intervalNights = clamp(intervalNights, 1, 30);
            killReward = Math.max(0, Math.min(1000, killReward));
            nightReward = Math.max(0, Math.min(100_000, nightReward));
            maxLevel = clamp(maxLevel, 1, 100);
            nightsPerLevel = clamp(nightsPerLevel, 1, 50);
            xpPerLevel = Math.max(1, Math.min(1_000_000, xpPerLevel));
            if (!(xpGrowth >= 0) || xpGrowth > 10) {
                xpGrowth = 0.10;
            }
            xpPerKill = Math.max(0, Math.min(100_000, xpPerKill));
            xpPerSquad = Math.max(0, Math.min(100_000, xpPerSquad));
            xpPerNight = Math.max(0, Math.min(100_000, xpPerNight));
            xpPerChest = Math.max(0, Math.min(100_000, xpPerChest));
            chestIntervalMinutes = clamp(chestIntervalMinutes, 1, 24 * 60);
            chestLifetimeMinutes = clamp(chestLifetimeMinutes, 2, 24 * 60);
            if (!(chestChance >= 0) || chestChance > 1) {
                chestChance = 0.75;
            }
            if (!(chestGuardianChance >= 0) || chestGuardianChance > 1) {
                chestGuardianChance = 0.4;
            }
            chestReward = Math.max(0, Math.min(100_000, chestReward));
            radius = clamp(radius, 32, 256);
            maxSquadsPerNight = clamp(maxSquadsPerNight, 0, 6);
            bossEvery = clamp(bossEvery, 1, 50);
            bossReward = Math.max(0, Math.min(100_000, bossReward));
            xpPerBoss = Math.max(0, Math.min(100_000, xpPerBoss));
            squadReward = Math.max(0, Math.min(100_000, squadReward));
            graceDays = clamp(graceDays, 0, 100);
            overworldCap = clamp(overworldCap, 1, 100);
            overworldHealthPerLevel = Double.isFinite(overworldHealthPerLevel) ? Math.max(0, Math.min(1, overworldHealthPerLevel)) : 0.04;
            overworldDamagePerLevel = Double.isFinite(overworldDamagePerLevel) ? Math.max(0, Math.min(1, overworldDamagePerLevel)) : 0.04;
            overworldMaxReduction = Double.isFinite(overworldMaxReduction) ? Math.max(0, Math.min(1, overworldMaxReduction)) : 0.4;
            nether = (nether == null ? TierConfig.nether() : nether).validate(TierConfig.nether());
            end = (end == null ? TierConfig.end() : end).validate(TierConfig.end());
            if (mobs == null) {
                mobs = new ArrayList<>();
            }
            mobs.removeIf(id -> id == null || id.isBlank());
            return this;
        }
    }

    /** Guarda la configuración actual (lo usan los comandos que cambian ajustes en caliente). */
    public void save(Path configDir) {
        Path file = configDir.resolve(FILE_NAME);
        try {
            Files.createDirectories(configDir);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("No se pudo escribir {}.", file, e);
        }
    }

    public static CaricraftConfig loadOrCreate(Path configDir) {
        Path file = configDir.resolve(FILE_NAME);
        CaricraftConfig config = new CaricraftConfig();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                com.google.gson.JsonObject json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                CaricraftConfig loaded = GSON.fromJson(json, CaricraftConfig.class);
                if (loaded != null) {
                    if (!json.has("configVersion")) {
                        loaded.configVersion = 0;
                    }
                    config = loaded.migrated();
                }
            } catch (IOException | JsonParseException | IllegalStateException e) {
                LOGGER.error("No se pudo leer {}; se usan valores por defecto.", file, e);
                return config.validated();
            }
        }
        config = config.validated();
        try {
            Files.createDirectories(configDir);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("No se pudo escribir {}.", file, e);
        }
        return config;
    }

    /**
     * Actualiza archivos antiguos: solo cambia valores que siguen en el antiguo valor por defecto, para respetar
     * lo que el administrador haya ajustado a mano.
     */
    CaricraftConfig migrated() {
        if (configVersion < 2 && challenge != null) {
            // v2: el desafío escala sin techo bajo (antes máx. 5 y un nivel cada 2 noches).
            if (challenge.maxLevel == 5) {
                challenge.maxLevel = 30;
            }
            if (challenge.nightsPerLevel == 2) {
                challenge.nightsPerLevel = 1;
            }
            LOGGER.info("Configuración de Caricraft Mod migrada a la versión {}.", CURRENT_VERSION);
        }
        if (configVersion < 3 && market != null && market.includeCobblemonItems) {
            // v3: la opción de Cobbleverse pasa a su propio bloque y activa también la tienda en CobbleDollars.
            if (cobbleverse == null) {
                cobbleverse = new CobbleverseConfig();
            }
            cobbleverse.enabled = true;
        }
        if (configVersion < 4) {
            // v4: Tienda Élite de serie y sin bloqueos por categoría, e Infusor abierto desde el principio. Solo cambia lo que
            // seguía con el valor por defecto antiguo.
            if (elite != null && elite.tierGating) {
                elite.tierGating = false;
            }
            if (workshop != null && "nether".equals(workshop.infuserTier) && workshop.infuserLevel == 10) {
                workshop.infuserTier = "overworld";
                workshop.infuserLevel = 1;
            }
            LOGGER.info("Configuración de Caricraft Mod migrada a la versión 4 (Élite e Infusor abiertos desde el principio).");
        }
        if (configVersion < 5 && caritech != null) {
            // v5 (Caritech 6): generadores mucho más fuertes. Solo cambia lo que seguía con el valor por defecto antiguo.
            caritech.migrateCaritech6();
            LOGGER.info("Configuración de Caricraft Mod migrada a la versión 5 (Caritech 6: generadores más fuertes).");
        }
        if (configVersion < 6 && challenge != null) {
            // v6: noches de desafío mucho más suaves y Pokémon que ayudan sin quitarle el protagonismo al jugador. Solo cambia
            // lo que seguía con el valor por defecto antiguo.
            challenge.migrateNightsV6();
            LOGGER.info("Configuración de Caricraft Mod migrada a la versión 6 (noches de desafío más suaves).");
        }
        if (configVersion < 7 && challenge != null) {
            // v7: los mobs del Infierno y el Fin se pueden matar. Tope a lo que quitan su armadura, Protección y Resistencia del
            // golpe del jugador y menos vida. Solo cambia lo que seguía con el valor por defecto de la v6.
            challenge.migrateNightsV7();
            LOGGER.info("Configuración de Caricraft Mod migrada a la versión 7 (mobs del Infierno y del Fin matables).");
        }
        configVersion = CURRENT_VERSION;
        return this;
    }

    /** Corrige valores fuera de rango y devuelve la misma instancia. */
    public CaricraftConfig validated() {
        startingBalance = Math.max(0, startingBalance);
        maxPartySize = clamp(maxPartySize, 1, 2);
        inviteExpirySeconds = clamp(inviteExpirySeconds, 30, 3600);
        maxPendingInvites = clamp(maxPendingInvites, 1, 10);
        unlinkCooldownHours = clamp(unlinkCooldownHours, 0, 24 * 30);
        ledgerSize = clamp(ledgerSize, 10, 1000);
        chronicleMaxEntries = clamp(chronicleMaxEntries, 20, 5000);
        biomeDiscoveryReward = Math.max(0, biomeDiscoveryReward);
        if (!(missionRewardMultiplier >= 0) || missionRewardMultiplier > 100) {
            missionRewardMultiplier = 1.0;
        }
        actionsPerSecond = clamp(actionsPerSecond, 1, 100);
        progressSampleTicks = clamp(progressSampleTicks, 10, 200);
        if (prices == null) {
            prices = new LinkedHashMap<>();
        }
        prices.replaceAll((id, price) -> price == null ? 0L : Math.max(0L, price));
        if (disabledItems == null) {
            disabledItems = new ArrayList<>();
        }
        if (phone == null) {
            phone = new PhoneConfig();
        }
        phone.validate();
        if (tips == null) {
            tips = new TipsConfig();
        }
        tips.validate();
        if (lens == null) {
            lens = new LensConfig();
        }
        lens.validate();
        if (trash == null) {
            trash = new TrashConfig();
        }
        trash.validate();
        if (xpBank == null) {
            xpBank = new XpBankConfig();
        }
        xpBank.validate();
        if (hud == null) {
            hud = new HudConfig();
        }
        hud.validate();
        if (refill == null) {
            refill = new RefillConfig();
        }
        if (ballBag == null) {
            ballBag = new BallBagConfig();
        }
        if (elevator == null) {
            elevator = new ElevatorConfig();
        }
        elevator.validate();
        if (graves == null) {
            graves = new GravesConfig();
        }
        graves.validate();
        if (workshop == null) {
            workshop = new WorkshopConfig();
        }
        workshop.validate();
        if (company == null) {
            company = new CompanyConfig();
        }
        company.validate();
        if (caritech == null) {
            caritech = new CaritechConfig();
        }
        caritech.validate();
        if (ranch == null) {
            ranch = new RanchConfig();
        }
        ranch.validate();
        if (club == null) {
            club = new ClubConfig();
        }
        club.validate();
        if (backups == null) {
            backups = new BackupConfig();
        }
        backups.validate();
        if (camp == null) {
            camp = new CampConfig();
        }
        camp.validate();
        if (market == null) {
            market = new MarketConfig();
        }
        market.validate();
        if (cobbleverse == null) {
            cobbleverse = new CobbleverseConfig();
        }
        cobbleverse.validate();
        if (challenge == null) {
            challenge = new ChallengeConfig();
        }
        challenge.validate();
        if (routine == null) {
            routine = new RoutineConfig();
        }
        routine.validate();
        if (cleaner == null) {
            cleaner = new CleanerConfig();
        }
        cleaner.validate();
        if (savings == null) {
            savings = new SavingsConfig();
        }
        savings.validate();
        if (quests == null) {
            quests = new QuestsConfig();
        }
        if (elite == null) {
            elite = new EliteConfig();
        }
        elite.priceMultiplier = Double.isFinite(elite.priceMultiplier)
                ? Math.max(0.1, Math.min(10, elite.priceMultiplier)) : 1.0;
        if (elite.exchange == null) {
            elite.exchange = new ExchangeConfig();
        }
        ExchangeConfig x = elite.exchange;
        x.emeraldBuy = Math.max(1, x.emeraldBuy);
        x.emeraldSell = Math.max(0, Math.min(x.emeraldBuy, x.emeraldSell));
        x.cobbleDollarsPack = Math.max(1, x.cobbleDollarsPack);
        x.cobbleDollarsBuy = Math.max(1, x.cobbleDollarsBuy);
        x.cobbleDollarsSell = Math.max(0, Math.min(x.cobbleDollarsBuy, x.cobbleDollarsSell));
        x.dailyCarinsCap = Math.max(0, x.dailyCarinsCap);
        quests.reminderMinutes = clamp(quests.reminderMinutes, 0, 240);
        quests.rewardMultiplier = Double.isFinite(quests.rewardMultiplier)
                ? Math.max(0, Math.min(10, quests.rewardMultiplier)) : 1.0;
        return this;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Recolector del rancho (CobbleCari): un bloque con 54 huecos que se vincula a los ranchos de Cobblemon de alrededor,
     * guarda lo que sueltan (PastureLoot) y, al volver, mete lo que habrían soltado mientras sus chunks estaban descargados.
     */
    public static final class RanchConfig {
        /** Con {@code false} el bloque existe pero no vincula, no aspira ni calcula nada. */
        public boolean enabled = true;
        /** Bloques alrededor del Recolector en los que se vinculan solos los ranchos. */
        public int linkRadius = 8;
        /** Bloques a los que llega un vínculo hecho a mano con la llave inglesa de Caritech. */
        public int wrenchRange = 16;
        /** Ranchos que caben en un Recolector. */
        public int maxPastures = 4;
        /** Horas de juego que se acumulan como mucho mientras no estáis (solo cuenta con el servidor encendido). */
        public double maxHours = 24;
        /** Segundos que un rancho tiene que estar parado para que cuente como ausencia. */
        public int minAwaySeconds = 10;
        /** Ajuste del botín calculado en ausencia (1.0 = el mismo ritmo que PastureLoot con el chunk cargado). */
        public double awayMultiplier = 1.0;
        /** Aspira cada segundo lo que sueltan los Pokémon en la zona de sus ranchos (con el chunk cargado). */
        public boolean vacuum = true;
        /** El generador de rancho de Caritech también recupera al volver la energía que le tocaba (hasta llenarse). */
        public boolean generatorCatchUp = true;

        RanchConfig validate() {
            linkRadius = clamp(linkRadius, 1, 32);
            wrenchRange = clamp(wrenchRange, linkRadius, 64);
            maxPastures = clamp(maxPastures, 1, 16);
            maxHours = Double.isFinite(maxHours) ? Math.max(0, Math.min(24 * 30, maxHours)) : 24;
            minAwaySeconds = clamp(minAwaySeconds, 2, 3600);
            awayMultiplier = Double.isFinite(awayMultiplier) ? Math.max(0, Math.min(10, awayMultiplier)) : 1.0;
            return this;
        }
    }

    /** Casino de la aldea: club de entrenadores Pokémon con combates simulados y apuestas en Carins. */
    public static final class ClubConfig {
        public boolean enabled = true;
        /** Nivel de la aldea que hace falta para construir el casino (1 a 4; el 3 pide 6 vecinos y 6 camas). */
        public int minTownLevel = 3;
        /** E por tick que gasta el terminal del club; sin esa energía, el casino cierra. */
        public long terminalEnergy = 32;
        /** Vecinos que caben en el club. */
        public int maxTrainers = 6;
        /** Combates de la cartelera de cada día. */
        public int matchesPerDay = 5;
        /** Apuesta mínima y máxima (la máxima sube con cada ampliación del casino). */
        public long minBet = 10;
        public long maxBet = 500;
        public long maxBetPerSize = 250;
        /** Parte que se queda la casa en las cuotas (0,05 = 5 %). */
        public double houseEdge = 0.05;
        /** Nivel con el que empieza un entrenador y el máximo. */
        public int startLevel = 10;
        public int maxLevel = 100;
        /** Entrenar: Carins fijos más Carins por nivel, niveles que sube y veces al día. */
        public long trainBaseCost = 100;
        public long trainCostPerLevel = 8;
        public int trainLevels = 2;
        /** Probabilidad de que un entrenador suba un nivel al ganar un combate. */
        public double winLevelChance = 0.5;

        ClubConfig validate() {
            minTownLevel = clamp(minTownLevel, 1, 4);
            terminalEnergy = Math.max(0, Math.min(100_000, terminalEnergy));
            maxTrainers = clamp(maxTrainers, 1, 12);
            matchesPerDay = clamp(matchesPerDay, 1, 12);
            minBet = Math.max(1, Math.min(1_000_000, minBet));
            maxBet = Math.max(minBet, Math.min(10_000_000, maxBet));
            maxBetPerSize = Math.max(0, Math.min(10_000_000, maxBetPerSize));
            if (!(houseEdge >= 0 && houseEdge <= 0.5)) {
                houseEdge = 0.05;
            }
            startLevel = clamp(startLevel, 1, 100);
            maxLevel = clamp(maxLevel, startLevel, 100);
            trainBaseCost = Math.max(0, Math.min(1_000_000, trainBaseCost));
            trainCostPerLevel = Math.max(0, Math.min(100_000, trainCostPerLevel));
            trainLevels = clamp(trainLevels, 1, 10);
            if (!(winLevelChance >= 0 && winLevelChance <= 1)) {
                winLevelChance = 0.5;
            }
            return this;
        }
    }
}
