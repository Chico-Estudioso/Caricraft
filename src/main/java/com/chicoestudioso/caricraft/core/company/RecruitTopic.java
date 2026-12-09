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
    HOME(List.of("casa", "cama", "hogar", "techo", "dormir", "habitacion", "vivienda", "alojamiento", "aloj*", "hosped*", "vivir",
            "viviras", "vivirias", "piso", "dormitorio", "refugio", "morada", "residencia", "home", "house", "bed", "roof", "room",
            "housing", "lodging", "shelter", "accommodation")),
    /** Un trabajo de lo suyo. */
    WORK(List.of("trabaj*", "oficio", "empleo", "emple*", "curro", "currar", "puesto", "faena", "labor", "granja", "mina", "cantera",
            "muelle", "aserradero", "taller", "work*", "job", "employment", "farm", "mine", "quarry", "dock", "sawmill", "workshop")),
    /** Estar a salvo: guardias, cuartel, asedios ganados. */
    SAFETY(List.of("seguro", "segura", "seguridad", "defensa", "defender", "defend*", "proteg*", "protecc*", "guardia", "cuartel",
            "muralla", "muro", "vigilancia", "soldado", "safe", "safety", "secure", "security", "defense", "defence", "protect*", "guard",
            "barracks", "wall", "walls")),
    /** Prosperidad: aldea grande, banco, dinero. */
    MONEY(List.of("dinero", "carins", "sueldo", "salario", "pagar", "paga", "rico", "rica", "riqueza", "banco", "negocio", "prosper*",
            "comercio", "futuro", "money", "pay", "salary", "wage", "rich", "bank", "business", "trade", "wealth")),
    /** Vecinos con los que hacer vida. */
    FRIENDS(List.of("amigo", "amiga", "vecin*", "gente", "comunidad", "familia", "fiesta", "companero", "companera", "habitante",
            "friend", "neighbour", "neighbor", "people", "community", "family", "party")),
    /** Campo, agua y tranquilidad. */
    NATURE(List.of("campo", "bosque", "rio", "mar", "naturaleza", "tranquil*", "paz", "arbol", "flor", "cultivo", "huerto", "lago",
            "agua", "playa", "montana", "nature", "forest", "river", "sea", "lake", "quiet", "peace*", "tree", "flower", "crop", "water")),
    /** Pokémon cerca (CobbleCari). */
    POKEMON(List.of("pokemon", "cobblemon", "guarderia", "redil", "bonguri", "bonguriera", "entrenador", "entrenadora", "nursery",
            "pasture", "apricorn", "trainer"));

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

    /**
     * Temas que salen en el mensaje (puede haber varios o ninguno). Cada palabra cuenta también en plural («casas»,
     * «habitaciones», «trees») y las que acaban en {@code *} valen por su raíz («trabaj*»: trabajo, trabajar, trabajos…).
     */
    public static Set<RecruitTopic> detect(String text) {
        String norm = ChatIntent.normalize(text);
        String[] words = norm.isEmpty() ? new String[0] : norm.split(" ");
        Set<RecruitTopic> found = EnumSet.noneOf(RecruitTopic.class);
        for (RecruitTopic topic : values()) {
            for (String keyword : topic.keywords) {
                if (mentions(keyword, words)) {
                    found.add(topic);
                    break;
                }
            }
        }
        return found;
    }

    private static boolean mentions(String keyword, String[] words) {
        boolean stem = keyword.endsWith("*");
        String base = stem ? keyword.substring(0, keyword.length() - 1) : keyword;
        for (String word : words) {
            if (stem ? word.startsWith(base) : word.equals(base) || word.equals(base + "s") || word.equals(base + "es")) {
                return true;
            }
        }
        return false;
    }
}
