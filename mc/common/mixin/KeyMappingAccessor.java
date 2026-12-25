package dev.guardians.keybindharmony.mc.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("ALL")
    static Map<String, KeyMapping> keybindHarmony$all() {
        throw new AssertionError();
    }

    @Accessor("key")
    InputConstants.Key keybindHarmony$key();

    @Accessor("clickCount")
    int keybindHarmony$clickCount();

    @Accessor("clickCount")
    void keybindHarmony$setClickCount(int value);

    @Accessor("isDown")
    void keybindHarmony$setDown(boolean value);
}
