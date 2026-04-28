package me.timesLimitedShop;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import lombok.Getter;

@Getter
public class ShopItem {
	private final String id;
	private final String material;
	private final String displayname;
	private final List<String> info;
	private final List<String> lore; // YAML 中是列表，建议直接用 List
	private final String cointype;
	private final double buyprice;
	private final double sellprice;
	private final int maxbuytimes;
	private final int maxselltimes;
	private final String refreshtime;
	private final int slot;
	private final String itemImageType;
	private final String itemImage;
	//private final boolean onlyPerformCommand;
	//private final String performCommand;
	private final boolean singleItem;
	private final boolean useSavedItem;
	private final ItemStack savedItem;
	//private final String performSellCommand;
	
    
	public ShopItem(String id, ConfigurationSection section) {
        this.id = id;
        this.material = section.getString("material", "STONE");
        this.info = section.getStringList("info");
        this.displayname = section.getString("displayname", "");
        this.lore = section.getStringList("lore"); // 直接获取 StringList
        this.cointype = section.getString("cointype", "金币");
        this.buyprice = section.getDouble("buyprice", -1.0);
        this.sellprice = section.getDouble("sellprice", -1.0);
        this.maxbuytimes = section.getInt("maxbuytimes", -1);
        this.maxselltimes = section.getInt("maxselltimes", -1);
        this.refreshtime = section.getString("refreshtime", "04:00:00");
        this.slot = section.getInt("slot", 0);
        this.itemImageType = section.getString("itemImageType", "PATH");
        this.itemImage = section.getString("itemImage", "");
        //this.onlyPerformCommand = section.getBoolean("onlyPerformCommand", false);
        //this.performCommand = section.getString("performCommand", "");
        this.singleItem = section.getBoolean("singleItem", false);
        this.useSavedItem = section.getBoolean("useSavedItem", false);
        this.savedItem = section.getItemStack("savedItem", new ItemStack(Material.AIR));
        //this.performSellCommand = section.getString("performSellCommand");
    }
	
	// 判断逻辑
    public boolean canBuy() { return buyprice > 0; }
    public boolean canSell() { return sellprice > 0; }

}

