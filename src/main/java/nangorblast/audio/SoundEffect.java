package nangorblast.audio;

import nangorblast.core.GameEvent;

/** File suara original per event; tidak mengetahui aturan gameplay. */
public enum SoundEffect {
    BOMB_PLACE("bomb_place.wav"),
    EXPLOSION("explosion.wav"),
    POWER_UP("power_up.wav"),
    PLAYER_HIT("player_hit.wav"),
    ICE_SLIDE("ice_slide.wav"),
    BOSS_WARNING("boss_warning.wav"),
    BOSS_DEFEAT("boss_defeat.wav"),
    WIN("win.wav"),
    LOSE("lose.wav");

    private final String fileName;

    SoundEffect(String fileName) { this.fileName = fileName; }
    public String resource() { return "/sounds/" + fileName; }

    public static SoundEffect fromEvent(GameEvent event) {
        return switch (event) {
            case BOMB_PLACED -> BOMB_PLACE;
            case BOMB_EXPLODED -> EXPLOSION;
            case POWERUP_COLLECTED -> POWER_UP;
            case PLAYER_HIT -> PLAYER_HIT;
            case ICE_SLIDE_STARTED -> ICE_SLIDE;
            case BOSS_WARNING -> BOSS_WARNING;
            case BOSS_KILLED -> BOSS_DEFEAT;
            case GAME_WON -> WIN;
            case GAME_LOST -> LOSE;
            default -> null;
        };
    }
}
