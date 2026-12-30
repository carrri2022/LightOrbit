package dark;

import java.util.Enumeration;
import java.util.Vector;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.VEC3D;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTObject;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeBoss.class */
public class nmeBoss extends nme {
    static final int numMotions = 10;
    static final int m_attack1 = 0;
    static final int m_attack2 = 1;
    static final int m_attack3 = 2;
    static final int m_defend = 3;
    static final int m_pain = 4;
    static final int m_idle = 5;
    static final int m_special = 6;
    static final int m_death = 7;
    static final int m_trans1 = 8;
    static final int m_trans2 = 9;
    int currentMotion;
    int currentIdleMotion;
    private static final int bss_idle = 0;
    private static final int bss_charge = 1;
    private static final int bss_shoot = 2;
    private static final int bss_birth = 3;
    private static final int bss_slap = 4;
    private static final int bss_attack = 5;
    private static final int bss_chase = 6;
    private static final int bact_charge = 0;
    private static final int bact_slapaway = 1;
    private static final int bact_headshoot = 2;
    private static final int bact_turtle = 3;
    private static final int bact_spawn = 4;
    private int currentAttack;
    private static final int p_head = 0;
    private static final int p_leftClaw = 1;
    private static final int p_rightClaw = 2;
    private static final int p_leftSpawnTube = 3;
    private static final int p_rightSpawnTube = 4;
    private static final int p_eggSac = 5;
    static final int numParts = 6;
    TBODYPART mainBody;
    TBODYPART[] bodyParts;
    private String headerString;
    private int iNumSpawnOptions;
    private static final float chargeRecovery = 1.8f;
    private static final float slapRecovery = 0.5f;
    private static final float headshootRecovery = 1.0f;
    private static final float spawnRecovery = 3.5f;
    private boolean initialized;
    private int iMinionCount;
    private int iMaxMinions;
    private Vector vMinions;
    private float fHeadShootDelay;
    private float fHeadShootDelayMax;
    private float tFloatP;
    private float desiredHeading;
    private float slapRange;
    XYZ_Vector tVec;
    private float targetDistSquared;
    private float timeToNextAttack;
    private boolean dyingAnimPlaying;
    private boolean actorsLoaded;
    final boolean bSpheresVis = false;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeBoss$TBODYPART.class */
    public class TBODYPART extends object {
        XYZ_Vector vtOldPosition;
        String parentBone_String;
        WTGroup parentBone_Group;
        WTGroup startBone;
        WTGroup endBone;
        boolean tube;
        int myCurrentMotion;
        private int myCurrentIdleMotion;
        private float myCurrentMotionLength;
        private float myCurrentMotionTimeRemaining;
        TBOSSCLAW endBoneObj;
        boolean shotOff;
        String[] motionNames;
        XYZ_Vector parentPos;
        private int maxHP;
        float fBarTime;
        float fBarOffset;
        fx_hpBar hpBar;
        private VEC3D screenCoords;
        final nmeBoss this$0;

