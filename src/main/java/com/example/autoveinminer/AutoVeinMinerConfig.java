
package com.example.autoveinminer;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public final class AutoVeinMinerConfig {

    private static final Path CONFIG_FILE =
            FabricLoader.getInstance()
                    .getConfigDir()
                    .resolve("autoveinminer.properties");

    public static volatile boolean enabled = true;
    public static volatile int maxBlocks = 64;
    public static volatile boolean enableOres = true;
    public static volatile boolean enableWood = true;

    private AutoVeinMinerConfig() {
    }

    public static synchronized void load() {
        if (!Files.exists(CONFIG_FILE)) {
            save();
            return;
        }

        Properties properties = new Properties();

        try (var input = Files.newInputStream(CONFIG_FILE)) {
            properties.load(input);

            boolean newEnabled = parseBoolean(properties, "enabled");

            int newMaxBlocks = Integer.parseInt(
                    properties.getProperty("maxBlocks", "64").trim()
            );

            boolean newEnableOres = parseBoolean(properties, "enableOres");
            boolean newEnableWood = parseBoolean(properties, "enableWood");

            if (newMaxBlocks < 1 || newMaxBlocks > 256) {
                throw new IllegalArgumentException(
                        "最大连锁数量必须在 1 到 256 之间"
                );
            }

            enabled = newEnabled;
            maxBlocks = newMaxBlocks;
            enableOres = newEnableOres;
            enableWood = newEnableWood;

            AutoVeinMiner.LOGGER.info("配置文件加载成功。");

        } catch (Exception exception) {
            AutoVeinMiner.LOGGER.error(
                    "配置文件加载失败，正在备份损坏的配置并恢复默认设置。",
                    exception
            );

            backupBrokenConfig();
            resetDefaults();
            save();
        }
    }

    /**
     * 重新加载配置文件。
     * 所有配置项验证成功后才应用新配置。
     *
     * @return 重载成功返回 true，否则返回 false
     */
    public static synchronized boolean reload() {
        if (!Files.exists(CONFIG_FILE)) {
            AutoVeinMiner.LOGGER.error("配置文件不存在，无法重新加载。");
            return false;
        }

        Properties properties = new Properties();

        try (var input = Files.newInputStream(CONFIG_FILE)) {
            properties.load(input);

            boolean newEnabled = parseBoolean(properties, "enabled");

            int newMaxBlocks = Integer.parseInt(
                    properties.getProperty("maxBlocks", "64").trim()
            );

            boolean newEnableOres = parseBoolean(properties, "enableOres");
            boolean newEnableWood = parseBoolean(properties, "enableWood");

            if (newMaxBlocks < 1 || newMaxBlocks > 256) {
                throw new IllegalArgumentException(
                        "最大连锁数量必须在 1 到 256 之间"
                );
            }

            // 所有配置验证通过后，统一应用新配置
            enabled = newEnabled;
            maxBlocks = newMaxBlocks;
            enableOres = newEnableOres;
            enableWood = newEnableWood;

            AutoVeinMiner.LOGGER.info("配置文件重新加载成功。");
            return true;

        } catch (Exception exception) {
            AutoVeinMiner.LOGGER.error(
                    "配置文件重新加载失败，原有配置保持不变。",
                    exception
            );

            return false;
        }
    }

    private static boolean parseBoolean(
            Properties properties,
            String key
    ) {
        String value = properties.getProperty(key, "true").trim();

        if (!value.equalsIgnoreCase("true")
                && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException(
                    "配置项 " + key + " 的布尔值无效"
            );
        }

        return Boolean.parseBoolean(value);
    }

    /**
     * 设置最大连锁破坏数量，并立即保存。
     *
     * @param value 最大数量，范围为 1 到 256
     * @return 保存成功返回 true，否则返回 false
     */
    public static synchronized boolean setMaxBlocks(int value) {
        if (value < 1 || value > 256) {
            throw new IllegalArgumentException(
                    "最大连锁数量必须在 1 到 256 之间"
            );
        }

        int previousValue = maxBlocks;
        maxBlocks = value;

        if (!save()) {
            maxBlocks = previousValue;

            AutoVeinMiner.LOGGER.error(
                    "最大连锁数量保存失败，已恢复原来的数值：{}",
                    previousValue
            );

            return false;
        }

        return true;
    }

    public static synchronized boolean save() {
        Properties properties = new Properties();

        properties.setProperty("enabled", String.valueOf(enabled));
        properties.setProperty("maxBlocks", String.valueOf(maxBlocks));
        properties.setProperty("enableOres", String.valueOf(enableOres));
        properties.setProperty("enableWood", String.valueOf(enableWood));

        Path temporaryFile = CONFIG_FILE.resolveSibling(
                CONFIG_FILE.getFileName() + ".tmp"
        );

        try {
            Files.createDirectories(CONFIG_FILE.getParent());

            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "自动连锁挖矿配置文件");
            }

            try {
                Files.move(
                        temporaryFile,
                        CONFIG_FILE,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporaryFile,
                        CONFIG_FILE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            AutoVeinMiner.LOGGER.info("配置文件保存成功。");
            return true;

        } catch (IOException exception) {
            AutoVeinMiner.LOGGER.error(
                    "配置文件保存失败。",
                    exception
            );
            return false;
        }
    }

    private static void backupBrokenConfig() {
        if (!Files.exists(CONFIG_FILE)) {
            return;
        }

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
        );

        Path backupFile = CONFIG_FILE.resolveSibling(
                "autoveinminer.properties.broken-" + timestamp
        );

        try {
            Files.copy(
                    CONFIG_FILE,
                    backupFile,
                    StandardCopyOption.REPLACE_EXISTING
            );

            AutoVeinMiner.LOGGER.warn(
                    "损坏的配置文件已备份至：{}",
                    backupFile
            );

        } catch (IOException exception) {
            AutoVeinMiner.LOGGER.error(
                    "无法备份损坏的配置文件。",
                    exception
            );
        }
    }

    private static void resetDefaults() {
        enabled = true;
        maxBlocks = 64;
        enableOres = true;
        enableWood = true;
    }
}
