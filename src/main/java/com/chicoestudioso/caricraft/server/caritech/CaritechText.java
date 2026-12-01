package com.chicoestudioso.caricraft.server.caritech;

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

    public static Component generator(String key, long rate, long amount, long capacity, int speed, int cap, int max, Component detail) {
        MutableComponent text = name(key).append(Component.translatable("caricraft.caritech.info.generator", number(rate), number(amount),
                number(capacity), speed, max, cap, max).withStyle(ChatFormatting.WHITE));
        if (detail != null) {
            text.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(detail.copy().withStyle(ChatFormatting.AQUA));
        }
        return text;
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
