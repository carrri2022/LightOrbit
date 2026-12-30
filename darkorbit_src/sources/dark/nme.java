package dark;

import pStats.cEquipPlacementStats;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.VEC3D;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nme.class */
public class nme extends object {
    float fDeathDamageRadius;
    int iDeathDamageAmount;
    boolean countedAsDead;
    boolean dying;
    boolean instaDeath;
    boolean initDeath;
    boolean corpse;
    int aiState;
    static final int ais_roam = 0;
    static final int ais_kill = 1;
    static final int ais_pain = 2;
    static final int ais_alert = 3;
    static final int ais_evade = 4;
    static final int ais_assist = 5;
    boolean aiCycleDone;
    object targetObject;
    XYZ_Vector targetLoc;
    XYZ_Vector strafeVec;
    int loopCount;
    int targetAction;
    float targetDir;
    float lowerHpThreshold;
    static final int act_destroy = 0;
    static final int act_kamikaze = 1;
    static final int act_collect = 2;
    static final int act_goDir = 3;
    static final int act_goLoc = 4;
    static final int act_none = 5;
    float detectionRange;
    float chaseRange;
    float firingRange;
    float aiTimer;
    float timeToChatter;
    static final int numSounds = 5;
    static final int s_chatter = 0;
    static final int s_activate = 1;
    static final int s_attack = 2;
    static final int s_pain = 3;
    static final int s_die = 4;
    static final int numMotions = 10;
    static final int m_idle = 0;
    static final int m_moving = 1;
    static final int m_attack = 2;
    static final int m_pain = 3;
    static final int m_death = 4;
    static final int m_awaken = 5;
    static final int m_hide = 6;
    String[] motionNames;
    boolean initializedMotionsAndSounds;
    String[] soundFiles;
    private int iNumDropOptions;
    private long lLastPainSound;
    private static long lLastNMEChatter;
    private float oldHeading;
    private VEC3D screenCoords;
    fx_hpBar hpBar;
    float fBarTime;
    private float fBarOffset;
    private int iMotionSoundInitState;
    int playbackFrequency;

