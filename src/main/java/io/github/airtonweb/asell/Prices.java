package io.github.airtonweb.asell;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

public class Prices {

    private final Map<Material, Double> prices = new EnumMap<>(Material.class);
    private final Map<String, Double> multipliers = new LinkedHashMap<>();
    private final Logger logger;

    public Prices(Logger logger) {
        this.logger = logger;
    }

    public void reload(FileConfiguration config) {
        prices.clear();
        multipliers.clear();

        ConfigurationSection priceSection = config.getConfigurationSection("prices");
        if (priceSection != null) {
            for (String key : priceSection.getKeys(false)) {
                Material mat = Material.matchMaterial(key);
                double val = priceSection.getDouble(key, 0.0);
                if (mat == null || !mat.isItem()) {
                    logger.warning("Material inválido em prices." + key);
                    continue;
                }
                if (val > 0 && Double.isFinite(val)) {
                    prices.put(mat, val);
                }
            }
        }

        ConfigurationSection multSection = config.getConfigurationSection("multipliers");
        if (multSection != null) {
            for (String perm : multSection.getKeys(false)) {
                double mult = multSection.getDouble(perm, 1.0);
                if (mult > 1.0 && Double.isFinite(mult)) {
                    multipliers.put(perm, mult);
                }
            }
        }
    }

    public double getPrice(Material material) {
        return prices.getOrDefault(material, 0.0);
    }

    public double getMultiplier(Player player) {
        double best = 1.0;
        for (Map.Entry<String, Double> entry : multipliers.entrySet()) {
            if (entry.getValue() > best && player.hasPermission(entry.getKey())) {
                best = entry.getValue();
            }
        }
        return best;
    }
}
