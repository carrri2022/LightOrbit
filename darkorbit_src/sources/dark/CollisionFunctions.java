package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/CollisionFunctions.class */
public class CollisionFunctions {
    private static float tFloat1;
    private static float tFloat2;
    private static float QFq;
    private static float QFs;
    private static float QFsq;
    private static float SSCr;
    private static float SSCs;
    private static float SSCt;
    private static float SSCrab;
    private static float SSCu;
    private static float SSCd;
    private static float SSCa;
    private static float SSCb;
    private static float SSCc;
    private static float SBCds;
    private static float SBCde;
    private static float SBCrs;
    private static float SBCnp;
    private static int SBCi;
    private static float SHhPos;
    private static int SHi;
    private static float Reflect;
    private static XYZ_Vector va = new XYZ_Vector();
    private static XYZ_Vector vb = new XYZ_Vector();
    private static XYZ_Vector ab = new XYZ_Vector();
    private static XYZ_Vector vab = new XYZ_Vector();
    private static XYZ_Vector testP = new XYZ_Vector();
    private static XYZ_Vector scratchD = new XYZ_Vector();
    private static XYZ_Vector scratchE = new XYZ_Vector();
    private static XYZ_Vector scratchF = new XYZ_Vector();
    private static XYZ_Vector scratchG = new XYZ_Vector();
    private static float[] SSCrez = new float[2];
    private static float[] SBCplane = new float[6];
    private static float[] SBCDA = new float[3];
    private static float[] SBCDB = new float[3];
    private static float[] SBCD = new float[3];

    private static final void Scale(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2) {
        xYZ_Vector2.x = xYZ_Vector.x * f;
        xYZ_Vector2.y = xYZ_Vector.y * f;
        xYZ_Vector2.z = xYZ_Vector.z * f;
    }

    public static final boolean SphereSphereCollision(float f, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f2, XYZ_Vector xYZ_Vector3, XYZ_Vector xYZ_Vector4, XYZ_Vector xYZ_Vector5, XYZ_Vector xYZ_Vector6, XYZ_Vector xYZ_Vector7, XYZ_Vector xYZ_Vector8) {
        Subtract(xYZ_Vector2, xYZ_Vector, va);
        Subtract(xYZ_Vector4, xYZ_Vector3, vb);
        Subtract(xYZ_Vector, xYZ_Vector3, ab);
        Subtract(va, vb, vab);
        SSCr = (vab.x * vab.x) + (vab.y * vab.y) + (vab.z * vab.z);
        SSCs = (ab.x * vab.x) + (ab.y * vab.y) + (ab.z * vab.z);
        SSCt = (ab.x * ab.x) + (ab.y * ab.y) + (ab.z * ab.z);
        SSCrab = f + f2;
        if (SSCr == 0.0f) {
            return false;
        }
        if ((ab.x * ab.x) + (ab.y * ab.y) + (ab.z * ab.z) < SSCrab * SSCrab) {
            xYZ_Vector7.Copy(xYZ_Vector);
            xYZ_Vector8.Copy(xYZ_Vector3);
            return true;
        }
        SSCu = (-SSCs) / SSCr;
        SSCd = (SSCu * SSCu * SSCr) + (2.0f * SSCu * SSCs) + SSCt;
        if (SSCd > SSCrab * SSCrab) {
            return false;
        }
        AddScaled(xYZ_Vector, va, SSCu, xYZ_Vector5);
        AddScaled(xYZ_Vector3, vb, SSCu, xYZ_Vector6);
        SSCa = SSCr;
        SSCb = 2.0f * SSCs;
        SSCc = SSCt - (SSCrab * SSCrab);
        QuadraticFormula(SSCa, SSCb, SSCc, SSCrez);
        SSCu = Math.min(SSCrez[0], SSCrez[1]);
        if (0.0f > SSCu || SSCu > 1.0f) {
            return false;
        }
        AddScaled(xYZ_Vector, va, SSCu, xYZ_Vector7);
        AddScaled(xYZ_Vector3, vb, SSCu, xYZ_Vector8);
        return true;
    }

    private static final void Subtract(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x - xYZ_Vector2.x;
        xYZ_Vector3.y = xYZ_Vector.y - xYZ_Vector2.y;
        xYZ_Vector3.z = xYZ_Vector.z - xYZ_Vector2.z;
    }

    private static final boolean PointHeightmap(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3, XYZ_Vector xYZ_Vector4) {
        if (statics.amap.GetHeight(xYZ_Vector2.x, xYZ_Vector2.z) <= xYZ_Vector2.y) {
            return false;
        }
        xYZ_Vector3.setTo(statics.amap.faceNormal);
        xYZ_Vector4.setTo(xYZ_Vector);
        return true;
    }

    private static final void AddScaled(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = xYZ_Vector.x + (xYZ_Vector2.x * f);
        xYZ_Vector3.y = xYZ_Vector.y + (xYZ_Vector2.y * f);
        xYZ_Vector3.z = xYZ_Vector.z + (xYZ_Vector2.z * f);
    }

