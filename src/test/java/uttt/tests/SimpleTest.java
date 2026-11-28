package uttt.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uttt.UTTTFactory;
import uttt.game.SimulatorInterface;

public class SimpleTest {

	SimulatorInterface simulator;

	@BeforeEach
	public void setUp() throws Exception {
		simulator = UTTTFactory.createSimulator();

	}

	@Test
	public void simpleSetPieceTest() {
		assertNotNull(simulator);
	}

}
