package com.myvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/** Przesuwalne elementy HUD. Polozenie to srodek elementu jako ulamek ekranu. */
public final class Hud {
    public enum Elem {
        INFO("Panel FPS/ping/pozycja"), KEYS("Klawisze WASD"), TARGET("Cel"),
        ARMOR("Pancerz"), ITEMS("Przedmioty"), COMBO("Combo");

        public final String label;
        Elem(String label) { this.label = label; }
    }

    private static final String SAMPLE_INFO = "144 FPS  |  23 ms  |  8 CPS  |  120 64 -35";

    private Hud() {}

    public static Config.Pos pos(Elem e) {
        Config c = Config.get();
        switch (e) {
            case INFO: return c.infoPos;
            case KEYS: return c.keysPos;
            case TARGET: return c.targetPos;
            case ARMOR: return c.armorPos;
            case ITEMS: return c.itemsPos;
            default: return c.comboPos;
        }
    }

    public static boolean enabled(Elem e) {
        Config c = Config.get();
        switch (e) {
            case INFO: return c.infoHud;
            case KEYS: return c.keystrokes;
            case TARGET: return c.targetHud;
            case ARMOR: return c.armorHud;
            case ITEMS: return c.itemsHud;
            default: return c.combo;
        }
    }

    private static boolean visible(Elem e) {
        if (!enabled(e)) return false;
        if (e == Elem.TARGET) return Effects.hasTarget();
        if (e == Elem.COMBO) return Effects.combo() >= 2;
        return true;
    }

    public static int[] size(Elem e, MinecraftClient mc) {
        switch (e) {
            case INFO: {
                int tw = Effects.infoText().isEmpty()
                        ? mc.textRenderer.getWidth(SAMPLE_INFO) : Effects.infoWidth();
                return new int[]{tw + 20, 18};
            }
            case KEYS: return new int[]{56, 37};
            case TARGET: return new int[]{112, 30};
            case ARMOR: return new int[]{4 * 19 + 2, 22};
            case ITEMS: return new int[]{3 * 32, 20};
            default: return new int[]{mc.textRenderer.getWidth("x00 COMBO"), 10};
        }
    }

    /** {x, y, w, h} lewy gorny rog, przyciety do ekranu. */
    public static int[] rect(Elem e, MinecraftClient mc, int sw, int sh) {
        int[] s = size(e, mc);
        Config.Pos p = pos(e);
        int x = Math.round(p.x * sw - s[0] / 2f);
        int y = Math.round(p.y * sh - s[1] / 2f);
        x = Math.max(0, Math.min(sw - s[0], x));
        y = Math.max(0, Math.min(sh - s[1], y));
        return new int[]{x, y, s[0], s[1]};
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        for (Elem e : Elem.values()) {
            if (!visible(e)) continue;
            int[] r = rect(e, mc, sw, sh);
            draw(e, ctx, mc, r[0], r[1], r[2], r[3], false);
        }
    }

    public static void draw(Elem e, DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h,
                            boolean preview) {
        switch (e) {
            case INFO: drawInfo(ctx, mc, x, y, w, h); break;
            case KEYS: drawKeys(ctx, mc, x, y); break;
            case TARGET: drawTarget(ctx, mc, x, y, w, h); break;
            case ARMOR: drawArmor(ctx, mc, x, y); break;
            case ITEMS: drawItems(ctx, mc, x, y); break;
            default: drawCombo(ctx, mc, x, y); break;
        }
    }

    // ---------------------------------------------------------------- elementy

    private static void drawInfo(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h) {
        roundedFill(ctx, x - 1, y - 1, w + 2, h + 2, 8, Effects.argb(Effects.PURPLE, 0.55f));
        roundedFill(ctx, x, y, w, h, 7, Effects.argb(0x150B26, 0.85f));
        String t = Effects.infoText().isEmpty() ? SAMPLE_INFO : Effects.infoText();
        ctx.drawTextWithShadow(mc.textRenderer, t, x + 10, y + (h - 8) / 2, Effects.argb(Effects.PURPLE_LIGHT, 1f));
    }

