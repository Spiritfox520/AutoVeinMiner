
package com.example.autoveinminer;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AutoVeinMinerEvents {

    private static final ConcurrentHashMap<UUID, PendingBreak> PENDING =
            new ConcurrentHashMap<>();

    private static final Set<UUID> BREAKING =
            ConcurrentHashMap.newKeySet();

    private static final List<PendingCollection> COLLECTIONS =
            new ArrayList<>();

    private AutoVeinMinerEvents() {
    }

    public static void register() {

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

                    if (state.requiresCorrectToolForDrops()
                            && !serverPlayer.hasCorrectToolForDrops(state)) {

                        PENDING.remove(playerId);
                        return true;
                    }

                    List<BlockPos> blocks = VeinScanner.scan(world, pos);

                    Set<UUID> existingDrops =
                            snapshotNearbyDrops(serverPlayer, pos);

                    PENDING.put(
                            playerId,
                            new PendingBreak(blocks, existingDrops)
                    );

                    return true;
                }
        );

        PlayerBlockBreakEvents.AFTER.register(
                (world, player, pos, state, blockEntity) -> {

                    if (!(player instanceof ServerPlayer serverPlayer)) {
                        return;
                    }

                    UUID playerId = serverPlayer.getUUID();

                    if (BREAKING.contains(playerId)) {
                        return;
                    }

                    PendingBreak pending = PENDING.remove(playerId);

                    if (pending == null) {
                        return;
                    }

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

                            ItemStack tool = serverPlayer.getMainHandItem();

                            var toolComponent =
                                    tool.get(DataComponents.TOOL);

                            int damagePerBlock = toolComponent == null
                                    ? -1
                                    : toolComponent.damagePerBlock();

                            logToolState(
                                    "破坏前",
                                    serverPlayer,
                                    target,
                                    tool,
                                    damagePerBlock
                            );

                            // 耐久保护：
                            // 工具剩余耐久不超过 2 点时，停止连锁破坏。
                            // 空手和不可损坏物品不受此判断限制。
                            if (tool.isDamageableItem()
                                    && tool.getDamageValue()
                                    >= tool.getMaxDamage() - 2) {

                                AutoVeinMiner.LOGGER.info(
                                        "[耐久诊断] 工具剩余耐久不足，停止连锁。玩家={}, 当前耐久={}, 最大耐久={}",
                                        serverPlayer.getName().getString(),
                                        tool.getMaxDamage() - tool.getDamageValue(),
                                        tool.getMaxDamage()
                                );

                                break;
                            }

                            Set<UUID> existingDrops =
                                    snapshotNearbyDrops(serverPlayer, target);

                            boolean success =
                                    serverPlayer.gameMode.destroyBlock(target);

                            ItemStack afterTool =
                                    serverPlayer.getMainHandItem();

                            AutoVeinMiner.LOGGER.info(
                                    "[耐久诊断] 破坏后：方块={}, 破坏成功={}, " +
                                            "主手物品={}, 是否为空={}, 当前耐久={}, 最大耐久={}, " +
                                            "是否已损坏={}, 物品数量={}",
                                    target,
                                    success,
                                    afterTool.getItem(),
                                    afterTool.isEmpty(),
                                    afterTool.isDamageableItem()
                                            ? afterTool.getDamageValue() : -1,
                                    afterTool.getMaxDamage(),
                                    afterTool.isBroken(),
                                    afterTool.getCount()
                            );

                            // 只有原本手持物品不为空，且破坏后物品消失，
                            // 才认为工具因耐久耗尽而损坏。
                            if (!tool.isEmpty() && afterTool.isEmpty()) {
                                AutoVeinMiner.LOGGER.error(
                                        "[耐久诊断] 主手物品已经消失！方块坐标={}, 破坏成功={}",
                                        target,
                                        success
                                );
                                break;
                            }

                            if (success) {
                                broken++;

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

        ServerTickEvents.END_SERVER_TICK.register(
                AutoVeinMinerEvents::processCollections
        );

        AutoVeinMiner.LOGGER.info(
                "连锁挖掘方块破坏事件注册成功。"
        );
    }

    private static void logToolState(
            String stage,
            ServerPlayer player,
            BlockPos pos,
            ItemStack tool,
            int damagePerBlock
    ) {
        AutoVeinMiner.LOGGER.info(
                "[耐久诊断] {}：玩家={}, 方块={}, 物品={}, 可损坏={}, " +
                        "当前耐久={}, 最大耐久={}, 每方块消耗={}, 下一次是否损坏={}, 数量={}",
                stage,
                player.getName().getString(),
                pos,
                tool.getItem(),
                tool.isDamageableItem(),
                tool.isDamageableItem() ? tool.getDamageValue() : -1,
                tool.getMaxDamage(),
                damagePerBlock,
                tool.nextDamageWillBreak(),
                tool.getCount()
        );
    }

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

            if (existingDrops.contains(itemEntity.getUUID())) {
                continue;
            }

            var stack = itemEntity.getItem();

            if (stack.isEmpty()) {
                itemEntity.discard();
                continue;
            }

            player.getInventory().add(stack);

            if (stack.isEmpty()) {

                itemEntity.discard();

            } else {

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
