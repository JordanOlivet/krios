package io.lakio.krios.core.client;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.client.hud.CalibratorHint;
import io.lakio.krios.core.client.render.EmissiveOverlayModel;
import io.lakio.krios.core.client.render.KoiosCoreRenderer;
import io.lakio.krios.core.client.render.MountedConduitRenderer;
import io.lakio.krios.core.client.screen.CalibratorScreen;
import io.lakio.krios.core.client.screen.KoiosCoreScreen;
import io.lakio.krios.core.registry.ModBlockEntities;
import io.lakio.krios.core.registry.ModMenus;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class KriosCoreClient {

    private KriosCoreClient() {
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.KOIOS_CORE.get(), KoiosCoreScreen::new);
        event.register(ModMenus.CALIBRATOR.get(), CalibratorScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(CalibratorHint.LAYOUT_KEY);
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "calibrator_hint"),
                (gui, deltaTracker) -> CalibratorHint.render(gui));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.KOIOS_CORE.get(), KoiosCoreRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MOUNTED_CONDUIT.get(), MountedConduitRenderer::new);
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        // Emissive ore veins: wrap the baked block (and item) models so
        // every "_glow" sprite quad renders fullbright.
        for (String path : EmissiveOverlays.BLOCKS) {
            ResourceLocation block = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, path);
            for (String variant : new String[] {"", "inventory"}) {
                ModelResourceLocation id = new ModelResourceLocation(block, variant);
                BakedModel model = event.getModels().get(id);
                if (model != null) {
                    event.getModels().put(id, new EmissiveOverlayModel(model));
                }
            }
        }
    }
}
