package uttt.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoveTest {

    @Test
    void convertsBetweenBoardCellAndGridCoordinates() {
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                Move move = Move.at(row, column);
                assertEquals(row, move.row());
                assertEquals(column, move.column());
            }
        }
        // The centre cell of the top-right board sits on row 1, column 7.
        assertEquals(Move.of(2, 4), Move.at(1, 7));
    }

    @Test
    void reusesCachedInstancesThatEqualNewOnes() {
        assertSame(Move.of(3, 5), Move.of(3, 5));
        assertEquals(new Move(3, 5), Move.of(3, 5));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 9})
    void rejectsIndicesOutsideTheBoard(int index) {
        assertThrows(IllegalArgumentException.class, () -> new Move(index, 0));
        assertThrows(IllegalArgumentException.class, () -> new Move(0, index));
        assertThrows(IllegalArgumentException.class, () -> Move.of(index, 0));
        assertThrows(IllegalArgumentException.class, () -> Move.at(0, index));
    }
}
