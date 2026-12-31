package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Places;
import com.exemplo.paivapack.core.Places.Spot;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractSkullBlock;

/** O que se acha uma vez por perfil: Fairy Souls, Enigma Souls e relíquias. O mod lembra as que o jogador já pegou e marca as que faltam. */
final class Finds {
    private static final int SHOWN = 4;
    private static final double REACH = 8;
    private static final int NEAR = 4;

    private final String key;
    private final String name;
    private final int color;
    private final BooleanSupplier on;
    private final Function<String, List<Spot>> places;
    private List<Spot> left = List.of();
    private int all;

    /** @param key onde as já pegas ficam nas anotações @param got se a mensagem diz que o jogador pegou uma, agora ou antes */
    private Finds(String panel, String key, String name, String namePt, int color, BooleanSupplier on, Function<String, List<Spot>> places, Predicate<String> got) {
        this.key = key;
        this.name = name;
        this.color = color;
        this.on = on;
        this.places = places;
        Hud.add(new Panel(panel, namePt, name + "s", Stack.Side.LEFT, on, this::rows, () -> List.of(Row.bar(key.equals("soul") ? "Hub" : name + "s", "19/28", Colors.WHITE, 0.68))));
        SkyBlock.onLeave(() -> left = List.of());
        SkyBlock.onRead(this::read);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            // Vale mesmo com a função desligada: quem ligar depois já começa com as que pegou
            if (!overlay && SkyBlock.active() && got.test(Texts.plain(message).strip())) found();
        });
        WorldDrawing.add(camera -> { if (on.getAsBoolean()) for (Spot s : left) Draw.place(Kind.FINDS, new BlockPos(s.x(), s.y(), s.z()), color, name); });
    }

    static void register() {
        new Finds("almas", "soul", "Fairy Soul", "Fairy Souls", Colors.MYTHIC, () -> PaivaPack.config().fairySouls, Places::souls,
                m -> m.startsWith("SOUL! You found a Fairy Soul!") || m.equals("You have already found that Fairy Soul!"));
        new Finds("enigma", "enigma", "Enigma Soul", "Enigma Souls", 0xB57BFF, () -> PaivaPack.config().enigmaSouls, area -> area.equals("The Rift") ? Places.enigmas() : List.of(),
                m -> m.equals("SOUL! You unlocked an Enigma Soul!") || m.equals("You have already found that Enigma Soul!"));
        new Finds("reliquias", "reliquia", "Relic", "Relíquias", 0xFFD58A, () -> PaivaPack.config().spiderRelics, area -> area.equals("Spider's Den") ? Places.relics() : List.of(),
                m -> m.equals("You've already found this relic!") || m.matches("\\+10,000 Coins! \\(\\d+/28 Relics\\)"));
    }

    private String key(Spot s) { return key + "." + SkyBlock.area() + "." + s.key(); }

    private void read() {
        if (!on.getAsBoolean()) return;
        List<Spot> here = places.apply(SkyBlock.area());
        all = here.size();
        if (all == 0) {
            left = List.of();
            return;
        }
        var me = Minecraft.getInstance().player;
        Set<String> book = got();
        left = here.stream().filter(s -> !Places.taken(book, s)).sorted(Comparator.comparingDouble(s -> s.away(me.getX(), me.getY(), me.getZ()))).limit(SHOWN).map(this::exact).toList();
    }

    /** As chaves dos lugares já pegos nesta ilha: "x,y,z". */
    private Set<String> got() { return Notes.book().under(key + "." + SkyBlock.area() + ".").keySet(); }

    private Spot exact(Spot s) { return key.equals("reliquia") ? head(Minecraft.getInstance().level, s) : s; }

    /** O mapa aberto marca onde se fica de pé perto da relíquia: se o bloco dela já carregou, a marca vai para ele. */
    static Spot head(Level level, Spot s) {
        BlockPos from = new BlockPos(s.x(), s.y(), s.z());
        if (!level.isLoaded(from)) return s;
        return BlockPos.findClosestMatch(from, NEAR, NEAR, p -> level.getBlockState(p).getBlock() instanceof AbstractSkullBlock)
                .map(p -> new Spot(p.getX(), p.getY(), p.getZ())).orElse(s);
    }

    private void found() {
        var me = Minecraft.getInstance().player;
        Set<String> book = got();
        places.apply(SkyBlock.area()).stream().filter(s -> s.away(me.getX(), me.getY(), me.getZ()) < REACH && !Places.taken(book, s))
                .min(Comparator.comparingDouble(s -> s.away(me.getX(), me.getY(), me.getZ()))).ifPresent(s -> Notes.book().set(key(s), 1));
        read();
    }

    private List<Row> rows() {
        if (all == 0 || places.apply(SkyBlock.area()).isEmpty()) return List.of();
        int done = Notes.book().under(key + "." + SkyBlock.area() + ".").size();
        String title = key.equals("soul") ? SkyBlock.area() : key.equals("reliquia") ? t("Relíquias", "Relics") : "Enigma Souls";
        return List.of(done >= all ? Row.of(title, t("completo", "complete"), Colors.READY) : Row.bar(title, done + "/" + all, Colors.WHITE, (double) done / all));
    }
}
