package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/WSP_Mortar.class */
public class WSP_Mortar extends object {
    private int i;
    private XYZ_Vector tVec;
    private float gNeg;
    private ArrayList parentStack;

    @Override // dark.object
    public void doHitStuff(object objectVar) {
        super.doHitStuff(objectVar);
        this.killme = true;
    }

    public WSP_Mortar(WTModel wTModel, ArrayList arrayList) {
        super(null, 0.0f);
        this.tVec = new XYZ_Vector();
        if (this.container == null) {
            this.container = statics.parent.common.getGroup();
        }
        this.container.setAbsoluteScale(1.0f, 1.0f, 1.0f);
        this.container.setName("wsp_mortar objGroup");
        this.parentStack = arrayList;
        this.container.attach(wTModel);
        this.collisionMask = 64;
        this.container.setCollisionMask(this.collisionMask);
        this.collisionCheckMask = statics.parent.Ship.collisionCheckMask;
        this.collisionCheckType = 1;
    }

    @Override // dark.object
    public void update() {
        super.update();
        MathMethods.AddScaled(this.velVector, statics.gravityAccel, 25.0f * statics.timingTick, this.velVector);
        this.container.setAbsoluteOrientationVector(this.velVector.x, this.velVector.y, this.velVector.z, 0.0f - this.velVector.z, this.velVector.y, this.velVector.x);
        if (this.isHit || this.position.y <= statics.playHeight) {
            this.killme = true;
        }
    }

    @Override // dark.object
    public void destruct() {
        try {
            if (this.primaryWeapon != null) {
                this.primaryWeapon.fire(this, null);
                this.velVector.Reset();
                statics.parent.common.explosion.newExp(this.position, 0.0f, this.velVector, 0.0f, 1, 5.0f);
            }
            this.primaryWeapon = null;
            if (this.parentStack == null) {
                super.destruct();
            } else {
                this.parentStack.push(this);
                statics.parent.gGlobalNonColl.removeObject(this.container);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void init(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, I_Weapon i_Weapon, float f) {
        this.position.setTo(xYZ_Vector);
        this.hp = 1.0f;
        this.gNeg = f;
        MathMethods.VectorDifference(xYZ_Vector2, this.position, this.velVector);
        this.velVector.y = 0.0f;
        this.setVel = this.velVector.Length();
        this.velVector.y = 0.0f - (statics.gravityAccel.y * 12.5f);
        this.heading = headingTo(xYZ_Vector2);
        this.isdead = false;
        this.killme = false;
        this.primaryWeapon = i_Weapon;
        this.position.setTo(xYZ_Vector);
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        this.container.setAbsoluteOrientationVector(this.velVector.x, this.velVector.y, this.velVector.z, 0.0f - this.velVector.z, this.velVector.y, this.velVector.x);
        this.isHit = false;
    }

    @Override // dark.object
    public void hitFor(float f) {
        super.hitFor(f);
        this.killme = true;
    }

    @Override // dark.object
    public void hitLandscape() {
        this.killme = true;
    }
}
