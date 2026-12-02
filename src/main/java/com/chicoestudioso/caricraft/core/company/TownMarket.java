package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Comercio de la aldea: lo comprado hoy en los puestos de los vecinos, lo vendido al comprador de mercancías, lo que el
 * alcalde ha sacado hoy de la tesorería y el mercado negro tras un asedio ganado. Lo gestiona {@link CommerceService}.
 */
public final class TownMarket {
    long goodsDay = Long.MIN_VALUE;
    /** «idDelVecino|índice» → unidades compradas hoy. */
    final Map<String, Integer> goodsBought = new HashMap<>();
    long buyerDay = Long.MIN_VALUE;
    long buyerSold;
    /** Visita extra del comprador (comando de administración); no se guarda. */
    public long buyerVisitDay = Long.MIN_VALUE;
    long withdrawDay = Long.MIN_VALUE;
    long withdrawn;
    /** Tiempo de juego hasta el que está abierto el mercado negro (0 = cerrado). */
    long blackUntil;
    boolean blackFlawless;
    final List<BlackOffer> black = new ArrayList<>();
    /** Día de juego y Carins que el mercader extranjero ha pagado ese día (tiene tope diario). */
    long foreignDay = Long.MIN_VALUE;
    long foreignSold;

    /**
     * Rareza del mercado negro.
     *
     * @param kind  totem, book, scrap, orbs, souls o pokemon
     * @param item  objeto (o especie, en el Pokémon)
     * @param extra encantamiento y nivel del libro, o el tipo de alma
     */
    public record BlackOffer(String kind, String item, int count, long price, String extra, boolean sold) {
        public BlackOffer sold(boolean value) {
            return new BlackOffer(kind, item, count, price, extra, value);
        }
    }

    public long goodsDay() {
        return goodsDay;
    }

    public Map<String, Integer> goodsBought() {
        return goodsBought;
    }

    public long buyerDay() {
        return buyerDay;
    }

    public long buyerSold() {
        return buyerSold;
    }

    public long withdrawDay() {
        return withdrawDay;
    }

    public long withdrawn() {
        return withdrawn;
    }

    public long blackUntil() {
        return blackUntil;
    }

    public boolean blackFlawless() {
        return blackFlawless;
    }

    public List<BlackOffer> black() {
        return black;
    }

    public long foreignDay() {
        return foreignDay;
    }

    public long foreignSold() {
        return foreignSold;
    }

    /** Solo para cargar desde disco. */
    public void restoreForeign(long day, long sold) {
        this.foreignDay = day;
        this.foreignSold = Math.max(0, sold);
    }

    /** Solo para cargar desde disco. */
    public void restore(long goodsDay, Map<String, Integer> goodsBought, long buyerDay, long buyerSold, long withdrawDay, long withdrawn,
                        long blackUntil, boolean blackFlawless, List<BlackOffer> black) {
        this.goodsDay = goodsDay;
        this.goodsBought.clear();
        this.goodsBought.putAll(goodsBought);
        this.buyerDay = buyerDay;
        this.buyerSold = buyerSold;
        this.withdrawDay = withdrawDay;
        this.withdrawn = withdrawn;
        this.blackUntil = blackUntil;
        this.blackFlawless = blackFlawless;
        this.black.clear();
        this.black.addAll(black);
    }
}
