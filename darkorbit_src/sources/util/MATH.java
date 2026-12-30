package util;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/MATH.class */
public class MATH {
    private static final float EPSILON = 1.0E-4f;

    public static final void Subtract(VEC3D vec3d, VEC3D vec3d2, VEC3D vec3d3) {
        vec3d3.x = vec3d.x - vec3d2.x;
        vec3d3.y = vec3d.y - vec3d2.y;
        vec3d3.z = vec3d.z - vec3d2.z;
        if (Math.abs(vec3d3.x) < 1.0E-4f) {
            vec3d3.x = 0.0f;
        }
        if (Math.abs(vec3d3.y) < 1.0E-4f) {
            vec3d3.y = 0.0f;
        }
        if (Math.abs(vec3d3.z) < 1.0E-4f) {
            vec3d3.z = 0.0f;
        }
    }

    public static final void AddScaled(VEC3D vec3d, VEC3D vec3d2, float f, VEC3D vec3d3) {
        vec3d3.x = vec3d.x + (vec3d2.x * f);
        vec3d3.y = vec3d.y + (vec3d2.y * f);
        vec3d3.z = vec3d.z + (vec3d2.z * f);
        if (Math.abs(vec3d3.x) < 1.0E-4f) {
            vec3d3.x = 0.0f;
        }
        if (Math.abs(vec3d3.y) < 1.0E-4f) {
            vec3d3.y = 0.0f;
        }
        if (Math.abs(vec3d3.z) < 1.0E-4f) {
            vec3d3.z = 0.0f;
        }
    }

    protected MATH() {
    }

    public static final void Add(VEC3D vec3d, VEC3D vec3d2, VEC3D vec3d3) {
        vec3d3.x = vec3d.x + vec3d2.x;
        vec3d3.y = vec3d.y + vec3d2.y;
        vec3d3.z = vec3d.z + vec3d2.z;
        if (Math.abs(vec3d3.x) < 1.0E-4f) {
            vec3d3.x = 0.0f;
        }
        if (Math.abs(vec3d3.y) < 1.0E-4f) {
            vec3d3.y = 0.0f;
        }
        if (Math.abs(vec3d3.z) < 1.0E-4f) {
            vec3d3.z = 0.0f;
        }
    }

    public static final float Sin(float f) {
        double d = f * f;
        return (float) ((((((((((((-2.39E-8d) * d) + 2.7526E-6d) * d) - 1.98409E-4d) * d) + 0.0083333315d) * d) - 0.1666666664d) * d) + 1.0d) * ((double) f));
    }

    public static final void Clamp(VEC3D vec3d, float f, float f2) {
        if (vec3d.x > f2) {
            vec3d.x = f2;
        }
        if (vec3d.x < f) {
            vec3d.x = f;
        }
        if (vec3d.y > f2) {
            vec3d.y = f2;
        }
        if (vec3d.y < f) {
            vec3d.y = f;
        }
        if (vec3d.z > f2) {
            vec3d.z = f2;
        }
        if (vec3d.z < f) {
            vec3d.z = f;
        }
    }

    public static final float Cos(float f) {
        double d = f * f;
        return (float) (((((((((((-2.605E-7d) * d) + 2.47609E-5d) * d) - 0.0013888397d) * d) + 0.0416666418d) * d) - 0.4999999963d) * d) + 1.0d);
    }

    public static final void CrossProduct(VEC3D vec3d, VEC3D vec3d2, VEC3D vec3d3) {
        vec3d3.x = (vec3d.y * vec3d2.z) - (vec3d.z * vec3d2.y);
        vec3d3.y = (vec3d.z * vec3d2.x) - (vec3d.x * vec3d2.z);
        vec3d3.z = (vec3d.x * vec3d2.y) - (vec3d.y * vec3d2.x);
        if (Math.abs(vec3d3.x) < 1.0E-4f) {
            vec3d3.x = 0.0f;
        }
        if (Math.abs(vec3d3.y) < 1.0E-4f) {
            vec3d3.y = 0.0f;
        }
        if (Math.abs(vec3d3.z) < 1.0E-4f) {
            vec3d3.z = 0.0f;
        }
    }

    public static final float DotProduct(VEC3D vec3d, VEC3D vec3d2) {
        return (vec3d.x * vec3d2.x) + (vec3d.y * vec3d2.y) + (vec3d.z * vec3d2.z);
    }

    public static final void ReflectVector(VEC3D vec3d, VEC3D vec3d2, float f, VEC3D vec3d3) {
        float f2 = ((vec3d.x * vec3d2.x) + (vec3d.y * vec3d2.y) + (vec3d.z * vec3d2.z)) * f;
        vec3d3.x = vec3d.x - (vec3d2.x * f2);
        vec3d3.y = vec3d.y - (vec3d2.y * f2);
        vec3d3.z = vec3d.z - (vec3d2.z * f2);
        if (Math.abs(vec3d3.x) < 1.0E-4f) {
            vec3d3.x = 0.0f;
        }
        if (Math.abs(vec3d3.y) < 1.0E-4f) {
            vec3d3.y = 0.0f;
        }
        if (Math.abs(vec3d3.z) < 1.0E-4f) {
            vec3d3.z = 0.0f;
        }
    }

    public static final void Scale(VEC3D vec3d, float f, VEC3D vec3d2) {
        vec3d2.x = vec3d.x * f;
        vec3d2.y = vec3d.y * f;
        vec3d2.z = vec3d.z * f;
        if (Math.abs(vec3d2.x) < 1.0E-4f) {
            vec3d2.x = 0.0f;
        }
        if (Math.abs(vec3d2.y) < 1.0E-4f) {
            vec3d2.y = 0.0f;
        }
        if (Math.abs(vec3d2.z) < 1.0E-4f) {
            vec3d2.z = 0.0f;
        }
    }
}
