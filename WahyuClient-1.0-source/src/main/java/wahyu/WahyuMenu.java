package wahyu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class WahyuMenu extends Screen {
    private static final int W = 240, ROW = 34, H = 48 + ROW * 5 + 16;
    private static final String[][] ITEMS = {
            {"Auto Totem", "Isi offhand dengan stack terbesar"},
            {"Anti Flumi", "Tutup layar gelap otomatis"},
            {"FPS Boost", "Kurangi partikel dan entity jauh"},
            {"HUD", "Tampilkan FPS dan jumlah totem"},
            {"Tandai Flumi", "Simpan layar server terakhir"}};
    private final WahyuClient client;

    WahyuMenu(WahyuClient client) {
        super(Component.literal("WahyuClient 1.0"));
        this.client = client;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF7C3AED);
        g.fillGradient(x, y, x + W, y + H, 0xF21A1530, 0xF20B0B14);
        g.fillGradient(x, y, x + W, y + 36, 0xFF6D28D9, 0xFF312E81);
        g.drawCenteredString(font, "§lWAHYU§rCLIENT 1.0", width / 2, y + 14, 0xFFFFFF);
        for (int i = 0; i < ITEMS.length; i++) {
            int ry = y + 44 + i * ROW;
            boolean hover = mx >= x + 8 && mx < x + W - 8 && my >= ry && my < ry + ROW - 4;
            g.fill(x + 8, ry, x + W - 8, ry + ROW - 4, hover ? 0x44A78BFA : 0x22FFFFFF);
            g.drawString(font, ITEMS[i][0], x + 16, ry + 5, 0xFFFFFF);
            g.drawString(font, ITEMS[i][1], x + 16, ry + 17, 0x9CA3AF);
            if (i < 4) {
                boolean on = client.enabled(i);
                int sx = x + W - 44, sy = ry + 9;
                g.fill(sx, sy, sx + 28, sy + 12, on ? 0xFF22C55E : 0xFF4B5563);
                int knob = on ? sx + 18 : sx + 2;
                g.fill(knob, sy + 2, knob + 8, sy + 10, 0xFFFFFFFF);
            }
        }
        g.drawCenteredString(font, "Right Shift / Esc untuk menutup", width / 2, y + H - 11, 0x6B7280);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < ITEMS.length; i++) {
            int ry = y + 44 + i * ROW;
            if (button == 0 && mx >= x + 8 && mx < x + W - 8 && my >= ry && my < ry + ROW - 4) {
                if (i < 4) client.toggle(i); else client.mark();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (client.isMenuKey(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
