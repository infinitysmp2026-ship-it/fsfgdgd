package dev.pixy.dualclash.timeline;

import java.util.ArrayList;
import java.util.List;

/**
 * All animation data. u = blocks along the fight axis (attacker starts negative), v = height,
 * s = sideways toward the fighter's own right, SPIN = turn to the left. Angles are degrees.
 */
public final class Choreography {
    public static final int U = 0, V = 1, S = 2, PITCH = 3, SPIN = 4, CROUCH = 5, TWIST = 6, HEAD = 7,
            RAX = 8, RAY = 9, RAZ = 10, LAX = 11, LAY = 12, LAZ = 13, RLX = 14, RLZ = 15, LLX = 16, LLZ = 17,
            GAIT = 18;
    public static final int CHANNELS = 19;

    private record Key(float t, float[] v, int ease) {}
    private static final int SMOOTH = 0, STRIKE = 1, LINEAR = 2;

    private static final float[] IDLE = {RAX, -10, RAZ, 6, LAX, -10, LAZ, -6};
    private static final float[] WALK = {GAIT, .8f, PITCH, 5, CROUCH, .12f, RAX, -25, LAX, -35, RAZ, 8, LAZ, -8};
    private static final float[] SPRINT = {GAIT, 1.4f, PITCH, 30, HEAD, -22, RAX, 15, RAZ, 14, LAX, 15, LAZ, -14};
    private static final float[] STANCE = {CROUCH, .45f, PITCH, 6, RAX, -55, RAY, -15, LAX, -70, LAY, 25, RLX, 20, RLZ, 8, LLX, -22, LLZ, -8};
    private static final float[] WINDUP = {PITCH, 14, TWIST, 38, RAX, 35, RAZ, 28, LAX, -80, LAY, 20, RLX, 40, LLX, -40};
    private static final float[] PUNCH = {PITCH, 18, TWIST, -28, RAX, -90, RAY, -5, LAX, 25, LAZ, -20, RLX, 38, LLX, -32};
    private static final float[] BLOCK = {CROUCH, .35f, PITCH, -6, RAX, -100, RAY, -38, LAX, -100, LAY, 38, RLX, 25, RLZ, 8, LLX, -18, LLZ, -8};
    private static final float[] KICK = {PITCH, -28, HEAD, 20, RAX, 25, RAZ, 45, LAX, -20, LAZ, -55, RLX, -90, LLX, 8};
    private static final float[] LOWKICK = {PITCH, -20, HEAD, 18, CROUCH, .2f, RAX, 30, RAZ, 40, LAX, -30, LAZ, -45, RLX, -85, LLX, 10};
    private static final float[] FLYKICK = {PITCH, -10, HEAD, 12, RAX, 40, RAZ, 65, LAX, -40, LAZ, -65, RLX, -40, LLX, 35};
    private static final float[] TUCK = {PITCH, -8, RAX, -40, RAZ, 40, LAX, -40, LAZ, -40, RLX, -65, LLX, -35};
    private static final float[] AIRBORNE = {HEAD, -15, RAX, -150, RAZ, 45, LAX, -140, LAZ, -45, RLX, -40, RLZ, 14, LLX, -15, LLZ, -14};
    private static final float[] GRAB = {CROUCH, .35f, PITCH, -8, RAX, -82, RAY, -16, LAX, -82, LAY, 16, RLX, 24, RLZ, 14, LLX, -24, LLZ, -14};
    private static final float[] HELD = {HEAD, 30, RAX, -165, RAZ, 35, LAX, -155, LAZ, -35, RLX, -8, LLX, -30, LLZ, -20};
    private static final float[] CHINPUNCH = {PITCH, -6, TWIST, -40, HEAD, -12, RAX, -122, RAY, -6, LAX, 40, LAZ, -25, RLX, 32, LLX, -30};
    private static final float[] DOWN = {PITCH, -90, V, -.63f, RAX, -8, RAZ, 75, LAX, -4, LAZ, -55, RLZ, 10, LLZ, -16};
    private static final float[] VICTORY = {PITCH, -3, HEAD, 10, RAX, -20, RAZ, 14, LAX, -20, LAZ, -14, RLZ, 8, LLZ, -8, CROUCH, .1f};

    private static final class Track {
        final List<Key> keys = new ArrayList<>();

        Track k(float t, float u, float[] pose, float... extra) { return add(t, u, SMOOTH, pose, extra); }
        Track hit(float t, float u, float[] pose, float... extra) { return add(t, u, STRIKE, pose, extra); }
        Track lin(float t, float u, float[] pose, float... extra) { return add(t, u, LINEAR, pose, extra); }

