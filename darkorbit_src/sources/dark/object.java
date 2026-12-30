package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPOBJECTDELETECALLBACK;
import terrain.TMAPPATCH;
import terrain.TVISIBLECALLBACK;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTCollisionInfo;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTObject;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/object.class */
public abstract class object implements WTConstants, TMAPOBJECTDELETECALLBACK, TVISIBLECALLBACK {
    static int selfCounter;
    int iParentListID;
    int id;
    String name;
    String mapScriptHeader;
    String actorPath;
    protected fx_shadow theShadow;
    protected boolean bShadow;
    boolean bIsBSP;
    float fSolidTimeout;
    public int inventoryFlags;
    int trigLink;
    int team;
    object p_next;
    object p_prev;
    boolean usesActor;
    boolean b_isLoading;
    boolean b_loaded;
    WTActor actor;
    WTModel theModel;
    public WTGroup container;
    WTGroup tBSPRef;
    public XYZ_Vector position;
    XYZ_Vector velVector;
    boolean useGravity;
    float setVel;
    float heading;
    float radius;
    boolean mobile;
    boolean useItems;
    boolean deleteMe;
    float tFloat;
    float[] scaling;
    float positionSavedY;
    float velVecSavedY;
    float fControllessTimer;
    float fExplosionRingRadius;
    float hp;
    int spawnerID;
    int damageOutput;
    int collisionMask;
    int collisionCheckMask;
    int childCollisionCheckMask;
    int collisionCheckType;
    object hitObj;
    boolean solid;
    boolean bForceCollCheck;
    boolean bSimpleCollCheck;
    Object tData;
    private int iCollisionCounter;
    private float tslice;
    XYZ_Vector respawnPoint;
    XYZ_Vector scratch1;
    XYZ_Vector nVelocity;
    XYZ_Vector cNormal;
    XYZ_Vector cPosition;
    WTCollisionInfo cInfo;
    TMAPPATCH sPatch;
    private TMAPOBJECT tObj;
    I_Weapon primaryWeapon;
    public I_Shield shield;
    public I_Engine engine;
    public I_Hull hull;
    boolean isHit;
    boolean bPatchIsHit;
    boolean isPositioned;
    boolean updateable;
    boolean killme;
    boolean isdead;
    float timeToLive;
    float fHarmTouch;
    private float xoff;
    private float zoff;
    private float angle2;
    boolean bUseGroup;

