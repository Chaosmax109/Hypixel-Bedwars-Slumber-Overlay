package de.slumberoverlay;

import java.util.List;
import java.util.function.Supplier;
import net.labymod.api.Laby;
import net.labymod.api.client.gui.textures.TexturesCommon;
import net.labymod.api.client.render.matrix.Stack;
import net.labymod.api.client.render.state.world.CameraSnapshot;
import net.labymod.api.client.world.object.AbstractWorldObject;
import net.labymod.api.client.world.object.snapshot.AbstractWorldObjectSnapshot;
import net.labymod.api.client.world.object.submit.WorldObjectSubmitter;
import net.labymod.api.laby3d.pipeline.RenderStates;
import net.labymod.api.laby3d.pipeline.material.LevelMaterial;
import net.labymod.api.laby3d.pipeline.material.Material;
import net.labymod.api.laby3d.render.queue.SubmissionCollector;
import net.labymod.api.laby3d.renderer.snapshot.Extras;
import net.labymod.api.util.math.vector.DoubleVector3;
import net.labymod.laby3d.api.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** Pulsierender Leuchtrahmen mit schwebendem Diamanten um NPCs. Waende verdecken ihn wie alles andere. */
final class NpcGlow extends AbstractWorldObject {
    private static final int RENDER_ORDER = 1000;
    private static final double HALF = 0.5, HEIGHT = 2.05, DOOR_HALF = 1.5, DOOR_HEIGHT = 4, DOOR_GEM_Y = 1.8, CORE = 0.02, GLOW = 0.055;
    private static final double GEM_Y = 3.6, GEM_RADIUS = 0.22, GEM_HEIGHT = 0.36;
    private final Supplier<List<Marker>> markers;

    /** Mitte am Boden, halbe Breite, Hoehe und Hoehe des Diamanten. */
    record Marker(double x, double y, double z, double half, double height, double gemY, int rgb) {
        static Marker npc(double x, double feet, double z, int rgb) { return new Marker(x, feet, z, HALF, HEIGHT, GEM_Y, rgb); }

        /** Die Tueren im Hotel sind drei Bloecke breit und vier hoch, der Diamant schwebt unter dem Schild. */
        static Marker door(double x, double floor, double z, int rgb) {
            return new Marker(x, floor, z, DOOR_HALF, DOOR_HEIGHT, DOOR_GEM_Y, rgb);
        }
    }

    private NpcGlow(Supplier<List<Marker>> markers) {
        super(new DoubleVector3(0, 0, 0));
        this.markers = markers;
    }

    static void register(Supplier<List<Marker>> markers) {
        Laby.references().worldObjectDispatcher().registerSubmitter(NpcGlow.class, new Submitter());
        Laby.references().worldObjectRegistry().register("slumberoverlay_npcs", new NpcGlow(markers));
    }

    @Override public boolean canBeCulled() { return false; }

    /** x, y, z ist der Weltursprung aus Sicht der Kamera. */
    private static final class Snapshot extends AbstractWorldObjectSnapshot {
        private final List<Marker> markers;

        Snapshot(double x, double y, double z, int light, List<Marker> markers) {
            super(x, y, z, light, Extras.empty());
            this.markers = markers;
        }
    }

    private static final class Submitter extends WorldObjectSubmitter<NpcGlow, Snapshot> {
        @Override public Snapshot createSnapshot(NpcGlow glow, double x, double y, double z, int light, CameraSnapshot camera) {
            return new Snapshot(x, y, z, light, glow.markers.get());
        }

        @Override public void submit(Stack stack, SubmissionCollector collector, Snapshot snapshot) {
            if (snapshot.markers.isEmpty()) return;
            Material material = LevelMaterial.builder(RenderStates.DEBUG_BOXES).setTexture(0, TexturesCommon.WHITE).build();
            double seconds = System.nanoTime() / 1e9;
            collector.order(RENDER_ORDER).submitCustomGeometry(stack, material, (matrix, out) -> {
                Shape shape = new Shape(matrix, out);
                for (Marker m : snapshot.markers) {
                    shape.marker(snapshot.x() + m.x(), snapshot.y() + m.y(), snapshot.z() + m.z(), m, seconds);
                }
            });
        }
    }

    private record Shape(Matrix4f matrix, VertexConsumer out) {
        void marker(double x, double y, double z, Marker m, double seconds) {
            int rgb = m.rgb();
            double pulse = 0.5 + 0.5 * Math.sin(seconds * 4);
            frame(x, y, z, m, CORE, alpha(0.75 + 0.25 * pulse) | rgb);
            frame(x, y, z, m, GLOW, alpha(0.15 + 0.3 * pulse) | rgb);
            gem(x, y + m.gemY() + 0.12 * Math.sin(seconds * 2.5), z, seconds * 1.8, rgb);
        }

        private static int alpha(double value) { return (int) (value * 255) << 24; }

        /** Die zwoelf Kanten des Rahmens als duenne Balken. */
        private void frame(double x, double y, double z, Marker m, double t, int argb) {
            double half = m.half(), top = y + m.height();
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    double px = x + a * half, pz = z + b * HALF, py = b < 0 ? y + 0.03 : top;
                    box(px - t, y, pz - t, px + t, top, pz + t, argb);
                    box(x - half, py - t, z + a * HALF - t, x + half, py + t, z + a * HALF + t, argb);
                    box(px - t, py - t, z - HALF, px + t, py + t, z + HALF, argb);
                }
            }
        }

        private void gem(double x, double y, double z, double angle, int rgb) {
            for (int i = 0; i < 4; i++) {
                double a = angle + i * Math.PI / 2, b = a + Math.PI / 2;
                double ax = x + Math.cos(a) * GEM_RADIUS, az = z + Math.sin(a) * GEM_RADIUS;
                double bx = x + Math.cos(b) * GEM_RADIUS, bz = z + Math.sin(b) * GEM_RADIUS;
                int argb = 0xFF000000 | (i % 2 == 0 ? rgb : darker(rgb));
                quad(ax, y, az, bx, y, bz, x, y + GEM_HEIGHT, z, x, y + GEM_HEIGHT, z, argb);
                quad(ax, y, az, bx, y, bz, x, y - GEM_HEIGHT, z, x, y - GEM_HEIGHT, z, argb);
            }
        }

        private static int darker(int rgb) { return (rgb >> 1 & 0x7F7F7F) + (rgb >> 2 & 0x3F3F3F); }

        private void box(double x1, double y1, double z1, double x2, double y2, double z2, int c) {
            quad(x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1, c);
            quad(x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, c);
            quad(x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, c);
            quad(x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1, c);
            quad(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, c);
            quad(x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, c);
        }

        /** Rueckseiten werden nicht gezeichnet, deshalb kommt jede Flaeche in beiden Richtungen. */
        private void quad(double ax, double ay, double az, double bx, double by, double bz,
                          double cx, double cy, double cz, double dx, double dy, double dz, int argb) {
            vertex(ax, ay, az, argb); vertex(bx, by, bz, argb); vertex(cx, cy, cz, argb); vertex(dx, dy, dz, argb);
            vertex(dx, dy, dz, argb); vertex(cx, cy, cz, argb); vertex(bx, by, bz, argb); vertex(ax, ay, az, argb);
        }

        private void vertex(double x, double y, double z, int argb) { out.addVertex(matrix, x, y, z).setColor(argb); }
    }
}
