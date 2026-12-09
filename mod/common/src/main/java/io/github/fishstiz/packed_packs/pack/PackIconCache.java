package io.github.fishstiz.packed_packs.pack;

import com.google.common.hash.Hashing;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.fishstiz.packed_packs.PackedPacks;
import io.github.fishstiz.packed_packs.util.PackUtil;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.Util;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.nio.file.NoSuchFileException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

public class PackIconCache {
    private final ConcurrentHashMap<String, CompletableFuture<Icon>> futures = new ConcurrentHashMap<>();
    private final Map<String, Icon> cache = new ConcurrentHashMap<>();
    private final Executor mainThreadExecutor;
    private final TextureManager textureManager;

    public PackIconCache(Executor mainThreadExecutor, TextureManager textureManager) {
        this.mainThreadExecutor = mainThreadExecutor;
        this.textureManager = textureManager;
    }

    public Identifier get(PackNode pack) {
        String id = pack.id();
        Icon icon = cache.get(pack.id());

        if (icon != null && !icon.stale) {
            return icon.location;
        }

        futures.compute(id, (key, oldFuture) -> {
            if (oldFuture != null && !oldFuture.isDone()) {
                return oldFuture;
            }

            CompletableFuture<Icon> future = new CompletableFuture<>();
            loadPackIcon(pack).handleAsync((newIcon, throwable) -> {
                futures.remove(key, future);

                if (throwable != null || newIcon == null) {
                    future.complete(null);
                    return null;
                }

                if (newIcon.stale) {
                    newIcon.close();
                    textureManager.release(newIcon.location);
                    future.complete(null);
                    return null;
                }

                Icon oldIcon = cache.put(key, newIcon);
                if (oldIcon != null && oldIcon != newIcon) {
                    oldIcon.close();
                    if (!oldIcon.location.equals(newIcon.location)) {
                        textureManager.release(oldIcon.location);
                    }
                }

                future.complete(newIcon);
                return null;
            }, mainThreadExecutor);

            return future;
        });

        return icon == null ? pack.defaultIcon() : icon.location;
    }

    public void markStale() {
        cache.values().forEach(icon -> icon.stale = true);
    }

    public void closeAll() {
        cache.values().removeIf(icon -> {
            textureManager.release(icon.location);
            icon.close();
            return true;
        });
        futures.values().removeIf(future -> {
            future.thenAcceptAsync(icon -> {
                if (icon != null) {
                    textureManager.release(icon.location);
                    icon.close();
                }
            }, mainThreadExecutor);
            return true;
        });
    }

    /**
     * Refer to {@code PackSelectionScreen#loadPackIcon(TextureManager, Pack)}
     */
    private CompletableFuture<@Nullable Icon> loadPackIcon(PackNode pack) {
        return CompletableFuture.supplyAsync(() -> {
            try (PackMetadataResources packResources = pack.open()) {
                IoSupplier<@NonNull InputStream> iconIoSupplier = packResources.getRootResource(PackUtil.ICON_FILENAME);
                if (iconIoSupplier == null) return null;

                try (InputStream stream = iconIoSupplier.get()) {
                    return NativeImage.read(stream);
                }
            } catch (Exception e) {
                if (!(e instanceof NoSuchFileException)) {
                    PackedPacks.LOGGER.warn("[packed_packs] Failed to load icon from pack '{}'", pack.id(), e);
                }
                return null;
            }
        }, Util.backgroundExecutor()).thenApplyAsync(image -> {
            if (image == null) {
                return null;
            }

            Identifier location = Identifier.withDefaultNamespace(hashIconName(pack.id()));
            TextureResources texture = TextureResources.from2dImage(location::toString, image);
            textureManager.registerProvider(location, new ExternalTextureProvider(texture));
            image.close();
            return new Icon(texture, location);
        }, mainThreadExecutor);
    }

    @SuppressWarnings("deprecation")
    private static String hashIconName(String id) {
        return "pack/" + Util.sanitizeName(id, Identifier::validPathChar) + "/" + Hashing.sha1().hashUnencodedChars(id) + "/icon";
    }

    private static class Icon {
        private final TextureResources texture;
        private final Identifier location;
        private final AtomicBoolean closed = new AtomicBoolean();
        private volatile boolean stale;

        private Icon(TextureResources texture, Identifier location) {
            this.location = location;
            this.texture = texture;
        }

        private void close() {
            if (closed.compareAndSet(false, true)) {
                texture.close();
                stale = true;
            }
        }
    }
}