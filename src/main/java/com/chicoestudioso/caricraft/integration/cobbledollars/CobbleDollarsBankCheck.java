package com.chicoestudioso.caricraft.integration.cobbledollars;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.cobbleverse.CobbleDollarsBank;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Aviso al operador si CobbleDollars arranca con su banco de serie. Lee {@code config/cobbledollars/bank.json} al arrancar el
 * servidor (sin cambiarlo nunca: es configuración de CobbleDollars) y, si solo compra esmeraldas, está vacío o no existe, lo
 * dice en la consola y a los operadores cuando entran. Se apaga con {@code cobbleverse.bankWarning}.
 */
public final class CobbleDollarsBankCheck {
    private static volatile CobbleDollarsBank.Report report;

    private CobbleDollarsBankCheck() {
    }

    /** Al arrancar el servidor: revisa el banco y avisa en la consola. */
    public static void onServerStarted(CaricraftServer mod) {
        report = null;
        if (mod == null || !mod.core().config().cobbleverse.bankWarning || !FabricLoader.getInstance().isModLoaded("cobbledollars")) {
            return;
        }
        Path file = bankFile();
        String json = null;
        try {
            if (Files.isRegularFile(file)) {
                json = Files.readString(file, StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            CaricraftMod.LOGGER.debug("No se pudo leer {}", file, e);
            json = "";
        }
        CobbleDollarsBank.Report seen = CobbleDollarsBank.inspect(json);
        if (!seen.warn()) {
            return;
        }
        report = seen;
        CaricraftMod.LOGGER.warn("""
                CobbleDollars está usando un banco que no es el del COBBLEVERSE ({}: {}). Los mercaderes de CobbleDollars solo \
                compran lo que pone ese archivo, así que no se pueden vender monedas reliquia ni el resto de objetos del \
                modpack. Copia el bank.json de la carpeta config/cobbledollars del modpack a la del servidor y usa \
                /cobbledollars reload (o reinicia). Para quitar este aviso: cobbleverse.bankWarning = false en caricraft.json.""",
                file, describe(seen));
    }

    /** Al entrar un operador: el mismo aviso en el chat. */
    public static void onJoin(ServerPlayer player) {
        CobbleDollarsBank.Report seen = report;
        if (seen == null || !player.hasPermissions(2)) {
            return;
        }
        player.sendSystemMessage(Component.translatable("caricraft.cobbledollars.bank_warning",
                Component.translatable("caricraft.cobbledollars.bank_status." + seen.status().name().toLowerCase(Locale.ROOT)))
                .withStyle(ChatFormatting.GOLD));
    }

    public static void clear() {
        report = null;
    }

    static Path bankFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("cobbledollars").resolve("bank.json");
    }

    private static String describe(CobbleDollarsBank.Report seen) {
        return switch (seen.status()) {
            case MISSING -> "no existe";
            case UNREADABLE -> "no se entiende";
            case EMPTY -> "está vacío";
            case DEFAULT_ONLY -> "solo compra esmeraldas, el de serie";
            case OK -> "correcto";
        };
    }
}
