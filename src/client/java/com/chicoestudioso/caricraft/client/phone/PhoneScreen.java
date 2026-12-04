package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.CaricraftClient;
import com.chicoestudioso.caricraft.client.ClientPhoneState;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Pantalla del CariPhone. Solo presenta el último snapshot del servidor y envía acciones tipadas.
 */
public class PhoneScreen extends Screen {
    private static final int REFRESH_TICKS = 40;
    private static final long ACTION_COOLDOWN_MS = 250;
    private static final long BANNER_MS = 4000;
    private static final int MAX_HISTORY = 16;
    private static final int KEY_ESCAPE = 256;
    /** Botón lateral "atrás" del ratón (GLFW_MOUSE_BUTTON_4). */
    private static final int MOUSE_BACK = 3;

    /** Paso del historial: página, desplazamiento y app bloqueada que se estaba viendo. */
    private record NavEntry(PhonePage page, int scroll, String lockedAppId) {
    }

    /** Página que se recuerda entre aperturas. */
    private static PhonePage lastPage = PhonePage.HOME;

    final PhoneUi ui = new PhoneUi();
    PhonePage page;
    String lockedAppId;
    int missionTab;
    /** Mercado: 0 = vainilla (Carins), 1 = Cobbleverse (CobbleDollars). */
    int marketTab;
    /** Pestaña de la Tienda Élite (0 equipo, 1 libros, 2 recursos, 3 especiales, 4 cambio de monedas). */
    int eliteTab;
    /** Taller: pestaña («infuser» o «disenchanter») y hueco del objeto elegido (-1 = ninguno). */
    String workshopTab = "infuser";
    int workshopSlot = -1;
    /** CariCamp: lista de biomas del GPS abierta. */
    boolean campBiomeList;
    /** Infusor mecánico: hueco de la herramienta abierta (-1 = lista) y botón pendiente de confirmar. */
    int mechSlot = -1;
    /** Cari &amp; Company: pestaña y vecino abierto. */
    String manageTab = "residents";
    String manageFocus;
    /** Pestaña del mercader extranjero: sell o buy. */
    String foreignMode = "sell";
    /** Desafío: tabla de incrementos de poder desplegada. */
    boolean challengePowerOpen = true;
    String mechConfirm = "";
    /** Compañía: compañero con la lista de oficios abierta, y el que está a un clic de despedir. */
    String companyFocus;
    String companyConfirm;
    /** CariChat: conversación abierta (id del compañero o «village»), o {@code null} para ver la lista. */
    String chatThread;
    /** Aldea: pestaña (summary, taxes, bank, jobs) y botón a un clic de confirmar. */
    String townTab = "summary";
    String townConfirm;
    /** Club del casino: pestaña, apuesta en preparación (combate, lado y cantidad), hueco del equipo que se está eligiendo y
     * último combate ya visto (para abrir el visor solo con uno nuevo). */
    String clubTab = "card";
    int clubBetMatch = -1;
    String clubBetSide = "home";
    long clubBetAmount;
    String clubPickTrainer;
    int clubPickSlot = -1;
    long clubSeenReplay = -1;
    boolean clubAwaitReplay;
    /** CariChat: mensajes vistos en la conversación abierta (para bajar solo al llegar uno nuevo). */
    int chatSeen = -1;
    /** Pokémon que se ha tocado una vez para vender (hay que confirmar). */
    String sellArmed;
    long sellArmedAt;
    /** Foto abierta en CariLens, o {@code null} para ver la cuadrícula. */
    String openPhotoId;
    /** Momento de la primera pulsación de "Borrar" (confirmación). */
    long deleteArmedAt;
    private int scroll;
    private int maxScroll;
    /** Desplazamiento de la cuadrícula de CariLens antes de abrir una foto. */
    private int photoReturnScroll;
    /** Páginas anteriores (la más reciente primero). El inicio es la raíz y no se apila. */
    private final Deque<NavEntry> history = new ArrayDeque<>();
    private int ticks;
    private long lastActionAt;

    private EditBox input;
    private PhonePage inputPage;

    // Geometría calculada en cada render
    int px, py, pw, ph;
    int sx0, sy0, sx1, sy1;
    int contentTop;

    public PhoneScreen() {
        super(Component.translatable("screen.caricraft.phone"));
        this.page = lastPage;
    }

    @Override
    protected void init() {
        computeLayout();
        rebuildInput();
        requestSnapshot();
    }

