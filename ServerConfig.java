package com.locatorbar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Ajustes del servidor: config/locatorbar-server.json */
public class ServerConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ServerConfig instance = new ServerConfig();

	/** Distancia maxima (bloques) a la que el servidor envia jugadores. */
	public int maxRange = 50000;
	/** Cada cuantos ticks se envia la posicion (20 ticks = 1 segundo). */
	public int updateIntervalTicks = 10;
	/** No mostrar a jugadores en modo espectador. */
	public boolean hideSpectators = true;

	public static ServerConfig get() {
		return instance;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("locatorbar-server.json");
		try {
			if (Files.exists(file)) {
				ServerConfig loaded = GSON.fromJson(Files.readString(file), ServerConfig.class);
				if (loaded != null) instance = loaded;
			}
			instance.maxRange = Math.max(100, Math.min(instance.maxRange, 50000));
			instance.updateIntervalTicks = Math.max(1, Math.min(instance.updateIntervalTicks, 200));
			Files.writeString(file, GSON.toJson(instance));
		} catch (IOException | RuntimeException e) {
			System.err.println("[LocatorBar] No se pudo leer/escribir " + file + ": " + e);
		}
	}
}
