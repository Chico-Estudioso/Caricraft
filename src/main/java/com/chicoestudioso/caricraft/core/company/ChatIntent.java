package com.chicoestudioso.caricraft.core.company;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * De qué va un mensaje de CariChat, sacado de palabras clave en español y en inglés (sin IA ni servicios externos). El
 * orden importa: un insulto pesa más que un saludo en el mismo mensaje.
 */
public enum ChatIntent {
    INSULT(List.of("tonto", "tonta", "idiota", "imbecil", "estupido", "estupida", "inutil", "feo", "fea", "pesado", "pesada", "callate",
            "te odio", "asco", "bobo", "boba", "gilipollas", "subnormal", "cutre", "stupid", "idiot", "useless", "ugly", "shut up",
            "hate you", "dumb", "loser")),
    LOVE(List.of("te quiero", "te amo", "carino", "amor", "mi vida", "guapisim*", "corazon", "love you", "i love", "darling", "honey",
            "sweetheart", "beso", "besito", "besos", "kiss", "xoxo")),
    THANKS(List.of("gracias", "grax", "thx", "thanks", "thank you", "merci", "ty")),
    PROMISE(List.of("te traigo", "te traere", "te llevo", "te regalo", "te voy a regalar", "te voy a traer", "regalo", "sorpresa",
            "i'll bring", "i will bring", "ill bring", "gift", "present", "surprise")),
    COME(List.of("ven", "vente", "venid", "ayuda", "ayudame", "socorro", "sigueme", "acompaname", "te necesito", "come here", "come with",
            "help", "follow me", "need you")),
    GO_HOME(List.of("vuelve", "volver", "a casa", "quedate", "vete a la aldea", "descansa", "go home", "stay", "go back")),
    WORK(List.of("trabajo", "curro", "curras", "cosecha", "madera", "pesca", "pescado", "mina", "minar", "faena", "banco", "ventas",
            "vendido", "work", "job", "harvest", "wood", "fishing", "mining", "sales")),
    WHERE(List.of("donde estas", "dnd estas", "donde andas", "where are you", "where r u")),
    HOW_ARE_YOU(List.of("que tal", "como estas", "como vas", "como te va", "todo bien", "que haces", "how are you", "how r u", "you ok",
            "whats up", "what's up", "how's it going")),
    COMPLIMENT(List.of("guapo", "guapa", "crack", "genial", "increible", "maquina", "idolo", "mola", "molas", "eres el mejor", "eres la mejor",
            "great", "awesome", "cool", "amazing", "the best")),
    JOKE(List.of("chiste", "jaja*", "jeje*", "lol", "xd", "broma", "joke", "haha*", "funny")),
    GREETING(List.of("hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "hey", "ey", "hi", "hello", "saludos", "que pasa",
            "holi")),
    BYE(List.of("adios", "chao", "hasta luego", "nos vemos", "bye", "see you", "ciao", "hasta manana")),
    QUESTION(List.of()),
    UNKNOWN(List.of());

    private final List<String> keywords;

    ChatIntent(List<String> keywords) {
        this.keywords = keywords;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Pasa a minúsculas, quita tildes y signos: «¿Qué tal, Lucía?» → «que tal lucia». */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return plain.replaceAll("[^a-z0-9' ]+", " ").replaceAll("\\s+", " ").strip();
    }

    public static ChatIntent detect(String text) {
        String norm = normalize(text);
        String padded = " " + norm + " ";
        String[] words = norm.split(" ");
        for (ChatIntent intent : values()) {
            for (String keyword : intent.keywords) {
                if (matches(keyword, padded, words)) {
                    return intent;
                }
            }
        }
        return text != null && text.contains("?") ? QUESTION : UNKNOWN;
    }

    private static boolean matches(String keyword, String padded, String[] words) {
        if (keyword.endsWith("*")) {
            String prefix = keyword.substring(0, keyword.length() - 1);
            for (String word : words) {
                if (word.startsWith(prefix)) {
                    return true;
                }
            }
            return false;
        }
        return padded.contains(" " + keyword + " ");
    }
}
