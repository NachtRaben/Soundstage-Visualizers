package com.nachtraben.soundstage.visualizers;

import com.nachtraben.soundstage.api.Registrar;
import com.nachtraben.soundstage.api.Side;
import com.nachtraben.soundstage.api.SoundstageAddon;
import com.nachtraben.soundstage.visualizers.scene.AuroraScene;
import com.nachtraben.soundstage.visualizers.scene.CampfireScene;
import com.nachtraben.soundstage.visualizers.scene.CityScene;
import com.nachtraben.soundstage.visualizers.scene.DriveScene;
import com.nachtraben.soundstage.visualizers.scene.FireworksScene;
import com.nachtraben.soundstage.visualizers.scene.HaloScene;
import com.nachtraben.soundstage.visualizers.scene.HiFiScene;
import com.nachtraben.soundstage.visualizers.scene.LanternsScene;
import com.nachtraben.soundstage.visualizers.scene.LedWallScene;
import com.nachtraben.soundstage.visualizers.scene.LighthouseScene;
import com.nachtraben.soundstage.visualizers.scene.OscilloscopeScene;
import com.nachtraben.soundstage.visualizers.scene.RainScene;
import com.nachtraben.soundstage.visualizers.scene.RidgesScene;
import com.nachtraben.soundstage.visualizers.scene.RouteScene;
import com.nachtraben.soundstage.visualizers.scene.ScopeScene;
import com.nachtraben.soundstage.visualizers.scene.TunnelScene;
import com.nachtraben.soundstage.visualizers.scene.WaterfallScene;

public final class SoundstageVisualizers implements SoundstageAddon {

    public static final String ID = "visualizers";
    public static final String SHADER = "soundstage_visualizers:scenes";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String minimumApi() {
        return "1.1.0";
    }

    @Override
    public void register(Registrar registrar, Side side) {
        if (side != Side.CLIENT) return;
        registrar.visualizer(SceneFactory.vector("halo", HaloScene::new));
        registrar.visualizer(SceneFactory.vector("led_wall", LedWallScene::new));
        registrar.visualizer(SceneFactory.vector("hifi", HiFiScene::new));
        registrar.visualizer(SceneFactory.pixel("lighthouse", LighthouseScene::new));
        registrar.visualizer(SceneFactory.pixel("aurora", AuroraScene::new));
        registrar.visualizer(SceneFactory.pixel("campfire", CampfireScene::new));
        registrar.visualizer(SceneFactory.pixel("rain", RainScene::new));
        registrar.visualizer(SceneFactory.pixel("city", CityScene::new));
        registrar.visualizer(SceneFactory.pixel("drive", DriveScene::new));
        registrar.visualizer(SceneFactory.pixel("route", RouteScene::new));
        registrar.visualizer(SceneFactory.pixel("fireworks", FireworksScene::new));
        registrar.visualizer(SceneFactory.vector("lanterns", LanternsScene::new));
        registrar.visualizer(SceneFactory.vector("tunnel", TunnelScene::new));
        registrar.visualizer(SceneFactory.vector("ridges", RidgesScene::new));
        registrar.visualizer(SceneFactory.vector("scope", ScopeScene::new));
        registrar.visualizer(SceneFactory.vector("osc", OscilloscopeScene::new));
        registrar.visualizer(SceneFactory.vector("fall", WaterfallScene::new));
    }
}
