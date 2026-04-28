package me.timesLimitedShop.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.xinghan.qcEconomy.api.QcEconomyAPI;

import me.timesLimitedShop.ShopItem;
import me.timesLimitedShop.TLShop;
import me.timesLimitedShop.TimesLimitedShop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

@EnableAsync
public class ShopManager {
	
	private static DatabaseManager databaseManager = TimesLimitedShop.getDatabaseManager();
	private final TLShop shop;
	
	public ShopManager(TLShop shop) {
        this.shop = shop;
        databaseManager = TimesLimitedShop.getDatabaseManager();
    }
	public static void start() {
		databaseManager = TimesLimitedShop.getDatabaseManager();
    }
	
	public static void shutdown() {
        if (databaseManager != null) {
            databaseManager.close(); // 假设 DatabaseManager 有关闭连接的方法
            databaseManager = null;  // 显式置空，切断引用链
        }
    }
	@Async
	public static void messageBuyOrSellFail(Player player) {
		Component message = Component.text("交易异常失败, 请联系管理员或重试!").color(TextColor.fromHexString("#ff6550"));
        player.sendMessage(message);
	}
	@Async
	public static void messageNoBal(Player player, double needBal, String CoinType) {
		BigDecimal value = new BigDecimal(String.valueOf(needBal));
    	BigDecimal roundedNeedBal = value.setScale(2, RoundingMode.CEILING);
		Component message = Component.text("购买失败：余额不足，你还需要 " + roundedNeedBal + " " + CoinType).color(TextColor.fromHexString("#ff6550"));
        player.sendMessage(message);
	}
	@Async
	public static void messageReachLimit(Player player, int limit, boolean isBuy) {
		String buyOrSell = "";
		if (isBuy) {
			buyOrSell = "购买";
		} else {
			buyOrSell = "回收";
		}
		Component message = Component.text(buyOrSell + "失败：你" + buyOrSell + "此物品的数量已达你的此物品当前" + buyOrSell + "数量上限 (" + limit + ")").color(TextColor.fromHexString("#ff6550"));
        player.sendMessage(message);
	}
	@Async
	public static void messageNoMaterial(Player player, ShopItem item) {
		JavaPlugin.getPlugin(TimesLimitedShop.class).getLogger().warning("§c找不到材料id为 "+ item.getMaterial() + "的物品, 请检查配置文件");
		messageBuyOrSellFail(player);
	}
	@Async
	public static ItemStack getMatchedItem(Player player, ShopItem item) {
		ItemStack matchedItem = null;
	    if (item.isUseSavedItem()) {
	    	matchedItem = item.getSavedItem();
	    } else {
	    	// matchMaterial 会尝试忽略大小写并匹配最接近的材质
	    	Material material = Material.matchMaterial(item.getMaterial());

	    	if (material != null && material.isItem()) {
	    	    // 成功转换且是一个有效的物品（不是只有方块形态的空壳）
	    		matchedItem = new ItemStack(material);
	    	} else {
	    		messageNoMaterial(player,item);
	    		return null;
	    	}
	    }
	    return matchedItem;
	}
	@Async
	public static boolean reachBuyLimit(Player player, ShopItem item) {
		if (item.getMaxbuytimes() < 0) {
			return false;
		}
		if (item.getMaxbuytimes() == 0) {
			messageReachLimit(player, item.getMaxbuytimes(), true);
			return true;
		}
		int bought = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), true);
	    int buyTimeLeft = item.getMaxbuytimes() - bought;
	    if (item.getMaxbuytimes() > 0 && buyTimeLeft <= 0) {
	    	messageReachLimit(player, item.getMaxbuytimes(), true);
		    return true;
		}
	    return false;
	}
	@Async
	public static boolean reachSellLimit(Player player, ShopItem item) {
		if (item.getMaxselltimes() < 0) {
			return false;
		}
		if (item.getMaxselltimes() == 0) {
			messageReachLimit(player, item.getMaxselltimes(), false);
			return true;
		}
		int sold = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), false);
	    int sellTimeLeft = item.getMaxselltimes() - sold;
	    if (item.getMaxselltimes() > 0 && sellTimeLeft <= 0) {
	        messageReachLimit(player, item.getMaxselltimes(), false);
	        return true;
	    }
		return false;
	}
	@Async
	public void processBuy(Player player, ShopItem item, int amount) {
	    UUID uuid = player.getUniqueId();
	    String itemId = item.getId();

	    // 1. 检查限购次数
	    if(reachBuyLimit(player, item)) {
	    	return;
	    }

	    // 2. 检查经济
	    double buyPrice = item.getBuyprice();
	    double discountBuyPrice = DiscountManager.getDiscountedPrice(player, buyPrice);
	    double price = discountBuyPrice * amount;
	    double balance = QcEconomyAPI.getBalance(player, item.getCointype());
	    if (balance < price) {
	    	double needBal = price - balance;
	    	messageNoBal(player, needBal, item.getCointype());
	        return;
	    }

	    // 3. 执行扣费
	    boolean success = QcEconomyAPI.takeBalance(player, item.getCointype(), price);
	    if (success) {
	        
	        // 4. 更新购买计数 (内存 + 稍后自动保存)
	    	databaseManager.addTransactionCount(uuid, itemId, amount, true);

	        // 5. 发放物品
	    	if (item.isUseSavedItem()) {
	    		ItemUtil itemconfig = new ItemUtil(JavaPlugin.getPlugin(TimesLimitedShop.class));
	    		if (!itemconfig.giveSavedItem(player, shop.getId(), itemId, amount)) {
	    			messageBuyOrSellFail(player);
	    		}
	    	}/* else {
	    		CommandUtil.pefermCmdToPlayer(player, item);
	    	}*/
	        

	        // 6. 提示与刷新界面
	        player.sendMessage("§a成功购买了 " + item.getDisplayname() + " §7(花费了 " + price + " 金币)");
	        
	        
	        // 建议：在这里重新打开/更新当前的 GUI，以实时刷新 Lore 中的 %timesleft%
	        // updateShopGui(player); 
	        
	    } else {
	    	messageBuyOrSellFail(player);
	    }
	}

	
	
	
	@Async
	public void processSell(Player player, ShopItem item, int amount) {
	    UUID uuid = player.getUniqueId();
	    String itemId = item.getId();

	    // 1. 检查限购次数
	    if(reachSellLimit(player, item)) {
	    	return;
	    }

	    // 2.出售物品
	    double price = item.getSellprice() * amount;
	    ItemStack soldItem = getMatchedItem(player, item);
	    if (soldItem == null) {
	    	messageBuyOrSellFail(player);
	    	return;
	    }
	    boolean success = ItemUtil.consumeItem(player, soldItem, amount);
	    if (success) {
	        // 4. 更新购买计数 (内存 + 稍后自动保存)
	    	databaseManager.addTransactionCount(uuid, itemId, amount, false);

	        // 5. 发放物品
	    	if (item.isUseSavedItem()) {
	    		QcEconomyAPI.addBalance(player, item.getCointype(), price);
	    	}
	        // 6. 提示与刷新界面
	    	Component message = Component.text("成功回收了 " + amount + " 个 " + item.getDisplayname() + " §7(获得了 " + price + " 金币)").color(TextColor.fromHexString("#dcee6b"));
	        player.sendMessage(message);
	        
	        // 建议：在这里重新打开/更新当前的 GUI，以实时刷新 Lore 中的 %timesleft%
	        // updateShopGui(player); 
	        
	    }
	    
	}

	
	

}
