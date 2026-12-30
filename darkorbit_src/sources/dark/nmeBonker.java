package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeBonker.class */
public class nmeBonker extends nme {
    boolean bVolatile;
    float desiredHeading;
    float tFloatP;
    boolean fireReleased;
    float range;
    private float motionTimeRemaining;
    private float idleMotionTimeRemaining;
    private float idleMotionLength;
    private static final int bnk_idle = 0;
    private static final int bnk_charge = 1;
    private static final int bnk_stun = 2;
    private static final int bnk_chase = 3;
    private float targetDistSquared;
    int currentMotion;
    int currentIdleMotion;
    int currentPlayingMotion;
    int currentPlayingIdleMotion;
    float bonkDamage;
    float chargeVel;
    float chargeRecoveryTime;
    private float recoveryTimeLeft;
    float chargeDelay;
    float timeToCharge;
    float chaseDirOffset;
    private boolean bColorSet;
    private boolean bWeaponCheck;
    float fPercentChanceOfSlow;
    float fPercentChanceOfDrain;
    float fGasTimeRemaining;

    public nmeBonker(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.desiredHeading = f;
        this.collisionMask = 128;
        this.collisionCheckMask = 1670;
        this.childCollisionCheckMask = 6;
        this.detectionRange = 50.0f;
        this.chaseRange = 80.0f;
        this.firingRange = 9.0f;
        this.chargeVel = 50.0f;
        this.chargeRecoveryTime = 2.0f;
        this.bonkDamage = 40.0f;
        this.aiState = 0;
        this.radius = 2.0f;
        this.instaDeath = false;
        this.isdead = false;
        this.killme = false;
        this.dying = false;
        this.motionTimeRemaining = 0.1f;
        this.currentMotion = -1;
        this.currentIdleMotion = 0;
        this.currentPlayingIdleMotion = -1;
        this.currentPlayingMotion = -1;
        this.idleMotionTimeRemaining = -1.0f;
        this.idleMotionLength = -1.0f;
        this.timeToCharge = -1.0f;
        this.chaseDirOffset = ((double) ((((float) Math.random()) * 50.0f) + 30.0f)) * Math.random() < 0.5d ? 1 : -1;
        this.chargeDelay = 3.5f;
        this.fGasTimeRemaining = 3.0f;
    }

