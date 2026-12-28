```
# AutoVeinMiner

**自动连锁挖矿模组 | Automatic Vein Mining Mod**

AutoVeinMiner 是一个适用于 Minecraft 26.4 的 Fabric 模组，可以自动连锁破坏相连的矿石和原木，让采集资源更加轻松高效。

AutoVeinMiner is a Fabric mod for Minecraft 26.4 that automatically breaks connected ores and logs, making resource gathering easier and more efficient.

## 功能特性 | Features

- **矿石连锁 | Ore Vein Mining**：自动破坏相连的同类矿石。
- **原木连锁 | Tree Mining**：支持各种树木的原木、去皮原木、木头和去皮木头。
- **原版工具判定 | Vanilla Tool Requirements**：遵循 Minecraft 原版工具及工具等级要求。
- **附魔支持 | Enchantment Support**：支持时运、精准采集等原版附魔效果。
- **自动收集 | Automatic Item Collection**：自动将连锁破坏产生的掉落物收进背包；背包空间不足时，剩余物品掉落在玩家脚下。
- **个人开关 | Per-player Toggle**：每位玩家可以独立开启或关闭连锁功能。
- **可配置 | Configurable**：支持全局开关、矿石连锁、原木连锁和最大连锁数量设置。

## 游戏内操作 | In-game Controls

| 操作 | 说明 |
|---|---|
| `V` | 切换个人连锁功能 |
| `/avm toggle` | 开启或关闭个人连锁功能 |
| `/avm status` | 查看当前状态 |
| `/avm help` | 查看帮助 |

## 安装 | Installation

1. 安装 Minecraft Java Edition 26.4。
2. 安装 Java 25 或更高版本。
3. 安装 Fabric Loader。
4. 安装对应版本的 Fabric API。
5. 将 AutoVeinMiner 的 JAR 文件放入 Minecraft 的 `mods` 文件夹。
6. 启动游戏。

## 默认规则 | Default Rules

- 仅在生存模式下触发。
- 最多连锁破坏 64 个方块（包含起始方块）。
- 只扫描周围已加载的区块，不主动加载未加载区块。
- 原木连锁允许空手采集。
- 矿石连锁遵循原版正确工具及掉落要求。
- 不包含竹块、蘑菇柄和下界菌柄等特殊方块。

## 开发环境 | Development

| 项目 | 版本 |
|---|---|
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.4+26.4 |
| Java | 25 |
| Gradle | 9.9.4 |

## 作者 | Author

**Spiritfox**

## 许可证 | License

本项目采用 [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) 开源授权。

This project is released under the CC0-1.0 license.
```
