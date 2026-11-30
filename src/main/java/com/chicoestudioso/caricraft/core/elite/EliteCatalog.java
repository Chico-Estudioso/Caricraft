package com.chicoestudioso.caricraft.core.elite;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Catálogo fijo de la Tienda Élite. Se lee de {@code caricraft/default_elite.json} (o de
 * {@code config/caricraft_elite.json}) y se descartan los artículos con objetos o encantamientos que no
 * existan en el servidor, para no vender nada roto.
 */
public final class EliteCatalog {
    private static final Gson GSON = new Gson();
    public static final List<String> CATEGORIES = List.of(EliteOffer.EQUIPMENT, EliteOffer.BOOKS, EliteOffer.RESOURCES, EliteOffer.SPECIAL);

    private record FileFormat(List<RawOffer> offers) {
    }

    private record RawOffer(String id, String category, String item, int count, long price, int weeklyStock,
                            Map<String, Integer> enchantments, String tier, String potion) {
    }

    private final List<EliteOffer> offers;
    private final List<String> rejected;

    private EliteCatalog(List<EliteOffer> offers, List<String> rejected) {
        this.offers = Collections.unmodifiableList(offers);
        this.rejected = Collections.unmodifiableList(rejected);
    }

    public static EliteCatalog empty() {
        return new EliteCatalog(List.of(), List.of());
    }

    public static EliteCatalog fromJson(Reader reader, Predicate<String> itemExists, Predicate<String> enchantmentExists) {
        return fromJson(reader, itemExists, enchantmentExists, potion -> true);
    }

    public static EliteCatalog fromJson(Reader reader, Predicate<String> itemExists, Predicate<String> enchantmentExists,
                                        Predicate<String> potionExists) {
        FileFormat file;
        try {
            file = GSON.fromJson(reader, FileFormat.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Tienda Élite: JSON no válido", e);
        }
        if (file == null || file.offers() == null) {
            throw new IllegalArgumentException("Tienda Élite: falta la lista «offers»");
        }
        List<EliteOffer> offers = new ArrayList<>();
        for (RawOffer raw : file.offers()) {
            if (raw == null) {
                continue;
            }
            offers.add(new EliteOffer(raw.id(), raw.category(), raw.item(), raw.count(), raw.price(), raw.weeklyStock(),
                    raw.enchantments() == null ? Map.of() : new LinkedHashMap<>(raw.enchantments()), raw.tier(), raw.potion()));
        }
        return of(offers, itemExists, enchantmentExists, potionExists);
    }

    public static EliteCatalog of(List<EliteOffer> offers, Predicate<String> itemExists, Predicate<String> enchantmentExists) {
        return of(offers, itemExists, enchantmentExists, potion -> true);
    }

    public static EliteCatalog of(List<EliteOffer> offers, Predicate<String> itemExists, Predicate<String> enchantmentExists,
                                  Predicate<String> potionExists) {
        List<EliteOffer> valid = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (EliteOffer offer : offers) {
            String problem = null;
            if (offer.id() == null || !offer.id().matches("[a-z0-9_]{1,40}")) {
                problem = "id no válido";
            } else if (!ids.add(offer.id())) {
                problem = "id repetido";
            } else if (!CATEGORIES.contains(offer.category())) {
                problem = "categoría desconocida " + offer.category();
            } else if (offer.item() == null || !itemExists.test(offer.item())) {
                problem = "objeto desconocido " + offer.item();
            } else if (offer.tierIndex() < 0) {
                problem = "nivel desconocido " + offer.tier();
            } else if (offer.potion() != null && !potionExists.test(offer.potion())) {
                problem = "poción desconocida " + offer.potion();
            } else {
                for (Map.Entry<String, Integer> e : offer.enchantments().entrySet()) {
                    if (!enchantmentExists.test(e.getKey()) || e.getValue() == null || e.getValue() < 1 || e.getValue() > 10) {
                        problem = "encantamiento no válido " + e.getKey();
                        break;
                    }
                }
            }
            if (problem == null) {
                valid.add(offer);
            } else {
                rejected.add((offer.id() == null ? "?" : offer.id()) + ": " + problem);
            }
        }
        return new EliteCatalog(valid, rejected);
    }

    public List<EliteOffer> offers() {
        return offers;
    }

    /** Artículos descartados al cargar (para avisar en el registro del servidor). */
    public List<String> rejected() {
        return rejected;
    }

    public EliteOffer get(String id) {
        return offers.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
    }
}
