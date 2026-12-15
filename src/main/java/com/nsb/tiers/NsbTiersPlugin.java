package com.nsb.tiers;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NsbTiersPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private final List<String> validModes = Arrays.asList("crystal", "sword");
    private final List<String> validTiers = Arrays.asList(
            "LT5", "LT4", "LT3", "LT2", "LT1",
            "HT5", "HT4", "HT3", "HT2", "HT1"
    );

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("tier") != null) {
            getCommand("tier").setExecutor(this);
            getCommand("tier").setTabCompleter(this);
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new TierPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI hooked successfully.");
        }

        getLogger().info("nsb-tiers enabled successfully.");
    }

    private NamespacedKey key(String suffix) {
        return new NamespacedKey(this, suffix);
    }

    public String getPlayerTier(Player player, String mode) {
        return player.getPersistentDataContainer().getOrDefault(
                key("tier_" + mode.toLowerCase()), PersistentDataType.STRING, "LT5"
        );
    }

    public int getStat(Player player, String mode, String statType) {
        return player.getPersistentDataContainer().getOrDefault(
                key(statType + "_" + mode.toLowerCase()), PersistentDataType.INTEGER, 0
        );
    }

    public void setStat(Player player, String mode, String statType, int value) {
        player.getPersistentDataContainer().set(
                key(statType + "_" + mode.toLowerCase()), PersistentDataType.INTEGER, Math.max(0, value)
        );
    }

    public String getTierFullName(String tier) {
        return getConfig().getString("tiers." + tier.toUpperCase() + ".full-name", tier);
    }

    public String getTierTag(String tier) {
        String raw = getConfig().getString("tiers." + tier.toUpperCase() + ".tag", "&7[" + tier + "]");
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    public int getTierOrder(String tier) {
        return getConfig().getInt("tiers." + tier.toUpperCase() + ".order", 1);
    }

    public String getModeDisplay(String mode) {
        String raw = getConfig().getString("gamemodes." + mode.toLowerCase() + ".display", mode);
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    public void promotePlayer(Player target, String mode, String newTier, boolean announce) {
        String cleanMode = mode.toLowerCase();
        String cleanTier = newTier.toUpperCase();
        String oldTier = getPlayerTier(target, cleanMode);

        PersistentDataContainer pdc = target.getPersistentDataContainer();
        pdc.set(key("tier_" + cleanMode), PersistentDataType.STRING, cleanTier);
        setStat(target, cleanMode, "kills", 0);
        setStat(target, cleanMode, "deaths", 0);

        if (announce) {
            String oldFull = getTierFullName(oldTier);
            String newFull = getTierFullName(cleanTier);
            String modeName = ChatColor.stripColor(getModeDisplay(cleanMode));

            target.sendTitle(
                    ChatColor.GOLD + "" + ChatColor.BOLD + "RANK UP",
                    ChatColor.GRAY + oldFull + ChatColor.DARK_GRAY + " >> " + ChatColor.YELLOW + newFull,
                    10, 60, 15
            );
            target.playSound(target.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

            String broadcastMsg = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "NSB TIERS " +
                    ChatColor.DARK_GRAY + "• " + ChatColor.GOLD + "★ " +
                    ChatColor.WHITE + target.getName() + ChatColor.GRAY + " ranked up to " +
                    ChatColor.LIGHT_PURPLE + newFull + ChatColor.GRAY + " in " +
                    ChatColor.AQUA + modeName;
            Bukkit.broadcastMessage(broadcastMsg);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;

        Material weapon = killer.getInventory().getItemInMainHand().getType();
        String mode = (weapon == Material.END_CRYSTAL || weapon == Material.OBSIDIAN || weapon == Material.RESPAWN_ANCHOR)
                ? "crystal" : "sword";

        int newKills = getStat(killer, mode, "kills") + 1;
        setStat(killer, mode, "kills", newKills);

        int reqKills = getConfig().getInt("gamemodes." + mode + ".kills-required", 25);
        if (newKills >= reqKills) {
            String currentTier = getPlayerTier(killer, mode);
            int currentOrder = getTierOrder(currentTier);
            if (currentOrder < validTiers.size()) {
                String nextTier = validTiers.get(currentOrder);
                promotePlayer(killer, mode, nextTier, true);
            }
        }

        int newDeaths = getStat(victim, mode, "deaths") + 1;
        setStat(victim, mode, "deaths", newDeaths);
    }

    public void openMainGui(Player viewer, Player target) {
        String title = ChatColor.DARK_GRAY + "NSB-TIER | " + target.getName();
        Inventory gui = Bukkit.createInventory(null, 27, title);

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(" ");
            filler.setItemMeta(fillerMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setItem(i, filler);
        }

        gui.setItem(12, createModeItem(target, "crystal"));
        gui.setItem(14, createModeItem(target, "sword"));

        viewer.openInventory(gui);
    }

    private ItemStack createModeItem(Player target, String mode) {
        String matName = getConfig().getString("gamemodes." + mode + ".icon", "DIAMOND_SWORD");
        Material mat = Material.matchMaterial(matName);
        if (mat == null) mat = Material.DIAMOND_SWORD;

        String tier = getPlayerTier(target, mode);
        String fullName = getTierFullName(tier);
        String tag = getTierTag(tier);
        int kills = getStat(target, mode, "kills");
        int deaths = getStat(target, mode, "deaths");
        int reqKills = getConfig().getInt("gamemodes." + mode + ".kills-required", 25);
        int maxDeaths = getConfig().getInt("gamemodes." + mode + ".deaths-demote", 15);

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(getModeDisplay(mode) + " " + tag);
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Current Rank: " + ChatColor.WHITE + fullName);
            lore.add("");
            lore.add(ChatColor.GREEN + "Rank up: " + ChatColor.WHITE + kills + "/" + reqKills + " kills");
            lore.add(ChatColor.RED + "Rank down: " + ChatColor.WHITE + deaths + "/" + maxDeaths + " deaths");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getView().getTitle().startsWith(ChatColor.DARK_GRAY + "NSB-TIER | ")) {
            event.setCancelled(true);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player) {
                openMainGui(player, player);
            } else {
                sender.sendMessage("Only players can open the tier GUI.");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("nsb.tiers.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                return true;
            }
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "[nsb-tiers] Configuration reloaded.");
            return true;
        }

        if (args.length >= 4 && (args[1].equalsIgnoreCase("promote") || args[1].equalsIgnoreCase("set"))) {
            if (!sender.hasPermission("nsb.tiers.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                return true;
            }

            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player is not online.");
                return true;
            }

            String mode = args[2].toLowerCase();
            if (!validModes.contains(mode)) {
                sender.sendMessage(ChatColor.RED + "Invalid gamemode! Use: crystal, sword");
                return true;
            }

            String tier = args[3].toUpperCase();
            if (!validTiers.contains(tier)) {
                sender.sendMessage(ChatColor.RED + "Invalid tier! Use: LT5-LT1 or HT5-HT1");
                return true;
            }

            boolean announce = args[1].equalsIgnoreCase("promote");
            promotePlayer(target, mode, tier, announce);
            sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName() + "'s " + mode + " tier to " + getTierTag(tier));
            return true;
        }

        if (args[0].equalsIgnoreCase("promote") || args[0].equalsIgnoreCase("set")) {
            if (args.length < 4) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /tier promote <player> <crystal|sword> <LT5-HT1>");
                return true;
            }
            if (!sender.hasPermission("nsb.tiers.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                return true;
            }

            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player is not online.");
                return true;
            }

            String mode = args[2].toLowerCase();
            if (!validModes.contains(mode)) {
                sender.sendMessage(ChatColor.RED + "Invalid gamemode! Use: crystal, sword");
                return true;
            }

            String tier = args[3].toUpperCase();
            if (!validTiers.contains(tier)) {
                sender.sendMessage(ChatColor.RED + "Invalid tier! Use: LT5-LT1 or HT5-HT1");
                return true;
            }

            boolean announce = args[0].equalsIgnoreCase("promote");
            promotePlayer(target, mode, tier, announce);
            sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName() + "'s " + mode + " tier to " + getTierTag(tier));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target != null && sender instanceof Player viewer) {
            openMainGui(viewer, target);
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /tier [player] | /tier <player> promote <crystal|sword> <LT5-HT1>");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                list.add(p.getName());
            }
            if (sender.hasPermission("nsb.tiers.admin") || sender.isOp()) {
                list.add("promote");
                list.add("set");
                list.add("reload");
            }
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("promote") || args[0].equalsIgnoreCase("set")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    list.add(p.getName());
                }
            } else if (sender.hasPermission("nsb.tiers.admin") || sender.isOp()) {
                list.add("promote");
                list.add("set");
            }
        } else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("promote") || args[0].equalsIgnoreCase("set") ||
                    args[1].equalsIgnoreCase("promote") || args[1].equalsIgnoreCase("set")) {
                list.addAll(validModes);
            }
        } else if (args.length == 4) {
            if (args[0].equalsIgnoreCase("promote") || args[0].equalsIgnoreCase("set") ||
                    args[1].equalsIgnoreCase("promote") || args[1].equalsIgnoreCase("set")) {
                list.addAll(validTiers);
            }
        }
        return list;
    }
}
