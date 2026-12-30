package util;

import wildtangent.webdriver.WTVector3D;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/VEC3D.class */
public final class VEC3D {
    private static boolean firstInit = false;
    public static final VEC3D[] tempVec = new VEC3D[10];
    public static final float EPSILON = 1.0E-4f;
    public float x;
    public float y;
    public float z;

    public final float distanceFromRay(VEC3D vec3d, VEC3D vec3d2) {
        float fDotProduct = (MATH.DotProduct(this, vec3d2) - MATH.DotProduct(vec3d, vec3d2)) / MATH.DotProduct(vec3d2, vec3d2);
        tempVec[0].Copy(vec3d);
        MATH.AddScaled(tempVec[0], vec3d2, fDotProduct, tempVec[0]);
        return distanceTo(tempVec[0]);
    }

    public static final VEC3D ReadVec(WTVector3D wTVector3D) {
        return new VEC3D(wTVector3D.getX(), wTVector3D.getY(), wTVector3D.getZ());
    }

    public final float distanceTo(VEC3D vec3d) {
        return (float) Math.sqrt(((vec3d.x - this.x) * (vec3d.x - this.x)) + ((vec3d.y - this.y) * (vec3d.y - this.y)) + ((vec3d.z - this.z) * (vec3d.z - this.z)));
    }

    public final String toString() {
        return new StringBuffer().append("(").append(this.x).append("x,").append(this.y).append("y,").append(this.z).append("z)").toString();
    }

    public VEC3D() {
        if (firstInit) {
            return;
        }
        firstInit = true;
        for (int length = tempVec.length - 1; length > -1; length--) {
            tempVec[length] = new VEC3D();
        }
    }

    public VEC3D(float f, float f2, float f3) {
        this();
        this.x = f;
        this.y = f2;
        this.z = f3;
    }

    public final void Set(float f, float f2, float f3) {
        this.x = f;
        this.y = f2;
        this.z = f3;
    }

    public final void Set(float[] fArr) {
        this.x = fArr[0];
        this.y = fArr[1];
        this.z = fArr[2];
    }

    public final float LengthSquared() {
        return (this.x * this.x) + (this.y * this.y) + (this.z * this.z);
    }

    public final float distanceToSquared(VEC3D vec3d) {
        return ((vec3d.x - this.x) * (vec3d.x - this.x)) + ((vec3d.z - this.z) * (vec3d.z - this.z)) + ((vec3d.y - this.y) * (vec3d.y - this.y));
    }

    public final void Copy(VEC3D vec3d) {
        this.x = vec3d.x;
        this.y = vec3d.y;
        this.z = vec3d.z;
    }

    public final void Copy(WTVector3D wTVector3D) {
        this.x = wTVector3D.getX();
        this.y = wTVector3D.getY();
        this.z = wTVector3D.getZ();
    }

    public final void squeeze() {
        if (Math.abs(this.x) < 1.0E-4f) {
            this.x = 0.0f;
        }
        if (Math.abs(this.y) < 1.0E-4f) {
            this.y = 0.0f;
        }
        if (Math.abs(this.z) < 1.0E-4f) {
            this.z = 0.0f;
        }
    }

    public final void Reset() {
        this.z = 0.0f;
        this.y = 0.0f;
        this.x = 0.0f;
    }

    public final boolean equals(VEC3D vec3d) {
        return Math.abs(this.x - vec3d.x) < 1.0E-4f && Math.abs(this.y - vec3d.y) < 1.0E-4f && Math.abs(this.z - vec3d.z) < 1.0E-4f;
    }

    public final float Length() {
        return (float) Math.sqrt((this.x * this.x) + (this.y * this.y) + (this.z * this.z));
    }

    public final void Normalize() {
        float fLength = Length();
        if (fLength != 0.0d) {
            float f = 1.0f / fLength;
            this.x *= f;
            this.y *= f;
            this.z *= f;
        }
        if (Math.abs(this.x) < 1.0E-4f) {
            this.x = 0.0f;
        }
        if (Math.abs(this.y) < 1.0E-4f) {
            this.y = 0.0f;
        }
        if (Math.abs(this.z) < 1.0E-4f) {
            this.z = 0.0f;
        }
    }

    public final void Normalize(float f) {
        float fLength = Length();
        if (fLength != 0.0f) {
            float f2 = f / fLength;
            this.x *= f2;
            this.y *= f2;
            this.z *= f2;
        }
    }

    public final float distanceFromRaySquared(VEC3D vec3d, VEC3D vec3d2) {
        float fDotProduct = (MATH.DotProduct(this, vec3d2) - MATH.DotProduct(vec3d, vec3d2)) / MATH.DotProduct(vec3d2, vec3d2);
        tempVec[0].Copy(vec3d);
        MATH.AddScaled(tempVec[0], vec3d2, fDotProduct, tempVec[0]);
        return distanceToSquared(tempVec[0]);
    }

    public final boolean isZero() {
        return Math.abs(this.x) < 1.0E-4f && Math.abs(this.y) < 1.0E-4f && Math.abs(this.z) < 1.0E-4f;
    }
}
