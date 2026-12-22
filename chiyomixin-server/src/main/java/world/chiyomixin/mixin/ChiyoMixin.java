package world.chiyomixin.mixin;

import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;
import org.spongepowered.asm.mixin.transformer.Config;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Information about the Mixin modules loaded by ChiyoMixin.
 *
 * <p>The server reaches this class through its class loader's parent, so the state set by the launcher is visible
 * here.</p>
 */
public final class ChiyoMixin {
    private static volatile List<Module> modules;
    private static volatile List<Config> configs = List.of();

    private ChiyoMixin() {
    }

    /**
     * A jar in the modules directory.
     *
     * @param path         the jar
     * @param mixinConfigs the mixin configs listed in its {@code MixinConfigs} manifest attribute
     */
    public record Module(Path path, List<String> mixinConfigs) {
    }

    /**
     * A mixin config that Mixin has loaded.
     *
     * @param name    the name of the config file
     * @param source  where the config came from (the module jar)
     * @param targets the classes the config's mixins apply to
     * @param visited whether Mixin has selected the config yet (it does so when the first class is transformed)
     */
    public record LoadedConfig(String name, String source, Set<String> targets, boolean visited) {
    }

    /**
     * Called by the launcher once Mixin is ready. Mixin forgets a config once it has selected it, so the launcher
     * passes them here before any class is transformed.
     */
    public static void setLoaded(final List<Module> loadedModules, final List<Config> loadedConfigs) {
        configs = List.copyOf(loadedConfigs);
        modules = List.copyOf(loadedModules);
    }

    /**
     * Whether the server was started with Mixin.
     */
    public static boolean isEnabled() {
        return modules != null;
    }

    /**
     * The loaded Mixin modules, or an empty list when Mixin is disabled.
     */
    public static List<Module> getModules() {
        final List<Module> loaded = modules;
        return loaded == null ? List.of() : loaded;
    }

    /**
     * The mixin configs Mixin has loaded, or an empty list when Mixin is disabled.
     */
    public static List<LoadedConfig> getLoadedConfigs() {
        return configs.stream()
            .map(ChiyoMixin::toLoadedConfig)
            .sorted(Comparator.comparing(LoadedConfig::name))
            .toList();
    }

    private static LoadedConfig toLoadedConfig(final Config config) {
        final IMixinConfig mixinConfig = config.getConfig();
        final IMixinConfigSource source = mixinConfig.getSource();
        return new LoadedConfig(
            config.getName(),
            source == null ? "<unknown>" : source.getDescription(),
            Set.copyOf(mixinConfig.getTargets()),
            config.isVisited()
        );
    }
}
