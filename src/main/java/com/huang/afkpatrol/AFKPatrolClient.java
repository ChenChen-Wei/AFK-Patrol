package com.huang.afkpatrol;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AFKPatrolClient implements ClientModInitializer {
    private enum Phase { WEST, SOUTH_AT_WEST, EAST, SOUTH_AT_EAST }
    private static KeyMapping startKey, stopKey, guiKey;
    private static boolean active = false;
    private static boolean loopEnabled = true;
    private static Phase phase = Phase.WEST;
    private static int southTicks = 0, segmentTicks = 0;
    private static double westX = -447.0, eastX = 319.0;
    private static int southDurationTicks = 20;
    private static int opacityPercent = 71;
    private static int guiKeyCode = InputConstants.KEY_F8;
    private static int startKeyCode = InputConstants.KEY_F9;
    private static int stopKeyCode = InputConstants.KEY_F10;
    private static final double ARRIVE_X = 0.35;
    private static final int SEGMENT_TIMEOUT = 20 * 60 * 5;
    private static Path configPath() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config/afk_patrol.properties"); }

    @Override public void onInitializeClient() {
        loadConfig();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("afk_patrol", "main"));
        startKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.afk_patrol.start", InputConstants.Type.KEYSYM, startKeyCode, category));
        stopKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.afk_patrol.stop", InputConstants.Type.KEYSYM, stopKeyCode, category));
        guiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.afk_patrol.gui", InputConstants.Type.KEYSYM, guiKeyCode, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.consumeClick()) {
                if (client.screen instanceof PatrolConfigScreen) client.setScreen(null);
                else client.setScreen(new PatrolConfigScreen());
            }
            if (client.player == null) { if (active) stop(client, "AFK Patrol：玩家不存在，已停止"); return; }
            while (startKey.consumeClick()) { if (!active) start(client); }
            while (stopKey.consumeClick()) { if (active) stop(client, "AFK Patrol 已停止"); }
            // Critical: when patrol is inactive, do not touch any movement mapping or view rotation.
            if (!active) return;

            // 巡邏執行期間持續鎖定視角；F10 停止後不再覆寫玩家視角。
            client.player.setYRot(90.0F);
            client.player.setXRot(0.0F);
            client.player.setYHeadRot(90.0F);

            segmentTicks++;
            if (segmentTicks > SEGMENT_TIMEOUT) { stop(client, "AFK Patrol：路段逾時，已停止"); return; }
            double x = client.player.getX();
            switch (phase) {
                case WEST -> {
                    if (x <= westX + ARRIVE_X) { enterSouth(client, Phase.SOUTH_AT_WEST); return; }
                    steerWorld(client, -1, 0);
                }
                case SOUTH_AT_WEST -> {
                    if (southTicks >= southDurationTicks) { release(client); phase = Phase.EAST; southTicks = 0; segmentTicks = 0; return; }
                    steerWorld(client, 0, 1); southTicks++;
                }
                case EAST -> {
                    if (x >= eastX - ARRIVE_X) { enterSouth(client, Phase.SOUTH_AT_EAST); return; }
                    steerWorld(client, 1, 0);
                }
                case SOUTH_AT_EAST -> {
                    if (southTicks >= southDurationTicks) {
                        release(client); southTicks = 0; segmentTicks = 0;
                        if (loopEnabled) phase = Phase.WEST;
                        else stop(client, "AFK Patrol：已完成一輪巡邏");
                        return;
                    }
                    steerWorld(client, 0, 1); southTicks++;
                }
            }
        });
    }

    public static boolean isActive() { return active; }
    public static double getWestX() { return westX; }
    public static double getEastX() { return eastX; }
    public static int getSouthDurationTicks() { return southDurationTicks; }
    public static boolean isLoopEnabled() { return loopEnabled; }
    public static int getOpacityPercent() { return opacityPercent; }
    public static int getGuiKeyCode() { return guiKeyCode; }
    public static int getStartKeyCode() { return startKeyCode; }
    public static int getStopKeyCode() { return stopKeyCode; }

    public static void setPatrolSettings(double newWestX, double newEastX, int newSouthDurationTicks) {
        westX = Math.min(newWestX, newEastX - 1.0);
        eastX = Math.max(newEastX, westX + 1.0);
        southDurationTicks = Math.max(1, Math.min(20 * 60, newSouthDurationTicks));
    }
    public static void setLoopEnabled(boolean value) { loopEnabled = value; }
    public static void setOpacityPercent(int value) { opacityPercent = Math.max(0, Math.min(100, value)); }

    public static void setKeyBinding(int action, int keyCode) {
        if (keyCode < 0) return;
        if ((action != 0 && keyCode == guiKeyCode) || (action != 1 && keyCode == startKeyCode) || (action != 2 && keyCode == stopKeyCode)) return;
        switch (action) {
            case 0 -> { guiKeyCode = keyCode; guiKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode)); }
            case 1 -> { startKeyCode = keyCode; startKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode)); }
            case 2 -> { stopKeyCode = keyCode; stopKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode)); }
            default -> { return; }
        }
        KeyMapping.resetMapping();
    }

    public static void restoreDefaultKeys() {
        setKeyBinding(0, InputConstants.KEY_F8);
        setKeyBinding(1, InputConstants.KEY_F9);
        setKeyBinding(2, InputConstants.KEY_F10);
    }
    public static void saveConfig() {
        Properties p = new Properties();
        p.setProperty("westX", Double.toString(westX)); p.setProperty("eastX", Double.toString(eastX));
        p.setProperty("southDurationTicks", Integer.toString(southDurationTicks));
        p.setProperty("loopEnabled", Boolean.toString(loopEnabled)); p.setProperty("opacityPercent", Integer.toString(opacityPercent));
        p.setProperty("guiKeyCode", Integer.toString(guiKeyCode)); p.setProperty("startKeyCode", Integer.toString(startKeyCode)); p.setProperty("stopKeyCode", Integer.toString(stopKeyCode));
        try { Path path = configPath(); Files.createDirectories(path.getParent()); try (OutputStream out = Files.newOutputStream(path)) { p.store(out, "AFK Patrol 0.2.3 settings"); } }
        catch (IOException e) { System.err.println("[AFK Patrol] 無法保存設定：" + e.getMessage()); }
    }
    private static void loadConfig() {
        Path path = configPath();
        if (!Files.exists(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
            westX = Double.parseDouble(p.getProperty("westX", "-447")); eastX = Double.parseDouble(p.getProperty("eastX", "319"));
            southDurationTicks = Math.max(1, Math.min(1200, Integer.parseInt(p.getProperty("southDurationTicks", "20"))));
            loopEnabled = Boolean.parseBoolean(p.getProperty("loopEnabled", "true")); opacityPercent = Math.max(0, Math.min(100, Integer.parseInt(p.getProperty("opacityPercent", "71"))));
            guiKeyCode = Integer.parseInt(p.getProperty("guiKeyCode", Integer.toString(InputConstants.KEY_F8)));
            startKeyCode = Integer.parseInt(p.getProperty("startKeyCode", Integer.toString(InputConstants.KEY_F9)));
            stopKeyCode = Integer.parseInt(p.getProperty("stopKeyCode", Integer.toString(InputConstants.KEY_F10)));
        } catch (Exception e) { System.err.println("[AFK Patrol] 設定檔讀取失敗，使用預設值：" + e.getMessage()); }
    }

    public static void startFromGui(Minecraft c) { if (c != null && c.player != null && !active) start(c); }
    public static void stopFromGui(Minecraft c) { if (c != null && active) stop(c, "AFK Patrol 已停止"); }
    private static void start(Minecraft c) {
        active = true; phase = Phase.WEST; southTicks = 0; segmentTicks = 0; release(c);
        c.player.sendSystemMessage(Component.literal("AFK Patrol 已啟動：西(" + westX + ")→南移→東(" + eastX + ")→南移" + (loopEnabled ? "循環" : "單輪")));
    }
    private static void enterSouth(Minecraft c, Phase southPhase) { release(c); phase = southPhase; southTicks = 0; segmentTicks = 0; }
    private static void steerWorld(Minecraft c, double worldX, double worldZ) {
        double yaw = Math.toRadians(c.player.getYRot());
        double fX = -Math.sin(yaw), fZ = Math.cos(yaw), rX = Math.cos(yaw), rZ = Math.sin(yaw);
        double forward = worldX * fX + worldZ * fZ, right = worldX * rX + worldZ * rZ;
        c.options.keyUp.setDown(forward > 0.35); c.options.keyDown.setDown(forward < -0.35);
        c.options.keyRight.setDown(right > 0.35); c.options.keyLeft.setDown(right < -0.35);
    }
    private static void release(Minecraft c) {
        c.options.keyUp.setDown(false); c.options.keyDown.setDown(false); c.options.keyLeft.setDown(false); c.options.keyRight.setDown(false);
    }
    private static void stop(Minecraft c, String msg) {
        active = false; phase = Phase.WEST; southTicks = 0; segmentTicks = 0; release(c);
        if (c.player != null) c.player.sendSystemMessage(Component.literal(msg));
    }
}
