package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.StatusText;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Esconde os números de dano ou encurta: 1.234.567 vira 1.2M. Só muda o que este jogador vê. */
public final class DamageText {
    private static final int CRITICAL = 0xFFD58A;

    private DamageText() { }

    /** Chamado quando o servidor muda o nome de alguma coisa. */
    public static void named(Entity entity) {
        Config c = PaivaPack.config();
        if (!(c.hideDamage || c.compactDamage || c.hideNormalHits) || !(entity instanceof ArmorStand) || !SkyBlock.active()) return;
        Component name = entity.getCustomName();
        if (name == null || !entity.isInvisible()) return;
        String text = Texts.plain(name);
        Boolean critical = StatusText.critical(text);
        if (critical == null) return;
        if (c.hideDamage || c.hideNormalHits && !critical) {
            entity.setCustomNameVisible(false);
            return;
        }
        String shorter = c.compactDamage ? StatusText.damage(text) : null;
        if (shorter == null) return;
        Style style = name.visit((s, part) -> part.isBlank() ? Optional.empty() : Optional.of(s), Style.EMPTY).orElse(Style.EMPTY);
        entity.setCustomName(Component.literal(shorter).withStyle(critical ? style.withColor(CRITICAL) : style));
    }
}
