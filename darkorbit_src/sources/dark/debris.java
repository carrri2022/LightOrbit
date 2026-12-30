package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/debris.class */
public class debris extends object {
    WTModel model;
    ArrayList parentStack;

    public debris(ArrayList arrayList) {
        this.parentStack = arrayList;
        switch ((int) (Math.random() * 3.0d)) {
            case 0:
                this.model = statics.parent.common.m_debris1;
                break;
            case 1:
                this.model = statics.parent.common.m_debris2;
                break;
            case 2:
                this.model = statics.parent.common.m_debris3;
                break;
            default:
                this.model = statics.parent.common.m_debris1;
                break;
        }
        this.name = "debris";
        this.useGravity = true;
        this.radius = 0.25f;
        this.collisionCheckType = 1;
        this.velVector.y = (((float) Math.random()) * 30.0f) - 5.0f;
        this.velVector.x += (((float) Math.random()) * 30.0f) - 15.0f;
        this.velVector.z += (((float) Math.random()) * 30.0f) - 15.0f;
        this.timeToLive = 6.0f;
        this.collisionCheckMask = 3;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.attach(this.model);
        this.container.setName("debris objGroup");
    }

    @Override // dark.object
    public void update() {
        this.velVector.y -= statics.timingTick * 40.0f;
        MathMethods.ScaleVector(this.velVector, 0.9f, this.velVector);
        if (this.timeToLive > 1.0f) {
            MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.scratch1);
            if (CollisionFunctions.SphereHeightmap(0.1f, this.position, this.scratch1, this.cNormal, this.cPosition)) {
                MathMethods.ReflectVelocity(this.velVector, this.cNormal, this.velVector, 2.5f);
                MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.scratch1);
                this.position.setTo(this.scratch1);
            } else {
                this.position.setTo(this.scratch1);
            }
        } else {
            MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.position);
        }
        this.timeToLive -= statics.timingTick;
        if (this.timeToLive <= 0.0f) {
            this.killme = true;
        }
        if (statics.parent.Camera.isOnScreen(this.position)) {
            this.container.setPosition(this.position.x, this.position.y, this.position.z);
        }
    }

    @Override // dark.object
    public void destruct() {
        this.container.setConstantRotation(0.0f, 0.0f, 0.0f, 0.0f);
        if (this.parentStack != null) {
            this.parentStack.push(this);
            statics.parent.gGlobalNonColl.removeObject(this.container);
        } else {
            super.destruct();
            delete();
        }
    }

    public void init(XYZ_Vector xYZ_Vector) {
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.killme = false;
        this.isdead = false;
        this.position.setTo(xYZ_Vector);
        this.velVector.y = (((float) Math.random()) * 30.0f) - 5.0f;
        this.velVector.x = (((float) Math.random()) * 30.0f) - 15.0f;
        this.velVector.z = (((float) Math.random()) * 30.0f) - 15.0f;
        this.timeToLive = 3.0f;
        this.container.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        this.container.setConstantRotation(Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, (((float) Math.random()) * 300.0f) + 30.0f);
    }

    @Override // dark.object
    public void delete() {
        this.parentStack = null;
        if (this.container != null) {
            this.container.detach();
        }
        this.model = null;
        super.delete();
    }
}