        private Track add(float t, float u, int ease, float[] pose, float[] extra) {
            float[] v = new float[CHANNELS];
            v[U] = u;
            for (int i = 0; i < pose.length; i += 2) v[(int) pose[i]] = pose[i + 1];
            for (int i = 0; i < extra.length; i += 2) v[(int) extra[i]] = extra[i + 1];
            keys.add(new Key(t, v, ease));
            return this;
        }
    }

    private static float builtFor = -1;
    private static Track attackerTrack, defenderTrack;

    /** Throw and knockback distances shrink on the small preset. */
    private static float reach(float half) { return half >= 20 ? 1f : 0.5f; }

    public static float finalDefenderU(float half) { return -.3f + 19.3f * reach(half); }

    private static void build(float half) {
        if (half == builtFor) return;
        builtFor = half;
        float h = half, k = reach(half);
        Track a = attackerTrack = new Track(), d = defenderTrack = new Track();
        // Scene 1: stance, walk half the way, sprint, jump, fists meet at u=0, recoil
        for (int side = -1; side <= 1; side += 2) {
            Track f = side < 0 ? a : d;
            f.k(0, side * h, IDLE).k(20, side * h, STANCE).lin(30, side * h * .99f, WALK)
             .lin(130, side * h * .5f, WALK).lin(166, side * 3.6f, SPRINT)
             .lin(172, side * 2.9f, STANCE, CROUCH, 1f, PITCH, 25)
             .lin(180, side * 1.5f, WINDUP, V, 1.3f, S, -.3f, SPIN, -18)
             .hit(188, side * .7f, PUNCH, V, 1.45f, S, -.3f)
             .k(202, side * .7f, PUNCH, V, 1.45f, S, -.3f)
             .k(216, side * 2.4f, AIRBORNE, V, 1.6f, PITCH, -40)
             .k(234, side * 3.8f, TUCK, V, 0f).k(244, side * 4.1f, STANCE, CROUCH, 1f)
             .k(270, side * 2.5f, STANCE).k(280, side * 2.5f, STANCE);
        }
        // Scene 2: defender sinks, travels behind, bursts out and kicks; attacker turns and blocks
        a.k(345, -2.5f, STANCE).k(385, -2.5f, STANCE, HEAD, 30).k(405, -2.5f, STANCE, HEAD, -5)
         .k(418, -2.5f, STANCE, SPIN, 180).hit(425, -2.5f, BLOCK, SPIN, 180).k(455, -2.25f, BLOCK, SPIN, 180)
         .k(475, -2.5f, STANCE, SPIN, 180).k(500, -2.5f, STANCE).k(520, -2.5f, STANCE);
        d.k(305, 2.5f, STANCE).k(325, 2.5f, STANCE, CROUCH, 1f, PITCH, 35).k(345, 2.5f, TUCK, V, -2.4f)
         .lin(390, -3.75f, TUCK, V, -2.4f, SPIN, 180).k(400, -3.75f, TUCK, V, -2.4f, SPIN, 180)
         .hit(414, -3.75f, STANCE, V, .1f, CROUCH, .8f, SPIN, 180)
         .hit(425, -3.45f, KICK, V, .15f, SPIN, 180).k(455, -3.6f, KICK, SPIN, 180)
         .k(470, -3.9f, STANCE, SPIN, 180).k(485, -1f, TUCK, V, 2.6f, PITCH, 150, SPIN, 180)
         .k(500, 2.5f, STANCE, PITCH, 360, SPIN, 360).k(520, 2.5f, STANCE, PITCH, 360, SPIN, 360);
        // Scene 3: separate, sprint, low kick meets flying kick at (0, 0.9), knocked apart
        a.k(560, -6f, STANCE).k(600, -6f, STANCE, CROUCH, .9f).lin(628, -2f, SPRINT)
         .hit(640, -.68f, LOWKICK, S, -.12f).k(662, -.68f, LOWKICK, S, -.12f)
         .k(690, -3f, STANCE, PITCH, -20).k(720, -3f, STANCE, CROUCH, .8f).k(800, -3f, STANCE);
        d.k(560, 6f, STANCE, PITCH, 360).k(600, 6f, STANCE, CROUCH, .9f).lin(620, 3f, SPRINT)
         .lin(630, 1.6f, TUCK, V, 1.3f).hit(640, .55f, FLYKICK, V, .6f, S, -.12f).k(662, .55f, FLYKICK, V, .6f, S, -.12f)
         .k(678, 2.2f, AIRBORNE, V, 1.2f, PITCH, -50).k(698, 3f, STANCE, CROUCH, 1f).k(800, 3f, STANCE);
        // Scene 4: exchange, leg catch, swing, throw, chase, chin punch, victory
        a.k(830, -1f, STANCE).k(845, -1f, STANCE).k(855, -.8f, WINDUP).hit(862, -.65f, PUNCH).k(875, -.9f, STANCE)
         .hit(885, -.9f, BLOCK).k(898, -.9f, STANCE).hit(912, -.6f, GRAB).k(930, -.6f, GRAB)
         .k(948, -.6f, GRAB, CROUCH, 0f, PITCH, -18);
        d.k(830, 1f, STANCE).k(845, 1f, STANCE).hit(862, .8f, BLOCK).k(875, .9f, WINDUP).hit(885, .7f, PUNCH)
         .k(898, .9f, STANCE).hit(912, .65f, KICK, S, -.1f).k(930, .65f, KICK, S, -.1f)
         .k(948, .6f, HELD, V, .7f, PITCH, -82);
        // One full swing. Attacker turns, defender orbits at radius 1.2
        for (int i = 1; i <= 4; i++) {
            float phi = i * 90;
            double r = Math.toRadians(phi);
            float t = 948 + i * 10;
            a.lin(t, -.6f, GRAB, CROUCH, 0f, PITCH, -18, SPIN, phi);
            d.lin(t, -.6f + 1.2f * (float) Math.cos(r), HELD, V, .7f, PITCH, -82,
                    S, 1.2f * (float) Math.sin(r), SPIN, phi);
        }
        float landed = -.3f + 11f * k, strike = landed - .8f, end = finalDefenderU(half);
        a.k(1000, -.6f, PUNCH, SPIN, 360, PITCH, 25).k(1012, -.6f, STANCE, SPIN, 360)
         .lin(1022, -.3f, SPRINT, SPIN, 360).lin(1060, strike - 1f, SPRINT, SPIN, 360)
         .k(1068, strike - .2f, WINDUP, SPIN, 360, CROUCH, .6f)
         .hit(1075, strike, CHINPUNCH, SPIN, 360).k(1100, strike, CHINPUNCH, SPIN, 360)
         .k(1135, strike, STANCE, SPIN, 360).k(1165, strike, VICTORY, SPIN, 360).k(1200, strike, VICTORY, SPIN, 360);
        d.lin(1000, 3f * k, AIRBORNE, V, 1.8f, PITCH, -170, SPIN, 360)
         .lin(1018, 8f * k, AIRBORNE, V, 1.3f, PITCH, -330, SPIN, 360)
         .k(1030, landed - .5f, TUCK, V, -.2f, PITCH, -360, SPIN, 360)
         .k(1048, landed, STANCE, CROUCH, 1f, PITCH, -340, SPIN, 360)
         .k(1070, landed, STANCE, PITCH, -360, SPIN, 360)
         .k(1075, landed, STANCE, PITCH, -360, SPIN, 360)
         .lin(1079, landed + .25f, STANCE, PITCH, -378, HEAD, -55, SPIN, 360)
         .lin(1092, landed + 3f * k, AIRBORNE, V, 1.8f, PITCH, -420, HEAD, -45, SPIN, 360)
         .lin(1108, landed + 6f * k, AIRBORNE, V, 1.2f, PITCH, -445, SPIN, 360)
         .hit(1122, end - .4f, DOWN, PITCH, -450, SPIN, 360)
         .k(1140, end, DOWN, PITCH, -450, SPIN, 360).k(1200, end, DOWN, PITCH, -450, SPIN, 360);
    }

    /** Fills out[] with the pose at script tick t. half is half the staging distance. */
    public static synchronized void sample(boolean attacker, double t, float half, float[] out) {
        build(half);
        List<Key> keys = (attacker ? attackerTrack : defenderTrack).keys;
        int i = 1;
        while (i < keys.size() - 1 && keys.get(i).t < t) i++;
        Key a = keys.get(i - 1), b = keys.get(i);
        float x = (float) Math.max(0, Math.min(1, (t - a.t) / (b.t - a.t)));
        float e = b.ease == LINEAR ? x : b.ease == STRIKE ? x * x * x : x * x * (3 - 2 * x);
        for (int c = 0; c < CHANNELS; c++) out[c] = a.v[c] + (b.v[c] - a.v[c]) * e;
        if (out[GAIT] > 0) {
            // Step phase follows distance travelled, so feet do not slide
            float swing = (float) Math.sin(out[U] * 2.2) * out[GAIT];
            out[RLX] += 38 * swing;
            out[LLX] -= 38 * swing;
            out[RAX] -= 30 * swing;
            out[LAX] += 30 * swing;
            out[V] += (float) Math.abs(Math.cos(out[U] * 2.2)) * .06f * out[GAIT];
        }
    }

    private Choreography() {}
}
