package net.anad.indestructible;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;

public class IndestructibleConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("indestructible.json");

    public static IndestructibleConfig INSTANCE = new IndestructibleConfig();

    // จำนวน heart ที่เพิ่มต่อ 1 level (1.0 = 1 heart = 2 HP)
    public double heartsPerLevel = 1.0;

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader r = Files.newBufferedReader(CONFIG_PATH)) {
                IndestructibleConfig loaded = GSON.fromJson(r, IndestructibleConfig.class);
                if (loaded != null) INSTANCE = loaded;
            } catch (IOException e) { e.printStackTrace(); }
        } else {
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer w = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
}