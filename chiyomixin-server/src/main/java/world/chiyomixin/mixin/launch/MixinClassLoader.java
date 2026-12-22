package world.chiyomixin.mixin.launch;

import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSigner;
import java.security.CodeSource;
import java.util.jar.JarEntry;
import java.util.jar.Manifest;

/**
 * Class loader of the server when Mixin is enabled.
 *
 * <p>It has the same class path as the launcher's class loader (plus the Mixin modules), but loads classes itself
 * (child first) so that Mixin can transform them before they are defined. Only the JDK, Mixin, MixinExtras, ASM and
 * ChiyoMixin's own Mixin glue ({@code world.chiyomixin.mixin}) come from the parent, so that there is a single copy
 * of them that both the server and the Mixin service see.</p>
 */
public final class MixinClassLoader extends URLClassLoader {
    static {
        ClassLoader.registerAsParallelCapable();
    }

    private static final String[] PARENT_FIRST = {
        "java.",
        "javax.",
        "jdk.",
        "sun.",
        "com.sun.",
        "org.objectweb.asm.",
        "org.spongepowered.asm.",
        "org.spongepowered.tools.",
        "com.llamalad7.mixinextras.",
        "world.chiyomixin.mixin.",
    };
    // classes Mixin generates at runtime (e.g. for @ModifyArgs) belong to this loader, see findClass
    private static final String MIXIN_SYNTHETIC_PACKAGE = "org.spongepowered.asm.synthetic.";

    private volatile IMixinTransformer transformer;

    MixinClassLoader(final URL[] urls, final ClassLoader parent) {
        super("ChiyoMixin", urls, parent);
    }

    void setTransformer(final IMixinTransformer transformer) {
        this.transformer = transformer;
    }

    static boolean isParentFirst(final String className) {
        if (className.startsWith(MIXIN_SYNTHETIC_PACKAGE)) {
            return false;
        }
        for (final String prefix : PARENT_FIRST) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
        synchronized (this.getClassLoadingLock(name)) {
            Class<?> clazz = this.findLoadedClass(name);
            if (clazz == null) {
                if (isParentFirst(name)) {
                    clazz = this.getParent().loadClass(name);
                } else {
                    try {
                        clazz = this.findClass(name);
                    } catch (final ClassNotFoundException e) {
                        clazz = this.getParent().loadClass(name);
                    }
                }
            }
            if (resolve) {
                this.resolveClass(clazz);
            }
            return clazz;
        }
    }

    @Override
    protected Class<?> findClass(final String name) throws ClassNotFoundException {
        final URL url = this.findResource(name.replace('.', '/') + ".class");
        if (url == null) {
            return this.generateClass(name);
        }

        final byte[] original;
        final CodeSource codeSource;
        Manifest manifest = null;
        try {
            final URLConnection connection = url.openConnection();
            try (InputStream in = connection.getInputStream()) {
                original = in.readAllBytes();
            }
            if (connection instanceof final JarURLConnection jarConnection) {
                manifest = jarConnection.getManifest();
                final JarEntry entry = jarConnection.getJarEntry();
                final CodeSigner[] signers = entry == null ? null : entry.getCodeSigners();
                codeSource = new CodeSource(jarConnection.getJarFileURL(), signers);
            } else {
                codeSource = new CodeSource(classPathRoot(url, name), (CodeSigner[]) null);
            }
        } catch (final IOException e) {
            throw new ClassNotFoundException(name, e);
        }

        this.definePackageFor(name, manifest, codeSource.getLocation());
        final byte[] bytes = this.transform(name, original);
        return this.defineClass(name, bytes, 0, bytes.length, codeSource);
    }

    private Class<?> generateClass(final String name) throws ClassNotFoundException {
        final IMixinTransformer transformer = this.transformer;
        if (transformer == null) {
            throw new ClassNotFoundException(name);
        }
        final byte[] bytes = transformer.generateClass(MixinEnvironment.getCurrentEnvironment(), name);
        if (bytes == null) {
            throw new ClassNotFoundException(name);
        }
        this.definePackageFor(name, null, null);
        return this.defineClass(name, bytes, 0, bytes.length, (CodeSource) null);
    }

    private byte[] transform(final String name, final byte[] bytes) {
        final IMixinTransformer transformer = this.transformer;
        if (transformer == null) {
            return bytes;
        }
        return transformer.transformClassBytes(name, name, bytes);
    }

    private void definePackageFor(final String className, final Manifest manifest, final URL location) {
        final int dot = className.lastIndexOf('.');
        if (dot <= 0) {
            return;
        }
        final String packageName = className.substring(0, dot);
        if (this.getDefinedPackage(packageName) != null) {
            return;
        }
        try {
            if (manifest != null) {
                this.definePackage(packageName, manifest, location);
            } else {
                this.definePackage(packageName, null, null, null, null, null, null, null);
            }
        } catch (final IllegalArgumentException ignored) {
            // defined by another thread in the meantime
        }
    }

    private static URL classPathRoot(final URL classUrl, final String className) {
        final String url = classUrl.toString();
        final String suffix = className.replace('.', '/') + ".class";
        if (!url.endsWith(suffix)) {
            return classUrl;
        }
        try {
            return URI.create(url.substring(0, url.length() - suffix.length())).toURL();
        } catch (final MalformedURLException | IllegalArgumentException e) {
            return classUrl;
        }
    }

    /**
     * Returns the bytes of a class as they are on the class path, before Mixin is applied.
     */
    byte[] getClassBytes(final String name) throws IOException {
        final String path = name.replace('.', '/') + ".class";
        URL url = this.findResource(path);
        if (url == null) {
            url = this.getResource(path);
        }
        if (url == null) {
            return null;
        }
        try (InputStream in = url.openStream()) {
            return in.readAllBytes();
        }
    }

    boolean isClassLoaded(final String name) {
        return this.findLoadedClass(name.replace('/', '.')) != null;
    }

    @Override
    public void addURL(final URL url) {
        super.addURL(url);
    }
}