    public static final float checkLandscape(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f) {
        MathMethods.VectorDifference(xYZ_Vector2, xYZ_Vector, scratchD);
        tFloat1 = scratchD.Length();
        scratchD.Normalize();
        tFloat2 = f;
        while (tFloat2 < tFloat1) {
            MathMethods.AddScaled(xYZ_Vector, scratchD, tFloat2, scratchE);
            if (statics.amap.GetHeight(scratchE.x, scratchE.z) >= scratchE.y) {
                return tFloat2;
            }
            tFloat2 += f;
        }
        return -1.0f;
    }

    public static final float checkLandscape(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2) {
        tFloat2 = f2;
        while (tFloat2 < f) {
            MathMethods.AddScaled(xYZ_Vector, xYZ_Vector2, tFloat2, scratchE);
            if (statics.amap.GetHeight(scratchE.x, scratchE.z) >= scratchE.y) {
                return tFloat2;
            }
            tFloat2 += f2;
        }
        return -1.0f;
    }

    public static final boolean SimpleSphereCollision(float f, XYZ_Vector xYZ_Vector, float f2, XYZ_Vector xYZ_Vector2) {
        return MathMethods.VectorSquaredDistance(xYZ_Vector, xYZ_Vector2) < (f * f) + (f2 * f2);
    }

    public static final boolean RayBoxCollision() {
        return false;
    }

    private static final float DotProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return (xYZ_Vector.x * xYZ_Vector2.x) + (xYZ_Vector.y * xYZ_Vector2.y) + (xYZ_Vector.z * xYZ_Vector2.z);
    }

    private static final void CrossProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = (xYZ_Vector.y * xYZ_Vector2.z) - (xYZ_Vector.z * xYZ_Vector2.y);
        xYZ_Vector3.y = (xYZ_Vector.z * xYZ_Vector2.x) - (xYZ_Vector.x * xYZ_Vector2.z);
        xYZ_Vector3.z = (xYZ_Vector.x * xYZ_Vector2.y) - (xYZ_Vector.y * xYZ_Vector2.x);
    }

    public static final boolean SphereHeightmap(float f, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3, XYZ_Vector xYZ_Vector4) {
        if (f < 1.0f) {
            return PointHeightmap(xYZ_Vector, xYZ_Vector2, xYZ_Vector3, xYZ_Vector4);
        }
        SHi = 0;
        while (SHi < 4) {
            testP.Copy(xYZ_Vector2);
            switch (SHi) {
                case 0:
                    testP.z += f;
                    SHhPos = statics.amap.GetHeight(testP.x, testP.z);
                    break;
                case 1:
                    testP.x -= f;
                    SHhPos = statics.amap.GetHeight(testP.x, testP.z);
                    break;
                case 2:
                    testP.x += f;
                    SHhPos = statics.amap.GetHeight(testP.x, testP.z);
                    break;
                case 3:
                    testP.z -= f;
                    SHhPos = statics.amap.GetHeight(testP.x, testP.z);
                    break;
            }
            if (xYZ_Vector2.y < SHhPos) {
                xYZ_Vector3.setTo(statics.amap.faceNormal);
                xYZ_Vector4.setTo(xYZ_Vector);
                return true;
            }
            SHi++;
        }
        return false;
    }

    private static final boolean QuadraticFormula(float f, float f2, float f3, float[] fArr) {
        QFq = (f2 * f2) - ((4.0f * f) * f3);
        if (QFq < 0.0f) {
            return false;
        }
        QFs = 1.0f / (2.0f * f);
        QFsq = (float) Math.sqrt(QFq);
        fArr[0] = ((-f2) + QFsq) * QFs;
        fArr[1] = ((-f2) - QFsq) * QFs;
        return true;
    }

    private static final void ReflectVector(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3, float f) {
        Reflect = (xYZ_Vector.x * xYZ_Vector2.x) + (xYZ_Vector.y * xYZ_Vector2.y) + (xYZ_Vector.z * xYZ_Vector2.z);
        Reflect *= f;
        xYZ_Vector3.x = xYZ_Vector.x - (xYZ_Vector2.x * Reflect);
        xYZ_Vector3.y = xYZ_Vector.y - (xYZ_Vector2.y * Reflect);
        xYZ_Vector3.z = xYZ_Vector.z - (xYZ_Vector2.z * Reflect);
    }

    /* JADX WARN: Code restructure failed: missing block: B:68:0x04c6, code lost:
    
        continue;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static final boolean SphereBoxCollision(float r6, util.XYZ_Vector r7, util.XYZ_Vector r8, util.XYZ_Vector r9, util.XYZ_Vector r10, util.XYZ_Vector r11, util.XYZ_Vector r12) {
        /*
            Method dump skipped, instruction units count: 1240
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.CollisionFunctions.SphereBoxCollision(float, util.XYZ_Vector, util.XYZ_Vector, util.XYZ_Vector, util.XYZ_Vector, util.XYZ_Vector, util.XYZ_Vector):boolean");
    }
}
