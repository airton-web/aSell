package io.github.airtonweb.asell;

import io.github.airtonweb.aeconomy.api.Economy;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class aSell extends JavaPlugin {

    private SellMenu sellMenu;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        RegisteredServiceProvider<Economy> registration =
                getServer().getServicesManager().getRegistration(Economy.class);

        if (registration == null) {
            getLogger().severe("aEconomy não encontrado! Desativando o aSell.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        Economy economy = registration.getProvider();
        Messages messages = new Messages(this);
        Prices prices = new Prices(getLogger());
        prices.reload(getConfig());

        sellMenu = new SellMenu(this, prices, economy, messages);
        getServer().getPluginManager().registerEvents(sellMenu, this);

        PluginCommand venderCmd = getCommand("vender");
        if (venderCmd != null) {
            VenderCommand executor = new VenderCommand(sellMenu, messages);
            venderCmd.setExecutor(executor);
            venderCmd.setTabCompleter(executor);
        }

        PluginCommand adminCmd = getCommand("asell");
        if (adminCmd != null) {
            adminCmd.setExecutor((sender, cmd, label, args) -> {
                if (!sender.hasPermission("asell.admin")) {
                    messages.send(sender, "commands.no-permission");
                    return true;
                }
                if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                    reloadConfig();
                    messages.reload();
                    prices.reload(getConfig());
                    sellMenu.reload();
                    messages.send(sender, "commands.reloaded");
                    return true;
                }
                messages.send(sender, "commands.usage-admin");
                return true;
            });
            adminCmd.setTabCompleter((sender, cmd, alias, args) ->
                    args.length == 1 && "reload".startsWith(args[0].toLowerCase()) ? List.of("reload") : List.of());
        }

        Bukkit.getConsoleSender().sendMessage("§2[aSell] §aPlugin ativado com sucesso!");
        Bukkit.getConsoleSender().sendMessage("§2[aSell] §aVersão do Plugin: " + getPluginMeta().getVersion());
        Bukkit.getConsoleSender().sendMessage("§2[aSell] §aVersão Minecraft: " + Bukkit.getMinecraftVersion());
    }

    @Override
    public void onDisable() {
        if (sellMenu != null) {
            sellMenu.stop();
        }
        Bukkit.getConsoleSender().sendMessage("§4[aSell] §cPlugin desligado!");
    }
}
