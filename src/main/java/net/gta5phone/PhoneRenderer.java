package net.gta5phone;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

public final class PhoneRenderer {
    private static final Identifier TELEGRAM_IMAGE = Identifier.of(
            Gta5PhoneClient.MOD_ID, "textures/gui/telegram_image.png"
    );
    // Exact original dimensions of the embedded Telegram screenshot
    private static final int TELEGRAM_IMG_W = 367;
    private static final int TELEGRAM_IMG_H = 472;

    private PhoneRenderer() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        PhoneState.update();
        if (!PhoneState.shouldRender()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }

        TextRenderer tr = client.textRenderer;
        int winW = context.getScaledWindowWidth();
        int winH = context.getScaledWindowHeight();

        // Responsive smartphone size that fits cleanly in the bottom-right corner
        int phoneH = Math.min(238, Math.max(156, winH - 34));
        int phoneW = Math.round(phoneH * 0.525f);

        int marginX = 14;
        int marginY = 12;

        float slide = PhoneState.getSlideEased();
        int baseX = winW - phoneW - marginX;
        int baseY = winH - phoneH - marginY;
        int offsetY = Math.round((1.0f - slide) * (phoneH + marginY + 24));

        int px = baseX;
        int py = baseY + offsetY;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Soft drop shadow behind chassis
        fillRounded(context, px + 3, py + 4, phoneW, phoneH, 11, 0x55000000);
        fillRounded(context, px + 1, py + 2, phoneW + 1, phoneH + 1, 11, 0x44000000);

        // Side physical buttons (volume & power)
        context.fill(px - 2, py + 34, px, py + 48, 0xFF394252);
        context.fill(px - 2, py + 53, px, py + 67, 0xFF394252);
        context.fill(px + phoneW, py + 44, px + phoneW + 2, py + 64, 0xFF394252);

        // Outer metallic titanium frame
        fillRounded(context, px, py, phoneW, phoneH, 10, 0xFF2B3240);
        // Inner dark glass bezel
        fillRounded(context, px + 1, py + 1, phoneW - 2, phoneH - 2, 9, 0xFF0C0F14);
        // Subtle top rim highlight
        context.fill(px + 10, py + 1, px + phoneW - 10, py + 2, 0x33FFFFFF);

        // Inner screen bounds
        int bezelSide = 4;
        int bezelTop = 10;
        int bezelBottom = 8;
        int sx = px + bezelSide;
        int sy = py + bezelTop;
        int sw = phoneW - bezelSide * 2;
        int sh = phoneH - bezelTop - bezelBottom;

        // Speaker slit and front camera lens on top bezel
        int speakerW = Math.max(18, phoneW / 4);
        int speakerX = px + (phoneW - speakerW) / 2;
        context.fill(speakerX, py + 4, speakerX + speakerW, py + 6, 0xFF2A313D);
        int camX = speakerX + speakerW + 5;
        context.fill(camX, py + 4, camX + 2, py + 6, 0xFF1D4ED8);

        // Screen background wallpaper (GTA 5 midnight-sunset gradient)
        context.enableScissor(sx, sy, sx + sw, sy + sh);
        context.fillGradient(sx, sy, sx + sw, sy + sh, 0xFF0B192C, 0xFF1A2942);
        // Subtle bottom glow
        context.fillGradient(sx, sy + sh / 2, sx + sw, sy + sh, 0x001E3A5F, 0x662AABEE);
        // Decorative diagonal light band
        context.fillGradient(sx, sy + 20, sx + sw, sy + 64, 0x18FFFFFF, 0x00FFFFFF);

        // Status bar (time, signal bars, battery)
        int statusH = 13;
        renderStatusBar(context, tr, client, sx, sy, sw, statusH);

        // Content area below status bar
        int cx = sx;
        int cy = sy + statusH;
        int cw = sw;
        int ch = sh - statusH - 7;

        float appEase = PhoneState.getAppOpenEased();
        PhoneApp renderedApp = PhoneState.getRenderedApp();

        // Home screen (slides subtly back/left as an app opens)
        if (appEase < 0.999f) {
            int homeShiftX = -Math.round(appEase * cw * 0.22f);
            renderHomeScreen(context, tr, client, cx + homeShiftX, cy, cw, ch);
        }

        // Active / transitioning app view
        if (renderedApp != null && appEase > 0.001f) {
            int appShiftY = Math.round((1.0f - appEase) * (ch + 16));
            renderAppScreen(context, tr, renderedApp, cx, cy + appShiftY, cw, ch + 7);
        }

