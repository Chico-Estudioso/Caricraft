package com.chicoestudioso.caricraft.client.apricorn;

import com.chicoestudioso.caricraft.core.apricorn.PickArea;
import com.chicoestudioso.caricraft.item.ApricornPickerItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Con el Recogebonguris en la mano y mirando un árbol de bonguri, recuadra los bonguris maduros que cogería el clic
 * (los mismos que elige el servidor: los dos usan {@link ApricornPickerItem#targets}). Agachado, solo el que se mira.
 */
public final class ApricornPickerPreview {
    private static final int REFRESH_TICKS = 5;

    private static BlockPos lastHit;
    private static boolean lastSingle;
    private static long lastAt;
    private static List<BlockPos> lastTargets = List.of();

    private ApricornPickerPreview() {
    }

    public static void register() {
        WorldRenderEvents.LAST.register(ApricornPickerPreview::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof ApricornPickerItem)) {
            return;
        }
        HitResult picked = mc.hitResult;
        if (!(picked instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !ApricornPickerItem.isApricornTree(mc.level.getBlockState(hit.getBlockPos()))) {
            return;
        }
        PoseStack pose = context.matrixStack();
        if (pose == null) {
            return;
        }
        boolean single = mc.player.isSecondaryUseActive();
        long now = mc.level.getGameTime();
        // Mirar la zona entera son unos 2.000 bloques: no en cada fotograma.
        if (!hit.getBlockPos().equals(lastHit) || single != lastSingle || now - lastAt >= REFRESH_TICKS || now < lastAt) {
            lastHit = hit.getBlockPos().immutable();
            lastSingle = single;
            lastAt = now;
            int limit = PickArea.limit(stack.getMaxDamage() - stack.getDamageValue(), mc.player.hasInfiniteMaterials());
            lastTargets = ApricornPickerItem.targets(mc.level, hit.getBlockPos(), single, limit);
        }
        if (lastTargets.isEmpty()) {
            return;
        }
        Vec3 cam = context.camera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        boolean cooling = !single && mc.player.getCooldowns().isOnCooldown(stack.getItem());
        float alpha = cooling ? 0.35f : 0.95f;
        for (BlockPos pos : lastTargets) {
            // El bonguri ocupa el centro de abajo del bloque: un recuadro algo más pequeño que el bloque.
            AABB box = new AABB(pos.getX() + 0.22, pos.getY() + 0.1, pos.getZ() + 0.22, pos.getX() + 0.78, pos.getY() + 0.82, pos.getZ() + 0.78);
            LevelRenderer.renderLineBox(pose, lines, box, 1.0f, 0.62f, 0.18f, alpha);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
