package com.chicoestudioso.caricraft.core.company;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * De qué le hablas a alguien que busca aldea para convencerle: palabras clave en español y en inglés (sin IA). A cada
 * candidato le importan dos temas y le disgusta otro; la aldea tiene que respaldar lo que le prometes.
 */
public enum RecruitTopic {
    /** Una casa y una cama propias. */
    HOME(List.of("casa", "cama", "hogar", "techo", "dormir", "habitacion", "vivienda", "home", "house", "bed", "roof", "room")),
    /** Un trabajo de lo suyo. */
    WORK(List.of("trabajo", "trabajar", "oficio", "empleo", "curro", "puesto", "granja", "mina", "cantera", "muelle", "aserradero",
            "work", "job", "farm", "mine", "quarry", "dock", "sawmill")),
    /** Estar a salvo: guardias, cuartel, asedios ganados. */
    SAFETY(List.of("seguro", "segura", "seguridad", "defensa", "defender", "proteger", "proteccion", "guardia", "guardias", "cuartel",
            "murallas", "safe", "safety", "defense", "protect", "guard", "guards", "barracks", "walls")),
    /** Prosperidad: aldea grande, banco, dinero. */
    MONEY(List.of("dinero", "carins", "sueldo", "pagar", "rico", "rica", "riqueza", "banco", "negocio", "prosperar", "comercio",
            "money", "pay", "rich", "bank", "business", "trade", "wealth")),
    /** Vecinos con los que hacer vida. */
    FRIENDS(List.of("amigos", "amigas", "vecinos", "vecinas", "gente", "comunidad", "familia", "fiesta", "fiestas", "companeros",
            "friends", "neighbours", "neighbors", "people", "community", "family", "party")),
    /** Campo, agua y tranquilidad. */
    NATURE(List.of("campo", "bosque", "rio", "mar", "naturaleza", "tranquilo", "tranquila", "tranquilidad", "paz", "arboles", "flores",
            "nature", "forest", "river", "sea", "quiet", "peace", "peaceful", "trees", "flowers")),
    /** Pokémon cerca (CobbleCari). */
    POKEMON(List.of("pokemon", "pokemons", "cobblemon", "guarderia", "redil", "bonguri", "bonguris", "entrenador", "entrenadora",
            "nursery", "pasture", "apricorn", "apricorns", "trainer"));

    private final List<String> keywords;

    RecruitTopic(List<String> keywords) {
        this.keywords = keywords;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static RecruitTopic byId(String id) {
        for (RecruitTopic topic : values()) {
            if (topic.id().equals(id)) {
                return topic;
            }
        }
        return null;
    }

    /** Temas que salen en el mensaje (puede haber varios o ninguno). */
    public static Set<RecruitTopic> detect(String text) {
        String padded = " " + ChatIntent.normalize(text) + " ";
        Set<RecruitTopic> found = EnumSet.noneOf(RecruitTopic.class);
        for (RecruitTopic topic : values()) {
            for (String keyword : topic.keywords) {
                if (padded.contains(" " + keyword + " ")) {
                    found.add(topic);
                    break;
                }
            }
        }
        return found;
    }
}
