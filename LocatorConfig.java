package com.locatorbar.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Ajustes del cliente: config/locatorbar-client.json */
public class LocatorConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static LocatorConfig instance = new LocatorConfig();

	public boolean enabled = true;
	public int maxDistance = 50000;   // 500..50000
	public boolean showBehind = true; // jugadores fuera del angulo, pegados al borde
	public int fov = 180;             // angulo cubierto por la barra (90..360)
	public int barWidth = 220;        // 100..400
	public int barY = 6;              // 0..120
	public int barOpacity = 60;       // 0..100
	public int faceSize = 10;         // 8..16
	public boolean showFaces = true;
	public boolean showNames = true;
	public boolean showDistance = true;

	public static LocatorConfig get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("locatorbar-client.json");
	}

	public static void load() {
		try {
			if (Files.exists(file())) {
				LocatorConfig loaded = GSON.fromJson(Files.readString(file()), LocatorConfig.class);
				if (loaded != null) instance = loaded;
			}
		} catch (IOException | RuntimeException e) {
			System.err.println("[LocatorBar] Config ilegible, usando valores por defecto: " + e);
		}
		save();
	}

	public static void save() {
		LocatorConfig c = instance;
		c.maxDistance = Math.max(500, Math.min(c.maxDistance, 50000));
		c.fov = Math.max(90, Math.min(c.fov, 360));
		c.barWidth = Math.max(100, Math.min(c.barWidth, 400));
		c.barY = Math.max(0, Math.min(c.barY, 120));
		c.barOpacity = Math.max(0, Math.min(c.barOpacity, 100));
		c.faceSize = Math.max(8, Math.min(c.faceSize, 16));
		try {
			Files.writeString(file(), GSON.toJson(c));
		} catch (IOException e) {
			System.err.println("[LocatorBar] No se pudo guardar la config: " + e);
		}
	}
}
