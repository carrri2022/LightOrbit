package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/MathMethods.class */
public class MathMethods {
    private static float Reflect;

    public static final float distanceXY(float f, float f2, float f3, float f4) {
        return (float) Math.sqrt(((f - f3) * (f - f3)) + ((f2 - f4) * (f2 - f4)));
    }

    public static final float distanceXY(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return distanceXY(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector2.x, xYZ_Vector2.y);
    }

    public static final float SquaredDistanceBetweenXZ(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return ((xYZ_Vector.x - xYZ_Vector2.x) * (xYZ_Vector.x - xYZ_Vector2.x)) + ((xYZ_Vector.z - xYZ_Vector2.z) * (xYZ_Vector.z - xYZ_Vector2.z));
    }

    public static final float distance3D(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return distance3D(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z, xYZ_Vector2.x, xYZ_Vector2.y, xYZ_Vector2.z);
    }

    public static final float distance3D(float f, float f2, float f3, float f4, float f5, float f6) {
        return (float) Math.sqrt(((f - f4) * (f - f4)) + ((f2 - f5) * (f2 - f5)) + ((f3 - f6) * (f3 - f6)));
    }

    static final void AddScaled(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x + (xYZ_Vector2.x * f);
        xYZ_Vector3.y = xYZ_Vector.y + (xYZ_Vector2.y * f);
        xYZ_Vector3.z = xYZ_Vector.z + (xYZ_Vector2.z * f);
    }

    static final void RandomizeBetween(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = (((float) Math.random()) * (xYZ_Vector.x - xYZ_Vector2.x)) + xYZ_Vector2.x;
        xYZ_Vector3.y = (((float) Math.random()) * (xYZ_Vector.y - xYZ_Vector2.y)) + xYZ_Vector2.y;
        xYZ_Vector3.z = (((float) Math.random()) * (xYZ_Vector.z - xYZ_Vector2.z)) + xYZ_Vector2.z;
    }

    public static final float radiansToDegrees(float f) {
        return f * 57.29578f;
    }

    static final void AddScaledDifference(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x + ((xYZ_Vector2.x - xYZ_Vector.x) * f);
        xYZ_Vector3.y = xYZ_Vector.y + ((xYZ_Vector2.y - xYZ_Vector.y) * f);
        xYZ_Vector3.z = xYZ_Vector.z + ((xYZ_Vector2.z - xYZ_Vector.z) * f);
    }

    static final void ReflectVelocity(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3, float f) {
        Reflect = (xYZ_Vector.x * xYZ_Vector2.x) + (xYZ_Vector.y * xYZ_Vector2.y) + (xYZ_Vector.z * xYZ_Vector2.z);
        Reflect *= f;
        xYZ_Vector3.x = xYZ_Vector.x - (xYZ_Vector2.x * Reflect);
        xYZ_Vector3.y = xYZ_Vector.y - (xYZ_Vector2.y * Reflect);
        xYZ_Vector3.z = xYZ_Vector.z - (xYZ_Vector2.z * Reflect);
    }

    static final void VectorSum(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x + xYZ_Vector2.x;
        xYZ_Vector3.y = xYZ_Vector.y + xYZ_Vector2.y;
        xYZ_Vector3.z = xYZ_Vector.z + xYZ_Vector2.z;
    }

    static final float VectorSquaredLength(XYZ_Vector xYZ_Vector) {
        return (xYZ_Vector.x * xYZ_Vector.x) + (xYZ_Vector.y * xYZ_Vector.y) + (xYZ_Vector.z * xYZ_Vector.z);
    }

    static final float VectorLength(XYZ_Vector xYZ_Vector) {
        return (float) Math.sqrt(VectorSquaredLength(xYZ_Vector));
    }

    static final void ScaleVector(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2) {
        xYZ_Vector2.x = xYZ_Vector.x * f;
        xYZ_Vector2.y = xYZ_Vector.y * f;
        xYZ_Vector2.z = xYZ_Vector.z * f;
    }

    static final float Clamp(float f, float f2, float f3) {
        return f < f2 ? f2 : f > f3 ? f3 : f;
    }

    static final int Clamp(int i, int i2, int i3) {
        return i < i2 ? i2 : i > i3 ? i3 : i;
    }

    static final float DotProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return (xYZ_Vector.x * xYZ_Vector2.x) + (xYZ_Vector.y * xYZ_Vector2.y) + (xYZ_Vector.z * xYZ_Vector2.z);
    }

    static final void CrossProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = (xYZ_Vector.y * xYZ_Vector2.z) - (xYZ_Vector.z * xYZ_Vector2.y);
        xYZ_Vector3.y = (xYZ_Vector.z * xYZ_Vector2.x) - (xYZ_Vector.x * xYZ_Vector2.z);
        xYZ_Vector3.z = (xYZ_Vector.x * xYZ_Vector2.y) - (xYZ_Vector.y * xYZ_Vector2.x);
    }

    static final void VectorDifference(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x - xYZ_Vector2.x;
        xYZ_Vector3.y = xYZ_Vector.y - xYZ_Vector2.y;
        xYZ_Vector3.z = xYZ_Vector.z - xYZ_Vector2.z;
    }

    static final float VectorSquaredDistance(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return ((xYZ_Vector.x - xYZ_Vector2.x) * (xYZ_Vector.x - xYZ_Vector2.x)) + ((xYZ_Vector.y - xYZ_Vector2.y) * (xYZ_Vector.y - xYZ_Vector2.y)) + ((xYZ_Vector.z - xYZ_Vector2.z) * (xYZ_Vector.z - xYZ_Vector2.z));
    }

    public static final float degreesToRadians(float f) {
        return (float) (3.141592653589793d * ((double) (f / 180.0f)));
    }
}
