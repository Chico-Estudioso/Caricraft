package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.block.entity.MachineBlockEntity;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Textos de información de Caritech (clic derecho en una máquina o un cable, o con la llave inglesa). */
public final class CaritechText {
    private CaritechText() {
    }

    public static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', '.');
    }

    private static MutableComponent name(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GOLD);
    }

    /** Los módulos que lleva la máquina (solo los tipos que admite), como « · velocidad 2/4 · eficiencia 1/4». */
    public static MutableComponent modules(MachineBlockEntity machine) {
        int max = machine.upgradeMax();
        MutableComponent text = Component.empty();
        for (UpgradeKind kind : UpgradeKind.values()) {
            if (machine.accepts(kind)) {
                text.append(Component.literal(" · ")).append(Component.translatable("caricraft.caritech.module." + kind.id(), machine.upgrades(kind), max));
            }
        }
        return text;
    }

    private static MutableComponent tail(MutableComponent text, Component detail) {
        if (detail != null) {
            text.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(detail.copy().withStyle(ChatFormatting.AQUA));
        }
        return text;
    }

    public static Component generator(MachineBlockEntity machine, String key, long rate, Component detail) {
        MutableComponent text = name(key).append(Component.translatable("caricraft.caritech.info.generator", number(rate),
                number(machine.energy().getAmount()), number(machine.energy().getCapacity())).withStyle(ChatFormatting.WHITE));
        text.append(modules(machine).withStyle(ChatFormatting.WHITE));
        return tail(text, detail);
    }

    /** Información de una máquina que gasta o genera según su modo (los hornos). */
    public static Component machine(MachineBlockEntity machine, Component name, Component detail) {
        MutableComponent text = name.copy().withStyle(ChatFormatting.GOLD).append(Component.translatable("caricraft.caritech.info.machine",
                number(machine.energy().getAmount()), number(machine.energy().getCapacity())).withStyle(ChatFormatting.WHITE));
        text.append(modules(machine).withStyle(ChatFormatting.WHITE));
        return tail(text, detail);
    }

    public static Component battery(String key, long amount, long capacity, long rate, int cap, int max) {
        return name(key).append(Component.translatable("caricraft.caritech.info.battery", number(amount), number(capacity), number(rate), cap, max)
                .withStyle(ChatFormatting.WHITE));
    }

    public static Component cable(String key, int size, long rate, int machines, long stored) {
        return name(key).append(Component.translatable("caricraft.caritech.info.cable", size, number(rate), machines, number(stored))
                .withStyle(ChatFormatting.WHITE));
    }
}
