package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes;
import com.chicoestudioso.caricraft.item.GadgetData;
import com.chicoestudioso.caricraft.item.GadgetItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Vista previa de los gadgets: recuadros de los bloques que va a tocar (con la misma forma que calcula el servidor, porque
 * las dos partes usan {@link GadgetShapes}), la zona a copiar y la caja donde se pegará la plantilla.
 */
public final class GadgetPreview {
    private static final int MAX_BOXES = 1500;

    private GadgetPreview() {
    }

    public static void register() {
        WorldRenderEvents.LAST.register(GadgetPreview::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        ItemStack stack = ItemStack.EMPTY;
        for (InteractionHand hand : InteractionHand.values()) {
            if (mc.player.getItemInHand(hand).getItem() instanceof GadgetItem) {
                stack = mc.player.getItemInHand(hand);
                break;
            }
        }
        if (stack.isEmpty()) {
            return;
        }
        GadgetKind kind = ((GadgetItem) stack.getItem()).kind();
        GadgetSettings settings = GadgetData.settings(stack, kind);
        // El mismo rayo que el servidor: hasta el alcance de los gadgets, no solo el de la mano.
        HitResult picked = mc.player.pick(com.chicoestudioso.caricraft.core.gadget.GadgetRules.RANGE, 1.0F, false);
        BlockHitResult hit = picked instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? b : null;

        PoseStack pose = context.matrixStack();
        if (pose == null) {
            return;
        }
        Vec3 cam = context.camera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        if (kind == GadgetKind.COPY_PASTE) {
            copyPaste(pose, lines, mc.level, stack, settings, hit);
        } else if (hit != null) {
            shape(pose, lines, mc, kind, settings, hit);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /** Lo que decide la forma: si no cambia, se reutilizan los recuadros (y se rehacen igualmente cada pocos ticks). */
    private record Key(GadgetKind kind, GadgetSettings settings, BlockPos hit, Direction face, BlockPos player, Direction facing) {
    }

    private static final int REFRESH_TICKS = 5;
    private static Key lastKey;
    private static long lastAt;
    private static List<AABB> lastBoxes = List.of();

    private static void shape(PoseStack pose, VertexConsumer lines, Minecraft mc, GadgetKind kind, GadgetSettings settings, BlockHitResult hit) {
        // Calcular la forma consulta muchos bloques (relleno de las superficies): no en cada fotograma.
        Key key = new Key(kind, settings, hit.getBlockPos(), hit.getDirection(), mc.player.blockPosition(), mc.player.getDirection());
        long now = mc.level.getGameTime();
        if (!key.equals(lastKey) || now - lastAt >= REFRESH_TICKS || now < lastAt) {
            lastKey = key;
            lastAt = now;
            lastBoxes = boxes(mc, kind, settings, hit);
        }
        float r, g, b;
        switch (kind) {
            case EXCHANGING -> { r = 0.98f; g = 0.75f; b = 0.24f; }
            case DESTRUCTION -> { r = 0.95f; g = 0.30f; b = 0.25f; }
            default -> { r = 0.18f; g = 0.85f; b = 0.80f; }
        }
        for (AABB box : lastBoxes) {
            LevelRenderer.renderLineBox(pose, lines, box, r, g, b, 0.9f);
        }
    }

    private static List<AABB> boxes(Minecraft mc, GadgetKind kind, GadgetSettings settings, BlockHitResult hit) {
        ClientLevel level = mc.level;
        BlockPos hp = hit.getBlockPos();
        GadgetShapes.Context ctx = new GadgetShapes.Context(new GadgetShapes.Pos(hp.getX(), hp.getY(), hp.getZ()),
                GadgetShapes.Dir.byName(hit.getDirection().getName()),
                new GadgetShapes.Pos(mc.player.blockPosition().getX(), mc.player.blockPosition().getY(), mc.player.blockPosition().getZ()),
                GadgetShapes.Dir.byName(mc.player.getDirection().getName()), settings);
        List<GadgetShapes.Pos> shape = GadgetShapes.positions(kind, ctx, new GadgetShapes.BlockQuery() {
            @Override
            public boolean free(GadgetShapes.Pos p) {
                return level.getBlockState(new BlockPos(p.x(), p.y(), p.z())).canBeReplaced();
            }

            @Override
            public boolean same(GadgetShapes.Pos a, GadgetShapes.Pos b) {
                return level.getBlockState(new BlockPos(a.x(), a.y(), a.z())).getBlock()
                        == level.getBlockState(new BlockPos(b.x(), b.y(), b.z())).getBlock();
            }
        });
        List<AABB> boxes = new java.util.ArrayList<>();
        int drawn = 0;
        for (GadgetShapes.Pos p : shape) {
            if (drawn++ >= MAX_BOXES) {
                break;
            }
            BlockPos bp = new BlockPos(p.x(), p.y(), p.z());
            BlockState state = level.getBlockState(bp);
            boolean ok = kind == GadgetKind.BUILDING ? state.canBeReplaced() : !state.isAir();
            if (ok) {
                boxes.add(new AABB(bp).inflate(0.004));
            }
        }
        return boxes;
    }

    private static void copyPaste(PoseStack pose, VertexConsumer lines, ClientLevel level, ItemStack stack, GadgetSettings settings,
                                  BlockHitResult hit) {
        String dim = level.dimension().location().toString();
        if (settings.mode() == GadgetMode.COPY) {
            BlockPos a = dim.equals(GadgetData.cornerDimension(stack)) ? GadgetData.corner(stack, 1) : null;
            BlockPos b = dim.equals(GadgetData.cornerDimension(stack)) ? GadgetData.corner(stack, 2) : null;
            if (a == null && b == null) {
                if (hit != null) {
                    LevelRenderer.renderLineBox(pose, lines, new AABB(hit.getBlockPos()).inflate(0.004), 0.6f, 0.45f, 0.95f, 0.9f);
                }
                return;
            }
            BlockPos first = a != null ? a : b;
            BlockPos second = a != null && b != null ? b : hit != null ? hit.getBlockPos() : first;
            AABB box = new AABB(Vec3.atLowerCornerOf(first), Vec3.atLowerCornerOf(first).add(1, 1, 1))
                    .minmax(new AABB(second)).inflate(0.004);
            LevelRenderer.renderLineBox(pose, lines, box, 0.6f, 0.45f, 0.95f, 1f);
            return;
        }
        int[] info = GadgetData.templateInfo(stack);
        if (info.length == 0 || hit == null) {
            return;
        }
        int w = settings.rotation() % 2 == 0 ? info[0] : info[2];
        int d = settings.rotation() % 2 == 0 ? info[2] : info[0];
        Direction face = hit.getDirection();
        BlockPos anchor = hit.getBlockPos().relative(face);
        BlockPos origin = anchor.offset(-(w / 2), 0, -(d / 2));
        AABB box = new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + w, origin.getY() + info[1], origin.getZ() + d)
                .inflate(0.004);
        LevelRenderer.renderLineBox(pose, lines, box, 0.6f, 0.45f, 0.95f, 1f);
    }
}
