package com.locatorbar.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Boton de ajustes en Mod Menu (el logo sale de "icon" en fabric.mod.json). */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return LocatorSettingsScreen::new;
	}
}
