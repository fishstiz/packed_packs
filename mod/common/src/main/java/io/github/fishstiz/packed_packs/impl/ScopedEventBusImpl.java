package io.github.fishstiz.packed_packs.impl;

import io.github.fishstiz.fidgetz.v0.utils.CollectionUtils;
import io.github.fishstiz.packed_packs.PackedPacks;
import io.github.fishstiz.packed_packs.api.Event;
import io.github.fishstiz.packed_packs.api.ScopedEventBus;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.resources.ResourceLocation;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

public final class ScopedEventBusImpl<S> implements ScopedEventBus<S> {
    private ScopedEventBus<S> delegate;

    public ScopedEventBusImpl() {
        this.delegate = new Collector<>();
    }

    @Override
    public <T extends S> void register(Class<T> eventClass, ResourceLocation id, Consumer<T> listener) {
        this.delegate.register(eventClass, id, listener);
    }

    @Override
    public <T extends S> void register(Class<T> eventClass, ResourceLocation id, ResourceLocation loadAfter, Consumer<T> listener) {
        this.delegate.register(eventClass, id, loadAfter, listener);
    }

    @Override
    public <T extends S> void register(Class<T> eventClass, ResourceLocation id, List<ResourceLocation> loadAfter, Consumer<T> listener) {
        this.delegate.register(eventClass, id, loadAfter, listener);
    }

    @Override
    public <T extends S> T post(T event) {
        return this.delegate.post(event);
    }

    public void freeze() {
        if (this.delegate instanceof Collector<S> collector) {
            this.delegate = new Dispatcher<>(collector);
        }
    }

    private static final class Collector<S> implements ScopedEventBus<S> {
        private final Map<Class<? extends S>, Set<Listener<? extends S>>> eventListeners = new Reference2ReferenceOpenHashMap<>();
        private final Set<Class<? extends S>> toSort = new ReferenceOpenHashSet<>();

        private <T extends S> void register(Class<T> eventClass, Listener<T> listener) {
            if (!Event.class.isAssignableFrom(eventClass)) {
                throw new IllegalArgumentException(eventClass.getName() + " does not implement Event.");
            }

            Set<Listener<? extends S>> listeners = this.eventListeners.computeIfAbsent(eventClass, e -> new ObjectOpenHashSet<>());
            if (listeners.add(listener)) {
                if (listener.dependencies.length > 0) {
                    toSort.add(eventClass);
                }
            } else {
                PackedPacks.LOGGER.warn(
                        "[packed_packs] Skipping duplicate event listener with id '{}' found for event '{}'",
                        listener.id, eventClass.getName()
                );
            }
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, Consumer<T> listener) {
            register(eventClass, new Listener<>(id, listener));
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, ResourceLocation loadAfter, Consumer<T> listener) {
            register(eventClass, new Listener<>(id, listener, loadAfter));
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, List<ResourceLocation> loadAfter, Consumer<T> listener) {
            register(eventClass, new Listener<>(id, listener, loadAfter.toArray(ResourceLocation[]::new)));
        }

        @Override
        public <T extends S> T post(T event) {
            throw new IllegalStateException("Cannot post event while initializing EventBus.");
        }

        @SuppressWarnings("unchecked")
        public Map<Class<? extends S>, Consumer<? super S>[]> bakeEventListeners() {
            if (eventListeners.isEmpty()) {
                return Collections.emptyMap();
            }

            Reference2ReferenceOpenHashMap<Class<? extends S>, Consumer<? super S>[]> bakedMap =
                    new Reference2ReferenceOpenHashMap<>(eventListeners.size(), 0.99f);

            for (var entry : eventListeners.entrySet()) {
                Class<? extends S> eventClass = entry.getKey();
                Set<Listener<? extends S>> raw = entry.getValue();
                List<Listener<? extends S>> sorted = (raw.size() > 1 && toSort.contains(eventClass))
                        ? topoSort(raw, Listener::id, Listener::dependencies)
                        : List.copyOf(raw);

                Consumer<? super S>[] bakedArray = new Consumer[sorted.size()];
                for (int i = 0; i < sorted.size(); i++) {
                    bakedArray[i] = (Consumer<? super S>) sorted.get(i).consumer();
                }

                bakedMap.put(eventClass, bakedArray);
            }

            bakedMap.trim();

            return bakedMap;
        }

