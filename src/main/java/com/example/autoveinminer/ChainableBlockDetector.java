package com.example.autoveinminer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

public final class ChainableBlockDetector {

    public enum BlockType {
        ORE,
        WOOD,
        NONE
    }

    private ChainableBlockDetector() {
    }

    /**
     * 判断方块属于矿石、原木，还是不可连锁方块。
     */
    public static BlockType getBlockType(BlockState state) {
        if (state.isAir()) {
            return BlockType.NONE;
        }

        if (AutoVeinMinerConfig.enableOres && isOre(state)) {
            return BlockType.ORE;
        }

        if (AutoVeinMinerConfig.enableWood && isWood(state)) {
            return BlockType.WOOD;
        }

        return BlockType.NONE;
    }

    /**
     * 识别矿石。
     * 通过方块注册名称的 _ore 后缀识别原版和常见模组矿石。
     */
    private static boolean isOre(BlockState state) {
        String path = BuiltInRegistries.BLOCK
                .getKey(state.getBlock())
                .getPath();

        return path.endsWith("_ore");
    }

    /**
     * 识别树木原木、去皮原木、木头和去皮木头。
     */
    private static boolean isWood(BlockState state) {
        if (!state.is(BlockTags.LOGS)) {
            return false;
        }

        String path = BuiltInRegistries.BLOCK
                .getKey(state.getBlock())
                .getPath();

        // 排除竹子
        if (path.contains("bamboo")) {
            return false;
        }

        // 排除蘑菇柄及蘑菇相关木质方块
        if (path.contains("mushroom")) {
            return false;
        }

        // 排除下界菌类的菌柄和菌体
        if (path.contains("crimson") || path.contains("warped")) {
            return false;
        }

        return true;
    }

    /**
     * 判断两个方块是否可以属于同一条连锁破坏链。
     */
    public static boolean canConnect(
            BlockState origin,
            BlockState candidate
    ) {
        BlockType originType = getBlockType(origin);
        BlockType candidateType = getBlockType(candidate);

        if (originType == BlockType.NONE || originType != candidateType) {
            return false;
        }

        // 原木允许不同树种互相连接
        if (originType == BlockType.WOOD) {
            return true;
        }

        // 矿石必须是完全相同的方块类型
        return origin.getBlock() == candidate.getBlock();
    }
}