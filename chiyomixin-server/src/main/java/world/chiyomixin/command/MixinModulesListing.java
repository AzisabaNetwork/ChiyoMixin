package world.chiyomixin.command;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;
import org.jspecify.annotations.NullMarked;
import world.chiyomixin.mixin.ChiyoMixin;

/**
 * The "Server Modules" part of {@code /plugins}: the mixin configs loaded from {@code modules/}.
 */
@NullMarked
public final class MixinModulesListing {
    private static final TextColor INFO_COLOR = TextColor.color(52, 159, 218);
    private static final Component MODULES_INFO = Component.text("ℹ What is a server module?", INFO_COLOR)
        .append(Component.newline())
        .append(Component.text("Server modules are jars in the modules folder that change the server with Mixin.", NamedTextColor.WHITE))
        .append(Component.newline())
        .append(Component.text("Green: applied, red: not applied yet. Click one to see its targets.", NamedTextColor.WHITE));

    private MixinModulesListing() {
    }

    public static void send(final CommandSender sender) {
        if (!ChiyoMixin.isEnabled()) {
            return;
        }
        final List<ChiyoMixin.LoadedConfig> configs = ChiyoMixin.getLoadedConfigs();
        sender.sendMessage(Component.text()
            .append(Component.text("ℹ ", INFO_COLOR).hoverEvent(HoverEvent.showText(MODULES_INFO)))
            .append(Component.text("Server Modules (%s):".formatted(configs.size()), NamedTextColor.LIGHT_PURPLE))
            .build());
        if (configs.isEmpty()) {
            return;
        }
        final List<TextComponent> names = configs.stream().map(MixinModulesListing::format).toList();
        sender.sendMessage(Component.text(" - ", NamedTextColor.DARK_GRAY).append(Component.join(JoinConfiguration.commas(true), names)));
    }

    private static TextComponent format(final ChiyoMixin.LoadedConfig config) {
        return Component.text(config.name(), config.visited() ? NamedTextColor.GREEN : NamedTextColor.RED)
            .hoverEvent(HoverEvent.showText(Component.text(config.source())))
            .clickEvent(ClickEvent.callback(audience -> {
                audience.sendMessage(Component.text("Source: " + config.source()));
                audience.sendMessage(Component.text("Mixin targets:"));
                config.targets().stream().sorted().forEach(target -> audience.sendMessage(Component.text("- " + target)));
            }));
    }
}
