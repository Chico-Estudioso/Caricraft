package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Caricraft & Compañía de un dúo: su aldea y sus compañeros. */
public final class CompanyState {
    Village village;
    final List<Companion> companions = new ArrayList<>();

    public Village village() {
        return village;
    }

    public List<Companion> companions() {
        return companions;
    }

    public Companion get(UUID id) {
        for (Companion companion : companions) {
            if (companion.id().equals(id)) {
                return companion;
            }
        }
        return null;
    }

    /** Solo para cargar desde disco. */
    public void restore(Village village, List<Companion> companions) {
        this.village = village;
        this.companions.clear();
        this.companions.addAll(companions);
    }
}
