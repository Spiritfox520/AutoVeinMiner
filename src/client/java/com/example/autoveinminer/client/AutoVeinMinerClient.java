
package com.example.autoveinminer.client;

import com.example.autoveinminer.AutoVeinMiner;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;

public class AutoVeinMinerClient implements ClientModInitializer {

	private static KeyMapping toggleKey;

	@Override
	public void onInitializeClient() {

		toggleKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(
						"key.autoveinminer.toggle",
						InputConstants.Type.KEYBOARD,
						InputConstants.KEY_V,
						KeyMapping.Category.MISC
				)
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {

			while (toggleKey.consumeClick()) {

				if (client.player == null) {
					continue;
				}

				client.player.connection.sendCommand("avm toggle");
			}
		});

		AutoVeinMiner.LOGGER.info(
				"连锁挖矿快捷键注册成功。"
		);
	}
}
