package com.locatorbar;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Paquete servidor -> cliente con la posicion (X, Z) de los demas jugadores.
 * Es lo que permite ver jugadores a 50.000 bloques: el cliente de Minecraft
 * solo conoce las entidades dentro de su distancia de render, asi que el
 * servidor tiene que enviar las coordenadas.
 */
public record PlayersPayload(List<Entry> players) implements CustomPacketPayload {

	public record Entry(UUID uuid, String name, double x, double z) {}

	public static final CustomPacketPayload.Type<PlayersPayload> TYPE =
			new CustomPacketPayload.Type<>(LocatorBarMod.id("players"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PlayersPayload> CODEC =
			StreamCodec.ofMember(PlayersPayload::write, PlayersPayload::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(players.size());
		for (Entry e : players) {
			buf.writeUUID(e.uuid());
			buf.writeUtf(e.name(), 64);
			buf.writeDouble(e.x());
			buf.writeDouble(e.z());
		}
	}

	private static PlayersPayload read(RegistryFriendlyByteBuf buf) {
		int n = Math.min(buf.readVarInt(), 4096);
		List<Entry> list = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			list.add(new Entry(buf.readUUID(), buf.readUtf(64), buf.readDouble(), buf.readDouble()));
		}
		return new PlayersPayload(list);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
