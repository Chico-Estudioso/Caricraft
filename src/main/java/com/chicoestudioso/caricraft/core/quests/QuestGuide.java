package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Guía que se añade a la descripción de cada misión del libro para orientar al jugador: qué hay que
 * hacer (si la misión no trae ya su propia explicación), de qué otro capítulo depende, si es opcional y
 * qué recompensa da. Usa los códigos de color {@code &} de FTB Quests.
 */
public final class QuestGuide {
    /** Tareas que se describen como máximo; el resto se resume. */
    static final int MAX_TASKS = 4;
    /** Dependencias de otros capítulos que se nombran como máximo. */
    static final int MAX_DEPENDENCIES = 3;

    private static final Map<String, String[]> TYPES = Map.ofEntries(
            Map.entry("normal", new String[]{"Normal", "Normal"}), Map.entry("fire", new String[]{"Fuego", "Fire"}),
            Map.entry("water", new String[]{"Agua", "Water"}), Map.entry("grass", new String[]{"Planta", "Grass"}),
            Map.entry("electric", new String[]{"Eléctrico", "Electric"}), Map.entry("ice", new String[]{"Hielo", "Ice"}),
            Map.entry("fighting", new String[]{"Lucha", "Fighting"}), Map.entry("poison", new String[]{"Veneno", "Poison"}),
            Map.entry("ground", new String[]{"Tierra", "Ground"}), Map.entry("flying", new String[]{"Volador", "Flying"}),
            Map.entry("psychic", new String[]{"Psíquico", "Psychic"}), Map.entry("bug", new String[]{"Bicho", "Bug"}),
            Map.entry("rock", new String[]{"Roca", "Rock"}), Map.entry("ghost", new String[]{"Fantasma", "Ghost"}),
            Map.entry("dragon", new String[]{"Dragón", "Dragon"}), Map.entry("dark", new String[]{"Siniestro", "Dark"}),
            Map.entry("steel", new String[]{"Acero", "Steel"}), Map.entry("fairy", new String[]{"Hada", "Fairy"}));

    private static final Map<String, String[]> LABELS = Map.of(
            "legendary", new String[]{"legendarios", "legendary"}, "mythical", new String[]{"singulares", "mythical"},
            "paradox", new String[]{"paradoja", "paradox"}, "ultra_beast", new String[]{"ultraentes", "Ultra Beast"},
            "starter", new String[]{"iniciales", "starter"}, "baby", new String[]{"bebé", "baby"});

    /** Qué pide cada acción de Cobblemon Quests: {@code %s} es la cantidad. */
    private static final Map<String, String[]> ACTIONS = Map.ofEntries(
            Map.entry("catch", new String[]{"Captura %s Pokémon", "Catch %s Pokémon"}),
            Map.entry("defeat", new String[]{"Derrota a %s Pokémon en combate", "Defeat %s Pokémon in battle"}),
            Map.entry("evolve_into", new String[]{"Haz evolucionar %s Pokémon", "Evolve %s Pokémon"}),
            Map.entry("collect_egg", new String[]{"Recoge %s huevos Pokémon", "Collect %s Pokémon eggs"}),
            Map.entry("hatch_egg", new String[]{"Haz eclosionar %s huevos", "Hatch %s eggs"}),
            Map.entry("defeat_player", new String[]{"Gana %s combates contra otros jugadores", "Win %s battles against other players"}),
            Map.entry("defeat_trainer", new String[]{"Derrota a %s entrenadores", "Defeat %s trainers"}),
            Map.entry("dynamax", new String[]{"Dinamaxiza %s veces", "Dynamax %s times"}),
            Map.entry("fishing", new String[]{"Pesca %s Pokémon", "Fish up %s Pokémon"}),
            Map.entry("join_raid", new String[]{"Únete a %s incursiones", "Join %s raids"}),
            Map.entry("win_raid", new String[]{"Gana %s incursiones", "Win %s raids"}),
            Map.entry("open_raid_pouch", new String[]{"Abre %s bolsas de incursión", "Open %s raid pouches"}),
            Map.entry("level_up", new String[]{"Sube %s niveles a tus Pokémon", "Level up your Pokémon %s times"}),
            Map.entry("mega_evolve", new String[]{"Megaevoluciona %s veces", "Mega Evolve %s times"}),
            Map.entry("terastallize", new String[]{"Teracristaliza %s veces", "Terastallize %s times"}),
            Map.entry("ultra_burst", new String[]{"Usa el Ultraestallido %s veces", "Use Ultra Burst %s times"}),
            Map.entry("use_move", new String[]{"Usa %s movimientos en combate", "Use %s moves in battle"}),
            Map.entry("use_z_move", new String[]{"Usa %s movimientos Z", "Use %s Z-Moves"}),
            Map.entry("revive_fossil", new String[]{"Revive %s fósiles", "Revive %s fossils"}));

