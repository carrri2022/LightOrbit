package util;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/MATRIX4x3.class */
public class MATRIX4x3 {
    public static final MATRIX4x3 tempMatrix = new MATRIX4x3();
    public float[][] data;

    public static final void MatrixInverse(MATRIX4x3 mATRIX4x3, MATRIX4x3 mATRIX4x32) {
        tempMatrix.data[0][0] = mATRIX4x3.data[0][0];
        tempMatrix.data[0][1] = mATRIX4x3.data[1][0];
        tempMatrix.data[0][2] = mATRIX4x3.data[2][0];
        tempMatrix.data[1][0] = mATRIX4x3.data[0][1];
        tempMatrix.data[1][1] = mATRIX4x3.data[1][1];
        tempMatrix.data[1][2] = mATRIX4x3.data[2][1];
        tempMatrix.data[2][0] = mATRIX4x3.data[0][2];
        tempMatrix.data[2][1] = mATRIX4x3.data[1][2];
        tempMatrix.data[2][2] = mATRIX4x3.data[2][2];
        tempMatrix.data[3][0] = -((mATRIX4x3.data[3][0] * mATRIX4x3.data[0][0]) + (mATRIX4x3.data[3][1] * mATRIX4x3.data[0][1]) + mATRIX4x3.data[3][2] + mATRIX4x3.data[0][2]);
        tempMatrix.data[3][1] = -((mATRIX4x3.data[3][0] * mATRIX4x3.data[1][0]) + (mATRIX4x3.data[3][1] * mATRIX4x3.data[1][1]) + mATRIX4x3.data[3][2] + mATRIX4x3.data[1][2]);
        tempMatrix.data[3][2] = -((mATRIX4x3.data[3][0] * mATRIX4x3.data[2][0]) + (mATRIX4x3.data[3][1] * mATRIX4x3.data[2][1]) + mATRIX4x3.data[3][2] + mATRIX4x3.data[2][2]);
        if (mATRIX4x32 != null) {
            System.arraycopy(tempMatrix.data[0], 0, mATRIX4x32.data[0], 0, 3);
            System.arraycopy(tempMatrix.data[1], 0, mATRIX4x32.data[1], 0, 3);
            System.arraycopy(tempMatrix.data[2], 0, mATRIX4x32.data[2], 0, 3);
            System.arraycopy(tempMatrix.data[3], 0, mATRIX4x32.data[3], 0, 3);
        }
    }

    public static final MATRIX4x3 MakeIdentity() {
        MATRIX4x3 mATRIX4x3 = new MATRIX4x3();
        mATRIX4x3.data[0][0] = 1.0f;
        mATRIX4x3.data[0][1] = 0.0f;
        mATRIX4x3.data[0][2] = 0.0f;
        mATRIX4x3.data[1][0] = 0.0f;
        mATRIX4x3.data[1][1] = 1.0f;
        mATRIX4x3.data[1][2] = 0.0f;
        mATRIX4x3.data[2][0] = 0.0f;
        mATRIX4x3.data[2][1] = 0.0f;
        mATRIX4x3.data[2][2] = 1.0f;
        float[] fArr = mATRIX4x3.data[3];
        float[] fArr2 = mATRIX4x3.data[3];
        mATRIX4x3.data[3][2] = 0.0f;
        fArr2[1] = 0.0f;
        fArr[0] = 0.0f;
        return mATRIX4x3;
    }

    public static final void MakeIdentity(MATRIX4x3 mATRIX4x3) {
        mATRIX4x3.data[0][0] = 1.0f;
        mATRIX4x3.data[0][1] = 0.0f;
        mATRIX4x3.data[0][2] = 0.0f;
        mATRIX4x3.data[1][0] = 0.0f;
        mATRIX4x3.data[1][1] = 1.0f;
        mATRIX4x3.data[1][2] = 0.0f;
        mATRIX4x3.data[2][0] = 0.0f;
        mATRIX4x3.data[2][1] = 0.0f;
        mATRIX4x3.data[2][2] = 1.0f;
        float[] fArr = mATRIX4x3.data[3];
        float[] fArr2 = mATRIX4x3.data[3];
        mATRIX4x3.data[3][2] = 0.0f;
        fArr2[1] = 0.0f;
        fArr[0] = 0.0f;
    }

    public final void SetTranslation(VEC3D vec3d) {
        this.data[3][0] = vec3d.x;
        this.data[3][1] = vec3d.y;
        this.data[3][2] = vec3d.z;
    }

