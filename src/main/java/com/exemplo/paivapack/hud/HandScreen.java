package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.HandLook;
import com.exemplo.paivapack.paint.Ink;
import java.util.List;
import java.util.function.DoubleConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

/** A mão e a câmera, com o jogo à vista: cada ajuste aparece na hora no item que está na mão. */
public final class HandScreen extends Screen {
    /** Quanto a animação do golpe espera para começar de novo enquanto o ajuste dela muda, em milissegundos. */
    private static final long AGAIN = 700;

    private final Screen back;
    private final Ink ink = new Ink();
    private final CameraType before = net.minecraft.client.Minecraft.getInstance().options.getCameraType();
    private Sheet sheet;
    private long swung;
    private float s = 1;

    public HandScreen(Screen back) {
        super(Component.literal(t("Mão e câmera", "Hand and camera")));
        this.back = back;
        fill();
    }

    private void fill() {
        Config c = PaivaPack.config();
        HandLook h = c.hand;
        Sheet old = sheet;
        sheet = new Sheet(getTitle().getString(), () -> { }, this::onClose);
        sheet.toggle(t("Mão do meu jeito", "My own hand"), () -> c.handLook, v -> c.handLook = v)
                .percent(t("Tamanho", "Size"), 0.1, 2.5, () -> h.size, on(v -> h.size = v));
        distance(t("Para fora", "Outwards"), () -> h.x, on(v -> h.x = v));
        distance(t("Para cima", "Upwards"), () -> h.y, on(v -> h.y = v));
        distance(t("Para perto", "Closer"), () -> h.z, on(v -> h.z = v));
        sheet.head(t("Giro", "Turn"));
        degrees(t("Para a frente", "Forward"), () -> h.turnX, on(v -> h.turnX = v));
        degrees(t("Para o lado", "Sideways"), () -> h.turnY, on(v -> h.turnY = v));
        degrees(t("Deitado", "Tilted"), () -> h.turnZ, on(v -> h.turnZ = v));
        sheet.head(t("Golpe", "Swing"))
                .choice(t("Mostrar", "Show"), List.of(t("Sempre", "Always"), t("Menos arco curto", "Not shortbows"), t("Nunca", "Never")), () -> h.swing, v -> {
                    h.swing = v;
                    c.handLook = true;
                    swing();
                })
                .percent(t("Movimento", "Movement"), 0, 2, () -> h.arc, on(v -> { h.arc = v; swing(); }))
                .percent(t("Velocidade", "Speed"), 0.4, 3, () -> h.speed, on(v -> { h.speed = v; swing(); }))
                .toggle(t("Não acelerar com Haste", "Ignore Haste"), () -> h.steady, v -> h.steady = keep(v))
                .button(t("Testar o golpe", "Test the swing"), () -> { swung = 0; swing(); })
                .head(t("Calma", "Calm"))
                .toggle(t("Mão firme ao virar", "Steady when turning"), () -> h.still, v -> h.still = keep(v))
                .toggle(t("Trocar de item na hora", "Switch items at once"), () -> h.instant, v -> h.instant = keep(v))
                .toggle(t("Arco curto sem puxar", "No shortbow pull"), () -> c.noBowPull, v -> c.noBowPull = v)
                .toggle(t("Sem água na tela", "No water overlay"), () -> c.noWater, v -> c.noWater = v)
                .button(t("Mão ao normal", "Reset the hand"), () -> {
                    c.hand = new HandLook();
                    c.handLook = false;
                    fill();
                });
        if (old != null) sheet.follow(old);
        if (!Edition.FULL) return;
        sheet.head(t("Câmera: pode ferir a regra do Hypixel", "Camera: may break a Hypixel rule"))
                .toggle(t("Câmera do meu jeito", "My own camera"), () -> c.cameraLook, v -> c.cameraLook = v)
                .slider(t("Distância no F5", "F5 distance"), 1, 12, 0.5, () -> c.cameraDistance, v -> {
                    c.cameraDistance = v;
                    c.cameraLook = true;
                    behind(true);
                }, v -> t(Sheet.number(v) + " blocos", Sheet.number(v) + " blocks"))
                .slider(t("Campo de visão", "Field of view"), 25, 150, 5, () -> c.cameraFov == 0 ? 25 : c.cameraFov, v -> {
                    c.cameraFov = v < 30 ? 0 : (int) v;
                    c.cameraLook = true;
                }, v -> v < 30 ? t("o do jogo", "the game's") : (int) v + "°")
                .toggle(t("Ver de costas agora", "Look from behind now"), () -> !minecraft().options.getCameraType().isFirstPerson(), this::behind)
                .toggle(t("F5 atravessa parede", "F5 through walls"), () -> c.freeCamera, v -> c.freeCamera = v);
    }

    private static net.minecraft.client.Minecraft minecraft() { return net.minecraft.client.Minecraft.getInstance(); }

    private void behind(boolean on) { minecraft().options.setCameraType(on ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON); }

    /** Mexer em um ajuste da mão já liga a função: ninguém arrasta um controle para não ver nada mudar. */
    private DoubleConsumer on(DoubleConsumer set) {
        return v -> {
            set.accept(v);
            keep(true);
            behind(false);
        };
    }

    private static boolean keep(boolean v) {
        if (v) PaivaPack.config().handLook = true;
        return v;
    }

    private void distance(String label, java.util.function.DoubleSupplier get, DoubleConsumer set) {
        sheet.slider(label, -2, 2, 0.05, get, set, v -> Math.abs(v) < 0.001 ? "0" : String.format(java.util.Locale.ROOT, "%+.2f", v).replace('.', t(",", ".").charAt(0)));
    }

    private void degrees(String label, java.util.function.DoubleSupplier get, DoubleConsumer set) { sheet.slider(label, -90, 90, 1, get, set, v -> Math.round(v) + "°"); }

    /** Só a animação, na tela do jogador: o jogo só avisa o servidor no golpe de verdade. */
    private void swing() {
        long now = System.currentTimeMillis();
        if (now - swung < AGAIN || minecraft().player == null) return;
        swung = now;
        minecraft().player.swing(InteractionHand.MAIN_HAND, false);
    }

    /** Para os testes: a folha aberta. */
    public Sheet sheet() { return sheet; }

    private double px(double gui) { return gui * minecraft.getWindow().getGuiScale(); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        s = Ink.scale();
        ink.start();
        // Do lado esquerdo: a mão fica à direita
        sheet.draw(ink, false, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), s, px(mouseX), px(mouseY));
        ink.show(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0 || !sheet.covers(px(event.x()))) return false;
        sheet.press(px(event.x()), px(event.y()));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) { return sheet.drag(px(event.x())); }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sheet.release();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY == 0 || !sheet.covers(px(x))) return false;
        sheet.scroll(scrollY);
        return true;
    }

    @Override
    public void removed() {
        minecraft().options.setCameraType(before);
        PaivaPack.config().hand.fix();
        PaivaPack.config().save();
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(back); }

    @Override
    public boolean isPauseScreen() { return false; }
}