    private QuestGuide() {
    }

    /** Descripción completa de la misión en {@code locale}: la propia (si tiene) más la guía. */
    public static List<String> description(QuestDef quest, String locale) {
        boolean es = !"en_us".equals(locale);
        List<String> lines = new ArrayList<>();
        quest.description().forEach(text -> lines.add(text.get(locale)));
        if (lines.isEmpty()) {
            // Sin explicación propia: qué hay que hacer, tarea a tarea.
            lines.add(es ? "&6&lQué hacer" : "&6&lWhat to do");
            List<QuestTask> tasks = quest.tasks();
            // Con una sola tarea de objeto, el título de la misión es el nombre del objeto.
            String name = tasks.size() == 1 && quest.title() != null ? quest.title().get(locale) : null;
            for (int i = 0; i < Math.min(tasks.size(), MAX_TASKS); i++) {
                lines.add("&7• " + task(tasks.get(i), es, name));
            }
            if (tasks.size() > MAX_TASKS) {
                int more = tasks.size() - MAX_TASKS;
                lines.add(es ? "&7• …y " + (more == 1 ? "1 tarea más (mírala" : more + " tareas más (míralas") + " a la derecha)."
                        : "&7• …and " + more + (more == 1 ? " more task" : " more tasks") + " (see them on the right).");
            }
            String how = how(tasks, es);
            if (how != null) {
                lines.add("&8" + how);
            }
        }
        lines.add("");
        String unlock = unlock(quest, es);
        if (unlock != null) {
            lines.add("&8" + unlock);
        }
        if (quest.isOptional()) {
            lines.add(es ? "&8Opcional: no hace falta para terminar el capítulo." : "&8Optional: not needed to finish the chapter.");
        }
        lines.addAll(rewards(quest, es));
        return lines;
    }

