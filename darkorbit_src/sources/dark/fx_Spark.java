package dark;

import util.ArrayList;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_Spark.class */
public class fx_Spark extends object {
    private ArrayList parentStack;
    static int iSparkCounter = 0;

    public static void spawn(XYZ_Vector xYZ_Vector) {
        spawn(xYZ_Vector, (((float) Math.random()) * 40.0f) - 20.0f, (((float) Math.random()) * 50.0f) - 20.0f, (((float) Math.random()) * 40.0f) - 20.0f);
    }

    public static void spawn(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        spawn(xYZ_Vector, xYZ_Vector2.x, xYZ_Vector2.y, xYZ_Vector2.z);
    }

    public static void spawn(XYZ_Vector xYZ_Vector, float f, float f2, float f3) {
        try {
            fx_Spark fx_spark = null;
            if (!statics.parent.common.s_fx_Sparks.isEmpty()) {
                fx_spark = (fx_Spark) statics.parent.common.s_fx_Sparks.pop();
            } else if (iSparkCounter < statics.iMaxSparks) {
                fx_spark = new fx_Spark(statics.parent.common.s_fx_Sparks);
            }
            if (fx_spark != null) {
                fx_spark.init(xYZ_Vector, f, f2, f3);
                statics.parent.gameEffectsList.add(fx_spark);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public fx_Spark(ArrayList arrayList) {
        this.name = "spark";
        iSparkCounter++;
        this.parentStack = arrayList;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("Spark objGroup");
        this.container.attach(statics.parent.common.m_spark);
    }

    @Override // dark.object
    public void update() {
        this.timeToLive -= statics.timingTick;
        if (this.timeToLive < 0.0f) {
            this.killme = true;
            return;
        }
        MathMethods.AddScaled(this.velVector, statics.gravityAccel, 25.0f * statics.timingTick, this.velVector);
        MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.position);
        if (statics.amap.GetHeight(this.position.x, this.position.z) > this.position.y) {
            this.killme = true;
        }
        if (statics.parent.Camera.isOnScreen(this.position)) {
            this.container.setAbsoluteOrientationVector(this.velVector.x, this.velVector.y, this.velVector.z, this.velVector.z, this.velVector.y, 0.0f - this.velVector.x);
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
    }

    @Override // dark.object
    public void destruct() {
        try {
            if (this.parentStack != null) {
                this.parentStack.push(this);
                statics.parent.gGlobalNonColl.removeObject(this.container);
            } else {
                this.container.detach();
                super.destruct();
                this.deleteMe = true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void init(XYZ_Vector xYZ_Vector, float f, float f2, float f3) {
        this.isdead = false;
        this.killme = false;
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.position.setTo(xYZ_Vector);
        this.velVector.setTo(f, f2, f3);
        if (this.velVector.LengthSquared() < 2500.0f) {
            this.velVector.Normalize();
            MathMethods.ScaleVector(this.velVector, 50.0f, this.velVector);
        }
        this.container.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        this.container.setAbsoluteOrientationVector(f, f2, f3, f3, f2, 0.0f - f);
        this.timeToLive = statics.fSparkLife * (((float) Math.random()) + 0.5f);
    }

    @Override // dark.object
    public void delete() {
        this.parentStack = null;
        iSparkCounter--;
        super.delete();
    }
}
