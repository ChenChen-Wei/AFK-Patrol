package com.huang.afkpatrol;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class PatrolConfigScreen extends Screen {
    private static final int PURPLE = 0xFF9B72FF, TEXT = 0xFFF0EFF7, MUTED = 0xFFAAA8BA;
    private static final int PANEL = 0xFF1B1D28, ALT = 0xFF222432, HEADER = 0xFF202230;
    private int selectedCategory = 0;
    private int scrollOffset = 0;
    private int opacity = AFKPatrolClient.getOpacityPercent();
    private boolean draggingOpacity = false;
    private int waitingForKey = -1;
    private double westX = AFKPatrolClient.getWestX(), eastX = AFKPatrolClient.getEastX();
    private int southSeconds = Math.max(1, AFKPatrolClient.getSouthDurationTicks() / 20);
    private int editingCoordinate = -1; // 0 = 西端 X；1 = 東端 X
    private String coordinateInput = "";

    public PatrolConfigScreen() { super(Component.literal("AFK Patrol 設定")); }

    // 將此設定介面標記為遊戲內 UI，讓 Minecraft 不套用選單背景模糊。
    @Override public boolean isInGameUi() { return true; }

    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (editingCoordinate >= 0) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { editingCoordinate = -1; coordinateInput = ""; return true; }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commitCoordinateInput();
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!coordinateInput.isEmpty()) coordinateInput = coordinateInput.substring(0, coordinateInput.length() - 1);
                return true;
            }
            String digit = keyToCoordinateChar(key);
            if (digit != null && coordinateInput.length() < 12) {
                if (digit.equals(".") && coordinateInput.contains(".")) return true;
                if (digit.equals("-") && !coordinateInput.isEmpty()) return true;
                coordinateInput += digit;
                return true;
            }
            return true;
        }
        if (waitingForKey >= 0) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { waitingForKey = -1; return true; }
            if (key != GLFW.GLFW_KEY_UNKNOWN) {
                AFKPatrolClient.setKeyBinding(waitingForKey, key);
                waitingForKey = -1;
                return true;
            }
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == AFKPatrolClient.getGuiKeyCode()) { onClose(); return true; }
        if (setMovementKey(key, true)) return true;
        return super.keyPressed(event);
    }
    @Override public boolean keyReleased(KeyEvent event) {
        if (setMovementKey(event.key(), false)) return true;
        return super.keyReleased(event);
    }
    private String keyToCoordinateChar(int key) {
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return Character.toString((char) ('0' + key - GLFW.GLFW_KEY_0));
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return Character.toString((char) ('0' + key - GLFW.GLFW_KEY_KP_0));
        if (key == GLFW.GLFW_KEY_PERIOD || key == GLFW.GLFW_KEY_KP_DECIMAL) return ".";
        if (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) return "-";
        return null;
    }

    private void beginCoordinateEdit(int index) {
        editingCoordinate = index;
        coordinateInput = String.format(java.util.Locale.ROOT, "%.2f", index == 0 ? westX : eastX);
        while (coordinateInput.endsWith("0")) coordinateInput = coordinateInput.substring(0, coordinateInput.length() - 1);
        if (coordinateInput.endsWith(".")) coordinateInput = coordinateInput.substring(0, coordinateInput.length() - 1);
    }

    private void commitCoordinateInput() {
        try {
            if (coordinateInput.isBlank() || coordinateInput.equals("-") || coordinateInput.equals(".")) return;
            double value = Double.parseDouble(coordinateInput);
            if (!Double.isFinite(value)) return;
            if (editingCoordinate == 0) westX = Math.min(value, eastX - 1.0);
            else if (editingCoordinate == 1) eastX = Math.max(value, westX + 1.0);
            editingCoordinate = -1;
            coordinateInput = "";
        } catch (NumberFormatException ignored) {
            // 輸入格式不正確時保留編輯狀態，讓使用者修正。
        }
    }

    private boolean setMovementKey(int key, boolean down) {
        if (this.minecraft == null) return false;
        if (key == GLFW.GLFW_KEY_W) this.minecraft.options.keyUp.setDown(down);
        else if (key == GLFW.GLFW_KEY_S) this.minecraft.options.keyDown.setDown(down);
        else if (key == GLFW.GLFW_KEY_A) this.minecraft.options.keyLeft.setDown(down);
        else if (key == GLFW.GLFW_KEY_D) this.minecraft.options.keyRight.setDown(down);
        else return false;
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        int x = (int) event.x(), y = (int) event.y();
        Layout l = layout();
        for (int i = 0; i < 4; i++) {
            int rowY = l.navY + 30 + i * l.navRowH;
            if (inside(x, y, l.navX, rowY, l.navW, l.navRowH - 3)) { selectedCategory = i; scrollOffset = 0; return true; }
        }
        boolean inBody = inside(x, y, l.bodyX, l.bodyY + 1, l.bodyW, l.bottom - l.bodyY - 9);
        int contentY = y + scrollOffset;
        if (inBody && selectedCategory == 3 && inside(x, contentY, l.bodyX + 12, l.bodyY + 75, contentW(l) - 24, 34)) {
            draggingOpacity = true; updateOpacity(x, l); return true;
        }
        if (inside(x, y, l.footerX, l.footerY, l.footerW / 4, l.footerH)) { AFKPatrolClient.startFromGui(this.minecraft); return true; }
        if (inside(x, y, l.footerX + l.footerW / 4, l.footerY, l.footerW / 4, l.footerH)) { AFKPatrolClient.stopFromGui(this.minecraft); return true; }
        if (inside(x, y, l.footerX + l.footerW / 2, l.footerY, l.footerW / 4, l.footerH)) { applySettings(); AFKPatrolClient.saveConfig(); return true; }
        if (inside(x, y, l.footerX + l.footerW * 3 / 4, l.footerY, l.footerW / 4, l.footerH)) { restoreDefaults(); return true; }
        if (selectedCategory == 1) {
            for (int row = 0; row < 3; row++) {
                int rowY = patrolRowY(l, row);
                if (inBody && inside(x, contentY, l.bodyX + 12, rowY - 8, contentW(l) - 24, 30)) {
                    int right = contentRight(l);
                    if (row < 2) {
                        // 西端／東端的減號、數值、加號使用固定欄位，不因數字長短而位移。
                        if (x >= right - 116 && x < right - 78) {
                            if (row == 0) westX -= 1.0; else eastX -= 1.0;
                        } else if (x >= right - 42 && x <= right) {
                            if (row == 0) westX += 1.0; else eastX += 1.0;
                        } else if (x >= right - 76 && x < right - 43) {
                            beginCoordinateEdit(row);
                        } else {
                            beginCoordinateEdit(row);
                        }
                    } else {
                        boolean plus = x > right - 58;
                        boolean minus = x > right - 112 && x <= right - 58;
                        if (plus || minus) southSeconds = Math.max(1, Math.min(60, southSeconds + (plus ? 1 : -1)));
                    }
                    return true;
                }
            }
            if (inBody && inside(x, contentY, l.bodyX + 12, patrolLoopY(l) - 10, contentW(l) - 24, 30)) {
                AFKPatrolClient.setLoopEnabled(!AFKPatrolClient.isLoopEnabled()); return true;
            }
        }
        if (selectedCategory == 2) {
            for (int i = 0; i < 3; i++) {
                int rowY = keyRowY(l, i);
                if (inBody && inside(x, contentY, l.bodyX + 10, rowY, contentW(l) - 20, 38)) { waitingForKey = i; return true; }
            }
            int restoreY = keyHelpY(l) + 48;
            if (inBody && inside(x, contentY, l.bodyX + 10, restoreY - 6, contentW(l) - 20, 26)) { AFKPatrolClient.restoreDefaultKeys(); return true; }
        }
        if (inBody && selectedCategory == 3 && inside(x, contentY, l.bodyX + 12, l.bodyY + 75, contentW(l) - 24, 34)) { draggingOpacity = true; updateOpacity(x, l); return true; }
        return super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        Layout l = layout();
        if (mouseX < l.bodyX || mouseX > l.bodyX + l.bodyW || mouseY < l.bodyY + 1 || mouseY > l.bottom - 8) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        int max = maxScroll(l);
        if (max <= 0) return true;
        int step = Math.max(18, Math.min(36, l.bodyW / 12));
        int next = Math.max(0, Math.min(max, scrollOffset - (int) Math.round(verticalAmount * step)));
        if (next != scrollOffset) scrollOffset = next;
        return true;
    }
    private int viewportHeight(Layout l) { return Math.max(60, l.bottom - 8 - (l.bodyY + 8)); }
    private int contentHeight(Layout l) {
        return switch (selectedCategory) {
            case 0 -> 340;
            case 1 -> 360;
            case 2 -> 360;
            case 3 -> 260;
            default -> viewportHeight(l);
        };
    }
    private int maxScroll(Layout l) { return Math.max(0, contentHeight(l) - viewportHeight(l)); }

    // 右側保留安全區，避免內容文字與其他模組常駐 HUD 重疊。
    private int contentW(Layout l) {
        int reserve = Math.max(170, Math.min(230, l.bodyW / 3));
        return Math.max(180, l.bodyW - reserve);
    }
    private int contentRight(Layout l) { return l.bodyX + contentW(l) - 14; }

    // 依照實際字型寬度逐字換行，適用中文及英文混合內容。
    private int drawWrappedText(GuiGraphicsExtractor g, String value, int x, int y,
                                int maxWidth, int lineGap, int color) {
        if (maxWidth < 40) return y + lineGap;
        StringBuilder line = new StringBuilder();
        int drawY = y;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            String candidate = line.toString() + ch;
            if (line.length() > 0 && font.width(candidate) > maxWidth) {
                drawUiText(g, line.toString(), x, drawY, color, false);
                drawY += lineGap;
                line.setLength(0);
            }
            line.append(ch);
        }
        if (line.length() > 0) {
            drawUiText(g, line.toString(), x, drawY, color, false);
            drawY += lineGap;
        }
        return drawY;
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingOpacity && selectedCategory == 3) { updateOpacity((int) event.x(), layout()); return true; }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) { draggingOpacity = false; return super.mouseReleased(event); }
    private void updateOpacity(int mouseX, Layout l) {
        int left = l.bodyX + 20, right = contentRight(l);
        if (right <= left) return;
        opacity = Math.max(0, Math.min(100, (int) Math.round((mouseX - left) * 100.0 / (right - left))));
        AFKPatrolClient.setOpacityPercent(opacity);
    }
    private void applySettings() {
        AFKPatrolClient.setPatrolSettings(westX, eastX, southSeconds * 20);
        AFKPatrolClient.setOpacityPercent(opacity);
    }
    private void restoreDefaults() {
        westX = -447; eastX = 319; southSeconds = 1; opacity = 71;
        AFKPatrolClient.setPatrolSettings(westX, eastX, 20);
        AFKPatrolClient.setLoopEnabled(true); AFKPatrolClient.setOpacityPercent(opacity);
        AFKPatrolClient.restoreDefaultKeys(); AFKPatrolClient.saveConfig();
    }
    @Override public void onClose() { if (this.minecraft != null) this.minecraft.setScreen(null); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // 本畫面所有內容均自行繪製；不呼叫 Screen 的背景繪製，
        // 避免原版背景模糊／暗化效果影響 0% 透明度。
        Layout l = layout();
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll(l)));
        // 只畫四條外框，不可用一個大矩形填滿整個面板範圍。
        int borderColor = 0xB0343344;
        g.fill(l.left - 1, l.top - 1, l.right + 1, l.top, borderColor);
        g.fill(l.left - 1, l.bottom, l.right + 1, l.bottom + 1, borderColor);
        g.fill(l.left - 1, l.top, l.left, l.bottom, borderColor);
        g.fill(l.right, l.top, l.right + 1, l.bottom, borderColor);
        g.fill(l.left, l.top, l.right, l.bottom, panelColor(PANEL));
        g.fill(l.left, l.top, l.right, l.top + l.headerH, panelColor(HEADER));
        g.fill(l.left, l.top + l.headerH - 2, l.right, l.top + l.headerH, PURPLE);
        drawUiText(g, "AFK PATROL", l.left + 14, l.top + 10, TEXT, false);
        String version = "0.2.3 | GUI EDITION";
        drawUiText(g, version, l.right - font.width(version) - 14, l.top + 10, MUTED, false);
        g.fill(l.navX, l.navY, l.navX + l.navW, l.bottom - 8, panelColor(ALT));
        drawUiText(g, "分類", l.navX + 10, l.navY + 8, MUTED, false);
        String[] names = {"模組說明", "自動巡邏", "按鍵設定", "其他設定"};
        for (int i = 0; i < names.length; i++) {
            int ry = l.navY + 30 + i * l.navRowH;
            if (i == selectedCategory) {
                int selectionAlpha = (int) Math.round(0xB0 * opacity / 100.0);
                if (selectionAlpha > 0) g.fill(l.navX + 5, ry, l.navX + l.navW - 5, ry + l.navRowH - 3, (selectionAlpha << 24) | 0x0049366D);
                // 紫色側邊線屬於邊框提示，透明度不隨面板背景變化。
                g.fill(l.navX + 5, ry, l.navX + 8, ry + l.navRowH - 3, PURPLE);
            }
            drawUiText(g, names[i], l.navX + 12, ry + 8, i == selectedCategory ? TEXT : MUTED, false);
        }
        g.fill(l.bodyX, l.bodyY, l.bodyX + l.bodyW, l.bottom - 8, panelColor(PANEL));
        // 右側內容區獨立裁切與捲動；標題、分類與底部操作列維持固定。
        int clipTop = l.bodyY + 1, clipBottom = l.bottom - 8;
        g.enableScissor(l.bodyX, clipTop, l.bodyX + l.bodyW, clipBottom);
        var contentPose = g.pose();
        contentPose.pushMatrix();
        contentPose.translate(0, -scrollOffset);
        switch (selectedCategory) {
            case 0 -> drawAbout(g, l);
            case 1 -> drawPatrol(g, l);
            case 2 -> drawKeys(g, l);
            case 3 -> drawOther(g, l);
        }
        contentPose.popMatrix();
        g.disableScissor();
        drawScrollBar(g, l);
        g.fill(l.footerX, l.footerY, l.footerX + l.footerW, l.footerY + l.footerH, panelColor(HEADER));
        String[] actions = {"開始巡邏", "停止巡邏", "保存設定", "恢復預設"};
        for (int i = 0; i < 4; i++) {
            int bx = l.footerX + i * l.footerW / 4;
            int cellW = l.footerW / 4;
            int textX = bx + Math.max(4, (cellW - font.width(actions[i])) / 2);
            drawUiText(g, actions[i], textX, l.footerY + (l.footerH - 9) / 2, i < 2 ? PURPLE : TEXT, false);
        }
        String hint = waitingForKey >= 0 ? "請按下新快捷鍵（ESC 取消）" : "ESC：關閉介面";
        drawUiText(g, hint, Math.max(8, width - font.width(hint) - 14), height - 14, MUTED, false);
    }
    private void drawScrollBar(GuiGraphicsExtractor g, Layout l) {
        int max = maxScroll(l);
        if (max <= 0) return;
        int trackX = l.bodyX + l.bodyW - 5;
        int trackTop = l.bodyY + 8, trackBottom = l.bottom - 16;
        int trackH = Math.max(20, trackBottom - trackTop);
        int thumbH = Math.max(22, trackH * viewportHeight(l) / contentHeight(l));
        int travel = Math.max(0, trackH - thumbH);
        int thumbY = trackTop + (max == 0 ? 0 : travel * scrollOffset / max);
        g.fill(trackX, trackTop, trackX + 2, trackBottom, 0x665B586B);
        g.fill(trackX - 1, thumbY, trackX + 3, thumbY + thumbH, PURPLE);
    }

    private void drawAbout(GuiGraphicsExtractor g, Layout l) {
        int x = l.bodyX + 18;
        int maxW = Math.max(120, contentW(l) - 38);
        int y = l.bodyY + 16;
        drawUiText(g, "模組說明", x, y, TEXT, false);
        y += 34;
        String[] paragraphs = {
                "AFK Patrol 0.2.3",
                "用於依照設定座標執行自動巡邏。",
                "巡邏路線：西端 → 南移 → 東端 → 南移。",
                "F8 開啟介面；F9 開始；F10 停止。",
                "設定會保存於 config/afk_patrol.properties。",
                "使用前請確認伺服器規範允許自動移動。"
        };
        for (String paragraph : paragraphs) {
            y = drawWrappedText(g, paragraph, x, y, maxW, 22, MUTED) + 4;
        }
        String status = AFKPatrolClient.isActive() ? "巡邏狀態：執行中" : "巡邏狀態：停止";
        drawUiText(g, status, x, y + 4, PURPLE, false);
    }

    private int patrolRowY(Layout l, int row) {
        return l.bodyY + 66 + row * 58;
    }

    private int patrolLoopY(Layout l) {
        return l.bodyY + 258;
    }

    private void drawPatrol(GuiGraphicsExtractor g, Layout l) {
        int x = l.bodyX + 18;
        drawUiText(g, "自動巡邏與移動設定", x, l.bodyY + 16, TEXT, false);
        drawValueRow(g, l, "西端座標 X", String.format("%.0f", westX), patrolRowY(l, 0));
        drawValueRow(g, l, "東端座標 X", String.format("%.0f", eastX), patrolRowY(l, 1));
        drawValueRow(g, l, "南移時間", southSeconds + " 秒", patrolRowY(l, 2));
        String loop = AFKPatrolClient.isLoopEnabled() ? "開啟" : "關閉";
        drawUiText(g, "持續循環", x, patrolLoopY(l), MUTED, false);
        drawUiText(g, "[ " + loop + " ]", contentRight(l) - font.width("[ " + loop + " ]"),
                patrolLoopY(l), PURPLE, false);
        int noteY = l.bodyY + 306;
        drawWrappedText(g, "點擊西端或東端數值可直接輸入 X 座標；也可使用 − / + 微調。",
                x, noteY, Math.max(120, contentW(l) - 38), 21, MUTED);
        if (editingCoordinate >= 0) {
            drawUiText(g, "輸入完成按 Enter 套用；ESC 取消編輯。",
                    x, noteY + 24, PURPLE, false);
        }
        drawUiText(g, AFKPatrolClient.isActive() ? "巡邏狀態：執行中" : "巡邏狀態：尚未啟動",
                x, noteY + 68, PURPLE, false);
    }

    private void drawValueRow(GuiGraphicsExtractor g, Layout l, String label, String value, int y) {
        int x = l.bodyX + 18;
        drawUiText(g, label, x, y, MUTED, false);
        if (label.equals("西端座標 X") || label.equals("東端座標 X")) {
            int index = label.equals("西端座標 X") ? 0 : 1;
            int right = contentRight(l);
            int minusX = right - 116;
            int valueX = right - 76;
            int plusX = right - 42;
            String shown = editingCoordinate == index ? coordinateInput + "_" : value;

            drawUiText(g, "[ − ]", minusX, y, TEXT, false);
            g.fill(valueX - 3, y - 3, plusX - 3, y + 13, panelColor(ALT));
            int valueWidth = font.width(shown);
            drawUiText(g, shown, valueX + Math.max(0, (plusX - valueX - valueWidth) / 2),
                    y, editingCoordinate == index ? PURPLE : TEXT, false);
            drawUiText(g, "[ + ]", plusX, y, TEXT, false);
        } else {
            String controls = "[ − ]  " + value + "  [ + ]";
            drawUiText(g, controls, contentRight(l) - font.width(controls), y, TEXT, false);
        }
    }

    private int keyRowGap(Layout l) { return 58; }

    private int keyRowY(Layout l, int index) {
        return l.bodyY + 58 + index * keyRowGap(l);
    }

    private int keyHelpY(Layout l) {
        return l.bodyY + 244;
    }

    private void drawKeys(GuiGraphicsExtractor g, Layout l) {
        int x = l.bodyX + 18;
        int rowRight = contentRight(l);
        drawUiText(g, "快捷鍵設定", x, l.bodyY + 18, TEXT, false);
        String[] labels = {"開啟介面", "開始巡邏", "停止巡邏"};
        int[] keys = {AFKPatrolClient.getGuiKeyCode(), AFKPatrolClient.getStartKeyCode(), AFKPatrolClient.getStopKeyCode()};
        for (int i = 0; i < 3; i++) {
            int ry = keyRowY(l, i);
            g.fill(x, ry, rowRight, ry + 40, panelColor(ALT));
            drawUiText(g, labels[i], x + 10, ry + 13, MUTED, false);
            String key = waitingForKey == i ? "請按鍵..." : keyName(keys[i]);
            String keyText = "[ " + key + " ]";
            drawUiText(g, keyText, rowRight - font.width(keyText) - 10, ry + 13, PURPLE, false);
        }
        int helpY = keyHelpY(l);
        drawWrappedText(g, "點擊項目後按下新按鍵；三個快捷鍵不可重複。",
                x, helpY, Math.max(120, contentW(l) - 38), 21, MUTED);
        drawUiText(g, "[ 恢復 F8 / F9 / F10 預設值 ]", x,
                helpY + 48, PURPLE, false);
    }

    private void drawOther(GuiGraphicsExtractor g, Layout l) {
        int x = l.bodyX + 18, y = l.bodyY + 18;
        int right = contentRight(l);
        drawUiText(g, "其他設定", x, y, TEXT, false);
        drawUiText(g, "介面透明度", x, y + 45, MUTED, false);
        String value = opacity + "%";
        drawUiText(g, value, right - font.width(value), y + 45, PURPLE, false);
        int left = x, sliderRight = right, sy = y + 92;
        if (sliderRight > left) {
            g.fill(left, sy - 2, sliderRight, sy + 2, 0xFF555568);
            int knob = left + (sliderRight - left) * opacity / 100;
            if (knob > left) g.fill(left, sy - 3, knob, sy + 3, PURPLE);
            g.fill(knob - 4, sy - 7, knob + 4, sy + 7, 0xFFFFFFFF);
        }
        drawUiText(g, "0%", left, sy + 18, MUTED, false);
        drawUiText(g, "100%", sliderRight - font.width("100%"), sy + 18, MUTED, false);
        drawWrappedText(g, "0%：背景完全透明，文字與邊框仍保留。",
                x, y + 145, Math.max(120, contentW(l) - 38), 21, MUTED);
        drawWrappedText(g, "100%：背景完全不透明。拖曳滑桿即時套用。",
                x, y + 178, Math.max(120, contentW(l) - 38), 21, MUTED);
    }

    // 全介面文字統一放大並使用 Minecraft 原生粗體樣式；每段文字只繪製一次，避免重影。
    private void drawUiText(GuiGraphicsExtractor g, String value, int x, int y, int color, boolean shadow) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        // 使用原生像素倍率，避免放大字型圖集造成插值模糊。
        Component boldText = Component.literal(value).withStyle(style -> style.withBold(true));
        g.text(font, boldText, 0, 0, color, shadow);
        pose.popMatrix();
    }

    private int panelColor(int rgb) {
        // 0% = 完全不繪製面板底色；文字、選取側線及固定邊框仍正常顯示。
        if (opacity <= 0) return 0x00000000;
        int alpha = (int) Math.round(opacity * 255.0 / 100.0);
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }
    private String keyName(int key) { return switch (key) { case GLFW.GLFW_KEY_F8 -> "F8"; case GLFW.GLFW_KEY_F9 -> "F9"; case GLFW.GLFW_KEY_F10 -> "F10"; default -> key >= 32 && key <= 90 ? Character.toString((char) key) : "KEY " + key; }; }
    private boolean inside(int x, int y, int rx, int ry, int rw, int rh) { return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh; }
    private Layout layout() {
        int margin = Math.max(8, Math.min(22, Math.min(width, height) / 28));
        int top = Math.max(8, Math.min(22, height / 35));
        int footerH = Math.max(38, Math.min(46, height / 18)), bottom = height - footerH - margin;
        int frameW = width - margin * 2, headerH = Math.max(34, Math.min(40, height / 24)), gap = 10;
        int navW = Math.max(105, Math.min(154, (int) (frameW * 0.22)));
        int bodyX = margin + navW + gap, bodyW = Math.max(100, width - margin - bodyX);
        int navY = top + headerH + 10;
        int navAvailable = Math.max(128, bottom - navY - 24);
        int navRowH = Math.max(32, Math.min(52, navAvailable / 4));
        return new Layout(margin, top, width - margin, bottom, headerH, margin, navY, navW, navRowH, bodyX, navY, bodyW, margin, height - footerH - margin, width - margin * 2, footerH);
    }
    private record Layout(int left, int top, int right, int bottom, int headerH, int navX, int navY, int navW, int navRowH, int bodyX, int bodyY, int bodyW, int footerX, int footerY, int footerW, int footerH) {}
}