    /**
     * Una tarea en una frase.
     *
     * @param itemName nombre del objeto para las tareas de objeto (o {@code null} si no se sabe)
     */
    static String task(QuestTask task, boolean es, String itemName) {
        if (task.title() != null) {
            return task.title().get(es ? "es_es" : "en_us") + ".";
        }
        Map<String, Object> data = task.data();
        return switch (task.type()) {
            case "item" -> {
                long count = number(data.get("count"), 1);
                if (itemName != null) {
                    yield count > 1
                            ? (es ? "Reúne " + num(count, true) + " × «" + itemName + "» en el inventario." : "Gather " + num(count, false) + " × \"" + itemName + "\" in your inventory.")
                            : (es ? "Ten «" + itemName + "» en el inventario." : "Have \"" + itemName + "\" in your inventory.");
                }
                yield count > 1
                        ? (es ? "Reúne " + num(count, true) + " del objeto de la tarea en el inventario." : "Gather " + num(count, false) + " of the task's item in your inventory.")
                        : (es ? "Consigue el objeto de la tarea y llévalo encima." : "Get the task's item and carry it.");
            }
            case "checkmark" -> es ? "Léela y marca la casilla de la tarea." : "Read it and tick the task's checkbox.";
            case "stat" -> stat(String.valueOf(data.get("stat")), number(data.get("value"), 1), es);
            case "kill" -> (es ? "Derrota a " + num(number(data.get("value"), 1), true) + " × " : "Defeat " + num(number(data.get("value"), 1), false) + " × ")
                    + pretty(String.valueOf(data.get("entity"))) + ".";
            case "dimension" -> (es ? "Entra en " : "Enter ") + dimension(String.valueOf(data.get("dimension")), es) + ".";
            case "biome" -> (es ? "Visita el bioma " : "Visit the biome ") + pretty(String.valueOf(data.get("biome"))) + ".";
            case "structure" -> (es ? "Encuentra la estructura " : "Find the structure ") + pretty(String.valueOf(data.get("structure"))) + ".";
            case "advancement" -> es ? "Consigue el logro de la tarea." : "Earn the task's advancement.";
            case "xp" -> es ? "Llega a " + num(number(data.get("value"), 1), true) + " niveles de experiencia." : "Reach " + num(number(data.get("value"), 1), false) + " experience levels.";
            case QuestTask.COBBLEMON_TYPE -> pokemon(data, es);
            default -> es ? "Completa la tarea de la derecha." : "Complete the task on the right.";
        };
    }

    /** Cómo se completa, según el tipo de las tareas. */
    private static String how(List<QuestTask> tasks, boolean es) {
        boolean items = tasks.stream().anyMatch(t -> t.type().equals("item"));
        boolean checks = !tasks.isEmpty() && tasks.stream().allMatch(t -> t.type().equals("checkmark"));
        if (items) {
            return es ? "Se marca sola al llevar los objetos en el inventario; no se gastan." : "It ticks itself while you carry the items; they are not used up.";
        }
        if (checks) {
            // Sin título, la propia línea de la tarea ya dice que hay que marcar la casilla.
            return tasks.stream().anyMatch(t -> t.title() != null)
                    ? (es ? "Cuando se desbloquee, marca la casilla de la tarea para completarla." : "Once it unlocks, tick the task's checkbox to complete it.")
                    : null;
        }
        return es ? "El progreso se cuenta solo mientras juegas." : "Progress is counted automatically while you play.";
    }

    private static String stat(String id, long value, boolean es) {
        if (id.startsWith(QuestStats.NAMESPACE + ":")) {
            String key = id.substring(QuestStats.NAMESPACE.length() + 1);
            for (QuestStats.Stat stat : QuestStats.all()) {
                if (stat.key().equals(key)) {
                    return (es ? "Llega a " + num(value, true) + " en «" + stat.es() + "» (lo cuenta Caricraft para el dúo)."
                            : "Reach " + num(value, false) + " in \"" + stat.en() + "\" (Caricraft counts it for the duo).");
                }
            }
        }
        return switch (id) {
            case "minecraft:mob_kills" -> es ? "Derrota a " + num(value, true) + " monstruos." : "Defeat " + num(value, false) + " mobs.";
            case "minecraft:fish_caught" -> es ? "Pesca " + num(value, true) + " veces con caña." : "Catch " + num(value, false) + " fish with a rod.";
            case "minecraft:traded_with_villager" -> es ? "Comercia " + num(value, true) + " veces con aldeanos." : "Trade with villagers " + num(value, false) + " times.";
            case "minecraft:walk_one_cm" -> es ? "Camina " + num(value / 100, true) + " m." : "Walk " + num(value / 100, false) + " m.";
            default -> es ? "Llega a " + num(value, true) + " en la estadística " + pretty(id) + "." : "Reach " + num(value, false) + " in the " + pretty(id) + " statistic.";
        };
    }

