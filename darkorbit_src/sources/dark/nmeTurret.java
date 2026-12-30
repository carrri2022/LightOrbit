package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/nmeTurret.class */
public class nmeTurret extends nme {
    boolean fireReleased;
    float desiredHeading;
    float tFloatP;
    private float motionTimeRemaining;
    private float fFireDelay;
    private float fFireTimer;
    int currentMotion;

    public nmeTurret(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.mobile = false;
        this.collisionMask = 2;
        this.childCollisionCheckMask = 6;
        this.fireReleased = false;
        this.collisionCheckType = 1;
        this.radius = 2.0f;
        this.motionTimeRemaining = 0.1f;
        this.currentMotion = -1;
        this.instaDeath = false;
        this.fFireTimer = 1.5f;
        this.fFireDelay = 1.0f;
    }

    public void ai() {
        this.targetObject = statics.parent.Ship;
        this.desiredHeading = headingTo(this.targetObject.position);
        this.tFloat = turnTo(this.heading, this.desiredHeading);
        if (this.primaryWeapon != null) {
            if (this.fFireTimer <= 0.0f || this.tFloat >= 5.0f || this.tFloat <= -5.0f || this.targetObject.isdead || MathMethods.SquaredDistanceBetweenXZ(this.position, this.targetObject.position) > 3000.0f || CollisionFunctions.checkLandscape(this.position, this.targetObject.position, 5.0f) != -1.0f) {
                if (!this.fireReleased) {
                    this.fireReleased = true;
                    this.primaryWeapon.fire(this, null, this.fireReleased);
                }
                if (this.primaryWeapon.stats.b_valid && this.primaryWeapon.w_fireInterval == 0) {
                    this.fFireDelay -= statics.timingTick;
                    if (this.fFireDelay <= 0.0f) {
                        this.fFireTimer = ((float) Math.random()) + 0.5f;
                        return;
                    }
                    return;
                }
                return;
            }
            if (this.primaryWeapon.stats.b_valid && this.primaryWeapon.w_fireInterval == 0) {
                this.fFireTimer -= statics.timingTick;
                if (this.fFireTimer <= 0.0f) {
                    this.fFireDelay = ((float) Math.random()) + 0.25f;
                }
            }
            this.fireReleased = false;
            if (this.primaryWeapon.fire(this, this.targetObject, this.fireReleased) && this.b_loaded && this.initializedMotionsAndSounds) {
                this.actor.blendMotion(this.motionNames[2], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f);
                this.motionTimeRemaining = this.actor.getMotionLength(this.motionNames[2]);
                this.currentMotion = 2;
            }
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
                this.currentMotion = 0;
                this.actor.blendMotion(this.motionNames[0], 1.0f, 0.0f, 0.1f, 0.0f, 1.0f, 1);
                this.motionTimeRemaining = -1.0f;
            }
        }
        if (this.desiredHeading >= 360.0f) {
            this.desiredHeading -= 360.0f;
        }
        if (this.desiredHeading < 0.0f) {
            this.desiredHeading += 360.0f;
        }
        ai();
        this.tFloatP = turnTo(this.heading, this.desiredHeading);
        this.tFloat = this.hull.h_massAdjustment * this.engine.e_turnVel * statics.timingTick;
        if (this.tFloat < Math.abs(this.tFloatP)) {
            this.heading += this.tFloat * (this.tFloatP / Math.abs(this.tFloatP));
        } else {
            this.heading += this.tFloatP;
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
            statics.parent.St_TurretKills++;
        }
    }
}
