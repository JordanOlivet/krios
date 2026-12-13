package io.lakio.krios.storage.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import io.lakio.krios.storage.logic.ConsoleQuery.Sort;
import org.junit.jupiter.api.Test;

class ConsoleQueryTest {

    record Entry(String name, String id, int count) {
    }

    private static final Entry COBBLE = new Entry("Cobblestone", "minecraft:cobblestone", 4100);
    private static final Entry COAL = new Entry("Coal", "minecraft:coal", 1900);
    private static final Entry IRON = new Entry("Iron Ingot", "minecraft:iron_ingot", 1100);
    private static final Entry CHIP = new Entry("Compute Chip", "krios_core:compute_chip", 1900);
    private static final List<Entry> ALL = List.of(IRON, COAL, CHIP, COBBLE);

    private static List<Entry> view(String search, Sort sort) {
        return ConsoleQuery.view(ALL, search, sort, Entry::name, Entry::id, Entry::count);
    }

    @Test
    void theMostHeldComeFirstThenTheName() {
        assertEquals(List.of(COBBLE, COAL, CHIP, IRON), view("", Sort.COUNT), "1900 each: Coal before Compute Chip");
    }

    @Test
    void byNameIsAToZWhateverTheCase() {
        assertEquals(List.of(COAL, COBBLE, CHIP, IRON), view("", Sort.NAME));
    }

    @Test
    void theSortSwitchesBetweenItsTwoOrders() {
        assertEquals(Sort.NAME, Sort.COUNT.next());
        assertEquals(Sort.COUNT, Sort.NAME.next());
    }

    @Test
    void aSearchKeepsWhatHoldsEveryWordInTheNameOrTheId() {
        assertEquals(List.of(COBBLE, COAL), view("co", Sort.COUNT).subList(0, 2));
        assertEquals(List.of(IRON), view("IRON", Sort.COUNT), "any case");
        assertEquals(List.of(CHIP), view("krios", Sort.COUNT), "the id's mod");
        assertEquals(List.of(IRON), view("ingot iron", Sort.COUNT), "every word, any order");
        assertEquals(List.of(), view("iron coal", Sort.COUNT), "a word no entry holds");
        assertEquals(ALL.size(), view("   ", Sort.NAME).size(), "blanks keep everything");
    }

    @Test
    void aCountFitsFourCharactersAndNeverShowsMore() {
        assertEquals("0", ConsoleQuery.compact(0));
        assertEquals("999", ConsoleQuery.compact(999));
        assertEquals("1k", ConsoleQuery.compact(1000));
        assertEquals("1.2k", ConsoleQuery.compact(1299));
        assertEquals("9.9k", ConsoleQuery.compact(9999));
        assertEquals("18k", ConsoleQuery.compact(18_400));
        assertEquals("999k", ConsoleQuery.compact(999_999));
        assertEquals("1.5M", ConsoleQuery.compact(1_500_000));
        assertEquals("2.1G", ConsoleQuery.compact(Integer.MAX_VALUE));
    }
}
