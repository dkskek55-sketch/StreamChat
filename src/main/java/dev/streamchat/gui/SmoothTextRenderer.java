package dev.streamchat.gui;

import org.lwjgl.opengl.GL11;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SmoothTextRenderer {
    private static final int CACHE_LIMIT = 256;
    private static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font BOLD = new Font("SansSerif", Font.BOLD, 12);
    private static final BufferedImage MEASURE_IMAGE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static final Graphics2D MEASURE_GRAPHICS = MEASURE_IMAGE.createGraphics();
    private static final Map<String, GlyphTexture> TEXTURES =
            new LinkedHashMap<String, GlyphTexture>(CACHE_LIMIT, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, GlyphTexture> eldest) {
                    if (size() > CACHE_LIMIT) {
                        GL11.glDeleteTextures(eldest.getValue().texture);
                        return true;
                    }
                    return false;
                }
            };

    private SmoothTextRenderer() {
    }

    public static void draw(String text, float x, float y, int color, boolean bold) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String key = (bold ? "1" : "0") + text;
        GlyphTexture glyph = TEXTURES.get(key);
        if (glyph == null) {
            glyph = create(text, bold);
            TEXTURES.put(key, glyph);
        }

        float alpha = ((color >>> 24) & 0xFF) / 255.0F;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glyph.texture);
        GL11.glColor4f(((color >>> 16) & 0xFF) / 255.0F, ((color >>> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F, alpha);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0F, 0.0F);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(glyph.u, 0.0F);
        GL11.glVertex2f(x + glyph.width, y);
        GL11.glTexCoord2f(glyph.u, glyph.v);
        GL11.glVertex2f(x + glyph.width, y + glyph.height);
        GL11.glTexCoord2f(0.0F, glyph.v);
        GL11.glVertex2f(x, y + glyph.height);
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    public static int width(String text, boolean bold) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return MEASURE_GRAPHICS.getFontMetrics(bold ? BOLD : NORMAL).stringWidth(text);
    }

    public static String trim(String text, int maxWidth, boolean bold) {
        if (text == null || maxWidth <= 0) {
            return "";
        }
        if (width(text, bold) <= maxWidth) {
            return text;
        }
        String suffix = "...";
        int available = maxWidth - width(suffix, bold);
        if (available <= 0) {
            return suffix;
        }
        FontMetrics metrics = MEASURE_GRAPHICS.getFontMetrics(bold ? BOLD : NORMAL);
        int end = 0;
        int lineWidth = 0;
        while (end < text.length()) {
            int codePoint = text.codePointAt(end);
            int characterWidth = metrics.charWidth(codePoint);
            if (lineWidth + characterWidth > available) {
                break;
            }
            lineWidth += characterWidth;
            end += Character.charCount(codePoint);
        }
        return text.substring(0, end) + suffix;
    }

    private static GlyphTexture create(String text, boolean bold) {
        BufferedImage measureImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D measureGraphics = measureImage.createGraphics();
        configure(measureGraphics, bold);
        FontMetrics metrics = measureGraphics.getFontMetrics();
        int width = Math.max(1, metrics.stringWidth(text) + 2);
        int height = Math.max(1, metrics.getHeight() + 2);
        int ascent = metrics.getAscent() + 1;
        measureGraphics.dispose();

        int textureWidth = nextPowerOfTwo(width);
        int textureHeight = nextPowerOfTwo(height);
        BufferedImage image = new BufferedImage(textureWidth, textureHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        configure(graphics, bold);
        graphics.setColor(java.awt.Color.WHITE);
        graphics.drawString(text, 1, ascent);
        graphics.dispose();

        int[] pixels = image.getRGB(0, 0, textureWidth, textureHeight, null, 0, textureWidth);
        ByteBuffer data = ByteBuffer.allocateDirect(textureWidth * textureHeight * 4);
        for (int pixel : pixels) {
            data.put((byte) ((pixel >>> 16) & 0xFF));
            data.put((byte) ((pixel >>> 8) & 0xFF));
            data.put((byte) (pixel & 0xFF));
            data.put((byte) ((pixel >>> 24) & 0xFF));
        }
        data.flip();

        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, textureWidth, textureHeight,
                0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
        return new GlyphTexture(texture, width, height,
                (float) width / textureWidth, (float) height / textureHeight);
    }

    private static void configure(Graphics2D graphics, boolean bold) {
        graphics.setFont(bold ? BOLD : NORMAL);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private static int nextPowerOfTwo(int value) {
        int result = 1;
        while (result < value) {
            result <<= 1;
        }
        return result;
    }

    private static final class GlyphTexture {
        private final int texture;
        private final int width;
        private final int height;
        private final float u;
        private final float v;

        private GlyphTexture(int texture, int width, int height, float u, float v) {
            this.texture = texture;
            this.width = width;
            this.height = height;
            this.u = u;
            this.v = v;
        }
    }
}