    private static String pokemon(Map<String, Object> data, boolean es) {
        String action = String.valueOf(data.get("action"));
        long amount = number(data.get("amount"), 1);
        StringBuilder text = new StringBuilder();
        if ("have_registered".equals(action)) {
            boolean caught = "caught".equals(data.get("dex_progress"));
            text.append(es ? "Registra " + num(amount, true) + " especies distintas como " + (caught ? "capturadas" : "vistas") + " en la Pokédex"
                    : "Register " + num(amount, false) + " different species as " + (caught ? "caught" : "seen") + " in the Pokédex");
        } else {
            String[] pattern = ACTIONS.get(action);
            text.append(pattern == null ? (es ? "Completa " + num(amount, true) + " veces: " : "Do " + num(amount, false) + " times: ") + pretty(action)
                    : String.format(Locale.ROOT, pattern[es ? 0 : 1], num(amount, es)));
        }
        List<String> species = list(data.get("pokemon"));
        if (!species.isEmpty()) {
            text.append(" (").append(String.join(", ", species.stream().map(QuestGuide::pretty).toList())).append(')');
        }
        // En inglés, variocolor, etiquetas y tipos van delante de «Pokémon» («3 shiny legendary Fire-type Pokémon»).
        List<String> adjectives = new ArrayList<>();
        if (!es && Boolean.TRUE.equals(data.get("shiny"))) {
            adjectives.add("shiny");
        }
        List<String> types = list(data.get("pokemon_type"));
        List<String> regions = list(data.get("region"));
        List<String> labels = new ArrayList<>();
        List<String> generations = new ArrayList<>();
        for (String region : regions) {
            if (region.matches("gen\\d+")) {
                generations.add(es ? "de la " + region.substring(3) + ".ª generación" : "from Gen " + region.substring(3));
            } else {
                String[] label = LABELS.get(region);
                labels.add(label == null ? pretty(region) : label[es ? 0 : 1]);
            }
        }
        List<String> typeNames = types.stream().map(t -> TYPES.getOrDefault(t, new String[]{pretty(t), pretty(t)})[es ? 0 : 1]).toList();
        if (es) {
            if (!typeNames.isEmpty()) {
                text.append(" de tipo ").append(String.join(" o ", typeNames));
            }
            if (!labels.isEmpty()) {
                text.append(' ').append(String.join(" o ", labels));
            }
            if (Boolean.TRUE.equals(data.get("shiny"))) {
                text.append(" variocolor");
            }
        } else {
            if (!labels.isEmpty()) {
                adjectives.add(String.join(" or ", labels));
            }
            if (!typeNames.isEmpty()) {
                adjectives.add(String.join(" or ", typeNames) + "-type");
            }
            int at = text.indexOf("Pokémon");
            if (!adjectives.isEmpty()) {
                if (at >= 0) {
                    text.insert(at, String.join(" ", adjectives) + " ");
                } else {
                    text.append(" (").append(String.join(", ", adjectives)).append(')');
                }
            }
        }
        if (!generations.isEmpty()) {
            text.append(' ').append(String.join(es ? " o " : " or ", generations));
        }
        List<String> aspects = list(data.get("aspects"));
        if (!aspects.isEmpty()) {
            text.append(es ? " con forma " : " in form ").append(String.join(es ? " o " : " or ", aspects.stream().map(QuestGuide::pretty).toList()));
        }
        long minLevel = number(data.get("min_level"), 0);
        if (minLevel > 0) {
            text.append(es ? " de nivel " + minLevel + " o más" : " at level " + minLevel + " or higher");
        }
        List<String> balls = list(data.get("poke_ball_used"));
        if (!balls.isEmpty()) {
            text.append(es ? " con " : " with ").append(String.join(es ? " o " : " or ", balls.stream().map(QuestGuide::pretty).toList()));
        }
        List<String> dimensions = list(data.get("dimension"));
        if (!dimensions.isEmpty()) {
            text.append(es ? " en " : " in ").append(String.join(es ? " o " : " or ", dimensions.stream().map(d -> dimension(d, es)).toList()));
        }
        List<String> biomes = list(data.get("biome"));
        if (!biomes.isEmpty()) {
            text.append(es ? " en el bioma " : " in the biome ").append(String.join(es ? " o " : " or ", biomes.stream().map(QuestGuide::pretty).toList()));
        }
        long timeMin = number(data.get("time_min"), 0);
        long timeMax = number(data.get("time_max"), 24000);
        if (timeMin != 0 || timeMax != 24000) {
            boolean night = timeMin >= 12000;
            text.append(es ? (night ? " de noche" : " de día") : (night ? " at night" : " during the day"));
        }
        return text.append('.').toString();
    }

