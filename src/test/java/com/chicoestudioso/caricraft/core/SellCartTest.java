package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.cobbleverse.SellCart;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellCartTest {
    @Test
    void marksUpToTheSalesLeftAndUnmarksOnSecondTap() {
        SellCart cart = new SellCart();
        assertEquals(SellCart.Toggle.MARKED, cart.toggle("a", 2));
        assertEquals(SellCart.Toggle.MARKED, cart.toggle("b", 2));
        assertEquals(SellCart.Toggle.FULL, cart.toggle("c", 2), "no se marcan más de los que quedan por vender hoy");
        assertEquals(SellCart.Toggle.UNMARKED, cart.toggle("a", 2), "tocar otra vez desmarca, aunque esté lleno");
        assertEquals(SellCart.Toggle.MARKED, cart.toggle("c", 2));
        assertEquals(List.of("b", "c"), cart.marked(), "en el orden en que se marcaron");
        assertEquals(SellCart.Toggle.FULL, new SellCart().toggle("x", 0));
    }

    @Test
    void forgetsWhatIsGoneAndTrimsToTheSalesLeft() {
        SellCart cart = new SellCart();
        for (String id : List.of("a", "b", "c", "d")) {
            cart.toggle(id, 10);
        }
        cart.retain(Set.of("a", "c", "d")::contains);
        assertEquals(List.of("a", "c", "d"), cart.marked());
        cart.trim(2);
        assertEquals(List.of("a", "c"), cart.marked());
        cart.unmark("a");
        assertFalse(cart.isMarked("a"));
        assertTrue(cart.isMarked("c"));
        cart.clear();
        assertEquals(0, cart.size());
    }

    @Test
    void boxIsClampedToThePc() {
        SellCart cart = new SellCart();
        assertEquals(-1, cart.box(), "empieza mirando el equipo");
        cart.showBox(4, 30);
        assertEquals(4, cart.box());
        cart.showBox(99, 30);
        assertEquals(29, cart.box());
        cart.showBox(500, 400);
        assertEquals(SellCart.MAX_BOXES - 1, cart.box());
        cart.showBox(3, 0);
        assertEquals(0, cart.box(), "sin cajas sigue en el PC, en la 0 (la vista dice que no hay)");
        cart.showBox(-1, 30);
        assertEquals(-1, cart.box());
    }
}
