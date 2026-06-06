package net.enelson.sopregioncore.wg;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.FlagContext;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.StringFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.util.DomainInputResolver;
import net.enelson.sopregioncore.core.RegionCore;
import net.enelson.sopregioncore.core.CoreType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class WorldGuardCoreService {

    public RegionManager getRegionManager(World world) {
        if (world == null || Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
            return null;
        }
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        return container.get(BukkitAdapter.adapt(world));
    }

    public ProtectedRegion getRegion(World world, String regionId) {
        RegionManager manager = getRegionManager(world);
        return manager == null ? null : manager.getRegion(regionId);
    }

    public void createOrUpdateRegion(RegionCore core, CoreType type) throws Exception {
        if (core.getLocation() == null || core.getLocation().getWorld() == null) {
            return;
        }
        RegionManager manager = getRegionManager(core.getLocation().getWorld());
        if (manager == null) {
            throw new IllegalStateException("WorldGuard region manager is not available.");
        }

        ProtectedCuboidRegion region = new ProtectedCuboidRegion(
                core.getRegionId(),
                minPoint(core.getLocation(), (int) Math.ceil(core.getCurrentRadius())),
                maxPoint(core.getLocation(), (int) Math.ceil(core.getCurrentRadius()))
        );

        if (core.getOwnerUuid() != null) {
            region.getOwners().addPlayer(UUID.fromString(core.getOwnerUuid()));
        }
        for (String member : core.getMembers()) {
            region.getMembers().addPlayer(UUID.fromString(member));
        }
        applyFlags(region, type.getFlags());
        manager.addRegion(region);
        manager.save();
    }

    public void deleteRegion(RegionCore core) {
        if (core.getLocation() == null || core.getLocation().getWorld() == null) {
            return;
        }
        RegionManager manager = getRegionManager(core.getLocation().getWorld());
        if (manager == null) {
            return;
        }
        if (manager.hasRegion(core.getRegionId())) {
            manager.removeRegion(core.getRegionId());
            try {
                manager.save();
            } catch (Exception ignored) {
            }
        }
    }

    public List<String> findIntersectingRegionIds(Location center, int radius) {
        List<String> ids = new ArrayList<String>();
        if (center == null || center.getWorld() == null) {
            return ids;
        }
        RegionManager manager = getRegionManager(center.getWorld());
        if (manager == null) {
            return ids;
        }
        ProtectedCuboidRegion probe = new ProtectedCuboidRegion("__probe__", minPoint(center, radius), maxPoint(center, radius));
        for (ProtectedRegion region : manager.getRegions().values()) {
            if (region.getId().equalsIgnoreCase("__global__")) {
                continue;
            }
            if (intersects(region, probe)) {
                ids.add(region.getId());
            }
        }
        return ids;
    }

    public boolean isPlayerMemberOrOwner(Player player, ProtectedRegion region) {
        if (player == null || region == null) {
            return false;
        }
        com.sk89q.worldguard.LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        return region.isOwner(localPlayer) || region.isMember(localPlayer);
    }

    public void syncMembers(RegionCore core) {
        if (core.getLocation() == null || core.getLocation().getWorld() == null) {
            return;
        }
        ProtectedRegion region = getRegion(core.getLocation().getWorld(), core.getRegionId());
        if (region == null) {
            return;
        }
        region.getMembers().clear();
        for (String member : core.getMembers()) {
            region.getMembers().addPlayer(UUID.fromString(member));
        }
        try {
            getRegionManager(core.getLocation().getWorld()).save();
        } catch (Exception ignored) {
        }
    }

    private void applyFlags(ProtectedRegion region, Map<String, String> flags) {
        if (flags == null) {
            return;
        }
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        for (Map.Entry<String, String> entry : flags.entrySet()) {
            Flag<?> flag = registry.get(entry.getKey().toLowerCase(Locale.ROOT));
            if (flag == null) {
                flag = registry.get(normalizeFlagName(entry.getKey()));
            }
            if (flag == null) {
                continue;
            }
            String value = entry.getValue();
            try {
                if (flag instanceof StateFlag) {
                    region.setFlag((StateFlag) flag, "allow".equalsIgnoreCase(value) ? StateFlag.State.ALLOW : StateFlag.State.DENY);
                } else if (flag instanceof StringFlag) {
                    region.setFlag((StringFlag) flag, value);
                } else {
                    Object parsed = flag.parseInput(FlagContext.create().setInput(value).build());
                    region.setFlag((Flag<Object>) flag, parsed);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private String normalizeFlagName(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private BlockVector3 minPoint(Location location, int radius) {
        return BlockVector3.at(location.getBlockX() - radius, 0, location.getBlockZ() - radius);
    }

    private BlockVector3 maxPoint(Location location, int radius) {
        return BlockVector3.at(location.getBlockX() + radius, 255, location.getBlockZ() + radius);
    }

    private boolean intersects(ProtectedRegion first, ProtectedRegion second) {
        BlockVector3 firstMin = first.getMinimumPoint();
        BlockVector3 firstMax = first.getMaximumPoint();
        BlockVector3 secondMin = second.getMinimumPoint();
        BlockVector3 secondMax = second.getMaximumPoint();
        return firstMin.getBlockX() <= secondMax.getBlockX()
                && firstMax.getBlockX() >= secondMin.getBlockX()
                && firstMin.getBlockY() <= secondMax.getBlockY()
                && firstMax.getBlockY() >= secondMin.getBlockY()
                && firstMin.getBlockZ() <= secondMax.getBlockZ()
                && firstMax.getBlockZ() >= secondMin.getBlockZ();
    }
}
