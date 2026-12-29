package dev.pixy.dualclash.timeline;

/** Camera script: {tick, camU, camSide, camHeight, targetU, targetSide, targetHeight, fov}. */
public final class Shots {
    private static float[][] keys(float h) {
        float land = -.3f + 11f * (h >= 20 ? 1 : .5f), end = Choreography.finalDefenderU(h);
        return new float[][]{
            {0, 0, h * 1.25f, h * .3f + 2, 0, 0, 1, 70},           // wide: full staging distance
            {40, 0, h * 1.15f, h * .25f + 2, 0, 0, 1, 70},
            {41, -h * .8f, 5, 1.8f, -h * .75f, 0, 1.2f, 60},       // side tracking: approach
            {129, -h * .45f, 5, 1.8f, -h * .45f, 0, 1.2f, 60},
            {130, -.5f, 1.2f, 1.6f, -h * .5f, 0, 1.2f, 55},        // front: sprint
            {166, .5f, 1.8f, 1.8f, -3.6f, 0, 1.3f, 55},
            {180, 0, 3.4f, 2, 0, 0, 2, 50},                        // close: wind up
            {204, 0, 3.0f, 2, 0, 0, 2.1f, 48},                     // side: collision
            {232, 0, 11, 3, 0, 0, 1, 72},                          // wide: shockwave
            {280, 0, 7, 2, 0, 0, 1, 68},
            {281, -.5f, 6, 1.6f, 0, 0, 1, 65},                     // both fighters
            {325, 2.5f, 3.2f, .35f, 2.5f, 0, .8f, 60},             // low: sinking
            {385, -2.5f, 4, .5f, -3.4f, 0, .4f, 62},
            {406, -5.8f, 2.6f, .4f, -3.2f, 0, 1, 64},              // ground: emergence
            {418, -5.4f, 2.2f, 2, -2.6f, 0, 1.2f, 58},             // behind the kicker
            {432, -2.9f, 2.4f, 1.6f, -2.9f, 0, 1.2f, 45},          // close: block
            {460, -2.8f, 2.7f, 1.6f, -2.8f, 0, 1.2f, 50},
            {520, 0, 9, 2.5f, 0, 0, 1, 68},
            {600, 0, 12, 3, 0, 0, 1, 70},                          // wide: preparing
            {601, -5, 2.5f, .35f, -1, 0, 1, 65},                   // low: low kick
            {626, 2.8f, 3, 2.4f, .3f, 0, 1.2f, 60},                // air: flying kick
            {640, 0, 3.2f, .9f, 0, 0, 1, 48},                      // side: collision
            {664, 0, 3.6f, 1, 0, 0, 1, 52},
            {700, 0, 12, 4.5f, 0, 0, 1, 75},                       // wide: atmosphere
            {800, -2, 10, 3, 0, 0, 1, 70},
            {860, 0, 4, 1.5f, 0, 0, 1.2f, 60},                     // medium: exchange
            {912, -.2f, 2.6f, 1.3f, 0, 0, 1, 45},                  // close: hand on leg
            {940, -.2f, 2.8f, 1.4f, 0, 0, 1.1f, 48},
            {941, -.6f, 5, 2.6f, -.6f, 0, 1.2f, 65},               // swing
            {988, -1.5f, 5.5f, 2.6f, -.6f, 0, 1.3f, 65},
            {1018, land * .5f, 9, 2.6f, land * .5f, 0, 1.2f, 72},  // side tracking: throw
            {1050, land * .5f, 11, 3.5f, land * .5f, 0, 1, 72},    // wide: chase
            {1062, land - .4f, 3.4f, 1.6f, land - .4f, 0, 1.4f, 55},
            {1077, land - .3f, 2.0f, 1.55f, land - .3f, 0, 1.55f, 38}, // close: chin punch
            {1084, land - .3f, 2.2f, 1.6f, land, 0, 1.6f, 40},
            {1122, (land + end) / 2, 9, 3, (land + end) / 2, 0, 1, 70},
            {1150, land - 6, 3.5f, 2.6f, (land + end) / 2, 0, .8f, 66}, // final wide
            {1200, land - 7.5f, 4.2f, 3.4f, (land + end) / 2, 0, .7f, 66},
        };
    }

    private static float cachedHalf = -1;
    private static float[][] cached;

    public static float[] sample(double t, float half) {
        if (half != cachedHalf) { cached = keys(half); cachedHalf = half; }
        float[][] k = cached;
        int i = 1;
        while (i < k.length - 1 && k[i][0] < t) i++;
        float[] a = k[i - 1], b = k[i];
        float x = (float) Math.max(0, Math.min(1, (t - a[0]) / (b[0] - a[0])));
        // Keys one tick apart are deliberate cuts
        if (b[0] - a[0] <= 1) x = t >= b[0] ? 1 : 0;
        float e = x * x * (3 - 2 * x);
        float[] out = new float[8];
        for (int c = 0; c < 8; c++) out[c] = a[c] + (b[c] - a[c]) * e;
        return out;
    }

    private Shots() {}
}
