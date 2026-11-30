package io.github.fishstiz.packed_packs.api.events;

import io.github.fishstiz.packed_packs.api.Event;
import io.github.fishstiz.packed_packs.api.EventBus;
import io.github.fishstiz.packed_packs.api.context.ScreenContext;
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
        private final EventBus eventBus;
        private final Consumer<Consumer<Post>> postActionCollector;

        @ApiStatus.Internal
        public Pre(ScreenContext context, EventBus eventBus, Consumer<Consumer<Post>> postActionCollector) {
            super(context);
            this.eventBus = eventBus;
            this.postActionCollector = postActionCollector;
        }

        /**
         * The screen event bus is initialized on {@link Pre} and is frozen right after.
         * <p>
         * Listeners registered on this event bus only exist for the current screen instance.
         * <p>
         * {@link Pre} listeners are never triggered for this event bus.
         *
         * @return the event bus for the current screen instance
         */
        public EventBus eventBus() {
            return eventBus;
        }

        /**
         * Registers a listener for post-initialization.
         * <p>
         * Runs before {@link Post} is posted to the event bus.
         */
        public void afterInit(Consumer<Post> listener) {
            this.postActionCollector.accept(listener);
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
