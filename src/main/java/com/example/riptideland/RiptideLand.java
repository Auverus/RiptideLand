package com.example.riptideland;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class RiptideLand extends JavaPlugin implements Listener {
    
    // Track players on riptide cooldown with proper timing
    private final Set<UUID> riptideCooldown = new HashSet<>();
    // Track cleanup tasks for cooldowns
    private final Map<UUID, BukkitTask> cooldownTasks = new HashMap<>();
    // Track players who just used riptide to block immediate pearl throwing
    private final Set<UUID> justUsedRiptide = new HashSet<>();
    
    @Override
    public void onEnable() {
        // Register event listener
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("RiptideLand plugin enabled! Riptide tridents now work on land.");
    }
    
    @Override
    public void onDisable() {
        riptideCooldown.clear();
        justUsedRiptide.clear();
        // Cancel all pending cooldown tasks
        for (BukkitTask task : cooldownTasks.values()) {
            task.cancel();
        }
        cooldownTasks.clear();
        getLogger().info("RiptideLand plugin disabled!");
    }
    
    // Main interaction handler - ensures trident always has priority over pearl
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Only handle main hand right-clicks
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        
        Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();
        ItemStack mainHand = event.getItem();
        
        // Check if main hand has riptide trident
        if (mainHand != null && mainHand.getType() == Material.TRIDENT) {
            int riptideLevel = mainHand.getEnchantmentLevel(Enchantment.RIPTIDE);
            if (riptideLevel > 0) {
                
                // Don't interfere if in water/rain (let vanilla handle)
                if (isPlayerInWater(player) || isInRain(player)) {
                    return;
                }
                
                // If on cooldown, allow other items to work
                if (riptideCooldown.contains(playerUUID)) {
                    return;
                }
                
                // TRIDENT HAS PRIORITY - cancel event and simulate riptide
                event.setCancelled(true);
                
                // Simulate riptide
                simulateRiptide(player, riptideLevel);
                
                // Add to tracking sets
                riptideCooldown.add(playerUUID);
                justUsedRiptide.add(playerUUID);
                
                // Remove from justUsedRiptide after a short delay
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    justUsedRiptide.remove(playerUUID);
                }, 1L); // 0.15 second (3 ticks)
                // 1L = 1 tick = 0.05 seconds
                
                // Cancel any existing cooldown task
                BukkitTask existingTask = cooldownTasks.remove(playerUUID);
                if (existingTask != null) {
                    existingTask.cancel();
                }
                
                // Set cooldown
                int cooldownTicks = 60 + (riptideLevel * 10);
                BukkitTask cooldownTask = Bukkit.getScheduler().runTaskLater(this, () -> {
                    riptideCooldown.remove(playerUUID);
                    cooldownTasks.remove(playerUUID);
                }, cooldownTicks);
                
                cooldownTasks.put(playerUUID, cooldownTask);
                return;
            }
        }
        
        // If we get here, it's not a riptide trident interaction
        // Check if player just used riptide and is trying to throw pearl
        if (justUsedRiptide.contains(playerUUID)) {
            // Block pearl throwing for a brief moment after riptide
            ItemStack offHand = player.getInventory().getItemInOffHand();
            if (offHand.getType() == Material.ENDER_PEARL) {
                event.setCancelled(true);
            }
        }
    }
    
    /**
     * Simulate riptide movement directly - works in any biome!
     * IMPORTANT: This should never be called when player is in water!
     */
    private void simulateRiptide(Player player, int riptideLevel) {
        // Safety check - never simulate if player is in water or rain
        if (isPlayerInWater(player) || isInRain(player)) {
            return; // Let vanilla riptide handle it
        }
        
        // Only apply riptide velocity if player is on ground
        if (!player.isOnGround()) {
            return; // Don't apply velocity if player is in air
        }
        
        // Calculate velocity based on riptide level (matches vanilla more closely)
        // Vanilla riptide velocities: I=3.0, II=3.5, III=4.0
        double velocity;
        switch (riptideLevel) {
            case 1:
                velocity = 3.0;
                break;
            case 2:
                velocity = 3.5;
                break;
            case 3:
                velocity = 4.0;
                break;
            default:
                velocity = 3.0 + (riptideLevel * 0.5); // Fallback for higher levels
                break;
        }
        
        // Get player's look direction
        Vector direction = player.getLocation().getDirection();
        direction.normalize();
        direction.multiply(velocity);
        
        // Apply the velocity
        player.setVelocity(direction);
        
        // Play riptide sound effect (different sounds for different levels)
        Sound riptideSound;
        switch (riptideLevel) {
            case 1:
                riptideSound = Sound.ITEM_TRIDENT_RIPTIDE_1;
                break;
            case 2:
                riptideSound = Sound.ITEM_TRIDENT_RIPTIDE_2;
                break;
            case 3:
                riptideSound = Sound.ITEM_TRIDENT_RIPTIDE_3;
                break;
            default:
                riptideSound = Sound.ITEM_TRIDENT_RIPTIDE_3;
                break;
        }
        player.getWorld().playSound(player.getLocation(), riptideSound, 1.0f, 1.0f);
        
        // Damage the trident (like vanilla riptide)
        ItemStack trident = player.getInventory().getItemInMainHand();
        if (trident.getType() == Material.TRIDENT) {
            // Apply 1 damage to the trident
            short currentDurability = trident.getDurability();
            trident.setDurability((short) (currentDurability + 1));
            
            // Check if trident should break
            if (trident.getDurability() >= trident.getType().getMaxDurability()) {
                player.getInventory().setItemInMainHand(null);
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
            }
        }
    }
    
    /**
     * Comprehensive water detection - checks all water conditions
     */
    private boolean isPlayerInWater(Player player) {
        // Check if player is in water (any water - swimming, submerged, etc.)
        if (player.isInWater()) return true;
        
        // Check if player is swimming
        if (player.isSwimming()) return true;
        
        // Check the block at player's feet and eye level for water
        Material feetBlock = player.getLocation().getBlock().getType();
        Material eyeBlock = player.getEyeLocation().getBlock().getType();
        
        return feetBlock == Material.WATER || eyeBlock == Material.WATER;
    }
    
    /**
     * Check if player is standing in natural rain
     */
    private boolean isInRain(Player player) {
        return player.getWorld().hasStorm() && 
               player.getWorld().getHighestBlockYAt(player.getLocation()) <= player.getLocation().getBlockY();
    }
    
    // Block enderpearl launching when player has riptide trident ready or just used it
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        // Only care about enderpearls
        if (!(event.getEntity() instanceof EnderPearl)) return;
        if (!(event.getEntity().getShooter() instanceof Player)) return;
        
        Player player = (Player) event.getEntity().getShooter();
        if (player == null) return;
        
        UUID playerUUID = player.getUniqueId();
        
        // Block if player just used riptide
        if (justUsedRiptide.contains(playerUUID)) {
            event.setCancelled(true);
            return;
        }
        
        // Block if player has riptide trident in main hand and it's ready to use
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (mainHand.getType() == Material.TRIDENT && 
            mainHand.getEnchantmentLevel(Enchantment.RIPTIDE) > 0 && 
            !riptideCooldown.contains(playerUUID) &&
            !isPlayerInWater(player) && !isInRain(player)) {
            // Trident should take priority - block the pearl
            event.setCancelled(true);
        }
    }
}