    public static final void Transform4x3(MATRIX4x3 mATRIX4x3, VEC3D vec3d, VEC3D vec3d2) {
        VEC3D vec3d3 = VEC3D.tempVec[0];
        vec3d3.x = (mATRIX4x3.data[0][0] * vec3d.x) + (mATRIX4x3.data[0][1] * vec3d.y) + (mATRIX4x3.data[0][2] * vec3d.z) + mATRIX4x3.data[3][0];
        vec3d3.y = (mATRIX4x3.data[1][0] * vec3d.x) + (mATRIX4x3.data[1][1] * vec3d.y) + (mATRIX4x3.data[1][2] * vec3d.z) + mATRIX4x3.data[3][1];
        vec3d3.z = (mATRIX4x3.data[2][0] * vec3d.x) + (mATRIX4x3.data[2][1] * vec3d.y) + (mATRIX4x3.data[2][2] * vec3d.z) + mATRIX4x3.data[3][2];
        if (vec3d2 != null) {
            vec3d2.Copy(vec3d3);
        }
    }

    public static final void MatrixMultiply(MATRIX4x3 mATRIX4x3, MATRIX4x3 mATRIX4x32, MATRIX4x3 mATRIX4x33) {
        tempMatrix.data[0][0] = (mATRIX4x3.data[0][0] * mATRIX4x32.data[0][0]) + (mATRIX4x3.data[0][1] * mATRIX4x32.data[1][0]) + (mATRIX4x3.data[0][2] * mATRIX4x32.data[2][0]);
        tempMatrix.data[0][1] = (mATRIX4x3.data[0][0] * mATRIX4x32.data[0][1]) + (mATRIX4x3.data[0][1] * mATRIX4x32.data[1][1]) + (mATRIX4x3.data[0][2] * mATRIX4x32.data[2][1]);
        tempMatrix.data[0][2] = (mATRIX4x3.data[0][0] * mATRIX4x32.data[0][2]) + (mATRIX4x3.data[0][1] * mATRIX4x32.data[1][2]) + (mATRIX4x3.data[0][2] * mATRIX4x32.data[2][2]);
        tempMatrix.data[1][0] = (mATRIX4x3.data[1][0] * mATRIX4x32.data[0][0]) + (mATRIX4x3.data[1][1] * mATRIX4x32.data[1][0]) + (mATRIX4x3.data[1][2] * mATRIX4x32.data[2][0]);
        tempMatrix.data[1][1] = (mATRIX4x3.data[1][0] * mATRIX4x32.data[0][1]) + (mATRIX4x3.data[1][1] * mATRIX4x32.data[1][1]) + (mATRIX4x3.data[1][2] * mATRIX4x32.data[2][1]);
        tempMatrix.data[1][2] = (mATRIX4x3.data[1][0] * mATRIX4x32.data[0][2]) + (mATRIX4x3.data[1][1] * mATRIX4x32.data[1][2]) + (mATRIX4x3.data[1][2] * mATRIX4x32.data[2][2]);
        tempMatrix.data[2][0] = (mATRIX4x3.data[2][0] * mATRIX4x32.data[0][0]) + (mATRIX4x3.data[2][1] * mATRIX4x32.data[1][0]) + (mATRIX4x3.data[2][2] * mATRIX4x32.data[2][0]);
        tempMatrix.data[2][1] = (mATRIX4x3.data[2][0] * mATRIX4x32.data[0][1]) + (mATRIX4x3.data[2][1] * mATRIX4x32.data[1][1]) + (mATRIX4x3.data[2][2] * mATRIX4x32.data[2][1]);
        tempMatrix.data[2][2] = (mATRIX4x3.data[2][0] * mATRIX4x32.data[0][2]) + (mATRIX4x3.data[2][1] * mATRIX4x32.data[1][2]) + (mATRIX4x3.data[2][2] * mATRIX4x32.data[2][2]);
        tempMatrix.data[3][0] = (mATRIX4x3.data[3][0] * mATRIX4x32.data[0][0]) + (mATRIX4x3.data[3][1] * mATRIX4x32.data[1][0]) + (mATRIX4x3.data[3][2] * mATRIX4x32.data[2][0]) + mATRIX4x32.data[3][0];
        tempMatrix.data[3][1] = (mATRIX4x3.data[3][0] * mATRIX4x32.data[0][1]) + (mATRIX4x3.data[3][1] * mATRIX4x32.data[1][1]) + (mATRIX4x3.data[3][2] * mATRIX4x32.data[2][1]) + mATRIX4x32.data[3][1];
        tempMatrix.data[3][2] = (mATRIX4x3.data[3][0] * mATRIX4x32.data[0][2]) + (mATRIX4x3.data[3][1] * mATRIX4x32.data[1][2]) + (mATRIX4x3.data[3][2] * mATRIX4x32.data[2][2]) + mATRIX4x32.data[3][2];
        if (mATRIX4x33 != null) {
            System.arraycopy(tempMatrix.data[0], 0, mATRIX4x33.data[0], 0, 3);
            System.arraycopy(tempMatrix.data[1], 0, mATRIX4x33.data[1], 0, 3);
            System.arraycopy(tempMatrix.data[2], 0, mATRIX4x33.data[2], 0, 3);
            System.arraycopy(tempMatrix.data[3], 0, mATRIX4x33.data[3], 0, 3);
        }
    }

