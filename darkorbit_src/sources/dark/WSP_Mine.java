package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/WSP_Mine.class */
public class WSP_Mine extends object {
    ArrayList parentStack;

    @Override // dark.object
    public void doHitStuff(object objectVar) {
        try {
            if (objectVar.team == this.team || this.primaryWeapon == null) {
                return;
            }
            this.primaryWeapon.fire(this, objectVar);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public WSP_Mine(WTModel wTModel, ArrayList arrayList) {
        super(null, 0.0f);
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("wsp_mine objGroup");
        this.name = "wsp_mine";
        this.parentStack = arrayList;
        this.container.attach(wTModel);
        this.container.setConstantRotation(0.0f, 1.0f, 0.0f, 360.0f);
        this.collisionMask = 64;
        this.container.setCollisionMask(this.collisionMask);
        this.collisionCheckMask = statics.parent.Ship.collisionCheckMask;
        this.collisionCheckType = 1;
        this.radius = 10.0f;
        this.mobile = true;
        this.bForceCollCheck = true;
    }

    @Override // dark.object
    public void destruct() {
        if (this.primaryWeapon != null) {
            this.primaryWeapon.fire(this, this);
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, 0.0f, 0);
        }
        if (this.parentStack != null) {
            this.parentStack.push(this);
            statics.parent.gGlobalNonColl.removeObject(this.container);
        } else {
            try {
                super.destruct();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void init(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, I_Weapon i_Weapon, float f2, int i) {
        this.primaryWeapon = i_Weapon;
        this.team = i;
        this.timeToLive = f2;
        this.heading = f;
        this.position.setTo(xYZ_Vector);
        this.velVector.setTo(xYZ_Vector2);
        MathMethods.ScaleVector(this.velVector, 0.3f, this.velVector);
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.container.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        this.container.setAbsoluteOrientation(0.0f, 1.0f, 0.0f, this.heading);
        this.isdead = false;
        this.killme = false;
    }

    @Override // dark.object
    public void hitFor(float f) {
        super.hitFor(f);
        this.killme = true;
    }
}
