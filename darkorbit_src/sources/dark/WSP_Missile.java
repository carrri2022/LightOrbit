package dark;

import terrain.TMAPDEF;
import terrain.TMAPPATCH;
import util.ArrayList;
import util.VEC3D;
import util.XYZ_Vector;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTDrop;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/WSP_Missile.class */
public class WSP_Missile extends object {
    private XYZ_Vector targetPos;
    protected object target;
    private boolean b_queuedhit;
    private boolean b_isHit;
    float lockTime;
    float maxLockTime;
    private float s_nexthittime;
    float suggestedTurnVel;
    private float targetDir;
    private float dirToTurn;
    private float moveMax;
    private VEC3D retPos;
    private ArrayList parentStack;
    private WTDrop reticle;
    private boolean retVisible;
    private float targettingDelay;
    private int targetMask;
    private int retHalfSize;
    private int retLargeHalfSize;
    private int retCurrentHalfSize;
    private float retShrinkAmount;
    static String sLockSoundFile;
    private fx_Contrail contrail;
    private float fFlareOffset;

    @Override // dark.object
    public void doHitStuff(object objectVar) {
        this.killme = true;
        if (objectVar == null) {
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, 2.0f, 0);
            return;
        }
        super.doHitStuff(objectVar);
        if (objectVar.team == this.team || (!objectVar.solid && (objectVar.collisionMask & 1024) <= 0)) {
            this.killme = false;
        } else {
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, 2.0f, 0);
            this.primaryWeapon.doFire(this, false, this.position, this.heading, this.velVector, objectVar);
        }
    }

    public WSP_Missile(WTModel wTModel, ArrayList arrayList) {
        this(wTModel, arrayList, 0.0f);
    }

    public WSP_Missile(WTModel wTModel, ArrayList arrayList, float f) {
        super(null, 0.0f);
        if (this.container == null) {
            this.container = statics.parent.common.getGroup();
        }
        this.container.setName("wsp_missile objGroup");
        this.parentStack = arrayList;
        this.container.attach(wTModel);
        this.container.setAbsoluteScale(1.5f, 1.5f, 1.5f);
        this.collisionMask = 64;
        this.container.setCollisionMask(this.collisionMask);
        this.targetPos = new XYZ_Vector();
        this.collisionCheckType = 1;
        this.radius = 0.5f;
        this.retPos = new VEC3D();
        if (sLockSoundFile == null) {
            sLockSoundFile = statics.darkScript.getScriptSetting("/Sounds/Player/missileLock");
        }
        if (f != 0.0f) {
            try {
                this.fFlareOffset = f;
                if (statics.parent.common.ba_Flares[0] != null) {
                    WTModel wTModelCreatePlane = statics.parent.Wt.createPlane(4.0f, 4.0f, false, 0.0f, 0.0f, 1);
                    WTGroup wTGroupCreateGroup = statics.parent.Wt.createGroup();
                    wTGroupCreateGroup.attach(wTModelCreatePlane);
                    wTModelCreatePlane.setTexture(statics.parent.common.ba_Flares[0]);
                    wTModelCreatePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                    this.container.addObject(wTGroupCreateGroup);
                    wTGroupCreateGroup.setPosition(0.0f, 0.0f, f);
                    wTGroupCreateGroup.setLookAt(statics.parent.Camera.cam);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void ai() {
        if (this.target == null) {
            this.velVector.y = 0.0f;
        } else if (this.target.isdead || this.target.killme || Math.abs(this.target.position.y - statics.parent.Ship.position.y) >= 1.0f) {
            this.velVector.y = 0.0f;
            if (this.targetMask > 0) {
                this.targettingDelay = 0.1f;
            } else {
                this.timeToLive = (((float) Math.random()) * 2.0f) + 2.0f;
            }
            this.target = null;
        } else {
            this.lockTime -= statics.timingTick;
            if (this.lockTime < 0.0f) {
                MathMethods.AddScaled(this.target.position, this.target.velVector, 3.0f * statics.timingTick, this.targetPos);
                this.setVel += this.engine.e_acceleration * statics.timingTick;
                if (this.setVel > this.engine.e_maxVel) {
                    this.setVel = this.engine.e_maxVel;
                }
                this.targetDir = headingTo(this.targetPos);
                this.dirToTurn = turnTo(this.heading, this.targetDir);
                this.engine.e_turnVel = (-this.suggestedTurnVel) * (this.lockTime / this.maxLockTime);
                if (this.dirToTurn > this.engine.e_turnVel * statics.timingTick) {
                    this.heading += this.engine.e_turnVel * statics.timingTick;
                } else if (this.dirToTurn < 0.0f - (this.engine.e_turnVel * statics.timingTick)) {
                    this.heading -= this.engine.e_turnVel * statics.timingTick;
                } else {
                    this.heading = this.targetDir;
                    this.setVel += this.engine.e_acceleration * statics.timingTick;
                }
            }
        }
        this.container.setOrientationVector(this.velVector.x, this.velVector.y, this.velVector.z, 0.0f, 1.0f, 0.0f);
    }

    /* JADX WARN: Removed duplicated region for block: B:103:0x0515  */
    /* JADX WARN: Removed duplicated region for block: B:79:0x0407  */
    /* JADX WARN: Removed duplicated region for block: B:83:0x043e  */
    /* JADX WARN: Removed duplicated region for block: B:87:0x0461  */
    /* JADX WARN: Removed duplicated region for block: B:91:0x0484  */
    /* JADX WARN: Removed duplicated region for block: B:99:0x04de  */
    @Override // dark.object
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void update() {
        /*
            Method dump skipped, instruction units count: 1871
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.WSP_Missile.update():void");
    }

    private void getReticle() {
        if (this.reticle != null) {
            return;
        }
        try {
            WTBitmap bitmap = statics.parent.assets.getBitmap("art/hud/reticle.wpg");
            bitmap.setColorKey(255, 0, 255);
            this.reticle = statics.parent.Camera.cam.addDrop(bitmap, true);
            this.reticle.make3d();
            this.retHalfSize = (int) (statics.parent.Wt.getWidth() * 0.025f);
            this.retLargeHalfSize = this.retHalfSize * 3;
            this.retCurrentHalfSize = this.retLargeHalfSize;
            this.retShrinkAmount = (this.retLargeHalfSize - this.retHalfSize) / 0.75f;
            this.reticle.setSize(this.retCurrentHalfSize * 2, this.retCurrentHalfSize * 2);
            WTDrop wTDrop = this.reticle;
            this.retVisible = false;
            wTDrop.setVisible(false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void destruct() {
        if (this.contrail != null) {
            this.contrail.release();
        }
        this.contrail = null;
        if (this.parentStack != null) {
            this.parentStack.push(this);
            statics.parent.gGlobalNonColl.removeObject(this.container);
        } else {
            super.destruct();
        }
        if (this.reticle != null) {
            WTDrop wTDrop = this.reticle;
            this.retVisible = false;
            wTDrop.setVisible(false);
        }
        if (this.primaryWeapon != null) {
            this.primaryWeapon.doFire(this, true, this.position, this.heading, this.velVector, null);
        }
    }

    public void init(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2, object objectVar, I_Weapon i_Weapon) {
        init(xYZ_Vector, f, xYZ_Vector2, f2, objectVar, i_Weapon, -1.0f, 0);
    }

    public void init(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2, object objectVar, I_Weapon i_Weapon, float f3, int i) {
        this.targetMask = i;
        this.targettingDelay = f3 + (0.5f * (((float) Math.random()) - 0.5f));
        this.primaryWeapon = i_Weapon;
        this.killme = false;
        if (f3 < 0.0f) {
            this.target = objectVar;
        } else {
            this.target = null;
        }
        if (this.target != null) {
            statics.parent.sounds.playSound(sLockSoundFile);
        }
        I_Hull i_Hull = this.hull;
        this.hull.h_hp = 10.0f;
        i_Hull.h_maxHp = 10.0f;
        I_Engine i_Engine = this.engine;
        this.engine.e_mana = 100.0f;
        i_Engine.e_maxMana = 100.0f;
        this.engine.e_turnVel = 240.0f;
        this.engine.e_acceleration = 20.0f;
        this.engine.e_maxVel = f2;
        this.engine.e_minVel = f2 - 10.0f;
        this.hull.h_massAdjustment = 3.0f;
        this.damageOutput = 190;
        this.solid = false;
        this.collisionCheckMask = 3971;
        this.timeToLive = 20.0f;
        this.targetPos.Reset();
        this.lockTime = 0.2f;
        this.maxLockTime = 0.8f;
        this.suggestedTurnVel = 1000.0f;
        this.heading = f;
        this.position.setTo(xYZ_Vector);
        this.velVector.setTo(xYZ_Vector2);
        this.setVel = f2;
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.container.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
        try {
            if (this.target != null && this.target.position != null) {
                getReticle();
                WTDrop wTDrop = this.reticle;
                this.retVisible = true;
                wTDrop.setVisible(true);
                statics.parent.Camera.worldToScreen(this.target.position, this.retPos);
                this.retCurrentHalfSize = this.retLargeHalfSize;
                this.reticle.setSize(this.retCurrentHalfSize * 2, this.retCurrentHalfSize * 2);
                this.reticle.setPosition(((int) this.retPos.x) - this.retCurrentHalfSize, ((int) this.retPos.y) - this.retCurrentHalfSize);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (statics.iContrails > 0 && this.contrail == null) {
            this.contrail = statics.parent.common.getContrail();
        }
        if (this.contrail != null) {
            this.contrail.init(this.position, this.heading);
        }
    }

    public boolean acquireTarget(int i) {
        float f = 5000.0f;
        this.target = null;
        TMAPDEF tmapdef = statics.amap;
        int i2 = tmapdef.cPointer;
        for (int i3 = 0; i3 < i2; i3++) {
            TMAPPATCH tmappatch = tmapdef.a_VisList[i3];
            if (tmappatch != null) {
                for (int i4 = 0; i4 < tmappatch.ObjCount; i4++) {
                    object objectVar = tmappatch.ObjectList[i4].objRef;
                    if (objectVar.team == 0 && (objectVar.collisionMask & i) > 0) {
                        float fSquaredDistanceBetweenXZ = MathMethods.SquaredDistanceBetweenXZ(objectVar.position, this.position);
                        if (fSquaredDistanceBetweenXZ <= f && Math.abs(objectVar.position.y - statics.parent.Ship.position.y) < 1.0f) {
                            this.target = objectVar;
                            f = fSquaredDistanceBetweenXZ;
                        }
                    }
                }
            }
        }
        return this.target != null;
    }

    @Override // dark.object
    public void delete() {
        if (this.contrail != null) {
            this.contrail.release();
        }
        this.contrail = null;
        if (this.container != null) {
            this.container.detach();
        }
        if (this.reticle != null) {
            statics.parent.Camera.cam.removeDrop(this.reticle);
            this.reticle.detach();
        }
        this.reticle = null;
        this.primaryWeapon = null;
        this.target = null;
        super.delete();
    }

    @Override // dark.object
    public void hitFor(float f) {
        this.killme = true;
    }
}
