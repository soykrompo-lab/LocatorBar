package com.locatorbar;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class LocatorBarMod implements ModInitializer {
	public static final String MOD_ID = "locatorbar";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ServerConfig.load();
		PayloadTypeRegistry.clientboundPlay().register(PlayersPayload.TYPE, PlayersPayload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(LocatorBarMod::onServerTick);
	}

	private static void onServerTick(MinecraftServer server) {
		ServerConfig cfg = ServerConfig.get();
		if (server.getTickCount() % cfg.updateIntervalTicks != 0) return;

		List<ServerPlayer> all = server.getPlayerList().getPlayers();
		double max2 = (double) cfg.maxRange * cfg.maxRange;

		for (ServerPlayer viewer : all) {
			// Solo a clientes que tienen el mod
			if (!ServerPlayNetworking.canSend(viewer, PlayersPayload.TYPE)) continue;

			List<PlayersPayload.Entry> list = new ArrayList<>();
			for (ServerPlayer other : all) {
				if (other == viewer) continue;
				if (other.level() != viewer.level()) continue; // misma dimension
				if (cfg.hideSpectators && other.isSpectator()) continue;
				double dx = other.getX() - viewer.getX();
				double dz = other.getZ() - viewer.getZ();
				if (dx * dx + dz * dz > max2) continue;
				list.add(new PlayersPayload.Entry(other.getUUID(), other.getName().getString(), other.getX(), other.getZ()));
			}
			ServerPlayNetworking.send(viewer, new PlayersPayload(list));
		}
	}
}
