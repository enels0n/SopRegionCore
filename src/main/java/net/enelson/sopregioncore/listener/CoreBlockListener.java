package net.enelson.sopregioncore.listener;

import net.enelson.sopregioncore.SopRegionCorePlugin;
import net.enelson.sopregioncore.core.CoreProtectionRules;
import net.enelson.sopregioncore.core.CoreType;
import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class CoreBlockListener implements Listener {

    private final SopRegionCorePlugin plugin;

    public CoreBlockListener(SopRegionCorePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onPlace(BlockPlaceEvent event) {
        String typeId = plugin.getCoreManager().resolveCoreTypeFromItem(event.getItemInHand());
        if (typeId == null) {
            return;
        }
        if (!plugin.getCoreManager().placeCore(event.getPlayer(), event.getBlockPlaced().getLocation(), typeId)) {
            event.setCancelled(true);
            plugin.send(event.getPlayer(), "core-busy");
            return;
        }
        plugin.send(event.getPlayer(), "core-created");
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null) {
            return;
        }
        RegionCore core = plugin.getCoreManager().findByLocation(event.getClickedBlock().getLocation());
        if (core == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!plugin.getCoreManager().canAccessCore(player, core)) {
            plugin.send(player, "no-access");
            return;
        }
        Inventory inventory = plugin.getCoreManager().buildInventory(core);
        player.openInventory(inventory);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onBreak(BlockBreakEvent event) {
        RegionCore core = plugin.getCoreManager().findByLocation(event.getBlock().getLocation());
        if (core == null) {
            return;
        }
        event.setDropItems(false);
        event.setExpToDrop(0);
        if (!plugin.getCoreManager().breakCore(event.getPlayer(), core)) {
            event.setCancelled(true);
            plugin.send(event.getPlayer(), "no-access");
            return;
        }
        String typeId = core.getTypeId();
        ItemStack drop = plugin.getCoreManager().createCoreItem(typeId, 1);
        if (drop != null) {
            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation().add(0.5D, 0.5D, 0.5D), drop);
        }
        plugin.send(event.getPlayer(), "core-removed");
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> isExplosionProtected(block, true, false, false));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityExplode(EntityExplodeEvent event) {
        boolean isTnt = event.getEntity() instanceof TNTPrimed || event.getEntity() instanceof ExplosiveMinecart;
        boolean isCreeper = event.getEntity() instanceof Creeper;
        event.blockList().removeIf(block -> isExplosionProtected(block, true, isTnt, isCreeper));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block block : event.getBlocks()) {
            if (isPistonProtected(block)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block block : event.getBlocks()) {
            if (isPistonProtected(block)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBurn(BlockBurnEvent event) {
        if (isBurnProtected(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onIgnite(BlockIgniteEvent event) {
        if (isBurnProtected(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    private boolean isExplosionProtected(Block block, boolean genericExplosion, boolean tnt, boolean creeper) {
        RegionCore core = plugin.getCoreManager().findByLocation(block.getLocation());
        if (core == null) {
            return false;
        }
        CoreType type = plugin.getCoreManager().getCoreType(core);
        if (type == null) {
            return false;
        }
        CoreProtectionRules rules = type.getProtectionRules();
        if (creeper && rules.isCreeper()) {
            return true;
        }
        if (tnt && rules.isTnt()) {
            return true;
        }
        return genericExplosion && rules.isExplosions();
    }

    private boolean isPistonProtected(Block block) {
        RegionCore core = plugin.getCoreManager().findByLocation(block.getLocation());
        if (core == null) {
            return false;
        }
        CoreType type = plugin.getCoreManager().getCoreType(core);
        return type != null && type.getProtectionRules().isPistons();
    }

    private boolean isBurnProtected(Block block) {
        RegionCore core = plugin.getCoreManager().findByLocation(block.getLocation());
        if (core == null) {
            return false;
        }
        CoreType type = plugin.getCoreManager().getCoreType(core);
        return type != null && type.getProtectionRules().isBurn();
    }
}
