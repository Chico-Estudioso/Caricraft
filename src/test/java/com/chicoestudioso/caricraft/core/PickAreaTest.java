package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.apricorn.PickArea;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PickAreaTest {
    @Test
    void coversTheWholeCubeOnceStartingAtTheCentre() {
        List<int[]> offsets = PickArea.offsets();
        int side = 2 * PickArea.RADIUS + 1;
        assertEquals(side * side * side, offsets.size());
        assertArrayEquals(new int[] {0, 0, 0}, offsets.get(0));
        Set<String> seen = new HashSet<>();
        for (int[] o : offsets) {
            assertTrue(Math.abs(o[0]) <= PickArea.RADIUS && Math.abs(o[1]) <= PickArea.RADIUS && Math.abs(o[2]) <= PickArea.RADIUS);
            assertTrue(seen.add(o[0] + "," + o[1] + "," + o[2]), "repetido");
        }
    }

    @Test
    void nearestFirstAndUpperFirstOnTies() {
        List<int[]> offsets = PickArea.offsets();
        int last = -1;
        for (int[] o : offsets) {
            int d = o[0] * o[0] + o[1] * o[1] + o[2] * o[2];
            assertTrue(d >= last, "no está ordenado por distancia");
            last = d;
        }
        // A distancia 1, el de arriba va antes que los de los lados y el de abajo, el último.
        assertArrayEquals(new int[] {0, 1, 0}, offsets.get(1));
        assertArrayEquals(new int[] {0, -1, 0}, offsets.get(6));
    }

    @Test
    void limitFollowsDurabilityUnlessCreative() {
        assertEquals(PickArea.MAX_PER_USE, PickArea.limit(500, false));
        assertEquals(7, PickArea.limit(7, false));
        assertEquals(0, PickArea.limit(-3, false));
        assertEquals(PickArea.MAX_PER_USE, PickArea.limit(0, true));
    }
}
