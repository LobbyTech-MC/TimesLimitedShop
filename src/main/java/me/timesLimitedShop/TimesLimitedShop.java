package me.timesLimitedShop;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Filter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

import com.xigua.baseAPI.BaseAPI;
import com.xigua.cumulus.form.Form;

import lombok.Getter;
import me.timesLimitedShop.menus.ShopMenu;
import me.timesLimitedShop.utils.ConfigUpdater;
import me.timesLimitedShop.utils.DatabaseManager;
import me.timesLimitedShop.utils.DiscountManager;
import me.timesLimitedShop.utils.ItemUtil;
import me.timesLimitedShop.utils.ShopManager;

@EnableAsync
public final class TimesLimitedShop extends JavaPlugin implements CommandExecutor{
	
	@Getter
	private static BaseAPI baseAPI;
	private static Map<String, TLShop> allShops = new ConcurrentHashMap<>();
	@Getter
    private static DatabaseManager databaseManager;
	// 状态锁：标记当前是否正在重载
    private boolean isReloading = false;
    @Getter
    private static JavaPlugin plugin;
    private Filter filter;

    @Async
    public static void sendNewForm(Player player, Form form) {
        UUID uuid = player.getUniqueId();
        //if (formLock.contains(uuid)) return; // 如果正在处理中，则无视新请求

        //formLock.add(uuid);
        // 发送 Form
        baseAPI.sendForm(uuid, form);

        // 0.5秒后自动解锁，防止意外锁死
        //Bukkit.getScheduler().runTaskLater(JavaPlugin.getPlugin(TimesLimitedShop.class), () -> formLock.remove(uuid), 1L);
        //Bukkit.getScheduler().runTaskLater(JavaPlugin.getPlugin(TimesLimitedShop.class), () -> formLock.remove(uuid), 10L);
    }
    
