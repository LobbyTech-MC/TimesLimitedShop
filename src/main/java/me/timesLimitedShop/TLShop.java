package me.timesLimitedShop;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import lombok.Getter;

@Getter
public class TLShop {
    private final String id;
    private final String shopname;
    private final int rows;
    private final String shopinfo;
    private final List<ShopItem> items = new ArrayList<ShopItem>();

    public TLShop(String id, FileConfiguration config) {
        this.id = id;
        // 读取商店基础信息
        this.shopname = config.getString("shopname", "§6未命名商店");
        this.rows = config.getInt("rows", 6);
        this.shopinfo = config.getString("shopinfo", "§e请选择商品");

        // 解析 items 节点
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String itemId : itemsSection.getKeys(false)) {
                ConfigurationSection itemData = itemsSection.getConfigurationSection(itemId);
                if (itemData != null) {
                    // 使用上一步定义的构造函数
                    ShopItem shopItem = new ShopItem(itemId, itemData);
                    items.add(shopItem);
                }
            }
        }
    }

}