    private void computeLayout() {
        ph = Math.min(height - 12, 300);
        pw = Mth.clamp(Math.round(ph * 0.68f), 188, 236);
        pw = Math.min(pw, width - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sx0 = px + 5;
        sy0 = py + 12;
        sx1 = px + pw - 5;
        sy1 = py + ph - 15;
    }

    // ---------------------------------------------------------------- navegación y red

    /** Abre una página y guarda la actual en el historial. Ir al inicio vacía el historial. */
    void navigate(PhonePage target) {
        navigate(target, null);
    }

    private void navigate(PhonePage target, String lockedApp) {
        if (target == PhonePage.HOME) {
            goHome();
            return;
        }
        if (page == target && openPhotoId == null && (target != PhonePage.LOCKED || lockedApp == null
                || lockedApp.equals(lockedAppId))) {
            return;
        }
        if (page != PhonePage.HOME || !history.isEmpty()) {
            history.push(new NavEntry(page, scroll, lockedAppId));
            while (history.size() > MAX_HISTORY) {
                history.removeLast();
            }
        }
        if (target == PhonePage.LOCKED && lockedApp != null) {
            lockedAppId = lockedApp;
        }
        show(target, 0);
    }

    private void show(PhonePage target, int newScroll) {
        if (target != PhonePage.CARICHAT && chatThread != null) {
            chatThread = null;
            ClientPlayNetworking.send(PhoneActionPayload.of(PhoneAction.CHAT_OPEN, ""));
        }
        page = target;
        lastPage = target == PhonePage.LOCKED ? PhonePage.HOME : target;
        scroll = newScroll;
        openPhotoId = null;
        deleteArmedAt = 0;
        rebuildInput();
        requestSnapshot(); // dice al servidor qué app hay abierta (y trae sus datos)
    }

    /** Botón de inicio: vuelve a la pantalla principal y olvida el historial. */
    void goHome() {
        history.clear();
        if (page != PhonePage.HOME || openPhotoId != null) {
            show(PhonePage.HOME, 0);
        }
    }

    /**
     * Vuelve atrás un paso: primero cierra la foto abierta y luego regresa a la página anterior (con su
     * desplazamiento). Devuelve {@code false} si ya estaba en el inicio.
     */
    boolean back() {
        if (page == PhonePage.CARICHAT && chatThread != null) {
            selectChat(null);
            return true;
        }
        if (openPhotoId != null) {
            openPhotoId = null;
            deleteArmedAt = 0;
            scroll = photoReturnScroll;
            return true;
        }
        if (page == PhonePage.HOME) {
            return false;
        }
        NavEntry previous = history.poll();
        if (previous == null) {
            show(PhonePage.HOME, 0);
            return true;
        }
        lockedAppId = previous.lockedAppId();
        show(previous.page(), previous.scroll());
        return true;
    }

    /** Abre directamente una página (p. ej. al volver de hacer una foto). Atrás lleva al inicio. */
    /** Abre la app Compañía con la ficha de un compañero (clic derecho sobre él). */
    public void openCompanion(String id) {
        openPage(PhonePage.COMPANY);
        companyFocus = id;
    }

    /** Abre el Taller en una pestaña (clic derecho con el CariPhone en una mesa de encantamientos o un afilador). */
    public void openWorkshop(String tab) {
        openPage(PhonePage.WORKSHOP);
        workshopTab = "disenchanter".equals(tab) ? "disenchanter" : "infuser";
        workshopSlot = -1;
    }

    /** Abre CariChat en la conversación con un compañero (o «village»). */
    public void openChat(String thread) {
        openPage(PhonePage.CARICHAT);
        chatThread = thread;
        send(PhoneAction.CHAT_OPEN, thread);
    }

    /** Abre o cierra una conversación de CariChat desde la lista. */
    void selectChat(String thread) {
        chatThread = thread;
        scroll = thread == null ? 0 : 100_000; // abajo del todo: lo último
        ClientPlayNetworking.send(PhoneActionPayload.of(PhoneAction.CHAT_OPEN, thread == null ? "" : thread));
        rebuildInput();
    }

    public void openPage(PhonePage target) {
        history.clear();
        this.page = target;
        lastPage = target;
        if (minecraft != null) {
            requestSnapshot(); // ya abierto: cambia el foco; si no, lo hace init()
        }
    }

    void openPhoto(String photoId) {
        photoReturnScroll = scroll;
        openPhotoId = photoId;
        deleteArmedAt = 0;
        scroll = 0;
    }

    void openApp(String appId, String state) {
        if ("cobblecentro".equals(appId) && ("BUILTIN".equals(state) || "OWNED".equals(state))) {
            openCobbleCentro();
            return;
        }
        PhonePage target = PhonePage.forApp(appId);
        if (target == null || "COMING_SOON".equals(state) || "LOCKED".equals(state) || "AVAILABLE".equals(state)) {
            navigate(PhonePage.LOCKED, appId);
        } else {
            navigate(target);
        }
    }

    void openCobbleCentro() {
        if (minecraft != null) {
            minecraft.setScreen(new CobbleCentroScreen(this));
        }
    }

    void send(PhoneAction action, String arg1, String arg2) {
        long now = System.currentTimeMillis();
        if (now - lastActionAt < ACTION_COOLDOWN_MS) {
            return;
        }
        lastActionAt = now;
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(new PhoneActionPayload(action, arg1, arg2));
        }
    }

