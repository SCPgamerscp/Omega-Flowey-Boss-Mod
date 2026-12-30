package com.omegaflowey.boss.boss;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Pure Java snapshot manager for Omega Flowey's safe in-memory FILE 2 / FILE 3 SAVE & LOAD rewind mechanic.
 * Never touches real Minecraft world saves or player files!
 */
public class SaveLoadSnapshotManager {

    public record Snapshot(double bossX, double bossY, double bossZ, float bossHp,
                           double playerX, double playerY, double playerZ, float playerHp, int tick) {}

    private final Deque<Snapshot> history = new ArrayDeque<>();
    private final int maxHistory;
    private int rewindsUsed = 0;
    private int lastRewindTick = -9999;
    private int cooldownTicks;

    public SaveLoadSnapshotManager(int maxHistory, int cooldownTicks) {
        this.maxHistory = Math.max(5, maxHistory);
        this.cooldownTicks = Math.max(40, cooldownTicks);
    }

    public void record(Snapshot snapshot) {
        history.addLast(snapshot);
        while (history.size() > maxHistory) {
            history.removeFirst();
        }
    }

    public boolean canRewind(int currentTick, int maxAllowedRewinds) {
        return !history.isEmpty()
                && rewindsUsed < Math.max(0, maxAllowedRewinds)
                && (currentTick - lastRewindTick) >= cooldownTicks;
    }

    public Snapshot consumeRewind(int currentTick) {
        if (history.isEmpty()) {
            return null;
        }
        rewindsUsed++;
        lastRewindTick = currentTick;
        // Return oldest buffered snapshot (a few seconds earlier)
        Snapshot target = history.peekFirst();
        history.clear();
        return target;
    }

    public int getRewindsUsed() {
        return rewindsUsed;
    }

    public int getHistorySize() {
        return history.size();
    }

    public void reset() {
        history.clear();
        rewindsUsed = 0;
        lastRewindTick = -9999;
    }
}
