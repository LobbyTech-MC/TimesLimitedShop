package me.timesLimitedShop.utils;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
public class RefreshUtil {

    /**
     * 判断是否需要重置
     * @param lastUpdate 数据库记录的最后更新时间
     * @param refreshTimeStr 配置文件里的 "04:00:00"
     * @return true 表示需要清零次数
     */
	@Async
    public static boolean shouldReset(Timestamp lastUpdate, String refreshTimeStr) {
        if (lastUpdate == null) return false;
        if (refreshTimeStr.isBlank()) return false;

        LocalDateTime lastTime = lastUpdate.toLocalDateTime();
        LocalDateTime now = LocalDateTime.now();
        LocalTime refreshTime = LocalTime.parse(refreshTimeStr);
        if (refreshTime == null) return false;

        // 1. 找到“最近的一个刷新点”
        // 如果现在还没到今天的 4 点，那么最近的刷新点是昨天的 4 点
        LocalDateTime latestRefreshPoint = now.with(refreshTime);
        if (now.isBefore(latestRefreshPoint)) {
            latestRefreshPoint = latestRefreshPoint.minusDays(1);
        }

        // 2. 如果最后一次更新是在这个刷新点之前，说明需要重置
        return lastTime.isBefore(latestRefreshPoint);
    }
}