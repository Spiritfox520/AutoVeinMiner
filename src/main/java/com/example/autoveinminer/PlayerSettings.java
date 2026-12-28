package com.example.autoveinminer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerSettings {

    private static final Set<UUID> DISABLED_PLAYERS =
            ConcurrentHashMap.newKeySet();

    private PlayerSettings() {
    }

    /**
     * 检查玩家是否启用了连锁挖掘。
     * 默认开启。
     */
    public static boolean isEnabled(UUID playerId) {
        return !DISABLED_PLAYERS.contains(playerId);
    }

    /**
     * 切换玩家的连锁挖掘状态。
     *
     * @return 切换后的状态
     */
    public static boolean toggle(UUID playerId) {
        if (DISABLED_PLAYERS.remove(playerId)) {
            return true;
        }

        DISABLED_PLAYERS.add(playerId);
        return false;
    }

    /**
     * 设置玩家的连锁挖掘状态。
     */
    public static void setEnabled(UUID playerId, boolean enabled) {
        if (enabled) {
            DISABLED_PLAYERS.remove(playerId);
        } else {
            DISABLED_PLAYERS.add(playerId);
        }
    }
}