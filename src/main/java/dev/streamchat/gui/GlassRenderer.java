package dev.streamchat.gui;

import org.lwjgl.opengl.GL11;

public final class GlassRenderer {
    private GlassRenderer() {
    }

    public static void drawRoundedRect(float x, float y, float width, float height, float radius, int color) {
        drawShape(x, y, width, height, radius, color, false, 1.0F);
    }

    public static void drawRoundedOutline(float x, float y, float width, float height,
                                          float radius, int color, float lineWidth) {
        drawShape(x, y, width, height, radius, color, true, lineWidth);
    }

    public static void drawGlow(float x, float y, float width, float height, float radius, int color) {
        int alpha = (color >>> 24) & 0xFF;
        drawRoundedOutline(x - 2.0F, y - 2.0F, width + 4.0F, height + 4.0F,
                radius + 2.0F, withAlpha(color, alpha / 10), 5.0F);
        drawRoundedOutline(x - 1.0F, y - 1.0F, width + 2.0F, height + 2.0F,
                radius + 1.0F, withAlpha(color, alpha / 4), 3.0F);
        drawRoundedOutline(x, y, width, height, radius, withAlpha(color, alpha * 4 / 5), 1.0F);
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    public static void drawColorSquare(float x, float y, float width, float height, float hue) {
        int hueColor = java.awt.Color.HSBtoRGB(hue, 1.0F, 1.0F);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBegin(GL11.GL_QUADS);
        colorVertex(0xFFFFFFFF, x, y);
        colorVertex(hueColor, x + width, y);
        colorVertex(hueColor, x + width, y + height);
        colorVertex(0xFFFFFFFF, x, y + height);
        GL11.glEnd();

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.0F);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + width, y);
        GL11.glColor4f(0.0F, 0.0F, 0.0F, 1.0F);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x, y + height);
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    public static void drawHueBar(float x, float y, float width, float height) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBegin(GL11.GL_QUADS);
        for (int step = 0; step < 6; step++) {
            float left = x + width * step / 6.0F;
            float right = x + width * (step + 1) / 6.0F;
            colorVertex(java.awt.Color.HSBtoRGB(step / 6.0F, 1.0F, 1.0F), left, y);
            colorVertex(java.awt.Color.HSBtoRGB((step + 1) / 6.0F, 1.0F, 1.0F), right, y);
            colorVertex(java.awt.Color.HSBtoRGB((step + 1) / 6.0F, 1.0F, 1.0F), right, y + height);
            colorVertex(java.awt.Color.HSBtoRGB(step / 6.0F, 1.0F, 1.0F), left, y + height);
        }
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    private static void colorVertex(int color, float x, float y) {
        GL11.glColor4f(((color >>> 16) & 0xFF) / 255.0F, ((color >>> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F, ((color >>> 24) & 0xFF) / 255.0F);
        GL11.glVertex2f(x, y);
    }

    private static void drawShape(float x, float y, float width, float height,
                                  float radius, int color, boolean outline, float lineWidth) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        float alpha = ((color >>> 24) & 0xFF) / 255.0F;
        float red = ((color >>> 16) & 0xFF) / 255.0F;
        float green = ((color >>> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT | GL11.GL_HINT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glColor4f(red, green, blue, alpha);
        if (outline) {
            GL11.glLineWidth(lineWidth);
            GL11.glBegin(GL11.GL_LINE_LOOP);
            addCorners(x, y, width, height, r);
            GL11.glEnd();
        } else {
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(x + width / 2.0F, y + height / 2.0F);
            addCorners(x, y, width, height, r);
            GL11.glVertex2d(x + r, y);
            GL11.glEnd();
        }
        GL11.glPopAttrib();
    }

    private static void addCorners(float x, float y, float width, float height, float radius) {
        float[] centersX = {x + width - radius, x + width - radius, x + radius, x + radius};
        float[] centersY = {y + radius, y + height - radius, y + height - radius, y + radius};
        float[] starts = {-90.0F, 0.0F, 90.0F, 180.0F};
        for (int corner = 0; corner < 4; corner++) {
            for (int step = 0; step <= 6; step++) {
                double angle = Math.toRadians(starts[corner] + step * 15.0F);
                GL11.glVertex2d(centersX[corner] + Math.cos(angle) * radius,
                        centersY[corner] + Math.sin(angle) * radius);
            }
        }
    }
}
