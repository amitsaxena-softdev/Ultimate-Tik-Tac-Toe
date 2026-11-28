package uttt.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LinesTest {

    @Test
    void detectsEveryLine() {
        assertEquals(8, Lines.ALL.length);
        for (int line : Lines.ALL) {
            assertTrue(Lines.hasLine(line));
            assertEquals(line, Lines.lineIn(line));
        }
    }

    @Test
    void ignoresPatternsWithoutALine() {
        assertFalse(Lines.hasLine(0));
        assertFalse(Lines.hasLine(0b010_101_010)); // edges only
        assertFalse(Lines.hasLine(0b110_001_011)); // five marks, still no line
        assertEquals(0, Lines.lineIn(0b010_101_010));
    }

    @Test
    void agreesWithABruteForceCheckForEveryMask() {
        for (int mask = 0; mask <= Lines.FULL; mask++) {
            boolean expected = false;
            for (int line : Lines.ALL) {
                expected |= (mask & line) == line;
            }
            assertEquals(expected, Lines.hasLine(mask), "mask " + Integer.toBinaryString(mask));
        }
    }
}
