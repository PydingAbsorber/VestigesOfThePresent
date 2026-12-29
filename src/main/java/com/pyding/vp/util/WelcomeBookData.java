package com.pyding.vp.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;

/**
 * Per-world state of the Welcome Book. It must not live in the config: a config shipped with a modpack
 * would carry "already given" into every new world.
 */
public class WelcomeBookData extends SavedData {
    private static final String NAME = "vp_welcome_book";
    // Fabric API skips the data fixer when the type is null.
    private static final Factory<WelcomeBookData> FACTORY = new Factory<>(WelcomeBookData::new, WelcomeBookData::load, null);

    private boolean given;
    private boolean used;

    private static WelcomeBookData load(CompoundTag tag, HolderLookup.Provider provider) {
        WelcomeBookData data = new WelcomeBookData();
        data.given = tag.getBoolean("given");
        data.used = tag.getBoolean("used");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("given", given);
        tag.putBoolean("used", used);
        return tag;
    }

    public static WelcomeBookData get(MinecraftServer server) {
        DimensionDataStorage storage = server.overworld().getDataStorage();
        WelcomeBookData data = storage.get(FACTORY, NAME);
        if (data == null) {
            data = new WelcomeBookData();
            // Worlds played before this data existed keep the state from the config, new worlds ignore it.
            if (hasSavedPlayers(server)) {
                data.given = ServerConfig.firstPlayer.get();
                data.used = ServerConfig.usedBook.get();
            }
            data.setDirty();
            storage.set(NAME, data);
        }
        return data;
    }

    private static boolean hasSavedPlayers(MinecraftServer server) {
        File[] files = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile()
                .listFiles((dir, name) -> name.endsWith(".dat"));
        return files != null && files.length > 0;
    }

    /** Returns true only for the first call in this world. */
    public boolean markGiven() {
        if (given) return false;
        given = true;
        setDirty();
        return true;
    }

    public void markUsed() {
        used = true;
        setDirty();
    }

    public static boolean canUse(ServerPlayer player) {
        return !get(player.server).used || player.isCreative() || player.hasPermissions(2);
    }
}
