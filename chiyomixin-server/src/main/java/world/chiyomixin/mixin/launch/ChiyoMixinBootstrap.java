package world.chiyomixin.mixin.launch;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.service.MixinService;
import org.spongepowered.asm.util.Constants;
import world.chiyomixin.mixin.ChiyoMixin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.stream.Stream;

/**
 * Starts Mixin and creates the class loader the server runs in.
 */
final class ChiyoMixinBootstrap {
    private ChiyoMixinBootstrap() {
    }

    static MixinClassLoader boot(final ClassLoader launcherLoader, final Path modulesDirectory) throws IOException {
        final List<ChiyoMixin.Module> modules = findModules(modulesDirectory);

        final List<URL> classPath = new ArrayList<>(classPathOf(launcherLoader));
        for (final ChiyoMixin.Module module : modules) {
            classPath.add(module.path().toUri().toURL());
        }
        final MixinClassLoader loader = new MixinClassLoader(classPath.toArray(URL[]::new), launcherLoader);
        ChiyoMixinService.setClassLoader(loader);

        System.setProperty("mixin.service", ChiyoMixinService.class.getName());
        System.setProperty("mixin.bootstrapService", ChiyoMixinServiceBootstrap.class.getName());
        MixinBootstrap.init();
        // MixinExtras registers itself with the transformer, so create it first
        final ChiyoMixinService service = (ChiyoMixinService) MixinService.getService();
        final IMixinTransformer transformer = service.getTransformerFactory().createTransformer();
        MixinExtrasBootstrap.init();

        final ILogger logger = MixinService.getService().getLogger("ChiyoMixin");
        for (final ChiyoMixin.Module module : modules) {
            logger.info("Loading module {} (mixin configs: {})", module.path().getFileName(), String.join(", ", module.mixinConfigs()));
            final IMixinConfigSource source = new ModuleConfigSource(module.path());
            for (final String config : module.mixinConfigs()) {
                Mixins.addConfiguration(config, source);
            }
        }

        gotoPhase(MixinEnvironment.Phase.INIT);
        gotoPhase(MixinEnvironment.Phase.DEFAULT);

        ChiyoMixin.setLoaded(modules, List.copyOf(Mixins.getConfigs()));
        loader.setTransformer(transformer);
        return loader;
    }

    /**
     * Every jar in the modules directory whose manifest has a {@code MixinConfigs} attribute.
     */
    private static List<ChiyoMixin.Module> findModules(final Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        final List<Path> jars;
        try (Stream<Path> files = Files.list(directory)) {
            jars = files
                .filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".jar"))
                .sorted()
                .toList();
        }
        final List<ChiyoMixin.Module> modules = new ArrayList<>();
        for (final Path jar : jars) {
            final List<String> configs = readMixinConfigs(jar);
            if (configs.isEmpty()) {
                System.out.println("[ChiyoMixin] Skipping " + jar + ": its manifest has no " + Constants.ManifestAttributes.MIXINCONFIGS + " attribute");
                continue;
            }
            modules.add(new ChiyoMixin.Module(jar.toAbsolutePath().normalize(), configs));
        }
        return List.copyOf(modules);
    }

    private static List<String> readMixinConfigs(final Path jar) throws IOException {
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            final Manifest manifest = jarFile.getManifest();
            if (manifest == null) {
                return List.of();
            }
            final String value = manifest.getMainAttributes().getValue(Constants.ManifestAttributes.MIXINCONFIGS);
            if (value == null) {
                return List.of();
            }
            return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
        }
    }

    private static List<URL> classPathOf(final ClassLoader loader) throws MalformedURLException {
        // Paperclip starts the server in a URLClassLoader; otherwise (e.g. in a dev environment) use java.class.path
        if (loader instanceof final URLClassLoader urlClassLoader) {
            return List.of(urlClassLoader.getURLs());
        }
        final List<URL> urls = new ArrayList<>();
        for (final String entry : System.getProperty("java.class.path", "").split(File.pathSeparator)) {
            if (!entry.isEmpty()) {
                urls.add(Path.of(entry).toUri().toURL());
            }
        }
        return urls;
    }

    private static void gotoPhase(final MixinEnvironment.Phase phase) {
        try {
            final Method method = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
            method.setAccessible(true);
            method.invoke(null, phase);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to move Mixin to phase " + phase, e);
        }
    }

    private record ModuleConfigSource(Path path) implements IMixinConfigSource {
        @Override
        public String getId() {
            return this.path.getFileName().toString();
        }

        @Override
        public String getDescription() {
            return this.path.toString();
        }
    }
}
