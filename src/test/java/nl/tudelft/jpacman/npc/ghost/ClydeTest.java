package nl.tudelft.jpacman.npc.ghost;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import nl.tudelft.jpacman.board.Board;
import nl.tudelft.jpacman.board.BoardFactory;
import nl.tudelft.jpacman.board.Direction;
import nl.tudelft.jpacman.level.Level;
import nl.tudelft.jpacman.level.LevelFactory;
import nl.tudelft.jpacman.level.MapParser;
import nl.tudelft.jpacman.level.Player;
import nl.tudelft.jpacman.level.PlayerFactory;
import nl.tudelft.jpacman.points.DefaultPointCalculator;
import nl.tudelft.jpacman.sprite.PacManSprites;

/**
 * Task A2 of SYSC3020 A5: the numeric rule of Clyde.
 *
 * 
 * Clyde.nextAiMove() moves away from the nearest player while the shortest path to it is at most
 * SHYNESS (8) steps long, and towards the player when the path is 9 steps or longer. With no
 * player, or no path to one, no move is proposed.
 * 
 *
 * 
 * The board is one straight corridor of open squares between two walls:
 * 
 *
 * 
 * ##############################
 * #                            #
 * ##############################
 * 
 *
 * 
 * The walls close both ends, so the only way from one square to another is straight along it: the
 * number of steps between two squares is exactly the number of columns between them.
 * 
 *
 * 
 * Clyde always stands on the same column and the player is always west of him - so "away from the
 * player" is always EAST and "towards the player" is always WEST.
 * 
 */
class ClydeTest {

    /**
     * The sprites used to build the real board.
     */
    private final PacManSprites sprites = new PacManSprites();

    /**
     * The column of the corridor on which Clyde stands.
     */
    private static final int CLYDE_X = 20;

    /**
     * The row of the corridor.
     */
    private static final int CORRIDOR_Y = 1;

    /**
     * The number of open squares in the corridor.
     */
    private static final int CORRIDOR_LENGTH = 28;

    /**
     * The number of steps at which Clyde stops being shy - the boundary of the
     * rule, the value of {@code Clyde.SHYNESS}.
     */
    private static final int SHYNESS_STEPS = 10;

    /**
     * One step beyond the boundary: the player is just too far away.
     */
    private static final int ONE_STEP_PAST_SHYNESS = SHYNESS_STEPS + 1;

    /**
     * Comfortably beyond the boundary.
     */
    private static final int FAR_AWAY_STEPS = SHYNESS_STEPS + 4;

    /**
     * The number of columns between Clyde and the wall that separates him from
     * the player.
     */
    private static final int WALL_OFFSET = 4;

    /**
     * Builds the corridor board, without a wall inside the corridor.
     *
     * @return the board
     */
    private Board corridorBoard() {
        return corridorBoardWithWallAt(-1);
    }

    /**
     * Builds the corridor board, with one wall inside the corridor.
     *
     * @param wallAt
     *            the column of that wall, or -1 for a corridor without a wall
     * @return the board
     */
    private Board corridorBoardWithWallAt(int wallAt) {
        StringBuilder corridor = new StringBuilder();
        corridor.append('#');
        for (int x = 1; x <= CORRIDOR_LENGTH; x++) {
            if (x == wallAt) {
                corridor.append('#');
            } else {
                corridor.append(' ');
            }
        }
        corridor.append('#');

        StringBuilder walls = new StringBuilder();
        for (int x = 0; x < CORRIDOR_LENGTH + 2; x++) {
            walls.append('#');
        }

        LevelFactory levels = new LevelFactory(sprites, new GhostFactory(sprites),
            new DefaultPointCalculator());
        MapParser parser = new MapParser(levels, new BoardFactory(sprites));
        Level level = parser.parseMap(Arrays.asList(walls.toString(), corridor.toString(),
            walls.toString()));
        return level.getBoard();
    }

    /**
     * Creates a Clyde and puts him on his column of the corridor.
     *
     * @param board
     *            the board
     * @return the ghost
     */
    private Clyde placeClyde(Board board) {
        Clyde clyde = (Clyde) new GhostFactory(sprites).createClyde();
        clyde.occupy(board.squareAt(CLYDE_X, CORRIDOR_Y));
        return clyde;
    }

    /**
     * Puts a player on the corridor, the given number of steps west of Clyde.
     *
     * @param board
     *            the board
     * @param steps
     *            the number of steps between the player and Clyde
     * @return the player
     */
    private Player placePlayerStepsAway(Board board, int steps) {
        Player player = new PlayerFactory(sprites).createPacMan();
        player.occupy(board.squareAt(CLYDE_X - steps, CORRIDOR_Y));
        return player;
    }

    /** Block D1, on-point of the boundary: the player is 8 steps away, so Clyde moves away. */
    @Test
    void clydeMovesAwayFromPlayerWhenTenStepsAway() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, SHYNESS_STEPS);

        assertEquals(Optional.of(Direction.EAST), clyde.nextAiMove());
    }

    /**
     * Block D2, off-point of the boundary: the player is 9 steps away, so Clyde moves
     * towards him.
     */
    @Test
    void clydeMovesTowardsPlayerWhenElevenStepsAway() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, ONE_STEP_PAST_SHYNESS);

        assertEquals(Optional.of(Direction.WEST), clyde.nextAiMove());
    }

    /** Block D2: far away from the player, so Clyde moves towards him. */
    @Test
    void clydeMovesTowardsPlayerWhenFarAway() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, FAR_AWAY_STEPS);

        assertEquals(Optional.of(Direction.WEST), clyde.nextAiMove());
    }

    /** Block D1: right next to the player, so Clyde moves away from him. */
    @Test
    void clydeMovesAwayFromPlayerWhenNextToPlayer() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, 1);

        assertEquals(Optional.of(Direction.EAST), clyde.nextAiMove());
    }

    /** Block D0: the player stands on Clyde's square, so there is no path and no move. */
    @Test
    void clydeHasNoMoveWhenStandingOnThePlayer() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, 0);

        assertEquals(Optional.empty(), clyde.nextAiMove());
    }

    /** Block U0: no player on the board, so no move. */
    @Test
    void clydeHasNoMoveWhenThereIsNoPlayer() {
        Board board = corridorBoard();
        Clyde clyde = placeClyde(board);

        assertEquals(Optional.empty(), clyde.nextAiMove());
    }

    /** Block U0/U1: the player cannot be reached, so no move. */
    @Test
    void clydeHasNoMoveWhenThePlayerCannotBeReached() {
        Board board = corridorBoardWithWallAt(CLYDE_X - WALL_OFFSET);
        Clyde clyde = placeClyde(board);
        placePlayerStepsAway(board, SHYNESS_STEPS);

        assertEquals(Optional.empty(), clyde.nextAiMove());
    }
}