    /** «Se desbloquea al completar…», solo para dependencias de otros capítulos (sus líneas no se ven). */
    private static String unlock(QuestDef quest, boolean es) {
        List<QuestDef> outside = quest.dependencies().stream().filter(dep -> dep.chapter() != quest.chapter()).toList();
        if (outside.isEmpty()) {
            return null;
        }
        String locale = es ? "es_es" : "en_us";
        String joiner = quest.isAnyDependency() ? (es ? " o " : " or ") : (es ? " y " : " and ");
        if (outside.size() > MAX_DEPENDENCIES) {
            return es ? "Se desbloquea con " + outside.size() + " misiones de otros capítulos." : "Unlocks after " + outside.size() + " quests from other chapters.";
        }
        List<String> names = outside.stream()
                .map(dep -> "«" + dep.title().get(locale) + "» (" + dep.chapter().title().get(locale) + ")").toList();
        return (es ? "Se desbloquea al completar " : "Unlocks after completing ") + String.join(joiner, names) + ".";
    }

    private static List<String> rewards(QuestDef quest, boolean es) {
        List<String> lines = new ArrayList<>();
        long carins = quest.totalCarins();
        boolean items = quest.rewards().stream().anyMatch(r -> r.type().equals("item"));
        boolean xp = quest.rewards().stream().anyMatch(r -> r.type().startsWith("xp"));
        if (carins <= 0 && !items && !xp) {
            lines.add(es ? "&8Sin recompensa: es un paso del camino." : "&8No reward: it's a step along the way.");
            return lines;
        }
        StringBuilder text = new StringBuilder(es ? "&6Recompensa: " : "&6Reward: ");
        List<String> parts = new ArrayList<>();
        if (carins > 0) {
            parts.add(es ? "&e" + num(carins, true) + " Carins&6 para el dúo (una vez por dúo)" : "&e" + num(carins, false) + " Carins&6 for the duo (once per duo)");
        }
        if (items) {
            parts.add(es ? "objetos para ti" : "items for you");
        }
        if (xp) {
            parts.add(es ? "experiencia" : "experience");
        }
        text.append(String.join(" + ", parts)).append('.');
        lines.add(text.toString());
        lines.add(es ? "&7Al completarla, pulsa las recompensas de abajo para recogerlas."
                : "&7Once done, click the rewards below to collect them.");
        return lines;
    }

    private static String dimension(String id, boolean es) {
        return switch (id) {
            case "minecraft:the_nether" -> es ? "el Nether" : "the Nether";
            case "minecraft:the_end" -> es ? "el End" : "the End";
            case "minecraft:overworld" -> es ? "el mundo normal" : "the Overworld";
            default -> pretty(id);
        };
    }

    /** {@code minecraft:bastion_remnant} → «Bastion Remnant»; {@code #minecraft:village} → «Village». */
    public static String pretty(String id) {
        String path = id.startsWith("#") ? id.substring(1) : id;
        int colon = path.indexOf(':');
        if (colon >= 0) {
            path = path.substring(colon + 1);
        }
        path = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private static List<String> list(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return List.of();
        }
        return List.of(String.valueOf(value).split(",")).stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    /** {@code 1.000} en español y {@code 1,000} en inglés. */
    public static String num(long n, boolean es) {
        String text = String.format(Locale.ROOT, "%,d", n);
        return es ? text.replace(',', '.') : text;
    }

    private static long number(Object value, long fallback) {
        return value instanceof Number n ? n.longValue() : fallback;
    }
}
