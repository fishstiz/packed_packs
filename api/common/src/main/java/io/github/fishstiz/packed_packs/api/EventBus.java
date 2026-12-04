package io.github.fishstiz.packed_packs.api;

import org.jetbrains.annotations.ApiStatus;

/**
 * Event bus for subscribing to and dispatching events within Packed Packs.
 * <p>
 * Registration is only permitted during initialization.
 */
@ApiStatus.NonExtendable
public interface EventBus extends ScopedEventBus<Event> {
    // empty to prevent breaking change
    // see ScopedEventBus
}
