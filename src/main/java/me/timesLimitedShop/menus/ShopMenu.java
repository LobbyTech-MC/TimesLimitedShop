package me.timesLimitedShop.menus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.stream.Collectors;

import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.xinghan.qcEconomy.api.QcEconomyAPI;

import com.xigua.baseAPI.BaseAPI;
import com.xigua.cumulus.component.impl.ButtonComponentImpl;
import com.xigua.cumulus.form.CustomForm;
import com.xigua.cumulus.form.ModalForm;
import com.xigua.cumulus.form.SimpleForm;
import com.xigua.cumulus.util.FormImage;

import me.timesLimitedShop.ShopItem;
import me.timesLimitedShop.TLShop;
import me.timesLimitedShop.TimesLimitedShop;
import me.timesLimitedShop.utils.BedrockTextureMapper;
import me.timesLimitedShop.utils.ConfigReadUtil;
import me.timesLimitedShop.utils.DatabaseManager;
import me.timesLimitedShop.utils.DiscountManager;
import me.timesLimitedShop.utils.ItemUtil;
import me.timesLimitedShop.utils.ShopManager;

@EnableAsync
public class ShopMenu {

    private final TLShop shop;
    private DatabaseManager databaseManager = null;
    private BaseAPI baseAPI = TimesLimitedShop.getBaseAPI();

    public ShopMenu(TLShop shop) {
        this.shop = shop;
        this.databaseManager = TimesLimitedShop.getDatabaseManager();
    }

    
 // 创建格式化工具方法
    private static String formatPrice(double formatedSellPrice) {
        return String.format("%.2f", formatedSellPrice);
        // 或者: return new DecimalFormat("0.00").format(price);
    }
    
    @Async
    public static int checkAndFormatIntStr(Player player, String numStr) {
    	int num = -1;
    	if (numStr == null || numStr == "" || numStr.isBlank()) {
    		return num;
    	}
    	if (NumberUtils.isCreatable(numStr)) {
			// 1. 从字符串创建 Number 对象
            Number val = NumberUtils.createNumber(numStr);
            
            // 2. 转换为 BigDecimal (建议先转 String 以避免 double 精度抖动)
            BigDecimal bd = new BigDecimal(val.toString());
            
            // 3. 向上取整至小数点后 2 位
            // RoundingMode.CEILING: 向正无穷方向舍入
            // RoundingMode.UP: 远离零的方向舍入（通常用于处理金额）
            bd = bd.setScale(0, RoundingMode.UP);
            
            // 4. 获取最终结果
            num = bd.intValue();
            
		} else {
			player.sendMessage("§c数量 " + numStr + " 不是一个有效的整数！");
			player.sendMessage("§c请重试输入一个正确的整数！");
		}
    	return num;
    }
    @Async
    public static int convertInputStrToInt(Player player, String numStr) {
    	int num = -1;
    	if (numStr == null || numStr == "" || numStr.isBlank()) {
    		num = -1;
    	} else {
    		num = checkAndFormatIntStr(player, numStr);
    	}
    	return num;
    }
    
