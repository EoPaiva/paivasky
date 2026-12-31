package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.InviteList.Book;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InviteListTest {
    private static Book book(String... all) {
        Book b = new Book();
        for (String s : all) {
            String[] p = s.split(" ");
            InviteList.add(b, p[0]).wants.put(p[1], Integer.parseInt(p[2]));
        }
        return b;
    }

    private static List<String> next(Book b, String critter, String... party) { return InviteList.next(b, critter, List.of(party), 4 - party.length, "Fora"::equals); }

    @Test
    void whoIsCalledFirst() {
        Book b = book("Caio Tepid 2", "Ana Tepid 1", "Beto Tepid 2", "Dora Gazer 1", "Fora Tepid 1");
        assertEquals(List.of("Ana", "Caio", "Beto"), next(b, "Tepid", "Eu"), "os empatados ficam na ordem da lista");
        assertEquals(List.of("Caio", "Beto"), next(b, "Tepid", "Eu", "ANA"));
        assertEquals(List.of("Dora"), next(b, "Gazer", "Eu"));
        InviteList.find(b, "fora").always = true;
        assertEquals("Fora", next(b, "Tepid", "Eu").get(1));
        InviteList.find(b, "fora").always = false;
        b.online = false;
        assertTrue(next(b, "Tepid", "Eu").contains("Fora"));
        b.duo = "Dora";
        assertEquals(List.of("Dora", "Ana", "Fora"), next(b, "Tepid", "Eu"));
        assertEquals(List.of(), next(b, "Tepid", "Eu", "A", "B", "C"));
        assertEquals(List.of(), next(new Book(), "Tepid", "Eu"), "ninguém vem cadastrado");
    }

    @Test
    void whatAFriendFoundLeavesTheList() {
        Book b = book("Ana Tepid 1", "Beto Tepid 3", "Caio Tepid 3", "Dora Tepid 7", "Ana Gazer 4");
        assertEquals(Set.of("Tepid"), InviteList.found(b, "ana", Set.of("TEPID", "MACAW"), 9));
        assertEquals("[1, 1, 2]", List.of("Beto", "Caio", "Dora").stream().map(n -> InviteList.find(b, n).wants.get("Tepid")).toList().toString());
        assertEquals("{Gazer=4}", InviteList.find(b, "Ana").wants.toString(), "o que ele ainda quer fica");
        assertEquals(9, InviteList.find(b, "Ana").checked);
    }

    @Test
    void aSheetReadTwiceChangesNothing() {
        Book b = book("Ana Tepid 5", "Eva Gazer 1");
        String csv = "\uFEFF\"tepid\",Outra,Mantis Shrimp\r\nBeto,x,Ana\r\n,,\r\n\"Ana\",y,nome com espaço\r\nBETO,,\r\n";
        assertEquals(3, InviteList.read(b, csv));
        String after = new com.google.gson.Gson().toJson(b);
        assertEquals(0, InviteList.read(b, csv));
        assertEquals(after, new com.google.gson.Gson().toJson(b));
        assertEquals("{Mantis Shrimp=1, Tepid=3}", InviteList.find(b, "Ana").wants.toString());
        assertEquals("{Tepid=1}", InviteList.find(b, "Beto").wants.toString());
        assertEquals("{Gazer=1}", InviteList.find(b, "Eva").wants.toString());
        for (String bad : new String[] {null, "", "a,b\nc,d", "Tepid,tepid\nAna,Beto", "Tepid\n\"Ana"}) assertEquals(-1, InviteList.read(new Book(), bad), "" + bad);
    }

    @Test
    void whatIsWrittenComesBack() {
        Book b = book("Ana Tepid 1", "Beto Tepid 2", "Beto Gazer 1", "Caio Gazer 1");
        String csv = InviteList.write(b);
        assertEquals("Tepid,Gazer\nAna,Beto\nBeto,Caio\n", csv);
        Book c = new Book();
        InviteList.read(c, csv);
        assertEquals("[Ana, Beto, Caio]", c.friends.stream().map(f -> f.name).toList().toString());
        assertEquals(csv, InviteList.write(c));
    }

    @Test
    void aBrokenFileIsCleaned() {
        Book b = new com.google.gson.Gson().fromJson("{friends:[null,{name:'Ana',wants:{Tepid:99,Bicho:1}},{name:'ana'},{name:'nome ruim'},{name:'Beto',wants:null}],duo:'x y',until:900}", Book.class);
        InviteList.fix(b);
        assertEquals("[Ana, Beto] {Tepid=10} 30", b.friends.stream().map(f -> f.name).toList() + " " + b.friends.getFirst().wants + " " + b.duo + b.until);
        for (int i = 0; i < 10; i++) InviteList.step(b.friends.getLast(), "Gazer");
        assertEquals("{Gazer=10}", b.friends.getLast().wants.toString());
        InviteList.step(b.friends.getLast(), "Gazer");
        assertEquals("{}", b.friends.getLast().wants.toString());
        assertNull(InviteList.add(b, "a b"));
        InviteList.remove(b, "ANA");
        assertEquals(1, b.friends.size());
    }
}
