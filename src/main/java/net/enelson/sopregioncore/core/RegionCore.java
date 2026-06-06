package net.enelson.sopregioncore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class RegionCore {

    private final String id;
    private final String typeId;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;
    private final String placerUuid;
    private String ownerUuid;
    private CoreState state;
    private double currentRadius;
    private double bufferedFuelSeconds;
    private long lastTickMillis;
    private long lastPersistMillis;
    private final List<String> members;
    private final ItemStack[] fuelInventory;

    public RegionCore(String id,
                      String typeId,
                      String worldName,
                      int x,
                      int y,
                      int z,
                      String placerUuid,
                      String ownerUuid,
                      CoreState state,
                      double currentRadius,
                      double bufferedFuelSeconds,
                      long lastTickMillis,
                      long lastPersistMillis,
                      List<String> members,
                      ItemStack[] fuelInventory) {
        this.id = id;
        this.typeId = typeId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.placerUuid = placerUuid;
        this.ownerUuid = ownerUuid;
        this.state = state;
        this.currentRadius = currentRadius;
        this.bufferedFuelSeconds = bufferedFuelSeconds;
        this.lastTickMillis = lastTickMillis;
        this.lastPersistMillis = lastPersistMillis;
        this.members = members == null ? new ArrayList<String>() : new ArrayList<String>(members);
        this.fuelInventory = fuelInventory == null ? new ItemStack[7] : cloneContents(fuelInventory);
    }

    private ItemStack[] cloneContents(ItemStack[] source) {
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i] == null ? null : source[i].clone();
        }
        return copy;
    }

    public String getId() {
        return id;
    }

    public String getRegionId() {
        return "src_" + id;
    }

    public String getTypeId() {
        return typeId;
    }

    public String getWorldName() {
        return worldName;
    }

    public int getBlockX() {
        return x;
    }

    public int getBlockY() {
        return y;
    }

    public int getBlockZ() {
        return z;
    }

    public Location getLocation() {
        World world = Bukkit.getWorld(worldName);
        return world == null ? null : new Location(world, x, y, z);
    }

    public String getPlacerUuid() {
        return placerUuid;
    }

    public String getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(String ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public CoreState getState() {
        return state;
    }

    public void setState(CoreState state) {
        this.state = state;
    }

    public double getCurrentRadius() {
        return currentRadius;
    }

    public void setCurrentRadius(double currentRadius) {
        this.currentRadius = Math.max(0.0D, currentRadius);
    }

    public double getBufferedFuelSeconds() {
        return bufferedFuelSeconds;
    }

    public void setBufferedFuelSeconds(double bufferedFuelSeconds) {
        this.bufferedFuelSeconds = Math.max(0.0D, bufferedFuelSeconds);
    }

    public long getLastTickMillis() {
        return lastTickMillis;
    }

    public void setLastTickMillis(long lastTickMillis) {
        this.lastTickMillis = lastTickMillis;
    }

    public long getLastPersistMillis() {
        return lastPersistMillis;
    }

    public void setLastPersistMillis(long lastPersistMillis) {
        this.lastPersistMillis = lastPersistMillis;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public boolean addMember(UUID uuid) {
        String raw = uuid.toString().toLowerCase();
        if (members.contains(raw)) {
            return false;
        }
        members.add(raw);
        return true;
    }

    public boolean removeMember(UUID uuid) {
        return members.remove(uuid.toString().toLowerCase());
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid.toString().toLowerCase());
    }

    public void clearOwnerAndMembers() {
        this.ownerUuid = null;
        this.members.clear();
    }

    public ItemStack[] getFuelInventory() {
        return cloneContents(fuelInventory);
    }

    public void setFuelInventory(ItemStack[] contents) {
        for (int i = 0; i < fuelInventory.length; i++) {
            fuelInventory[i] = contents != null && i < contents.length && contents[i] != null ? contents[i].clone() : null;
        }
    }

    public ItemStack[] getMutableFuelInventory() {
        return fuelInventory;
    }
}