    /* JADX WARN: Failed to find 'out' block for switch in B:13:0x0052. Please report as an issue. */
    public final boolean LoadBSP() {
        try {
            if (this.tBSPRef == null || this.b_loaded) {
                return this.b_loaded;
            }
            this.b_loaded = this.tBSPRef.isLoadedWithChildren();
            if (this.b_loaded) {
                WTGroup objectByName = this.tBSPRef.getObjectByName("Default");
                try {
                    int childCount = objectByName.getChildCount();
                    for (int i = 0; i < childCount; i++) {
                        WTGroup childByIndex = objectByName.getChildByIndex(i);
                        switch (childByIndex.getObjectType()) {
                            case 54:
                                WTGroup wTGroup = childByIndex;
                                if (!wTGroup.getName().startsWith("clip")) {
                                    wTGroup.setCollisionMask(0);
                                }
                                break;
                            default:
                                break;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                this.usesActor = false;
                this.bIsBSP = true;
            }
        } catch (Exception e2) {
            e2.printStackTrace();
        }
        return this.b_loaded;
    }

    public void doHitStuff(object objectVar) {
        if (objectVar.team != this.team || (objectVar.collisionMask & 96) > 0) {
            objectVar.hitFor((objectVar.collisionMask & 96) > 0 ? this.damageOutput + 1 : this.damageOutput);
            if (this.fHarmTouch > 0.0f) {
                objectVar.hitFor(100000.0f);
            }
        }
    }

    public float headingTo(XYZ_Vector xYZ_Vector) {
        return MathMethods.radiansToDegrees((float) Math.atan2(xYZ_Vector.x - this.position.x, xYZ_Vector.z - this.position.z));
    }

    public float turnTo(float f, float f2) {
        return f2 - f > 180.0f ? (f2 - f) - 360.0f : f2 - f < -180.0f ? (f2 - f) + 360.0f : f2 - f;
    }

    @Override // terrain.TMAPOBJECTDELETECALLBACK
    public void ObjectDelete(TMAPOBJECT tmapobject) {
    }

    public object() {
        int i = selfCounter;
        selfCounter = i + 1;
        this.id = i;
        this.name = "barebones object";
        this.position = new XYZ_Vector();
        this.updateable = true;
        this.solid = true;
        this.scratch1 = new XYZ_Vector();
        this.nVelocity = new XYZ_Vector();
        this.cNormal = new XYZ_Vector();
        this.cPosition = new XYZ_Vector();
        this.respawnPoint = new XYZ_Vector();
        this.velVector = new XYZ_Vector();
    }

    public object(XYZ_Vector xYZ_Vector) {
        this();
        this.position.setTo(xYZ_Vector);
        this.respawnPoint.setTo(xYZ_Vector);
    }

    public object(XYZ_Vector xYZ_Vector, float f) {
        this(xYZ_Vector, f, true);
    }

    public object(XYZ_Vector xYZ_Vector, float f, boolean z) {
        int i = selfCounter;
        selfCounter = i + 1;
        this.id = i;
        this.name = "object";
        this.useItems = z;
        this.heading = f;
        this.respawnPoint = new XYZ_Vector();
        this.position = new XYZ_Vector();
        if (xYZ_Vector != null) {
            this.respawnPoint.setTo(xYZ_Vector);
            this.position.setTo(xYZ_Vector);
        }
        this.velVector = new XYZ_Vector();
        this.scratch1 = new XYZ_Vector();
        this.nVelocity = new XYZ_Vector();
        this.cNormal = new XYZ_Vector();
        this.cPosition = new XYZ_Vector();
        this.mobile = true;
        this.solid = true;
        this.updateable = true;
        this.radius = 2.5f;
        this.collisionCheckType = 2;
        this.bUseGroup = true;
        if (this.useItems) {
            this.shield = new I_Shield(401, false);
            this.engine = new I_Engine(501, false);
            this.hull = new I_Hull(601, false);
        }
    }

    public void LoadActor() {
        try {
            if (this.b_isLoading && !this.b_loaded && this.actor != null) {
                this.b_loaded = this.actor.isLoaded();
                this.b_isLoading = !this.b_loaded;
                return;
            }
            this.b_isLoading = true;
            this.b_loaded = false;
            if (this.actor != null) {
                this.actor.setUserData("");
                this.container.removeObject(this.actor);
                this.actor.stopMotion();
                this.actor = null;
            }
            this.actor = statics.parent.common.getActor(this.actorPath);
            this.actor.setAbsoluteScale(this.scaling[0], this.scaling[1], this.scaling[2]);
            this.actor.setUserData(this);
            this.actor.setCollisionMask(this.collisionMask);
            this.actor.setName(this.actorPath);
            if (!this.mobile || this.hull == null) {
                return;
            }
            this.actor.setCollisionBox(this.hull.BBoxMin.x, this.hull.BBoxMax.x, this.hull.BBoxMin.y, this.hull.BBoxMax.y, this.hull.BBoxMin.z, this.hull.BBoxMax.z);
        } catch (Exception e) {
            this.b_loaded = false;
            this.b_isLoading = false;
            this.actor = null;
            e.printStackTrace();
        }
    }

    final boolean PatchCollision(TMAPPATCH tmappatch) {
        this.bPatchIsHit = false;
        try {
            int i = tmappatch.ObjCount;
            int i2 = 0;
            while (i2 < i) {
                this.tObj = tmappatch.ObjectList[i2];
                this.hitObj = this.tObj.objRef;
                if (this.hitObj != null && this != this.hitObj && (this.hitObj.collisionMask & this.collisionCheckMask) > 0 && this.id != this.hitObj.spawnerID && this.hitObj.id != this.spawnerID) {
                    switch (this.hitObj.collisionCheckType) {
                        case 1:
                        case 2:
                            if (!this.bSimpleCollCheck) {
                                if (CollisionFunctions.SphereSphereCollision(this.radius, this.position, this.scratch1, this.hitObj.radius, this.hitObj.position, this.hitObj.position, this.nVelocity, this.hitObj.nVelocity, this.cPosition, this.hitObj.cPosition)) {
                                    this.bPatchIsHit = true;
                                    MathMethods.VectorDifference(this.cPosition, this.hitObj.cPosition, this.cNormal);
                                    this.cNormal.Normalize();
                                    i2 = i + 1;
                                }
                            } else if (CollisionFunctions.SimpleSphereCollision(this.radius, this.position, this.hitObj.radius, this.hitObj.position)) {
                                this.bPatchIsHit = true;
                                MathMethods.VectorDifference(this.cPosition, this.hitObj.cPosition, this.cNormal);
                                this.cNormal.Normalize();
                                i2 = i + 1;
                            }
                            break;
                        case 3:
                            MathMethods.VectorSum(this.hitObj.position, this.tObj.BBoxMin, this.tObj.BBoxMin);
                            MathMethods.VectorSum(this.hitObj.position, this.tObj.BBoxMax, this.tObj.BBoxMax);
                            if (CollisionFunctions.SphereBoxCollision(this.radius, this.position, this.scratch1, this.tObj.BBoxMin, this.tObj.BBoxMax, this.cPosition, this.cNormal)) {
                                this.bPatchIsHit = true;
                                i2 = i + 1;
                            }
                            MathMethods.VectorDifference(this.tObj.BBoxMin, this.hitObj.position, this.tObj.BBoxMin);
                            MathMethods.VectorDifference(this.tObj.BBoxMax, this.hitObj.position, this.tObj.BBoxMax);
                            break;
                        case 4:
                            if (CollisionFunctions.SphereSphereCollision(this.radius, this.position, this.scratch1, this.hitObj.radius, this.hitObj.position, this.hitObj.position, this.nVelocity, this.hitObj.nVelocity, this.cPosition, this.hitObj.cPosition)) {
                                this.bPatchIsHit = true;
                                MathMethods.VectorDifference(this.cPosition, this.hitObj.cPosition, this.cNormal);
                                this.cNormal.y = 0.0f;
                                this.cNormal.Normalize();
                                this.cNormal.y = 0.0f;
                                i2 = i + 1;
                            } else {
                                nmeBoss nmeboss = (nmeBoss) this.hitObj;
                                nmeboss.updateChildBonePositions();
                                int i3 = 5;
                                do {
                                    if (nmeboss.bodyParts[i3] != null && nmeboss.bodyParts[i3].isAvailable()) {
                                        if (CollisionFunctions.SphereSphereCollision(this.radius, this.position, this.scratch1, nmeboss.bodyParts[i3].radius, nmeboss.bodyParts[i3].vtOldPosition, nmeboss.bodyParts[i3].position, this.nVelocity, nmeboss.bodyParts[i3].nVelocity, this.cPosition, nmeboss.bodyParts[i3].cPosition)) {
                                            this.bPatchIsHit = true;
                                            this.hitObj = nmeboss.bodyParts[i3];
                                            MathMethods.VectorDifference(this.cPosition, this.hitObj.cPosition, this.cNormal);
                                            this.cNormal.Normalize();
                                            i2 = i + 1;
                                        } else if (nmeboss.bodyParts[i3].tube && CollisionFunctions.SphereSphereCollision(this.radius, this.position, this.scratch1, nmeboss.bodyParts[i3].endBoneObj.radius, nmeboss.bodyParts[i3].endBoneObj.vtOldPosition, nmeboss.bodyParts[i3].endBoneObj.position, this.nVelocity, nmeboss.bodyParts[i3].endBoneObj.nVelocity, this.cPosition, nmeboss.bodyParts[i3].endBoneObj.cPosition)) {
                                            this.bPatchIsHit = true;
                                            MathMethods.VectorDifference(this.cPosition, nmeboss.bodyParts[i3].endBoneObj.cPosition, this.cNormal);
                                            this.cNormal.Normalize();
                                            i2 = i + 1;
                                            this.hitObj = nmeboss.bodyParts[i3].endBoneObj;
                                        }
                                    }
                                    i3--;
                                } while (i3 >= 0);
                            }
                            break;
                    }
                }
                i2++;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.tObj = null;
        return this.bPatchIsHit;
    }

    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        if (i != 1 && i != 3) {
            if (this.container != null) {
                if (tmappatch != null) {
                    tmappatch.frame.removeObject(this.container);
                } else {
                    tmapobject.ParentMap.gObjects.removeObject(this.container);
                }
            }
            if (i == 0) {
                if (this.theShadow != null) {
                    this.theShadow.releaseShadow();
                }
                this.theShadow = null;
                ReleaseActor();
                if (!this.bUseGroup || this.container == null) {
                    return;
                }
                this.container.detach();
                this.container.setUserData("");
                statics.parent.common.putGroup(this.container);
                this.container = null;
                return;
            }
            return;
        }
        if (this.bUseGroup && this.container == null) {
            this.container = statics.parent.common.getGroup();
            this.container.setName("objStackGroup");
            if (this.scaling != null) {
                this.container.setAbsoluteScale(this.scaling[0], this.scaling[1], this.scaling[2]);
            } else {
                this.container.setAbsoluteScale(1.0f, 1.0f, 1.0f);
            }
            this.container.setUserData(this);
            this.container.setConstantRotation(0.0f, 1.0f, 0.0f, 0.0f);
            this.container.setCollisionMask(this.collisionMask);
            if (this.hull != null) {
                this.container.setCollisionBox(this.hull.BBoxMin.x, this.hull.BBoxMax.x, this.hull.BBoxMin.y, this.hull.BBoxMax.y, this.hull.BBoxMin.z, this.hull.BBoxMax.z);
            }
            if (this.actor != null) {
                this.container.addObject(this.actor);
            } else if (this.theModel != null) {
                this.container.attach(this.theModel);
            }
        }
        if (this.container != null) {
            if (tmappatch != null) {
                tmappatch.frame.addObject(this.container);
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
            } else {
                tmapobject.ParentMap.gObjects.addObject(this.container);
                this.container.setPosition(this.position.x, this.position.y, this.position.z);
            }
            if (this.bUseGroup) {
                this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:106:0x0496  */
    /* JADX WARN: Removed duplicated region for block: B:110:0x04d3  */
    /* JADX WARN: Removed duplicated region for block: B:86:0x03a1  */
    /* JADX WARN: Removed duplicated region for block: B:90:0x03de  */
    /* JADX WARN: Removed duplicated region for block: B:94:0x0407  */
    /* JADX WARN: Removed duplicated region for block: B:98:0x0430  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void update() {
        /*
            Method dump skipped, instruction units count: 2086
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.object.update():void");
    }

    public void hitBSP() {
    }

    public void destruct() {
        if (this.inventoryFlags > 0) {
            statics.parent.Ship.inventoryFlags |= this.inventoryFlags;
        }
    }

    public WTObject initResources(float f, float f2, float f3) {
        WTActor wTActor = null;
        if (this.useItems) {
            if (this.actor != null) {
                this.actor.setUserData("");
                this.actor.stopMotion();
            }
            this.actor = null;
            if (this.hull.h_modelName.endsWith("wsad")) {
                this.b_loaded = false;
                this.b_isLoading = false;
                this.scaling = new float[3];
                this.scaling[0] = f;
                this.scaling[1] = f2;
                this.scaling[2] = f3;
                this.usesActor = true;
                wTActor = this.actor;
                this.actorPath = this.hull.h_modelName;
                statics.parent.common.loadActor(this.hull.h_modelName);
            } else {
                this.theModel = statics.parent.assets.getModel(this.hull.h_modelName);
                if (f == 0.0f) {
                    f = 1.0f;
                }
                if (f2 == 0.0f) {
                    f2 = 1.0f;
                }
                if (f3 == 0.0f) {
                    f3 = 1.0f;
                }
                this.scaling = new float[3];
                this.scaling[0] = f;
                this.scaling[1] = f2;
                this.scaling[2] = f3;
                for (int i = 0; i < this.hull.h_numParts; i++) {
                    this.theModel.setTexture(statics.parent.assets.getBitmap(this.hull.h_partTextures[i][0]), this.hull.h_partTextures[i][1]);
                }
                if (this.container != null) {
                    this.container.setAbsoluteScale(f, f2, f3);
                    this.container.setUserData(this);
                    this.container.setCollisionMask(this.collisionMask);
                    this.container.setConstantRotation(0.0f, 1.0f, 0.0f, 0.0f);
                    this.container.attach(this.theModel);
                }
                this.usesActor = false;
                wTActor = this.theModel;
            }
        }
        return wTActor;
    }

    public WTObject initResources(float f, float f2, float f3, String str, int i, String[][] strArr) {
        WTActor wTActor;
        if (this.actor != null) {
            this.actor.setUserData("");
            this.actor.stopMotion();
        }
        this.actor = null;
        if (str.endsWith("wsad")) {
            this.b_loaded = false;
            this.b_isLoading = false;
            this.scaling = new float[3];
            this.scaling[0] = f;
            this.scaling[1] = f2;
            this.scaling[2] = f3;
            this.usesActor = true;
            this.actorPath = str;
            wTActor = this.actor;
            statics.parent.common.loadActor(str);
        } else if (str.endsWith("wssc")) {
            if (this.container == null) {
                this.container = statics.parent.Wt.createGroup();
            }
            this.tBSPRef = statics.parent.Wt.createGroupFromFile(str, statics.READ_TYPE);
            this.container.setName(str);
            this.tBSPRef.setName(new StringBuffer().append(str).append(" _BSP").toString());
            this.container.addObject(this.tBSPRef);
            this.container.setUserData(this);
            this.container.setCollisionMask(1);
            this.tBSPRef.setCollisionMask(1);
            this.tBSPRef.setUserData(this);
            this.b_loaded = false;
            this.usesActor = false;
            this.container.setAbsoluteScale(f, f2, f3);
            wTActor = this.tBSPRef;
        } else {
            this.theModel = statics.parent.assets.getModel(str);
            for (int i2 = 0; i2 < i; i2++) {
                this.theModel.setTexture(statics.parent.assets.getBitmap(strArr[i2][0]), strArr[i2][1]);
            }
            if (this.container != null) {
                this.container.setAbsoluteScale(f, f2, f3);
                this.container.setUserData(this);
                this.container.setConstantRotation(0.0f, 1.0f, 0.0f, 0.0f);
                this.container.setCollisionMask(this.collisionMask);
                this.container.attach(this.theModel);
            }
            this.usesActor = false;
            wTActor = this.theModel;
        }
        return wTActor;
    }

    final void doShadow() {
        if (statics.parent.iDetailLevel > 1 || this.id == statics.parent.Ship.id) {
            if (this.theShadow == null) {
                this.theShadow = statics.parent.common.getShadow();
                this.theShadow.startShadow();
            }
            this.theShadow.doShadow(this.position);
        }
    }

    public void delete() {
        ReleaseActor();
        if (this.theShadow != null) {
            this.theShadow.releaseShadow();
        }
        this.theShadow = null;
        if (this.actor != null) {
            this.actor.setUserData("");
            this.actor.stopMotion();
            if (this.container != null) {
                this.container.removeObject(this.actor);
            }
        }
        if (this.container != null) {
            statics.CleanGroup(this.container);
            this.container.setUserData("");
            statics.RemoveGroupFromWorld(this.container);
        }
        if (this.primaryWeapon != null) {
            this.primaryWeapon.delete();
        }
        if (this.shield != null) {
            this.shield.delete();
        }
        if (this.hull != null) {
            this.hull.delete();
        }
        if (this.engine != null) {
            this.engine.delete();
        }
        this.p_next = null;
        this.p_prev = null;
        this.primaryWeapon = null;
        this.shield = null;
        this.engine = null;
        this.hull = null;
        this.hitObj = null;
        this.tObj = null;
        this.tData = null;
        this.tBSPRef = null;
        this.cInfo = null;
        this.isdead = true;
        this.container = null;
        this.actor = null;
        this.sPatch = null;
        this.theModel = null;
    }

    void ReleaseActor() {
        try {
            if (!this.usesActor || this.actor == null) {
                return;
            }
            if (this.container != null) {
                this.container.removeObject(this.actor);
            }
            this.actor.removeTexture();
            this.actor.stopMotion();
            statics.parent.common.putActor(this.actorPath, this.actor);
            this.b_loaded = false;
            this.actor = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hitFor(float f) {
        if (this.team == 3) {
            return;
        }
        try {
            if (!this.useItems) {
                this.hp -= f;
                if (this.hp < 0.0f) {
                    this.killme = true;
                    return;
                }
                return;
            }
            if (this.shield.s_shieldHp > f) {
                this.shield.s_shieldHp -= f;
            } else {
                this.hull.h_hp -= f - this.shield.s_shieldHp;
                this.shield.s_shieldHp = 0.0f;
            }
            if (this.hull.h_hp < 0.0f) {
                this.killme = true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hitLandscape() {
    }
}
