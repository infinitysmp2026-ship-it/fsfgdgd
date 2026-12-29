package dev.pixy.dualclash.client;

import dev.pixy.dualclash.config.DualClashConfig;
import dev.pixy.dualclash.timeline.Choreography;
import dev.pixy.dualclash.timeline.Timeline;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Runs the fight on this client only. The clock is the world's game time, so a replay of the
 * same world time shows the same frame of the choreography.
 */
public final class ClientFight {
    public static DualClashConfig config = new DualClashConfig();
    static String attackerName, defenderName;
    static Vec3 center;
    static String cameraMode;
    private static Take take;
    private static Timeline timeline;
    private static int attackerId = -1, defenderId = -1;
    private static long lastGameTime, elapsed;
    private static boolean frozen;
    private static double lastScript;
    private static CameraType previousCamera;
    private static final int HOLD_TICKS = 60;

    static void reload() {
        config = DualClashConfig.load();
        cameraMode = null;
    }

    static boolean inReplay() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        return server != null && server.getClass().getName().startsWith("com.moulberry.flashback");
    }

    /** Players, fake players and mannequins are all Avatars. */
    private static Avatar find(Minecraft mc, String name) {
        for (var p : mc.level.players())
            if (p.getScoreboardName().equalsIgnoreCase(name) && !(inReplay() && p == mc.player)) return p;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Avatar a && a != mc.player && a.getName().getString().equalsIgnoreCase(name)) return a;
        return null;
    }

    static String start() {
        Minecraft mc = Minecraft.getInstance();
        if (take != null) return "A fight is already active. Use /dualclash stop or restart.";
        if (attackerName == null || defenderName == null) return "Set both an attacker and a defender first.";
        Avatar a = find(mc, attackerName), d = find(mc, defenderName);
        if (a == null) return attackerName + " is not loaded near you (must be a player-type entity).";
        if (d == null) return defenderName + " is not loaded near you (must be a player-type entity).";
        if (a == d) return "Attacker and defender must be different.";
        if (!a.isAlive() || !d.isAlive() || a.isSpectator() || d.isSpectator())
            return "Both must be alive and not in spectator mode.";
        Vec3 delta = d.position().subtract(a.position()).multiply(1, 0, 1);
        if (delta.length() < 0.5) return "Stand them apart so the fight has a direction.";
        Vec3 axis = delta.normalize();
        Vec3 mid = center != null ? center : a.position().add(d.position()).scale(0.5);
        mid = new Vec3(mid.x, Math.floor(mid.y + 0.1), mid.z);
        float half = config.stagingDistance / 2;
        String problem = ArenaValidator.check(mc.level, mid, axis, half);
        if (problem != null) return problem;

        Take t = new Take();
        t.start = mc.level.getGameTime();
        t.x = mid.x;
        t.y = mid.y;
        t.z = mid.z;
        t.yaw = (float) Math.toDegrees(Math.atan2(-axis.x, axis.z));
        t.attacker = attackerName;
        t.defender = defenderName;
        t.config = config;
        Take.ALL.add(t);
        Take.save();
        begin(mc, t);
        attackerId = a.getId();
        defenderId = d.getId();
        return null;
    }

    private static void begin(Minecraft mc, Take t) {
        take = t;
        timeline = t.config.timeline();
        lastGameTime = mc.level.getGameTime();
        elapsed = t.elapsed(lastGameTime);
        lastScript = timeline.scriptAt(elapsed);
    }

    /** Ends the visuals without touching the saved take. */
    static void clear() {
        take = null;
        attackerId = defenderId = -1;
        releaseCamera();
        EffectsDirector.clear();
        GroundCracks.clear();
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (take != null && !inReplay() && mc.level != null) {
            take.end = mc.level.getGameTime();
            Take.save();
        }
        clear();
    }

    static String setPaused(boolean pause) {
        var level = Minecraft.getInstance().level;
        if (take == null || inReplay()) return inReplay() ? "Use Flashback's own pause in a replay." : "No fight is active.";
        if (pause && take.pausedAt < 0) take.pausedAt = level.getGameTime();
        else if (!pause && take.pausedAt >= 0) {
            take.pauses.add(new long[]{take.pausedAt, level.getGameTime()});
            take.pausedAt = -1;
        }
        Take.save();
        return null;
    }

    static String status() {
        String s = "Attacker: " + attackerName + " | Defender: " + defenderName + " | Camera: " + mode()
                + " | Distance: " + (int) config.stagingDistance + " | Saved takes: " + Take.ALL.size();
        if (take == null) return s + " | Idle";
        return s + " | Scene " + Timeline.sceneAt(script(0)) + " of 4" + (take.pausedAt >= 0 ? " (paused)" : "");
    }

    static String mode() {
        if (cameraMode != null) return cameraMode;
        return inReplay() ? "free" : config.cameraMode;
    }

    private static void releaseCamera() {
        if (previousCamera != null) Minecraft.getInstance().options.setCameraType(previousCamera);
        previousCamera = null;
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) return;
        long now = mc.level.getGameTime();
        if (take == null) {
            // In a replay, saved takes start by themselves at their recorded world time
            if (!inReplay()) return;
            for (Take t : Take.ALL) {
                long e = t.elapsed(now);
                if (now >= t.start && now < t.end && e < t.config.timeline().realLength() + 1200
                        && find(mc, t.attacker) != null && find(mc, t.defender) != null) begin(mc, t);
            }
            if (take == null) return;
        }
        if (inReplay() && (now < take.start || now >= take.end)) { clear(); return; }
        Avatar a = find(mc, take.attacker), d = find(mc, take.defender);
        if (a == null || d == null) { clear(); return; }
        attackerId = a.getId();
        defenderId = d.getId();

        frozen = now == lastGameTime || take.pausedAt >= 0;
        lastGameTime = now;
        elapsed = take.elapsed(now);
        double script = timeline.scriptAt(elapsed);
        if (cameraActive()) {
            if (previousCamera == null) previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else {
            releaseCamera();
        }
        // Seeking: drop leftovers and do not fire every skipped event at once
        if (script < lastScript || script - lastScript > 40) {
            EffectsDirector.clear();
            GroundCracks.clear();
            lastScript = script;
        }
        EffectsDirector.tick(mc, lastScript, script, frozen);
        lastScript = script;
    }

    public static boolean active() { return take != null; }

    public static boolean cameraActive() {
        return take != null && "cinematic".equals(mode()) && elapsed < timeline.realLength() + HOLD_TICKS;
    }

    private static float frame(float partial) { return frozen ? 0 : partial; }
    public static double script(float partial) { return timeline.scriptAt(elapsed + frame(partial)); }
    public static double seconds(float partial) { return (elapsed + frame(partial)) / 20.0; }
    public static float half() { return take.config.stagingDistance / 2; }

    public static boolean isFighter(int id) { return take != null && (id == attackerId || id == defenderId); }

    public static boolean localPlayerLocked() {
        var p = Minecraft.getInstance().player;
        return p != null && !inReplay() && isFighter(p.getId());
    }

    public static boolean isAttacker(int id) { return attackerId == id; }
    public static float yaw(boolean attacker) { return attacker ? take.yaw : take.yaw + 180; }

    public static float[] pose(boolean attacker, double t) {
        float[] out = new float[Choreography.CHANNELS];
        Choreography.sample(attacker, t, half(), out);
        return out;
    }

    /** Arena coordinates (along axis, height, sideways) to world space. */
    public static Vec3 world(double u, double v, double w) {
        double r = Math.toRadians(take.yaw);
        double fx = -Math.sin(r), fz = Math.cos(r);
        return new Vec3(take.x + fx * u - fz * w, take.y + v, take.z + fz * u + fx * w);
    }

    public static Vec3 position(boolean attacker, double t) {
        float[] p = pose(attacker, t);
        return world(p[Choreography.U], p[Choreography.V], attacker ? p[Choreography.S] : -p[Choreography.S]);
    }
}
