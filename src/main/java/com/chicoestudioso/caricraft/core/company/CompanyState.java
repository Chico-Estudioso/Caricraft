package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Caricraft & Compañía de un dúo: su aldea, su gobierno, sus compañeros, los bebés por nacer y CariChat. */
public final class CompanyState {
    Village village;
    final Town town = new Town();
    final List<Companion> companions = new ArrayList<>();
    /** Bebés que lleva alguien del dúo en el inventario (aún no son niños de la aldea). */
    final Map<UUID, Baby> babies = new LinkedHashMap<>();
    final ChatLog chat = new ChatLog();
    /** Tablón «Buscan aldea»: gente a la que convencer (y los que ya vienen de camino). */
    final List<Candidate> candidates = new ArrayList<>();
    long boardDay = Long.MIN_VALUE;
    /** Club de entrenadores del casino (CobbleCari + Compañía + Caritech). */
    final com.chicoestudioso.caricraft.core.club.ClubState club = new com.chicoestudioso.caricraft.core.club.ClubState();

    public com.chicoestudioso.caricraft.core.club.ClubState club() {
        return club;
    }

    public Village village() {
        return village;
    }

    public Town town() {
        return town;
    }

    public List<Companion> companions() {
        return companions;
    }

    public Map<UUID, Baby> babies() {
        return babies;
    }

    public ChatLog chat() {
        return chat;
    }

    public List<Candidate> candidates() {
        return candidates;
    }

    public long boardDay() {
        return boardDay;
    }

    /** Solo para cargar desde disco. */
    public void restoreBoard(List<Candidate> list, long day) {
        candidates.clear();
        candidates.addAll(list);
        boardDay = day;
    }

    public Companion get(UUID id) {
        for (Companion companion : companions) {
            if (companion.id().equals(id)) {
                return companion;
            }
        }
        return null;
    }

    /** Compañeros contratados (los que cuentan para el máximo y el precio). */
    public long hired() {
        return companions.stream().filter(c -> !c.born()).count();
    }

    /** Hijos del dúo: niños, mayores nacidos aquí y bebés por nacer. */
    public long family() {
        return companions.stream().filter(Companion::born).count() + babies.size();
    }

    /** Solo para cargar desde disco. */
    public void restore(Village village, List<Companion> companions) {
        this.village = village;
        this.companions.clear();
        this.companions.addAll(companions);
    }

    /** Al juntarse dos dúos: se queda la aldea que hubiera (la de este primero) y se suman compañeros, bebés y cuentas. */
    public void mergeFrom(CompanyState other) {
        if (village == null) {
            village = other.village;
        }
        for (Companion companion : other.companions) {
            if (get(companion.id()) == null) {
                companions.add(companion);
            }
        }
        babies.putAll(other.babies);
        for (Candidate candidate : other.candidates) {
            if (candidate.state() == Candidate.State.COMING) {
                candidates.add(candidate);
            }
        }
        town.mergeFrom(other.town);
        chat.mergeFrom(other.chat);
    }
}
