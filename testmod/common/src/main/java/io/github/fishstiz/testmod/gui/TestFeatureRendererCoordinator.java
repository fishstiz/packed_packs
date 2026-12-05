package io.github.fishstiz.testmod.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class TestFeatureRendererCoordinator implements Renderable {
    private final List<TestFeatureRenderer> renderers = new ArrayList<>();

    public TestFeatureRendererCoordinator add(TestFeatureRenderer renderer) {
        renderers.add(renderer);
        return this;
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor guiGraphics) {
        int y = 0;

        for (TestFeatureRenderer renderer : renderers) {
            y = renderer.render(guiGraphics, guiGraphics.mouseX(), guiGraphics.mouseY(), y, guiGraphics.partialTicks());
        }
    }
}
