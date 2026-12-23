package com.example.d20.client;

import net.minecraft.client.resource.language.I18n;
import com.example.d20.core.Canvas;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Canvas поверх DrawContext. */
final class MinecraftCanvas implements Canvas {

    private final DrawContext context;
    private final TextRenderer font;

    MinecraftCanvas(DrawContext context, TextRenderer font) {
        this.context = context;
        this.font = font;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        context.fill(x1, y1, x2, y2, color);
    }

    @Override
    public void triangle(float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        // Слой GUI рисует четырёхугольники и отсекает обратную сторону: выравниваем обход
        if ((x2 - x1) * (y3 - y1) - (y2 - y1) * (x3 - x1) > 0) {
            float tx = x2, ty = y2;
            x2 = x3;
            y2 = y3;
            x3 = tx;
            y3 = ty;
        }
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        VertexConsumer buffer = context.getVertexConsumers().getBuffer(RenderLayer.getGui());
        buffer.vertex(matrix, x1, y1, 0).color(color);
        buffer.vertex(matrix, x2, y2, 0).color(color);
        buffer.vertex(matrix, x3, y3, 0).color(color);
        buffer.vertex(matrix, x3, y3, 0).color(color);
        context.draw();
    }

    @Override
    public void text(String text, float cx, float y, int color, float scale) {
        context.getMatrices().push();
        context.getMatrices().translate(cx, y, 0);
        context.getMatrices().scale(scale, scale, 1);
        context.drawText(font, text, -font.getWidth(text) / 2, 0, color, true);
        context.getMatrices().pop();
    }

    @Override
    public String tr(String key, Object... args) {
        return I18n.translate(key, args);
    }

    @Override
    public int textWidth(String text) {
        return font.getWidth(text);
    }
}