    @Async
	public void setupConfig() {
    	YamlConfiguration defaultConfigTemplate = new YamlConfiguration();
    	defaultConfigTemplate.set("mysql.host", "127.0.0.1"); // 示例默认值
    	defaultConfigTemplate.set("mysql.port", "11111");
    	defaultConfigTemplate.set("mysql.database", "minecraft");
    	defaultConfigTemplate.set("mysql.tablePrefix", "tlshop_");
    	defaultConfigTemplate.set("mysql.user", "dbuser");
    	defaultConfigTemplate.set("mysql.password", "dbpwd");
    	defaultConfigTemplate.set("mysql.useSSL", false);
    	defaultConfigTemplate.set("discounts.default", 1.0);
    	defaultConfigTemplate.set("discounts.vip1", 0.95);
    	defaultConfigTemplate.set("discounts.vip2", 0.90);
    	defaultConfigTemplate.set("discounts.vip3", 0.85);
    	defaultConfigTemplate.set("discounts.vip4", 0.80);
    	defaultConfigTemplate.set("discounts.vip5", 0.75);
    	defaultConfigTemplate.set("discounts.vip6", 0.70);
    	defaultConfigTemplate.set("discounts.vip7", 0.65);
    	defaultConfigTemplate.set("discounts.vip8", 0.60);
    	defaultConfigTemplate.set("discounts.vip9", 0.55);
    	defaultConfigTemplate.set("discounts.vip10", 0.50);
    	defaultConfigTemplate.set("discounts.customgroup", 0.77);
    	ConfigUpdater shopConfigUpdater = new ConfigUpdater(this, "config.yml", defaultConfigTemplate);
	    shopConfigUpdater.updateAllConfigs();
    }
    @Async
    public static void readShopConfig(File file) {
    	try {
        	String shopId = file.getName().replace(".yml", "");
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);
            
            // 创建 Shop 对象时，内部会自动递归解析所有的 ShopItem
            TLShop shop = new TLShop(shopId, config);
            allShops.put(shopId, shop);
            
        } catch (Exception e) {
            Bukkit.getLogger().severe("加载配置文件出错: " + file.getName());
            e.printStackTrace();
        }
    }
	@Async
	public static void setupShopConfigs() {


		YamlConfiguration defaultShopTemplate = new YamlConfiguration();
		defaultShopTemplate.set("shopname", "§2§l宝藏商店"); // 示例默认值
		defaultShopTemplate.set("rows", 3);
		defaultShopTemplate.set("shopinfo", "§e请选择商品");
		defaultShopTemplate.set("items.baozang.material", "diamond");
		defaultShopTemplate.set("items.baozang.displayname", "§6§l宝藏");
		List<String> info = new ArrayList<String>();
		info.add("§6购买价格§7: §a%buyprice% §e%cointype%");
		info.add("§7[ 剩余可购买数量: %buytimesleft% ]");
		info.add("§d回收价格§7: §a%sellprice% §e%cointype%");
		info.add("§7[ 剩余可回收数量: %selltimesleft% ]");
		defaultShopTemplate.set("items.baozang.info", info);
		List<String> lore = new ArrayList<String>();
		lore.add("§6购买价格§7: §a%buyprice% §e%cointype%  §d回收价格§7: §a%sellprice% §e%cointype%");
		defaultShopTemplate.set("items.baozang.lore", lore);
		defaultShopTemplate.set("items.baozang.buyprice", 5.0);
		defaultShopTemplate.set("items.baozang.sellprice", 2.5);
		defaultShopTemplate.set("items.baozang.maxbuytimes", -1);
		defaultShopTemplate.set("items.baozang.maxselltimes", 10);
		defaultShopTemplate.set("items.baozang.refreshtime", "04:00:00");
		defaultShopTemplate.set("items.baozang.slot", 10);
		defaultShopTemplate.set("items.baozang.itemImageType", "PATH");
		defaultShopTemplate.set("items.baozang.cointype", "金币");
		defaultShopTemplate.set("items.baozang.itemImage", "textures/map/map_background.png");
		//defaultShopTemplate.set("items.baozang.onlyPerformCommand", false);
		//defaultShopTemplate.set("items.baozang.performCommand", "give %player% diamond 1");
		defaultShopTemplate.set("items.baozang.singleItem", false);
		defaultShopTemplate.set("items.baozang.useSavedItem", true);
		defaultShopTemplate.set("items.baozang.savedItem", new ItemStack(Material.AIR));
	    // 定义你想初始化的默认文件列表
	    String[] defaultShops = {"exampleshop.yml", "default-shop.yml"};
	    
	    // 1. 定义文件夹对象
	    File shopFolder = new File(plugin.getDataFolder(), "shops");

	    // 2. 首先检查文件夹是否存在且确实是个目录
	    if (!shopFolder.exists() || !shopFolder.isDirectory()) {
	    	plugin.getLogger().warning("目录 shops/ 不存在！正在创建...");
	        shopFolder.mkdirs(); // 如果不存在则创建
	    }

	    
	    // 3. 获取所有以 .yml 结尾的文件
	    // 使用 listFiles 的过滤器，只把符合条件的存入数组
	    File[] ymlFiles = shopFolder.listFiles((dir, name) -> name.toLowerCase().endsWith(".yml"));

	    // 4. 判断结果
	    if (ymlFiles != null && ymlFiles.length > 0) {
	    	plugin.getLogger().info("成功找到 " + ymlFiles.length + " 个商店配置文件。");
	        
	        ConfigUpdater shopConfigUpdater = new ConfigUpdater(plugin, "shops", defaultShopTemplate);
		    shopConfigUpdater.updateAllConfigs();
	        
	        // 遍历加载
		    allShops.clear();
	        for (File file : ymlFiles) {
	        	readShopConfig(file);
		    }
	    } else {
	        //getLogger().warning("shops/ 目录下没有发现任何 .yml 文件！");
	        for (String fileName : defaultShops) {
		        File file = new File(shopFolder, fileName);
		        if (!file.exists()) {
		            // 注意这里的路径要对应 resources 里的实际路径
		        	plugin.saveResource("shops/" + fileName, false);
		            readShopConfig(file);
		            
		        }
		    }
	    }
	    
	    
	    
	}
	


	@Async
	public void ignoreFloodgateError() {
	    
		filter = new Filter() {
	        @Override
	        public boolean isLoggable(LogRecord record) {
	            // 检查日志内容是否包含指定的报错信息
	            if (record.getMessage() != null && 
	                record.getMessage().contains("Couldn't find stored form for player")) {
	                return false; // 返回 false 则屏蔽该条日志
	            }
	            return true; // 其他日志正常放行
	        }
	    };

	    // 1. 应用到全局 Bukkit Logger
	    Bukkit.getLogger().setFilter(filter);
	    
	    // 2. 应用到根 Logger (某些服务器核心会将日志转发到根节点)
	    Logger.getLogger("").setFilter(filter);
	    
	    // 3. 专门针对名为 "floodgate" 的 Logger 进行拦截
	    Logger.getLogger("floodgate").setFilter(filter);

	    //getLogger().info("§a[系统] 已尝试拦截 Floodgate 表单冲突日志。");
	}
	
	@Async
    public void loadTLShopPlugin(boolean isReloading) {
        getLogger().log(Level.INFO, "#######################################################");
	    getLogger().log(Level.INFO, "");
	    getLogger().log(Level.INFO, "正在加载商城插件...");
	    TimesLimitedShop.plugin = JavaPlugin.getPlugin(TimesLimitedShop.class);
	    // 1. 保存/加载默认配置文件 (如果还没有 config.yml)
	    saveDefaultConfig();
	    reloadConfig();
	    setupConfig();
	    setupShopConfigs();
	    ignoreFloodgateError();
	    new DiscountManager(this);
	    ShopManager.start();
	    // 2. 获取配置文件中的 mysql 部分
	    ConfigurationSection mysqlSection = getConfig().getConfigurationSection("mysql");

	    if (mysqlSection == null) {
	        getLogger().severe("无法在 config.yml 中找到 mysql 配置段！插件将关闭...");
	        getServer().getPluginManager().disablePlugin(this);
	        return;
	    }

	    // 3. 异步或同步初始化数据库管理器
	    try {
	        databaseManager = new DatabaseManager(mysqlSection);
	        getLogger().info("§a[数据库] 成功连接至 MySQL！");
	    } catch (Exception e) {
	        getLogger().severe("§c[数据库] 连接失败，请检查配置信息！");
	        e.printStackTrace();
	        getServer().getPluginManager().disablePlugin(this);
	        return;
	    }
	        
	    baseAPI = (BaseAPI) getServer().getPluginManager().getPlugin("BaseAPI");
	    getLogger().info("已成功接入baseAPI");
	    	
	    if (!isReloading) {
	    	getCommand("tlshop").setExecutor(this);
	    }
	    
	        
	    getLogger().log(Level.INFO, "");
	    getLogger().log(Level.INFO, "商城插件加载完成!");
	    getLogger().log(Level.INFO, "#######################################################");
	 }
    
    
    @Async
    public void unloadTLShopPlugin(boolean isReloading) {
    	if (!isReloading) {
    		HandlerList.unregisterAll(this);
        	getCommand("tlshop").setExecutor(null);
        	getCommand("tlshop").setTabCompleter(null);
        	// Cancel all tasks from this plugin immediately
            Bukkit.getScheduler().cancelTasks(this);
            
            
    	}
    	ShopManager.shutdown();
    	DiscountManager.shutdown();
    	allShops.clear();
    	TimesLimitedShop.baseAPI = null;
    	filter = null;

    	
    	// 重要：在插件关闭时关闭数据库连接池，释放资源
        if (databaseManager != null) {
            databaseManager.close(); 
            databaseManager = null;
        }
        
        /**
         * Close all inventories on the server to prevent item dupes
         * (Incase some idiot uses /reload)
         */
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.closeInventory();
        }
        TimesLimitedShop.plugin = null;
    }
    @Override
    @Async
    public void onEnable() {

    	loadTLShopPlugin(false);
        
    }
    

    @Async
    public static double checkAndFormatNumStr(Player player, String numStr, RoundingMode mode) {
    	double num = 0;
    	if (NumberUtils.isCreatable(numStr)) {
			// 1. 从字符串创建 Number 对象
            Number val = NumberUtils.createNumber(numStr);
            
            // 2. 转换为 BigDecimal (建议先转 String 以避免 double 精度抖动)
            BigDecimal bd = new BigDecimal(val.toString());
            
            // 3. 向上取整至小数点后 2 位
            // RoundingMode.CEILING: 向正无穷方向舍入
            // RoundingMode.UP: 远离零的方向舍入（通常用于处理金额）
            bd = bd.setScale(2, mode);
            
            // 4. 获取最终结果
            num = bd.doubleValue();
            
		} else {
			player.sendMessage("§c参数 " + numStr + " 不是一个有效的数字！");
			player.sendMessage("§c请修改此参数为数字后重试！");
		}
    	return num;
    }
    
    
    public void sendHelpMessage(CommandSender sender) {
    	sender.sendMessage("§b===== 商城帮助 =====");
    	sender.sendMessage("§e插件命令使用权限: §atlshop.user §e默认管理员权限: §atlshop.admin");
    	sender.sendMessage("");
    	sender.sendMessage("§e1. §6/tlshop reload  §7--- §a重载插件");
    	sender.sendMessage("§e2. §6/tlshop help  §7--- §a获取商店插件帮助");
    	sender.sendMessage("§e3. §6/tlshop listshop [商店id]  §7--- §a获取(指定商店id的)商店内的所有商品列表");
    	sender.sendMessage("§e4. §6/tlshop saveitem <商店id> <物品id> [<商品名称> <购买价格> <回收价格>]");
    	sender.sendMessage("          §7--- §a将手中的物品新建/覆盖 保存 为/至 指定ID的商店 中的 指定ID物品");
    	sender.sendMessage("§e5. §6/tlshop open <商店id> [玩家名]  §7--- §a(为指定玩家)打开指定id的商店");
    	sender.sendMessage(" ");
    	sender.sendMessage("§e拥有§atlshop.group.<组别> §e的玩家将获得对应折扣 越往下优先级越高");
    	sender.sendMessage("§e如 §atlshop.group.vip6 §e拥有6折， 同时拥有 §atlshop.discounts.customgroup §e的玩家拥有77折权限（越往下优先级越高）");
    	sender.sendMessage("§6你也可以在config.yml中自定义折扣组别");
    }
	@Override
    @Async
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
		
		// 1. 基础验证
        if (!cmd.getName().equalsIgnoreCase("timeslimitedshop") && !cmd.getName().equalsIgnoreCase("tlshop")) return false;
        
        // 2. 权限检查（可选）
        if (!sender.hasPermission("tlshop.user")) {
            sender.sendMessage(ChatColor.RED + "你没有足够的权限!");
            return true;
        }
    	
    	// 如果正在重载，拦截所有指令请求
        if (this.isReloading) {
            sender.sendMessage("§c插件正在重新加载配置文件，请稍后再试...");
            return false;
        }
        
    	///tlshop reload
    	if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            // 权限检查
            if (!sender.hasPermission("tlshop.admin")) {
                sender.sendMessage("§c你没有权限这么做。");
                return false;
            }
            
            // 执行重载
            reloadPluginConfig();
            return true;
        }
    	
    	///tlshop help
    	if (args.length == 0 || (args.length > 0 && args[0].equalsIgnoreCase("help"))) {
            // 权限检查
            if (!sender.hasPermission("tlshop.admin")) {
                sender.sendMessage("§c你没有权限这么做。");
                return false;
            }
            
            sendHelpMessage(sender);
            return true;
        }
    	
    	
    	///tlshop listshop [商店id]
    	if (args.length > 0 && args[0].equalsIgnoreCase("listshop")) {
            // 权限检查
            if (!sender.hasPermission("tlshop.admin")) {
                sender.sendMessage("§c你没有权限这么做。");
                return false;
            }
            if (args.length == 1) {
            	AtomicInteger index = new AtomicInteger(1);
                allShops.forEach((key, value) -> {
            	    sender.sendMessage("§a当前商店列表如下: ");
            	    sender.sendMessage("§3" + index.getAndIncrement() + ". §e商店id: §a" + key + "§7 -> §6商店名称: §b" + value.getShopname());
                });
            }
            
            if (args.length == 2) {
            	TLShop shop = allShops.get(args[1]);
            	if (shop == null) {
            		sender.sendMessage("§c找不到 ID为 " + args[1] + " 的商店");
            	} else {
            		List<ShopItem> shopItems = shop.getItems();
            		if (shopItems == null || shopItems.isEmpty()) {
            			sender.sendMessage("§cID为 " + args[1] + " 的商店中没有商品");
            		} else {
            			AtomicInteger index = new AtomicInteger(1);
            			shopItems.forEach((shopItem) -> {
                     	    sender.sendMessage("§aID为 " + args[1] + " 的商店中有下列商品:");
                     	    sender.sendMessage("§3" + index.getAndIncrement() + ". §e商品id: §a" + shopItem.getId() + "§7 -> §6商品名称: §b" + shopItem.getDisplayname());
                         });
            		}
            	}
            }
            
            return true;
        }

    	///tlshop saveitem <商店id> <物品id> [<商品名称> <购买价格> <回收价格>]
    	if (args.length > 0 && args[0].equalsIgnoreCase("saveitem")) {
    		if (!(sender instanceof Player)) {
    			sender.sendMessage("§c只有在线玩家才可以使用此命令");
                return false;
    		}
    		Player p = (Player) sender;
            // 权限检查
            if (!p.hasPermission("tlshop.admin")) {
                p.sendMessage("§c你没有权限这么做。");
                return false;
            }
            
            if (args.length == 3) {
            	ItemUtil itemconfig = new ItemUtil(this);
                itemconfig.saveHandItem(p, args[1], args[2]);
                return true;
            }
            
            if (args.length == 6) {
            	double buyPrice = checkAndFormatNumStr(p, args[4], RoundingMode.UP);
            	double sellPrice = checkAndFormatNumStr(p, args[5], RoundingMode.UP);

            	ShopMenu.openSaveItemConfirmMenu(p, args[1], args[2], args[3], buyPrice, sellPrice);
                return true;
            }
        }
    	
    	
        
        ///tlshop open <商店id> [玩家名]
        

        // 3. 参数验证
        if ("open".equalsIgnoreCase(args[0]) && (args.length < 2 || args.length > 3)) { // 必需参数检查
            sender.sendMessage(ChatColor.RED + "命令输入有误，正确的用法: /tlshop open <商店id> [玩家名]");
            return false; // 触发 plugin.yml 中的 usage 提示
        }

        // 4. 参数解析
        if (args.length == 2) { // 必需参数检查
        	if (!(sender instanceof Player)) {
        		sender.sendMessage(ChatColor.RED + "只有玩家才可以打开商店");
        		return false;
        	} else {
        		openTLShop((Player)sender, args[1]);
        		return true;
        	}
        }
        
        if (args.length == 3) { // 必需参数检查
        	if (!sender.hasPermission("tlshop.admin")) {
                sender.sendMessage(ChatColor.RED + "你没有足够的权限!");
                return false;
            }
        	Player player = Bukkit.getPlayer(args[2]);
        	if (player == null) {
        		sender.sendMessage(ChatColor.RED + "玩家" + args[2] + "不在线或不存在");
                return false;
        	}
        	openTLShop(player, args[1]);
        	return true;
        }
        return false;
    }

    
    private void reloadPluginConfig() {
    	this.isReloading = true; // 开启锁
    	try {
    		unloadTLShopPlugin(true);
        	loadTLShopPlugin(true);
        } finally {
            this.isReloading = false; // 无论成功失败，最后都解锁
        }
    	
	}


    /*
	@Async
    public static UUID getValidBedrockUuid(Player player, BaseAPI baseAPI) {
    	if (!player.isOnline()) return null;

        UUID playerUuid = player.getUniqueId();
        UUID bedrockUuid = null;

        // 尝试从 BaseAPI 获取
        
        var info = baseAPI.getPlayerInfo(player);
        if (info != null) {
        	//sender.sendMessage("§c[baseAPI] 正确连接了BaseAPI。");
            bedrockUuid = info.getUuid();
        } else {
            // 如果 BaseAPI 返回 null，我们直接从 Floodgate 官方 API 捞
            if (FloodgateApi.getInstance().isFloodgatePlayer(playerUuid)) {
                bedrockUuid = playerUuid; // Floodgate 玩家在 Bukkit 里的 UUID 通常就是可用的映射 UUID
            }
        }
        

        if (FloodgateApi.getInstance().isFloodgatePlayer(playerUuid)) {
            bedrockUuid = playerUuid; // Floodgate 玩家在 Bukkit 里的 UUID 通常就是可用的映射 UUID
        }
        if (bedrockUuid == null) {
        	//player.sendMessage("§c[错误] 无法识别基岩版身份，请联系管理员。");
        	//return null;  //防止java版玩家打开基岩版表单
        	
            return playerUuid; // 仅基岩版
        }
        
        return bedrockUuid;
    }
    */
    @Async
    private void openTLShop(Player sender, String shopId) {
        sender.closeInventory();

        
        TLShop shop = allShops.get(shopId); // 从你的 Map 中获取
        if (shop != null) {
            new ShopMenu(shop).openShopMenu(sender, true);
        } else {
        	getLogger().log(Level.WARNING, "§cID为" + shopId + "的商店不存在！");
        }
   
    }

    @Override
    @Async
    public void onDisable() {
    	
    	unloadTLShopPlugin(false);
    	
    }
}
