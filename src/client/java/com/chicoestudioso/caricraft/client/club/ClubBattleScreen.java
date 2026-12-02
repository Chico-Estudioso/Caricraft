package com.chicoestudioso.caricraft.client.club;

import com.chicoestudioso.caricraft.client.cobblemon.PokemonModel;
import com.chicoestudioso.caricraft.client.phone.PhoneText;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Visor de un combate del club: los dos Pokémon en el campo (con sus modelos 3D si hay Cobblemon), sus barras de vida que
 * bajan poco a poco, las Poké Balls de cada equipo y la crónica del combate con colores (muy eficaz, crítico, se debilita…).
 * Se reproduce paso a paso lo que ya decidió el servidor; al final, quién gana y cómo ha ido la apuesta.
 */
public class ClubBattleScreen extends Screen {
    private static final int BG = 0xFF14101C;
    private static final int FIELD = 0xFF241B33;
    private static final int GOLD = 0xFFD4A017;
    private static final int STEP_TICKS = 22;
    private static final int LOG_LINES = 5;

    private final Screen parent;
    private final PhoneSnapshot.ClubReplayView replay;
    private final int[][] hp;
    private final int[] active = {-1, -1};
    private final List<Component> log = new ArrayList<>();
    private int next;
    private int timer;
    private int speed = 1;
    /** Vida que se ve (baja suave hasta la de verdad). */
    private final float[] shownHp = {0, 0};
    /** Golpe reciente para hacer temblar al que lo recibe. */
    private final int[] shake = {0, 0};
    private boolean finished;
    private Button speedButton;

    public ClubBattleScreen(Screen parent, PhoneSnapshot.ClubReplayView replay) {
        super(Component.translatable("caricraft.club.battle.title"));
        this.parent = parent;
        this.replay = replay;
        this.hp = new int[][]{new int[replay.home().size()], new int[replay.away().size()]};
        for (int i = 0; i < replay.home().size(); i++) {
            hp[0][i] = replay.home().get(i).maxHp();
        }
        for (int i = 0; i < replay.away().size(); i++) {
            hp[1][i] = replay.away().get(i).maxHp();
        }
        log.add(Component.translatable("caricraft.club.battle.start", replay.homeName(), replay.awayName(),
                Component.translatable("caricraft.club.rival_club." + replay.awayClub())).withStyle(ChatFormatting.GOLD));
    }

