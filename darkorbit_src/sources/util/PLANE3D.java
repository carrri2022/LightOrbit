package util;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/PLANE3D.class */
public class PLANE3D {
    private static boolean firstInit = false;
    public static final PLANE3D[] tempPlane = new PLANE3D[10];
    public static final float EPSILON = 1.0E-4f;
    public VEC3D P;
    public VEC3D N;
    public float D;

    public PLANE3D() {
        this.P = null;
        this.N = null;
        this.D = 0.0f;
        this.P = new VEC3D();
        this.N = new VEC3D();
        this.D = 0.0f;
    }

    public void calc(VEC3D vec3d, VEC3D vec3d2) {
        this.P.Copy(vec3d);
        this.N.Copy(vec3d2);
        this.D = ((-vec3d.x) * vec3d2.x) + ((-vec3d.y) * vec3d2.y) + ((-vec3d.z) * vec3d2.z);
    }

    public float distance(VEC3D vec3d) {
        return (this.N.x * vec3d.x) + (this.N.y * vec3d.y) + (this.N.z * vec3d.z) + this.D;
    }
}