    protected void DropStuff() {
        for (int i = 0; i < this.iNumDropOptions; i++) {
            this.tFloat = Float.valueOf(statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Drops").toString(), i)).floatValue();
            if (Math.random() < this.tFloat) {
                String string = new StringBuffer().append("/Objects/").append(statics.mapScript.getScriptSettingChildName(new StringBuffer().append(this.mapScriptHeader).append("/Drops").toString(), i)).toString();
                if (statics.mapScript.getScriptSetting(string) != null) {
                    TMAPOBJECT tmapobject = statics.parent.Ground.getmapobj();
                    tmapobject.init(statics.amap);
                    TMAPPATCH tmappatch = statics.amap.patchList[statics.amap.GetPatchId(this.position)];
                    MathMethods.VectorDifference(this.position, tmappatch.Position, tmapobject.Position);
                    tmapobject.Rotation.y = this.heading;
                    tmapobject.name = "DroppedStuff";
                    if (statics.parent.CreateObject2(tmapobject, statics.mapScript, string, true, tmappatch.Position)) {
                        tmappatch.AddObject(tmapobject);
                    }
                    tmapobject.Id = -1;
                    return;
                }
            }
        }
    }

    public void accelerate(int i) {
        accelerate(i, this.engine.e_minVel, this.engine.e_maxVel);
    }

    public void accelerate(int i, float f, float f2) {
        if (this.fControllessTimer > 0.0f) {
            return;
        }
        this.setVel += this.engine.e_acceleration * this.hull.h_massAdjustment * statics.timingTick * i;
        if (this.setVel > f2) {
            this.setVel = f2;
        }
        if (this.setVel < f) {
            this.setVel = f;
        }
    }

    public nme(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.playbackFrequency = 44100;
        this.fBarOffset = statics.screenY / 24;
        this.screenCoords = new VEC3D();
        this.lowerHpThreshold = 0.0f;
        this.targetLoc = new XYZ_Vector();
        this.strafeVec = new XYZ_Vector();
        this.collisionCheckMask = 6;
        this.chaseRange = 25.0f;
        this.aiState = 0;
        this.targetAction = 5;
        this.team = 0;
        this.collisionCheckType = 1;
        this.radius = 2.5f;
        this.initializedMotionsAndSounds = false;
        this.timeToChatter = ((float) Math.random()) * 5.0f;
        this.initDeath = false;
        this.dying = false;
        this.instaDeath = true;
        this.bShadow = true;
    }

    public void strafe(int i) {
        if (this.fControllessTimer > 0.0f) {
            return;
        }
        if (i < 0) {
            this.strafeVec.setTo(0.0f - trig.cos(this.heading), 0.0f, trig.sin(this.heading));
            this.strafeVec.Normalize();
        } else {
            this.strafeVec.setTo(trig.cos(this.heading), 0.0f, 0.0f - trig.sin(this.heading));
            this.strafeVec.Normalize();
        }
        this.strafeVec.y = 0.0f;
        MathMethods.AddScaled(this.velVector, this.strafeVec, this.engine.e_strafeVel * statics.timingTick, this.velVector);
    }

    public void dyingStuff() {
        if (this.bShadow) {
            doShadow();
        }
        if (!this.initDeath) {
            this.initDeath = true;
            if (this.primaryWeapon != null) {
                this.primaryWeapon.fire(this, null);
                this.primaryWeapon.fire(this, null, true);
            }
            if (this.hpBar != null) {
                this.hpBar.release();
            }
            this.hpBar = null;
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, this.setVel, 2, this.fExplosionRingRadius);
            this.collisionMask = 0;
            this.container.setCollisionMask(0);
            this.team = 3;
            if (!this.corpse) {
                this.container.setConstantRotation(Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, ((float) Math.random()) * 300.0f);
            }
            this.actor.blendMotion(this.motionNames[4], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f);
            try {
                if (statics.parent.sounds.soundEnabled) {
                    statics.parent.sounds.playSound(this.soundFiles[4], this.position).setFrequency(this.playbackFrequency);
                }
            } catch (Exception unused) {
            }
            if (!this.corpse) {
                this.actor.setTexture(statics.parent.common.getb_charredFleshBitmap());
            }
            DropStuff();
            if (this.fDeathDamageRadius > 0.0f) {
                fx_explosion.doDamage(this.position, this.fDeathDamageRadius, 2046, this.iDeathDamageAmount);
            }
        }
        if (this.isdead) {
            return;
        }
        MathMethods.AddScaled(this.velVector, statics.gravityAccel, 2.0f * statics.timingTick, this.velVector);
        MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.scratch1);
        if (this.container.checkCollision(this.scratch1.x, this.scratch1.y, this.scratch1.z, false, 1) == null) {
            this.position.setTo(this.scratch1);
        } else {
            this.killme = true;
        }
        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        if (this.killme || statics.amap.GetHeight(this.position.x, this.position.z) >= this.position.y - 1.0f) {
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, this.setVel, 2, 0.0f);
            this.dying = false;
            this.initDeath = false;
            this.killme = true;
            this.container.setConstantRotation(0.0f, 0.0f, 0.0f, 0.0f);
            if (this.corpse) {
                this.bUseGroup = false;
                this.killme = false;
                this.isdead = true;
                this.dying = true;
            }
        }
    }

    public void initializeMotionsAndSounds() {
        if (this.initializedMotionsAndSounds) {
            return;
        }
        switch (this.iMotionSoundInitState) {
            case 0:
                this.position.y = statics.playHeight;
                this.soundFiles = new String[5];
                this.soundFiles[0] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Sounds/chatter").toString());
                if (this.soundFiles[0] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[0], false);
                    break;
                }
            case 1:
                this.soundFiles[1] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Sounds/activate").toString());
                if (this.soundFiles[1] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[1], false);
                    break;
                }
            case 2:
                this.soundFiles[2] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Sounds/attack").toString());
                if (this.soundFiles[2] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[2], false);
                    break;
                }
            case 3:
                this.soundFiles[3] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Sounds/pain").toString());
                if (this.soundFiles[3] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[3], false);
                    break;
                }
            case 4:
                this.soundFiles[4] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Sounds/die").toString());
                if (this.soundFiles[4] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[4], false);
                    break;
                }
            case 5:
                this.motionNames = new String[10];
                this.motionNames[2] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/attack").toString());
            case 6:
                this.motionNames[4] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/death").toString());
            case 7:
                this.motionNames[0] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/idle").toString());
            case 8:
                this.motionNames[1] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/moving").toString());
            case 9:
                this.motionNames[3] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/pain").toString());
            case 10:
                this.motionNames[5] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/awaken").toString());
            case 11:
                this.motionNames[6] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/hide").toString());
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.iNumDropOptions = statics.mapScript.getScriptChildCount(new StringBuffer().append(this.mapScriptHeader).append("/Drops").toString());
                break;
        }
        this.initializedMotionsAndSounds = true;
        this.iMotionSoundInitState++;
    }

    @Override // dark.object
    public void update() {
        if (this.initializedMotionsAndSounds) {
            this.timeToChatter -= statics.timingTick;
            if (this.timeToChatter <= 0.0f) {
                this.timeToChatter = (((float) Math.random()) * 4.0f) + 6.0f;
                if (statics.currentTime > lLastNMEChatter + 1000) {
                    lLastNMEChatter = statics.currentTime;
                    try {
                        if (statics.parent.sounds.soundEnabled) {
                            statics.parent.sounds.playSound(this.soundFiles[0], this.position).setFrequency(this.playbackFrequency);
                        }
                    } catch (Exception unused) {
                    }
                }
            }
        } else {
            initializeMotionsAndSounds();
        }
        if (this.heading != this.oldHeading) {
            this.oldHeading = this.heading;
            this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
        }
        super.update();
        showHpBar();
    }

    @Override // dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 0 || i == 2) {
            if (this.hpBar != null) {
                this.hpBar.release();
            }
            this.hpBar = null;
        }
    }

    @Override // dark.object
    public void destruct() {
        if (this.primaryWeapon != null) {
            this.primaryWeapon.doFire(this, true, this.position, this.heading, this.scratch1, null);
            if (this.primaryWeapon.currentSound != null) {
                this.primaryWeapon.currentSound.stop();
            }
        }
        if (this.hpBar != null) {
            this.hpBar.release();
        }
        this.hpBar = null;
        super.destruct();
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
                this.hpBar.setPercent(this.hull.h_hp / this.hull.h_maxHp);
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
        super.delete();
        this.targetObject = null;
        if (this.hpBar != null) {
            this.hpBar.release();
        }
        this.hpBar = null;
    }

    @Override // dark.object
    public void hitFor(float f) {
        float f2 = f / statics.parent.fNMEHitpointMultiplier;
        if (f2 < 0.05f) {
            return;
        }
        if (this.useItems) {
            if (this.shield.s_shieldHp > f2) {
                this.shield.s_shieldHp -= f2;
            } else {
                this.hull.h_hp -= f2 - this.shield.s_shieldHp;
                this.shield.s_shieldHp = 0.0f;
            }
            if (this.hull.h_hp > 0.0f) {
                this.fBarTime = 2.0f;
            } else if (this.instaDeath) {
                this.killme = true;
            } else {
                this.dying = true;
            }
        } else {
            this.hp -= f2;
            if (this.hp > 0.0f) {
                this.fBarTime = 2.0f;
            } else if (this.instaDeath) {
                this.killme = true;
            } else {
                this.dying = true;
            }
        }
        if (!statics.parent.sounds.soundEnabled || !this.initializedMotionsAndSounds || f2 <= 2.0f || statics.currentTime <= this.lLastPainSound + 500) {
            return;
        }
        this.lLastPainSound = statics.currentTime;
        try {
            statics.parent.sounds.playSound(this.soundFiles[3], this.position).setFrequency(this.playbackFrequency);
        } catch (Exception unused) {
        }
    }
}