    @Override
    protected void init() {
        int bw = 70;
        int y = height - 26;
        speedButton = addRenderableWidget(Button.builder(speedLabel(), b -> {
            speed = speed >= 4 ? 1 : speed * 2;
            b.setMessage(speedLabel());
        }).bounds(width / 2 - bw - bw / 2 - 6, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("caricraft.club.battle.skip"), b -> skip())
                .bounds(width / 2 - bw / 2, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(width / 2 + bw / 2 + 6, y, bw, 20).build());
    }

    private Component speedLabel() {
        return Component.translatable("caricraft.club.battle.speed", speed);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }


    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ reproducción

    @Override
    public void tick() {
        for (int s = 0; s < 2; s++) {
            if (shake[s] > 0) {
                shake[s]--;
            }
        }
        if (finished) {
            return;
        }
        timer += speed;
        if (timer >= STEP_TICKS || next == 0) {
            timer = 0;
            step(true);
        }
    }

    /** Para el QA: salta al final como el botón «Saltar». */
    public void skipForQa() {
        skip();
    }

    private void skip() {
        while (!finished) {
            step(false);
        }
        for (int s = 0; s < 2; s++) {
            if (active[s] >= 0) {
                shownHp[s] = hp[s][active[s]];
            }
        }
    }

    private PhoneSnapshot.ClubMonView mon(int side, int slot) {
        List<PhoneSnapshot.ClubMonView> team = side == 0 ? replay.home() : replay.away();
        return slot >= 0 && slot < team.size() ? team.get(slot) : null;
    }

    private String trainer(int side) {
        return side == 0 ? replay.homeName() : replay.awayName();
    }

    private void step(boolean sound) {
        if (next >= replay.events().size()) {
            finished = true;
            return;
        }
        PhoneSnapshot.ClubEventView e = replay.events().get(next++);
        PhoneSnapshot.ClubMonView self = mon(e.side(), e.slot());
        Component name = self == null ? Component.literal("?") : ClubText.species(self.species());
        switch (e.kind()) {
            case "SEND" -> {
                active[e.side()] = e.slot();
                shownHp[e.side()] = hp[e.side()][e.slot()];
                log.add(Component.translatable("caricraft.club.battle.send", trainer(e.side()), name).withStyle(sideColor(e.side())));
                play(sound, SoundEvents.ITEM_PICKUP, 1.4F);
            }
            case "MOVE" -> {
                int foe = 1 - e.side();
                if (active[foe] >= 0) {
                    hp[foe][active[foe]] = e.hp();
                    shake[foe] = 8;
                }
                MutableComponent line = Component.translatable("caricraft.club.battle.move", name, ClubText.move(e.move()))
                        .withStyle(sideColor(e.side()));
                line.append(Component.literal(" (-" + e.damage() + ")").withStyle(ChatFormatting.GRAY));
                if (e.crit()) {
                    line.append(Component.translatable("caricraft.club.battle.crit").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
                switch (e.effect()) {
                    case 1 -> line.append(Component.translatable("caricraft.club.battle.super").withStyle(ChatFormatting.YELLOW));
                    case 2 -> line.append(Component.translatable("caricraft.club.battle.weak").withStyle(ChatFormatting.DARK_GRAY));
                    case 3 -> line.append(Component.translatable("caricraft.club.battle.immune").withStyle(ChatFormatting.DARK_GRAY));
                    default -> {
                    }
                }
                log.add(line);
                play(sound, e.effect() == 1 || e.crit() ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F);
            }
            case "MISS" -> {
                log.add(Component.translatable("caricraft.club.battle.miss", name, ClubText.move(e.move())).withStyle(ChatFormatting.GRAY));
                play(sound, SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.0F);
            }
            case "FAINT" -> {
                hp[e.side()][e.slot()] = 0;
                log.add(Component.translatable("caricraft.club.battle.faint", name).withStyle(ChatFormatting.DARK_RED));
                play(sound, SoundEvents.PLAYER_HURT, 0.7F);
            }
            case "END" -> {
                finished = true;
                log.add(Component.translatable("caricraft.club.battle.win", trainer(e.side())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                boolean won = replay.payout() > 0;
                if (replay.bet() > 0) {
                    log.add(won ? Component.translatable("caricraft.club.battle.paid", PhoneText.number(replay.payout()))
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                            : Component.translatable("caricraft.club.battle.lost", PhoneText.number(replay.bet())).withStyle(ChatFormatting.RED));
                }
                if (replay.levelUp()) {
                    log.add(Component.translatable("caricraft.club.battle.level_up", replay.homeName()).withStyle(ChatFormatting.AQUA));
                }
                play(sound, won || (replay.bet() == 0 && e.side() == 0) ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, 1.0F);
            }
            default -> {
            }
        }
    }

    private static ChatFormatting sideColor(int side) {
        return side == 0 ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
    }

    private void play(boolean sound, net.minecraft.sounds.SoundEvent event, float pitch) {
        if (sound && minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, 0.6F));
        }
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, BG);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int fieldTop = 32;
        int logTop = height - 34 - LOG_LINES * 10 - 4;
        int fieldBottom = logTop - 6;
        g.fill(10, fieldTop, width - 10, fieldBottom, FIELD);
        g.fill(width / 2, fieldTop + 6, width / 2 + 1, fieldBottom - 6, 0x40FFFFFF);
        g.fill(10, fieldBottom - 1, width - 10, fieldBottom, GOLD);
        // Título: nombres de los dos entrenadores
        Component title = Component.literal(replay.homeName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(" ").append(Component.translatable("caricraft.club.vs")).append(" ").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(replay.awayName()).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.translatable("caricraft.club.rival_club." + replay.awayClub()).withStyle(ChatFormatting.GRAY),
                width / 2, 19, 0xFFFFFFFF);
        for (int side = 0; side < 2; side++) {
            int cx = side == 0 ? width / 4 : width * 3 / 4;
            drawSide(g, side, cx, fieldTop, fieldBottom, partial);
        }
        // Crónica (las últimas líneas)
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component c : log) {
            lines.addAll(font.split(c, width - 40));
        }
        int from = Math.max(0, lines.size() - LOG_LINES);
        int y = logTop;
        for (int i = from; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 20, y, 0xFFE8E8E8, true);
            y += 10;
        }
        if (finished) {
            Component banner = replay.bet() <= 0 ? Component.translatable("caricraft.club.battle.win", trainer(replay.winner()))
                    : replay.payout() > 0 ? Component.translatable("caricraft.club.battle.paid", PhoneText.number(replay.payout()))
                    : Component.translatable("caricraft.club.battle.lost", PhoneText.number(replay.bet()));
            int bw = font.width(banner) + 20;
            int by = fieldTop + 4;
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.fill(width / 2 - bw / 2, by, width / 2 + bw / 2, by + 16, 0xD0000000);
            g.drawCenteredString(font, banner, width / 2, by + 4, replay.payout() > 0 ? 0xFF7BE07B : replay.bet() > 0 ? 0xFFFF6B6B : GOLD);
            g.pose().popPose();
        }
    }

