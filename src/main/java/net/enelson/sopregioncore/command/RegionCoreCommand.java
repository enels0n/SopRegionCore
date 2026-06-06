package net.enelson.sopregioncore.command;

import net.enelson.sopregioncore.SopRegionCorePlugin;
import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RegionCoreCommand implements CommandExecutor, TabCompleter {

    private final SopRegionCorePlugin plugin;

    public RegionCoreCommand(SopRegionCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(plugin.color("&e/src give <player> <type> [amount]"));
            sender.sendMessage(plugin.color("&e/src trust <player>"));
            sender.sendMessage(plugin.color("&e/src untrust <player>"));
            sender.sendMessage(plugin.color("&e/src list"));
            sender.sendMessage(plugin.color("&e/src reload"));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("reload".equals(sub)) {
            if (!sender.hasPermission("sopregioncore.admin")) {
                plugin.send(sender, "no-permission");
                return true;
            }
            plugin.reloadPlugin();
            plugin.send(sender, "reloaded");
            return true;
        }

        if ("give".equals(sub)) {
            if (!sender.hasPermission("sopregioncore.admin")) {
                plugin.send(sender, "no-permission");
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(plugin.color("&e/src give <player> <type> [amount]"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(plugin.color("&cPlayer not found."));
                return true;
            }
            int amount = 1;
            if (args.length >= 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(args[3]));
                } catch (NumberFormatException ignored) {
                    amount = 1;
                }
            }
            ItemStack item = plugin.getCoreManager().createCoreItem(args[2], amount);
            if (item == null) {
                sender.sendMessage(plugin.color("&cUnknown core type."));
                return true;
            }
            target.getInventory().addItem(item);
            plugin.send(sender, "item-given", "type", args[2].toLowerCase(Locale.ROOT), "amount", String.valueOf(amount));
            return true;
        }

        if (!(sender instanceof Player)) {
            plugin.send(sender, "player-only");
            return true;
        }

        Player player = (Player) sender;
        RegionCore core = plugin.getCoreManager().findAccessibleNearby(player);
        if (core == null) {
            plugin.send(player, "no-nearby-core");
            return true;
        }

        if ("trust".equals(sub) || "untrust".equals(sub)) {
            if (args.length < 2) {
                sender.sendMessage(plugin.color("&e/src " + sub + " <player>"));
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            boolean changed = "trust".equals(sub)
                    ? plugin.getCoreManager().addMember(player, core, target)
                    : plugin.getCoreManager().removeMember(player, core, target);
            if (!changed) {
                sender.sendMessage(plugin.color("&cNothing changed."));
                return true;
            }
            plugin.send(sender, "trust".equals(sub) ? "member-added" : "member-removed", "player", target.getName() == null ? args[1] : target.getName());
            return true;
        }

        if ("list".equals(sub)) {
            plugin.send(sender, "list-header");
            for (String name : plugin.getCoreManager().getMemberNames(core)) {
                sender.sendMessage(plugin.color("&7- &f" + name));
            }
            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            for (String value : new String[] { "give", "trust", "untrust", "list", "reload" }) {
                if (value.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    completions.add(value);
                }
            }
        } else if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            for (String typeId : plugin.getCoreManager().getCoreTypes().keySet()) {
                if (typeId.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    completions.add(typeId);
                }
            }
        }
        return completions;
    }
}
