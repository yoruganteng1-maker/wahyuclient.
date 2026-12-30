package wahyu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;

@Mod("wahyuclient")
public class WahyuClient {
    private final Path file = FMLPaths.CONFIGDIR.get().resolve("wahyu-flumi.txt");
    private boolean flumiOn = true, boostOn = false, hudOn = true;
    private String flumiId = "", lastId = "";
    private KeyMapping flumiKey, markKey, boostKey, menuKey;

    public WahyuClient() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        try { if (Files.exists(file)) flumiId = Files.readString(file); }
        catch (Exception ignored) { }
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::registerKeys);
        MinecraftForge.EVENT_BUS.addListener(this::onTick);
        MinecraftForge.EVENT_BUS.addListener(this::onFrame);
        MinecraftForge.EVENT_BUS.addListener(this::onScreen);
        MinecraftForge.EVENT_BUS.addListener(this::onHud);
        MinecraftForge.EVENT_BUS.addListener(this::onLiving);
    }

    private KeyMapping key(String name, int code) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, code, "Wahyu Client");
    }

    private void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(flumiKey = key("Anti Flumi on/off", GLFW.GLFW_KEY_J));
        e.register(markKey = key("Tandai layar Flumi", GLFW.GLFW_KEY_K));
        e.register(boostKey = key("FPS Boost on/off", GLFW.GLFW_KEY_B));
        e.register(menuKey = key("Buka menu", GLFW.GLFW_KEY_RIGHT_SHIFT));
    }

    private void say(Minecraft mc, String msg) {
        mc.player.displayClientMessage(Component.literal("[Wahyu] " + msg), false);
    }

    private void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        while (flumiKey.consumeClick()) toggle(0);
        while (boostKey.consumeClick()) toggle(1);
        while (markKey.consumeClick()) mark();
        while (menuKey.consumeClick()) mc.setScreen(new WahyuMenu(this));
        clearDarkness(mc);
    }

    boolean enabled(int i) {
        return new boolean[]{flumiOn, boostOn, hudOn}[i];
    }

    boolean isMenuKey(int key, int scan) {
        return menuKey.matches(key, scan);
    }

    void toggle(int i) {
        Minecraft mc = Minecraft.getInstance();
        if (i == 0) flumiOn = !flumiOn;
        if (i == 2) hudOn = !hudOn;
        if (i == 1) {
            boostOn = !boostOn;
            mc.options.particles().set(boostOn ? ParticleStatus.MINIMAL : ParticleStatus.ALL);
            mc.options.entityShadows().set(!boostOn);
        }
        say(mc, new String[]{"Anti Flumi", "FPS Boost", "HUD"}[i] + ": " + (enabled(i) ? "ON" : "OFF"));
    }

    void mark() {
        Minecraft mc = Minecraft.getInstance();
        if (lastId.isEmpty()) { say(mc, "Belum ada layar dari server."); return; }
        flumiId = lastId;
        try { Files.writeString(file, flumiId); say(mc, "Disimpan: " + flumiId); }
        catch (Exception ex) { say(mc, "Gagal menyimpan."); }
    }

    private void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) clearDarkness(Minecraft.getInstance());
    }

    // Hanya di client: server tetap menganggap efeknya ada
    private void clearDarkness(Minecraft mc) {
        if (!flumiOn || mc.player == null) return;
        mc.player.removeEffectNoUpdate(MobEffects.BLINDNESS);
        mc.player.removeEffectNoUpdate(MobEffects.DARKNESS);
    }

    private void onScreen(ScreenEvent.Opening e) {
        Minecraft mc = Minecraft.getInstance();
        Screen s = e.getNewScreen();
        // Hanya layar berisi item, selain inventory milik sendiri
        if (mc.player == null || !(s instanceof AbstractContainerScreen<?>)
                || s instanceof InventoryScreen || s instanceof CreativeModeInventoryScreen) return;
        String title = s.getTitle().getString();
        lastId = s.getClass().getSimpleName() + "|" + title;
        // Menu biasa punya judul berhuruf/angka; layar gelap diduga judulnya kosong atau simbol
        boolean blank = title.replaceAll("\u00a7.", "").replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}]", "").isEmpty();
        if (flumiOn && (blank || lastId.equals(flumiId))) {
            e.setCanceled(true); // layar tidak digambar, tombol gerak tidak dilepas
            mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
            mc.player.containerMenu = mc.player.inventoryMenu;
        } else {
            say(mc, "Layar terbuka: " + lastId);
        }
    }

    private void onHud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (!hudOn || mc.player == null || mc.options.renderDebug) return;
        int totems = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack st = mc.player.getInventory().getItem(i);
            if (st.is(Items.TOTEM_OF_UNDYING)) totems += st.getCount();
        }
        var g = e.getGuiGraphics();
        String info = mc.fpsString.split(" ")[0] + " FPS  |  Totem " + totems;
        int w = Math.max(mc.font.width(info), mc.font.width("WahyuClient 1.0")) + 16;
        g.fill(4, 4, 4 + w, 32, 0xB00B0B14);
        g.fill(4, 4, 7, 32, 0xFF7C3AED);
        g.drawString(mc.font, "WahyuClient 1.0", 12, 8, 0xC4B5FD);
        g.drawString(mc.font, info, 12, 20, 0xFFFFFF);
    }

    private void onLiving(RenderLivingEvent.Pre<?, ?> e) {
        Minecraft mc = Minecraft.getInstance();
        // Saat boost: entity lebih dari 48 blok tidak digambar
        if (boostOn && mc.player != null && e.getEntity().distanceToSqr(mc.player) > 48 * 48) e.setCanceled(true);
    }
}