    private void drawSide(GuiGraphics g, int side, int cx, int fieldTop, int fieldBottom, float partial) {
        int slot = active[side];
        PhoneSnapshot.ClubMonView mon = mon(side, slot);
        List<PhoneSnapshot.ClubMonView> team = side == 0 ? replay.home() : replay.away();
        // Poké Balls del equipo: llenas las que siguen en pie
        int ballsX = cx - team.size() * 6;
        for (int i = 0; i < team.size(); i++) {
            int color = hp[side][i] > 0 ? (side == 0 ? 0xFF4FC3F7 : 0xFFE57373) : 0xFF555555;
            g.fill(ballsX + i * 12, fieldTop + 5, ballsX + i * 12 + 8, fieldTop + 13, color);
        }
        if (mon == null) {
            return;
        }
        int infoTop = fieldBottom - 30;
        int modelTop = fieldTop + 16;
        int size = Math.max(30, infoTop - modelTop);
        int dx = shake[side] > 0 ? (shake[side] % 2 == 0 ? 3 : -3) : 0;
        boolean fainted = hp[side][slot] <= 0;
        if (!fainted) {
            float yaw = side == 0 ? 35F : -35F;
            if (!PokemonModel.draw(g, "club" + replay.id() + "_" + side + "_" + slot, mon.species(), Set.of(), cx + dx, modelTop, size, yaw,
                    partial)) {
                g.drawCenteredString(font, ClubText.species(mon.species()), cx + dx, modelTop + size / 2, 0xFFFFFFFF);
            }
        } else {
            g.drawCenteredString(font, Component.translatable("caricraft.club.battle.fainted_short"), cx, modelTop + size / 2, 0xFF888888);
        }
        // Nombre, nivel y tipos; debajo, la vida
        MutableComponent name = ClubText.species(mon.species()).copy().append(Component.translatable("caricraft.club.level", mon.level())
                .withStyle(ChatFormatting.GRAY));
        for (String type : mon.types()) {
            name.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY)).append(ClubText.type(type));
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.drawCenteredString(font, name, cx, infoTop + 2, fainted ? 0xFF888888 : 0xFFFFFFFF);
        float target = hp[side][slot];
        shownHp[side] += (target - shownHp[side]) * 0.15F;
        if (Math.abs(shownHp[side] - target) < 0.5F) {
            shownHp[side] = target;
        }
        float frac = mon.maxHp() <= 0 ? 0 : Math.max(0, Math.min(1, shownHp[side] / mon.maxHp()));
        int barW = Math.min(110, width / 2 - 70);
        int bx = cx - barW / 2;
        int by = infoTop + 14;
        g.fill(bx - 1, by - 1, bx + barW + 1, by + 6, 0xFF000000);
        g.fill(bx, by, bx + barW, by + 5, 0xFF3A3A3A);
        int color = frac > 0.5F ? 0xFF4CAF50 : frac > 0.2F ? 0xFFFFC107 : 0xFFF44336;
        g.fill(bx, by, bx + Math.round(barW * frac), by + 5, color);
        g.drawString(font, Math.round(shownHp[side]) + "/" + mon.maxHp(), bx + barW + 5, by - 1, 0xFFCCCCCC, true);
        g.pose().popPose();
    }
}
