package me.timesLimitedShop.utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
public class ConfigUpdater {

	// 配置目录名
    private final String dirName;
    
    // 默认配置
    private final YamlConfiguration defaultTemplate;
    
    private final Map<String, Object> defaultAttributes;
    
    private final JavaPlugin plugin;


    public ConfigUpdater(JavaPlugin plugin, String dirName, YamlConfiguration defaultTemplate) {
        this.plugin = plugin;
        this.dirName = dirName;
        this.defaultTemplate = defaultTemplate;
        this.defaultAttributes = new HashMap<>();
        ConfigurationSection defaultItemsSection = defaultTemplate.getConfigurationSection("items");
        if (defaultItemsSection != null) {
            for (String itemKey : defaultItemsSection.getKeys(false)) {
                ConfigurationSection itemConfig = defaultItemsSection.getConfigurationSection(itemKey);
                if (itemConfig != null) {
                    for (String attrKey : itemConfig.getKeys(false)) {
                    	defaultAttributes.put(attrKey, itemConfig.get(attrKey));
                    }
                    break;
                }
            }
        }
        updateAllConfigs();
    }

    @Async
    public File getTargetFolder(String dirName) {
        File folder;
        if (dirName == null || dirName.isEmpty()) {
            // 如果 dirName 为空，直接返回插件根目录
            folder = plugin.getDataFolder();
        } else {
            // 返回子目录，例如 plugins/TimesLimitedShop/shops
            folder = new File(plugin.getDataFolder(), dirName);
        }

        // 关键步骤：确保目录或文件存在，不存在则创建
        //if ((!folder.exists() || !folder.isDirectory()) && !folder.mkdirs()) { 可以是文件不一定是目录
        if (!folder.exists() && !folder.mkdirs()) {
        	plugin.getLogger().severe("无法创建目录: " + folder.getPath());
        }
        
        return folder;
    }
    
    /**
     * 主更新逻辑：加载默认配置，遍历所有目录下配置文件并补全缺失项
     */
    @Async
    public void updateAllConfigs() {
        YamlConfiguration defaultConfig = defaultTemplate;
        Map<String, Object> defaultValues = extractLeafNodes(defaultConfig); // 获取所有叶子节点
        File shopsDir = getTargetFolder(dirName);


        try {
            // 递归遍历所有商店配置文件
            Files.walk(shopsDir.toPath())
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".yml"))
                .forEach(path -> updateSingleConfig(path, defaultValues));
        } catch (IOException e) {
        	plugin.getLogger().log(Level.SEVERE, "遍历目录失败", e);
        }
    }

    /**
     * 提取YAML配置中所有叶子节点（最终配置项）
     * @param config 源配置
     * @return 键值对映射 (路径 -> 值)
     */
    @Async
    private Map<String, Object> extractLeafNodes(YamlConfiguration config) {
        Map<String, Object> leafNodes = new LinkedHashMap<>();
        for (String key : config.getKeys(true)) {
            // 跳过中间节点 (ConfigurationSection)
            if (!config.isConfigurationSection(key)) {
                leafNodes.put(key, config.get(key));
            }
        }
        return leafNodes;
    }

    /**
     * 更新配置文件值并自动补全或修正
     * @param config 配置文件路径
     * @param defaultValues 默认配置键值对
     */
    @Async
    private int updateConfigValue(ConfigurationSection config, Map.Entry<String, Object> defaultValues) {
    	int updateCount = 0;
    	boolean needUpdate = true;
    	String defaultKey = defaultValues.getKey();
    	Object defaultValue = defaultValues.getValue();
        // 仅当键不存在时添加（保留用户自定义值）
        if (config != null && config.contains(defaultKey)) {
        	Object value = config.get(defaultKey);
        	
        	if (value != null) {
        		if (defaultKey.endsWith("mysql.port")) {
        			
        			if (value instanceof Integer || value instanceof String) {
        				needUpdate = false;
        			}
            		
            	} else {
            		if (defaultValue.getClass().isAssignableFrom(value.getClass())) {
            			needUpdate = false;
            		}
            	}
        	}
        	
        }
        if (needUpdate) {
        	config.set(defaultKey, defaultValue);
            updateCount++;
        }
        
        return updateCount;
    }
    
    
    /**
     * 更新单个配置文件
     * @param filePath 配置文件路径
     * @param defaultValues 默认配置键值对
     */
    @Async
    private void updateSingleConfig(Path filePath, Map<String, Object> defaultValues) {
        File shopFile = filePath.toFile();
        if (!shopFile.exists() || !shopFile.canWrite()) {
        	plugin.getLogger().warning("跳过不可写文件: " + filePath);
            return;
        }

        // 创建备份 (文件名追加 .bak)
        File backupFolder = new File(plugin.getDataFolder(), "backups");
        // 备份路径一定是目录
        if ((!backupFolder.exists() || !backupFolder.isDirectory()) && !backupFolder.mkdirs()) {
        	plugin.getLogger().severe("无法创建目录: " + backupFolder.getPath());
        }
        // 假设 shopFile.getName() 是 "config.yml"
        String backupFileName = shopFile.getName().replace(".yml", "") + ".bak";
        
        // 这种写法会自动根据系统加上斜杠，且绝对不会触发 \b 退格问题
        Path backupPath = backupFolder.toPath().resolve(backupFileName);
        try {
            Files.copy(filePath, backupPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
        	plugin.getLogger().warning("创建备份失败: " + filePath);
        }

        try {
            YamlConfiguration shopConfig = YamlConfiguration.loadConfiguration(shopFile);
            int updateCount = 0;

            // 迭代所有默认配置项
            for (Map.Entry<String, Object> entry : defaultValues.entrySet()) {
                
                
                
                boolean configNoItems = true;
                //为商店每个items补全配置
                ConfigurationSection itemsSection = shopConfig.getConfigurationSection("items");
                if (itemsSection != null) {
                    for (String itemKey : itemsSection.getKeys(false)) {
                        ConfigurationSection itemConfig = itemsSection.getConfigurationSection(itemKey);
                        if (itemConfig != null) {
                        	configNoItems = false;
                            for (Map.Entry<String, Object> defaultItemValueEntry : defaultAttributes.entrySet()) {
                            	updateCount += updateConfigValue(itemConfig, defaultItemValueEntry);
                            }
                        } else {
                        	itemsSection.set(itemKey, null);
                        	plugin.getLogger().info("已移除无效的配置节点: " + itemKey);
                        }
                    }
                }
                
                if (configNoItems) {
                	updateCount += updateConfigValue(shopConfig, entry);
                }
                
            }

            // 保存有变更的配置
            if (updateCount > 0) {
                shopConfig.save(shopFile);
                plugin.getLogger().info("已更新 [" + filePath.getFileName() + "]" 
                    + " 补充" + updateCount + "个配置项");
            }
        } catch (Exception e) {
        	plugin.getLogger().log(Level.SEVERE, "处理文件失败: " + filePath, e);
            // 恢复备份
            try {
                Files.move(backupPath, filePath, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
            	plugin.getLogger().severe("严重错误：恢复备份失败！ " + filePath);
            }
        }
    }
    
    
}