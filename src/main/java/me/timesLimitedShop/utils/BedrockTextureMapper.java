package me.timesLimitedShop.utils;

import org.bukkit.Material;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
public class BedrockTextureMapper {

    /**
     * 根据 Java Material 获取基岩版材质路径
     * @param material Java 版材质枚举
     * @return 基岩版资源路径 (带 .png)
     */
	@Async
    public static String getTexturePath(Material material) {
        String name = material.name().toLowerCase();

        // 1. 处理特殊命名的映射 (Java 与基岩版不一致的情况)
        switch (material) {
            case GOLDEN_SWORD: return "textures/items/gold_sword.png";
            case GOLDEN_PICKAXE: return "textures/items/gold_pickaxe.png";
            case GOLDEN_AXE: return "textures/items/gold_axe.png";
            case GOLDEN_SHOVEL: return "textures/items/gold_shovel.png";
            case GOLDEN_HOE: return "textures/items/gold_hoe.png";
            case GOLDEN_CHESTPLATE: return "textures/items/gold_chestplate.png";
            case NETHERITE_UPGRADE_SMITHING_TEMPLATE: return "textures/items/netherite_upgrade_smithing_template.png";
            case EXPERIENCE_BOTTLE: return "textures/items/experience_bottle.png";
            case OMINOUS_TRIAL_KEY: return "textures/items/trial_key_oniminous.png";
            // 可以在这里持续添加 1.21.1 新物品的特殊映射
		default:
			break;
        }

        // 2. 判断是方块还是物品
        if (material.isBlock()) {
            return "textures/blocks/" + name + ".png";
        } else {
            return "textures/items/" + name + ".png";
        }
    }
}

