package world.chiyomixin.mixin.launch;

import org.spongepowered.asm.service.IMixinServiceBootstrap;

/**
 * Selected with the {@code mixin.bootstrapService} system property by {@link ChiyoMixinBootstrap}.
 */
public final class ChiyoMixinServiceBootstrap implements IMixinServiceBootstrap {
    @Override
    public String getName() {
        return "ChiyoMixin";
    }

    @Override
    public String getServiceClassName() {
        return ChiyoMixinService.class.getName();
    }

    @Override
    public void bootstrap() {
    }
}
