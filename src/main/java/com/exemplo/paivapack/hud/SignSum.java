package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Calculator;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O resultado da conta que se escreve em uma placa. */
public final class SignSum {
    private static final Pattern SUM = Pattern.compile(".*\\d.*[-+*/x^].*\\d.*");
    private static final Ink ink = new Ink();

    private SignSum() { }

    /** Nulo se não é uma conta ou se a opção está desligada. */
    public static String result(String text) {
        if (!PaivaPack.config().signSum || !SkyBlock.active() || text == null || !SUM.matcher(text).matches()) return null;
        return Calculator.written(Calculator.solve(text));
    }

    public static void draw(GuiGraphicsExtractor g, String text) {
        String sum = result(text);
        if (sum == null) return;
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale();
        Type big = Style.HERO.at(s);
        Type small = Style.DETAIL.at(s);
        String hint = t("Tab escreve o resultado", "Tab writes the result");
        String shown = grouped(sum);
        ink.start();
        ink.shaded(big, shown, (window.getWidth() - big.width(shown)) / 2, window.getHeight() * 0.62F, Colors.argb(1, Colors.READY));
        ink.shaded(small, hint, (window.getWidth() - small.width(hint)) / 2, window.getHeight() * 0.62F + 26 * s, Colors.argb(1, 0xD0D0D0));
        ink.show(g);
    }

    private static String grouped(String number) {
        int dot = number.indexOf('.');
        String whole = dot < 0 ? number : number.substring(0, dot);
        return whole.replaceAll("(?<=\\d)(?=(\\d{3})+$)", ",") + (dot < 0 ? "" : number.substring(dot));
    }
}
