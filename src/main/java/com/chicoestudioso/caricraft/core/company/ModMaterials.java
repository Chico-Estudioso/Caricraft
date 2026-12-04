package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Minerales de otros mods (Oritech, y cualquiera que use las etiquetas comunes {@code c:}) con un precio estimado, para que
 * los mercaderes los compren y vendan. Cada objeto llega del servidor con su forma (lingote, mena, polvo…) y su material
 * (platino, uranio…); el valor sale de una tabla de materiales conocidos por lo que vale su forma, y los materiales que no
 * están en la tabla valen {@code unknownValue} según su rareza. Java puro.
 *
 * <p>Las referencias son las del mercader extranjero: un lingote de hierro vale 3 Carins, uno de oro 3,5 y un diamante 45.</p>
 */
public final class ModMaterials {
    /** Forma del objeto y cuánto vale respecto a un lingote (o gema) de su material. */
    public enum Form {
        INGOT(1.0, true),
        GEM(1.0, true),
        RAW(0.75, false),
        ORE(1.0, false),
        NUGGET(1.0 / 9.0, false),
        DUST(0.7, false),
        STORAGE_BLOCK(9.0, false),
        RAW_BLOCK(9.0 * 0.75, false),
        DUST_BLOCK(9.0 * 0.7, false);

        private final double factor;
        private final boolean buyable;

        Form(double factor, boolean buyable) {
            this.factor = factor;
            this.buyable = buyable;
        }

        public double factor() {
            return factor;
        }

        /** Si los mercaderes la venden (no solo la compran): lingotes y gemas. */
        public boolean buyable() {
            return buyable;
        }
    }

    /**
     * Un objeto encontrado en las etiquetas: id, forma, material y rareza (0 común, 1 poco común, 2 rara, 3 épica).
     */
    public record Candidate(String item, Form form, String material, int rarity) {
    }

    /** Forma y material que dice una etiqueta común. */
    public record Shape(Form form, String material) {
    }

    /** Un objeto con su valor por unidad, en Carins (precio justo del mercader extranjero). */
    public record Valued(String item, Form form, String material, double unit) {
    }

    /** Valor de un lingote o gema de cada material, en Carins. */
    private static final Map<String, Double> BASE = base();

    /** Lote del mercader extranjero: que valga unos 30 Carins. */
    private static final double LOT_TARGET = 30;
    /** El puesto del minero vende al doble del precio justo (con el descuento máximo sigue por encima). */
    private static final double STALL_MARKUP = 2.0;
    /** El comerciante y el comprador de la aldea pagan por cada 64 lo que el extranjero por unas 7: 64 / 9. */
    private static final double VILLAGE_RATIO = 1.0 / 9.0;

    private volatile List<Candidate> candidates = List.of();
    /** Lo valorado con la última configuración (se rehace si cambian lo encontrado o la configuración). */
    private volatile Cache cache;

    private record Cache(List<Candidate> source, int settings, List<Valued> list, Map<String, Valued> byItem) {
    }

    // ------------------------------------------------------------------ lo que encuentra el servidor

    /** Cambia lo encontrado en las etiquetas (al arrancar el servidor y al recargar los datapacks). */
    public void replace(List<Candidate> found) {
        candidates = found == null ? List.of() : List.copyOf(found);
    }

    public List<Candidate> candidates() {
        return candidates;
    }

    /**
     * Forma y material de una etiqueta común {@code c:<grupo>/<material>} (se pasa solo la ruta: {@code ingots/platinum}), o
     * vacío si no es de minerales. Los bloques {@code raw_*} son de material en bruto y los {@code *_dust}, de polvo.
     */
    public static Optional<Shape> shape(String tagPath) {
        if (tagPath == null) {
            return Optional.empty();
        }
        int slash = tagPath.indexOf('/');
        if (slash <= 0 || slash == tagPath.length() - 1 || tagPath.indexOf('/', slash + 1) >= 0) {
            return Optional.empty();
        }
        String material = tagPath.substring(slash + 1).toLowerCase(Locale.ROOT);
        return switch (tagPath.substring(0, slash)) {
            case "ingots" -> Optional.of(new Shape(Form.INGOT, material));
            case "gems" -> Optional.of(new Shape(Form.GEM, material));
            case "raw_materials" -> Optional.of(new Shape(Form.RAW, material));
            case "ores" -> Optional.of(new Shape(Form.ORE, material));
            case "nuggets" -> Optional.of(new Shape(Form.NUGGET, material));
            case "dusts" -> Optional.of(new Shape(Form.DUST, material));
            case "storage_blocks" -> {
                if (material.startsWith("raw_") && material.length() > 4) {
                    yield Optional.of(new Shape(Form.RAW_BLOCK, material.substring(4)));
                }
                if (material.endsWith("_dust") && material.length() > 5) {
                    yield Optional.of(new Shape(Form.DUST_BLOCK, material.substring(0, material.length() - 5)));
                }
                yield Optional.of(new Shape(Form.STORAGE_BLOCK, material));
            }
            default -> Optional.empty();
        };
    }

