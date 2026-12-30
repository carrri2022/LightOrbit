package util;

import wildtangent.webdriver.WTVector3D;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/XYZ_Vector.class */
public class XYZ_Vector {
    public float x;
    public float y;
    public float z;
    private static float OneOverDist;
    private static float Dist;

    public final String printValues() {
        return new StringBuffer().append("(").append(this.x).append("x,").append(this.y).append("y,").append(this.z).append("z)").toString();
    }

    public final boolean isEqualTo(XYZ_Vector xYZ_Vector) {
        return this.x == xYZ_Vector.x && this.y == xYZ_Vector.y && this.z == xYZ_Vector.z;
    }

    public XYZ_Vector() {
    }

    public XYZ_Vector(float f, float f2, float f3) {
        setTo(f, f2, f3);
    }

    public XYZ_Vector(XYZ_Vector xYZ_Vector) {
        setTo(xYZ_Vector);
    }

    public XYZ_Vector(WTVector3D wTVector3D) {
        setTo(wTVector3D);
    }

    public final float LengthSquared() {
        return (this.x * this.x) + (this.y * this.y) + (this.z * this.z);
    }

    public final void Copy(XYZ_Vector xYZ_Vector) {
        this.x = xYZ_Vector.x;
        this.y = xYZ_Vector.y;
        this.z = xYZ_Vector.z;
    }

    public final void WTCopy(WTVector3D wTVector3D) {
        this.x = wTVector3D.getX();
        this.y = wTVector3D.getY();
        this.z = wTVector3D.getZ();
    }

    public final void setTo(float f, float f2, float f3) {
        this.x = f;
        this.y = f2;
        this.z = f3;
    }

    public final void setTo(WTVector3D wTVector3D) {
        this.x = wTVector3D.getX();
        this.y = wTVector3D.getY();
        this.z = wTVector3D.getZ();
    }

    public final void Reset() {
        this.z = 0.0f;
        this.y = 0.0f;
        this.x = 0.0f;
    }

    public final void setTo(XYZ_Vector xYZ_Vector) {
        this.x = xYZ_Vector.x;
        this.y = xYZ_Vector.y;
        this.z = xYZ_Vector.z;
    }

    public final float Length() {
        return (float) Math.sqrt((this.x * this.x) + (this.y * this.y) + (this.z * this.z));
    }

    public final boolean EqualsZero() {
        return this.x == 0.0f && this.y == 0.0f && this.z == 0.0f;
    }

    public final void Normalize() {
        Dist = Length();
        if (Dist != 0.0d) {
            OneOverDist = 1.0f / Dist;
            this.x *= OneOverDist;
            this.y *= OneOverDist;
            this.z *= OneOverDist;
        }
    }
}
