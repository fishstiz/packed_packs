package io.github.fishstiz.packed_packs.impl;

import io.github.fishstiz.packed_packs.PackedPacks;
import io.github.fishstiz.packed_packs.api.*;
import io.github.fishstiz.packed_packs.platform.Services;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Consumer;

public final class PackedPacksApiImpl implements PackedPacksApi {
    private final EventBus eventBus;
    private final PreferenceRegistryImpl preferenceRegistry = new PreferenceRegistryImpl();

    private PackedPacksApiImpl(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    public static PackedPacksApiImpl getInstance() {
        return Holder.INSTANCE;
    }

    @Override
    public PreferenceRegistryImpl preferences() {
        return this.preferenceRegistry;
    }

    @Override
    public EventBus eventBus() {
        return this.eventBus;
    }

    private static final class Holder {
        private static final PackedPacksApiImpl INSTANCE;

        private Holder() {
        }

        static {
            ScopedEventBusImpl<Event> eventBus = new ScopedEventBusImpl<>();
            PackedPacksApiImpl api = new PackedPacksApiImpl(new EventBus() {
                @Override
                public <T extends Event> void register(Class<T> eventClass, ResourceLocation id, Consumer<T> listener) {
                    eventBus.register(eventClass, id, listener);
                }

                @Override
                public <T extends Event> void register(Class<T> eventClass, ResourceLocation id, ResourceLocation loadAfter, Consumer<T> listener) {
                    eventBus.register(eventClass, id, loadAfter, listener);
                }

                @Override
                public <T extends Event> void register(Class<T> eventClass, ResourceLocation id, List<ResourceLocation> loadAfter, Consumer<T> listener) {
                    eventBus.register(eventClass, id, loadAfter, listener);
                }

                @Override
                public <T extends Event> T post(T event) {
                    return eventBus.post(event);
                }
            });

            for (PackedPacksInitializer extension : Services.PLATFORM.getModExtensions()) {
                try {
                    extension.onInitialize(api);
                } catch (Throwable e) {
                    PackedPacks.LOGGER.error(
                            "[packed_packs] An error occurred while initializing PackedPacksInitializer implementation '{}'",
                            extension.getClass().getName(), e
                    );
                }
            }

            eventBus.freeze();

            INSTANCE = api;
        }
    }
}