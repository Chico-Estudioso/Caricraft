package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.core.energy.PortMode;
import net.minecraft.util.StringRepresentable;

/** Modo de una cara de batería como propiedad del bloque (para pintarla de su color). */
public enum BatteryPort implements StringRepresentable {
    INPUT("input", PortMode.INPUT),
    OUTPUT("output", PortMode.OUTPUT),
    BOTH("both", PortMode.BOTH),
    NONE("none", PortMode.NONE);

    private final String name;
    private final PortMode mode;

    BatteryPort(String name, PortMode mode) {
        this.name = name;
        this.mode = mode;
    }

    public PortMode mode() {
        return mode;
    }

    public static BatteryPort of(PortMode mode) {
        return switch (mode) {
            case INPUT -> INPUT;
            case OUTPUT -> OUTPUT;
            case BOTH -> BOTH;
            case NONE -> NONE;
        };
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
