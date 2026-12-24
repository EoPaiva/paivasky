package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Os nomes que flutuam em cima dos pets. A lista é refeita algumas vezes por segundo, para o desenho só consultar. */
public final class PetTags {
    private static final Pattern PET = Pattern.compile("\\[Lv\\d+] \\w{1,16}'s? .+");
    private static Set<Integer> hidden = Set.of();
    private static Set<Integer> next = new HashSet<>();

    private PetTags() { }

    static void register() {
        Entities.watch(() -> PaivaPack.config().petNames, () -> next = new HashSet<>(), e -> {
            if (e instanceof ArmorStand && e.hasCustomName() && PET.matcher(Texts.plain(e.getCustomName())).matches()) next.add(e.getId());
        }, () -> hidden = next);
        SkyBlock.onLeave(() -> hidden = Set.of());
    }

    public static boolean hides(Entity e) { return !hidden.isEmpty() && hidden.contains(e.getId()); }
}
