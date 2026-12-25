package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.HandLook;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** O item na mão do jeito que o jogador escolheu. Só o desenho muda: o golpe, o arco e o que o servidor recebe são os mesmos. */
public final class HandView {
    private static final String SHORTBOW = "Shortbow: Instantly shoots!";
    /** O último arco visto: a descrição de um item não muda, e outro item é outro objeto. */
    private static WeakReference<ItemStack> bow = new WeakReference<>(null);
    private static boolean quick;

    private HandView() { }

    /** @return nulo com a função desligada */
    public static HandLook look() {
        Config c = PaivaPack.config();
        return c.handLook ? c.hand : null;
    }

    /** O braço inteiro: para fora, para cima e para perto dos olhos. */
    public static void place(PoseStack pose, HumanoidArm arm) {
        HandLook h = look();
        if (h != null && (h.x != 0 || h.y != 0 || h.z != 0)) pose.translate(arm == HumanoidArm.RIGHT ? h.x : -h.x, h.y, h.z);
    }

    /** O item, em volta dele mesmo. */
    public static void shape(PoseStack pose, ItemDisplayContext context) {
        if (!context.firstPerson()) return;
        HandLook h = look();
        if (h != null) {
            float side = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? -1 : 1;
            if (h.turnX != 0) pose.mulPose(Axis.XP.rotationDegrees((float) h.turnX));
            if (h.turnY != 0) pose.mulPose(Axis.YP.rotationDegrees((float) h.turnY * side));
            if (h.turnZ != 0) pose.mulPose(Axis.ZP.rotationDegrees((float) h.turnZ * side));
            if (h.size != 1) pose.scale((float) h.size, (float) h.size, (float) h.size);
        }
        if (PaivaPack.config().smallHand && SkyBlock.active()) pose.scale(0.62F, 0.62F, 0.62F);
    }

    /** Quanto do golpe aparece com este item. */
    public static float swing(float attack, ItemStack item) {
        HandLook h = look();
        return h == null || attack == 0 || h.swings(h.swing == HandLook.NO_SHORTBOW && shortbow(item)) ? attack : 0;
    }

    /** O tamanho do movimento do golpe. */
    public static float arc() {
        HandLook h = look();
        return h == null ? 1 : (float) h.arc;
    }

    /** O arco deste item fica parado, sem a animação de puxar? */
    public static boolean rests(ItemStack item) { return PaivaPack.config().noBowPull && shortbow(item); }

    static boolean shortbow(ItemStack item) {
        if (!(item.getItem() instanceof BowItem)) return false;
        if (bow.get() != item) {
            bow = new WeakReference<>(item);
            quick = SkyBlockItem.lore(item).stream().anyMatch(l -> l.contains(SHORTBOW));
        }
        return quick;
    }
}
