package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import nangorblast.core.ActorSnapshot;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.model.bomb.BombType;
import nangorblast.util.Position;
import org.junit.jupiter.api.Test;

class ActorAnimatorTest {
    private GameSnapshot snap(long round, GameState state, boolean hurt, ActorSnapshot... actors) {
        return new GameSnapshot(state, 3, 0, 300, BombType.NORMAL, false, 8, 8,
                false, hurt, 5, List.of("...."), List.of("...."), "", List.of(actors), round);
    }

    private ActorSnapshot player(int col) { return new ActorSnapshot(1, '@', new Position(1, col), 200); }

    @Test void adjacentMovementInterpolatesAndHudUpdateDoesNotRestart() {
        ActorAnimator animator = new ActorAnimator();
        animator.accept(snap(1, GameState.PLAYING, false, player(1)), 0);
        animator.accept(snap(1, GameState.PLAYING, false, player(2)), 1_000_000);
        assertEquals(1.5, animator.frames(101_000_000).get(0).col(), .001);
        animator.accept(snap(1, GameState.PLAYING, false, player(2)), 101_000_000);
        assertEquals(2, animator.frames(201_000_000).get(0).col(), .001);
    }

    @Test void respawnAndRoundRestartSnapInsteadOfSlidingAcrossWalls() {
        ActorAnimator animator = new ActorAnimator();
        animator.accept(snap(1, GameState.PLAYING, false, player(2)), 0);
        animator.accept(snap(1, GameState.PLAYING, true, player(1)), 10_000_000);
        assertEquals(1, animator.frames(10_000_000).get(0).col(), .001);
        animator.accept(snap(2, GameState.PLAYING, false, player(2)), 20_000_000);
        assertEquals(2, animator.frames(20_000_000).get(0).col(), .001);
    }

    @Test void nonAdjacentMoveAndDisappearingSpritesDoNotLeaveGhosts() {
        ActorAnimator animator = new ActorAnimator();
        animator.accept(snap(1, GameState.PLAYING, false, player(1)), 0);
        animator.accept(snap(1, GameState.PLAYING, false, player(4)), 10_000_000);
        assertEquals(4, animator.frames(10_000_000).get(0).col(), .001);
        animator.accept(snap(1, GameState.LOSE, false), 20_000_000);
        assertTrue(animator.frames(20_000_000).isEmpty());
    }
}
