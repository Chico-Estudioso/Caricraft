package com.chicoestudioso.caricraft.client;

import com.chicoestudioso.caricraft.CaricraftConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Corazones de colores: con más de 20 de vida (o más de 20 de absorción), en vez de una fila de corazones por cada 20, se
 * dibuja una sola fila y cada vuelta de 20 la tiñe de otro color (rojo, naranja, amarillo, verde, cian, azul, morado, rosa,
 * blanco…). La absorción va en su propia fila encima, en dorado y tonos claros. Con 20 o menos se deja el dibujo de Minecraft.
 * Lo llama {@code GuiHeartsMixin}; solo se ve en el cliente.
 */
public final class ColorfulHearts {
    private static final ResourceLocation CONTAINER = CaricraftConstants.id("hud/heart/container");
    private static final ResourceLocation CONTAINER_BLINK = CaricraftConstants.id("hud/heart/container_blink");
    private static final ResourceLocation FULL = CaricraftConstants.id("hud/heart/full");
    private static final ResourceLocation HALF = CaricraftConstants.id("hud/heart/half");
    /** Colores de cada vuelta de 20 de vida. */
    private static final int[] HEALTH = {0xE8201F, 0xFF8A1A, 0xF4D61E, 0x46D64A, 0x24D6E6, 0x4169FF, 0xA64DF2, 0xFF73BF, 0xF2F2F2};
    /** Colores de la absorción. */
    private static final int[] ABSORPTION = {0xFFD23C, 0xFFF0A0, 0xB9F5B0, 0xA8F0F8, 0xB4C4FF, 0xDDB4FF, 0xFFC4E4, 0xFFFFFF};
    private static final int POISON = 0x8CA62E;
    private static final int WITHER = 0x3C3C3C;
    private static final int FROZEN = 0x9ED8FF;

    private ColorfulHearts() {
    }

    /** Se usa el dibujo de colores para este jugador (más de 20 de vida máxima o de absorción). */
    public static boolean active(Player player) {
        return player != null && (player.getMaxHealth() > 20.0F || Mth.ceil(player.getAbsorptionAmount()) > 20);
    }

    /** Filas que ocupa la vida con el dibujo de colores (1, o 2 con absorción), o 0 si se deja el de Minecraft. */
    public static int rows() {
        Player player = Minecraft.getInstance().player;
        if (!active(player)) {
            return 0;
        }
        return player.getAbsorptionAmount() > 0 ? 2 : 1;
    }

    /**
     * Dibuja los corazones. Devuelve {@code false} si no toca (y entonces dibuja Minecraft).
     *
     * @param regenIndex corazón que salta con Regeneración (−1 si ninguno)
     * @param health     vida actual en medios corazones
     * @param absorption absorción en medios corazones
     * @param blink      parpadeo al recibir daño o curarse
     */
    public static boolean render(GuiGraphics g, Player player, int x, int y, int rowHeight, int regenIndex, float maxHealth, int health,
                                 int absorption, boolean blink) {
        if (!active(player)) {
            return false;
        }
        int[] palette = HEALTH;
        int status = 0;
        if (player.hasEffect(MobEffects.WITHER)) {
            status = WITHER;
        } else if (player.hasEffect(MobEffects.POISON)) {
            status = POISON;
        } else if (player.isFullyFrozen()) {
            status = FROZEN;
        }
        int containers = Math.min(10, Mth.ceil(maxHealth / 2.0F));
        row(g, x, y, containers, health, palette, status, regenIndex, blink);
        if (absorption > 0) {
            row(g, x, y - rowHeight, Math.min(10, Mth.ceil(absorption / 2.0F)), absorption, ABSORPTION, 0, -1, false);
        }
        g.setColor(1, 1, 1, 1);
        return true;
    }

    /** Una fila de corazones con capas de color: cada 20 medios corazones, una capa más por encima. */
    private static void row(GuiGraphics g, int x, int y, int containers, int value, int[] palette, int status, int regenIndex, boolean blink) {
        int lap = value <= 0 ? 0 : (value - 1) / 20;
        int rem = value - lap * 20;
        for (int i = 0; i < containers; i++) {
            int hx = x + i * 8;
            int hy = y + (i == regenIndex ? -2 : 0);
            g.setColor(1, 1, 1, 1);
            g.blitSprite(blink ? CONTAINER_BLINK : CONTAINER, hx, hy, 9, 9);
            boolean below = lap > 0;
            if (2 * i + 2 <= rem) {
                draw(g, FULL, hx, hy, color(palette, lap, status));
            } else if (2 * i + 1 == rem) {
                if (below) {
                    draw(g, FULL, hx, hy, color(palette, lap - 1, status));
                }
                draw(g, HALF, hx, hy, color(palette, lap, status));
            } else if (below) {
                draw(g, FULL, hx, hy, color(palette, lap - 1, status));
            }
        }
    }

    private static int color(int[] palette, int lap, int status) {
        if (status != 0) {
            // Con veneno, wither o congelado se ve el estado, un poco más claro en cada capa para distinguirlas.
            float k = Math.min(1f, 0.75f + 0.08f * lap);
            return ((int) (((status >> 16) & 0xFF) * k) << 16) | ((int) (((status >> 8) & 0xFF) * k) << 8) | (int) ((status & 0xFF) * k);
        }
        return palette[lap % palette.length];
    }

    private static void draw(GuiGraphics g, ResourceLocation sprite, int x, int y, int rgb) {
        g.setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
        g.blitSprite(sprite, x, y, 9, 9);
    }
}
