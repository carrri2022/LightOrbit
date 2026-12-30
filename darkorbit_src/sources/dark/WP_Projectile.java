package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/WP_Projectile.class */
public class WP_Projectile extends object {
    boolean dieWhenHit;
    boolean b_queuedhit;
    boolean b_isHit;
    ArrayList parentStack;
    XYZ_Vector tVec;
    float s_nexthittime;
    WTModel theModel;

    @Override // dark.object
    public void doHitStuff(object objectVar) {
        if (objectVar != null) {
            super.doHitStuff(objectVar);
        }
        for (int i = 0; i < statics.iSparksPerProjectile; i++) {
            fx_Spark.spawn(this.position);
        }
        if (this.dieWhenHit) {
            this.killme = true;
        }
    }

    public WP_Projectile(WTModel wTModel, ArrayList arrayList) {
        super(null, 0.0f);
        if (this.container == null) {
            this.container = statics.parent.common.getGroup();
        }
        this.container.setAbsoluteScale(1.0f, 1.0f, 1.0f);
        this.container.setName("wp_projectile objGroup");
        this.tVec = new XYZ_Vector();
        this.parentStack = arrayList;
        this.dieWhenHit = true;
        this.collisionCheckMask = 1926;
        this.collisionMask = 32;
        this.container.setCollisionMask(this.collisionMask);
        this.container.attach(wTModel);
        this.solid = false;
        this.name = "WP_Projectile";
        this.damageOutput = 20;
        this.s_nexthittime = 0.0f;
        this.theModel = wTModel;
    }

    /* JADX WARN: Removed duplicated region for block: B:25:0x017f  */
    /* JADX WARN: Removed duplicated region for block: B:29:0x01a8  */
    /* JADX WARN: Removed duplicated region for block: B:37:0x020e  */
    /* JADX WARN: Removed duplicated region for block: B:41:0x024b  */
    /* JADX WARN: Removed duplicated region for block: B:49:0x02b1  */
    /* JADX WARN: Removed duplicated region for block: B:53:0x02ee  */
    @Override // dark.object
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void update() {
        /*
            Method dump skipped, instruction units count: 1512
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.WP_Projectile.update():void");
    }

    @Override // dark.object
    public void destruct() {
        this.b_queuedhit = false;
        if (this.parentStack == null) {
            super.destruct();
        } else {
            this.parentStack.push(this);
            statics.parent.gGlobalNonColl.removeObject(this.container);
        }
    }

    public void init(float f, XYZ_Vector xYZ_Vector, float f2, XYZ_Vector xYZ_Vector2, float f3, float f4) {
        this.solid = false;
        this.timeToLive = f;
        this.killme = false;
        this.isdead = false;
        this.position.setTo(xYZ_Vector);
        this.position.y = statics.playHeight;
        this.velVector.setTo(xYZ_Vector2);
        this.heading = f2;
        this.setVel = f4;
        this.name = "WP_Projectile";
        this.hull.h_hp = 1.0f;
        this.damageOutput = 0;
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.container.setConstantRotation(0.0f, 0.0f, 0.0f, 0.0f);
        this.container.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
    }

    @Override // dark.object
    public void delete() {
        super.delete();
        this.theModel = null;
    }
}
