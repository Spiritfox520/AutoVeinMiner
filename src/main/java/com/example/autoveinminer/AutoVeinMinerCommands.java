
package com.example.autoveinminer;

import com.mojang.brigadier.Command;
import net.minecraft.commands.arguments.IntegerArgument;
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

                                    // 开启或关闭个人连锁挖矿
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
                                                                        + (enabled ? "§a开启" : "§c关闭")
                                                                        + "§f。"
                                                        )
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )

                                    // 查看当前状态
                                    .then(Commands.literal("status")
                                            .executes(context -> {
                                                ServerPlayer player =
                                                        context.getSource()
                                                                .getPlayerOrException();

                                                player.sendSystemMessage(
                                                        Component.literal("§6===== 连锁挖矿状态 =====")
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "全局功能："
                                                                        + (AutoVeinMinerConfig.enabled
                                                                        ? "§a已开启" : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "个人功能："
                                                                        + (PlayerSettings.isEnabled(player.getUUID())
                                                                        ? "§a已开启" : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "最大连锁数量：§f" + AutoVeinMinerConfig.maxBlocks
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "矿石连锁："
                                                                        + (AutoVeinMinerConfig.enableOres
                                                                        ? "§a已开启" : "§c已关闭")
                                                        )
                                                );

                                                player.sendSystemMessage(
                                                        Component.literal(
                                                                "原木连锁："
                                                                        + (AutoVeinMinerConfig.enableWood
                                                                        ? "§a已开启" : "§c已关闭")
                                                        )
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )

                                    // 设置最大连锁数量（管理员）
                                    .then(Commands.literal("maxblocks")
                                            .then(Commands.argument(
                                                                    "数量",
                                                                    IntegerArgument.integer(1, 256)
                                                            )
                                                            .executes(context -> {

                                                                if (!context.getSource().permissions().hasPermission(
                                                                        net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER
                                                                )) {
                                                                    context.getSource().sendFailure(
                                                                            Component.literal(
                                                                                    "§c[连锁挖矿] 只有管理员才能修改最大连锁数量。"
                                                                            )
                                                                    );
                                                                    return 0;
                                                                }

                                                                int value = IntegerArgument.getInteger(context, "数量");

                                                                boolean saved =
                                                                        AutoVeinMinerConfig.setMaxBlocks(value);

                                                                if (!saved) {
                                                                    context.getSource().sendFailure(
                                                                            Component.literal(
                                                                                    "§c[连锁挖矿] 配置保存失败，最大连锁数量未修改。"
                                                                            )
                                                                    );
                                                                    return 0;
                                                                }

                                                                context.getSource().sendSuccess(
                                                                        () -> Component.literal(
                                                                                "§6[连锁挖矿] §f最大连锁数量已设置为 §a"
                                                                                        + value
                                                                                        + "§f，配置已保存。"
                                                                        ),
                                                                        true
                                                                );

                                                                return Command.SINGLE_SUCCESS;
                                                            })
                                            )
                                    )

                                    // 重新加载配置文件（管理员）
                                    .then(Commands.literal("reload")
                                            .executes(context -> {

                                                if (!context.getSource().permissions().hasPermission(
                                                        net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER
                                                )) {
                                                    context.getSource().sendFailure(
                                                            Component.literal(
                                                                    "§c[连锁挖矿] 只有管理员才能重新加载配置。"
                                                            )
                                                    );
                                                    return 0;
                                                }

                                                boolean success = AutoVeinMinerConfig.reload();

                                                if (!success) {
                                                    context.getSource().sendFailure(
                                                            Component.literal(
                                                                    "§c[连锁挖矿] 配置重新加载失败，原有配置保持不变。请检查配置文件和服务器日志。"
                                                            )
                                                    );
                                                    return 0;
                                                }

                                                context.getSource().sendSuccess(
                                                        () -> Component.literal(
                                                                "§6[连锁挖矿] §a配置文件重新加载成功！"
                                                        ),
                                                        true
                                                );

                                                return Command.SINGLE_SUCCESS;
                                            })
                                    )

                                    // 帮助信息
                                    .then(Commands.literal("help")
                                            .executes(context -> {
                                                var source = context.getSource();

                                                source.sendSuccess(
                                                        () -> Component.literal("§6===== 连锁挖矿帮助 ====="),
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
                                                                "§e/avm maxblocks <数量> §7- 设置最大连锁数量（管理员，1～256）"
                                                        ),
                                                        false
                                                );

                                                source.sendSuccess(
                                                        () -> Component.literal(
                                                                "§e/avm reload §7- 重新加载配置文件（管理员）"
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

        AutoVeinMiner.LOGGER.info("连锁挖矿命令注册成功。");
    }
}
