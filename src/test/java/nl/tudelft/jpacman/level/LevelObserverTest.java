package nl.tudelft.jpacman.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.tudelft.jpacman.board.Board;
import nl.tudelft.jpacman.board.Square;
import nl.tudelft.jpacman.board.BoardFactory;
import nl.tudelft.jpacman.board.Direction;
import nl.tudelft.jpacman.npc.Ghost;
import nl.tudelft.jpacman.npc.ghost.GhostFactory;
import nl.tudelft.jpacman.points.DefaultPointCalculator;
import nl.tudelft.jpacman.sprite.PacManSprites;

/**
 * Task A1 of SYSC3020 A5: the Observer rule of Level.
 *
 * 
 * Level notifies its observers with levelWon() when no pellets are left, and with levelLost() when
 * no player is alive - checked after every move and once more in start().
 * 
 *
 * 
 * Only the observer is mocked; the level, the board and the player are real objects, so every test
 * really exercises the rule.
 * 
 *
 * 
 * The maps are one row tall: '#' wall, 'P' player start, '.' pellet, ' ' empty. "#P.#" is one
 * pellet, "#P..#" two, "#P .#" one pellet two squares away. The player always starts on 'P' and
 * moves east.
 * 
 */
class LevelObserverTest {

    /**
     * The sprites used to build the real level.
     */
    private final PacManSprites sprites = new PacManSprites();

    /**
     * The mock observer: it only records the calls it receives.
     */
    private Level.LevelObserver observer;

    /**
     * Creates a fresh mock before every test.
     */
    @BeforeEach
    void setUp() {
        observer = mock(Level.LevelObserver.class);
    }

    /**
     * Builds a real level from a text map.
     *
     * 
     * '#' is a wall, 'P' the player's start square, '.' a pellet and ' ' an
     * empty square.
     * 
     *
     * @param rows
     *            the rows of the map
     * @return the level
     */
    private Level makeLevel(String... rows) {
        LevelFactory levels = new LevelFactory(sprites, new GhostFactory(sprites),
            new DefaultPointCalculator());
        MapParser parser = new MapParser(levels, new BoardFactory(sprites));
        return parser.parseMap(Arrays.asList(rows));
    }

    /**
     * Registers a player on the level, which puts it on the 'P' square.
     *
     * @param level
     *            the level
     * @return the registered player
     */
    private Player registerPlayer(Level level) {
        Player player = new PlayerFactory(sprites).createPacMan();
        level.registerPlayer(player);
        return player;
    }

    /**
     * Block P1/E0/A0, on-point of the won boundary: the move eats the last pellet,
     * so levelWon() is called once.
     */
    @Test
    void eatingTheLastPelletNotifiesLevelWonExactlyOnce() {
        Level level = makeLevel("#P.#");
        Player player = registerPlayer(level);
        level.addObserver(observer);
        level.start();

        assertEquals(1, level.remainingPellets());

        level.move(player, Direction.EAST);

        assertEquals(0, level.remainingPellets());
        verify(observer, times(1)).levelWon();
        verify(observer, never()).levelLost();
    }

    /**
     * Block P2/E0/A0, off-point of the won boundary: one pellet is left, so nothing
     * is reported.
     */
    @Test
    void eatingOneOfTwoPelletsNotifiesNothing() {
        Level level = makeLevel("#P..#");
        Player player = registerPlayer(level);
        level.addObserver(observer);
        level.start();

        assertEquals(2, level.remainingPellets());

        level.move(player, Direction.EAST);

        assertEquals(1, level.remainingPellets());
        verifyZeroInteractions(observer);
    }

    /** Block P2/E1/A0: the move lands on an empty square, so nothing is reported. */
    @Test
    void movingOntoAnEmptySquareNotifiesNothing() {
        Level level = makeLevel("#P .#");
        Player player = registerPlayer(level);
        level.addObserver(observer);
        level.start();

        assertEquals(1, level.remainingPellets());

        level.move(player, Direction.EAST);

        Board board = level.getBoard();
        assertEquals(1, level.remainingPellets());
        assertEquals(board.squareAt(2, 0), player.getSquare());
        verifyZeroInteractions(observer);
    }

    /** Block P1/E1/A1: the player runs into a ghost and dies, so levelLost() is called once. */
    @Test
    void movingIntoAGhostNotifiesLevelLostExactlyOnce() {
        Level level = makeLevel("#P .#");
        Player player = registerPlayer(level);
        Ghost ghost = new GhostFactory(sprites).createBlinky();
        Board board = level.getBoard();
        ghost.occupy(board.squareAt(2, 0));
        level.addObserver(observer);
        level.start();

        assertTrue(player.isAlive());

        level.move(player, Direction.EAST);

        assertFalse(player.isAlive());
        assertEquals(1, level.remainingPellets());
        verify(observer, times(1)).levelLost();
        verify(observer, never()).levelWon();
    }

