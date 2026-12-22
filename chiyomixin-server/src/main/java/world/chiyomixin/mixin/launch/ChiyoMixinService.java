package world.chiyomixin.mixin.launch;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleURI;
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.MixinEnvironment.CompatibilityLevel;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.IAdviceProvider;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.IClassProvider;
import org.spongepowered.asm.service.IClassTracker;
import org.spongepowered.asm.service.IFeatureValidator;
import org.spongepowered.asm.service.IMixinAuditTrail;
import org.spongepowered.asm.service.IMixinInternal;
import org.spongepowered.asm.service.IMixinService;
import org.spongepowered.asm.service.ITransformerProvider;
import org.spongepowered.asm.transformers.MixinClassReader;
import org.spongepowered.asm.util.Constants;
import org.spongepowered.asm.util.ReEntranceLock;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mixin service of ChiyoMixin: Mixin reads classes and resources through {@link MixinClassLoader}.
 *
 * <p>Selected with the {@code mixin.service} system property by {@link ChiyoMixinBootstrap}.</p>
 */
public final class ChiyoMixinService implements IMixinService, IClassProvider, IClassBytecodeProvider, IClassTracker {
    private static volatile MixinClassLoader classLoader;

    private final ReEntranceLock lock = new ReEntranceLock(1);
    private final Map<String, ILogger> loggers = new ConcurrentHashMap<>();
    private volatile IMixinTransformerFactory transformerFactory;

    static void setClassLoader(final MixinClassLoader loader) {
        classLoader = loader;
    }

    private static MixinClassLoader loader() {
        return Objects.requireNonNull(classLoader, "ChiyoMixin's class loader is not set up yet");
    }

    IMixinTransformerFactory getTransformerFactory() {
        return Objects.requireNonNull(this.transformerFactory, "Mixin did not offer a transformer factory");
    }

    // IMixinService

    @Override
    public String getName() {
        return "ChiyoMixin";
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void prepare() {
    }

    @Override
    public MixinEnvironment.Phase getInitialPhase() {
        return MixinEnvironment.Phase.PREINIT;
    }

    @Override
    public void offer(final IMixinInternal internal) {
        if (internal instanceof final IMixinTransformerFactory factory) {
            this.transformerFactory = factory;
        }
    }

    @Override
    public void init() {
    }

    @Override
    public void beginPhase() {
    }

    @Override
    public void checkEnv(final Object bootSource) {
    }

    @Override
    public ReEntranceLock getReEntranceLock() {
        return this.lock;
    }

    @Override
    public IClassProvider getClassProvider() {
        return this;
    }

    @Override
    public IClassBytecodeProvider getBytecodeProvider() {
        return this;
    }

    @Override
    public ITransformerProvider getTransformerProvider() {
        return null;
    }

    @Override
    public IClassTracker getClassTracker() {
        return this;
    }

    @Override
    public IMixinAuditTrail getAuditTrail() {
        return null;
    }

    @Override
    public IFeatureValidator getFeatureValidator() {
        return IFeatureValidator.ALLOW_ALL;
    }

    @Override
    public IAdviceProvider getAdviceProvider() {
        return (requiredCompatibility, requiredCompatibilityString) ->
            "Set \"compatibilityLevel\" in your mixin config to at least " + requiredCompatibilityString;
    }

    @Override
    public Collection<String> getPlatformAgents() {
        return List.of();
    }

    @Override
    public IContainerHandle getPrimaryContainer() {
        try {
            return new ContainerHandleURI(ChiyoMixinService.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (final URISyntaxException | NullPointerException e) {
            return new ContainerHandleVirtual(this.getName());
        }
    }

    @Override
    public Collection<IContainerHandle> getMixinContainers() {
        // the configs of the modules are added by ChiyoMixinBootstrap
        return List.of();
    }

    @Override
    public InputStream getResourceAsStream(final String name) {
        return loader().getResourceAsStream(name);
    }

    @Override
    public String getSideName() {
        return Constants.SIDE_SERVER;
    }

    @Override
    public CompatibilityLevel getMinCompatibilityLevel() {
        return CompatibilityLevel.JAVA_8;
    }

    @Override
    public CompatibilityLevel getMaxCompatibilityLevel() {
        return CompatibilityLevel.JAVA_25;
    }

    @Override
    public ILogger getLogger(final String name) {
        return this.loggers.computeIfAbsent(name, MixinLogger::new);
    }

    // IClassProvider

    @Override
    @Deprecated
    public URL[] getClassPath() {
        return loader().getURLs();
    }

    @Override
    public Class<?> findClass(final String name) throws ClassNotFoundException {
        return Class.forName(name, true, loader());
    }

    @Override
    public Class<?> findClass(final String name, final boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, loader());
    }

    @Override
    public Class<?> findAgentClass(final String name, final boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, ChiyoMixinService.class.getClassLoader());
    }

    // IClassBytecodeProvider

    @Override
    public ClassNode getClassNode(final String name) throws ClassNotFoundException, IOException {
        return this.getClassNode(name, true);
    }

    @Override
    public ClassNode getClassNode(final String name, final boolean runTransformers) throws ClassNotFoundException, IOException {
        return this.getClassNode(name, runTransformers, 0);
    }

    @Override
    public ClassNode getClassNode(final String name, final boolean runTransformers, final int readerFlags) throws ClassNotFoundException, IOException {
        // there are no transformers other than Mixin itself, so runTransformers makes no difference
        final byte[] bytes = loader().getClassBytes(name);
        if (bytes == null) {
            throw new ClassNotFoundException(name.replace('/', '.'));
        }
        final ClassNode node = new ClassNode();
        final ClassReader reader = new MixinClassReader(bytes, name);
        reader.accept(node, readerFlags);
        return node;
    }

    // IClassTracker

    @Override
    public void registerInvalidClass(final String className) {
    }

    @Override
    public boolean isClassLoaded(final String className) {
        return loader().isClassLoaded(className);
    }

    @Override
    public String getClassRestrictions(final String className) {
        return "";
    }
}
