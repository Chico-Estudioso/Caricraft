package com.chicoestudioso.caricraft.server.quests;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Aviso periódico y muy visible de que hay misiones del libro de FTB Quests completadas con recompensas
 * sin recoger (por si a alguien se le olvida abrir el libro). Lee FTB Quests por reflexión: Caricraft no
 * depende de él. Cada {@code quests.reminderMinutes} minutos (0 = nunca), en el chat con un botón para
 * abrir el libro, en la barra de acción, con un sonido y con un aviso del CariPhone.
 */
public final class QuestReminder {
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final long FIRST_DELAY_MS = 60_000;
    private static int tick;
    private static Api api;
    private static boolean apiFailed;

    private QuestReminder() {
    }

    /** Métodos de FTB Quests que se usan (comprobados en FTB Quests 2101.1.39). */
    private record Api(Field instance, Method getTeamData, Method forAllQuests, Method isCompleted, Method hasUnclaimedRewards) {
    }

    private static Api api() {
        if (api != null || apiFailed) {
            return api;
        }
        try {
            Class<?> file = Class.forName("dev.ftb.mods.ftbquests.quest.ServerQuestFile");
            Class<?> teamData = Class.forName("dev.ftb.mods.ftbquests.quest.TeamData");
            Class<?> questObject = Class.forName("dev.ftb.mods.ftbquests.quest.QuestObject");
            api = new Api(file.getField("INSTANCE"), file.getMethod("getTeamData", Player.class),
                    file.getMethod("forAllQuests", Consumer.class), teamData.getMethod("isCompleted", questObject),
                    teamData.getMethod("hasUnclaimedRewards", UUID.class, questObject));
        } catch (ReflectiveOperationException | RuntimeException e) {
            apiFailed = true;
            CaricraftMod.LOGGER.warn("No se pudo leer FTB Quests para el aviso de misiones; el aviso queda desactivado.", e);
        }
        return api;
    }

    /** Misiones completadas con recompensas sin recoger, o -1 si no se puede saber. */
    public static int unclaimed(ServerPlayer player) {
        if (!QuestBookInstaller.ftbQuestsLoaded()) {
            return -1;
        }
        Api a = api();
        if (a == null) {
            return -1;
        }
        try {
            Object file = a.instance().get(null);
            if (file == null) {
                return -1;
            }
            Optional<?> data = (Optional<?>) a.getTeamData().invoke(file, player);
            if (data.isEmpty()) {
                return 0;
            }
            Object team = data.get();
            UUID uuid = player.getUUID();
            int[] count = {0};
            Consumer<Object> each = quest -> {
                try {
                    if ((boolean) a.isCompleted().invoke(team, quest) && (boolean) a.hasUnclaimedRewards().invoke(team, uuid, quest)) {
                        count[0]++;
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
            a.forAllQuests().invoke(file, each);
            return count[0];
        } catch (ReflectiveOperationException | RuntimeException e) {
            CaricraftMod.LOGGER.warn("No se pudieron contar las misiones sin recoger", e);
            return -1;
        }
    }

    public static void onJoin(ServerPlayer player) {
        NEXT.put(player.getUUID(), System.currentTimeMillis() + FIRST_DELAY_MS);
    }

    public static void onLeave(ServerPlayer player) {
        NEXT.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server, CaricraftServer mod) {
        int minutes = mod.core().config().quests.reminderMinutes;
        if (minutes <= 0 || ++tick % 20 != 0 || !QuestBookInstaller.ftbQuestsLoaded()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            long next = NEXT.computeIfAbsent(player.getUUID(), id -> now + FIRST_DELAY_MS);
            if (now < next) {
                continue;
            }
            NEXT.put(player.getUUID(), now + minutes * 60_000L);
            remind(mod, player, false);
        }
    }

    /**
     * Avisa al jugador si tiene misiones por recoger.
     *
     * @param always si es verdadero, avisa también cuando no hay ninguna (para el comando de prueba)
     * @return misiones por recoger, o -1 si no se puede saber
     */
    public static int remind(CaricraftServer mod, ServerPlayer player, boolean always) {
        int count = unclaimed(player);
        if (count <= 0 && !always) {
            return count;
        }
        if (count <= 0) {
            player.sendSystemMessage(Component.translatable("caricraft.quests.reminder.none").withStyle(ChatFormatting.GRAY));
            return count;
        }
        MutableComponent border = Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD);
        MutableComponent open = Component.translatable("caricraft.quests.reminder.open")
                .withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/ftbquests open_book"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("caricraft.quests.reminder.hover"))));
        player.sendSystemMessage(border);
        player.sendSystemMessage(Component.literal("★ ").withStyle(ChatFormatting.YELLOW)
                .append(Component.translatable("caricraft.quests.reminder.title", count).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.translatable("caricraft.quests.reminder.body").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(" ")).append(open));
        player.sendSystemMessage(border);
        player.displayClientMessage(Component.translatable("caricraft.quests.reminder.actionbar", count).withStyle(ChatFormatting.GOLD), true);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.5f);
        mod.notify(player, true, "caricraft.quests.reminder.toast", List.of(String.valueOf(count)));
        return count;
    }
}
