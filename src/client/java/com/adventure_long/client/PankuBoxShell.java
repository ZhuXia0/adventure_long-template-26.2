package com.adventure_long.client;

import com.adventure_long.PankuCorners;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.OctahedralGroup;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class PankuBoxShell {
    private static final float CENTER_Y = 0.5F;
    private static final float CUT_EPSILON = 1.0E-4F;
    private static final float INTERIOR_U = 2040.0F / 2048;
    private static final float INTERIOR_V = 2040.0F / 2048;
    private final List<List<Face>> meshes = new ArrayList<>(PankuCorners.COUNT);

    PankuBoxShell(ModelPart root) {
        var upper = bake(root.getChild("upper_ring"));
        var lower = bake(root.getChild("lower_ring"));
        for (int corner = 0; corner < PankuCorners.COUNT; corner++) {
            var position = PankuCorners.originalPosition(corner);
            var faces = new ArrayList<Face>();
            for (Face face : position.y > 0 ? upper : lower) {
                var points = clip(clip(face.points, true, position.x), false, position.z);
                if (points.size() >= 3) faces.add(new Face(points, face.normal));
            }
            addCutFace(faces, 0, position.x);
            addCutFace(faces, 2, position.z);
            addCutFace(faces, 1, position.y);
            meshes.add(faces);
        }
    }

    private record Point(float x, float y, float z, float u, float v) {
        Point interpolate(Point other, float weight) {
            return new Point(x + weight * (other.x - x), y + weight * (other.y - y),
                    z + weight * (other.z - z), u + weight * (other.u - u), v + weight * (other.v - v));
        }
    }

    private record Face(List<Point> points, Vector3f normal) {}

    private static List<Point> clip(List<Point> points, boolean alongX, int side) {
        List<Point> result = new ArrayList<>(points.size() + 1);
        if (points.isEmpty()) return result;
        Point previous = points.getLast();
        float previousDistance = side * (alongX ? previous.x : previous.z);
        for (Point point : points) {
            float distance = side * (alongX ? point.x : point.z);
            if ((previousDistance < 0 && distance > 0) || (previousDistance > 0 && distance < 0)) {
                result.add(previous.interpolate(point, previousDistance / (previousDistance - distance)));
            }
            if (distance >= 0) result.add(point);
            previous = point;
            previousDistance = distance;
        }
        return result;
    }

    private static void addCutFace(List<Face> faces, int axis, int half) {
        List<Point> boundary = new ArrayList<>();
        for (Face face : faces) {
            for (Point point : face.points) {
                float distance = axis == 0 ? point.x : axis == 1 ? point.y : point.z;
                if (Math.abs(distance) < CUT_EPSILON && boundary.stream().noneMatch(existing ->
                        Math.abs(existing.x - point.x) < CUT_EPSILON
                                && Math.abs(existing.y - point.y) < CUT_EPSILON
                                && Math.abs(existing.z - point.z) < CUT_EPSILON)) {
                    boundary.add(point);
                }
            }
        }
        List<Point> contour = convexHull(boundary, axis);
        if (contour.size() < 3) return;
        var normal = axis == 0 ? new Vector3f(-half, 0, 0)
                : axis == 1 ? new Vector3f(0, -half, 0) : new Vector3f(0, 0, -half);
        if ((axis == 1 && half < 0) || (axis != 1 && half > 0)) {
            java.util.Collections.reverse(contour);
        }
        List<Point> vertices = contour.stream()
                .map(point -> new Point(point.x, point.y, point.z, INTERIOR_U, INTERIOR_V)).toList();
        faces.add(new Face(vertices, normal));
    }

    private static List<Point> convexHull(List<Point> points, int axis) {
        Comparator<Point> order = Comparator.comparingDouble((Point point) -> axis == 0 ? point.y : point.x)
                .thenComparingDouble(point -> axis == 2 ? point.y : point.z);
        List<Point> sorted = points.stream().sorted(order).toList();
        if (sorted.size() < 3) return sorted;
        List<Point> hull = new ArrayList<>();
        for (Point point : sorted) {
            while (hull.size() >= 2 && cross(hull.get(hull.size() - 2), hull.getLast(), point, axis) <= 0) {
                hull.removeLast();
            }
            hull.add(point);
        }
        int lowerSize = hull.size();
        for (int i = sorted.size() - 2; i >= 0; i--) {
            Point point = sorted.get(i);
            while (hull.size() > lowerSize && cross(hull.get(hull.size() - 2), hull.getLast(), point, axis) <= 0) {
                hull.removeLast();
            }
            hull.add(point);
        }
        hull.removeLast();
        return hull;
    }

    private static float cross(Point first, Point middle, Point last, int axis) {
        float firstU = axis == 0 ? first.y : first.x;
        float firstV = axis == 2 ? first.y : first.z;
        float middleU = axis == 0 ? middle.y : middle.x;
        float middleV = axis == 2 ? middle.y : middle.z;
        float lastU = axis == 0 ? last.y : last.x;
        float lastV = axis == 2 ? last.y : last.z;
        return (middleU - firstU) * (lastV - firstV) - (middleV - firstV) * (lastU - firstU);
    }

    private static List<Face> bake(ModelPart part) {
        List<Face> faces = new ArrayList<>();
        PoseStack transforms = new PoseStack();
        transforms.scale(1.0F / 16, -1.0F / 16, -1.0F / 16);
        part.visit(transforms, (pose, path, index, cube) -> {
            for (var polygon : cube.polygons) {
                List<Point> points = new ArrayList<>(4);
                for (var vertex : polygon.vertices()) {
                    var position = pose.pose().transformPosition(
                            vertex.worldX(), vertex.worldY(), vertex.worldZ(), new Vector3f());
                    points.add(new Point(position.x, position.y - CENTER_Y, position.z, vertex.u(), vertex.v()));
                }
                faces.add(new Face(points, pose.transformNormal(polygon.normal(), new Vector3f())));
            }
        });
        return faces;
    }

    void render(PoseStack.Pose pose, VertexConsumer out, OctahedralGroup[] orientations,
                int turningCornerMask, boolean turningDown, boolean halfHorizontalTurn,
                float progress, int facing, int light) {
        float facingYaw = (float) (facing * Math.PI / 2);
        float remaining = 1.0F - progress;
        var position = new Vector3f();
        var normal = new Vector3f();
        for (int corner = 0; corner < PankuCorners.COUNT; corner++) {
            var orientation = orientations[corner];
            var transform = new Matrix3f();
            if ((turningCornerMask & 1 << corner) != 0) {
                if (turningDown) {
                    transform.rotateY(facingYaw).rotateX((float) Math.toRadians(-90 * remaining))
                            .rotateY(-facingYaw);
                } else if (halfHorizontalTurn) {
                    transform.rotateY((float) Math.toRadians(45 * progress));
                } else {
                    transform.rotateY((float) Math.toRadians(-45 * remaining));
                }
            }
            transform.mul(orientation.transformation());
            for (Face face : meshes.get(corner)) {
                transform.transform(face.normal, normal);
                List<Point> points = face.points;
                if (points.size() == 4) {
                    for (Point point : points) vertex(pose, out, transform, position, normal, point, light);
                    continue;
                }
                // Minecraft submits quads. Repeat the last vertex when drawing a triangle.
                for (int i = 1; i + 1 < points.size(); i++) {
                    vertex(pose, out, transform, position, normal, points.getFirst(), light);
                    vertex(pose, out, transform, position, normal, points.get(i), light);
                    vertex(pose, out, transform, position, normal, points.get(i + 1), light);
                    vertex(pose, out, transform, position, normal, points.get(i + 1), light);
                }
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Matrix3f transform,
                               Vector3f position, Vector3f normal, Point point, int light) {
        transform.transform(position.set(point.x, point.y, point.z));
        out.addVertex(pose, position.x, position.y + CENTER_Y, position.z).setColor(-1)
                .setUv(point.u, point.v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, normal);
    }
}
