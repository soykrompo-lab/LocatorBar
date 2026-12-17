package com.locatorbar.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.locatorbar.PlayersPayload;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerSkin;

/** Dibuja la barra localizadora en la parte superior de la pantalla. */
public final class LocatorHud {
	private LocatorHud() {}

	private record Marker(PlayersPayload.Entry entry, double dist, float rel) {}

	public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocatorConfig c = LocatorConfig.get();
		if (!c.enabled || mc.player == null) return;

		int screenW = mc.getWindow().getGuiScaledWidth();
		int bw = c.barWidth;
		int x0 = (screenW - bw) / 2;
		int y0 = c.barY;
		int barH = 5;
		int cx = screenW / 2;

		// Fondo de la barra y marca central ("hacia donde miras")
		int bgAlpha = (int) (c.barOpacity / 100f * 200f);
		g.fill(x0, y0, x0 + bw, y0 + barH, bgAlpha << 24);
		g.fill(cx - 1, y0, cx + 1, y0 + barH, 0xFF94E4D3);

		double px = mc.player.getX();
		double pz = mc.player.getZ();
		float yaw = mc.player.getYRot();
		float halfFov = c.fov / 2f;

		List<Marker> markers = new ArrayList<>();
		for (PlayersPayload.Entry e : LocatorBarClient.players) {
			if (e.uuid().equals(mc.player.getUUID())) continue;
			double dx = e.x() - px;
			double dz = e.z() - pz;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > c.maxDistance) continue;
			// En Minecraft yaw 0 = sur (+Z). El angulo hacia el objetivo es atan2(-dx, dz).
			float target = (float) (Mth.atan2(-dx, dz) * 57.29577951308232);
			float rel = Mth.wrapDegrees(target - yaw);
			if (!c.showBehind && Math.abs(rel) > halfFov) continue;
			markers.add(new Marker(e, dist, rel));
		}
		// Primero los lejanos, para que los cercanos queden encima
		markers.sort(Comparator.comparingDouble(Marker::dist).reversed());

		Font font = mc.font;
		for (Marker m : markers) {
			float t = Mth.clamp(m.rel() / halfFov, -1f, 1f);
			boolean offscreen = Math.abs(m.rel()) > halfFov;
			int x = cx + Math.round(t * (bw / 2f));
			int size = offscreen ? Math.max(6, c.faceSize - 3) : c.faceSize;
			int top = y0 + barH + 2;

			// Marca sobre la barra
			g.fill(x - 1, y0, x + 1, y0 + barH, offscreen ? 0xFF808080 : 0xFFFFFFFF);

			int textY = top;
			if (c.showFaces) {
				drawFace(g, mc, m.entry(), x - size / 2, top, size);
				textY = top + size + 1;
			}
			if (c.showNames) {
				String name = m.entry().name();
				g.text(font, name, x - font.width(name) / 2, textY, 0xFFFFFFFF, true);
				textY += 9;
			}
			if (c.showDistance) {
				String d = formatDistance(m.dist());
				g.text(font, d, x - font.width(d) / 2, textY, 0xFFA0A0A0, true);
			}
		}
	}

	/**
	 * Cara frontal (8x8 de la textura + capa del sombrero). La skin sale de la lista de
	 * jugadores (tab list), por eso SkinRestorer funciona: el servidor ya envia
	 * a todos los clientes la skin restaurada.
	 */
	private static void drawFace(GuiGraphicsExtractor g, Minecraft mc, PlayersPayload.Entry e, int x, int y, int size) {
		PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(e.uuid());
		PlayerSkin skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(e.uuid());
		ClientAsset.Texture body = skin.body();
		Identifier tex = body.texturePath();
		// cara base: u=8,v=8 (8x8) ; sombrero: u=40,v=8 (8x8) ; textura 64x64
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 8, 8, size, size, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 40, 8, size, size, 8, 8, 64, 64);
	}

	private static String formatDistance(double d) {
		if (d < 1000) return Math.round(d) + "m";
		return String.format(java.util.Locale.ROOT, "%.1fk", d / 1000.0);
	}
}