    @Async
    public static void openItemLimitInputMenu(Player player, String shopId, String itemId, String itemName, double buyPrice, double sellPrice) {
    	CustomForm.Builder builder = CustomForm.builder()
    		    .title("§e§l请输入商品 " + itemName + " 的限购数量后提交")
    		    .input("§a§l请输入限购数量§r§7(默认-1表示无限)", "-1")
    		    .input("§b§l请输入限售数量§r§7(默认-1表示无限)", "-1")
    		    .validResultHandler((response) -> {
    		    	
    		    	String buyLimitStr = response.asInput(0);
    		    	String sellLimitStr = response.asInput(1);
    		    	int buyLimit = convertInputStrToInt(player, buyLimitStr);
    		    	int sellLimit = convertInputStrToInt(player, sellLimitStr);
    		    	ItemUtil itemconfig = new ItemUtil(TimesLimitedShop.getPlugin());
    		    	itemconfig.saveHandItemWithPrice(player, shopId, itemId, itemName, buyPrice, sellPrice, buyLimit, sellLimit);
    		    });
    	TimesLimitedShop.sendNewForm(player, builder.build());
    }
    @Async
    public static void openSaveItemConfirmMenu(Player player, String shopId, String itemId, String itemName, double buyPrice, double sellPrice) {
    	BigDecimal formatedBuyPriceV = new BigDecimal(Double.toString(buyPrice));
    	formatedBuyPriceV = formatedBuyPriceV.setScale(2, RoundingMode.UP);
    	double formatedBuyPrice = formatedBuyPriceV.doubleValue();
    	BigDecimal formatedSellPriceV = new BigDecimal(Double.toString(sellPrice));
    	formatedSellPriceV = formatedSellPriceV.setScale(2, RoundingMode.UP);
    	double formatedSellPrice = formatedSellPriceV.doubleValue();
    	ModalForm.Builder builder = ModalForm.builder()
    		    .title("§6§l创建/保存手中商品: " + itemName)
    		    .content("§e购买价格: §a" + formatPrice(formatedBuyPrice) + "\n" + "§b回收价格: §a" + formatPrice(formatedSellPrice) + "\n§3确认保存此商品§e(物品id: §a" + itemId + "§e)§3到§e(id为 §a" + shopId + "§e)§3的商店?" + "\n§c注意：此操作将覆盖此商店中§6(物品id为 §a" + itemId + "§6)§c的物品信息")
    		    .button1("§2§l确定")
    		    .button2("§3§l取消")
    		    .validResultHandler((response) -> {
    		      if (response.clickedButtonId() == 0){
    		    	  openItemLimitInputMenu(player, shopId, itemId, itemName, formatedBuyPrice, formatedSellPrice);
    		      }
    		    });
    	TimesLimitedShop.sendNewForm(player, builder.build());
    }
    @Async
    public void openShopAmountSelectMenu(Player player, ShopItem item, int maxAmount, boolean isBuy, boolean isBedRock) {
    	 String isBuyStr;
    	if (isBuy) {
    		isBuyStr = "购买";
    	} else {
    		isBuyStr = "回收";
    	}
    	int maxSelectAmount = Math.min(maxAmount, 1000);
    	if (maxSelectAmount <= 0) {
    		maxSelectAmount = 1000;
    	}
    	CustomForm.Builder builder = CustomForm.builder()
    	        .title("§b" + isBuyStr + " " + item.getDisplayname())
    	        //.input("§e请输入想要" + inBuyStr + "的商品数量", "§7此商品当前剩余最大可" + inBuyStr + "数量: " + maxTimeLeft);
    	        .slider("\n§3选择的商品数量", 1, maxSelectAmount, 1, 1);

    	builder.label("§a§l请选择" + isBuyStr + "数量后提交");

    	builder.validResultHandler(response -> {
    		ShopManager shopManager = new ShopManager(shop);
            int playerInputAmount = (int) Math.floor(response.asSlider());
            if (isBuy) {
            	shopManager.processBuy(player, item, playerInputAmount);
            } else {
            	shopManager.processSell(player, item, playerInputAmount);
            }
            
        });
    	TimesLimitedShop.sendNewForm(player, builder.build());
    	
    }
    @Async
    public String getItemLoreOrInfo(Player player, ShopItem item, boolean isLore, boolean isBedRock) {
    	int bought = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), true);
        int sold = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), false);
        
        int buyTimeLeft = item.getMaxbuytimes() - bought;
        int sellTimeLeft = item.getMaxselltimes() - sold;
        String buyTimeLeftStr = (item.getMaxbuytimes() < 0) ? "无限" : String.valueOf(Math.max(0, buyTimeLeft));
        String sellTimeLeftStr = (item.getMaxselltimes() < 0) ? "无限" : String.valueOf(Math.max(0, sellTimeLeft));
        double buyPrice = item.getBuyprice();
       
        double sellPrice = item.getSellprice();
        
        BigDecimal formatedBuyPriceV = new BigDecimal(Double.toString(buyPrice));
    	formatedBuyPriceV = formatedBuyPriceV.setScale(2, RoundingMode.UP);
    	buyPrice = formatedBuyPriceV.doubleValue();
    	BigDecimal formatedSellPriceV = new BigDecimal(Double.toString(sellPrice));
    	formatedSellPriceV = formatedSellPriceV.setScale(2, RoundingMode.UP);
    	sellPrice = formatedSellPriceV.doubleValue();
    	double discountBuyPrice = DiscountManager.getDiscountedPrice(player, buyPrice);
        String buyPriceStr;
        if (discountBuyPrice > 0 && buyPrice > 0) {
        	if (discountBuyPrice < buyPrice) {
        		//buyPriceStr = "§7§m" + buyPrice + " §r§e" + discountBuyPrice + "§a";
        		buyPriceStr = formatPrice(discountBuyPrice);
        	} else {
        		buyPriceStr = formatPrice(buyPrice);
        	}
        } else {
        	buyPriceStr = "无法购买";
        }
        String sellPriceStr = (sellPrice <= 0) ? "无法回收" : String.valueOf(Math.max(0, sellPrice));
        String cointype = item.getCointype();
        String loreText = "";
        if (isLore && isBedRock) {
        	loreText = item.getDisplayname() + "\n";
        }
        
        List<String> lore = isLore ? item.getLore() : item.getInfo();
        if (lore != null && !lore.isEmpty()) {
        	List<String> updatedLore = lore.stream()
        		    .map(line -> line
        		    	.replace("%cointype%", cointype)
        		        .replace("%buyprice%", buyPriceStr)
        		        .replace("%buytimesleft%", buyTimeLeftStr)
        		        .replace("%sellprice%", sellPriceStr)
    		            .replace("%selltimesleft%", sellTimeLeftStr))
        		    .collect(Collectors.toList());
        	if (isBedRock) {
        		loreText = loreText + String.join("\n", updatedLore);
        	}
        }
        
        return loreText;
    }
    
    @Async
    public void openShopConfirmMenu(Player player, TLShop shop, ShopItem item, boolean isBedRock) {
    	ModalForm.Builder builder = ModalForm.builder()
    		    .title(item.getDisplayname());
    	// 计算剩余次数
        int bought = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), true);
        int sold = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), false);
        
        int buyTimeLeft = item.getMaxbuytimes() - bought;
        int sellTimeLeft = item.getMaxselltimes() - sold;
        double buyPrice = item.getBuyprice();
        double sellPrice = item.getSellprice();

        BigDecimal formatedBuyPriceV = new BigDecimal(Double.toString(buyPrice));
    	formatedBuyPriceV = formatedBuyPriceV.setScale(2, RoundingMode.UP);
    	buyPrice = formatedBuyPriceV.doubleValue();
    	BigDecimal formatedSellPriceV = new BigDecimal(Double.toString(sellPrice));
    	formatedSellPriceV = formatedSellPriceV.setScale(2, RoundingMode.UP);
    	sellPrice = formatedSellPriceV.doubleValue();
    	double discountBuyPrice = DiscountManager.getDiscountedPrice(player, buyPrice);
    	
        String infoText = getItemLoreOrInfo(player, item, false, isBedRock);
        
        
        /*
        if (buyPrice > 0) {
        	btnText = "\n" + "§6购买价格§7: §a" + buyPrice + " §e金币\n " + "§7[ 剩余可购买数量: " + buyTimeLeftStr + " ]\n";
        	if (sellPrice > 0) {
        		btnText = btnText + "\n" + "§d回收价格§7: §a" + sellPrice + " §e金币\n " + "§7[ 剩余可回收数量: " + sellTimeLeftStr + " ]";
        	}
        } else {
        	if (sellPrice > 0) {
        		btnText = "\n" + "§d回收价格§7: §a" + sellPrice + " §e金币\n " + "§7[ 剩余可回收数量: " + sellTimeLeftStr + " ]";
        	}
        }
        */
        builder.content(infoText);
        if (discountBuyPrice > 0) {
        	builder.button1("§6§l点击购买");
        }
        if (sellPrice > 0) {
        	builder.button2("§d§l点击回收");
        }
        
        builder.validResultHandler((response) -> {
        	ShopManager shopManager = new ShopManager(shop);
            if (response.clickedButtonId() == 0) {
    			if (ShopManager.reachBuyLimit(player, item)) {
    				return;
    			}
            	if (item.isSingleItem()) {
            		shopManager.processBuy(player, item, 1);
            	} else {
            		double balance = QcEconomyAPI.getBalance(player, item.getCointype());
            		int canBuyAmount = (int) Math.floor(balance/discountBuyPrice);
            		if (canBuyAmount > 0) {
            			int maxAmount =  Math.min(buyTimeLeft, canBuyAmount);
            			if (buyTimeLeft < 0) {
            				maxAmount = canBuyAmount;
            			}
            			
            			openShopAmountSelectMenu(player, item, maxAmount, true, isBedRock);
            		} else {
            			double needBal = discountBuyPrice - balance;
            			ShopManager.messageNoBal(player, needBal, item.getCointype());
            			return;
            		}
        
            		
            	}
            	
            } else {
            	if (ShopManager.reachSellLimit(player, item)) {
    				return;
    			}
            	if (item.isSingleItem()) {
            		shopManager.processSell(player, item, 1);
            	} else {
            		
            		
            		
            		ItemStack soldItem = ShopManager.getMatchedItem(player, item);
            	    if (soldItem == null) {
            	    	ShopManager.messageBuyOrSellFail(player);
            	    	return;
            	    }
            		int itemAmountInInv = ItemUtil.findAllItemsInInv(player, soldItem);
            		if (itemAmountInInv > 0) {
            			int maxAmount =  Math.min(sellTimeLeft, itemAmountInInv);
            			if (sellTimeLeft < 0) {
            				maxAmount = itemAmountInInv;
            			}
            			openShopAmountSelectMenu(player, item, maxAmount, false, isBedRock);
            		} else {
            			ItemUtil.messageNoEnoughItems(player, soldItem);
            		}
        
            		
            	}
            }
        });
        TimesLimitedShop.sendNewForm(player, builder.build());
    }
    
    
    
    @Async
    public void openShopMenu(Player player, boolean isBedRock) {
    	Bukkit.getScheduler().runTaskAsynchronously(JavaPlugin.getPlugin(TimesLimitedShop.class), () -> {

    		/*
            UUID bedrockUuid = TimesLimitedShop.getValidBedrockUuid(player, baseAPI);
            if (bedrockUuid == null) {
            	return;
            }
            */
    		if (isBedRock) {
    			List<ShopItem> buttonItems = new ArrayList<ShopItem>();
                SimpleForm.Builder builder = SimpleForm.builder()
            	        .title(shop.getShopname())
            	        .content(shop.getShopinfo());
                
                
                for (ShopItem item : shop.getItems()) {   
                    
                    String loreText = getItemLoreOrInfo(player, item, true, isBedRock);

                    if (loreText == "") continue;
                    String imageType = item.getItemImageType();
                    FormImage.Type formImageType = ConfigReadUtil.getImageTypeFromStr(imageType);
                    String itemImage = item.getItemImage();
                    if (itemImage == null || itemImage.isBlank()) {
                    	formImageType = FormImage.Type.PATH;
                    	Material material = Material.matchMaterial(item.getMaterial());
                    	if (material != null) {
                    		itemImage = BedrockTextureMapper.getTexturePath(material);
                    	} else {
                    		ShopManager.messageNoMaterial(player, item);
                    		return;
                    	}
                    	
                    }
                    
                    if (formImageType == null) {
                    	Bukkit.getLogger().log(Level.WARNING, "ID 为 " + item.getId() + "的物品 itemImageType 配置有误, 请检查配置, 已默认设置为PATH");
                    	formImageType = FormImage.Type.PATH;
                    }
                    FormImage image = FormImage.of(formImageType, itemImage);
                    ButtonComponentImpl but = new ButtonComponentImpl(loreText, image);
                    builder.button(but);
                    buttonItems.add(item);
                    
                }
                
                // 最后生成 SimpleForm 对象并发送
                
                builder.validResultHandler(response -> {
    	            int buttonId = response.clickedButtonId();
    	            ShopItem item = buttonItems.get(buttonId);
    	            // 计算剩余次数
                    int bought = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), true);
                    int sold = databaseManager.getValidCount(player.getUniqueId(), item.getId(), item.getRefreshtime(), false);
                    
                    int buyTimeLeft = item.getMaxbuytimes() - bought;
                    int sellTimeLeft = item.getMaxbuytimes() - sold;
                    buyTimeLeft = (item.getMaxbuytimes() > 0) ? Math.max(0, buyTimeLeft) : -1;
                    sellTimeLeft = (item.getMaxbuytimes() > 0) ? Math.max(0, sellTimeLeft) : -1;
                    
                    // 处理按钮文本 (替换占位符)
                    //if (item.isOnlyPerformCommand()) {
                    //	CommandUtil.pefermCmdToPlayer(player, item);
                    //} else {
                    openShopConfirmMenu(player, shop, item, isBedRock);
                    //}
                    
                    /*
                    if (item.getMaxbuytimes() > 0) {
                    	if (buyTimeLeft == 0) {
                    		player.sendMessage("§c你今日可购买此物品的数量已达上限!");
                    	} else {
                    		player.sendMessage("§c你还可以购买此物品" + buyTimeLeft + "个!");
                    	}
                    }
                    */
    	        });
                TimesLimitedShop.sendNewForm(player, builder.build());
    		}
            
            
    	});
    	

    }
}