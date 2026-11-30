package dev.dragonhearts;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Draws the Wisp's body with particles: a black disc, a white square spiral on it,
 * and a white square in the middle. The picture always turns to face each viewer.
 */
public final class WispRenderer {

    /** Distance between spiral lines, in disc radii. */
    private static final double STEP = 0.16;
    /** Half the width of the white center square, in disc radii. */
    private static final double CENTER_HALF = 0.065;
    /** Spacing of the particles along the spiral, in disc radii. */
    private static final double SAMPLE_SPACING = 0.07;

    private static final Color WHITE = Color.fromRGB(255, 255, 255);
    // Not pure 0,0,0 - black dust is unreliable on some clients.
    private static final Color BLACK = Color.fromRGB(4, 4, 4);

    /** Spiral points as (right, up) offsets in disc radii. */
    private final List<double[]> spiral = new ArrayList<>();

    public WispRenderer() {
        buildSpiral();
    }

    private void buildSpiral() {
        int[][] dirs = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}; // up, left, down, right
        int[] lengths = {1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8};

        // Start one step out from the center so a dark gap surrounds the white square.
        double x = 1;
        double y = 0;
        spiral.add(new double[]{x * STEP, y * STEP});

        double spacing = SAMPLE_SPACING / STEP;
        for (int i = 0; i < lengths.length; i++) {
            int[] d = dirs[i % 4];
            int len = lengths[i];
            for (double s = spacing; s <= len + 1.0E-9; s += spacing) {
                spiral.add(new double[]{(x + d[0] * s) * STEP, (y + d[1] * s) * STEP});
            }
            x += d[0] * len;
            y += d[1] * len;
            spiral.add(new double[]{x * STEP, y * STEP}); // exact corner
        }
    }

    /**
     * Sends one frame of the Wisp to one viewer.
     *
     * @param center   middle of the body
     * @param radius   radius of the black disc in blocks
     * @param frame    frame counter (drives the bobbing and which spiral points are sent)
     * @param interval ticks between frames
     */
    public void render(Player viewer, Location center, double radius, int frame, int interval) {
        if (center.getWorld() == null || !viewer.getWorld().equals(center.getWorld())) {
            return;
        }

        // Turn the flat picture to face the viewer.
        double dx = viewer.getLocation().getX() - center.getX();
        double dz = viewer.getLocation().getZ() - center.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        double nx = 0;
        double nz = 1;
        if (len > 1.0E-4) {
            nx = dx / len;
            nz = dz / len;
        }
        double rx = nz;   // the viewer's right
        double rz = -nx;

        double bob = Math.sin(frame * interval * 0.08) * 0.06 * radius;
        double cx = center.getX();
        double cy = center.getY() + bob;
        double cz = center.getZ();

        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        // Black disc (slightly behind the white parts so the white always reads on top).
        int discCount = (int) Math.min(60, Math.max(24, 20 * radius * radius));
        Particle.DustOptions black = new Particle.DustOptions(BLACK, (float) Math.min(4.0, 1.5 + radius * 0.8));
        for (int i = 0; i < discCount; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(rnd.nextDouble()) * radius;
            double u = Math.cos(a) * r;
            double v = Math.sin(a) * r;
            viewer.spawnParticle(Particle.DUST, cx + rx * u - nx * 0.05, cy + v, cz + rz * u - nz * 0.05,
                    1, 0, 0, 0, 0, black);
        }

        // White square spiral. A third of the points are sent each frame; the
        // particles live long enough that the whole spiral stays visible.
        Particle.DustOptions white = new Particle.DustOptions(WHITE, (float) Math.min(2.5, 0.9 + radius * 0.35));
        int phase = frame % 3;
        for (int i = phase; i < spiral.size(); i += 3) {
            double[] p = spiral.get(i);
            double u = p[0] * radius;
            double v = p[1] * radius;
            viewer.spawnParticle(Particle.DUST, cx + rx * u + nx * 0.05, cy + v, cz + rz * u + nz * 0.05,
                    1, 0, 0, 0, 0, white);
        }

        // White square in the middle.
        double h = CENTER_HALF * radius;
        Particle.DustOptions middle = new Particle.DustOptions(WHITE, (float) Math.min(3.0, 1.1 + radius * 0.5));
        for (int i = 0; i < 5; i++) {
            double u = (rnd.nextDouble() * 2 - 1) * h;
            double v = (rnd.nextDouble() * 2 - 1) * h;
            viewer.spawnParticle(Particle.DUST, cx + rx * u + nx * 0.06, cy + v, cz + rz * u + nz * 0.06,
                    1, 0, 0, 0, 0, middle);
        }
    }
}
