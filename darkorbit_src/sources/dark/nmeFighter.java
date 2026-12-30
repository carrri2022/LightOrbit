package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeFighter.class */
public class nmeFighter extends nme {
    float desiredHeading;
    float tFloatP;
    boolean fireReleased;
    float range;
    private float fSquaredTGTDist;
    private float motionTimeRemaining;
    int currentMotion;
    private float fFlankTimer;
    private float fShootTimer;
    private float fFlankOffset;
    float fFlankLength;
    float fShootLength;
    private boolean weaponFired;
    private final boolean bDODISTRESS;

    public nmeFighter(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.fShootTimer = -1.0f;
        this.fFlankTimer = -1.0f;
        this.fShootLength = 4.0f;
        this.fFlankLength = 5.0f;
        this.fFlankOffset = 0.0f;
        this.desiredHeading = f;
        this.collisionMask = 128;
        this.collisionCheckMask = 1670;
        this.childCollisionCheckMask = 6;
        this.detectionRange = 45.0f;
        this.chaseRange = 90.0f;
        this.firingRange = 30.0f;
        this.weaponFired = false;
        this.radius = 6.0f;
        this.motionTimeRemaining = 0.1f;
        this.currentMotion = -1;
        this.instaDeath = false;
        this.bDODISTRESS = false;
    }