    /** Block N1: start() with no player registered, so levelLost() is called once. */
    @Test
    void startingWithoutAPlayerNotifiesLevelLostExactlyOnce() {
        Level level = makeLevel("#P.#");
        level.addObserver(observer);

        level.start();

        assertTrue(level.isInProgress());
        assertEquals(1, level.remainingPellets());
        verify(observer, times(1)).levelLost();
        verify(observer, never()).levelWon();
    }

    /** Block N2: start() with no pellets on the board, so levelWon() is called once. */
    @Test
    void startingWithoutPelletsNotifiesLevelWonExactlyOnce() {
        Level level = makeLevel("#P#");
        registerPlayer(level);
        level.addObserver(observer);

        level.start();

        assertTrue(level.isInProgress());
        assertEquals(0, level.remainingPellets());
        verify(observer, times(1)).levelWon();
        verify(observer, never()).levelLost();
    }

    /** Block N0: start() with a player and pellets, so nothing is reported. */
    @Test
    void startingWithAPlayerAndPelletsNotifiesNothing() {
        Level level = makeLevel("#P.#");
        registerPlayer(level);
        level.addObserver(observer);

        level.start();

        assertTrue(level.isInProgress());
        assertEquals(1, level.remainingPellets());
        verifyZeroInteractions(observer);
    }

    /** Block S1: the level was never started, so the move does nothing at all. */
    @Test
    void movingOnALevelThatWasNotStartedDoesNothing() {
        Level level = makeLevel("#P.#");
        Player player = registerPlayer(level);
        level.addObserver(observer);

        level.move(player, Direction.EAST);

        Board board = level.getBoard();
        assertEquals(board.squareAt(1, 0), player.getSquare());
        assertEquals(1, level.remainingPellets());
        verifyZeroInteractions(observer);
    }

    /** Block N3: the level is started twice in a row so it doesn't process the second start. '**/
    @Test
    void startReturnsEarlyWhenInProgress() {
        Level level = makeLevel("#P.#");
        level.start();
        assertEquals(true, level.isInProgress());

        level.addObserver(observer);

        level.start();
        assertEquals(true, level.isInProgress());
        verifyZeroInteractions(observer);
    }

    /** Block O0: observer is removed. **/
    @Test
    void removeObserverRemovesTheObserver() {
        Level level = makeLevel("#P.#");
        level.addObserver(observer);
        level.removeObserver(observer);

        level.start();

        verifyZeroInteractions(observer);
    }

    /** Block G0: the ghost does not move. **/

    @Test
    void whenNextMoveIsNullGhostDoesNotMove() {
        AtomicBoolean nextMoveCalled = new AtomicBoolean(false); // needs to be atomic to be used in ghost method

        Ghost ghost = new Ghost(new java.util.HashMap<>(), 100, 1) { // ghost that moves null
            @Override
            public Direction nextMove() {
                nextMoveCalled.set(true);
                return null;
            }

            @Override
            public Optional<Direction> nextAiMove() {
                return Optional.empty();
            }
        };

        GhostFactory customGhosts = new GhostFactory(sprites) { // creates the null ghost in place of blinky
            @Override
            public Ghost createBlinky() {
                return ghost;
            }
        };

        LevelFactory levels = new LevelFactory(sprites, customGhosts, new DefaultPointCalculator()); // test specific version of makeLevel
        MapParser parser = new MapParser(levels, new BoardFactory(sprites));
        Level level = parser.parseMap(Arrays.asList("#P .G#"));
        registerPlayer(level);
        Square initialGhostSquare = ghost.getSquare();

        level.start();

        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(500);
        while (!nextMoveCalled.get() && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        } // ghosts take time to do their thing on a seperate process so the test needs to wait

        assertEquals(true, nextMoveCalled.get());
        assertEquals(initialGhostSquare, ghost.getSquare());
    }

    /**
     * Block P1/E0/A1/S0 the level is only won once
     */
    @Test
    void levelWonNotifiedOnlyOnceAfterWinning() {
        Level level = makeLevel("#P.#");
        Player player = registerPlayer(level);
        Level.LevelObserver observer = mock(Level.LevelObserver.class);
        level.addObserver(observer);

        level.start();

        level.move(player, Direction.EAST);
        assertEquals(0, level.remainingPellets());
        verify(observer, times(1)).levelWon();

        // Subsequent move (even into a wall, such as WEST back into '#')
        level.move(player, Direction.WEST);

        // Expect levelWon() to still have been called only once overall
        verify(observer, times(1)).levelWon();
        verify(observer, never()).levelLost();
    }
}
