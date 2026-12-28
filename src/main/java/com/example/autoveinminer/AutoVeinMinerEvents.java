
package com.example.autoveinminer;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AutoVeinMinerEvents {

    private static final ConcurrentHashMap<UUID, PendingBreak> PENDING =
            new ConcurrentHashMap<>();

    private static final Set<UUID> BREAKING =
            ConcurrentHashMap.newKeySet();

    // 等待服务端 Tick 结束后收集的掉落物任务。
    private static final List<PendingCollection> COLLECTIONS =
            new ArrayList<>();

    private AutoVeinMinerEvents() {
    }

    public static void register() {

        // 玩家开始挖掘时，记录扫描结果和附近已有的掉落物。
        PlayerBlockBreakEvents.BEFORE.register(
                (world, player, pos, state, blockEntity) -> {

                    if (!(player instanceof ServerPlayer serverPlayer)) {
                        return true;
                    }

                    UUID playerId = serverPlayer.getUUID();

                    if (BREAKING.contains(playerId)) {
                        return true;
                    }

                    if (!AutoVeinMinerConfig.enabled
                            || !PlayerSettings.isEnabled(playerId)
                            || serverPlayer.gameMode.getGameModeForPlayer()
                            != GameType.SURVIVAL) {

                        PENDING.remove(playerId);
                        return true;
                    }
                    // 遵循原版正确工具判定。
                    // 不要求正确工具的方块允许空手触发。
                    if (state.requiresCorrectToolForDrops()
                            && !serverPlayer.hasCorrectToolForDrops(state)) {

                        PENDING.remove(playerId);
                        return true;
                    }

                    List<BlockPos> blocks = VeinScanner.scan(
                            world,
                            pos
                    );

                    Set<UUID> existingDrops = snapshotNearbyDrops(
                            serverPlayer,
                            pos
                    );

                    PENDING.put(
                            playerId,
                            new PendingBreak(blocks, existingDrops)
                    );

                    return true;
                }
        );

        // 方块成功破坏后，安排掉落物收集和连锁破坏。
        PlayerBlockBreakEvents.AFTER.register(
                (world, player, pos, state, blockEntity) -> {

                    if (!(player instanceof ServerPlayer serverPlayer)) {
                        return;
                    }

                    UUID playerId = serverPlayer.getUUID();

                    // 连锁破坏触发的内部事件由外层统一处理。
                    if (BREAKING.contains(playerId)) {
                        return;
                    }

                    PendingBreak pending = PENDING.remove(playerId);

                    if (pending == null) {
                        return;
                    }

                    // 原始方块掉落物延迟收集。
                    scheduleCollection(
                            serverPlayer,
                            pos,
                            pending.existingDrops()
                    );

                    List<BlockPos> blocks = pending.blocks();

                    if (blocks == null || blocks.size() <= 1) {
                        return;
                    }

                    if (!AutoVeinMinerConfig.enabled
                            || !PlayerSettings.isEnabled(playerId)
                            || serverPlayer.gameMode.getGameModeForPlayer()
                            != GameType.SURVIVAL) {
                        return;
                    }

                    BREAKING.add(playerId);

                    try {
                        int broken = 0;

                        for (BlockPos target : blocks) {

                            // 起始方块已经正常破坏。
                            if (target.equals(pos)) {
                                continue;
                            }

                            if (!world.hasChunkAt(target)) {
                                continue;
                            }

                            if (!ChainableBlockDetector.canConnect(
                                    state,
                                    world.getBlockState(target)
                            )) {
                                continue;
                            }

                            // 破坏前记录附近已有掉落物。
                            Set<UUID> existingDrops = snapshotNearbyDrops(
                                    serverPlayer,
                                    target
                            );

                            if (serverPlayer.gameMode.destroyBlock(target)) {

                                broken++;

                                // 连锁方块也延迟到 Tick 结束后收集。
                                scheduleCollection(
                                        serverPlayer,
                                        target,
                                        existingDrops
                                );
                            }
                        }

                        if (broken > 0) {
                            AutoVeinMiner.LOGGER.debug(
                                    "玩家 {} 通过连锁挖掘额外破坏了 {} 个方块。",
                                    serverPlayer.getName().getString(),
                                    broken
                            );
                        }

                    } finally {
                        BREAKING.remove(playerId);
                    }
                }
        );

        // 在服务端 Tick 结束时处理待收集任务。
        ServerTickEvents.END_SERVER_TICK.register(
                AutoVeinMinerEvents::processCollections
        );

        AutoVeinMiner.LOGGER.info(
                "连锁挖掘方块破坏事件注册成功。"
        );
    }

    /**
     * 记录指定方块附近已经存在的掉落物 UUID。
     */
    private static Set<UUID> snapshotNearbyDrops(
            ServerPlayer player,
            BlockPos pos
    ) {

        AABB area = new AABB(pos).inflate(0.25);

        List<ItemEntity> items = player.level().getEntitiesOfClass(
                ItemEntity.class,
                area
        );

        Set<UUID> result = new HashSet<>();

        for (ItemEntity item : items) {
            if (item.isAlive()) {
                result.add(item.getUUID());
            }
        }

        return result;
    }

    /**
     * 添加一个延迟收集任务。
     */
    private static void scheduleCollection(
            ServerPlayer player,
            BlockPos pos,
            Set<UUID> existingDrops
    ) {

        COLLECTIONS.add(
                new PendingCollection(
                        player,
                        pos.immutable(),
                        existingDrops
                )
        );
    }

    /**
     * 在服务端 Tick 结束时处理所有待收集任务。
     */
    private static void processCollections(MinecraftServer server) {

        if (COLLECTIONS.isEmpty()) {
            return;
        }

        List<PendingCollection> tasks = new ArrayList<>(COLLECTIONS);
        COLLECTIONS.clear();

        for (PendingCollection task : tasks) {

            ServerPlayer player = task.player();

            if (player == null || !player.isAlive()) {
                continue;
            }

            collectNearbyDrops(
                    player,
                    task.pos(),
                    task.existingDrops()
            );
        }
    }

    /**
     * 只收集本次破坏后新生成的掉落物。
     * 优先放入背包，背包放不下的部分留在玩家脚下。
     */
    private static void collectNearbyDrops(
            ServerPlayer player,
            BlockPos pos,
            Set<UUID> existingDrops
    ) {

        AABB area = new AABB(pos).inflate(0.25);

        List<ItemEntity> items = player.level().getEntitiesOfClass(
                ItemEntity.class,
                area
        );

        for (ItemEntity itemEntity : items) {

            if (!itemEntity.isAlive()) {
                continue;
            }

            // 不处理破坏前就已经存在的掉落物。
            if (existingDrops.contains(itemEntity.getUUID())) {
                continue;
            }

            var stack = itemEntity.getItem();

            if (stack.isEmpty()) {
                itemEntity.discard();
                continue;
            }

            // 尝试放入玩家背包。
            player.getInventory().add(stack);

            if (stack.isEmpty()) {

                itemEntity.discard();

            } else {

                // 背包放不下的剩余物品保留在地面。
                itemEntity.setItem(stack);

                itemEntity.setPos(
                        player.getX(),
                        player.getY(),
                        player.getZ()
                );
            }
        }
    }

    private record PendingBreak(
            List<BlockPos> blocks,
            Set<UUID> existingDrops
    ) {
    }

    private record PendingCollection(
            ServerPlayer player,
            BlockPos pos,
            Set<UUID> existingDrops
    ) {
    }
}
