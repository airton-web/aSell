package io.github.airtonweb.asell;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;

public class Prices {

    // Tabela de preços: tipo do item -> preço de 1 unidade
    private final Map<Material, Double> prices = new HashMap<>();

    public Prices() {
        // Minérios.
        prices.put(Material.COAL, 1.0);
        prices.put(Material.COPPER_INGOT, 5.0);
        prices.put(Material.IRON_INGOT, 10.0);
        prices.put(Material.GOLD_INGOT, 20.0);
        prices.put(Material.LAPIS_LAZULI, 30.0);
        prices.put(Material.REDSTONE, 40.0);
        prices.put(Material.QUARTZ, 50.0);
        prices.put(Material.AMETHYST_SHARD, 60.0);
        prices.put(Material.DIAMOND, 70.0);
        prices.put(Material.EMERALD, 80.0);
        prices.put(Material.NETHERITE_INGOT, 90.0);

        // Plantações.
        prices.put(Material.WHEAT, 1.0);
        prices.put(Material.CARROT, 1.0);
        prices.put(Material.POTATO, 1.0);
        prices.put(Material.BEETROOT, 1.0);
        prices.put(Material.SUGAR_CANE, 1.5);
        prices.put(Material.PUMPKIN, 2.0);
        prices.put(Material.MELON_SLICE, 0.5);
        prices.put(Material.CACTUS, 1.0);
        prices.put(Material.BAMBOO, 0.5);
        prices.put(Material.NETHER_WART, 3.0);
        prices.put(Material.COCOA_BEANS, 2.0);
    }

    // Devolve o preço de 1 unidade do item, ou 0 se não for vendável
    public double getPrice(Material material) {
        return prices.getOrDefault(material, 0.0);
    }
}
