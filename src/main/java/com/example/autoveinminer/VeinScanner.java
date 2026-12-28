package com.example.autoveinminer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public final class VeinScanner {

    private VeinScanner() {
    }

    /**
     * 搜索与起始方块相连的矿石或原木。
     *
     * @param level  当前世界
     * @param origin 起始方块坐标
     * @return 找到的连锁方块坐标，包含起始方块
     */
    public static List<BlockPos> scan(Level level, BlockPos origin) {

        List<BlockPos> result = new ArrayList<>();

        if (level == null || origin == null) {
            return result;
        }

        // 不主动加载未加载区块
        if (!level.hasChunkAt(origin)) {
            return result;
        }

        BlockState originState = level.getBlockState(origin);

        if (ChainableBlockDetector.getBlockType(originState)
                == ChainableBlockDetector.BlockType.NONE) {
            return result;
        }

        int maxBlocks = Math.max(
                1,
                Math.min(AutoVeinMinerConfig.maxBlocks, 256)
        );

        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        BlockPos start = origin.immutable();

        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && result.size() < maxBlocks) {

            BlockPos current = queue.poll();

            if (!level.hasChunkAt(current)) {
                continue;
            }

            BlockState currentState = level.getBlockState(current);

            if (!ChainableBlockDetector.canConnect(
                    originState,
                    currentState
            )) {
                continue;
            }

            result.add(current);

            // 检查周围 26 个方向
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {

                        // 跳过当前位置
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }

                        BlockPos neighbor = current.offset(dx, dy, dz);

                        if (visited.contains(neighbor)) {
                            continue;
                        }

                        // 不加载未加载区块
                        if (!level.hasChunkAt(neighbor)) {
                            continue;
                        }

                        visited.add(neighbor);

                        BlockState neighborState =
                                level.getBlockState(neighbor);

                        if (ChainableBlockDetector.canConnect(
                                originState,
                                neighborState
                        )) {
                            queue.add(neighbor);
                        }
                    }
                }
            }
        }

        return result;
    }
}