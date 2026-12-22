package world.chiyomixin.mixin.launch;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Path;

/**
 * Main class of the ChiyoMixin server jar.
 *
 * <p>Paperclip starts this class instead of {@code org.bukkit.craftbukkit.Main}. Unless Mixin is disabled, it sets up
 * {@link MixinClassLoader}, which loads the server (and the Mixin modules in {@code modules/}) and applies Mixin to
 * every class it defines, and then starts the real main class in that class loader.</p>
 *
 * <p>This class must not touch Mixin, so that the server also starts when Mixin is disabled.</p>
 */
public final class ChiyoMixinLauncher {
    public static final String SERVER_MAIN_CLASS = "org.bukkit.craftbukkit.Main";
    /**
     * Set {@code -Dchiyomixin.mixin.disable=true} to start the server without Mixin.
     */
    public static final String DISABLE_PROPERTY = "chiyomixin.mixin.disable";
    /**
     * Directory (relative to the server root) the Mixin modules are loaded from.
     */
    public static final String MODULES_DIRECTORY_PROPERTY = "chiyomixin.mixin.modules";

    private ChiyoMixinLauncher() {
    }

    public static void main(final String[] args) throws Throwable {
        final ClassLoader launcherLoader = ChiyoMixinLauncher.class.getClassLoader();
        final ClassLoader serverLoader;
        if (Boolean.getBoolean(DISABLE_PROPERTY)) {
            System.out.println("[ChiyoMixin] Mixin is disabled by -D" + DISABLE_PROPERTY + "=true");
            serverLoader = launcherLoader;
        } else {
            final Path modules = Path.of(System.getProperty(MODULES_DIRECTORY_PROPERTY, "modules"));
            serverLoader = ChiyoMixinBootstrap.boot(launcherLoader, modules);
        }

        Thread.currentThread().setContextClassLoader(serverLoader);
        final Class<?> mainClass = Class.forName(SERVER_MAIN_CLASS, true, serverLoader);
        final MethodHandle main = MethodHandles.publicLookup()
            .findStatic(mainClass, "main", MethodType.methodType(void.class, String[].class));
        main.invokeExact(args);
    }
}
