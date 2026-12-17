package com.darkrealm.fx;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Utilidades de partículas, sonidos y títulos (VFX/SFX) del lado del servidor. */
public final class Fx {
    private Fx() {}

    public static final DustParticleOptions ICE_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.85F, 1.0F), 1.4F);
    public static final DustParticleOptions FROST_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.97F, 1.0F), 1.0F);
    public static final DustParticleOptions SHADOW_DUST = new DustParticleOptions(new Vector3f(0.35F, 0.05F, 0.55F), 1.5F);
    public static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.7F, 0.02F, 0.05F), 1.3F);
    public static final BlockParticleOption ICE_BLOCK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    /** Envía partículas visibles hasta 96 bloques (más que el límite normal de 32). */
    public static void particles(ServerLevel level, ParticleOptions p, double x, double y, double z,
                                 int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(x, y, z) < 96 * 96) {
                level.sendParticles(sp, p, true, x, y, z, count, dx, dy, dz, speed);
            }
        }
    }

    /** Partícula con velocidad propia (count = 0 => dx,dy,dz son la dirección). */
    public static void moving(ServerLevel level, ParticleOptions p, double x, double y, double z,
                              double vx, double vy, double vz, double speed) {
        particles(level, p, x, y, z, 0, vx, vy, vz, speed);
    }

    /** Anillo horizontal de partículas. */
    public static void ring(ServerLevel level, ParticleOptions p, Vec3 c, double radius, int points, double angleOffset) {
        for (int i = 0; i < points; i++) {
            double a = angleOffset + (Math.PI * 2 * i) / points;
            particles(level, p, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    /** Anillo que se expande hacia afuera. */
    public static void burstRing(ServerLevel level, ParticleOptions p, Vec3 c, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2 * i) / points;
            moving(level, p, c.x, c.y, c.z, Math.cos(a), 0.05, Math.sin(a), speed);
        }
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent s, SoundSource src, float vol, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, s, src, vol, pitch);
    }

    public static void title(ServerPlayer p, Component title, Component subtitle, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    /**
     * Círculo mágico de hielo estilo anime: runas girando, pilar de escarcha y estallido final.
     * onSummon se ejecuta en el estallido (ahí se crea el monstruo).
     */
    public static void iceSummonCircle(ServerLevel level, Vec3 c, Runnable onSummon) {
        sound(level, c, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5F, 0.6F);
        sound(level, c, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 1.8F);
        final int dur = 34;
        FxScheduler.schedule(dur, t -> {
            double prog = t / (double) dur;
            double spin = t * 0.22;
            Vec3 g = c.add(0, 0.1, 0);
            ring(level, ICE_DUST, g, 1.6, 18, spin);
            ring(level, FROST_DUST, g, 1.0, 10, -spin * 1.5);
            // estrella de 6 puntas
            if (t % 2 == 0) {
                for (int k = 0; k < 6; k++) {
                    double a = spin + k * Math.PI / 3;
                    for (int s = 0; s <= 4; s++) {
                        double f = s / 4.0;
                        double ax = Math.cos(a) * 1.6, az = Math.sin(a) * 1.6;
                        double bx = Math.cos(a + 2 * Math.PI / 3) * 1.6, bz = Math.sin(a + 2 * Math.PI / 3) * 1.6;
                        particles(level, ICE_DUST, g.x + ax + (bx - ax) * f, g.y, g.z + az + (bz - az) * f, 1, 0, 0, 0, 0);
                    }
                }
            }
            // espiral ascendente
            double h = prog * 3.0;
            for (int k = 0; k < 3; k++) {
                double a = spin * 2 + k * (Math.PI * 2 / 3);
                particles(level, ParticleTypes.SNOWFLAKE, c.x + Math.cos(a) * 0.8, c.y + h, c.z + Math.sin(a) * 0.8, 1, 0, 0, 0, 0);
            }
            if (t % 6 == 0) sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, 0.6F + (float) prog);
        }, () -> {
            particles(level, ParticleTypes.FLASH, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
            particles(level, ICE_BLOCK, c.x, c.y + 1.0, c.z, 70, 0.4, 1.0, 0.4, 0.25);
            particles(level, ParticleTypes.SNOWFLAKE, c.x, c.y + 1.2, c.z, 60, 0.6, 1.2, 0.6, 0.08);
            burstRing(level, ParticleTypes.CLOUD, c.add(0, 0.2, 0), 24, 0.35);
            for (int i = 0; i < 12; i++) moving(level, ParticleTypes.END_ROD, c.x, c.y + 0.2, c.z, 0, 1, 0, 0.3 + i * 0.05);
            sound(level, c, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 0.5F);
            sound(level, c, SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
            sound(level, c, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.5F);
            if (onSummon != null) onSummon.run();
        });
    }

    /** Portal de sombras para las invasiones. */
    public static void shadowPortal(ServerLevel level, Vec3 c, Runnable onSpawn) {
        sound(level, c, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5F, 0.7F);
        final int dur = 30;
        FxScheduler.schedule(dur, t -> {
            double spin = t * 0.25;
            Vec3 g = c.add(0, 0.1, 0);
            ring(level, ParticleTypes.SOUL_FIRE_FLAME, g, 1.3, 10, spin);
            ring(level, SHADOW_DUST, g, 0.8, 8, -spin);
            particles(level, ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1.0, c.z, 4, 0.3, 0.8, 0.3, 0.02);
            if (t % 3 == 0) particles(level, ParticleTypes.SCULK_SOUL, c.x, c.y + 0.3, c.z, 1, 0.4, 0.1, 0.4, 0.02);
        }, () -> {
            particles(level, ParticleTypes.LARGE_SMOKE, c.x, c.y + 1.0, c.z, 25, 0.4, 0.8, 0.4, 0.03);
            particles(level, ParticleTypes.SOUL, c.x, c.y + 1.0, c.z, 15, 0.4, 0.8, 0.4, 0.05);
            particles(level, ParticleTypes.WITCH, c.x, c.y + 1.0, c.z, 20, 0.4, 0.8, 0.4, 0.1);
            sound(level, c, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.2F, 0.6F);
            sound(level, c, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F, 0.5F);
            if (onSpawn != null) onSpawn.run();
        });
    }
}
