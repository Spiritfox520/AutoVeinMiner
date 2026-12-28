
package com.example.autoveinminer;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoVeinMiner implements ModInitializer {

	public static final String MOD_ID = "autoveinminer";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		// 加载全局配置
		AutoVeinMinerConfig.load();

		// 注册连锁挖掘事件
		AutoVeinMinerEvents.register();

		// 注册指令
		AutoVeinMinerCommands.register();

		LOGGER.info("自动连锁挖矿模组初始化成功。");

		LOGGER.info(
				"全局配置：总开关={}, 最大连锁数量={}, 矿石连锁={}, 原木连锁={}",
				AutoVeinMinerConfig.enabled ? "开启" : "关闭",
				AutoVeinMinerConfig.maxBlocks,
				AutoVeinMinerConfig.enableOres ? "开启" : "关闭",
				AutoVeinMinerConfig.enableWood ? "开启" : "关闭"
		);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