        public static <T, K extends Comparable<? super K>> List<T> topoSort(
                Collection<T> collection,
                Function<T, K> keyFn,
                Function<T, K[]> predecessorKeysFn
        ) {
            Map<K, T> nodes = CollectionUtils.toMap(collection, keyFn);
            Map<K, Set<K>> successorMap = new Object2ObjectOpenHashMap<>(collection.size());
            Map<K, Integer> inDegree = new Object2IntOpenHashMap<>(collection.size());

            for (K key : nodes.keySet()) {
                successorMap.put(key, new ObjectOpenHashSet<>());
                inDegree.put(key, 0);
            }

            for (T node : collection) {
                K currentKey = keyFn.apply(node);
                K[] predecessorKeys = predecessorKeysFn.apply(node);
                for (K predecessorKey : predecessorKeys) {
                    if (nodes.containsKey(predecessorKey)) {
                        successorMap.get(predecessorKey).add(currentKey);
                        inDegree.merge(currentKey, 1, Integer::sum);
                    }
                }
            }

            Queue<K> queue = new PriorityQueue<>();
            for (Map.Entry<K, Integer> entry : inDegree.entrySet()) {
                if (entry.getValue() == 0) {
                    queue.add(entry.getKey());
                }
            }

            List<T> orderedList = new ObjectArrayList<>(collection.size());
            while (!queue.isEmpty()) {
                K currentKey = queue.poll();
                orderedList.add(nodes.get(currentKey));

                for (K dependentKey : successorMap.getOrDefault(currentKey, Collections.emptySet())) {
                    int newInDegree = inDegree.get(dependentKey) - 1;
                    inDegree.put(dependentKey, newInDegree);

                    if (newInDegree == 0) {
                        queue.add(dependentKey);
                    }
                }
            }

            if (orderedList.size() != collection.size()) {
                Set<K> seen = CollectionUtils.map(orderedList, keyFn, ObjectOpenHashSet::new);
                List<T> cyclicNodes = CollectionUtils.filter(collection, node -> !seen.contains(keyFn.apply(node)));
                cyclicNodes.sort(Comparator.comparing(keyFn));
                orderedList.addAll(cyclicNodes);
            }

            return orderedList;
        }


        record Listener<T>(ResourceLocation id, Consumer<? super T> consumer, ResourceLocation... dependencies) {
            @Override
            public boolean equals(Object obj) {
                if (obj == this) return true;
                return obj instanceof Listener<?> that && id.equals(that.id);
            }

            @Override
            public int hashCode() {
                return id.hashCode();
            }
        }
    }

    private record Dispatcher<S>(
            Map<Class<? extends S>, Consumer<? super S>[]> eventListeners
    ) implements ScopedEventBus<S> {
        public Dispatcher(Collector<S> collector) {
            this(collector.bakeEventListeners());
        }

        private static void throwFrozenError() {
            throw new IllegalStateException("EventBus is already frozen. Cannot register listener.");
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, Consumer<T> listener) {
            throwFrozenError();
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, ResourceLocation loadAfter, Consumer<T> listener) {
            throwFrozenError();
        }

        @Override
        public <T extends S> void register(Class<T> eventClass, ResourceLocation id, List<ResourceLocation> loadAfter, Consumer<T> listener) {
            throwFrozenError();
        }

        @Override
        public <T extends S> T post(T event) {
            Consumer<? super S>[] listeners = this.eventListeners.get(event.getClass());
            if (listeners != null) {
                for (Consumer<? super S> listener : listeners) {
                    listener.accept(event);
                }
            }
            return event;
        }
    }
}