    // ------------------------------------------------------------------ valores

    /** Los objetos con su valor, según la configuración: sin los excluidos ni los que no son minerales. */
    public List<Valued> valued(CaricraftConfig.ModMaterialsConfig config) {
        return cached(config).list();
    }

    /** Ese objeto con su valor, o {@code null} si no es un mineral de otro mod (o están desactivados). */
    public Valued find(String item, CaricraftConfig.ModMaterialsConfig config) {
        return item == null ? null : cached(config).byItem().get(item);
    }

    /**
     * Lo que pagan el comerciante y el comprador de la aldea por cada 64: lo de su tabla y, si no está, lo de un mineral de
     * otro mod. {@code null} si no lo compran.
     */
    public Double villagePer64(String item, CaricraftConfig.CompanyConfig company) {
        Double listed = company.merchantPrices.get(item);
        if (listed != null) {
            return listed;
        }
        Valued v = find(item, company.modMaterials);
        return v == null ? null : villagePer64(v);
    }

    private Cache cached(CaricraftConfig.ModMaterialsConfig config) {
        List<Candidate> source = candidates;
        int settings = config == null ? 0 : Objects.hash(config.enabled, config.unknownValue, config.values, config.exclude);
        Cache c = cache;
        if (c == null || c.source() != source || c.settings() != settings) {
            List<Valued> list = value(source, config);
            Map<String, Valued> byItem = new HashMap<>();
            for (Valued v : list) {
                byItem.put(v.item(), v);
            }
            c = new Cache(source, settings, list, byItem);
            cache = c;
        }
        return c;
    }

    /**
     * Valora los objetos encontrados. Un material de la tabla (o con precio en la configuración) cuenta en todas sus formas;
     * uno desconocido solo si se extrae de la tierra (tiene mena o material en bruto), para que cosas que se fabrican sin
     * minar (serrín, harina, plástico, biomasa…) no se tomen por minerales. Si un objeto sale en dos materiales, vale el menor.
     */
    public static List<Valued> value(List<Candidate> found, CaricraftConfig.ModMaterialsConfig config) {
        if (config == null || !config.enabled || found == null || found.isEmpty()) {
            return List.of();
        }
        Set<String> excluded = new HashSet<>();
        for (String e : config.exclude) {
            if (e != null) {
                excluded.add(e.trim().toLowerCase(Locale.ROOT));
            }
        }
        Set<String> mined = new HashSet<>();
        for (Candidate c : found) {
            if (c.form() == Form.ORE || c.form() == Form.RAW || c.form() == Form.RAW_BLOCK) {
                mined.add(c.material());
            }
        }
        Map<String, Valued> byItem = new LinkedHashMap<>();
        for (Candidate c : found) {
            if (c.item() == null || c.material() == null || c.form() == null || excluded.contains(c.item()) || excluded.contains(c.material())) {
                continue;
            }
            boolean listed = known(c.material()) || config.values.containsKey(c.material());
            if (!listed && !mined.contains(c.material())) {
                continue;
            }
            double unit = materialValue(c.material(), c.rarity(), config) * c.form().factor();
            if (!(unit > 0)) {
                continue;
            }
            Valued v = new Valued(c.item(), c.form(), c.material(), unit);
            byItem.merge(c.item(), v, (a, b) -> a.unit() <= b.unit() ? a : b);
        }
        List<Valued> out = new ArrayList<>(byItem.values());
        out.sort((a, b) -> a.item().compareTo(b.item()));
        return Collections.unmodifiableList(out);
    }

    /** Valor de un lingote o gema del material: el de la configuración, el de la tabla o el de un material desconocido. */
    public static double materialValue(String material, int rarity, CaricraftConfig.ModMaterialsConfig config) {
        Double custom = config.values.get(material);
        if (custom != null && custom > 0) {
            return custom;
        }
        Double known = BASE.get(material);
        if (known != null) {
            return known;
        }
        return config.unknownValue * (1 << Math.max(0, Math.min(3, rarity)));
    }

    public static boolean known(String material) {
        return BASE.containsKey(material);
    }

    // ------------------------------------------------------------------ precios de cada mercader

