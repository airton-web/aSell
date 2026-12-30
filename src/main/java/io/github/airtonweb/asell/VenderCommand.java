package io.github.airtonweb.asell;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class VenderCommand implements CommandExecutor, TabCompleter {

    private final SellMenu sellMenu;

    public VenderCommand(SellMenu sellMenu) {
        this.sellMenu = sellMenu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cApenas jogadores podem executar este comando.");
            return true;
        }

        if (!player.hasPermission("asell.vender")) {
            player.sendMessage("§cVocê não tem permissão para usar este comando.");
            return true;
        }

        if (args.length == 0) {
            sellMenu.sellInventory(player, false);
        } else if (args.length == 1 && args[0].equalsIgnoreCase("menu")) {
            sellMenu.open(player);
        } else {
            player.sendMessage("§cUse: /vender ou /vender menu");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1 && "menu".startsWith(args[0].toLowerCase())) {
            return List.of("menu");
        }
        return List.of();
    }
}
