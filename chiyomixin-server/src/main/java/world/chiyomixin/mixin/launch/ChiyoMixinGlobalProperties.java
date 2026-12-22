package world.chiyomixin.mixin.launch;

import org.spongepowered.asm.service.IGlobalPropertyService;
import org.spongepowered.asm.service.IPropertyKey;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Global properties of Mixin (the "blackboard"), registered in {@code META-INF/services}.
 */
public final class ChiyoMixinGlobalProperties implements IGlobalPropertyService {
    private final Map<String, Object> properties = new ConcurrentHashMap<>();

    private record Key(String name) implements IPropertyKey {
        @Override
        public String toString() {
            return this.name;
        }
    }

    @Override
    public IPropertyKey resolveKey(final String name) {
        return new Key(name);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getProperty(final IPropertyKey key) {
        return (T) this.properties.get(key.toString());
    }

    @Override
    public void setProperty(final IPropertyKey key, final Object value) {
        if (value == null) {
            this.properties.remove(key.toString());
        } else {
            this.properties.put(key.toString(), value);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getProperty(final IPropertyKey key, final T defaultValue) {
        final Object value = this.properties.get(key.toString());
        return value != null ? (T) value : defaultValue;
    }

    @Override
    public String getPropertyString(final IPropertyKey key, final String defaultValue) {
        final Object value = this.properties.get(key.toString());
        return value != null ? value.toString() : defaultValue;
    }
}
