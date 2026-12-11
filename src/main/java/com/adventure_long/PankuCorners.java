package com.adventure_long;

import com.mojang.math.OctahedralGroup;
import org.joml.Vector3i;

import java.util.Arrays;

public final class PankuCorners {
    public static final int COUNT = 8;
    private static final OctahedralGroup[] ORIENTATIONS = OctahedralGroup.values();
    private final OctahedralGroup[] corners = new OctahedralGroup[COUNT];

    PankuCorners() {
        Arrays.fill(corners, OctahedralGroup.IDENTITY);
    }

    public static Vector3i originalPosition(int corner) {
        return new Vector3i((corner & 1) == 0 ? -1 : 1,
                (corner & 2) == 0 ? -1 : 1, (corner & 4) == 0 ? -1 : 1);
    }

    public static boolean inLayer(int corner, OctahedralGroup orientation, boolean horizontal, int facing) {
        Vector3i position = orientation.rotate(originalPosition(corner));
        if (horizontal) return position.y > 0;
        return switch (facing) {
            case 1 -> position.z < 0;
            case 2 -> position.x < 0;
            case 3 -> position.z > 0;
            default -> position.x > 0;
        };
    }

    int layerMask(boolean horizontal, int facing) {
        int mask = 0;
        for (int i = 0; i < COUNT; i++) {
            if (inLayer(i, corners[i], horizontal, facing)) mask |= 1 << i;
        }
        return mask;
    }

    int turn(boolean horizontal, int facing) {
        int mask = layerMask(horizontal, facing);
        OctahedralGroup rotation = horizontal ? OctahedralGroup.ROT_90_Y_POS : switch (facing) {
            case 1 -> OctahedralGroup.ROT_90_Z_POS;
            case 2 -> OctahedralGroup.ROT_90_X_NEG;
            case 3 -> OctahedralGroup.ROT_90_Z_NEG;
            default -> OctahedralGroup.ROT_90_X_NEG;
        };
        for (int i = 0; i < COUNT; i++) {
            if ((mask & 1 << i) != 0) corners[i] = rotation.compose(corners[i]);
        }
        return mask;
    }

    public OctahedralGroup[] snapshot() {
        return corners.clone();
    }

    int[] save() {
        return Arrays.stream(corners).mapToInt(OctahedralGroup::ordinal).toArray();
    }

    boolean load(int[] saved) {
        Arrays.fill(corners, OctahedralGroup.IDENTITY);
        if (saved.length != COUNT) return false;
        for (int orientation : saved) {
            if (orientation < 0 || orientation >= ORIENTATIONS.length) return false;
        }
        for (int i = 0; i < COUNT; i++) corners[i] = ORIENTATIONS[saved[i]];
        return true;
    }
}
