package com.chicoestudioso.caricraft.core.elite;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Artículo de la Tienda Élite.
 *
 * @param category     {@code equipo}, {@code libros}, {@code recursos} o {@code especiales}
 * @param item         id del objeto que se entrega
 * @param count        unidades (se reparten en pilas si hace falta)
 * @param price        precio base en Carins (se le aplica {@code elite.priceMultiplier})
 * @param weeklyStock  compras por grupo y semana; 0 = sin límite
 * @param enchantments encantamiento → nivel (en un libro encantado van guardados en el libro)
 */
public record EliteOffer(String id, String category, String item, int count, long price, int weeklyStock,
                         Map<String, Integer> enchantments) {
    public static final String EQUIPMENT = "equipo";
    public static final String BOOKS = "libros";
    public static final String RESOURCES = "recursos";
    public static final String SPECIAL = "especiales";

    public EliteOffer {
        category = category == null || category.isBlank() ? RESOURCES : category;
        count = Math.max(1, count);
        price = Math.max(1, price);
        weeklyStock = Math.max(0, weeklyStock);
        enchantments = enchantments == null ? Map.of() : java.util.Collections.unmodifiableMap(new LinkedHashMap<>(enchantments));
    }

    public boolean limited() {
        return weeklyStock > 0;
    }
}