    void send(PhoneAction action, String arg) {
        long now = System.currentTimeMillis();
        if (action != PhoneAction.REQUEST_SNAPSHOT && now - lastActionAt < ACTION_COOLDOWN_MS) {
            return;
        }
        lastActionAt = now;
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(PhoneActionPayload.of(action, arg));
        }
    }

    private void requestSnapshot() {
        com.chicoestudioso.caricraft.client.ClientPhoneState.requestSnapshot(
                page == null || page.appId() == null ? "home" : page.appId());
    }

    // ---------------------------------------------------------------- campo de texto

    private void rebuildInput() {
        if (input != null) {
            removeWidget(input);
            input = null;
        }
        inputPage = null;
        boolean lensCaption = page == PhonePage.CARILENS && com.chicoestudioso.caricraft.client.ClientPhotos.hasPending();
        boolean chat = page == PhonePage.CARICHAT && chatThread != null;
        if (page == PhonePage.DUO || page == PhonePage.CHRONICLES || lensCaption || chat || page == PhonePage.VILLAGE) {
            int maxLength = page == PhonePage.DUO ? 16 : lensCaption ? 80 : page == PhonePage.VILLAGE ? 32 : 120;
            input = new EditBox(font, 0, 0, 100, 14, Component.empty());
            input.setMaxLength(maxLength);
            input.setHint(Component.translatable(page == PhonePage.DUO ? "caricraft.phone.duo.hint"
                    : lensCaption ? "caricraft.phone.lens.caption_hint" : chat ? "caricraft.chat.hint"
                    : page == PhonePage.VILLAGE ? "caricraft.town.name_hint" : "caricraft.phone.chronicles.hint"));
            input.visible = false;
            addRenderableWidget(input);
            inputPage = page;
        }
    }

    /** Coloca el campo de texto (lo llama la página que lo usa). Devuelve su altura. */
    int placeInput(int x, int y, int width) {
        if (input == null || inputPage != page) {
            return 0;
        }
        input.setX(x);
        input.setY(y);
        input.setWidth(width);
        input.visible = true;
        return 14;
    }

    String takeInput() {
        if (input == null) {
            return "";
        }
        String value = input.getValue().strip();
        input.setValue("");
        return value;
    }

    // ---------------------------------------------------------------- ciclo de vida

    @Override
    public void tick() {
        super.tick();
        if (++ticks % REFRESH_TICKS == 0) {
            requestSnapshot();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        // Teléfono cerrado (o cambiado por otra pantalla, que dirá lo suyo): el servidor deja de construir las apps pesadas.
        com.chicoestudioso.caricraft.client.ClientPhoneState.requestSnapshot("closed");
        if (chatThread != null && ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(PhoneActionPayload.of(PhoneAction.CHAT_OPEN, ""));
        }
    }

    @Override
    public void resize(net.minecraft.client.Minecraft minecraft, int width, int height) {
        String value = input == null ? "" : input.getValue();
        super.resize(minecraft, width, height);
        if (input != null) {
            input.setValue(value);
        }
    }

    // ---------------------------------------------------------------- entrada

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (input != null && input.isFocused() && !input.isMouseOver(mouseX, mouseY)) {
            input.setFocused(false);
            setFocused(null);
        }
        if (button == 0 && ui.click(mouseX, mouseY)) {
            playClick();
            return true;
        }
        if (button == MOUSE_BACK && back()) {
            playClick();
            return true;
        }
        return false;
    }

    /** Baja del todo (lo usa CariChat al llegar un mensaje). */
    void scrollToBottom() {
        scroll = 100_000;
    }

    /** Desplaza la página (para las capturas de QA); se ajusta al límite al dibujar. */
    void scrollTo(int y) {
        scroll = Math.max(0, y);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.round(scrollY * 14), 0, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = input != null && input.isFocused();
        if (typing && (keyCode == 257 || keyCode == 335)) { // Intro
            submitInput();
            return true;
        }
        if (keyCode == KEY_ESCAPE) {
            // Esc: deja de escribir, luego vuelve atrás y, en el inicio, cierra.
            if (typing) {
                input.setFocused(false);
                setFocused(null);
            } else if (!back()) {
                onClose();
            }
            return true;
        }
        if (!typing && CaricraftClient.openPhoneKey().matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Guarda la foto pendiente con el pie escrito (puede ir vacío). */
    void savePhoto() {
        String caption = takeInput();
        com.chicoestudioso.caricraft.client.ClientPhotos.uploadPending(caption);
        rebuildInput();
    }

    void discardPhoto() {
        com.chicoestudioso.caricraft.client.ClientPhotos.clearPending();
        rebuildInput();
    }

    void takePhoto() {
        com.chicoestudioso.caricraft.client.ClientPhotos.beginCapture();
    }

    void submitInput() {
        if (page == PhonePage.CARILENS) {
            savePhoto();
            return;
        }
        String value = takeInput();
        if (value.isEmpty()) {
            return;
        }
        if (page == PhonePage.DUO) {
            send(PhoneAction.INVITE_PLAYER, value);
        } else if (page == PhonePage.CHRONICLES) {
            send(PhoneAction.ADD_NOTE, value);
        } else if (page == PhonePage.CARICHAT && chatThread != null) {
            // Los mensajes no esperan al freno de dobles clics: se pueden mandar seguidos.
            if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
                ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.CHAT_SEND, chatThread, value));
            }
            scroll = 100_000;
        } else if (page == PhonePage.VILLAGE) {
            send(PhoneAction.TOWN_INAUGURATE, value);
        }
    }

    private void playClick() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.6f));
        }
    }

    // ---------------------------------------------------------------- dibujo

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        computeLayout();
        PhoneSnapshot snapshot = ClientPhoneState.snapshot();
        PhoneTheme theme = PhoneTheme.byId(snapshot == null ? null : snapshot.theme());
        renderBackground(graphics, mouseX, mouseY, partialTick);
        ui.begin(graphics, font, theme, mouseX, mouseY);
        if (input != null) {
            input.visible = false;
        }

        drawFrame(theme);
        drawStatusBar(snapshot, theme);
        contentTop = sy0 + 11;
        if (page != PhonePage.HOME) {
            drawHeader(theme);
            contentTop += 17;
        }

        int contentX = sx0 + 5;
        int contentWidth = sx1 - sx0 - 10;
        if (snapshot == null) {
            Component message = Component.translatable(ClientPhoneState.protocolMismatch()
                    ? "caricraft.phone.protocol_mismatch" : "caricraft.phone.loading");
            int y = (contentTop + sy1) / 2 - 10;
            ui.wrapped(message, contentX, y, contentWidth, theme.textDim());
        } else {
            // Zona fija superior (campo de texto) que no se desplaza.
            int fixedHeight = PhonePages.renderFixed(this, snapshot, contentX, contentTop + 4, contentWidth);
            int scrollTop = contentTop + (fixedHeight > 0 ? fixedHeight + 8 : 0);
            ui.clip(sx0, scrollTop, sx1, sy1);
            int height = PhonePages.render(this, snapshot, contentX, scrollTop + 4 - scroll, contentWidth);
            ui.unclip();
            maxScroll = Math.max(0, height + 8 - (sy1 - scrollTop));
            scroll = Mth.clamp(scroll, 0, maxScroll);
            drawScrollbar(theme, scrollTop);
        }
        drawBanner(snapshot, theme);

        // El único widget es el campo de texto. No se llama a super.render(): en 1.21 vuelve a pintar
        // el fondo desenfocado encima de todo lo dibujado.
        if (input != null && input.visible) {
            input.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void drawFrame(PhoneTheme theme) {
        ui.round(px - 1, py - 1, px + pw + 1, py + ph + 1, theme.bezelEdge());
        ui.round(px, py, px + pw, py + ph, theme.bezel());
        // Altavoz y cámara
        ui.round(px + pw / 2 - 14, py + 4, px + pw / 2 + 14, py + 7, PhoneTheme.mix(theme.bezel(), 0xFF000000, 0.5f));
        ui.g.fill(px + pw / 2 + 20, py + 4, px + pw / 2 + 23, py + 7, 0xFF3A86FF);
        ui.g.fill(sx0, sy0, sx1, sy1, theme.background());
        // Botón de inicio
        int cx = px + pw / 2;
        int by = py + ph - 12;
        boolean hover = ui.hovered(cx - 12, by, cx + 12, by + 9);
        ui.round(cx - 12, by, cx + 12, by + 9, hover ? PhoneTheme.mix(theme.bezel(), 0xFFFFFFFF, 0.35f)
                : PhoneTheme.mix(theme.bezel(), 0xFFFFFFFF, 0.15f));
        ui.hit(cx - 12, by, cx + 12, by + 9, this::goHome);
    }

    private void drawStatusBar(PhoneSnapshot snapshot, PhoneTheme theme) {
        int y = sy0;
        ui.g.fill(sx0, y, sx1, y + 11, PhoneTheme.mix(theme.header(), 0xFF000000, 0.25f));
        ui.text(PhoneText.clock(System.currentTimeMillis()), sx0 + 4, y + 2, 0xFFFFFFFF);
        if (snapshot != null) {
            String balance = PhoneText.number(snapshot.balance());
            int textWidth = font.width(balance);
            int right = sx1 - 4;
            ui.text(balance, right - textWidth, y + 2, 0xFFFFE08A);
            drawCoin(right - textWidth - 9, y + 2);
            if (snapshot.party().duo()) {
                long online = snapshot.party().members().stream().filter(PhoneSnapshot.MemberView::online).count();
                Component duo = Component.translatable("caricraft.phone.status.duo", online, snapshot.party().members().size());
                ui.textCentered(duo, (sx0 + sx1) / 2, y + 2, 0xFFFFFFFF);
            }
        }
    }

    void drawCoin(int x, int y) {
        ui.round(x, y, x + 7, y + 7, 0xFFB8860B);
        ui.g.fill(x + 1, y + 1, x + 6, y + 6, 0xFFFFD34E);
        ui.g.fill(x + 3, y + 2, x + 4, y + 5, 0xFFB8860B);
    }

    private void drawHeader(PhoneTheme theme) {
        int y = sy0 + 11;
        ui.g.fill(sx0, y, sx1, y + 17, theme.header());
        boolean hover = ui.hovered(sx0, y, sx0 + 18, y + 17);
        if (hover) {
            ui.g.fill(sx0, y, sx0 + 18, y + 17, PhoneTheme.mix(theme.header(), 0xFFFFFFFF, 0.2f));
        }
        ui.text("◀", sx0 + 5, y + 5, theme.headerText());
        ui.hit(sx0, y, sx0 + 18, y + 17, this::back);
        Component title = page == PhonePage.LOCKED && lockedAppId != null ? PhoneText.appName(lockedAppId) : page.title();
        ui.textCentered(title, (sx0 + sx1) / 2, y + 5, theme.headerText());
    }

    private void drawScrollbar(PhoneTheme theme, int top) {
        if (maxScroll <= 0) {
            return;
        }
        int trackHeight = sy1 - top - 4;
        int thumb = Math.max(12, trackHeight * trackHeight / (trackHeight + maxScroll));
        int y = top + 2 + (int) ((trackHeight - thumb) * (scroll / (double) maxScroll));
        ui.g.fill(sx1 - 3, y, sx1 - 1, y + thumb, PhoneTheme.mix(theme.textDim(), theme.background(), 0.4f));
    }

    private void drawBanner(PhoneSnapshot snapshot, PhoneTheme theme) {
        ClientPhoneState.Notification latest = ClientPhoneState.notifications().peekFirst();
        if (latest == null || System.currentTimeMillis() - latest.createdAt() > BANNER_MS) {
            return;
        }
        Component text = PhoneText.format(snapshot, latest.key(), latest.args());
        int x0 = sx0 + 4;
        int x1 = sx1 - 4;
        int textHeight = ui.wrappedHeight(text, x1 - x0 - 8);
        int y0 = sy1 - textHeight - 10;
        int bg = latest.success() ? theme.good() : theme.bad();
        ui.round(x0, y0, x1, y0 + textHeight + 6, PhoneTheme.mix(bg, 0xFF000000, 0.1f));
        ui.wrapped(text, x0 + 4, y0 + 4, x1 - x0 - 8, 0xFFFFFFFF);
    }
}