    void ai() {
        this.targetObject = statics.parent.Ship;
        this.targetDistSquared = MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetObject.position);
        this.aiCycleDone = false;
        if (this.bVolatile) {
            this.aiCycleDone = true;
            this.aiState = 1;
            this.targetAction = 1;
        }
        while (!this.aiCycleDone) {
            this.aiCycleDone = true;
            switch (this.aiState) {
                case 0:
                    if (this.targetDistSquared < this.detectionRange * this.detectionRange && !this.targetObject.isdead) {
                        this.aiCycleDone = false;
                        this.aiState = 3;
                        this.currentMotion = 5;
                        try {
                            if (this.initializedMotionsAndSounds && statics.parent.sounds.soundEnabled) {
                                statics.parent.sounds.playSound(this.soundFiles[1], this.position).setFrequency(this.playbackFrequency);
                            }
                        } catch (Exception unused) {
                        }
                    } else {
                        if (this.targetAction != 4) {
                            this.targetAction = 5;
                        }
                        if (Math.random() < statics.timingTick) {
                            this.targetAction = 4;
                            this.targetLoc.setTo((this.position.x + (((float) Math.random()) * 20.0f)) - 10.0f, this.position.y, (this.position.z + (((float) Math.random()) * 20.0f)) - 10.0f);
                        }
                        this.aiCycleDone = true;
                        this.currentIdleMotion = 0;
                        this.currentMotion = -1;
                    }
                    break;
                case 1:
                    if (this.targetDistSquared > this.chaseRange * this.chaseRange || this.targetObject.isdead) {
                        this.aiState = 3;
                        this.aiCycleDone = false;
                    } else if (this.recoveryTimeLeft > 0.0f) {
                        this.aiState = 2;
                        this.aiCycleDone = false;
                    } else if (MathMethods.SquaredDistanceBetweenXZ(this.targetObject.position, this.targetLoc) <= 600.0f) {
                        this.targetAction = 1;
                        this.aiCycleDone = true;
                    } else {
                        this.aiState = 3;
                        this.aiCycleDone = false;
                    }
                    break;
                case 2:
                    if (this.recoveryTimeLeft > 0.0f) {
                        this.recoveryTimeLeft -= statics.timingTick;
                    }
                    if (this.recoveryTimeLeft > 0.0f) {
                        this.targetAction = 5;
                        this.currentIdleMotion = 0;
                        this.aiCycleDone = true;
                    } else if (this.idleMotionTimeRemaining < 0.05f) {
                        this.aiState = 3;
                        this.aiCycleDone = false;
                        this.currentMotion = 5;
                    }
                    break;
                case 3:
                    if (this.targetDistSquared <= this.chaseRange * this.chaseRange && !this.targetObject.isdead) {
                        this.timeToCharge -= statics.timingTick;
                        if (this.timeToCharge <= 0.0f) {
                            this.timeToCharge = this.chargeDelay;
                            this.chaseDirOffset = (((float) Math.random()) * 90.0f) - 45.0f;
                            this.aiState = 1;
                            this.targetLoc.setTo(this.targetObject.position);
                        }
                        this.currentIdleMotion = 1;
                        this.targetAction = 3;
                        this.targetDir = headingTo(this.targetObject.position) + this.chaseDirOffset;
                        if (this.targetDir > 360.0f) {
                            this.targetDir -= 360.0f;
                        }
                        if (this.targetDir < 0.0f) {
                            this.targetDir += 360.0f;
                        }
                        this.aiCycleDone = true;
                    } else {
                        this.aiState = 0;
                        this.aiCycleDone = false;
                    }
                    break;
                default:
                    this.aiCycleDone = true;
                    break;
            }
        }
        doPathAction();
        this.targetObject = null;
    }

    private void doPathAction() {
        switch (this.targetAction) {
            case 1:
                if (!this.bVolatile) {
                    this.desiredHeading = headingTo(this.targetLoc);
                    this.tFloat = turnTo(this.heading, this.desiredHeading);
                    if (Math.abs(this.tFloat) >= 5.0f || this.targetDistSquared <= this.firingRange * this.firingRange) {
                        if (this.primaryWeapon != null) {
                            this.primaryWeapon.fire(this, null);
                        }
                        if (!checkBonk(this.targetDistSquared, this.tFloat, this.targetObject)) {
                            accelerate(-1);
                        }
                    } else {
                        accelerate(1, 0.0f, this.chargeVel);
                        if (this.primaryWeapon == null || Math.abs(this.tFloat) >= 4.5f) {
                            this.fGasTimeRemaining = 1.5f;
                        } else if (this.fGasTimeRemaining > 0.0f) {
                            this.primaryWeapon.fire(this, this.targetObject);
                            this.fGasTimeRemaining -= statics.timingTick;
                            if (this.fGasTimeRemaining <= 0.0f) {
                                this.aiState = 3;
                                this.timeToCharge = 1.0f;
                            }
                        }
                    }
                    if (MathMethods.SquaredDistanceBetweenXZ(this.targetLoc, this.position) < 200.0f) {
                        this.aiState = 3;
                    }
                } else {
                    this.desiredHeading = headingTo(this.targetObject.position);
                    accelerate(1, 0.0f, this.chargeVel);
                    checkBonk(this.targetDistSquared, 0.0f, this.targetObject);
                }
                break;
            case 2:
            default:
                if (this.primaryWeapon != null) {
                    this.primaryWeapon.fire(this, null);
                }
                break;
            case 3:
                if (this.primaryWeapon != null) {
                    this.primaryWeapon.fire(this, null);
                }
                this.desiredHeading = this.targetDir;
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (!checkBonk(this.targetDistSquared, this.tFloat, this.targetObject)) {
                    if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                        accelerate(1);
                    } else {
                        accelerate(-1);
                    }
                }
                break;
            case 4:
                if (this.primaryWeapon != null) {
                    this.primaryWeapon.fire(this, null);
                }
                this.desiredHeading = headingTo(this.targetLoc);
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (!checkBonk(this.targetDistSquared, this.tFloat, this.targetObject)) {
                    if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                        accelerate(1);
                    } else {
                        accelerate(-1);
                    }
                }
                break;
            case 5:
                if (this.primaryWeapon != null) {
                    this.primaryWeapon.fire(this, null);
                }
                this.setVel += (((float) Math.random()) * 2.0f) - 1.0f;
                this.desiredHeading += (((float) Math.random()) * 5.0f) - 2.5f;
                break;
        }
    }

    @Override // dark.nme, dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 0 || i == 2) {
            if (this.primaryWeapon != null) {
                this.primaryWeapon.fire(this, null);
            }
            if (i == 0) {
                this.bColorSet = false;
                return;
            }
            return;
        }
        if (i == 1) {
            this.motionTimeRemaining = 0.1f;
            this.currentMotion = -1;
            this.currentIdleMotion = 0;
            this.currentPlayingIdleMotion = -1;
            this.currentPlayingMotion = -1;
            this.idleMotionTimeRemaining = -1.0f;
            this.idleMotionLength = -1.0f;
        }
    }

    @Override // dark.nme, dark.object
    public void update() {
        if (this.dying) {
            dyingStuff();
            return;
        }
        if (this.b_loaded && this.initializedMotionsAndSounds) {
            if (!this.bColorSet) {
                this.bColorSet = true;
                if (!this.bWeaponCheck) {
                    this.bWeaponCheck = true;
                    if (this.primaryWeapon == null) {
                        this.tFloat = (float) Math.random();
                        if (this.tFloat < this.fPercentChanceOfSlow) {
                            this.primaryWeapon = (I_Weapon) statics.newItem(729);
                        } else if (this.tFloat < this.fPercentChanceOfDrain + this.fPercentChanceOfSlow && this.tFloat > this.fPercentChanceOfSlow) {
                            this.primaryWeapon = (I_Weapon) statics.newItem(739);
                        }
                    }
                }
                if (this.primaryWeapon != null) {
                    this.actor.setColor(this.primaryWeapon.cR, this.primaryWeapon.cG, this.primaryWeapon.cB);
                } else {
                    this.actor.setColor(0, 0, 0);
                }
            }
            if (this.motionTimeRemaining > 0.0f) {
                this.motionTimeRemaining -= statics.timingTick;
                if (this.motionTimeRemaining < 0.05f) {
                    this.motionTimeRemaining = -1.0f;
                    this.currentPlayingIdleMotion = -1;
                    this.currentPlayingMotion = -1;
                    this.currentPlayingIdleMotion = this.currentIdleMotion;
                    this.actor.blendMotion(this.motionNames[this.currentIdleMotion], 1.0f, 0.0f, 0.5f, 0.0f, 1.0f, 1);
                    float motionLength = this.actor.getMotionLength(this.motionNames[this.currentIdleMotion]);
                    this.idleMotionLength = motionLength;
                    this.idleMotionTimeRemaining = motionLength;
                }
            }
            if (this.idleMotionTimeRemaining > 0.0f) {
                this.idleMotionTimeRemaining -= statics.timingTick;
                if (this.idleMotionTimeRemaining <= 0.0f) {
                    this.idleMotionTimeRemaining = this.idleMotionLength;
                }
            }
            if (this.currentMotion >= 0 && this.currentMotion != this.currentPlayingMotion && this.currentMotion < 10) {
                this.currentPlayingMotion = this.currentMotion;
                this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[this.currentMotion]);
                this.idleMotionLength = -1.0f;
                this.idleMotionTimeRemaining = -1.0f;
                this.actor.blendMotion(this.motionNames[this.currentMotion], 1.0f, 0.0f, Math.min(0.5f, this.motionTimeRemaining), 0.0f, 1.0f, 0);
                this.currentMotion = -1;
            }
        }
        ai();
        if (this.desiredHeading >= 360.0f) {
            this.desiredHeading -= 360.0f;
        }
        if (this.desiredHeading < 0.0f) {
            this.desiredHeading += 360.0f;
        }
        this.tFloatP = turnTo(this.heading, this.desiredHeading);
        this.tFloat = this.hull.h_massAdjustment * this.engine.e_turnVel * statics.timingTick;
        if (this.tFloat < Math.abs(this.tFloatP)) {
            this.heading += this.tFloat * (this.tFloatP / Math.abs(this.tFloatP));
        } else {
            this.heading += this.tFloatP;
        }
        this.tFloatP = this.engine.e_acceleration * statics.timingTick * 0.5f;
        if (this.setVel > this.tFloatP) {
            this.setVel -= this.tFloatP;
        } else if (this.setVel < 0.0f - this.tFloatP) {
            this.setVel += this.tFloatP;
        } else {
            this.setVel = 0.0f;
        }
        super.update();
    }

    private boolean checkBonk(float f, float f2, object objectVar) {
        if (f > this.firingRange * this.firingRange || f2 >= 75.0f || f2 <= -75.0f) {
            return false;
        }
        objectVar.hitFor((int) this.bonkDamage);
        this.recoveryTimeLeft = this.chargeRecoveryTime;
        this.aiState = 2;
        this.currentMotion = 3;
        if (this.bVolatile) {
            this.dying = true;
        }
        if (!this.initializedMotionsAndSounds || !statics.parent.sounds.soundEnabled) {
            return true;
        }
        try {
            statics.parent.sounds.playSound(this.soundFiles[2], this.position).setFrequency(this.playbackFrequency);
            return true;
        } catch (Exception unused) {
            return true;
        }
    }

    @Override // dark.nme, dark.object
    public void hitFor(float f) {
        if (this.bVolatile) {
            this.dying = true;
            return;
        }
        super.hitFor(f);
        if (this.aiState != 2) {
            this.aiState = 3;
            this.recoveryTimeLeft = -1.0f;
        }
        if (this.countedAsDead) {
            return;
        }
        if (this.isdead || this.dying || this.killme) {
            this.countedAsDead = true;
            statics.parent.St_BonkerKills++;
        }
    }

    @Override // dark.object
    public void hitLandscape() {
        if (this.bVolatile) {
            this.dying = true;
            return;
        }
        this.recoveryTimeLeft = this.chargeRecoveryTime / 2.0f;
        this.aiState = 2;
        this.currentMotion = 3;
    }
}
