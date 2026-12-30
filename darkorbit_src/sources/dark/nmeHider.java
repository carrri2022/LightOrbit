package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;
import wildtangent.webdriver.WTGroup;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeHider.class */
public class nmeHider extends nme {
    private float targetDir;
    private float dirToTurn;
    private boolean activated;
    private float timeLeft;
    float timeToHide;
    private float tFloatP;
    private boolean fireReleased;
    private XYZ_Vector tVec;
    private float motionTimeRemaining;
    int currentMotion;
    float risingSpeed;
    private float squaredTargetDistance;
    private float desiredHeading;
    private float zigTimer;
    private float zapTimer;
    private boolean bInAttackMotion;
    private WTGroup grpTentacleTip;
    private static final int hdr_hidden = 0;
    private static final int hdr_countdown = 1;
    private static final int hdr_moving = 2;
    private static final int hdr_attacking = 3;
    private static final int hdr_hiding = 4;
    private boolean bInitHeight;
    private boolean bResetAnim;
    float fFallChance;

    public nmeHider(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.detectionRange = 15.0f;
        this.chaseRange = 90.0f;
        this.risingSpeed = 10.0f;
        this.timeToHide = 3.0f;
        this.timeLeft = 3.0f;
        this.engine.e_maxVel = 15.0f;
        I_Hull i_Hull = this.hull;
        this.hull.h_hp = 90.0f;
        i_Hull.h_maxHp = 90.0f;
        I_Shield i_Shield = this.shield;
        this.shield.s_shieldHp = 50.0f;
        i_Shield.s_maxShieldHp = 50.0f;
        I_Engine i_Engine = this.engine;
        this.engine.e_mana = 100.0f;
        i_Engine.e_maxMana = 100.0f;
        this.activated = false;
        this.solid = true;
        this.collisionCheckMask = 6;
        this.collisionMask = 256;
        this.childCollisionCheckMask = statics.parent.Ship.collisionMask;
        this.fireReleased = false;
        this.detectionRange = 20.0f;
        this.firingRange = 10.0f;
        this.chaseRange = 40.0f;
        this.tVec = new XYZ_Vector();
        this.motionTimeRemaining = 0.1f;
        this.currentMotion = -1;
        this.radius = 4.0f;
        this.instaDeath = false;
        this.aiState = 0;
        this.zapTimer = -1.0f;
        this.zigTimer = -1.0f;
        this.bInAttackMotion = false;
        this.grpTentacleTip = null;
        this.fFallChance = 0.25f;
    }

