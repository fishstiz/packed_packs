package io.github.fishstiz.packed_packs.api.events;

import io.github.fishstiz.packed_packs.api.Event;
import io.github.fishstiz.packed_packs.api.ScopedEventBus;
import io.github.fishstiz.packed_packs.api.context.ScreenContext;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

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
        private final ScopedEventBus<ScreenEvent> eventBus;
        private int afterInitCounter;

        @ApiStatus.Internal
        public Pre(ScreenContext context, ScopedEventBus<ScreenEvent> eventBus) {
            super(context);
            this.eventBus = eventBus;
        }

        /**
         * A scoped event bus for the current screen instance.
         * <p>
         * Listeners registered here exist only for this screen instance, so they can
         * share state without resorting to global state.
         * <p>
         * The bus is created before {@link Pre} is posted and frozen after.
         * <p>
         * Events are fired on this bus before the global event bus.
         * {@link Pre} itself is never posted to this bus.
         *
         * @return the event bus for the current screen instance
         */
        public ScopedEventBus<ScreenEvent> eventBus() {
            return eventBus;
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
