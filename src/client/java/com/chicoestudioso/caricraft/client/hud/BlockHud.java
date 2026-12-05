package com.chicoestudioso.caricraft.client.hud;

import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.core.hud.EnergyFormat;
import com.chicoestudioso.caricraft.network.HudInfoPayload;
import com.chicoestudioso.caricraft.network.HudProbePayload;
import com.chicoestudioso.caricraft.network.HudStatePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * HUD de bloques de Caricraft (al estilo de Jade o WAILA): arriba en el centro, el bloque que se mira con su icono, su
 * nombre y el mod del que viene; en los cultivos, cuánto les falta; y en lo que tiene energía (generadores, baterías,
 * máquinas, cables y bloques de otros mods), cuánta guarda, cuánta genera y cuánta pasa; en el Recolector del rancho, sus
 * ranchos, sus Pokémon y lo lleno que está, y en cada rancho de Cobblemon, a qué Recolector va. Nada del contenido de
 * cofres ni de entidades.
 * Cada jugador lo enciende o apaga en los Ajustes del CariPhone.
 */
public final class BlockHud {
    /** Ticks entre dos preguntas al servidor por el mismo bloque. */
    private static final int PROBE_EVERY = 5;
    /** Si el servidor no contesta en este tiempo, la energía deja de enseñarse. */
    private static final int STALE_TICKS = 30;
    private static final int BAR_WIDTH = 120;
    private static final int PAD = 5;

    private static boolean enabled;
    private static BlockPos target;
    private static int sinceSend = Integer.MAX_VALUE / 2;
    private static int sinceInfo = Integer.MAX_VALUE / 2;
    private static HudInfoPayload info;
    private static final Map<String, String> MOD_NAMES = new HashMap<>();
    /** Icono, nombre y mod del último bloque dibujado (no cambian mientras se mira el mismo). */
    private static BlockState cachedState;
    private static BlockPos cachedPos;
    private static ItemStack cachedIcon = ItemStack.EMPTY;
    private static Component cachedName;
    private static Component cachedMod;

