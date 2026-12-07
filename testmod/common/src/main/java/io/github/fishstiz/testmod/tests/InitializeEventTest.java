package io.github.fishstiz.testmod.tests;

import io.github.fishstiz.fidgetz.v0.gui.components.FZButton;
import io.github.fishstiz.fidgetz.v0.gui.state.FZMutableRef;
import io.github.fishstiz.packed_packs.api.PackedPacksApi;
import io.github.fishstiz.packed_packs.api.context.ScreenContext;
import io.github.fishstiz.packed_packs.api.events.InitializeEvent;
import io.github.fishstiz.packed_packs.api.events.InitializeLayoutEvent;
import io.github.fishstiz.testmod.TestFeature;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public class InitializeEventTest {
    public static void initialize(PackedPacksApi api, List<Identifier> dependencies) {
        TestFeature feature = TestFeature.builder(api.preferences(), "init_event", "Initialize Event")
                .after(dependencies)
                .rebuildOnChange()
                .register(api.eventBus());

        api.eventBus().register(
                InitializeEvent.Pre.class,
                feature.id(),
                dependencies,
                initEvent -> {
                    initEvent.firstInit(eventBus -> {
                        FZMutableRef<Integer> state = new FZMutableRef<>(0);

                        eventBus.register(InitializeLayoutEvent.class, feature.id(), event -> {
                            if (feature.isEnabled()) {
                                event.addAfterTitle(FZButton.bind("count", state.map(value -> FZButton.builder()
                                        .message(Component.literal("screen: " + value))
                                        .smallWidth()
                                        .onPress(() -> state.set(prev -> prev + 1))
                                        .toProps()))
                                );
                            }
                        });

                        eventBus.register(InitializeEvent.Post.class, feature.id(), event -> {
                            if (feature.isEnabled()) {
                                ScreenContext ctx = event.screenContext();
                                ctx.addRenderableOnly((graphics) ->
                                        graphics.text(
                                                ctx.getMinecraft().font,
                                                Component.literal("screen: " + state.value()),
                                                0,
                                                0,
                                                0xFFFFFFFF
                                        )
                                );
                            }
                        });
                    });

                    if (feature.isEnabled()) {
                        FZMutableRef<Integer> initState = new FZMutableRef<>(0);

                        initEvent.eventBus().register(InitializeLayoutEvent.class, feature.id(), event -> {
                            event.addAfterTitle(FZButton.bind("count", initState.map(value -> FZButton.builder()
                                    .message(Component.literal("init: " + value))
                                    .smallWidth()
                                    .onPress(() -> initState.set(prev -> prev + 1))
                                    .toProps()))
                            );
                        });

                        initEvent.afterInit(event -> {
                            ScreenContext ctx = event.screenContext();
                            ctx.addRenderableOnly((graphics) ->
                                    graphics.text(
                                            ctx.getMinecraft().font,
                                            Component.literal("init: " + initState.value()),
                                            0,
                                            ctx.getMinecraft().font.lineHeight,
                                            0xFFFFFFFF
                                    )
                            );
                        });
                    }
                }
        );

        dependencies.add(feature.id());
    }

    private InitializeEventTest() {
    }
}
