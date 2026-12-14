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
        
        getCommand("tier").setExecutor(this);
        getCommand("tier").setTabCompleter(this);
        
        getLogger().info("NSB-Tiers successfully enabled for Leaf 26.3!");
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
        return
