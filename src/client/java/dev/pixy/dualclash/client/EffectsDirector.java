package dev.pixy.dualclash.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class EffectsDirector {
    private static final class Ring {
        Vec3 centre; boolean ground; float size; int age;
        Ring(Vec3 c, boolean g, float s) { centre = c; ground = g; size = s; }
    }

    private static final List<Ring> RINGS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    public static float flash, shake, darkness;

    static void clear() { RINGS.clear(); flash = shake = darkness = 0; }

    static void tick(Minecraft mc, double from, double to, boolean frozen) {
        ClientLevel level = mc.level;
        // Atmosphere depends only on the script time, so seeking restores it exactly
        float mood = (float) Math.max(0, Math.min(1, (to - 645) / 80));
        if (to > 1140) mood *= (float) Math.max(.45, 1 - (to - 1140) / 100);
        darkness = mood * ClientFight.config.darkness;
        if (frozen) return;
        flash *= 0.6f;
        shake *= 0.82f;
        int fog = (int) (7 * mood * ClientFight.config.fogIntensity);
        for (int i = 0; i < fog; i++)
            spawn(level, i % 3 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.ASH,
                    ClientFight.world((RANDOM.nextDouble() - .5) * 30, RANDOM.nextDouble() * (i % 3 == 0 ? .4 : 4),
                            (RANDOM.nextDouble() - .5) * 18), new Vec3(0, .002, 0));

        if (crossed(from, to, 172)) { dust(level, ClientFight.position(true, 172), 15); dust(level, ClientFight.position(false, 172), 15); }
        if (crossed(from, to, 188)) { big(level, 0, 1.9, 1.3f, "entity.generic.explode"); }
        if (crossed(from, to, 244)) { dust(level, at(-4, 0), 20); dust(level, at(4, 0), 20); }
        if (crossed(from, to, 335)) { dust(level, at(2.5, 0), 60); sound(level, at(2.5, 0), "block.gravel.break", 2, .6f); }
        if (crossed(from, to, 404)) { dust(level, at(-3.75, 0), 110); RINGS.add(new Ring(at(-3.75, .1), true, .5f)); sound(level, at(-3.75, 0), "block.gravel.break", 3, .5f); }
        if (crossed(from, to, 425)) clash(level, at(-3, 1.2), .7f, "item.shield.block");
        if (crossed(from, to, 640)) big(level, 0, .9, 1.4f, "entity.generic.explode");
        if (crossed(from, to, 862) || crossed(from, to, 885)) clash(level, at(0, 1.3), .35f, "item.shield.block");
        if (crossed(from, to, 912)) sound(level, at(0, 1), "item.armor.equip_leather", 2, .7f);
        if (crossed(from, to, 988)) { RINGS.add(new Ring(at(-.6, .1), true, .6f)); sound(level, at(-.6, 1), "entity.player.attack.sweep", 3, .5f); }
        if (crossed(from, to, 1075)) {
            double u = ClientFight.position(false, 1075).subtract(at(0, 0)).dot(at(1, 0).subtract(at(0, 0)));
            big(level, u - .35, 1.55, 1.6f * ClientFight.config.finalKickStrength, "entity.warden.sonic_boom");
            sound(level, at(u, 0), "item.mace.smash_ground_heavy", 3, .6f);
            shake = 2.5f;
        }
        for (int t : new int[]{1030, 1122}) if (crossed(from, to, t)) {
            Vec3 land = ClientFight.position(false, t);
            dust(level, land, 60);
            sound(level, land, "entity.generic.big_fall", 2, .7f);
            shake = 1;
        }

        // Ground dust and trails behind fast movement
        if (within(to, 134, 188) || within(to, 602, 640) || within(to, 988, 1062) || within(to, 1076, 1122)) {
            for (int i = 0; i < 2; i++) {
                boolean attacker = i == 0;
                Vec3 p = ClientFight.position(attacker, to);
                if (p.distanceToSqr(ClientFight.position(attacker, from)) < .02) continue;
                spawn(level, ParticleTypes.POOF, p.add(0, .9, 0), Vec3.ZERO);
                dust(level, new Vec3(p.x, ClientFight.world(0, 0, 0).y, p.z), 2);
            }
        }

        float maxRadius = ClientFight.config.shockwaveRadius;
        RINGS.removeIf(r -> {
            r.age++;
            double radius = maxRadius * r.size * (1 - Math.pow(1 - r.age / 10.0, 2));
            int n = Math.round((24 + r.age * 3) * ClientFight.config.particleIntensity);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, c = Math.cos(a), s = Math.sin(a);
                // Vertical rings stand across the fight axis
                Vec3 dir = r.ground ? new Vec3(c, 0, s)
                        : ClientFight.world(0, s, c).subtract(ClientFight.world(0, 0, 0));
                spawn(level, r.ground ? ParticleTypes.CLOUD : ParticleTypes.END_ROD,
                        r.centre.add(dir.scale(radius)), dir.scale(0.06));
            }
            return r.age >= 10;
        });
    }

    /** A major collision: rings in the air and on the ground, dust thrown sideways, cracks. */
    private static void big(ClientLevel level, double u, double v, float size, String sound) {
        clash(level, at(u, v), size, sound);
        RINGS.add(new Ring(at(u, .1), true, 1.3f * size));
        for (int side = -1; side <= 1; side += 2)
            for (int r = 1; r <= 7; r++) dust(level, ClientFight.world(u, 0, side * r), 10);
        if (ClientFight.config.groundCracks) GroundCracks.impact(level, at(u, 0));
    }

    private static boolean crossed(double from, double to, int t) { return from < t && to >= t; }
    private static boolean within(double t, int a, int b) { return t >= a && t <= b; }
    private static Vec3 at(double u, double v) { return ClientFight.world(u, v, 0); }

    private static void clash(ClientLevel level, Vec3 p, float size, String sound) {
        RINGS.add(new Ring(p, false, 0.6f * size));
        flash = Math.min(1, 0.55f * size + 0.2f);
        shake = size;
        spawn(level, ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), p, Vec3.ZERO);
        spawn(level, ParticleTypes.EXPLOSION, p, Vec3.ZERO);
        for (int i = 0; i < 30 * ClientFight.config.particleIntensity; i++)
            spawn(level, ParticleTypes.CRIT, p, random(0.9));
        sound(level, p, sound, 2, 1.0f);
        sound(level, p, "entity.player.attack.crit", 2, 0.6f);
    }

    /** Dust and flying debris using whatever block is underfoot. */
    private static void dust(ClientLevel level, Vec3 p, int count) {
        BlockState ground = level.getBlockState(BlockPos.containing(p.x, p.y - 0.5, p.z));
        for (int i = 0; i < count * ClientFight.config.particleIntensity; i++) {
            Vec3 pos = p.add((RANDOM.nextDouble() - .5) * 1.8, 0.15, (RANDOM.nextDouble() - .5) * 1.8);
            if (!ground.isAir())
                spawn(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), pos, random(0.5).add(0, 0.5, 0));
            if (i % 4 == 0) spawn(level, ParticleTypes.POOF, pos, random(0.15));
        }
    }

    private static Vec3 random(double s) {
        return new Vec3((RANDOM.nextDouble() - .5) * s, (RANDOM.nextDouble() - .5) * s, (RANDOM.nextDouble() - .5) * s);
    }

    private static void spawn(ClientLevel level, ParticleOptions type, Vec3 p, Vec3 v) {
        if (ClientFight.config.particleIntensity > 0) level.addParticle(type, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static void sound(ClientLevel level, Vec3 p, String id, float volume, float pitch) {
        if (!ClientFight.config.sounds) return;
        level.playLocalSound(p.x, p.y, p.z, SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)),
                SoundSource.PLAYERS, volume, pitch, false);
    }
}
