package com.example.spawncombatblocker;

import com.combatsystem.CombatSystem;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpawnCombatBlocker extends JavaPlugin implements Listener {
    private CombatSystem combatSystem;
    private String regionId;
    private String message;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        regionId = getConfig().getString("region", "spawn");
        message = ChatColor.translateAlternateColorCodes('&',
                getConfig().getString("message", "&cYou cannot enter Spawn while in combat!"));

        if (getServer().getPluginManager().getPlugin("WorldGuard") == null) {
            getLogger().severe("WorldGuard was not found. Disabling SpawnCombatBlocker.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (getServer().getPluginManager().getPlugin("CombatSystem") == null) {
            getLogger().severe("CombatSystem was not found. Disabling SpawnCombatBlocker.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        combatSystem = (CombatSystem) getServer().getPluginManager().getPlugin("CombatSystem");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Enabled. Blocking combat-tagged players from WorldGuard region: " + regionId);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || sameBlock(event.getFrom(), event.getTo())) return;
        Player player = event.getPlayer();
        if (!isCombatTagged(player)) return;

        boolean wasInside = isInTargetRegion(event.getFrom());
        boolean willBeInside = isInTargetRegion(event.getTo());
        if (!wasInside && willBeInside) {
            event.setTo(event.getFrom());
            player.sendMessage(message);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null) return;
        Player player = event.getPlayer();
        if (!isCombatTagged(player)) return;

        boolean wasInside = isInTargetRegion(event.getFrom());
        boolean willBeInside = isInTargetRegion(event.getTo());
        if (!wasInside && willBeInside) {
            event.setCancelled(true);
            player.sendMessage(message);
        }
    }

    private boolean isCombatTagged(Player player) {
        return combatSystem != null
                && combatSystem.getCombatManager().isInCombat(player.getUniqueId());
    }

    private boolean isInTargetRegion(Location location) {
        if (location.getWorld() == null) return false;
        var query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        var regions = query.getApplicableRegions(BukkitAdapter.adapt(location));
        for (ProtectedRegion region : regions) {
            if (region.getId().equalsIgnoreCase(regionId)) return true;
        }
        return false;
    }

    private boolean sameBlock(Location a, Location b) {
        return a.getWorld() == b.getWorld()
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }
}
