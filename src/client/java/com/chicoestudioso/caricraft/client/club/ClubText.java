package com.chicoestudioso.caricraft.client.club;

import com.chicoestudioso.caricraft.client.phone.PhoneText;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Textos del club: nombres de especies y movimientos (los de Cobblemon si están), tipos con su color y cuotas. */
public final class ClubText {
    /** Color de cada tipo (los de siempre en los juegos de Pokémon). */
    public static final Map<String, Integer> TYPE_COLORS = Map.ofEntries(Map.entry("normal", 0xA8A77A), Map.entry("fire", 0xEE8130),
            Map.entry("water", 0x6390F0), Map.entry("electric", 0xF7D02C), Map.entry("grass", 0x7AC74C), Map.entry("ice", 0x96D9D6),
            Map.entry("fighting", 0xC22E28), Map.entry("poison", 0xA33EA1), Map.entry("ground", 0xE2BF65), Map.entry("flying", 0xA98FF3),
            Map.entry("psychic", 0xF95587), Map.entry("bug", 0xA6B91A), Map.entry("rock", 0xB6A136), Map.entry("ghost", 0x735797),
            Map.entry("dragon", 0x6F35FC), Map.entry("dark", 0x705746), Map.entry("steel", 0xB7B7CE), Map.entry("fairy", 0xD685AD));

    private ClubText() {
    }

    public static int typeColor(String type) {
        return TYPE_COLORS.getOrDefault(type == null ? "" : type.toLowerCase(Locale.ROOT), 0xAAAAAA);
    }

    public static Component type(String type) {
        return Component.translatable("caricraft.club.type." + type)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(typeColor(type))));
    }

    public static Component species(String species) {
        return PhoneText.idName(species.contains(":") ? species : "cobblemon:" + species);
    }

    public static Component move(String move) {
        if (move == null || move.isEmpty() || "struggle".equals(move)) {
            return Component.translatable("caricraft.club.struggle");
        }
        String key = "cobblemon.move." + move;
        return I18n.exists(key) ? Component.translatable(key) : Component.literal(move.replace('_', ' '));
    }

    /** «Squirtle · Agua» */
    public static Component mon(PhoneSnapshot.ClubMonView mon) {
        MutableComponent out = species(mon.species()).copy();
        for (String t : mon.types()) {
            out.append(Component.literal(" · ")).append(type(t));
        }
        return out;
    }

    /** «Squirtle (Agua), Pikachu (Eléctrico)» */
    public static Component team(List<PhoneSnapshot.ClubMonView> team) {
        MutableComponent out = Component.empty();
        for (int i = 0; i < team.size(); i++) {
            if (i > 0) {
                out.append(Component.literal(", "));
            }
            PhoneSnapshot.ClubMonView m = team.get(i);
            out.append(species(m.species()));
            if (!m.types().isEmpty()) {
                out.append(Component.literal(" ("));
                for (int k = 0; k < m.types().size(); k++) {
                    if (k > 0) {
                        out.append(Component.literal("/"));
                    }
                    out.append(type(m.types().get(k)));
                }
                out.append(Component.literal(")"));
            }
        }
        return out;
    }

    /** Cuota ×100 → «1,80». */
    public static String odds(int odds) {
        return String.format(Locale.ROOT, "%d,%02d", odds / 100, odds % 100);
    }
}
