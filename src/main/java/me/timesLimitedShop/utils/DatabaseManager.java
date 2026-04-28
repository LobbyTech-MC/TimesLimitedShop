package me.timesLimitedShop.utils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import me.timesLimitedShop.TimesLimitedShop;

@EnableAsync
public class DatabaseManager {
    private HikariDataSource dataSource;
    private final String table;
    
    public DatabaseManager(ConfigurationSection mysqlSection) {
        HikariConfig config = new HikariConfig();
        String port = mysqlSection.getString("port");
        config.setJdbcUrl("jdbc:mysql://" + mysqlSection.getString("host") + ":" + port + "/" + mysqlSection.getString("database") + "?useSSL=" + mysqlSection.getBoolean("useSSL"));
        config.setUsername(mysqlSection.getString("user"));
        config.setPassword(mysqlSection.getString("password"));
        config.setMaximumPoolSize(mysqlSection.getInt("maxConnection"));
        
        this.dataSource = new HikariDataSource(config);
        this.table = mysqlSection.getString("tablePrefix") + "timesleft";
        setupTable();
    }

    @Async
    private void setupTable() {
        try (Connection con = dataSource.getConnection();
             Statement st = con.createStatement()) {
            // uuid: 玩家ID, item_id: 物品ID, buy_count: 已购, sell_count: 已售
            st.execute("CREATE TABLE IF NOT EXISTS " + table + " (" +
                    "uuid VARCHAR(36), " +
                    "item_id VARCHAR(64), " +
                    "buy_count INT DEFAULT 0, " +
                    "sell_count INT DEFAULT 0, " +
                    "last_update TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                    "PRIMARY KEY (uuid, item_id))");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    /**
     * 增加次数
     * @param isBuy true 为增加购买次数, false 为增加出售次数
     */
    @Async
    public void addTransactionCount(UUID uuid, String itemId, int amount, boolean isBuy) {
        String column = isBuy ? "buy_count" : "sell_count";
        String sql = "INSERT INTO " + table + " (uuid, item_id, " + column + ") VALUES (?, ?, " + amount +") " +
                     "ON DUPLICATE KEY UPDATE " + column + " = " + column + " + " + amount;
        
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, itemId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    /**
     * 获取特定次数
     */
    @Async
    public int getValidCount(UUID uuid, String itemId, String refreshTimeStr, boolean isBuy) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT buy_count, sell_count, last_update FROM " + table + " WHERE uuid=? AND item_id=?")) {
            
            ps.setString(1, uuid.toString());
            ps.setString(2, itemId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Timestamp lastUpdate = rs.getTimestamp("last_update");
                
                // 调用上面的判断逻辑
                if (RefreshUtil.shouldReset(lastUpdate, refreshTimeStr)) {
                    // 已过刷新时间，执行异步重置（或者直接返回 0，并在下次存入时覆盖）
                    resetItemCountForPlayer(uuid, itemId);
                    return 0;
                }
                
                return isBuy ? rs.getInt("buy_count") : rs.getInt("sell_count");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    @Async
    private void resetItemCountForPlayer(UUID uuid, String itemId) {
        String sql = "UPDATE " + table + " SET buy_count = 0, sell_count = 0, last_update = CURRENT_TIMESTAMP WHERE uuid = ? AND item_id = ?";

        // 使用异步任务，不阻塞服务器主线程
        Bukkit.getScheduler().runTaskAsynchronously(JavaPlugin.getPlugin(TimesLimitedShop.class), () -> {
            try (Connection con = dataSource.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                
                ps.setString(1, uuid.toString());
                ps.setString(2, itemId);
                ps.executeUpdate();
                
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }


    @Async
    public void resetAllData() {
        Bukkit.getScheduler().runTaskAsynchronously(JavaPlugin.getPlugin(TimesLimitedShop.class), () -> {
            String sql = "UPDATE " + table + " SET buy_count = 0, sell_count = 0, last_update = CURRENT_TIMESTAMP";
            try (Connection con = dataSource.getConnection();
                 Statement st = con.createStatement()) {
                st.executeUpdate(sql);
                Bukkit.getLogger().info("§a[数据库] 全局限购次数已重置！");
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Async
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            Bukkit.getLogger().info("§e[数据库] 已安全断开连接池。");
        }
    }
}