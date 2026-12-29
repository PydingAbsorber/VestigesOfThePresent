package com.pyding.vp.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.io.File;

/**
 * Per-world state of the Welcome Book. It must not live in the config: a config shipped with a modpack
 * would carry "already given" into every new world.
 */
public class WelcomeBookData extends SavedData {
    private static final Codec<WelcomeBookData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("given", false).forGetter(data -> data.given),
            Codec.BOOL.optionalFieldOf("used", false).forGetter(data -> data.used)
    ).apply(instance, WelcomeBookData::new));
    private static final SavedDataType<WelcomeBookData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "welcome_book"), WelcomeBookData::new, CODEC);

    private boolean given;
    private boolean used;

    private WelcomeBookData() {
    }

    private WelcomeBookData(boolean given, boolean used) {
        this.given = given;
        this.used = used;
    }

    public static WelcomeBookData get(MinecraftServer server) {
        SavedDataStorage storage = server.overworld().getDataStorage();
        WelcomeBookData data = storage.get(TYPE);
        if (data == null) {
            data = new WelcomeBookData();
            // Worlds played before this data existed keep the state from the config, new worlds ignore it.
            if (hasSavedPlayers(server)) {
                data.given = ServerConfig.firstPlayer.get();
                data.used = ServerConfig.usedBook.get();
            }
            data.setDirty();
            storage.set(TYPE, data);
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
        return !get(player.level().getServer()).used || player.isCreative() || player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }
}