    void ai() {
        if (this.chaseRange <= this.detectionRange) {
            this.chaseRange = this.detectionRange + 1.0f;
        }
        this.targetObject = statics.parent.Ship;
        this.aiCycleDone = false;
        this.fSquaredTGTDist = MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetObject.position);
        while (!this.aiCycleDone) {
            if (this.bDODISTRESS && this.hull.h_hp < this.lowerHpThreshold && this.aiState != 2) {
                this.aiState = 2;
                this.aiTimer = 10.0f;
                this.targetLoc.setTo(this.targetObject.position);
            }
            this.aiCycleDone = true;
            switch (this.aiState) {
                case 0:
                    if (this.targetObject.isdead || this.targetObject.killme || this.fSquaredTGTDist >= this.detectionRange * this.detectionRange) {
                        this.targetAction = 5;
                        this.aiCycleDone = true;
                    } else {
                        this.aiCycleDone = false;
                        this.targetAction = 0;
                        this.aiState = 1;
                        if (this.initializedMotionsAndSounds && statics.parent.sounds.soundEnabled) {
                            try {
                                statics.parent.sounds.playSound(this.soundFiles[1], this.position).setFrequency(this.playbackFrequency);
                            } catch (Exception unused) {
                            }
                        }
                    }
                    break;
                case 1:
                    if (this.targetObject.isdead || this.targetObject.killme) {
                        this.aiState = 0;
                        this.aiCycleDone = false;
                    } else if (this.fSquaredTGTDist <= this.chaseRange * this.chaseRange) {
                        this.targetAction = 0;
                        this.aiCycleDone = true;
                    } else {
                        this.aiState = 3;
                        this.aiCycleDone = false;
                    }
                    break;
                case 2:
                    if (!this.bDODISTRESS) {
                        this.aiState = 1;
                        this.aiCycleDone = false;
                    }
                    break;
                case 3:
                    this.aiCycleDone = false;
                    this.aiState = 0;
                    break;
                case 4:
                    this.aiState = 0;
                    this.aiCycleDone = false;
                    break;
                case 5:
                    if (this.fSquaredTGTDist <= this.detectionRange * this.detectionRange) {
                        this.aiState = 1;
                        this.aiCycleDone = false;
                    } else if (MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetLoc) <= this.detectionRange * this.detectionRange) {
                        this.aiState = 3;
                        this.aiCycleDone = false;
                    } else {
                        this.targetAction = 4;
                        this.aiCycleDone = true;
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
            case 0:
                this.desiredHeading = headingTo(this.targetObject.position);
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.fShootTimer <= 0.0f) {
                    if (!this.fireReleased) {
                        this.fireReleased = true;
                        this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                    }
                    this.fFlankTimer -= statics.timingTick;
                    if (this.fFlankTimer <= 0.0f) {
                        this.fShootTimer = this.fShootLength * (((float) Math.random()) + 0.5f);
                    }
                    if (Math.abs(this.tFloat) < 15.0f) {
                        strafe(0 - ((int) this.tFloat));
                    }
                    this.desiredHeading += this.fFlankOffset;
                    accelerate(1);
                } else {
                    this.fShootTimer -= statics.timingTick;
                    if (this.fShootTimer <= 0.0f && this.targetObject.setVel > 10.0f) {
                        this.fShootTimer = -1.0f;
                        this.fFlankTimer = this.fFlankLength * (((float) Math.random()) + 0.5f);
                        this.fFlankOffset = ((((float) Math.random()) * 30.0f) + 30.0f) * (Math.random() < 0.5d ? 1 : -1);
                    }
                    if (this.primaryWeapon != null) {
                        if (this.tFloat < 15.0f && this.tFloat > -15.0f && CollisionFunctions.checkLandscape(this.position, this.targetObject.position, 5.0f) == -1.0f) {
                            this.fireReleased = false;
                            if (this.primaryWeapon.fire(this, this.targetObject, this.fireReleased) && this.b_loaded && this.initializedMotionsAndSounds && (this.currentMotion != 2 || this.motionTimeRemaining <= 0.1f)) {
                                this.actor.blendMotion(this.motionNames[2], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f);
                                this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[2]);
                                this.currentMotion = 2;
                            }
                        } else if (!this.fireReleased) {
                            this.fireReleased = true;
                            this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                        }
                    }
                    if (Math.abs(this.tFloat) >= 15.0f) {
                        strafe((int) this.tFloat);
                    } else if (this.fSquaredTGTDist > this.firingRange * this.firingRange) {
                        accelerate(1);
                    } else if (this.fSquaredTGTDist < (this.firingRange * this.firingRange) / 3.0f) {
                        accelerate(-1);
                    }
                }
                break;
            case 1:
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                }
                break;
            case 2:
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                }
                break;
            case 3:
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                }
                this.desiredHeading = this.targetDir;
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                    accelerate(1);
                } else {
                    accelerate(-1);
                }
                break;
            case 4:
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                }
                this.desiredHeading = headingTo(this.targetLoc);
                this.tFloat = turnTo(this.heading, this.desiredHeading);
                if (this.tFloat < 5.0f && this.tFloat > -5.0f) {
                    accelerate(1);
                } else {
                    accelerate(-1);
                }
                break;
            case 5:
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, this.targetObject, this.fireReleased);
                }
                this.setVel = 0.0f;
                break;
        }
    }

    @Override // dark.nme, dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 1) {
            this.motionTimeRemaining = 0.1f;
        }
    }

    @Override // dark.nme, dark.object
    public void update() {
        if (this.dying) {
            dyingStuff();
            return;
        }
        if (this.b_loaded && this.initializedMotionsAndSounds && this.motionTimeRemaining > 0.0f) {
            this.motionTimeRemaining -= statics.timingTick;
            if (this.motionTimeRemaining < 0.1f) {
                this.actor.stopMotion();
                this.currentMotion = 0;
                this.actor.blendMotion(this.motionNames[0], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f, 1, 1);
                this.motionTimeRemaining = -1.0f;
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
        if (this.primaryWeapon != null) {
            this.primaryWeapon.update();
        }
        super.update();
    }

    @Override // dark.nme, dark.object
    public void hitFor(float f) {
        super.hitFor(f);
        if (this.countedAsDead) {
            return;
        }
        if (this.isdead || this.dying || this.killme) {
            this.countedAsDead = true;
            statics.parent.St_FighterKills++;
        }
    }
}