        public void shootOff() {
            if (this.shotOff) {
                return;
            }
            try {
                this.shotOff = true;
                this.isdead = true;
                this.position.setTo(this.parentBone_Group.getAbsolutePosition());
                XYZ_Vector xYZ_Vector = new XYZ_Vector(this.actor.getAbsoluteOrientationVector());
                XYZ_Vector xYZ_Vector2 = new XYZ_Vector(this.actor.getAbsoluteOrientationUp());
                this.parentBone_Group.removeObject(this.actor);
                statics.CleanGroup(this.container);
                this.collisionMask = 0;
                this.container.setCollisionMask(0);
                if (this.tube) {
                    statics.CleanGroup(this.endBoneObj.container);
                    this.endBoneObj.collisionMask = 0;
                    this.endBoneObj.container.setCollisionMask(0);
                    statics.amap.gObjects.removeObject(this.endBoneObj.container);
                }
                statics.amap.gObjects.removeObject(this.container);
                this.container = statics.parent.Wt.createGroup();
                this.container.setCollisionMask(0);
                statics.amap.gObjects.addObject(this.container);
                this.container.addObject(this.actor);
                this.actor.setPosition(0.0f, 0.0f, 0.0f);
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                this.container.setAbsoluteOrientationVector(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z, xYZ_Vector2.x, xYZ_Vector2.y, xYZ_Vector2.z);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override // dark.object
        public void doHitStuff(object objectVar) {
            try {
                MathMethods.VectorDifference(objectVar.position, this.parentPos, this.this$0.tVec);
                this.this$0.tVec.Normalize();
                MathMethods.AddScaled(objectVar.velVector, this.this$0.tVec, 200.0f * statics.timingTick, objectVar.velVector);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        TBODYPART(nmeBoss nmeboss, XYZ_Vector xYZ_Vector, String str, String str2, int i) {
            this.this$0 = nmeboss;
            nmeboss.getClass();
            this.screenCoords = new VEC3D();
            this.parentPos = xYZ_Vector;
            this.vtOldPosition = new XYZ_Vector();
            this.solid = false;
            this.shotOff = false;
            this.mobile = false;
            this.maxHP = i;
            this.hp = i;
            this.name = str;
            this.updateable = false;
            this.velVector = new XYZ_Vector();
            this.collisionMask = 1024;
            if (str != null) {
                try {
                    this.actor = statics.parent.Wt.createActor(str, statics.READ_TYPE);
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
            }
            this.motionNames = new String[10];
            if (statics.darkScript.getScriptChildCount(str2) > 0) {
                this.motionNames[0] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/attack1").toString());
                this.motionNames[1] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/attack2").toString());
                this.motionNames[2] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/attack3").toString());
                this.motionNames[7] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/death").toString());
                this.motionNames[3] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/defense").toString());
                this.motionNames[5] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/idle").toString());
                this.motionNames[4] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/pain").toString());
                this.motionNames[6] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/special").toString());
                this.motionNames[8] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/trans1").toString());
                this.motionNames[9] = statics.darkScript.getScriptSetting(new StringBuffer().append(str2).append("/trans2").toString());
            }
        }

        @Override // dark.object
        public void update() {
            try {
                if (this.shotOff) {
                    if (statics.amap.GetHeight(this.position.x, this.position.z) < (this.position.y - 8.0f) + (this.velVector.y * statics.timingTick)) {
                        this.velVector.y += statics.gravityAccel.y * statics.timingTick;
                        this.position.y += this.velVector.y * statics.timingTick;
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    } else {
                        this.velVector.y = 0.0f;
                    }
                    if (7 != this.myCurrentMotion) {
                        this.myCurrentMotion = 7;
                        this.myCurrentMotionLength = this.actor.getMotionLength(this.motionNames[7]);
                        this.myCurrentMotionTimeRemaining = this.myCurrentMotionLength;
                        this.actor.blendMotion(this.motionNames[7], nmeBoss.headshootRecovery, 0.0f, Math.min(nmeBoss.slapRecovery, this.myCurrentMotionLength - 0.05f), 0.0f, nmeBoss.headshootRecovery, 0);
                        return;
                    }
                    return;
                }
                showHpBar();
                if (this.myCurrentMotionTimeRemaining > 0.0f) {
                    this.myCurrentMotionTimeRemaining -= statics.timingTick;
                    if (this.myCurrentMotionTimeRemaining < this.myCurrentMotionLength * 0.05f) {
                        this.myCurrentMotion = -1;
                        this.myCurrentMotionTimeRemaining = -1.0f;
                        this.myCurrentIdleMotion = -1;
                    }
                }
                if (this.this$0.currentMotion >= 0 && this.this$0.currentMotion != this.myCurrentMotion && this.this$0.currentMotion < 10) {
                    this.myCurrentMotion = this.this$0.currentMotion;
                    this.myCurrentMotionLength = this.actor.getMotionLength(this.motionNames[this.myCurrentMotion]);
                    this.myCurrentMotionTimeRemaining = this.myCurrentMotionLength;
                    this.actor.blendMotion(this.motionNames[this.myCurrentMotion], nmeBoss.headshootRecovery, 0.0f, Math.min(nmeBoss.slapRecovery, this.myCurrentMotionLength - 0.05f), 0.0f, nmeBoss.headshootRecovery, 0);
                    return;
                }
                if (this.this$0.currentIdleMotion < 0 || this.this$0.currentIdleMotion == this.myCurrentIdleMotion || this.this$0.currentIdleMotion >= 10) {
                    return;
                }
                this.myCurrentIdleMotion = this.this$0.currentIdleMotion;
                this.actor.blendMotion(this.motionNames[this.myCurrentIdleMotion], nmeBoss.headshootRecovery, 0.0f, nmeBoss.slapRecovery, 0.0f, nmeBoss.headshootRecovery, 1);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        boolean isLoaded() {
            try {
                return this.actor.isLoadedWithChildren();
            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }

        public void updateBonePositions() {
            try {
                if (this.shotOff || this.startBone == null) {
                    return;
                }
                this.vtOldPosition.setTo(this.position);
                this.position.setTo(this.startBone.getAbsolutePosition());
                MathMethods.VectorDifference(this.position, this.vtOldPosition, this.velVector);
                MathMethods.ScaleVector(this.velVector, this.velVector.Length() / statics.timingTick, this.velVector);
                if (this.container != null) {
                    this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                }
                if (this.tube) {
                    this.endBoneObj.vtOldPosition.setTo(this.endBoneObj.position);
                    this.endBoneObj.position.setTo(this.endBone.getAbsolutePosition());
                    MathMethods.VectorDifference(this.endBoneObj.position, this.endBoneObj.vtOldPosition, this.endBoneObj.velVector);
                    MathMethods.ScaleVector(this.endBoneObj.velVector, this.endBoneObj.velVector.Length() / statics.timingTick, this.endBoneObj.velVector);
                    if (this.endBoneObj.container != null) {
                        this.endBoneObj.container.setAbsolutePosition(this.endBoneObj.position.x, this.endBoneObj.position.y, this.endBoneObj.position.z);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        void showHpBar() {
            if (this.fBarTime > 0.0f && !this.killme && !this.isdead) {
                this.fBarTime -= statics.timingTick;
                statics.parent.Camera.worldToScreen(this.position, this.screenCoords);
                if (this.screenCoords.x > 0.0f && this.screenCoords.x < statics.screenX && this.screenCoords.y > 0.0f && this.screenCoords.y < statics.screenY) {
                    if (this.hpBar == null) {
                        this.hpBar = statics.parent.common.getHpBar();
                    }
                    this.hpBar.setPosition(this.screenCoords.x, this.screenCoords.y - this.fBarOffset, true, true);
                    this.hpBar.setPercent(this.hp / this.maxHP);
                    return;
                }
            }
            if (this.hpBar != null) {
                this.hpBar.release();
                this.hpBar = null;
            }
        }

        @Override // dark.object
        public void delete() {
            this.this$0.ReleasseHPBars();
            if (this.endBone != null) {
                this.endBoneObj.delete();
            }
            this.endBoneObj = null;
            statics.CleanGroup(this.startBone);
            statics.CleanGroup(this.endBone);
            statics.CleanGroup(this.parentBone_Group);
            this.endBone = null;
            this.startBone = null;
            this.parentBone_Group = null;
            super.delete();
        }

        void init(WTGroup wTGroup, float f) {
            try {
                if (isLoaded()) {
                    this.radius = f;
                    this.parentBone_Group = wTGroup;
                    this.startBone = wTGroup;
                    if (this.parentBone_Group != null) {
                        this.parentBone_Group.addObject(this.actor);
                        this.actor.setPosition(0.0f, 0.0f, 0.0f);
                    }
                    this.myCurrentMotion = -1;
                    this.myCurrentIdleMotion = -1;
                    this.myCurrentMotionTimeRemaining = -1.0f;
                    this.myCurrentMotionLength = 0.0f;
                    this.actor.setCollisionMask(0);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        void init(String str, WTActor wTActor, String str2, String str3, float f, float f2, WTGroup wTGroup) {
            try {
                if (isLoaded()) {
                    this.radius = f;
                    this.parentBone_String = str;
                    this.parentBone_Group = wTActor.getObjectByName(this.parentBone_String);
                    this.actor.setCollisionMask(0);
                    this.startBone = this.actor.getObjectByName(str2);
                    if (this.startBone != null) {
                        WTModel wTModelCreateSphere = statics.parent.Wt.createSphere(this.radius, 20);
                        wTModelCreateSphere.setOpacity(150);
                        wTModelCreateSphere.setColor(255, 0, 0);
                        wTModelCreateSphere.setMaterial(255, 0, 0, 0.0f, 0, 0, 0);
                        this.container = statics.parent.Wt.createGroup();
                        this.container.attach(wTModelCreateSphere);
                        statics.amap.gObjects.addObject(this.container);
                        this.container.setCollisionMask(1024);
                        this.container.setUserData(this);
                        this.container.makeCollisionBox(3);
                        this.position.setTo(this.startBone.getAbsolutePosition());
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                        this.container.setVisible(this.this$0.bSpheresVis);
                    }
                    if (str3 != null) {
                        this.endBone = this.actor.getObjectByName(str3);
                        this.tube = true;
                        if (this.endBone != null) {
                            WTModel wTModelCreateSphere2 = statics.parent.Wt.createSphere(f2, 20);
                            wTModelCreateSphere2.setOpacity(150);
                            wTModelCreateSphere2.setColor(0, 0, 255);
                            wTModelCreateSphere2.setMaterial(0, 0, 255, 0.0f, 0, 0, 0);
                            this.endBoneObj = new TBOSSCLAW(this.this$0, this);
                            this.endBoneObj.position.setTo(this.endBone.getAbsolutePosition());
                            this.endBoneObj.container = statics.parent.Wt.createGroup();
                            this.endBoneObj.container.attach(wTModelCreateSphere2);
                            statics.amap.gObjects.addObject(this.endBoneObj.container);
                            this.endBoneObj.container.setCollisionMask(1024);
                            this.endBoneObj.name = "endbone";
                            this.endBoneObj.radius = f2;
                            this.endBoneObj.container.setUserData(this.endBoneObj);
                            this.endBoneObj.container.makeCollisionBox(3);
                            this.endBoneObj.container.setAbsolutePosition(this.endBoneObj.position.x, this.endBoneObj.position.y, this.endBoneObj.position.z);
                            this.endBoneObj.container.setVisible(this.this$0.bSpheresVis);
                        }
                    } else {
                        this.tube = false;
                    }
                    if (this.parentBone_Group != null) {
                        this.parentBone_Group.addObject(this.actor);
                        this.actor.setPosition(0.0f, 0.0f, 0.0f);
                    }
                    this.myCurrentMotion = -1;
                    this.myCurrentIdleMotion = -1;
                    this.myCurrentMotionTimeRemaining = -1.0f;
                    this.myCurrentMotionLength = 0.0f;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override // dark.object
        public void hitFor(float f) {
            float f2 = f / statics.parent.fNMEHitpointMultiplier;
            if (f2 < 0.05f) {
                return;
            }
            super.hitFor(f2);
            if (this.hp > 0.0f) {
                this.fBarTime = 2.0f;
            }
        }

        public boolean isAvailable() {
            return (this.killme || this.isdead || this.shotOff) ? false : true;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeBoss$TBOSSCLAW.class */
    public class TBOSSCLAW extends object {
        XYZ_Vector vtOldPosition;
        private TBODYPART bpParent;
        private long lastWhack;
        final nmeBoss this$0;

        @Override // dark.object
        public void doHitStuff(object objectVar) {
            try {
                MathMethods.VectorDifference(objectVar.position, this.bpParent.parentPos, this.this$0.tVec);
                this.this$0.tVec.Normalize();
                MathMethods.AddScaled(objectVar.velVector, this.this$0.tVec, 270.0f * statics.timingTick, objectVar.velVector);
                if (statics.parent.Ship.id != objectVar.id || statics.currentTime - this.lastWhack <= 1000) {
                    return;
                }
                objectVar.hitFor(100.0f);
                this.lastWhack = statics.currentTime;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        TBOSSCLAW(nmeBoss nmeboss, TBODYPART tbodypart) {
            this.this$0 = nmeboss;
            nmeboss.getClass();
            this.collisionMask = 1024;
            this.bpParent = tbodypart;
            this.solid = false;
            this.mobile = false;
            this.vtOldPosition = new XYZ_Vector();
        }

        @Override // dark.object
        public void delete() {
            this.bpParent = null;
            super.delete();
        }

        @Override // dark.object
        public void hitFor(float f) {
        }
    }

    private void doDeathSequence() {
        this.currentMotion = -1;
        ReleasseHPBars();
        if (!this.dyingAnimPlaying) {
            try {
                if (this.inventoryFlags > 0) {
                    statics.parent.Ship.inventoryFlags |= this.inventoryFlags;
                }
                DropStuff();
                this.dyingAnimPlaying = true;
                this.currentMotion = 7;
                this.collisionMask = 0;
                if (this.container != null) {
                    this.container.setCollisionMask(this.collisionMask);
                }
                if (this.primaryWeapon != null) {
                    this.primaryWeapon.fire(this, null);
                }
                if (this.soundFiles != null && this.soundFiles[4] != null && this.position != null && statics.parent.common != null) {
                    statics.parent.sounds.playSound(this.soundFiles[4], this.position);
                }
            } catch (Exception e) {
                System.out.println("Boss Death Init Error");
                e.printStackTrace();
            }
        }
        this.currentIdleMotion = -1;
        if (statics.amap.GetHeight(this.position.x, this.position.z) < this.position.y - (10.0f * statics.timingTick)) {
            this.position.y -= 10.0f * statics.timingTick;
            if (this.container != null) {
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
            }
        }
        this.mainBody.update();
        int i = 5;
        do {
            if (this.bodyParts[i] != null) {
                this.bodyParts[i].update();
            }
            i--;
        } while (i >= 0);
    }

    void ReleasseHPBars() {
        try {
            this.fBarTime = -1.0f;
            if (this.hpBar != null) {
                this.hpBar.release();
                this.hpBar = null;
            }
            if (this.mainBody != null) {
                this.mainBody.fBarTime = -1.0f;
                if (this.mainBody.hpBar != null) {
                    this.mainBody.hpBar.release();
                    this.mainBody.hpBar = null;
                }
            }
            if (this.bodyParts != null) {
                int i = 5;
                do {
                    if (this.bodyParts[i] != null) {
                        this.bodyParts[i].fBarTime = -1.0f;
                        if (this.bodyParts[i].hpBar != null) {
                            this.bodyParts[i].hpBar.release();
                            this.bodyParts[i].hpBar = null;
                        }
                    }
                    i--;
                } while (i >= 0);
            }
        } catch (Exception e) {
            System.out.println("Boss HPBar Release Error");
            e.printStackTrace();
        }
    }

    public nmeBoss(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.bSpheresVis = false;
        this.bUseGroup = false;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("nmeboss objGroup");
        this.fHeadShootDelayMax = 0.45f;
        this.iNumSpawnOptions = -1;
        this.initialized = false;
        this.iMinionCount = 0;
        this.iMaxMinions = 4;
        this.vMinions = new Vector();
        this.tVec = new XYZ_Vector();
        this.currentMotion = -1;
        this.timeToNextAttack = 10.0f;
        this.dyingAnimPlaying = false;
        this.collisionMask = 1024;
        this.childCollisionCheckMask = statics.parent.Ship.collisionMask;
        this.currentAttack = -1;
        this.aiState = -1;
        this.primaryWeapon = (I_Weapon) statics.newItem(719);
    }

    void ai() {
        this.targetObject = statics.parent.Ship;
        this.targetDistSquared = MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetObject.position);
        this.aiCycleDone = false;
        if (this.targetObject.isdead || this.targetObject.killme) {
            this.aiState = 0;
            this.targetDistSquared = 160000.0f;
        }
        while (!this.aiCycleDone) {
            this.aiCycleDone = true;
            if (this.aiState < 0) {
                this.aiState = 0;
            }
            switch (this.aiState) {
                case 0:
                    this.timeToNextAttack = -1.0f;
                    if (this.targetDistSquared >= this.detectionRange * this.detectionRange) {
                        this.targetAction = -1;
                        this.aiCycleDone = true;
                    } else {
                        this.aiCycleDone = false;
                        this.aiState = 5;
                        if (this.initializedMotionsAndSounds && statics.parent.sounds.soundEnabled) {
                            try {
                                statics.parent.sounds.playSound(this.soundFiles[1], this.position).setFrequency(this.playbackFrequency);
                            } catch (Exception unused) {
                            }
                        }
                    }
                    break;
                case 1:
                    this.targetAction = 0;
                    this.aiCycleDone = true;
                    this.aiState = 5;
                    break;
                case 2:
                    this.targetAction = 2;
                    this.aiCycleDone = true;
                    this.aiState = 5;
                    break;
                case 3:
                    if (this.iMinionCount < this.iMaxMinions) {
                        this.targetAction = 4;
                        this.aiCycleDone = true;
                        this.aiState = 5;
                    } else {
                        this.aiCycleDone = false;
                        this.aiState = 5;
                    }
                    break;
                case 4:
                    this.targetAction = 1;
                    this.aiCycleDone = true;
                    this.aiState = 5;
                    break;
                case 5:
                    this.timeToNextAttack -= statics.timingTick;
                    if (this.timeToNextAttack > 0.0f) {
                        this.aiCycleDone = true;
                    } else if (this.targetDistSquared <= this.chaseRange * this.chaseRange) {
                        this.aiState = 1;
                        this.aiCycleDone = false;
                        if (this.targetDistSquared < this.firingRange * this.firingRange) {
                            this.aiState = 2;
                        }
                        if (this.targetDistSquared < this.slapRange * this.slapRange) {
                            if (this.initializedMotionsAndSounds && statics.parent.sounds.soundEnabled) {
                                try {
                                    statics.parent.sounds.playSound(this.soundFiles[2], this.position).setFrequency(this.playbackFrequency);
                                    break;
                                } catch (Exception unused2) {
                                }
                            }
                            this.aiState = 4;
                        } else if (Math.random() < 0.2d && this.actorsLoaded) {
                            this.aiState = 3;
                        }
                    } else {
                        this.aiState = 0;
                        this.aiCycleDone = false;
                    }
                    break;
                default:
                    this.aiState = -1;
                    this.aiCycleDone = false;
                    break;
            }
        }
        doPathAction();
        this.targetObject = null;
    }

    public void updateChildBonePositions() {
        try {
            if (statics.bBossChildBonesUpdated) {
                return;
            }
            statics.bBossChildBonesUpdated = true;
            int i = 0;
            do {
                this.bodyParts[i].updateBonePositions();
                i++;
            } while (i < 6);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void doPathAction() {
        boolean z = true;
        boolean z2 = false;
        if (this.targetAction != 2 && this.primaryWeapon != null) {
            this.primaryWeapon.fire(this, null);
        }
        switch (this.targetAction) {
            case 0:
                this.currentIdleMotion = 5;
                this.currentMotion = -1;
                if (this.timeToNextAttack <= 0.0f) {
                    this.timeToNextAttack = chargeRecovery;
                    this.currentMotion = 0;
                }
                z2 = true;
                break;
            case 1:
                this.currentIdleMotion = 5;
                this.currentMotion = -1;
                if (this.timeToNextAttack <= 0.0f) {
                    this.timeToNextAttack = slapRecovery;
                    this.currentMotion = 1;
                }
                z = false;
                break;
            case 2:
                this.currentIdleMotion = 5;
                this.currentMotion = -1;
                if (this.fHeadShootDelay > 0.0f) {
                    this.fHeadShootDelay -= statics.timingTick;
                    this.primaryWeapon.fire(this, null);
                } else if (this.primaryWeapon != null) {
                    this.targetObject = statics.parent.Ship;
                    if (Math.abs(turnTo(this.heading, headingTo(this.targetObject.position))) < 15.0f) {
                        this.scratch1.setTo(this.position);
                        this.position.setTo(this.bodyParts[0].position);
                        this.primaryWeapon.fire(this, this.targetObject);
                        this.position.setTo(this.scratch1);
                    } else {
                        this.primaryWeapon.fire(this, null);
                        this.fHeadShootDelay = this.fHeadShootDelayMax;
                    }
                }
                if (this.timeToNextAttack <= 0.0f) {
                    this.timeToNextAttack = headshootRecovery;
                    this.currentMotion = 2;
                    this.fHeadShootDelay = this.fHeadShootDelayMax;
                }
                break;
            case 3:
                this.currentIdleMotion = 3;
                this.currentMotion = -1;
                this.setVel = 0.0f;
                z = false;
                break;
            case 4:
                this.currentIdleMotion = 3;
                this.currentMotion = -1;
                if (this.timeToNextAttack <= 0.0f) {
                    this.timeToNextAttack = spawnRecovery;
                    this.currentMotion = 6;
                    try {
                        if (this.iMinionCount < this.iMaxMinions && this.bodyParts[5].isAvailable() && (this.bodyParts[3].isAvailable() || this.bodyParts[4].isAvailable())) {
                            TMAPOBJECT tmapobject = statics.parent.Ground.getmapobj();
                            tmapobject.init(statics.amap);
                            this.scratch1.setTo(this.position);
                            boolean z3 = true;
                            if (this.bodyParts[3].isAvailable()) {
                                this.scratch1.setTo(this.bodyParts[3].position);
                            }
                            if (Math.random() < 0.5d && this.bodyParts[4].isAvailable()) {
                                this.scratch1.setTo(this.bodyParts[4].position);
                                z3 = false;
                            }
                            this.scratch1.y = statics.playHeight;
                            TMAPPATCH tmappatch = statics.amap.patchList[statics.amap.GetPatchId(this.scratch1)];
                            MathMethods.VectorDifference(this.scratch1, tmappatch.Position, tmapobject.Position);
                            tmapobject.Rotation.y = this.heading + (z3 ? -90 : 90);
                            tmapobject.name = new StringBuffer().append("BossSpawn").append((float) Math.random()).toString();
                            tmapobject.BBoxMin.setTo(-1.0f, -1.0f, -1.0f);
                            tmapobject.BBoxMax.setTo(headshootRecovery, headshootRecovery, headshootRecovery);
                            statics.parent.CreateObject2(tmapobject, statics.mapScript, "/Objects/IBonker3", true, tmappatch.Position);
                            try {
                                if (tmapobject.objRef != null) {
                                    object objectVar = tmapobject.objRef;
                                    objectVar.setVel = 20.0f;
                                    objectVar.heading = tmapobject.Rotation.y;
                                    objectVar.velVector.setTo(trig.sin(objectVar.heading), 0.0f, trig.cos(objectVar.heading));
                                    MathMethods.ScaleVector(objectVar.velVector, 20.0f, objectVar.velVector);
                                    objectVar.solid = false;
                                    objectVar.isHit = true;
                                    objectVar.fSolidTimeout = headshootRecovery;
                                    statics.parent.vSolidCheckList.addElement(objectVar);
                                    addMinion(objectVar);
                                }
                                tmappatch.AddObject(tmapobject);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            tmapobject.Id = -1;
                        }
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                }
                z = false;
                this.setVel = 0.0f;
                break;
            default:
                this.currentIdleMotion = 5;
                this.currentMotion = -1;
                this.setVel = 0.0f;
                z = false;
                break;
        }
        if (z) {
            this.desiredHeading = headingTo(this.targetObject.position);
            if (this.desiredHeading >= 360.0f) {
                this.desiredHeading -= 360.0f;
            }
            if (this.desiredHeading < 0.0f) {
                this.desiredHeading += 360.0f;
            }
            this.tFloat = turnTo(this.heading, this.desiredHeading);
            if (this.tFloat < -15.0f || this.tFloat > 15.0f) {
                accelerate(1);
            }
            this.tFloatP = this.tFloat;
            this.tFloat = this.hull.h_massAdjustment * this.engine.e_turnVel * statics.timingTick;
            if (this.tFloat < Math.abs(this.tFloatP)) {
                this.heading += this.tFloat * (this.tFloatP / Math.abs(this.tFloatP));
            } else {
                this.heading += this.tFloatP;
            }
        }
        if (z2) {
            accelerate(1, this.engine.e_minVel, this.engine.e_maxVel * 2.0f);
            return;
        }
        this.tFloatP = this.engine.e_acceleration * statics.timingTick * slapRecovery;
        if (this.setVel > this.tFloatP) {
            this.setVel -= this.tFloatP;
        } else if (this.setVel < 0.0f - this.tFloatP) {
            this.setVel += this.tFloatP;
        } else {
            this.setVel = 0.0f;
        }
    }

    @Override // dark.nme, dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        if (i == 1 || i == 3) {
            if (this.container != null) {
                if (tmappatch != null) {
                    tmappatch.frame.addObject(this.container);
                    this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    return;
                } else {
                    tmapobject.ParentMap.gObjects.addObject(this.container);
                    this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    return;
                }
            }
            return;
        }
        if (this.primaryWeapon != null) {
            this.primaryWeapon.fire(this, null);
        }
        if (this.container != null) {
            if (tmappatch != null) {
                tmappatch.frame.removeObject(this.container);
            } else {
                tmapobject.ParentMap.gObjects.removeObject(this.container);
            }
        }
        if (this.theShadow != null) {
            this.theShadow.releaseShadow();
        }
        this.theShadow = null;
        ReleasseHPBars();
    }

    @Override // dark.nme, dark.object
    public void update() {
        try {
            checkMinions();
            updateChildBonePositions();
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (!this.initialized) {
            this.initialized = true;
            this.engine.e_minVel = -20.0f;
            this.engine.e_maxVel = 25.0f;
            this.engine.e_acceleration = 500.0f;
            this.engine.e_strafeVel = 20.0f;
            this.engine.e_turnVel = 60.0f;
            this.iMaxMinions = 4;
            I_Shield i_Shield = this.shield;
            this.shield.s_shieldHp = 200.0f;
            i_Shield.s_maxShieldHp = 200.0f;
            I_Engine i_Engine = this.engine;
            this.engine.e_mana = 10000.0f;
            i_Engine.e_maxMana = 10000.0f;
            this.collisionCheckMask = 1670;
            this.collisionMask = 1024;
            this.container.setCollisionMask(this.collisionMask);
            this.firingRange = 70.0f;
            this.detectionRange = 180.0f;
            this.chaseRange = 190.0f;
            this.slapRange = 30.0f;
            this.collisionCheckType = 4;
            this.iNumSpawnOptions = statics.darkScript.getScriptChildCount(new StringBuffer().append(this.headerString).append("bugspawn").toString());
            statics.amap.gObjects.addObject(this.container);
            this.radius = 15.0f;
            this.timeToNextAttack = 10.0f;
            WTModel wTModelCreateSphere = statics.parent.Wt.createSphere(this.radius, 20);
            wTModelCreateSphere.setOpacity(150);
            wTModelCreateSphere.setColor(0, 255, 0);
            wTModelCreateSphere.setMaterial(0, 255, 0, 0.0f, 0, 0, 0);
            WTGroup wTGroupCreateGroup = statics.parent.Wt.createGroup();
            wTGroupCreateGroup.attach(wTModelCreateSphere);
            this.container.addObject(wTGroupCreateGroup);
            wTGroupCreateGroup.setCollisionMask(this.collisionMask);
            wTGroupCreateGroup.setUserData(this);
            wTGroupCreateGroup.setVisible(false);
            return;
        }
        if (this.killme || this.isdead) {
            this.killme = false;
            this.isdead = true;
            doDeathSequence();
            return;
        }
        ai();
        if (this.actorsLoaded) {
            this.mainBody.update();
            if (this.mainBody.killme || this.bodyParts[0].killme || this.bodyParts[0].isdead) {
                this.killme = true;
            }
            int i = 5;
            do {
                if (this.bodyParts[i] != null) {
                    this.bodyParts[i].update();
                    if (this.bodyParts[i].killme) {
                        try {
                            this.bodyParts[i].shootOff();
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                    }
                }
                i--;
            } while (i >= 0);
        } else if (areActorsLoaded()) {
            try {
                this.actorsLoaded = true;
                this.mainBody.init(this.container, this.radius);
                this.mainBody.actor.setPosition(0.0f, 5.0f, 0.0f);
                float fFloatValue = 5.0f;
                int i2 = 5;
                do {
                    float fFloatValue2 = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("SubParts/").append(i2).append("/startRadius").toString())).floatValue();
                    try {
                        fFloatValue = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("SubParts/").append(i2).append("/endRadius").toString())).floatValue();
                    } catch (Exception unused) {
                    }
                    this.bodyParts[i2].init(statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("SubParts/").append(i2).append("/parentBone").toString()), this.mainBody.actor, statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("SubParts/").append(i2).append("/startCollBone").toString()), statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("SubParts/").append(i2).append("/endCollBone").toString()), fFloatValue2, fFloatValue, this.container);
                    i2--;
                } while (i2 >= 0);
                this.currentIdleMotion = 5;
                this.currentMotion = -1;
                this.container.makeCollisionBox(1);
            } catch (Exception e3) {
                e3.printStackTrace();
            }
        }
        super.update();
        if (this.killme || this.isdead) {
            this.killme = false;
            this.isdead = true;
        }
    }

    private void checkMinions() {
        try {
            Enumeration enumerationElements = this.vMinions.elements();
            while (enumerationElements.hasMoreElements()) {
                object objectVar = (object) enumerationElements.nextElement();
                if (objectVar.isdead || objectVar.killme) {
                    this.vMinions.removeElement(objectVar);
                    this.iMinionCount--;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addMinion(object objectVar) {
        this.vMinions.addElement(objectVar);
        this.iMinionCount++;
    }

    @Override // dark.object
    public WTObject initResources(float f, float f2, float f3) {
        try {
            this.actorsLoaded = false;
            this.headerString = "/Bosses/IceBug/";
            I_Hull i_Hull = this.hull;
            I_Hull i_Hull2 = this.hull;
            int i = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("hp").toString()));
            float f4 = i;
            this.hp = f4;
            i_Hull2.h_hp = f4;
            i_Hull.h_maxHp = f4;
            this.mainBody = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(this.headerString).append("model").toString()), new StringBuffer().append(this.headerString).append("motions").toString(), i);
            this.bodyParts = new TBODYPART[6];
            String string = new StringBuffer().append(this.headerString).append("SubParts/").append(0).toString();
            this.bodyParts[0] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/model").toString()), new StringBuffer().append(string).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/hp").toString())));
            String string2 = new StringBuffer().append(this.headerString).append("SubParts/").append(1).toString();
            this.bodyParts[1] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/model").toString()), new StringBuffer().append(string2).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/hp").toString())));
            String string3 = new StringBuffer().append(this.headerString).append("SubParts/").append(2).toString();
            this.bodyParts[2] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string3).append("/model").toString()), new StringBuffer().append(string3).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string3).append("/hp").toString())));
            String string4 = new StringBuffer().append(this.headerString).append("SubParts/").append(3).toString();
            this.bodyParts[3] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string4).append("/model").toString()), new StringBuffer().append(string4).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string4).append("/hp").toString())));
            String string5 = new StringBuffer().append(this.headerString).append("SubParts/").append(4).toString();
            this.bodyParts[4] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string5).append("/model").toString()), new StringBuffer().append(string5).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string5).append("/hp").toString())));
            String string6 = new StringBuffer().append(this.headerString).append("SubParts/").append(5).toString();
            this.bodyParts[5] = new TBODYPART(this, this.position, statics.darkScript.getScriptSetting(new StringBuffer().append(string6).append("/model").toString()), new StringBuffer().append(string6).append("/motions").toString(), Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string6).append("/hp").toString())));
        } catch (Exception e) {
            statics.alert("Boss Loading Error");
            e.printStackTrace();
        }
        return this.actor;
    }

    @Override // dark.nme, dark.object
    public void delete() {
        ReleasseHPBars();
        this.mainBody.delete();
        this.mainBody = null;
        int i = 0;
        do {
            this.bodyParts[i].delete();
            this.bodyParts[i] = null;
            i++;
        } while (i < 6);
        this.vMinions.removeAllElements();
        this.vMinions = null;
        super.delete();
    }

    /* JADX WARN: Can't wrap try/catch for region: R(4:13|(3:24|15|26)(1:25)|20|7) */
    /* JADX WARN: Code restructure failed: missing block: B:11:0x001c, code lost:
    
        r5 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:12:0x001d, code lost:
    
        r5.printStackTrace();
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private boolean areActorsLoaded() {
        /*
            r3 = this;
            r0 = r3
            dark.nmeBoss$TBODYPART r0 = r0.mainBody     // Catch: java.lang.Exception -> L2b
            boolean r0 = r0.isLoaded()     // Catch: java.lang.Exception -> L2b
            if (r0 != 0) goto Lc
            r0 = 0
            return r0
        Lc:
            r0 = 5
            r4 = r0
        Le:
            r0 = r3
            dark.nmeBoss$TBODYPART[] r0 = r0.bodyParts     // Catch: java.lang.Exception -> L1c java.lang.Exception -> L2b
            r1 = r4
            r0 = r0[r1]     // Catch: java.lang.Exception -> L1c java.lang.Exception -> L2b
            boolean r0 = r0.isLoaded()     // Catch: java.lang.Exception -> L1c java.lang.Exception -> L2b
            if (r0 != 0) goto L21
            r0 = 0
            return r0
        L1c:
            r5 = move-exception
            r0 = r5
            r0.printStackTrace()     // Catch: java.lang.Exception -> L2b
        L21:
            int r4 = r4 + (-1)
            r0 = r4
            if (r0 >= 0) goto Le
            goto L30
        L2b:
            r4 = move-exception
            r0 = r4
            r0.printStackTrace()
        L30:
            r0 = 1
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.nmeBoss.areActorsLoaded():boolean");
    }
}