    /**
     * Lote del mercader extranjero: un número redondo de unidades (1, 2, 4… 64) que valga unos 30 Carins, y su precio justo.
     * Lo que no es lingote ni gema no se le puede comprar, solo vender, y se redondea hacia abajo; los lingotes y las gemas,
     * hacia arriba. Así, comprando una forma y vendiendo otra (lingotes en bloques o en pepitas) nunca se gana.
     */
    public static ForeignMerchant.Lot lot(Valued v) {
        int count = 1;
        while (count < 64 && v.unit() * count * 2 <= LOT_TARGET) {
            count *= 2;
        }
        double exact = v.unit() * count;
        long fair = Math.max(1, v.form().buyable() ? (long) Math.ceil(exact - 1e-9) : (long) Math.floor(exact + 1e-9));
        return new ForeignMerchant.Lot(v.item(), count, fair, v.form().buyable(), true);
    }

    /** Lo que pagan el comerciante y el comprador de la aldea por cada 64 (con un decimal). */
    public static double villagePer64(Valued v) {
        return Math.round(v.unit() * 64 * VILLAGE_RATIO * 10) / 10.0;
    }

    /** Lo que vende el minero en su puesto: un lote al doble de su precio justo. */
    public static CommerceService.Good minerGood(Valued v) {
        ForeignMerchant.Lot lot = lot(v);
        return new CommerceService.Good(v.item(), lot.count(), Math.max(2, Math.round(lot.fair() * STALL_MARKUP)));
    }

    // ------------------------------------------------------------------ tabla

    private static Map<String, Double> base() {
        Map<String, Double> m = new LinkedHashMap<>();
        // Minecraft (por si otro mod trae su polvo, mena o bloque): los del mercader extranjero.
        m.put("coal", 1.0);
        m.put("copper", 0.875);
        m.put("iron", 3.0);
        m.put("gold", 3.5);
        m.put("diamond", 45.0);
        m.put("emerald", 6.5);
        m.put("lapis", 0.875);
        m.put("redstone", 0.875);
        m.put("quartz", 1.125);
        m.put("amethyst", 0.875);
        m.put("glowstone", 1.125);
        m.put("obsidian", 3.25);
        m.put("netherite", 900.0);
        // Metales comunes de otros mods.
        m.put("tin", 1.2);
        m.put("zinc", 1.2);
        m.put("aluminum", 1.4);
        m.put("aluminium", 1.4);
        m.put("lead", 1.6);
        m.put("nickel", 1.8);
        m.put("magnesium", 2.0);
        m.put("osmium", 2.4);
        m.put("lithium", 2.5);
        m.put("silver", 2.8);
        m.put("cobalt", 5.0);
        m.put("chromium", 5.0);
        m.put("thorium", 5.0);
        m.put("uranium", 5.0);
        m.put("platinum", 6.0);
        m.put("palladium", 6.0);
        m.put("titanium", 6.0);
        m.put("tungsten", 6.0);
        m.put("mithril", 8.0);
        m.put("iridium", 12.0);
        m.put("plutonium", 12.0);
        // Aleaciones.
        m.put("bronze", 1.4);
        m.put("brass", 1.4);
        m.put("constantan", 1.6);
        m.put("invar", 2.4);
        m.put("electrum", 3.2);
        m.put("steel", 4.0);
        m.put("signalum", 6.0);
        m.put("lumium", 6.0);
        m.put("enderium", 10.0);
        m.put("refined_glowstone", 6.0);
        m.put("refined_obsidian", 10.0);
        // Oritech.
        m.put("energite", 8.0);
        m.put("biosteel", 8.0);
        m.put("adamant", 10.0);
        m.put("duratium", 12.0);
        m.put("prometheum", 15.0);
        m.put("fluxite", 6.0);
        // Gemas y minerales.
        m.put("salt", 0.3);
        m.put("sulfur", 0.8);
        m.put("saltpeter", 0.8);
        m.put("niter", 0.8);
        m.put("apatite", 1.0);
        m.put("cinnabar", 1.5);
        m.put("black_quartz", 1.5);
        m.put("fluorite", 2.0);
        m.put("certus_quartz", 2.0);
        m.put("fluix", 3.0);
        m.put("amber", 3.0);
        m.put("zircon", 3.0);
        m.put("jade", 4.0);
        m.put("onyx", 4.0);
        m.put("dimensional_shard", 4.0);
        m.put("peridot", 5.0);
        m.put("topaz", 5.0);
        m.put("opal", 5.0);
        m.put("ruby", 6.0);
        m.put("sapphire", 6.0);
        return Collections.unmodifiableMap(m);
    }
}