        // Bottom gesture indicator pill (home bar)
        int barW = Math.max(26, sw / 3);
        int barX = sx + (sw - barW) / 2;
        int barY = sy + sh - 4;
        int barColor = (renderedApp != null && appEase > 0.5f) ? 0xCCFFFFFF : 0x99FFFFFF;
        context.fill(barX, barY, barX + barW, barY + 2, barColor);

        context.disableScissor();

        // Clean up GL state
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
    }

    private static void renderStatusBar(DrawContext context, TextRenderer tr, MinecraftClient client,
                                        int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, 0x44000000);

        String timeText = formatGameTime(client);
        drawScaledText(context, tr, timeText, x + 5, y + 3, 0.72f, 0xFFF1F5F9, false);

        // Battery icon (far right)
        int batW = 11;
        int batH = 6;
        int batX = x + w - batW - 6;
        int batY = y + 3;
        context.fill(batX, batY, batX + batW, batY + batH, 0xCCCBD5E1);
        context.fill(batX + 1, batY + 1, batX + batW - 1, batY + batH - 1, 0xFF0F172A);
        context.fill(batX + 2, batY + 2, batX + batW - 3, batY + batH - 2, 0xFF22C55E);
        // Battery cap tip
        context.fill(batX + batW, batY + 2, batX + batW + 1, batY + batH - 2, 0xCCCBD5E1);

        // Signal strength bars (to the left of battery)
        int sigRight = batX - 4;
        for (int i = 0; i < 4; i++) {
            int barH = 2 + i;
            int bx = sigRight - (3 - i) * 3 - 2;
            int by = y + 9 - barH;
            context.fill(bx, by, bx + 2, y + 9, i < 4 ? 0xFFF8FAFC : 0x66FFFFFF);
        }
    }

    private static void renderHomeScreen(DrawContext context, TextRenderer tr, MinecraftClient client,
                                         int x, int y, int w, int h) {
        // Big GTA 5-style clock widget
        String timeStr = formatGameTime(client);
        drawCenteredScaledText(context, tr, timeStr, x + w / 2.0f, y + 10, 1.55f, 0xFFFFFFFF, true);

        long day = (client.world != null) ? (client.world.getTimeOfDay() / 24000L) + 1 : 1;
        drawCenteredScaledText(context, tr, "iFruit  •  День " + day, x + w / 2.0f, y + 27, 0.65f, 0xFF94A3B8, false);

        // Subtle divider line
        context.fill(x + 14, y + 38, x + w - 14, y + 39, 0x22FFFFFF);

        // 2 App icons side-by-side
        PhoneApp[] apps = PhoneApp.values();
        int iconSize = Math.min(36, Math.max(26, (w - 30) / 2));
        int gap = Math.max(10, (w - iconSize * 2) / 3);
        int rowY = y + Math.max(48, (h - iconSize - 38) / 2 + 12);

        float pulse = 0.5f + 0.5f * (float) Math.sin(PhoneState.getTimeSeconds() * 5.0f);

        for (int i = 0; i < apps.length; i++) {
            PhoneApp app = apps[i];
            boolean selected = (i == PhoneState.getSelectedIndex());
            float scale = PhoneState.getIconScale(i);

            int cellX = x + gap + i * (iconSize + gap);
            float centerX = cellX + iconSize / 2.0f;
            float centerY = rowY + iconSize / 2.0f;

            MatrixStack matrices = context.getMatrices();
            matrices.push();
            matrices.translate(centerX, centerY, 0.0f);
            matrices.scale(scale, scale, 1.0f);

            int half = iconSize / 2;

            // Selection glow ring around focused app
            if (selected) {
                int glowAlpha = Math.round(90 + pulse * 85);
                int accentRgb = app.getAccentColor() & 0x00FFFFFF;
                int glowColor = (glowAlpha << 24) | accentRgb;
                fillRounded(context, -half - 3, -half - 3, iconSize + 6, iconSize + 6, 8, glowColor);
                fillRounded(context, -half - 1, -half - 1, iconSize + 2, iconSize + 2, 7, 0xFFFFFFFF);
            }

            // Crisp icon texture (256x256 PNG scaled cleanly)
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, selected ? 1.0f : 0.86f);
            context.drawTexture(
                    app.getIcon(),
                    -half, -half,
                    iconSize, iconSize,
                    0.0f, 0.0f,
                    256, 256,
                    256, 256
            );
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            matrices.pop();

            // Label underneath each icon
            int labelColor = selected ? 0xFFFFFFFF : 0xFFCBD5E1;
            drawCenteredScaledText(context, tr, app.getTitle(), centerX, rowY + iconSize + 7, 0.68f, labelColor, true);
        }

        // Selected app preview pill
        PhoneApp focused = apps[PhoneState.getSelectedIndex()];
        int pillW = w - 20;
        int pillX = x + 10;
        int pillY = y + h - 35;
        fillRounded(context, pillX, pillY, pillW, 13, 4, 0x660F172A);
        String openHint = "Enter — открыть " + focused.getTitle();
        drawCenteredScaledText(context, tr, openHint, x + w / 2.0f, pillY + 3.5f, 0.58f, 0xFFE2E8F0, false);

        // Compact control hints at the bottom
        drawCenteredScaledText(context, tr, "← → Выбор   •   Esc/Caps Закр.", x + w / 2.0f, y + h - 16, 0.54f, 0xFF94A3B8, false);
    }

    private static void renderAppScreen(DrawContext context, TextRenderer tr, PhoneApp app,
                                        int x, int y, int w, int h) {
        if (app == PhoneApp.TELEGRAM) {
            renderTelegramApp(context, tr, x, y, w, h);
        } else {
            renderRacesApp(context, tr, x, y, w, h);
        }
    }

    private static void renderTelegramApp(DrawContext context, TextRenderer tr,
                                          int x, int y, int w, int h) {
        // Dark Telegram UI background
        context.fill(x, y, x + w, y + h, 0xFF0E1621);

        // Telegram Header Bar
        int headerH = 20;
        context.fill(x, y, x + w, y + headerH, 0xFF17212B);
        context.fill(x, y + headerH - 1, x + w, y + headerH, 0xFF2AABEE);

        // Back button chip
        fillRounded(context, x + 3, y + 4, 31, 12, 3, 0x332AABEE);
        drawScaledText(context, tr, "‹ Назад", x + 6, y + 7, 0.58f, 0xFF7DD3FC, false);

        // Mini Telegram icon + title
        context.drawTexture(
                PhoneApp.TELEGRAM.getIcon(),
                x + 38, y + 4,
                12, 12,
                0.0f, 0.0f,
                256, 256,
                256, 256
        );
        drawScaledText(context, tr, "Telegram", x + 53, y + 7, 0.72f, 0xFFFFFFFF, true);

        // Footer bar
        int footerH = 15;
        int bodyX = x + 3;
        int bodyY = y + headerH + 3;
        int bodyW = w - 6;
        int bodyH = h - headerH - footerH - 6;

        // Subtle card background behind image
        fillRounded(context, bodyX, bodyY, bodyW, bodyH, 4, 0xFF17212B);

        // Fit-contain the attached Telegram screenshot proportionally with zero distortion
        float imgAspect = (float) TELEGRAM_IMG_W / (float) TELEGRAM_IMG_H;
        float boxAspect = (float) bodyW / (float) bodyH;

        int drawW;
        int drawH;
        if (imgAspect > boxAspect) {
            drawW = bodyW - 2;
            drawH = Math.round(drawW / imgAspect);
        } else {
            drawH = bodyH - 2;
            drawW = Math.round(drawH * imgAspect);
        }
        int drawX = bodyX + (bodyW - drawW) / 2;
        int drawY = bodyY + (bodyH - drawH) / 2;

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        context.drawTexture(
                TELEGRAM_IMAGE,
                drawX, drawY,
                drawW, drawH,
                0.0f, 0.0f,
                TELEGRAM_IMG_W, TELEGRAM_IMG_H,
                TELEGRAM_IMG_W, TELEGRAM_IMG_H
        );

        // Footer hint
        context.fill(x, y + h - footerH, x + w, y + h, 0xFF17212B);
        drawCenteredScaledText(context, tr, "Backspace / Esc — назад", x + w / 2.0f, y + h - 11, 0.56f, 0xFF94A3B8, false);
    }

    private static void renderRacesApp(DrawContext context, TextRenderer tr,
                                       int x, int y, int w, int h) {
        // Dark motorsport background
        context.fillGradient(x, y, x + w, y + h, 0xFF16181F, 0xFF0D0F14);

        // Header bar
        int headerH = 20;
        context.fill(x, y, x + w, y + headerH, 0xFF1E222B);
        context.fill(x, y + headerH - 1, x + w, y + headerH, 0xFFFFB703);

        // Back button chip
        fillRounded(context, x + 3, y + 4, 31, 12, 3, 0x33FFB703);
        drawScaledText(context, tr, "‹ Назад", x + 6, y + 7, 0.58f, 0xFFFDE68A, false);

        drawScaledText(context, tr, "Гонки", x + 44, y + 7, 0.75f, 0xFFFFFFFF, true);

        // Centered icon
        int iconSize = Math.min(44, Math.max(32, w / 2 - 12));
        int iconX = x + (w - iconSize) / 2;
        int iconY = y + headerH + 18;
        context.drawTexture(
                PhoneApp.RACES.getIcon(),
                iconX, iconY,
                iconSize, iconSize,
                0.0f, 0.0f,
                256, 256,
                256, 256
        );

        // Title & status badge
        int textY = iconY + iconSize + 10;
        drawCenteredScaledText(context, tr, "Приглашение", x + w / 2.0f, textY, 0.85f, 0xFFFFFFFF, true);
        drawCenteredScaledText(context, tr, "на гонки", x + w / 2.0f, textY + 10, 0.85f, 0xFFFFFFFF, true);

        int badgeW = Math.min(w - 22, 66);
        int badgeX = x + (w - badgeW) / 2;
        int badgeY = textY + 23;
        fillRounded(context, badgeX, badgeY, badgeW, 12, 5, 0x44FFB703);
        drawCenteredScaledText(context, tr, "В разработке", x + w / 2.0f, badgeY + 3.2f, 0.60f, 0xFFFCD34D, false);

        // Wrapped description
        float descScale = 0.60f;
        int maxLineW = Math.round((w - 18) / descScale);
        List<OrderedText> lines = tr.wrapLines(
                Text.literal("Скоро здесь появятся приглашения на гонки и заезды по серверу."),
                maxLineW
        );
        int ly = badgeY + 20;
        for (OrderedText line : lines) {
            MatrixStack m = context.getMatrices();
            m.push();
            m.translate(x + w / 2.0f, ly, 0.0f);
            m.scale(descScale, descScale, 1.0f);
            int lw = tr.getWidth(line);
            context.drawText(tr, line, -lw / 2, 0, 0xFFCBD5E1, false);
            m.pop();
            ly += 8;
        }

        // Footer hint
        int footerH = 15;
        context.fill(x, y + h - footerH, x + w, y + h, 0xFF1E222B);
        drawCenteredScaledText(context, tr, "Backspace / Esc — назад", x + w / 2.0f, y + h - 11, 0.56f, 0xFF94A3B8, false);
    }

    private static String formatGameTime(MinecraftClient client) {
        if (client.world == null) {
            return "12:00";
        }
        long ticks = client.world.getTimeOfDay() % 24000L;
        if (ticks < 0) {
            ticks += 24000L;
        }
        int totalMinutes = (int) ((ticks * 1440L) / 24000L);
        int hours = (totalMinutes / 60 + 6) % 24;
        int minutes = totalMinutes % 60;
        return String.format("%02d:%02d", hours, minutes);
    }

    private static void drawScaledText(DrawContext context, TextRenderer tr, String text,
                                       float x, float y, float scale, int color, boolean shadow) {
        MatrixStack m = context.getMatrices();
        m.push();
        m.translate(x, y, 0.0f);
        m.scale(scale, scale, 1.0f);
        context.drawText(tr, text, 0, 0, color, shadow);
        m.pop();
    }

    private static void drawCenteredScaledText(DrawContext context, TextRenderer tr, String text,
                                               float centerX, float y, float scale, int color, boolean shadow) {
        MatrixStack m = context.getMatrices();
        m.push();
        m.translate(centerX, y, 0.0f);
        m.scale(scale, scale, 1.0f);
        int tw = tr.getWidth(text);
        context.drawText(tr, text, -tw / 2, 0, color, shadow);
        m.pop();
    }

    /**
     * Draws a clean rounded rectangle using pure DrawContext fills (zero external shaders).
     */
    private static void fillRounded(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        int r = Math.min(radius, Math.min(w, h) / 2);
        if (r <= 0) {
            context.fill(x, y, x + w, y + h, color);
            return;
        }
        // Center body
        context.fill(x + r, y, x + w - r, y + h, color);
        context.fill(x, y + r, x + r, y + h - r, color);
        context.fill(x + w - r, y + r, x + w, y + h - r, color);

        // Rounded corners via scanlines
        for (int dy = 0; dy < r; dy++) {
            float ny = (r - dy - 0.5f) / r;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0f, 1.0f - ny * ny)) * r);
            // Top-left & top-right
            context.fill(x + dx, y + dy, x + r, y + dy + 1, color);
            context.fill(x + w - r, y + dy, x + w - dx, y + dy + 1, color);
            // Bottom-left & bottom-right
            context.fill(x + dx, y + h - dy - 1, x + r, y + h - dy, color);
            context.fill(x + w - r, y + h - dy - 1, x + w - dx, y + h - dy, color);
        }
    }
}
