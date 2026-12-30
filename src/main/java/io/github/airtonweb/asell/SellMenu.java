package io.github.airtonweb.asell;

import io.github.airtonweb.aeconomy.api.Economy;
import io.github.airtonweb.aeconomy.api.MoneyFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SellMenu implements Listener {

    private static final int SLOT_AUTO_SELL = 11;
    private static final int SLOT_SELL_NOW = 13;
    private static final int SLOT_SHIFT_SELL = 15;

    private static final NamespacedKey COMPACT_AMOUNT_KEY = new NamespacedKey("acompactar", "amount");
    private static final NamespacedKey COMPACT_MATERIAL_KEY = new NamespacedKey("acompactar", "source_material");
    private static final NamespacedKey AFARM_SEED_KEY = new NamespacedKey("afarm", "seeds");
    private static final NamespacedKey AFARM_TOOL_KEY = new NamespacedKey("afarm", "tool_id");
    private static final NamespacedKey AFARM_BOOK_KEY = new NamespacedKey("afarm", "book_enchant");

    private final JavaPlugin plugin;
    private final Prices prices;
    private final Economy economy;
    private final Messages messages;

    // shortcut: preferências ficam só em memória e resetam ao reiniciar o servidor
    private final Set<UUID> autoSell = new HashSet<>();
    private final Set<UUID> shiftSell = new HashSet<>();

    private String currency = "coins";
    private BukkitTask autoTask;

    public SellMenu(JavaPlugin plugin, Prices prices, Economy economy, Messages messages) {
        this.plugin = plugin;
        this.prices = prices;
        this.economy = economy;
        this.messages = messages;
        reload();
    }

    public void reload() {
        stop();
        var config = plugin.getConfig();
        currency = config.getString("options.currency", "coins");
        long interval = Math.max(20L, config.getLong("options.auto-interval-ticks", 40L));

        // Task leve garante que auto-sell também venda itens entregues direto no inventário (ex.: aFarm)
        autoTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (UUID uuid : List.copyOf(autoSell)) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.hasPermission("asell.vender")) {
                    sellInventory(player, true, true);
                }
            }
        }, interval, interval);
    }

    public void stop() {
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(new SellMenuHolder(), 27, messages.get("menu.title"));
        fill(inv);
        updateItems(inv, player);
        player.openInventory(inv);
    }

    public void sellInventory(Player player, boolean silent) {
        sellInventory(player, silent, false);
    }

    private void sellInventory(Player player, boolean silent, boolean actionBarOnly) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getStorageContents();

        double total = 0;
        int soldItems = 0;

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null) continue;

            SellValue value = evaluateItem(item);
            if (value == null) continue;

            total += value.totalPrice();
            soldItems += value.units();
            inventory.setItem(slot, null);
        }

        if (soldItems == 0) {
            if (!silent) {
                messages.send(player, "sell.nothing");
            }
            return;
        }

        double mult = prices.getMultiplier(player);
        double finalTotal = total * mult;
        economy.addBalance(player.getUniqueId(), currency, finalTotal);

        String formatted = MoneyFormat.format(finalTotal);
        if (actionBarOnly) {
            player.sendActionBar(messages.get("sell.actionbar",
                    "total", formatted,
                    "currency", currency,
                    "items", String.valueOf(soldItems)));
        } else {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            if (mult > 1.0) {
                messages.send(player, "sell.sold-bonus",
                        "items", String.valueOf(soldItems),
                        "total", formatted,
                        "currency", currency,
                        "mult", formatMult(mult));
            } else {
                messages.send(player, "sell.sold",
                        "items", String.valueOf(soldItems),
                        "total", formatted,
                        "currency", currency);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SellMenuHolder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getInventory().getSize()) return;

        UUID uuid = player.getUniqueId();
        int slot = event.getRawSlot();

        if (slot == SLOT_AUTO_SELL) {
            boolean enabled = toggle(autoSell, uuid);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, enabled ? 1.2f : 0.8f);
            messages.send(player, enabled ? "sell.auto-on" : "sell.auto-off");
            updateItems(event.getInventory(), player);
        } else if (slot == SLOT_SELL_NOW) {
            player.closeInventory();
            sellInventory(player, false, false);
        } else if (slot == SLOT_SHIFT_SELL) {
            boolean enabled = toggle(shiftSell, uuid);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, enabled ? 1.2f : 0.8f);
            messages.send(player, enabled ? "sell.shift-on" : "sell.shift-off");
            updateItems(event.getInventory(), player);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof SellMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!autoSell.contains(player.getUniqueId()) || !player.hasPermission("asell.vender")) return;

        ItemStack stack = event.getItem().getItemStack();
        SellValue value = evaluateItem(stack);
        if (value == null) return;

        double finalTotal = value.totalPrice() * prices.getMultiplier(player);
        event.setCancelled(true);
        event.getItem().remove();
        economy.addBalance(player.getUniqueId(), currency, finalTotal);
        player.sendActionBar(messages.get("sell.actionbar",
                "total", MoneyFormat.format(finalTotal),
                "currency", currency,
                "items", String.valueOf(value.units())));
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        if (!shiftSell.contains(player.getUniqueId()) || !player.hasPermission("asell.vender")) return;
        sellInventory(player, true, false);
    }

    private SellValue previewInventory(Player player) {
        int units = 0;
        double total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            SellValue val = evaluateItem(item);
            if (val != null) {
                units += val.units();
                total += val.totalPrice();
            }
        }
        return new SellValue(units, total * prices.getMultiplier(player));
    }

    private SellValue evaluateItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;

        if (item.hasItemMeta()) {
            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            // Nunca vende sementes, ferramentas nem livros de encantamento do aFarm
            if (pdc.has(AFARM_SEED_KEY, PersistentDataType.STRING)
                    || pdc.has(AFARM_TOOL_KEY, PersistentDataType.STRING)
                    || pdc.has(AFARM_BOOK_KEY, PersistentDataType.STRING)) {
                return null;
            }

            Integer compactedUnits = pdc.get(COMPACT_AMOUNT_KEY, PersistentDataType.INTEGER);
            if (compactedUnits != null && compactedUnits > 0) {
                String matName = pdc.get(COMPACT_MATERIAL_KEY, PersistentDataType.STRING);
                Material mat = matName != null ? Material.matchMaterial(matName) : item.getType();
                if (mat == null) mat = item.getType();
                double unitPrice = prices.getPrice(mat);
                if (unitPrice <= 0) return null;
                int totalUnits = compactedUnits * item.getAmount();
                return new SellValue(totalUnits, unitPrice * totalUnits);
            }
        }

        double unitPrice = prices.getPrice(item.getType());
        if (unitPrice <= 0) return null;
        int amount = item.getAmount();
        return new SellValue(amount, unitPrice * amount);
    }

    private boolean toggle(Set<UUID> set, UUID uuid) {
        if (set.remove(uuid)) return false;
        set.add(uuid);
        return true;
    }

    private void updateItems(Inventory inv, Player player) {
        UUID uuid = player.getUniqueId();
        boolean autoOn = autoSell.contains(uuid);
        boolean shiftOn = shiftSell.contains(uuid);

        inv.setItem(SLOT_AUTO_SELL, createToggleItem(
                messages.get(autoOn ? "menu.auto-name-on" : "menu.auto-name-off"),
                messages.get("menu.auto-desc"),
                autoOn
        ));

        SellValue preview = previewInventory(player);
        double mult = prices.getMultiplier(player);
        ItemStack nowItem = new ItemStack(Material.EMERALD);
        ItemMeta nowMeta = nowItem.getItemMeta();
        nowMeta.displayName(messages.get("menu.sell-now-name"));
        nowMeta.lore(List.of(
                Component.empty(),
                messages.get("menu.sell-now-items", "items", String.valueOf(preview.units())),
                messages.get("menu.sell-now-value",
                        "total", MoneyFormat.format(preview.totalPrice()),
                        "currency", currency),
                messages.get("menu.sell-now-mult", "mult", formatMult(mult)),
                Component.empty(),
                messages.get("menu.sell-now-click")
        ));
        nowItem.setItemMeta(nowMeta);
        inv.setItem(SLOT_SELL_NOW, nowItem);

        inv.setItem(SLOT_SHIFT_SELL, createToggleItem(
                messages.get(shiftOn ? "menu.shift-name-on" : "menu.shift-name-off"),
                messages.get("menu.shift-desc"),
                shiftOn
        ));
    }

    private ItemStack createToggleItem(Component name, Component desc, boolean enabled) {
        ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(List.of(
                desc,
                Component.empty(),
                messages.get(enabled ? "menu.status-on" : "menu.status-off"),
                messages.get("menu.click-toggle")
        ));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private void fill(Inventory inv) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.text(" "));
        pane.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, pane);
        }
    }

    private String formatMult(double mult) {
        return mult == (long) mult ? String.valueOf((long) mult) : String.valueOf(mult);
    }

    private record SellValue(int units, double totalPrice) {}

    private static final class SellMenuHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