    public void ai() {
        if (this.bResetAnim && this.initializedMotionsAndSounds && this.initializedMotionsAndSounds && this.actor != null) {
            this.bResetAnim = false;
            this.actor.stopMotion();
            this.actor.playMotion(this.motionNames[6]);
        }
        this.targetObject = statics.parent.Ship;
        this.squaredTargetDistance = MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetObject.position);
        this.aiCycleDone = false;
        if (this.aiState != 0 && (this.targetObject.isdead || this.squaredTargetDistance > this.chaseRange * this.chaseRange)) {
            this.aiState = 4;
        }
        while (!this.aiCycleDone) {
            this.aiCycleDone = true;
            switch (this.aiState) {
                case 0:
                    rise(false);
                    if (this.squaredTargetDistance <= this.detectionRange * this.detectionRange && !this.targetObject.isdead) {
                        this.aiState = 1;
                        this.aiCycleDone = false;
                        this.timeLeft = this.timeToHide * (((float) Math.random()) + 0.5f);
                        this.setVel = 0.0f;
                    } else {
                        if (this.targetAction != 4) {
                            this.targetAction = 5;
                        }
                        if (Math.random() < statics.timingTick) {
                            this.targetAction = 4;
                            this.targetLoc.setTo((this.position.x + (((float) Math.random()) * 20.0f)) - 10.0f, this.position.y, (this.position.z + (((float) Math.random()) * 20.0f)) - 10.0f);
                        }
                    }
                    break;
                case 1:
                    rise(false);
                    this.targetAction = 5;
                    this.timeLeft -= statics.timingTick;
                    if (this.timeLeft < 0.0f) {
                        if (this.initializedMotionsAndSounds && statics.parent.sounds.soundEnabled) {
                            try {
                                statics.parent.sounds.playSound(this.soundFiles[1], this.position).setFrequency(this.playbackFrequency);
                                break;
                            } catch (Exception unused) {
                            }
                        }
                        this.aiCycleDone = false;
                        this.aiState = 2;
                        if (this.initializedMotionsAndSounds) {
                            this.actor.playMotion(this.motionNames[5]);
                            this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[5]);
                            this.currentMotion = 5;
                        }
                    }
                    break;
                case 2:
                    if (this.squaredTargetDistance <= this.chaseRange * this.chaseRange) {
                        if (this.motionTimeRemaining < 0.1f && this.currentMotion != 0) {
                            this.currentMotion = 0;
                            if (this.initializedMotionsAndSounds) {
                                this.actor.blendMotion(this.motionNames[0], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f, 1);
                            }
                            this.motionTimeRemaining = 0.0f;
                        }
                        rise(true);
                        if (this.squaredTargetDistance < this.firingRange * this.firingRange && this.position.y == this.targetObject.position.y) {
                            this.aiState = 3;
                            this.zapTimer = -1.0f;
                            this.aiCycleDone = false;
                        } else {
                            this.zigTimer -= statics.timingTick;
                            if (this.zigTimer <= 0.0f) {
                                this.targetDir = headingTo(this.targetObject.position) + ((((float) Math.random()) * 60.0f) - 30.0f);
                                if (this.targetDir > 360.0f) {
                                    this.targetDir -= 360.0f;
                                }
                                if (this.targetDir < 0.0f) {
                                    this.targetDir += 360.0f;
                                }
                                this.zigTimer = (((float) Math.random()) * 1.5f) + 1.5f;
                            }
                            this.targetAction = 3;
                        }
                    } else {
                        this.aiState = 4;
                        this.aiCycleDone = false;
                    }
                    break;
                case 3:
                    if (this.squaredTargetDistance <= this.firingRange * this.firingRange) {
                        rise(true);
                        this.targetAction = 0;
                    } else {
                        this.aiState = 2;
                        this.aiCycleDone = false;
                    }
                    break;
                case 4:
                    this.setVel = 0.0f;
                    this.targetAction = 5;
                    rise(false);
                    if (this.usesActor && this.motionTimeRemaining < 0.5f && this.currentMotion != 6) {
                        if (this.initializedMotionsAndSounds) {
                            this.actor.blendMotion(this.motionNames[6], 1.0f, 0.0f, 0.4f, 0.0f, 1.0f, 0);
                            this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[6]);
                        }
                        this.motionTimeRemaining = 0.0f;
                        this.currentMotion = 6;
                    }
                    break;
            }
        }
        doPathAction();
        this.targetObject = null;
    }

    void doPathAction() {
        switch (this.targetAction) {
            case 0:
                this.zapTimer -= statics.timingTick;
                this.desiredHeading = headingTo(this.targetObject.position);
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.squaredTargetDistance < (this.firingRange * this.firingRange) / 2.0f) {
                    accelerate(-1);
                }
                if (this.zapTimer < 0.0f && this.tFloat > -30.0f && this.tFloat < 30.0f && CollisionFunctions.checkLandscape(this.position, this.targetObject.position, 5.0f) == -1.0f) {
                    if (this.currentMotion != 2) {
                        this.currentMotion = 2;
                        if (this.initializedMotionsAndSounds) {
                            this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[2]);
                            this.actor.blendMotion(this.motionNames[2], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f, 0);
                        }
                    } else if (this.motionTimeRemaining < 0.55f) {
                        this.bInAttackMotion = true;
                    }
                    if (this.bInAttackMotion) {
                        this.scratch1.setTo(this.position);
                        if (this.grpTentacleTip != null) {
                            this.position.setTo(this.grpTentacleTip.getAbsolutePosition());
                        }
                        this.primaryWeapon.fire(this, this.targetObject);
                        this.position.setTo(this.scratch1);
                        if (this.zapTimer < -2.5f) {
                            this.zapTimer = (((float) Math.random()) * 2.0f) + 1.5f;
                            this.bInAttackMotion = false;
                        }
                    }
                } else {
                    if (this.motionTimeRemaining < 0.1f && this.currentMotion != 0) {
                        this.currentMotion = 0;
                        if (this.initializedMotionsAndSounds) {
                            this.actor.blendMotion(this.motionNames[0], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f, 1);
                        }
                        this.motionTimeRemaining = 0.0f;
                    }
                    this.primaryWeapon.fire(this, null);
                }
                break;
            case 1:
            case 2:
            default:
                this.bInAttackMotion = false;
                this.primaryWeapon.fire(this, null);
                break;
            case 3:
                this.bInAttackMotion = false;
                this.primaryWeapon.fire(this, null);
                this.desiredHeading = this.targetDir;
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                    accelerate(1);
                } else {
                    accelerate(-1);
                }
                break;
            case 4:
                this.bInAttackMotion = false;
                this.primaryWeapon.fire(this, null);
                this.desiredHeading = headingTo(this.targetLoc);
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                    accelerate(1);
                } else {
                    accelerate(-1);
                }
                break;
            case 5:
                this.bInAttackMotion = false;
                this.primaryWeapon.fire(this, null);
                this.setVel = 0.0f;
                break;
        }
    }

    void rise(boolean z) {
        if (this.fControllessTimer <= 0.0f) {
            if (!z) {
                if (statics.amap.GetHeight(this.position.x, this.position.z) < (this.position.y - 2.0f) - (this.risingSpeed * statics.timingTick)) {
                    this.velVector.y = MathMethods.Clamp(this.velVector.y - (this.risingSpeed * statics.timingTick), 0.0f - this.risingSpeed, this.velVector.y);
                    return;
                } else {
                    if (this.aiState != 1) {
                        this.aiState = 0;
                    }
                    this.velVector.y = 0.0f;
                    return;
                }
            }
            if (this.targetObject.position.y == this.position.y) {
                return;
            }
            if (this.targetObject.position.y > this.position.y + (this.risingSpeed * statics.timingTick)) {
                this.velVector.y = MathMethods.Clamp(this.velVector.y + (this.risingSpeed * statics.timingTick), this.velVector.y, this.risingSpeed);
            } else {
                this.position.y = this.targetObject.position.y;
                this.velVector.y = 0.0f;
            }
        }
    }

    @Override // dark.nme, dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 0 || i == 3) {
            if (this.primaryWeapon != null) {
                this.primaryWeapon.fire(this, null);
            }
            if (i == 0) {
                this.grpTentacleTip = null;
                return;
            }
            return;
        }
        if (i == 1) {
            this.bResetAnim = true;
            this.aiState = 4;
            this.currentMotion = 6;
            this.motionTimeRemaining = -1.0f;
        }
    }

    @Override // dark.nme, dark.object
    public void update() {
        if (this.dying) {
            dyingStuff();
            return;
        }
        if (this.b_loaded && this.grpTentacleTip == null) {
            if (!this.bInitHeight) {
                this.bInitHeight = true;
                this.position.y = statics.playHeight;
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
            }
            try {
                this.grpTentacleTip = this.actor.getObjectByName("T1Link5");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (this.motionTimeRemaining > 0.0f) {
            this.motionTimeRemaining -= statics.timingTick;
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
        if (this.primaryWeapon != null) {
            this.primaryWeapon.update();
        }
        super.update();
    }

    @Override // dark.object
    public void hitBSP() {
        MathMethods.ScaleVector(this.velVector, 0.8f, this.velVector);
        if (this.aiState == 4) {
            this.aiState = 0;
        }
    }

    @Override // dark.nme, dark.object
    public void delete() {
        this.grpTentacleTip = null;
        super.delete();
    }

    @Override // dark.nme, dark.object
    public void hitFor(float f) {
        super.hitFor(f);
        if (!this.countedAsDead && (this.isdead || this.dying || this.killme)) {
            this.countedAsDead = true;
            statics.parent.St_HiderKills++;
        }
        if (Math.random() < this.fFallChance) {
            this.aiState = 4;
        }
    }

    @Override // dark.object
    public void hitLandscape() {
        if (this.aiState == 4) {
            this.velVector.y = 0.0f;
            this.aiState = 0;
        }
    }
}
