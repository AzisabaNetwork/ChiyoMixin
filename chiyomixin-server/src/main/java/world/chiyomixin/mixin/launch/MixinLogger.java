package world.chiyomixin.mixin.launch;

import org.spongepowered.asm.logging.Level;
import org.spongepowered.asm.logging.LoggerAdapterAbstract;

import java.io.PrintStream;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Logger of Mixin.
 *
 * <p>Mixin starts (and logs) before the server has set up Log4j, and lives in the launcher's class loader, so it
 * writes to {@link System#out} in the format of the server console. Once the server redirects {@code System.out} to
 * its logger, the messages end up in the server log as well. Debug and trace messages are only printed with
 * {@code -Dmixin.debug=true}.</p>
 */
final class MixinLogger extends LoggerAdapterAbstract {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final boolean DEBUG = Boolean.getBoolean("mixin.debug");

    MixinLogger(final String name) {
        super(name);
    }

    @Override
    public String getType() {
        return "ChiyoMixin";
    }

    @Override
    public void catching(final Level level, final Throwable t) {
        this.log(level, "Catching " + t.getClass().getName() + ": " + t.getMessage(), t);
    }

    @Override
    public void log(final Level level, final String message, final Object... params) {
        final FormattedMessage formatted = new FormattedMessage(message, params);
        this.print(level, formatted.getMessage(), formatted.hasThrowable() ? formatted.getThrowable() : null);
    }

    @Override
    public void log(final Level level, final String message, final Throwable t) {
        this.print(level, message, t);
    }

    @Override
    public <T extends Throwable> T throwing(final T t) {
        this.log(Level.WARN, "Throwing " + t.getClass().getName() + ": " + t.getMessage(), t);
        return t;
    }

    private void print(final Level level, final String message, final Throwable t) {
        if (!DEBUG && (level == Level.DEBUG || level == Level.TRACE)) {
            return;
        }
        final String levelName = switch (level) {
            case FATAL, ERROR -> "ERROR";
            case WARN -> "WARN";
            default -> "INFO";
        };
        final PrintStream out = System.out;
        synchronized (out) {
            out.println("[" + LocalTime.now().format(TIME_FORMAT) + " " + levelName + "]: [" + this.getId() + "] " + message);
            if (t != null) {
                t.printStackTrace(out);
            }
        }
    }
}
