package com.locatorbar.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Pantalla de ajustes con aspecto parecido a Sodium: panel izquierdo con paginas,
 * lista de opciones a la derecha, valores en color aguamarina y casillas cuadradas.
 * Tambien permite cambiar las teclas del mod (pagina "Controles").
 */
public class LocatorSettingsScreen extends Screen {
	private static final int ACCENT = 0xFF94E4D3;   // aguamarina de Sodium
	private static final int PANEL = 0x70000000;
	private static final int HOVER = 0x25FFFFFF;
	private static final int ROW_H = 20;

	private final Screen parent;
	private final List<Page> pages = new ArrayList<>();
	private int pageIndex = 0;

	private Row dragging = null;
	private KeyRow listening = null;

	// Geometria (se recalcula en init)
	private int sideX, sideW, mainX, mainW, listY;

	public LocatorSettingsScreen(Screen parent) {
		super(Component.translatable("locatorbar.title"));
		this.parent = parent;
	}

	// ---------------------------------------------------------------- modelo

	private record Page(String nameKey, String categoryKey, List<Row> rows) {}

	private abstract static class Row {
		final String labelKey;
		Row(String labelKey) { this.labelKey = labelKey; }
		abstract void draw(GuiGraphicsExtractor g, LocatorSettingsScreen s, int x, int y, int w, boolean hover, int mx);
		boolean click(LocatorSettingsScreen s, int x, int w, double mx, int button) { return false; }
		void drag(int x, int w, double mx) {}
	}

	private static final class ToggleRow extends Row {
		final java.util.function.BooleanSupplier get;
		final java.util.function.Consumer<Boolean> set;
		ToggleRow(String key, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
			super(key); this.get = get; this.set = set;
		}
		@Override void draw(GuiGraphicsExtractor g, LocatorSettingsScreen s, int x, int y, int w, boolean hover, int mx) {
			int bx = x + w - 20, by = y + 2;
			g.outline(bx, by, 16, 16, 0xFFFFFFFF);
			if (get.getAsBoolean()) g.fill(bx + 3, by + 3, bx + 13, by + 13, ACCENT);
		}
		@Override boolean click(LocatorSettingsScreen s, int x, int w, double mx, int button) {
			if (button != 0) return false;
			set.accept(!get.getAsBoolean());
			return true;
		}
	}

	private static final class SliderRow extends Row {
		final int min, max, step;
		final IntSupplier get;
		final IntConsumer set;
		final IntFunction<String> fmt;
		SliderRow(String key, int min, int max, int step, IntSupplier get, IntConsumer set, IntFunction<String> fmt) {
			super(key); this.min = min; this.max = max; this.step = step; this.get = get; this.set = set; this.fmt = fmt;
		}
		int trackX(int x, int w) { return x + w - 190; }
		int trackW() { return 100; }
		@Override void draw(GuiGraphicsExtractor g, LocatorSettingsScreen s, int x, int y, int w, boolean hover, int mx) {
			int tx = trackX(x, w), ty = y + 9;
			g.fill(tx, ty, tx + trackW(), ty + 2, 0xFF606060);
			float f = (get.getAsInt() - min) / (float) (max - min);
			int thumb = tx + Math.round(f * trackW());
			g.fill(tx, ty, thumb, ty + 2, ACCENT);
			g.fill(thumb - 2, y + 4, thumb + 2, y + 16, 0xFFFFFFFF);
			String v = fmt.apply(get.getAsInt());
			g.text(s.font, v, x + w - 6 - s.font.width(v), y + 6, ACCENT, false);
		}
		@Override boolean click(LocatorSettingsScreen s, int x, int w, double mx, int button) {
			if (button != 0) return false;
			if (mx < trackX(x, w) - 6 || mx > trackX(x, w) + trackW() + 6) return false;
			s.dragging = this;
			drag(x, w, mx);
			return true;
		}
		@Override void drag(int x, int w, double mx) {
			float f = (float) ((mx - trackX(x, w)) / trackW());
			f = Math.max(0f, Math.min(1f, f));
			int raw = min + Math.round(f * (max - min));
			int snapped = min + Math.round((raw - min) / (float) step) * step;
			set.accept(Math.max(min, Math.min(max, snapped)));
		}
	}

	private static final class KeyRow extends Row {
		final KeyMapping mapping;
		KeyRow(String key, KeyMapping mapping) { super(key); this.mapping = mapping; }
		@Override void draw(GuiGraphicsExtractor g, LocatorSettingsScreen s, int x, int y, int w, boolean hover, int mx) {
			boolean on = s.listening == this;
			Component text = on ? Component.translatable("locatorbar.key.listening") : mapping.getTranslatedKeyMessage();
			String str = text.getString();
			int bw = 100, bx = x + w - bw - 4;
			g.outline(bx, y + 2, bw, 16, on ? ACCENT : 0xFF808080);
			g.text(s.font, str, bx + bw / 2 - s.font.width(str) / 2, y + 6, on ? ACCENT : 0xFFFFFFFF, false);
		}
		@Override boolean click(LocatorSettingsScreen s, int x, int w, double mx, int button) {
			if (s.listening == this) {            // clic mientras escucha -> asigna boton del raton
				s.bind(this, InputConstants.Type.MOUSE.getOrCreate(button));
				return true;
			}
			if (button == 1) {                    // clic derecho: restablecer
				s.bind(this, mapping.getDefaultKey());
				return true;
			}
			if (button == 0) { s.listening = this; return true; }
			return false;
		}
	}

	private void bind(KeyRow row, InputConstants.Key key) {
		row.mapping.setKey(key);
		KeyMapping.resetMapping();
		this.minecraft.options.save();
		this.listening = null;
	}

	// ---------------------------------------------------------------- construccion

