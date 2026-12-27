package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/** Os lugares para onde o SkyBlock leva com um comando, e quanto cada um é usado. */
public final class Travel {
    public enum Region { MAIN, HUB, MINING, COMBAT, NATURE, OTHER }

    /** @param id a palavra depois de /warp */
    public record Place(String id, Region region, String pt, String en) {
        public String command() { return id.equals("island") ? "is" : id.equals("hub") ? "hub" : "warp " + id; }
    }

    private static final Pattern WARP = Pattern.compile("warp ([a-z0-9_]{1,32})");
    private static final String USED = "viagem.vezes.";
    private static final String LOCKED = "viagem.fechado.";

    public static final List<Place> PLACES = List.of(
            new Place("island", Region.MAIN, "Minha ilha", "My island"), new Place("hub", Region.MAIN, "Hub", "Hub"),
            new Place("dungeon_hub", Region.MAIN, "Dungeon Hub", "Dungeon Hub"), new Place("garden", Region.MAIN, "Garden", "Garden"),
            new Place("museum", Region.HUB, "Museu", "Museum"), new Place("da", Region.HUB, "Dark Auction", "Dark Auction"),
            new Place("castle", Region.HUB, "Castelo", "Castle"), new Place("crypt", Region.HUB, "Criptas", "Crypts"),
            new Place("wizard", Region.HUB, "Torre do mago", "Wizard Tower"), new Place("stonks", Region.HUB, "Stonks", "Stonks"),
            new Place("taylor", Region.HUB, "Taylor", "Taylor"),
            new Place("gold", Region.MINING, "Golemforge", "Golemforge"), new Place("deep", Region.MINING, "Deep Caverns", "Deep Caverns"),
            new Place("mines", Region.MINING, "Dwarven Mines", "Dwarven Mines"), new Place("forge", Region.MINING, "Forja", "Forge"),
            new Place("crystals", Region.MINING, "Crystal Hollows", "Crystal Hollows"),
            new Place("spider", Region.COMBAT, "Spider's Den", "Spider's Den"), new Place("nest", Region.COMBAT, "Topo do ninho", "Top of the Nest"),
            new Place("end", Region.COMBAT, "The End", "The End"), new Place("drag", Region.COMBAT, "Ninho do dragão", "Dragon's Nest"),
            new Place("void", Region.COMBAT, "Void Sepulture", "Void Sepulture"), new Place("nether", Region.COMBAT, "Crimson Isle", "Crimson Isle"),
            new Place("barn", Region.NATURE, "Celeiro", "Barn"), new Place("desert", Region.NATURE, "Deserto", "Desert"),
            new Place("park", Region.NATURE, "The Park", "The Park"), new Place("howl", Region.NATURE, "Howling Cave", "Howling Cave"),
            new Place("jungle", Region.NATURE, "Selva", "Jungle"),
            new Place("winter", Region.OTHER, "Oficina do Jerry", "Jerry's Workshop"));

    private final Notebook book;

    public Travel(Notebook book) { this.book = book; }

    /** O destino de um comando, sem a barra; nulo se ele não leva a um lugar. */
    public static String target(String command) {
        String clean = command.strip().toLowerCase(java.util.Locale.ROOT);
        if (clean.equals("is") || clean.equals("warp home")) return "island";
        if (clean.equals("hub")) return "hub";
        var m = WARP.matcher(clean);
        return m.matches() ? m.group(1) : null;
    }

    public void arrived(String id) {
        book.add(USED + id, 1);
        book.remove(LOCKED + id);
    }

    public void refused(String id) { book.set(LOCKED + id, 1); }

    public boolean locked(Place place) { return book.has(LOCKED + place.id); }

    /** Os conhecidos e os que o jogador já usou digitando. */
    public List<Place> places() {
        List<Place> all = new ArrayList<>(PLACES);
        for (String id : book.under(USED).keySet()) {
            if (all.stream().noneMatch(p -> p.id.equals(id))) all.add(new Place(id, Region.OTHER, title(id), title(id)));
        }
        return all;
    }

    private static String title(String id) {
        String spaced = id.replace('_', ' ').strip();
        return spaced.isEmpty() ? id : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private long used(Place place) { return book.get(USED + place.id); }

    public List<Place> favorites(int most) {
        return places().stream().filter(p -> used(p) > 0 && !locked(p)).sorted(Comparator.comparingLong(this::used).reversed()).limit(most).toList();
    }

    /** Quem começa com o que foi digitado vem antes; entre iguais, o mais usado. */
    public List<Place> search(String query) {
        if (Search.isEmpty(query)) return List.of();
        String typed = Search.simple(query);
        return places().stream().filter(p -> Search.matches(p.pt + " " + p.en + " " + p.id, query))
                .sorted(Comparator.comparing((Place p) -> locked(p)).thenComparing(p -> !starts(p, typed)).thenComparing(p -> -used(p))).toList();
    }

    private static boolean starts(Place p, String typed) {
        return Search.simple(p.pt).startsWith(typed) || Search.simple(p.en).startsWith(typed) || p.id.startsWith(typed);
    }
}
