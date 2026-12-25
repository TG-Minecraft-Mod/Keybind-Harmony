package dev.guardians.keybindharmony.mc12;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = KeybindHarmony.MOD_ID, useMetadata = true, clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]",
        acceptableRemoteVersions = "*", guiFactory = "dev.guardians.keybindharmony.mc12.SettingsButton")
public final class KeybindHarmony12 {
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        KeybindHarmony.setPlatform(new Platform12());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) KeybindHarmony.onTick(Minecraft.getMinecraft().currentScreen != null);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouse(MouseEvent event) {
        if (event.getDwheel() != 0 && KeybindHarmony.onScroll(event.getDwheel())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) KeybindHarmony.onHud(null);
    }
}
