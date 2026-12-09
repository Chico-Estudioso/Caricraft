package com.chicoestudioso.caricraft.client.belt;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.item.ToolBeltData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * El cinturón puesto, dibujado en la cintura del jugador (por encima de la armadura que lleve) con las dos primeras
 * herramientas colgando a los lados. Lo ven todos: el cinturón puesto viaja a los clientes con el jugador.
 */
public class ToolBeltLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = CaricraftConstants.id("textures/entity/tool_belt.png");
    /** Grosor extra según lo que lleve: nada, pantalones o peto (para quedar por encima). */
    private static final float[] INFLATE = {0.3F, 0.55F, 1.05F};

    private final ModelPart[] belts = new ModelPart[INFLATE.length];
    private final ItemInHandRenderer items;

    public ToolBeltLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ItemInHandRenderer items) {
        super(parent);
        this.items = items;
        for (int i = 0; i < INFLATE.length; i++) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("belt", CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-4.0F, 9.5F, -2.0F, 8, 2, 4, new CubeDeformation(INFLATE[i])), PartPose.ZERO);
            belts[i] = LayerDefinition.create(mesh, 32, 16).bakeRoot();
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        ItemStack worn = ToolBeltData.worn(player);
        if (worn.isEmpty()) {
            return;
        }
        int layer = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 2 : !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? 1 : 0;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        belts[layer].render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        List<ItemStack> tools = new ArrayList<>();
        for (ItemStack tool : ToolBeltData.contents(worn)) {
            if (!tool.isEmpty() && tools.size() < 2) {
                tools.add(tool);
            }
        }
        for (int i = 0; i < tools.size(); i++) {
            // En el modelo, x negativa es el lado derecho del jugador: la primera herramienta a la derecha.
            float side = i == 0 ? -1 : 1;
            pose.pushPose();
            pose.translate(side * (4.9F + INFLATE[layer]) / 16F, 12.5F / 16F, 0);
            // De lado contra la pierna, pero girada hacia delante para que se vea desde delante y desde detrás.
            pose.mulPose(Axis.YP.rotationDegrees(90 + side * 35));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 40));
            pose.scale(0.5F, 0.5F, 0.5F);
            items.renderItem(player, tools.get(i), ItemDisplayContext.FIXED, false, pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }
}
