package com.omegaflowey.boss.boss;

public enum SoulType {
    CYAN("cyan", 0x48F4FF, "忍耐", "Patience"),
    ORANGE("orange", 0xFFA826, "勇気", "Bravery"),
    BLUE("blue", 0x2A5CFF, "誠実", "Integrity"),
    PURPLE("purple", 0xD448FF, "不屈", "Perseverance"),
    GREEN("green", 0x40F252, "親切", "Kindness"),
    YELLOW("yellow", 0xFFF23A, "正義", "Justice");

    private final String id;
    private final int rgb;
    private final String jaName;
    private final String enName;

    SoulType(String id, int rgb, String jaName, String enName) {
        this.id = id;
        this.rgb = rgb;
        this.jaName = jaName;
        this.enName = enName;
    }

    public String getId() {
        return id;
    }

    public int getRgb() {
        return rgb;
    }

    public String getJaName() {
        return jaName;
    }

    public String getEnName() {
        return enName;
    }

    public static SoulType byIndex(int idx) {
        SoulType[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, idx))];
    }
}
