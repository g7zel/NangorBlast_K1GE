package nangorblast.view.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nangorblast.core.ActorSnapshot;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.util.Position;

/** Interpolasi pixel antara posisi grid; tidak pernah mengubah model permainan. */
final class ActorAnimator {
    record Frame(char symbol, double row, double col, Position target) {}
    private record Motion(ActorSnapshot actor, double fromRow, double fromCol, long startNanos) {
        Frame frame(long now) {
            double duration = actor.transitionMs() * 1_000_000.0;
            double t = duration <= 0 ? 1 : Math.max(0, Math.min(1, (now - startNanos) / duration));
            Position p = actor.position();
            return new Frame(actor.symbol(), fromRow + (p.row() - fromRow) * t,
                    fromCol + (p.col() - fromCol) * t, p);
        }
    }

    private final Map<Long, Motion> moving = new LinkedHashMap<>();
    private GameSnapshot last;

    void accept(GameSnapshot snapshot, long now) {
        boolean reset = last == null || last.roundId() != snapshot.roundId()
                || last.state() != GameState.PLAYING || snapshot.state() != GameState.PLAYING;
        boolean respawned = last != null && snapshot.playerInvulnerable() && !last.playerInvulnerable();
        Map<Long, Motion> next = new LinkedHashMap<>();
        for (ActorSnapshot actor : snapshot.actors()) {
            Position p = actor.position();
            Motion prior = moving.get(actor.id());
            if (reset || prior == null || (actor.symbol() == '@' && respawned)) {
                next.put(actor.id(), new Motion(actor, p.row(), p.col(), now));
                continue;
            }
            Position old = prior.actor.position();
            if (p.equals(old)) {
                next.put(actor.id(), prior); // update HUD tidak boleh memulai ulang tween
                continue;
            }
            int distance = Math.abs(p.row() - old.row()) + Math.abs(p.col() - old.col());
            if (distance != 1) {
                next.put(actor.id(), new Motion(actor, p.row(), p.col(), now));
            } else {
                Frame frame = prior.frame(now);
                next.put(actor.id(), new Motion(actor, frame.row(), frame.col(), now));
            }
        }
        moving.clear();
        moving.putAll(next);
        last = snapshot;
    }

    List<Frame> frames(long now) {
        List<Frame> result = new ArrayList<>(moving.size());
        for (Motion motion : moving.values()) result.add(motion.frame(now));
        return result;
    }
}
