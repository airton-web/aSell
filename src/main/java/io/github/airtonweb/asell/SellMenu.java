package io.github.airtonweb.asell;

import io.github.airtonweb.aeconomy.api.Economy;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SellMenu implements Listener {

    private static final int SLOT_AUTO_SELL = 11;
    private static final int SLOT_SHIFT_SELL = 15;
    private static final Component MENU_TITLE = Component.text("Menu de Venda", NamedTextColor.DARK_GRAY);

    private static final NamespacedKey COMPACT_AMOUNT_KEY = new NamespacedKey("acompactar", "amount");
    private static final NamespacedKey COMPACT_MATERIAL_KEY = new NamespacedKey("acompactar", "source_material");
    private static final NamespacedKey AFARM_SEED_KEY = new NamespacedKey("afarm", "seeds");
    private static final NamespacedKey AFARM_TOOL_KEY = new NamespacedKey("afarm", "tool_id");

    private final Prices prices;
    private final Economy economy;

    // shortcut: preferências ficam só em memória e resetam ao reiniciar o servidor
    private final Set<UUID> autoSell = new HashSet<>();
    private final Set<UUID> shiftSell = new HashSet<>();

    public SellMenu(Prices prices, Economy economy) {
        this.prices = prices;
        this.economy = economy;
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(new SellMenuHolder(), 27, MENU_TITLE);
        updateItems(inv, player.getUniqueId());
        player.openInventory(inv);
    }

    public void sellInventory(Player player, boolean silent) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getStorageContents();

        double total = 0;
        int soldItems = 0;

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null) {
                continue;
            }

            SellValue value = evaluateItem(item);
            if (value == null) {
                continue;
            }

            total += value.totalPrice();
            soldItems += value.units();
            inventory.setItem(slot, null);
        }

        if (soldItems == 0) {
            if (!silent) {
                player.sendMessage("§cVocê não tem itens para vender.");
            }
            return;
        }

        economy.addBalance(player.getUniqueId(), "coins", total);
        player.sendMessage("§7Você vendeu §a" + soldItems + " itens §7por §a" + total + " coins§7.");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SellMenuHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // Ignora cliques fora do menu (inventário do jogador)
        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }

        UUID uuid = player.getUniqueId();
        if (event.getRawSlot() == SLOT_AUTO_SELL) {
            boolean enabled = toggle(autoSell, uuid);
            player.sendMessage(enabled
                    ? "§aVender automático ativado."
                    : "§cVender automático desativado.");
            updateItems(event.getInventory(), uuid);
        } else if (event.getRawSlot() == SLOT_SHIFT_SELL) {
            boolean enabled = toggle(shiftSell, uuid);
            player.sendMessage(enabled
                    ? "§aVender com shift ativado."
                    : "§cVender com shift desativado.");
            updateItems(event.getInventory(), uuid);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!autoSell.contains(player.getUniqueId()) || !player.hasPermission("asell.vender")) {
            return;
        }

        ItemStack stack = event.getItem().getItemStack();
        SellValue value = evaluateItem(stack);
        if (value == null) {
            return;
        }

        event.setCancelled(true);
        event.getItem().remove();
        economy.addBalance(player.getUniqueId(), "coins", value.totalPrice());
        player.sendActionBar(Component.text("+$" + value.totalPrice() + " (" + value.units() + "x)", NamedTextColor.GREEN));
    }

    private SellValue evaluateItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;

        if (item.hasItemMeta()) {
            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            // Nunca vende sementes customizadas nem ferramentas do aFarm
            if (pdc.has(AFARM_SEED_KEY, PersistentDataType.STRING) || pdc.has(AFARM_TOOL_KEY, PersistentDataType.STRING)) {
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

    private record SellValue(int units, double totalPrice) {}

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }

        Player player = event.getPlayer();
        if (!shiftSell.contains(player.getUniqueId()) || !player.hasPermission("asell.vender")) {
            return;
        }

        sellInventory(player, true);
    }

    private boolean toggle(Set<UUID> set, UUID uuid) {
        if (set.remove(uuid)) {
            return false;
        }
        set.add(uuid);
        return true;
    }

    private void updateItems(Inventory inv, UUID uuid) {
        inv.setItem(SLOT_AUTO_SELL, createToggleItem(
                "Vender Automático",
                "Vende itens automaticamente ao pegar do chão.",
                autoSell.contains(uuid)
        ));
        inv.setItem(SLOT_SHIFT_SELL, createToggleItem(
                "Vender com Shift",
                "Vende todos os itens do inventário ao agachar.",
                shiftSell.contains(uuid)
        ));
    }

    private ItemStack createToggleItem(String name, String description, boolean enabled) {
        ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, enabled ? NamedTextColor.GREEN : NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text(description, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Status: ", NamedTextColor.GRAY)
                        .append(Component.text(enabled ? "Ativado" : "Desativado",
                                enabled ? NamedTextColor.GREEN : NamedTextColor.RED))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Clique para alternar.", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        item.setItemMeta(meta);
        return item;
    }

    private static final class SellMenuHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
