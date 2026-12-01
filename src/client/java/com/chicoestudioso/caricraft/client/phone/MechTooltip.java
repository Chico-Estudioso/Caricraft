package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechRarity;
import com.chicoestudioso.caricraft.core.mech.MechRules;
import com.chicoestudioso.caricraft.core.mech.MechStat;
import com.chicoestudioso.caricraft.server.caritech.MechItems;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** Descripción de las herramientas mecanizadas: nivel y estadísticas con el color de su rareza. */
public final class MechTooltip {
    private MechTooltip() {
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            int totem = MechItems.totemLevel(stack);
            if (totem > 0) {
                lines.add(Math.min(1, lines.size()), Component.translatable("caricraft.mech.totem_tooltip", totem).withColor(CaritechPages.TEAL));
                return;
            }
            MechData mech = MechItems.read(stack);
            if (mech == null) {
                return;
            }
            int at = Math.min(1, lines.size());
            List<Component> extra = new java.util.ArrayList<>();
            extra.add(Component.translatable("caricraft.mech.tooltip", mech.level, MechRules.MAX_LEVEL).withColor(CaritechPages.TEAL));
            for (Map.Entry<MechStat, Double> entry : mech.totals().entrySet()) {
                MechRarity best = MechRarity.COMMON;
                for (String key : mech.picks) {
                    MechData.Pick pick = MechData.parse(key);
                    if (pick != null && pick.stat() == entry.getKey() && pick.rarity().ordinal() > best.ordinal()) {
                        best = pick.rarity();
                    }
                }
                extra.add(Component.literal(" ").append(CaritechPages.statLine(entry.getKey(), entry.getValue())).withColor(best.color()));
            }
            if (!mech.pending.isEmpty()) {
                extra.add(Component.translatable("caricraft.mech.tooltip_pending").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            lines.addAll(at, extra);
        });
    }
}
