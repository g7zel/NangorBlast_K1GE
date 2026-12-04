package nangorblast.core;

import nangorblast.util.Position;

/** Posisi entitas yang boleh dianimasikan GUI; model tetap bergerak di grid. */
public record ActorSnapshot(long id, char symbol, Position position, long transitionMs) {}