    public MATRIX4x3() {
        this.data = new float[4][3];
    }

    public MATRIX4x3(MATRIX4x3 mATRIX4x3) {
        this.data = new float[4][3];
        System.arraycopy(mATRIX4x3.data[0], 0, this.data[0], 0, 3);
        System.arraycopy(mATRIX4x3.data[1], 0, this.data[1], 0, 3);
        System.arraycopy(mATRIX4x3.data[2], 0, this.data[2], 0, 3);
        System.arraycopy(mATRIX4x3.data[3], 0, this.data[3], 0, 3);
    }

    public final void SetForward(VEC3D vec3d) {
        this.data[0][2] = vec3d.x;
        this.data[1][2] = vec3d.y;
        this.data[2][2] = vec3d.z;
    }

    public final void Copy(MATRIX4x3 mATRIX4x3) {
        System.arraycopy(mATRIX4x3.data[0], 0, this.data[0], 0, 3);
        System.arraycopy(mATRIX4x3.data[1], 0, this.data[1], 0, 3);
        System.arraycopy(mATRIX4x3.data[2], 0, this.data[2], 0, 3);
        System.arraycopy(mATRIX4x3.data[3], 0, this.data[3], 0, 3);
    }

    public final void GetForward(VEC3D vec3d) {
        vec3d.x = this.data[0][2];
        vec3d.y = this.data[1][2];
        vec3d.z = this.data[2][2];
    }

    public final void SetUp(VEC3D vec3d) {
        this.data[0][1] = vec3d.x;
        this.data[1][1] = vec3d.y;
        this.data[2][1] = vec3d.z;
    }

    public final void SetRight(VEC3D vec3d) {
        this.data[0][0] = vec3d.x;
        this.data[1][0] = vec3d.y;
        this.data[2][0] = vec3d.z;
    }

    public final void GetRight(VEC3D vec3d) {
        vec3d.x = this.data[0][0];
        vec3d.y = this.data[1][0];
        vec3d.z = this.data[2][0];
    }

    public final void Normalize() {
        VEC3D vec3d = VEC3D.tempVec[0];
        GetUp(vec3d);
        vec3d.Normalize();
        MATH.Clamp(vec3d, -1.0f, 1.0f);
        SetUp(vec3d);
        GetRight(vec3d);
        vec3d.Normalize();
        MATH.Clamp(vec3d, -1.0f, 1.0f);
        SetRight(vec3d);
        GetForward(vec3d);
        vec3d.Normalize();
        MATH.Clamp(vec3d, -1.0f, 1.0f);
        SetForward(vec3d);
    }

    public final void GetUp(VEC3D vec3d) {
        vec3d.x = this.data[0][1];
        vec3d.y = this.data[1][1];
        vec3d.z = this.data[2][1];
    }

    public static final void Transform3x3(MATRIX4x3 mATRIX4x3, VEC3D vec3d, VEC3D vec3d2) {
        VEC3D vec3d3 = VEC3D.tempVec[0];
        vec3d3.x = (mATRIX4x3.data[0][0] * vec3d.x) + (mATRIX4x3.data[0][1] * vec3d.y) + (mATRIX4x3.data[0][2] * vec3d.z);
        vec3d3.y = (mATRIX4x3.data[1][0] * vec3d.x) + (mATRIX4x3.data[1][1] * vec3d.y) + (mATRIX4x3.data[1][2] * vec3d.z);
        vec3d3.z = (mATRIX4x3.data[2][0] * vec3d.x) + (mATRIX4x3.data[2][1] * vec3d.y) + (mATRIX4x3.data[2][2] * vec3d.z);
        if (vec3d2 != null) {
            vec3d2.Copy(vec3d3);
        }
    }

    public final void MakeYRotation(float f) {
        float f2 = (f * 3.1415927f) / 180.0f;
        this.data[0][0] = (float) Math.cos(f2);
        this.data[0][2] = (float) Math.sin(f2);
        this.data[2][0] = this.data[0][2];
        this.data[2][2] = this.data[0][0];
    }
}
