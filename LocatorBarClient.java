package com.locatorbar.client;

import java.util.List;

import com.locatorbar.LocatorBarMod;
import com.locatorbar.PlayersPayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class LocatorBarClient implements ClientModInitializer {
	/** Ultima lista recibida del servidor. */
	public static volatile List<PlayersPayload.Entry> players = List.of();

	// Las teclas aparecen tambien en Opciones > Controles, en la categoria "Locator Bar".
	public static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(LocatorBarMod.id("main"));

	public static KeyMapping toggleKey;
	public static KeyMapping settingsKey;

	@Override
	public void onInitializeClient() {
		LocatorConfig.load();

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"locatorbar.key.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"locatorbar.key.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY));

		ClientPlayNetworking.registerGlobalReceiver(PlayersPayload.TYPE,
				(payload, context) -> players = List.copyOf(payload.players()));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				LocatorBarMod.id("locator_bar"), LocatorHud::extract);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				LocatorConfig.get().enabled = !LocatorConfig.get().enabled;
				LocatorConfig.save();
			}
			while (settingsKey.consumeClick()) {
				Minecraft.getInstance().gui.setScreen(new LocatorSettingsScreen(null));
			}
			if (client.player == null) players = List.of();
		});
	}
}
