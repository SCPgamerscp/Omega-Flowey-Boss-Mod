package com.omegaflowey.boss.boss;

public enum AttackType {
    NONE("idle_hover"),
    FLAMETHROWER("flamethrower"),
    SHURIKEN_WAVE("shuriken_burst"),
    PELLET_RING("pellet_ring"),
    NUKE_BARRAGE("nuke_drop"),
    VINE_THRUST("vine_thrust"),
    FLYTRAP_INHALE("flytrap_inhale"),
    CHOMPER_VINE("chomper_launch"),
    FINGER_GUN("finger_gun"),
    HYPER_LASER("hyper_laser"),
    PELLET_TRAP("pellet_ring");

    private final String animationName;

    AttackType(String animationName) {
        this.animationName = animationName;
    }

    public String getAnimationName() {
        return animationName;
    }
}
