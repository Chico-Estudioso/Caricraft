package com.chicoestudioso.caricraft.client;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.network.PhoneNotifyPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.client.phone.PhoneScreen;
import com.chicoestudioso.caricraft.client.phone.PhoneText;
import com.google.gson.JsonParseException;
import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Caché en cliente del último snapshot recibido. Solo se usa para pintar; las decisiones las toma el servidor.
 * Todo se ejecuta en el hilo del cliente.
 */
public final class ClientPhoneState {
    private static final int MAX_NOTIFICATIONS = 4;
    private static PhoneSnapshot snapshot;
    private static Notification lastTrashResult;
    private static Notification lastCompanionResult;
    private static boolean protocolMismatch;
    private static long snapshotVersion;
    private static final Deque<Notification> NOTIFICATIONS = new ArrayDeque<>();

    private ClientPhoneState() {
    }

    /** Lee el JSON de los snapshots fuera del hilo del juego (uno detrás de otro, en orden) para no dar tirones. */
    private static final java.util.concurrent.ExecutorService PARSER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "CariPhone snapshot");
        thread.setDaemon(true);
        return thread;
    });
    /** Partes que no vinieron en el último snapshot (para pruebas y depuración). */
    private static java.util.List<String> lastPartial = java.util.List.of();

    public static java.util.List<String> lastPartial() {
        return lastPartial;
    }

    /** Se incrementa al desconectar: lo que se estuviera leyendo de la conexión anterior se descarta. */
    private static int connection;

    public static void acceptSnapshot(String json) {
        int from = connection;
        PARSER.execute(() -> {
            PhoneSnapshot parsed;
            try {
                parsed = PhoneSnapshot.fromJson(json);
            } catch (JsonParseException e) {
                CaricraftMod.LOGGER.warn("Snapshot del CariPhone no válido", e);
                return;
            }
            if (parsed != null) {
                Minecraft.getInstance().execute(() -> apply(parsed, from));
            }
        });
    }

    private static void apply(PhoneSnapshot parsed, int from) {
        if (from != connection) {
            return;
        }
        protocolMismatch = parsed.protocolVersion() != CaricraftConstants.PROTOCOL_VERSION;
        lastPartial = parsed.partial();
        // Las apps que no están abiertas no vienen (partial): se conserva lo que ya había.
        snapshot = protocolMismatch ? null : parsed.withPrevious(snapshot);
        snapshotVersion++;
    }

    public static void acceptNotification(PhoneNotifyPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        // Papelera y orden: el resultado se ve sobre el inventario (ClientTrash), sin llenar la lista de avisos.
        if (payload.key().startsWith("caricraft.result.trash_") || payload.key().startsWith("caricraft.result.sort_")) {
            lastTrashResult = new Notification(payload.success(), payload.key(), payload.args(), System.currentTimeMillis());
            if (!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) {
                mc.gui.setOverlayMessage(PhoneText.format(snapshot, payload.key(), payload.args())
                        .withStyle(payload.success() ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED), false);
            }
            return;
        }
        // Con la pantalla de un compañero abierta, lo que contesta sale en su bocadillo.
        if (mc.screen instanceof com.chicoestudioso.caricraft.client.company.CompanionScreen && payload.key().startsWith("caricraft.result.")) {
            lastCompanionResult = new Notification(payload.success(), payload.key(), payload.args(), System.currentTimeMillis());
            return;
        }
        NOTIFICATIONS.addFirst(new Notification(payload.success(), payload.key(), payload.args(), System.currentTimeMillis()));
        while (NOTIFICATIONS.size() > MAX_NOTIFICATIONS) {
            NOTIFICATIONS.removeLast();
        }
        Minecraft minecraft = Minecraft.getInstance();
        // Con el teléfono cerrado, los avisos de eventos se muestran como notificación propia (con sonido).
        if (!(minecraft.screen instanceof PhoneScreen) && payload.key().startsWith("caricraft.notify.")) {
            NotificationHud.push(PhoneText.format(snapshot, payload.key(), payload.args()), payload.success());
        }
    }

    /** Último resultado de la papelera (se muestra en la barra de acción, no en la lista de avisos). */
    public static Notification lastTrashResult() {
        return lastTrashResult;
    }

    /** Última respuesta en la pantalla de un compañero (su bocadillo). */
    public static Notification lastCompanionResult() {
        return lastCompanionResult;
    }

    public static PhoneSnapshot snapshot() {
        return snapshot;
    }

    public static long snapshotVersion() {
        return snapshotVersion;
    }

    public static boolean protocolMismatch() {
        return protocolMismatch;
    }

    public static Deque<Notification> notifications() {
        return NOTIFICATIONS;
    }

    /** Solo QA: pide siempre el snapshot entero (las pruebas leen apps que no están abiertas). */
    private static boolean alwaysFull;

    public static void alwaysFullSnapshots() {
        alwaysFull = true;
    }

    /**
     * Pide un snapshot y dice al servidor qué está abierto: el id de una app, {@code home}, {@code cobblecentro} o
     * {@code closed}. El servidor solo construye las partes pesadas de lo abierto.
     */
    public static void requestSnapshot(String focus) {
        if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(
                com.chicoestudioso.caricraft.network.PhoneActionPayload.TYPE)) {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(com.chicoestudioso.caricraft.network.PhoneActionPayload.of(
                    com.chicoestudioso.caricraft.network.PhoneAction.REQUEST_SNAPSHOT, alwaysFull ? "all" : focus));
        }
    }

    public static void clear() {
        connection++;
        snapshot = null;
        lastTrashResult = null;
        lastCompanionResult = null;
        protocolMismatch = false;
        NOTIFICATIONS.clear();
    }

    public record Notification(boolean success, String key, java.util.List<String> args, long createdAt) {
    }
}
