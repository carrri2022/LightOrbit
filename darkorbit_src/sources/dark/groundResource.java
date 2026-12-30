package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.ArrayList;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/groundResource.class */
public class groundResource extends object {
    float depletion;
    private float effectInterval;
    private float timeToEffect;
    private static float shipCapacity;
    private static float remainingShipCapacity;
    private static float transferAmount;
    private static float transferMax;
    private static String soundFile;
    private XYZ_Vector tVec;
    private XYZ_Vector tVec2;
    private XYZ_Vector rotations;
    private boolean stopped;
    private boolean bDisappearing;
    private int iOpacity;
    float h_resources;
    float h_maxResources;
    private ArrayList parentStack;

    public groundResource(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        super(xYZ_Vector, xYZ_Vector2.y, false);
        this.parentStack = arrayList;
        this.rotations = new XYZ_Vector(xYZ_Vector2);
        this.name = "groundResource";
        this.mobile = false;
        this.depletion = 200.0f;
        this.effectInterval = 0.3f;
        this.timeToEffect = 0.0f;
        this.h_maxResources = 200.0f;
        this.h_resources = 200.0f;
        this.tVec = new XYZ_Vector();
        this.tVec2 = new XYZ_Vector();
        if (soundFile == null) {
            soundFile = statics.darkScript.getScriptSetting("/Sounds/Effects/miningLaser");
            if (soundFile != null) {
                statics.parent.sounds.loadSound(soundFile);
            }
        }
    }

    @Override // dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 1) {
            this.container.setOrientation(1.0f, 0.0f, 0.0f, this.rotations.x);
            this.container.setRotation(0.0f, 1.0f, 0.0f, this.rotations.y);
            this.container.setRotation(0.0f, 0.0f, 1.0f, this.rotations.z);
        }
    }

    @Override // dark.object
    public void update() {
        if (this.bDisappearing) {
            this.iOpacity -= (int) (255.0f * statics.timingTick);
            if (this.iOpacity <= 0) {
                this.killme = true;
                return;
            } else if (this.actor != null) {
                this.actor.setOpacity(this.iOpacity);
                return;
            } else {
                this.container.setAbsoluteScale(this.iOpacity / 255.0f);
                return;
            }
        }
        if (this.h_resources <= 0.0f) {
            this.bDisappearing = true;
            this.iOpacity = 255;
        }
        if (this.stopped || statics.amap.GetHeight(this.position.x, this.position.z) >= this.position.y + (this.velVector.y * statics.timingTick)) {
            this.velVector.y = 0.0f;
        } else {
            this.velVector.y += statics.gravityAccel.y * statics.timingTick;
            this.cInfo = this.container.checkCollision(this.position.x, this.position.y + (this.velVector.y * statics.timingTick), this.position.z, false, 1);
            if (this.cInfo == null) {
                this.position.y += this.velVector.y * statics.timingTick;
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
            } else {
                this.stopped = true;
            }
        }
        if (this.h_resources > this.h_maxResources) {
            this.h_resources = this.h_maxResources;
        }
        if (statics.parent.Ship.isdead || MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) >= 140.0f) {
            return;
        }
        shipCapacity = statics.parent.Ship.getHullCapacity();
        remainingShipCapacity = shipCapacity - statics.parent.Ship.hull.h_resources;
        if (remainingShipCapacity > 0.0f) {
            transferMax = Math.min(remainingShipCapacity, this.h_resources);
            transferAmount = Math.min(transferMax, this.depletion * statics.timingTick);
            if (transferAmount > 0.0f) {
                statics.parent.Ship.hull.h_resources += transferAmount;
                if (statics.parent.Ship.hull.h_resources > shipCapacity) {
                    statics.parent.Ship.hull.h_resources = shipCapacity;
                }
                this.h_resources -= transferAmount;
                statics.parent.St_Cash += transferAmount;
                if (this.timeToEffect >= 0.0f) {
                    this.timeToEffect -= statics.timingTick;
                    return;
                }
                this.timeToEffect = this.effectInterval;
                this.tVec.setTo(this.position.x - 3.0f, this.position.y, this.position.z - 3.0f);
                this.tVec2.setTo(this.position.x + 3.0f, this.position.y, this.position.z + 3.0f);
                MathMethods.RandomizeBetween(this.tVec, this.tVec2, this.tVec);
                fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, this.tVec, statics.parent.Ship.position, 4.0f, statics.parent.common.b_gravitonParticle);
                try {
                    statics.parent.sounds.playSound(soundFile);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void reinit(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        this.position.setTo(xYZ_Vector);
        this.respawnPoint.setTo(xYZ_Vector);
        this.rotations.setTo(xYZ_Vector2);
        this.name = "groundResource";
        this.mobile = false;
        this.depletion = 200.0f;
        this.effectInterval = 0.3f;
        this.timeToEffect = 0.0f;
        this.h_maxResources = 200.0f;
        this.h_resources = 200.0f;
        this.stopped = false;
        this.bDisappearing = false;
        this.isdead = false;
        this.deleteMe = false;
        this.killme = false;
    }

    @Override // dark.object
    public void delete() {
        super.delete();
        if (this.parentStack != null) {
            this.parentStack.push(this);
        }
    }

    public void nullify() {
        super.delete();
        this.parentStack = null;
    }

    @Override // dark.object
    void ReleaseActor() {
        if (this.bDisappearing && this.actor != null) {
            this.actor.setOpacity(255);
        }
        super.ReleaseActor();
    }
}
