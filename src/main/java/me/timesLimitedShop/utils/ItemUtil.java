package me.timesLimitedShop.utils;

import java.io.File;
import java.io.IOException;
import java.util.Map;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

import me.timesLimitedShop.TimesLimitedShop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

@EnableAsync
public class ItemUtil {
	
	private final JavaPlugin plugin;
	
	public ItemUtil(JavaPlugin plugin) {
        this.plugin = plugin;
    }

	@Async
	public void saveHandItem(Player player, String shopId, String itemId) {
	    ItemStack item = player.getInventory().getItemInMainHand();
	    
	    if (item == null || item.getType().isAir()) {
	        player.sendMessage("§c你手里没有物品！");
	        return;
	    }

	    // 1. 获取自定义配置文件 (例如 items.yml)
	    File file = new File(plugin.getDataFolder() + "/shops/", shopId + ".yml");
	    FileConfiguration config = YamlConfiguration.loadConfiguration(file);
	    config.set("items." + itemId + ".savedItem", item);
	    

	    try {
	        config.save(file);
	        player.sendMessage("§aID 为 " + itemId + " 的物品已成功保存到 ID 为" + shopId + "的商店中");
	    } catch (IOException e) {
	        e.printStackTrace();
	    }
	    
	    TimesLimitedShop.setupShopConfigs();
	}
	
	@Async
	public void saveHandItemWithPrice(Player player, String shopId, String itemId, String itemName, double buyPrice, double sellPrice, int buyLimit, int sellLimit) {
	    ItemStack item = player.getInventory().getItemInMainHand();
	    
	    if (item == null || item.getType().isAir()) {
	        player.sendMessage("§c你手里没有物品！");
	        return;
	    }

	    // 1. 获取自定义配置文件 (例如 items.yml)
	    File file = new File(plugin.getDataFolder() + "/shops/", shopId + ".yml");
	    FileConfiguration config = YamlConfiguration.loadConfiguration(file);
	    config.set("items." + itemId + ".savedItem", item);
	    config.set("items." + itemId + ".displayname", itemName);
	    config.set("items." + itemId + ".buyprice", buyPrice);
	    config.set("items." + itemId + ".maxbuytimes", buyLimit);
	    config.set("items." + itemId + ".maxselltimes", sellLimit);
	    config.set("items." + itemId + ".material", item.getType().toString());
	    config.set("items." + itemId + ".itemImage", "");
	    

	    try {
	        config.save(file);
	        player.sendMessage("§aID 为 " + itemId + " 的物品已成功保存到 ID 为" + shopId + "的商店中");
	    } catch (IOException e) {
	        e.printStackTrace();
	    }
	    
	    TimesLimitedShop.setupShopConfigs();
	}
	
	@Async
	public boolean giveSavedItem(Player player, String shopId, String itemId, int amount) {
		File file = new File(plugin.getDataFolder() + "/shops/", shopId + ".yml");
	    FileConfiguration config = YamlConfiguration.loadConfiguration(file);

	    // 1. 从 YAML 读取 ItemStack
	    ItemStack item = config.getItemStack("items." + itemId + ".savedItem");

	    if (item == null) {
	        player.sendMessage("§cID 为" + shopId + "的商店中找不到 ID 为 " + itemId + " 的物品配置！");
	        return false;
	    }

	    item.setAmount(amount);
	    // 2. 尝试放入玩家背包
	    // addItem 返回一个 Map，包含因为背包满而未能存入的物品
	    Map<Integer, ItemStack> overFlow = player.getInventory().addItem(item.clone());

	    // 3. 处理溢出的物品（掉落在脚下）
	    if (!overFlow.isEmpty()) {
	        for (ItemStack remainingItem : overFlow.values()) {
	            // 在玩家位置生成掉落物
	            player.getWorld().dropItemNaturally(player.getLocation(), remainingItem);
	        }
	        Component message = Component.text("背包已满，物品已掉落在你的脚下。").color(TextColor.fromHexString("#ffbd98"));
	        player.sendMessage(message);
	    }
	    
	    return true;
	}
	
	
	public static int findAllItemsInInv(Player player, ItemStack findingItem) {
		if (findingItem == null || player == null) {
	    	return 0;
	    }
		PlayerInventory inv = player.getInventory();
		int totalFound = 0;
	    for (ItemStack item : inv.getContents()) {
	        if (item != null && item.isSimilar(findingItem)) {
	            totalFound += item.getAmount();
	        }
	    }
	    return totalFound;
	}
	public static void messageNoEnoughItems(Player player, ItemStack item) {
		Component message = Component.text("你的背包没有足够数量的 ")
    		    .color(TextColor.fromHexString("#ff8787"))
    		    .append(getEffectiveName(item)).color(TextColor.fromHexString("#ffd584"))
    		    .append(Component.text(" , 物品回收失败！")).color(TextColor.fromHexString("#ff8787"));
    	
    	player.sendMessage(message);
	}
	/**
	 * 检查并消耗玩家背包中的指定物品
	 * @param player 玩家
	 * @param template 匹配模板（包含你要比对的 NBT）
	 * @param amountToConsume 需要消耗的数量
	 * @return 是否消耗成功（如果背包总量不足，返回 false 且不消耗）
	 */
	@Async
	public static boolean consumeItem(Player player, ItemStack template, int amountToConsume) {
	    if (template == null || player == null || amountToConsume <= 0) {
	    	return false;
	    }
		
		
	    
	    // 1. 首先检查总量是否足够
	    int totalFound = findAllItemsInInv(player, template);
	    

	    if (totalFound < amountToConsume) {
	    	messageNoEnoughItems(player, template);
	        return false; // 数量不足
	    }

	    // 2. 数量足够，开始扣除
	    PlayerInventory inv = player.getInventory();
	    int leftToConsume = amountToConsume;
	    ItemStack[] contents = inv.getContents();

	    for (int i = 0; i < contents.length; i++) {
	        ItemStack item = contents[i];
	        
	        if (item != null && item.isSimilar(template)) {
	            int stackAmount = item.getAmount();

	            if (stackAmount > leftToConsume) {
	                // 当前堆叠数量大于剩余需要扣除的数量
	                item.setAmount(stackAmount - leftToConsume);
	                leftToConsume = 0;
	                break; 
	            } else {
	                // 当前堆叠不够扣或刚好够扣
	                inv.setItem(i, null); // 清空该格子
	                leftToConsume -= stackAmount;
	            }
	        }
	        
	        if (leftToConsume <= 0) break;
	    }
	    
	    // 3. 强制更新玩家背包（防止客户端显示延迟）
	    player.updateInventory();
	    return true;
	}
	
	@Async
	public static Component getEffectiveName(ItemStack item) {
	    if (item == null || item.getType().isAir()) return Component.text("空气");
	    
	    ItemMeta meta = item.getItemMeta();
	    
	    // 1. 如果有铁砧改名，返回改名
	    if (meta != null && meta.hasDisplayName()) {
	        return meta.displayName();
	    }
	    
	    // 2. 否则返回原版翻译名称 (例如 "Diamond Sword")
	    // 注意：1.21.1 也可以直接通过 Material 获取翻译键
	    return Component.translatable(item.translationKey());
	    // 或者用 Bukkit.getUnsafe().getTranslationKey(item)
	}
	
}
