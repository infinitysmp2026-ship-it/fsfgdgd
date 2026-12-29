package dev.pixy.dualclash.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.pixy.dualclash.timeline.Timeline;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class DualClashConfig {
    public double animationSpeed = 1.0;
    public double[] sceneSeconds = {14, 12, 14, 20};
    public double slowMotionFactor = 2.5;
    public int slowMotionTicks = 14;
    public float stagingDistance = 60;
    public String cameraMode = "cinematic";
    public float darkness = 0.35f;
    public float fogIntensity = 1.0f;
    public float cameraDistance = 1.0f;
    public float cameraShake = 1.0f;
        public float shockwaveRadius = 5.0f;
    public float particleIntensity = 1.0f;
    public float finalKickStrength = 1.0f;
    public boolean sounds = true;
    public boolean groundCracks = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static DualClashConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("pixydualclash.json");
        try {
            if (Files.exists(path)) {
                DualClashConfig c = GSON.fromJson(Files.readString(path), DualClashConfig.class);
                if (c != null) return c.clamp();
            }
            DualClashConfig c = new DualClashConfig();
            Files.writeString(path, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("pixydualclash").error("Bad config, using defaults", e);
            return new DualClashConfig();
        }
    }

    private DualClashConfig clamp() {
        if (sceneSeconds == null || sceneSeconds.length != 4) sceneSeconds = new DualClashConfig().sceneSeconds;
        for (int i = 0; i < 4; i++) sceneSeconds[i] = Math.max(2, Math.min(60, sceneSeconds[i]));
        animationSpeed = Math.max(0.25, Math.min(4, animationSpeed));
        finalKickStrength = Math.max(0.3f, Math.min(2, finalKickStrength));
        particleIntensity = Math.max(0, Math.min(3, particleIntensity));
        stagingDistance = stagingDistance <= 30 ? 20 : Math.min(60, stagingDistance);
        darkness = Math.max(0, Math.min(0.6f, darkness));
        fogIntensity = Math.max(0, Math.min(2, fogIntensity));
        if (!"free".equals(cameraMode)) cameraMode = "cinematic";
        return this;
    }

    public Timeline timeline() { return new Timeline(sceneSeconds, animationSpeed, slowMotionFactor, slowMotionTicks); }
}