    private BlockHud() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(HudStatePayload.TYPE, (payload, context) -> setEnabled(payload.enabled()));
        ClientPlayNetworking.registerGlobalReceiver(HudInfoPayload.TYPE, (payload, context) -> accept(payload));
        ClientTickEvents.END_CLIENT_TICK.register(BlockHud::tick);
        HudRenderCallback.EVENT.register(BlockHud::render);
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            target = null;
            info = null;
        }
    }

    public static boolean enabled() {
        return enabled;
    }

    /** Lo último que ha contado el servidor del bloque mirado ({@code null} si nada); para las pruebas automáticas. */
    public static HudInfoPayload info() {
        return info;
    }

    public static void clear() {
        setEnabled(false);
        cachedState = null;
        cachedPos = null;
        cachedIcon = ItemStack.EMPTY;
    }

    private static void accept(HudInfoPayload payload) {
        if (target != null && target.equals(payload.pos())) {
            info = payload.kind() == HudInfoPayload.NONE ? null : payload;
            sinceInfo = 0;
        }
    }

    private static void tick(Minecraft minecraft) {
        if (!enabled || minecraft.level == null || minecraft.player == null) {
            target = null;
            info = null;
            return;
        }
        sinceSend++;
        sinceInfo++;
        BlockPos pos = null;
        int face = 0;
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && !minecraft.level.getBlockState(hit.getBlockPos()).isAir()) {
            pos = hit.getBlockPos().immutable();
            face = hit.getDirection().get3DDataValue();
        }
        if (!Objects.equals(pos, target)) {
            target = pos;
            info = null;
            sinceSend = Integer.MAX_VALUE / 2;
        }
        if (target != null && sinceSend >= PROBE_EVERY && mayHaveEnergy(minecraft.level, target)
                && ClientPlayNetworking.canSend(HudProbePayload.TYPE)) {
            ClientPlayNetworking.send(new HudProbePayload(target, face));
            sinceSend = 0;
        }
        if (info != null && sinceInfo > STALE_TICKS) {
            info = null;
        }
    }

    /** Solo se pregunta por bloques con datos propios (máquinas, baterías…) y por los cables: el resto no tiene energía. */
    private static boolean mayHaveEnergy(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) != null || level.getBlockState(pos).getBlock() instanceof CableBlock;
    }

    // ================================================================ dibujo

    /** Una línea del panel: texto o barra con texto encima. */
    private record Line(Component text, int color, float bar, int barColor) {
        static Line text(Component text, int color) {
            return new Line(text, color, -1, 0);
        }

        static Line bar(Component text, float fill, int color) {
            return new Line(text, 0xFFFFFFFF, Math.max(0, Math.min(1, fill)), color);
        }

        boolean isBar() {
            return bar >= 0;
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!enabled || target == null || minecraft.level == null || minecraft.options.hideGui || minecraft.screen != null
                || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        BlockState state = minecraft.level.getBlockState(target);
        if (state.isAir()) {
            return;
        }
        Font font = minecraft.font;
        if (state != cachedState || !target.equals(cachedPos)) {
            Block block = state.getBlock();
            try {
                cachedIcon = block.getCloneItemStack(minecraft.level, target, state);
            } catch (RuntimeException e) {
                cachedIcon = new ItemStack(block);
            }
            cachedName = block.getName().copy().withStyle(ChatFormatting.WHITE);
            cachedMod = Component.literal(modName(BuiltInRegistries.BLOCK.getKey(block).getNamespace()))
                    .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC);
            cachedState = state;
            cachedPos = target;
        }
        ItemStack icon = cachedIcon;
        Component name = cachedName;
        Component mod = cachedMod;
        List<Line> lines = new ArrayList<>();
        growth(state, lines);
        if (info != null) {
            if (info.kind() == HudInfoPayload.RANCH || info.kind() == HudInfoPayload.PASTURE) {
                ranch(info, lines);
            } else {
                energy(info, decimal(minecraft), lines);
            }
        }

        int iconSpace = icon.isEmpty() ? 0 : 20;
        int textWidth = Math.max(font.width(name), font.width(mod));
        for (Line line : lines) {
            textWidth = Math.max(textWidth, line.isBar() ? Math.max(BAR_WIDTH, font.width(line.text()) + 8) : font.width(line.text()));
        }
        int width = PAD * 2 + iconSpace + textWidth;
        int height = PAD * 2 + 20 + lines.size() * 11;
        int x = (graphics.guiWidth() - width) / 2;
        int y = topOffset(minecraft);

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(x + 1, y, x + width - 1, y + height, 0xE81E2230);
        graphics.fill(x, y + 1, x + width, y + height - 1, 0xE81E2230);
        graphics.fill(x + 1, y, x + width - 1, y + 1, 0xFF2EC4B6);
        if (!icon.isEmpty()) {
            graphics.renderItem(icon, x + PAD, y + PAD + 2);
        }
        int tx = x + PAD + iconSpace;
        int ty = y + PAD;
        graphics.drawString(font, name, tx, ty, 0xFFFFFFFF);
        ty += 10;
        for (Line line : lines) {
            if (line.isBar()) {
                int bw = textWidth;
                graphics.fill(tx, ty, tx + bw, ty + 10, 0xFF0E1018);
                graphics.fill(tx + 1, ty + 1, tx + 1 + Math.round((bw - 2) * line.bar()), ty + 9, line.barColor());
                graphics.drawString(font, line.text(), tx + (bw - font.width(line.text())) / 2, ty + 1, 0xFFFFFFFF);
            } else {
                graphics.drawString(font, line.text(), tx, ty, line.color());
            }
            ty += 11;
        }
        graphics.drawString(font, mod, tx, ty, 0xFF5577FF);
        graphics.pose().popPose();
    }

    /** Debajo de las barras de jefe, si hay alguna. */
    private static int topOffset(Minecraft minecraft) {
        int bars = ((com.chicoestudioso.caricraft.client.mixin.BossHealthOverlayAccessor) minecraft.gui.getBossOverlay())
                .caricraft$events().size();
        return bars == 0 ? 4 : Math.min(4 + 19 * bars, 4 + 19 * 3);
    }

    /** Cultivos: cuánto han crecido (solo los que de verdad crecen por edades; la caña o el cactus no). */
    private static void growth(BlockState state, List<Line> lines) {
        Block block = state.getBlock();
        if (!(block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock
                || block instanceof CocoaBlock || block instanceof SweetBerryBushBlock || block instanceof PitcherCropBlock)) {
            return;
        }
        int age = -1;
        int max = 0;
        if (block instanceof CropBlock crop) {
            age = crop.getAge(state);
            max = crop.getMaxAge();
        } else {
            for (Property<?> property : state.getProperties()) {
                if (property instanceof IntegerProperty integer && "age".equals(property.getName())) {
                    age = state.getValue(integer);
                    max = integer.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                    break;
                }
            }
        }
        if (age < 0 || max <= 0) {
            return;
        }
        if (age >= max) {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.mature"), 0xFF7CDB6A));
        } else {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.growth", age * 100 / max), 0xFFE8EAF2));
        }
    }

    private static void energy(HudInfoPayload info, char decimal, List<Line> lines) {
        String amount = EnergyFormat.compact(info.amount(), decimal);
        String capacity = EnergyFormat.compact(info.capacity(), decimal);
        float fill = info.capacity() > 0 ? info.amount() / (float) info.capacity() : 0;
        Component stored = Component.translatable("caricraft.blockhud.stored", amount, capacity);
        switch (info.kind()) {
            case HudInfoPayload.GENERATOR -> {
                lines.add(info.rate() > 0
                        ? Line.text(Component.translatable("caricraft.blockhud.generating", EnergyFormat.compact(info.rate(), decimal)), 0xFF7CDB6A)
                        : Line.text(Component.translatable("caricraft.blockhud.idle"), 0xFF9AA0B4));
                lines.add(Line.bar(stored, fill, 0xFFC9971C));
            }
            case HudInfoPayload.BATTERY -> {
                lines.add(Line.bar(stored, fill, 0xFF2EC4B6));
                net(info, decimal, true, lines);
                lines.add(Line.text(Component.translatable("caricraft.blockhud.battery_io", EnergyFormat.compact(info.max(), decimal)), 0xFF9AA0B4));
            }
            case HudInfoPayload.CABLE -> {
                lines.add(Line.text(Component.translatable("caricraft.blockhud.cable_flow"), 0xFFE8EAF2));
                float flow = info.max() > 0 ? info.rate() / (float) info.max() : 0;
                lines.add(Line.bar(Component.translatable("caricraft.blockhud.per_tick_of", EnergyFormat.compact(info.rate(), decimal),
                        EnergyFormat.compact(info.max(), decimal)), flow, 0xFF4CC9F0));
                lines.add(Line.text(Component.translatable("caricraft.blockhud.cable_network", info.extra()), 0xFF9AA0B4));
            }
            default -> {
                lines.add(Line.bar(stored, fill, info.kind() == HudInfoPayload.MACHINE ? 0xFF3A86FF : 0xFFB8323A));
                net(info, decimal, false, lines);
            }
        }
        detail(info.detail(), lines);
    }

    /** Recolector del rancho (ranchos, Pokémon y lo lleno que está) o rancho de Cobblemon (a qué Recolector va). */
    private static void ranch(HudInfoPayload info, List<Line> lines) {
        if (info.kind() == HudInfoPayload.RANCH) {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.ranch_links", info.rate(), info.max(), info.extra()), 0xFFE8EAF2));
            float fill = info.capacity() > 0 ? info.amount() / (float) info.capacity() : 0;
            boolean full = info.net() > 0;
            lines.add(Line.bar(full ? Component.translatable("caricraft.blockhud.ranch_full")
                            : Component.translatable("caricraft.blockhud.ranch_fill",
                            com.chicoestudioso.caricraft.core.ranch.RanchMath.fillPercent((int) info.amount(), (int) info.capacity())),
                    full ? 1 : fill, full ? 0xFFB8323A : 0xFF7CDB6A));
        } else {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.pasture_pokemon", info.extra()), 0xFFE8EAF2));
        }
        detail(info.detail(), lines);
    }

    /** Dato extra de la máquina (altura del aerogenerador, líneas del horno…), partido en líneas por « · ». */
    private static void detail(HudInfoPayload.Detail detail, List<Line> lines) {
        if (detail.isEmpty() || !detail.key().startsWith("caricraft.")) {
            return;
        }
        String text = Component.translatable(detail.key(), detail.args().toArray()).getString();
        for (String part : text.split(" · ")) {
            if (!part.isBlank()) {
                lines.add(Line.text(Component.literal(part.strip()), 0xFF8FD8E8));
            }
        }
    }

    /** Lo que entra o sale por tick (cuando ya se sabe). */
    private static void net(HudInfoPayload info, char decimal, boolean battery, List<Line> lines) {
        if (!info.hasNet()) {
            return;
        }
        if (info.net() > 0) {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.charging", EnergyFormat.compact(info.net(), decimal)), 0xFF7CDB6A));
        } else if (info.net() < 0) {
            lines.add(Line.text(Component.translatable(battery ? "caricraft.blockhud.discharging" : "caricraft.blockhud.using",
                    EnergyFormat.compact(-info.net(), decimal)), 0xFFF4A261));
        } else {
            lines.add(Line.text(Component.translatable("caricraft.blockhud.steady"), 0xFF9AA0B4));
        }
    }

    /** Separador decimal según el idioma del juego. */
    private static char decimal(Minecraft minecraft) {
        String code = minecraft.getLanguageManager().getSelected();
        return code.startsWith("en") || code.startsWith("zh") || code.startsWith("ja") || code.startsWith("ko") ? '.' : ',';
    }

    private static String modName(String namespace) {
        return MOD_NAMES.computeIfAbsent(namespace, ns -> "minecraft".equals(ns) ? "Minecraft"
                : FabricLoader.getInstance().getModContainer(ns).map(c -> c.getMetadata().getName()).orElse(ns));
    }
}
