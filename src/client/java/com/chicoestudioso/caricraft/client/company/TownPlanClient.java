package com.chicoestudioso.caricraft.client.company;

import com.chicoestudioso.caricraft.core.company.BuildingPlan;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.network.TownPlanPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Cliente del planificador de construcciones: guarda lo último que ha mandado el servidor, dibuja la zona y los bloques
 * que cuentan (a través de las paredes, para encontrarlos) y, con el CariPhone cerrado, una lista corta de requisitos
 * arriba a la izquierda.
 */
public final class TownPlanClient {
    /** Colores de los grupos que se enseñan (por su índice en {@link BuildingPlan#groups(BuildingType)}). */
    private static final int[] GROUP_COLORS = {0x4FC3F7, 0xFFD54F, 0xBA68C8, 0xFF8A65, 0x81C784, 0xF06292, 0x4DB6AC, 0xDCE775};
    private static final int EXCESS = 0xFF7043;
    private static final int HUD_W = 220;

    private static TownPlanPayload current = TownPlanPayload.CLOSED;

    private TownPlanClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(TownPlanPayload.TYPE, (payload, context) -> current = payload);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> current = TownPlanPayload.CLOSED);
        WorldRenderEvents.LAST.register(TownPlanClient::renderWorld);
        HudRenderCallback.EVENT.register(TownPlanClient::renderHud);
    }

    /** El plan abierto (inactivo si no hay ninguno). */
    public static TownPlanPayload current() {
        return current;
    }

    public static boolean active() {
        return current.active();
    }

    /** Color de un grupo (RGB). */
    public static int color(int group) {
        return GROUP_COLORS[Math.floorMod(group, GROUP_COLORS.length)];
    }

    /** Color del grupo de un requisito del plan abierto (RGB). */
    public static int colorOf(String group) {
        BuildingType type = BuildingType.byId(current.building());
        return type == null ? 0xFFFFFF : color(BuildingPlan.groups(type).indexOf(group));
    }

    // ---------------------------------------------------------------- mundo

    private static void renderWorld(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        TownPlanPayload plan = current;
        if (!plan.active() || mc.player == null || mc.level == null || mc.options.hideGui
                || !mc.level.dimension().location().toString().equals(plan.dimension())) {
            return;
        }
        BuildingType type = BuildingType.byId(plan.building());
        PoseStack pose = context.matrixStack();
        if (type == null || pose == null) {
            return;
        }
        Vec3 cam = context.camera().getPosition();
        BlockPos c = plan.center();
        int radius = type.radius(plan.size());
        int half = radius / 2;
        boolean ready = plan.has(TownPlanPayload.READY) && plan.has(TownPlanPayload.IN_VILLAGE);

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(2.0F);

        // La zona: con la profundidad normal (es grande y tapa poco).
        BufferBuilder zone = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        AABB box = new AABB(c.getX() - radius, c.getY() - half, c.getZ() - radius, c.getX() + radius + 1, c.getY() + half + 1,
                c.getZ() + radius + 1);
        float[] zc = rgb(ready ? 0x66BB6A : 0xFFCA28);
        LevelRenderer.renderLineBox(pose, zone, box, zc[0], zc[1], zc[2], 0.9F);
        // El centro.
        LevelRenderer.renderLineBox(pose, zone, new AABB(c).inflate(0.02), 1.0F, 1.0F, 1.0F, 1.0F);
        // Hasta dónde cuenta el máximo, si se pasa.
        if (plan.cap() >= 0 && plan.total() > plan.cap()) {
            int r = plan.ring();
            float[] ec = rgb(EXCESS);
            LevelRenderer.renderLineBox(pose, zone, new AABB(c.getX() - r, c.getY() - half, c.getZ() - r, c.getX() + r + 1,
                    c.getY() + half + 1, c.getZ() + r + 1), ec[0], ec[1], ec[2], 0.7F);
        }
        draw(zone);

        // Los bloques que cuentan: a través de las paredes.
        if (!plan.marks().isEmpty()) {
            RenderSystem.disableDepthTest();
            BufferBuilder marks = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
            for (int mark : plan.marks()) {
                BlockPos p = c.offset(TownPlanPayload.markDx(mark), TownPlanPayload.markDy(mark), TownPlanPayload.markDz(mark));
                float[] mc2 = rgb(TownPlanPayload.markExcess(mark) ? EXCESS : color(TownPlanPayload.markGroup(mark)));
                LevelRenderer.renderLineBox(pose, marks, new AABB(p).inflate(0.03), mc2[0], mc2[1], mc2[2], 0.95F);
            }
            draw(marks);
            RenderSystem.enableDepthTest();
        }
        RenderSystem.lineWidth(1.0F);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void draw(BufferBuilder buffer) {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static float[] rgb(int color) {
        return new float[]{((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F};
    }

    // ---------------------------------------------------------------- HUD

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        TownPlanPayload plan = current;
        if (!plan.active() || mc.player == null || mc.options.hideGui || mc.screen != null || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = mc.font;
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("caricraft.plan.hud_title", Component.translatable("caricraft.building." + plan.building()))
                .withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE));
        lines.add(status(plan, true));
        for (TownPlanPayload.Need need : plan.needs()) {
            lines.add(needLine(plan, need, mc.player.blockPosition(), true));
        }
        if (plan.cap() >= 0 || plan.total() > 0) {
            lines.add(capacityLine(plan, true));
        }
        // Arriba a la izquierda, sin llegar al centro (donde va el HUD del bloque mirado): lo que no cabe, en otra línea.
        int maxText = Math.max(80, Math.min(HUD_W, graphics.guiWidth() / 2 - 74)) - 10;
        List<net.minecraft.util.FormattedCharSequence> rows = new java.util.ArrayList<>();
        int width = 0;
        for (Component line : lines) {
            for (net.minecraft.util.FormattedCharSequence row : font.split(line, maxText)) {
                rows.add(row);
                width = Math.max(width, font.width(row));
            }
        }
        width += 10;
        int h = 6 + rows.size() * 10;
        int x = 4;
        int y = 4;
        graphics.fill(x, y, x + width, y + h, 0xC01E2230);
        graphics.fill(x, y, x + 2, y + h, plan.has(TownPlanPayload.READY) && plan.has(TownPlanPayload.IN_VILLAGE) ? 0xFF66BB6A : 0xFFFFCA28);
        int ty = y + 4;
        for (net.minecraft.util.FormattedCharSequence row : rows) {
            graphics.drawString(font, row, x + 6, ty, 0xFFFFFFFF, true);
            ty += 10;
        }
    }

    /**
     * Estado del plan en una línea (si se puede declarar o qué lo impide).
     *
     * @param hud colores para fondo oscuro (HUD) o claro (CariPhone)
     */
    public static Component status(TownPlanPayload plan, boolean hud) {
        ChatFormatting good = hud ? ChatFormatting.GREEN : ChatFormatting.DARK_GREEN;
        ChatFormatting warn = hud ? ChatFormatting.YELLOW : ChatFormatting.GOLD;
        if (!plan.has(TownPlanPayload.LOADED)) {
            return Component.translatable("caricraft.plan.unloaded").withStyle(ChatFormatting.RED);
        }
        if (!plan.has(TownPlanPayload.IN_VILLAGE)) {
            return Component.translatable("caricraft.plan.outside").withStyle(ChatFormatting.RED);
        }
        if (plan.has(TownPlanPayload.NO_COBBLEMON)) {
            return Component.translatable("caricraft.result.town_build_cobblemon").withStyle(ChatFormatting.RED);
        }
        boolean ready = plan.has(TownPlanPayload.READY);
        if (!plan.key().isEmpty()) {
            return Component.translatable(ready ? "caricraft.plan.existing_ok" : "caricraft.plan.existing_ruined")
                    .withStyle(ready ? good : ChatFormatting.RED);
        }
        return Component.translatable(ready ? (plan.following() ? "caricraft.plan.ready_follow" : "caricraft.plan.ready")
                : (plan.following() ? "caricraft.plan.missing_follow" : "caricraft.plan.missing")).withStyle(ready ? good : warn);
    }

    /** Un requisito: ✔/✘, nombre, lo que hay y a qué distancia está lo más cercano (visto desde {@code from}). */
    public static MutableComponent needLine(TownPlanPayload plan, TownPlanPayload.Need need, BlockPos from, boolean hud) {
        MutableComponent name = Component.translatable("caricraft.plan.need", Component.translatable("caricraft.plan.group." + need.group()),
                need.have(), need.need());
        if (hud) {
            name.withStyle(ChatFormatting.WHITE);
        }
        MutableComponent line = Component.literal(need.ok() ? "✔ " : "✘ ")
                .withStyle(need.ok() ? (hud ? ChatFormatting.GREEN : ChatFormatting.DARK_GREEN) : ChatFormatting.RED).append(name);
        if (need.found()) {
            line.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(where(plan, need, from, hud).copy().withStyle(hud ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
        return line;
    }

    /** Dónde está lo más cercano de un requisito visto desde una posición: «a 5 m al NE ↑2» (en el HUD, «5 m NE ↑2»). */
    public static Component where(TownPlanPayload plan, TownPlanPayload.Need need, BlockPos from, boolean hud) {
        BlockPos target = plan.center().offset(need.dx(), need.dy(), need.dz());
        int dx = target.getX() - from.getX();
        int dy = target.getY() - from.getY();
        int dz = target.getZ() - from.getZ();
        int distance = (int) Math.round(Math.sqrt(dx * (double) dx + dz * (double) dz));
        String dir = BuildingPlan.direction(dx, dz);
        String height = dy > 0 ? " ↑" + dy : dy < 0 ? " ↓" + (-dy) : "";
        if ("here".equals(dir)) {
            return Component.translatable("caricraft.plan.where_here", height);
        }
        return Component.translatable(hud ? "caricraft.plan.where_short" : "caricraft.plan.where", distance,
                Component.translatable("caricraft.plan.dir." + dir), height);
    }

    /** La capacidad: lo que cuenta de su máximo y lo que sobra. */
    public static Component capacityLine(TownPlanPayload plan, boolean hud) {
        Component what = Component.translatable("caricraft.manage.capacity." + plan.building());
        ChatFormatting color = hud ? ChatFormatting.AQUA : ChatFormatting.DARK_AQUA;
        if (hud) {
            // Corta: «Capacidad 79/80 (+88 fuera)».
            String max = plan.cap() < 0 ? "" : "/" + plan.cap();
            Component line = Component.translatable("caricraft.plan.capacity_short", plan.counted() + max);
            return plan.cap() >= 0 && plan.total() > plan.cap()
                    ? line.copy().append(Component.translatable("caricraft.plan.capacity_short_over", plan.total() - plan.counted()))
                    .withStyle(ChatFormatting.GOLD)
                    : line.copy().withStyle(color);
        }
        if (plan.cap() < 0) {
            return Component.translatable("caricraft.plan.capacity_free", what, plan.total()).withStyle(color);
        }
        if (plan.total() > plan.cap()) {
            return Component.translatable("caricraft.plan.capacity_over", what, plan.counted(), plan.cap(), plan.total() - plan.counted())
                    .withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("caricraft.plan.capacity", what, plan.counted(), plan.cap()).withStyle(color);
    }
}
