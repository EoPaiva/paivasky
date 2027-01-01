package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.GardenText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As pragas do Garden. Cada uma é uma cabeça em um suporte invisível, e a imagem da cabeça diz qual é. */
public final class Pests {
    private static final int COLOR = 0xFF8A5C;
    private static final double HALF = 0.42;
    private static final Map<Entity, String> found = new LinkedHashMap<>();

    private Pests() { }

    static void register(Config c) {
        SkyBlock.onLeave(found::clear);
        Entities.watch(() -> c.pestMarks && here(), found::clear, e -> {
            if (!(e instanceof ArmorStand stand) || !e.isAlive()) return;
            String name = GardenText.pestOf(Skins.of(stand.getItemBySlot(EquipmentSlot.HEAD)));
            if (name != null) found.put(e, name);
        });
        WorldDrawing.add(camera -> { if (c.pestMarks && !found.isEmpty() && here()) draw(c, camera); });
    }

    static boolean here() { return Farming.inGarden(); }

    private static boolean esp() { return Edition.FULL && PaivaPack.config().pestEsp; }

    /** Para os testes: as que são marcadas agora. */
    public static java.util.List<String> shown() { return found.entrySet().stream().filter(e -> esp() || Entities.sees(head(e.getKey()))).map(Map.Entry::getValue).sorted().toList(); }

    /** O meio da cabeça, onde o jogo a desenha neste quadro. */
    private static Vec3 head(Entity e) { return Entities.box(e).getBottomCenter().add(0, e.getEyeHeight(), 0); }

    private static void draw(Config c, Vec3 camera) {
        boolean esp = esp();
        Vec3 aim = camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5));
        found.forEach((e, name) -> {
            if (e.isRemoved() || !e.isAlive()) return;
            Vec3 at = head(e);
            if (!esp && !Entities.sees(at)) return;
            AABB box = new AABB(at, at).inflate(HALF);
            if (esp) Draw.through(Kind.PEST, box, COLOR);
            else Draw.visible(Kind.PEST, box, COLOR);
            Draw.name(Kind.PEST, at.add(0, 0.8, 0), name, COLOR, false);
            if (!c.pestLines) return;
            if (esp) Draw.line(Kind.PEST_LINE, aim, at, COLOR, 2.5F);
            else Draw.sight(Kind.PEST_LINE, aim, at, COLOR, 1);
        });
    }
}
