package com.chicoestudioso.caricraft.client.company;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.company.Look;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Skins de los compañeros, pintadas en el cliente a partir de su semilla, su sexo y su oficio (formato de skin de
 * jugador de 64×64). No hay ninguna imagen de terceros: todo sale de aquí. Se guardan en memoria mientras dura la
 * partida.
 */
public final class CompanionSkins {
    /** Se consulta en cada fotograma por compañero: clave sin textos para no crear basura. */
    private record Key(long seed, boolean female, Profession profession, long parentSeed) {
    }

    private static final Map<Key, ResourceLocation> CACHE = new HashMap<>();

    private CompanionSkins() {
    }

    public static ResourceLocation texture(long seed, boolean female, Profession profession) {
        return texture(seed, female, profession, 0);
    }

    /** @param parentSeed semilla del padre o madre compañero de un hijo (se le parece), o 0 */
    public static ResourceLocation texture(long seed, boolean female, Profession profession, long parentSeed) {
        return CACHE.computeIfAbsent(new Key(seed, female, profession, parentSeed), k -> {
            NativeImage image = paint(seed, female, profession, parentSeed);
            String name = Long.toHexString(seed) + (female ? "f" : "m") + profession.id()
                    + (parentSeed == 0 ? "" : "_" + Long.toHexString(parentSeed));
            ResourceLocation id = CaricraftConstants.id("companion/" + name);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return id;
        });
    }

    public static void clear() {
        for (ResourceLocation id : CACHE.values()) {
            Minecraft.getInstance().getTextureManager().release(id);
        }
        CACHE.clear();
    }

    // ------------------------------------------------------------------ pintura

    /** Una caja del modelo en el mapa UV de la skin: origen (u, v) y medidas (ancho, alto, fondo). */
    private record Box(int u, int v, int w, int h, int d) {
    }

    private enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

    /** Color de un píxel de una cara (fx, fy desde arriba a la izquierda de la cara), o 0 para dejarlo transparente. */
    @FunctionalInterface
    private interface Painter {
        int color(Face face, int fx, int fy, int fw, int fh);
    }

    private static final class Canvas {
        final NativeImage image = new NativeImage(64, 64, true);
        final Random noise;

        Canvas(long seed) {
            this.noise = new Random(seed * 31 + 7);
        }

