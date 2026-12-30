package com.omegaflowey.boss.boss;

public enum TvExpression {
    NORMAL_SMILE("normal_smile"),
    EVIL_GRIN("evil_grin"),
    BLOODY_EYES("bloody_eyes"),
    STATIC_NOISE_0("static_noise_0"),
    STATIC_NOISE_1("static_noise_1"),
    STATIC_NOISE_2("static_noise_2"),
    REAL_FACE_LAUGH("real_face_laugh"),
    TROLL_IDIOT("troll_idiot"),
    PAIN_DAMAGE("pain_damage"),
    PANIC_NO("panic_no"),
    WARNING_CYAN("warning_cyan"),
    WARNING_ORANGE("warning_orange"),
    WARNING_BLUE("warning_blue"),
    WARNING_PURPLE("warning_purple"),
    WARNING_GREEN("warning_green"),
    WARNING_YELLOW("warning_yellow"),
    WHITE_OUT("white_out");

    private final String textureKey;

    TvExpression(String textureKey) {
        this.textureKey = textureKey;
    }

    public String getTextureKey() {
        return textureKey;
    }

    public static TvExpression warningFor(SoulType soul) {
        return switch (soul) {
            case CYAN -> WARNING_CYAN;
            case ORANGE -> WARNING_ORANGE;
            case BLUE -> WARNING_BLUE;
            case PURPLE -> WARNING_PURPLE;
            case GREEN -> WARNING_GREEN;
            case YELLOW -> WARNING_YELLOW;
        };
    }

    public static TvExpression staticFrame(int tick) {
        return switch (Math.abs(tick / 2) % 3) {
            case 0 -> STATIC_NOISE_0;
            case 1 -> STATIC_NOISE_1;
            default -> STATIC_NOISE_2;
        };
    }

    public static TvExpression fromOrdinalSafe(int ord) {
        TvExpression[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ord))];
    }
}
