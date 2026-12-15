package com.nsb.tiers;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class TierPlaceholderExpansion extends PlaceholderExpansion {

    private final NsbTiersPlugin plugin;

    public TierPlaceholderExpansion(NsbTiersPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "nsb";
    }

    @Override
    public @NotNull String getAuthor() {
        return "NSB";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.4";
    }

    @Override
    public boolean persist() {
        return true;
    }

    private String getHighestTier(Player player) {
        String crystalTier = plugin.getPlayerTier(player, "crystal");
        String swordTier = plugin.getPlayerTier(player, "sword");

        int crystalOrder = plugin.getTierOrder(crystalTier);
        int swordOrder = plugin.getTierOrder(swordTier);

        return (crystalOrder >= swordOrder) ? crystalTier : swordTier;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (offlinePlayer == null || !offlinePlayer.isOnline()) {
            return "";
        }

        Player player = offlinePlayer.getPlayer();
        if (player == null) {
            return "";
        }

        if (params.equalsIgnoreCase("player_tag")) {
            return plugin.getTierTag(getHighestTier(player));
        }

        if (params.equalsIgnoreCase("player_name")) {
            return plugin.getTierFullName(getHighestTier(player));
        }

        if (params.equalsIgnoreCase("crystal_tag")) {
            return plugin.getTierTag(plugin.getPlayerTier(player, "crystal"));
        }

        if (params.equalsIgnoreCase("sword_tag")) {
            return plugin.getTierTag(plugin.getPlayerTier(player, "sword"));
        }

        return null;
    }
}