	@Override
	protected void init() {
		LocatorConfig c = LocatorConfig.get();
		pages.clear();

		pages.add(new Page("locatorbar.page.general", "locatorbar.category.general", List.of(
				new ToggleRow("locatorbar.option.enabled", () -> c.enabled, v -> c.enabled = v),
				new SliderRow("locatorbar.option.maxDistance", 500, 50000, 500,
						() -> c.maxDistance, v -> c.maxDistance = v, v -> v + " m"),
				new ToggleRow("locatorbar.option.showBehind", () -> c.showBehind, v -> c.showBehind = v)
		)));

		pages.add(new Page("locatorbar.page.appearance", "locatorbar.category.appearance", List.of(
				new SliderRow("locatorbar.option.fov", 90, 360, 10, () -> c.fov, v -> c.fov = v, v -> v + "°"),
				new SliderRow("locatorbar.option.barWidth", 100, 400, 10, () -> c.barWidth, v -> c.barWidth = v, v -> v + " px"),
				new SliderRow("locatorbar.option.barY", 0, 120, 2, () -> c.barY, v -> c.barY = v, v -> v + " px"),
				new SliderRow("locatorbar.option.barOpacity", 0, 100, 5, () -> c.barOpacity, v -> c.barOpacity = v, v -> v + "%"),
				new SliderRow("locatorbar.option.faceSize", 8, 16, 1, () -> c.faceSize, v -> c.faceSize = v, v -> v + " px"),
				new ToggleRow("locatorbar.option.showFaces", () -> c.showFaces, v -> c.showFaces = v),
				new ToggleRow("locatorbar.option.showNames", () -> c.showNames, v -> c.showNames = v),
				new ToggleRow("locatorbar.option.showDistance", () -> c.showDistance, v -> c.showDistance = v)
		)));

		pages.add(new Page("locatorbar.page.controls", "locatorbar.category.controls", List.of(
				new KeyRow("locatorbar.key.toggle", LocatorBarClient.toggleKey),
				new KeyRow("locatorbar.key.settings", LocatorBarClient.settingsKey)
		)));

		sideX = 20;
		sideW = Math.min(150, this.width / 4);
		mainX = sideX + sideW + 12;
		mainW = Math.min(this.width - mainX - 20, 440);
		listY = 66;
	}

	// ---------------------------------------------------------------- dibujo

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0xA0101010);

		// Panel izquierdo
		g.fill(sideX, 20, sideX + sideW, this.height - 20, PANEL);
		g.text(this.font, "Locator Bar", sideX + 8, 28, ACCENT, true);
		g.text(this.font, "1.0.0", sideX + 8, 40, 0xFFA0A0A0, false);
		for (int i = 0; i < pages.size(); i++) {
			int ty = 66 + i * 20;
			boolean sel = i == pageIndex;
			boolean hov = mouseX >= sideX && mouseX < sideX + sideW && mouseY >= ty && mouseY < ty + 18;
			if (hov && !sel) g.fill(sideX, ty, sideX + sideW, ty + 18, HOVER);
			if (sel) g.fill(sideX + sideW - 3, ty, sideX + sideW, ty + 18, ACCENT);
			String name = Component.translatable(pages.get(i).nameKey()).getString();
			g.text(this.font, name, sideX + 8, ty + 5, sel ? 0xFFFFFFFF : ACCENT, false);
		}

		// Cabecera principal
		g.fill(mainX, 20, mainX + mainW, 42, PANEL);
		g.text(this.font, "Locator Bar", mainX + 8, 27, ACCENT, true);

		// Categoria + filas
		Page page = pages.get(pageIndex);
		g.fill(mainX, 46, mainX + mainW, 62, 0x90000000);
		g.text(this.font, "• " + Component.translatable(page.categoryKey()).getString(), mainX + 6, 50, ACCENT, false);

		int y = listY;
		for (Row row : page.rows()) {
			boolean hov = mouseX >= mainX && mouseX < mainX + mainW && mouseY >= y && mouseY < y + ROW_H;
			g.fill(mainX, y, mainX + mainW, y + ROW_H - 1, hov ? 0x50000000 : PANEL);
			if (hov) g.fill(mainX, y, mainX + mainW, y + ROW_H - 1, HOVER);
			g.text(this.font, Component.translatable(row.labelKey).getString(), mainX + 8, y + 6, 0xFFFFFFFF, false);
			row.draw(g, this, mainX, y, mainW, hov, mouseX);
			y += ROW_H;
		}
		if (page.rows().get(0) instanceof KeyRow) {
			g.text(this.font, Component.translatable("locatorbar.key.hint").getString(), mainX + 8, y + 6, 0xFF808080, false);
		}

		super.extractRenderState(g, mouseX, mouseY, delta);
	}

	// ---------------------------------------------------------------- entrada

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		int button = event.button();

		// Paginas
		if (mx >= sideX && mx < sideX + sideW) {
			for (int i = 0; i < pages.size(); i++) {
				int ty = 66 + i * 20;
				if (my >= ty && my < ty + 18) {
					pageIndex = i;
					listening = null;
					return true;
				}
			}
		}
		// Filas
		if (mx >= mainX && mx < mainX + mainW) {
			int y = listY;
			for (Row row : pages.get(pageIndex).rows()) {
				if (my >= y && my < y + ROW_H) {
					if (row.click(this, mainX, mainW, mx, button)) return true;
				}
				y += ROW_H;
			}
		}
		if (listening != null) { listening = null; return true; }
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragging.drag(mainX, mainW, event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening != null) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				bind(listening, InputConstants.UNKNOWN);   // Esc = dejar sin asignar
			} else {
				bind(listening, InputConstants.getKey(event));
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		LocatorConfig.save();
		this.minecraft.gui.setScreen(parent);
	}
}