    private static void drawKeys(DrawContext ctx, MinecraftClient mc, int x, int y) {
        int s = 18, g = 1;
        drawKey(ctx, mc, mc.options.forwardKey, "W", x + s + g, y, s);
        drawKey(ctx, mc, mc.options.leftKey, "A", x, y + s + g, s);
        drawKey(ctx, mc, mc.options.backKey, "S", x + s + g, y + s + g, s);
        drawKey(ctx, mc, mc.options.rightKey, "D", x + (s + g) * 2, y + s + g, s);
    }

    private static void drawKey(DrawContext ctx, MinecraftClient mc, KeyBinding key, String label,
                                int x, int y, int s) {
        boolean down = key.isPressed();
        ctx.fill(x, y, x + s, y + s, down ? Effects.argb(Effects.PURPLE, 0.85f) : Effects.argb(0x150B26, 0.7f));
        ctx.drawBorder(x, y, s, s, Effects.argb(down ? Effects.PURPLE_LIGHT : Effects.PURPLE_DEEP, 1f));
        int tx = x + (s - mc.textRenderer.getWidth(label)) / 2;
        ctx.drawTextWithShadow(mc.textRenderer, label, tx, y + (s - 8) / 2, 0xFFFFFFFF);
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h) {
        LivingEntity t = Effects.target();
        String name = "Gracz";
        float hp = 14f, max = 20f;
        if (t != null) {
            name = t.getName().getString();
            hp = Math.max(0f, t.getHealth());
            max = Math.max(1f, t.getMaxHealth());
        }
        ctx.fill(x, y, x + w, y + h, Effects.argb(0x150B26, 0.85f));
        ctx.fill(x, y, x + 2, y + h, Effects.argb(Effects.PURPLE, 1f));
        TextRenderer tr = mc.textRenderer;
        if (name.length() > 16) name = name.substring(0, 16);
        ctx.drawTextWithShadow(tr, name, x + 8, y + 4, 0xFFEDE4FB);
        String hpText = Math.round(hp) + "/" + Math.round(max);
        ctx.drawTextWithShadow(tr, hpText, x + w - 6 - tr.getWidth(hpText), y + 4,
                Effects.argb(Effects.PURPLE_LIGHT, 1f));
        int bx = x + 8, by = y + 18, bw = w - 14;
        ctx.fill(bx, by, bx + bw, by + 5, 0xFF3A2A52);
        ctx.fill(bx, by, bx + Math.round(bw * Math.min(1f, hp / max)), by + 5, Effects.argb(Effects.PURPLE, 1f));
    }

    private static void drawArmor(DrawContext ctx, MinecraftClient mc, int x, int y) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ctx.fill(x, y, x + 4 * 19 + 2, y + 22, Effects.argb(0x150B26, 0.6f));
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getEquippedStack(slots[i]);
            if (s.isEmpty()) continue;
            ctx.drawItem(s, x + 2 + i * 19, y + 3);
            ctx.drawStackOverlay(mc.textRenderer, s, x + 2 + i * 19, y + 3);
        }
    }

    private static void drawItems(DrawContext ctx, MinecraftClient mc, int x, int y) {
        ctx.fill(x, y, x + 3 * 32, y + 20, Effects.argb(0x150B26, 0.6f));
        for (int i = 0; i < 3; i++) {
            int ix = x + 2 + i * 32;
            ctx.drawItem(Effects.stack(i), ix, y + 2);
            String n = String.valueOf(Effects.count(i));
            ctx.drawTextWithShadow(mc.textRenderer, n, ix + 18, y + 6,
                    Effects.count(i) > 0 ? Effects.argb(Effects.PURPLE_LIGHT, 1f) : 0xFF888888);
        }
    }

    private static void drawCombo(DrawContext ctx, MinecraftClient mc, int x, int y) {
        int c = Math.max(2, Effects.combo());
        ctx.drawTextWithShadow(mc.textRenderer, "x" + c + " COMBO", x, y, Effects.argb(Effects.PURPLE_LIGHT, 1f));
    }

    /** Prostokat z zaokraglonymi rogami. */
    public static void roundedFill(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) {
                double dy = r - row - 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            } else if (row >= h - r) {
                double dy = row - (h - r) + 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            }
            ctx.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }
}
