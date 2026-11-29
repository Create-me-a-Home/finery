package dev.cmh.finery.gui;

import dev.cmh.finery.gui.EffectSummary.Contribution;
import dev.cmh.finery.gui.EffectSummary.Total;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectSummaryTest {
    static final Contribution HELMET = new Contribution("minecraft:iron_helmet", "Iron Helmet", "armor", 0, 2);
    static final Contribution CHEST = new Contribution("minecraft:iron_chestplate", "Iron Chestplate", "armor", 0, 6);
    static final Contribution GLOVES = new Contribution("aether:diamond_gloves", "Diamond Gloves", "attack_damage", 0, 0.75);

    @Test
    void same_effect_of_several_items_is_added() {
        assertEquals(List.of(new Total("armor", 0, 8, List.of(HELMET, CHEST))), EffectSummary.sum(List.of(HELMET, CHEST)));
    }

    @Test
    void effects_keep_the_order_they_first_appear_in() {
        assertEquals(List.of("attack_damage", "armor"), EffectSummary.sum(List.of(GLOVES, HELMET, CHEST)).stream().map(Total::attribute).toList());
    }

    @Test
    void operations_are_not_mixed() {
        Contribution percent = new Contribution("x:ring", "Ring", "armor", 1, 0.1);
        assertEquals(2, EffectSummary.sum(List.of(HELMET, percent)).size());
    }

    @Test
    void effects_that_cancel_out_are_left_out() {
        Contribution minus = new Contribution("x:curse", "Curse", "armor", 0, -2);
        assertEquals(List.of(), EffectSummary.sum(List.of(HELMET, minus)));
    }
}
