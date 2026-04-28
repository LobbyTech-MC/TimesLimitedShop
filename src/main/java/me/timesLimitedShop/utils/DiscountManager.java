package me.timesLimitedShop.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import me.timesLimitedShop.TimesLimitedShop;
public class DiscountManager {

    private final TimesLimitedShop plugin;
    private static Map<String, Double> discountMap = new LinkedHashMap<>();

    public DiscountManager(TimesLimitedShop plugin) {
        this.plugin = plugin;
        loadDiscounts();
    }

    public void loadDiscounts() {
        FileConfiguration config = plugin.getConfig();
        if (discountMap != null) {
    		discountMap.clear();
    	} else {
    		discountMap = new LinkedHashMap<>();
    	}

        if (config.contains("discounts")) {
            for (String key : config.getConfigurationSection("discounts").getKeys(false)) {
                double value = config.getDouble("discounts." + key);
                discountMap.put(key.toLowerCase(), value);
                plugin.getLogger().info("已加载折扣: " + key + " -> " + value);
            }
        }
    }
    
    public static void shutdown() {
    	if (discountMap != null) {
    		discountMap.clear();
            discountMap = null;
    	}
        

    }

    /**
     * 获取玩家的最终价格
     * @param player 玩家
     * @param originalPrice 原价
     * @return 折扣后价格（向下取整）
     */
    public static double getDiscountedPrice(Player player, double originalPrice) {
        double discount = getPlayerDiscount(player);
        //Bukkit.getLogger().log(Level.INFO, "折扣" + discount);
        BigDecimal value = new BigDecimal(String.valueOf(originalPrice*discount));
        BigDecimal discountPrice = value.setScale(2, RoundingMode.DOWN);

        return Math.max(0, discountPrice.doubleValue()); // 确保价格不为负数
    }

    /**
     * 获取玩家的折扣倍率
     * @param player 玩家
     * @return 折扣倍率（1.0 = 无折扣，0.5 = 五折）
     */
    public static double getPlayerDiscount(Player player) {
        double maxDiscount = 1.0;
        String lastMatchedKey = null;
        
        // 遍历 LinkedHashMap，后面的条目会覆盖前面的
        for (Map.Entry<String, Double> entry : discountMap.entrySet()) {
            String key = entry.getKey();
            String permission = "tlshop.group." + key;
            
            if (player.hasPermission(permission)) {
                lastMatchedKey = key;
                //plugin.getLogger().log(Level.INFO, "玩家 " + player.getName() + " 拥有权限: " + permission);
            }
        }
        
        // 应用最后匹配到的折扣（配置文件中最下面的）
        if (lastMatchedKey != null) {
            maxDiscount = discountMap.get(lastMatchedKey);
            //plugin.getLogger().log(Level.INFO, "玩家 " + player.getName() + " 最终折扣: " + maxDiscount);
        }
        

        /*
        // 可选：支持直接权限 shop.discount.0.5
        for (PermissionAttachmentInfo perm : player.getEffectivePermissions()) {
            if (perm.toString().startsWith("tlshop.discount.")) {
                try {
                    double custom = Double.parseDouble(perm.toString().substring("tlshop.discount.".length()));
                    if (custom < maxDiscount) {
                        maxDiscount = custom;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        */
        

        return maxDiscount;
    }


    public Map<String, Double> getDiscountMap() {
        return new HashMap<>(discountMap);
    }
}