        void set(int x, int y, int argb) {
            if (argb == 0) {
                return;
            }
            // Un poco de ruido para que no quede plano.
            float f = 0.94F + noise.nextFloat() * 0.12F;
            int a = argb >>> 24;
            int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * f));
            int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * f));
            int b = Math.min(255, (int) ((argb & 0xFF) * f));
            image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r); // NativeImage guarda ABGR
        }

        void box(Box box, Painter painter) {
            face(box.u() + box.d(), box.v(), box.w(), box.d(), Face.TOP, painter);
            face(box.u() + box.d() + box.w(), box.v(), box.w(), box.d(), Face.BOTTOM, painter);
            face(box.u(), box.v() + box.d(), box.d(), box.h(), Face.RIGHT, painter);
            face(box.u() + box.d(), box.v() + box.d(), box.w(), box.h(), Face.FRONT, painter);
            face(box.u() + box.d() + box.w(), box.v() + box.d(), box.d(), box.h(), Face.LEFT, painter);
            face(box.u() + box.d() + box.w() + box.d(), box.v() + box.d(), box.w(), box.h(), Face.BACK, painter);
        }

        private void face(int x0, int y0, int w, int h, Face face, Painter painter) {
            for (int fy = 0; fy < h; fy++) {
                for (int fx = 0; fx < w; fx++) {
                    set(x0 + fx, y0 + fy, painter.color(face, fx, fy, w, h));
                }
            }
        }
    }

    static NativeImage paint(long seed, boolean female, Profession profession, long parentSeed) {
        Look look = Look.child(seed, female, parentSeed);
        Canvas c = new Canvas(seed);
        int skin = look.skinColor();
        int hair = look.hairColor();
        int shirt = look.shirtColor(profession);
        int pants = look.pantsColor(profession);
        int shoes = look.shoeColor();
        int style = look.hairStyle();
        int arm = female ? 3 : 4;
        Random detail = new Random(seed ^ 0x5DEECE66DL);
        boolean stripes = profession == Profession.NONE && detail.nextBoolean();

        // Cabeza: piel, pelo según el estilo y la cara.
        int hairLength = switch (style) {
            case 0 -> 0;
            case 1 -> 2;
            case 2 -> 4;
            default -> 8;
        };
        c.box(new Box(0, 0, 8, 8, 8), (face, fx, fy, fw, fh) -> switch (face) {
            case TOP -> style == 0 ? mix(skin, hair, 0.55F) : hair;
            case BOTTOM -> skin;
            case BACK -> fy < Math.max(style >= 3 ? 8 : hairLength + 1, 1) && style > 0 ? hair : style == 0 && fy == 0 ? mix(skin, hair, 0.5F) : skin;
            case RIGHT, LEFT -> style > 0 && (fy < hairLength || (fy < hairLength + 2 && (face == Face.RIGHT ? fx >= 5 : fx <= 2)))
                    ? hair : skin;
            case FRONT -> faceColor(look, style, fx, fy, skin, hair);
        });
        // Capa de encima de la cabeza: sombreros de oficio.
        int hat = switch (profession) {
            case FARMER -> 0xFFE2C275;
            case FISHER -> 0xFFF2C94C;
            case MINER -> 0xFFF4A300;
            case MILLER -> 0xFF8A6A42; // gorra de molinero
            default -> 0;
        };
        if (hat != 0) {
            boolean lamp = profession == Profession.MINER;
            c.box(new Box(32, 0, 8, 8, 8), (face, fx, fy, fw, fh) -> switch (face) {
                case TOP -> hat;
                case BOTTOM -> 0;
                // Casco de minero con su lámpara delante.
                case FRONT -> lamp && fy == 1 && (fx == 3 || fx == 4) ? 0xFFFFF4B0 : fy < 2 ? hat : fy == 2 ? mix(hat, 0xFF5A3A1A, 0.6F) : 0;
                default -> fy < 2 ? hat : fy == 2 ? mix(hat, 0xFF5A3A1A, 0.6F) : 0;
            });
        }

        // Cuerpo: camisa con detalles de oficio.
        c.box(new Box(16, 16, 8, 12, 4), (face, fx, fy, fw, fh) -> bodyColor(profession, face, fx, fy, fw, fh, skin, shirt, pants, stripes));
        // Capa de encima del cuerpo: melena por la espalda o coleta.
        if (style >= 3) {
            c.box(new Box(16, 32, 8, 12, 4), (face, fx, fy, fw, fh) -> face == Face.BACK && fy < (style == 3 ? 4 : 5)
                    && (style == 3 || fx >= 3 && fx <= 4) ? hair : 0);
        }

        // Brazos: mangas y manos.
        int sleeve = switch (profession) {
            case LUMBERJACK, GUARD, FISHER, MERCHANT, BANKER -> 12;
            default -> 4;
        };
        Painter arms = (face, fx, fy, fw, fh) -> switch (face) {
            case TOP -> shirtPattern(profession, shirt, fx, fy, stripes);
            case BOTTOM -> skin;
            default -> fy < sleeve ? shirtPattern(profession, shirt, fx, fy, stripes) : fy == sleeve && sleeve < 12 ? mix(skin, shirt, 0.3F) : skin;
        };
        c.box(new Box(40, 16, arm, 12, 4), arms);
        c.box(new Box(32, 48, arm, 12, 4), arms);

        // Piernas: pantalón y zapatos.
        Painter legs = (face, fx, fy, fw, fh) -> switch (face) {
            case TOP -> pants;
            case BOTTOM -> shoes;
            default -> fy >= 10 ? shoes : fy == 9 ? mix(shoes, pants, 0.5F) : pants;
        };
        c.box(new Box(0, 16, 4, 12, 4), legs);
        c.box(new Box(16, 48, 4, 12, 4), legs);
        return c.image;
    }

    private static int faceColor(Look look, int style, int fx, int fy, int skin, int hair) {
        // Flequillo y patillas.
        if (style > 0 && fy == 0) {
            return hair;
        }
        if (style >= 2 && fy == 1 && (fx <= 1 || fx >= 6 || fx == 3)) {
            return hair;
        }
        if (style >= 3 && (fx == 0 || fx == 7) && fy <= 5) {
            return hair;
        }
        int brow = mix(hair, 0xFF000000, 0.25F);
        int eye = look.eyeColor();
        if (fy == 3 && (fx == 1 || fx == 2 || fx == 5 || fx == 6)) {
            return brow;
        }
        if (fy == 4) {
            if (fx == 1 || fx == 6) {
                return 0xFFF4F4F4;
            }
            if (fx == 2 || fx == 5) {
                return eye;
            }
        }
        if (fy == 5 && look.freckles() && (fx == 1 || fx == 6)) {
            return mix(skin, 0xFF8B4513, 0.25F);
        }
        if (fy == 5 && (fx == 3 || fx == 4)) {
            return mix(skin, 0xFF000000, 0.12F); // nariz
        }
        if (fy == 6 && (fx == 3 || fx == 4)) {
            return mix(skin, 0xFF8E3B3B, 0.45F); // boca
        }
        return skin;
    }

    private static int shirtPattern(Profession profession, int shirt, int fx, int fy, boolean stripes) {
        return switch (profession) {
            case LUMBERJACK -> (fx % 4 == 0 || fy % 4 == 0) ? mix(shirt, 0xFF000000, 0.45F) : shirt; // cuadros
            case GUARD -> (fx + fy) % 2 == 0 ? shirt : mix(shirt, 0xFF000000, 0.2F);                  // malla
            case MINER -> fy % 5 == 4 ? mix(shirt, 0xFF000000, 0.3F) : shirt;                       // costuras
            case MERCHANT -> fy == 11 ? 0xFFD4AF37 : shirt;                                          // ribete dorado
            default -> stripes && fy % 3 == 0 ? mix(shirt, 0xFFFFFFFF, 0.35F) : shirt;
        };
    }

    private static int bodyColor(Profession profession, Face face, int fx, int fy, int fw, int fh, int skin, int shirt, int pants,
                                 boolean stripes) {
        if (face == Face.TOP) {
            return shirt;
        }
        if (face == Face.BOTTOM) {
            return pants;
        }
        // Cinturón abajo.
        if (fy == fh - 1) {
            return mix(pants, 0xFF000000, 0.35F);
        }
        if (face == Face.FRONT) {
            if (fy == 0 && (fx == 3 || fx == 4)) {
                return skin; // cuello
            }
            switch (profession) {
                case FARMER -> {
                    if (fy >= 4 || fx == 1 || fx == 6) {
                        return pants; // peto con tirantes
                    }
                }
                case GATHERER -> {
                    if (fx <= 1 || fx >= 6) {
                        return 0xFF4F772D; // chaleco
                    }
                    if (fx + fy == 8 || fx + fy == 9) {
                        return 0xFF6D4C2F; // correa del zurrón
                    }
                }
                case GUARD -> {
                    if (fx >= 3 && fx <= 4) {
                        return 0xFFB23A48; // tabardo
                    }
                }
                case FISHER -> {
                    if (fx == 3 || fx == 4) {
                        return mix(shirt, 0xFFFFFFFF, 0.5F); // cremallera
                    }
                }
                case MINER -> {
                    if (fx == 2 && fy >= 2 || fx == 5 && fy >= 2) {
                        return 0xFF6D4C2F; // tirantes de cuero
                    }
                }
                case MERCHANT -> {
                    if (fx == 3 || fx == 4) {
                        return 0xFFD4AF37; // botonadura dorada
                    }
                    if (fy == 6) {
                        return 0xFF5B3A1A; // fajín
                    }
                }
                case MILLER -> {
                    if (fy >= 3 && fx >= 1 && fx <= 6) {
                        return (fx + fy) % 5 == 0 ? 0xFFFFFFFF : 0xFFEDE6D6; // delantal enharinado
                    }
                }
                case BANKER -> {
                    // Camisa blanca en V con corbata roja bajo la chaqueta.
                    if (fy <= 5 && Math.abs(fx * 2 - 7) <= 5 - fy) {
                        return (fx == 3 || fx == 4) && fy >= 1 ? 0xFFB22234 : 0xFFF5F5F5;
                    }
                    if (fy == 7 && (fx == 1 || fx == 6)) {
                        return 0xFF9CA3AF; // bolsillos
                    }
                }
                default -> {
                }
            }
        }
        if (profession == Profession.FARMER && face == Face.BACK && (fy >= 4 || fx == 1 || fx == 6)) {
            return pants;
        }
        return shirtPattern(profession, shirt, fx, fy, stripes);
    }

    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
