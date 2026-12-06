package io.github.fishstiz.packed_packs.api.events;

import io.github.fishstiz.packed_packs.api.Event;
import io.github.fishstiz.packed_packs.api.ScopedEventBus;
import io.github.fishstiz.packed_packs.api.context.ScreenContext;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Base class for screen initialize events.
 *
 * @see Pre
 * @see Post
 */
public abstract sealed class InitializeEvent extends ScreenEvent {
    InitializeEvent(ScreenContext context) {
        super(context);
    }

    /**
     * Fired on screen {@code init}, before everything else runs.
     */
    public static final class Pre extends InitializeEvent implements Event {
        private final @Nullable ScopedEventBus<ScreenEvent> screenEventBus;
        private final ScopedEventBus<ScreenEvent> eventBus;
        private int afterInitCounter;

        @ApiStatus.Internal
        public Pre(ScreenContext context, @Nullable ScopedEventBus<ScreenEvent> screenEventBus, ScopedEventBus<ScreenEvent> eventBus) {
            super(context);
            this.screenEventBus = screenEventBus;
            this.eventBus = eventBus;
        }

        /**
         * A scoped event bus for the current init pass of the screen.
         * <p>
         * Listeners registered here should exist only on the current init pass of the screen.
         * They are discarded when the screen is reinitialized.
         * <p>
         * Used to initialize state scoped to the current init only to prevent leaking state.
         * <p>
         * The event bus is initialized on every {@link Pre} and frozen after.
         * <p>
         * {@link Pre} itself is never posted to this event bus.
         *
         * @return the event bus for the current init pass
         * @see firstInit(Consumer)
         */
        public ScopedEventBus<ScreenEvent> eventBus() {
            return eventBus;
        }

        /**
         * Runs the initializer only on the first init of this screen instance.
         * <p>
         * Listeners registered on the event bus passed should exist only on the lifetime of the current screen instance.
         * They survive reinitialization and keep receiving events after every reinitialize.
         * <p>
         * Used to initialize state scoped to the screen instance only to prevent leaking state.
         * <p>
         * The event bus passed is different from {@link #eventBus()}. It is initialized on the first {@link Pre} only
         * and frozen after.
         * <p>
         * {@link Pre} can be posted to the event bus on reinitialization, but the initializer on {@link firstInit}
         * will not be called.
         *
         * @param initializer receives the screen event bus; only called on the first init
         * @see eventBus()
         */
        public void firstInit(Consumer<ScopedEventBus<ScreenEvent>> initializer) {
            if (screenEventBus != null) {
                initializer.accept(screenEventBus);
            }
        }

        /**
         * Registers a listener for post-initialization.
         */
        public void afterInit(Consumer<Post> listener) {
            String path = "_api/after_init/%08d".formatted(this.afterInitCounter++);
            eventBus.register(Post.class, ResourceLocation.fromNamespaceAndPath("packed_packs", path), listener);
        }
    }

    /**
     * Fired on screen {@code init}, after everything else runs.
     * <p>
     * Listeners of this event can also register via {@link Pre#afterInit}.
     */
    public static final class Post extends InitializeEvent implements Event {
        @ApiStatus.Internal
        public Post(ScreenContext context) {
            super(context);
        }
    }
}
