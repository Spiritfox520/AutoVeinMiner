
package com.example.autoveinminer;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AutoVeinMinerCommands {

    private AutoVeinMinerCommands() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("avm")

                                    .then(Commands.literal("toggle")
                                            .executes(context -> {
                                                ServerPlayer player =
                                                        context.getSource()
                                                                .getPlayerOrException();

                                                boolean enabled =
                                                        PlayerSettings.toggle(
                                                                player.getUUID()
                                                        );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "§6[连锁挖矿] §f个人功能已"
                                                                        + (enabled
                                                                        ? "§a开启"
                                                                        : "§c关闭")
                                                                        + "§f。"
                                                        )
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )

                                    .then(Commands.literal("status")
                                            .executes(context -> {
                                                ServerPlayer player =
                                                        context.getSource()
                                                                .getPlayerOrException();

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "§6===== 连锁挖矿状态 ====="
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "全局功能："
                                                                        + (AutoVeinMinerConfig.enabled
                                                                        ? "§a已开启"
                                                                        : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "个人功能："
                                                                        + (PlayerSettings.isEnabled(
                                                                        player.getUUID())
                                                                        ? "§a已开启"
                                                                        : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "最大连锁数量：§f"
                                                                        + AutoVeinMinerConfig.maxBlocks
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "矿石连锁："
                                                                        + (AutoVeinMinerConfig.enableOres
                                                                        ? "§a已开启"
                                                                        : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "原木连锁："
                                                                        + (AutoVeinMinerConfig.enableWood
                                                                        ? "§a已开启"
                                                                        : "§c已关闭")
                                                        )
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )

                                    .then(Commands.literal("help")
                                            .executes(context -> {
                                                var source =
                                                        context.getSource();

                                                source.sendSuccess(
                                                        () -> Component.literal(
                                                                "§6===== 连锁挖矿帮助 ====="
                                                        ),
                                                        false
                                                );

                                                source.sendSuccess(
                                                        () -> Component.literal(
                                                                "§e/avm toggle §7- 开启或关闭个人连锁挖矿"
                                                        ),
                                                        false
                                                );

                                                source.sendSuccess(
                                                        () -> Component.literal(
                                                                "§e/avm status §7- 查看当前功能状态"
                                                        ),
                                                        false
                                                );

                                                source.sendSuccess(
                                                        () -> Component.literal(
                                                                "§e/avm help §7- 查看帮助信息"
                                                        ),
                                                        false
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )
                    );
                }
        );

        AutoVeinMiner.LOGGER.info(
                "连锁挖矿命令注册成功。"
        );
    }
}
