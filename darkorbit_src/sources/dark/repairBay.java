package dark;

import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTGroup;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/repairBay.class */
public class repairBay extends object {
    XYZ_Vector shipLeavingOffset;
    XYZ_Vector shipBayPosOffset;
    XYZ_Vector shipBayRotation;
    XYZ_Vector camBayPosOffset;
    XYZ_Vector currentCamOffset;
    XYZ_Vector oldCamOffset;
    int bspLink;
    static final int numMotions = 4;
    private static final int m_exit = 0;
    private static final int m_enter = 1;
    static final int m_idle1 = 2;
    static final int m_idle2 = 3;
    int currentMotion;
    private TBAYPART[] components;
    private int numComponents;
    String[] motionNames;
    private boolean initialized;
    private WTGroup targetBSP;
    private boolean targetBSPLoaded;
    private boolean targetBSPFound;
    private int state;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/repairBay$TBAYPART.class */
    private class TBAYPART {
        WTActor actor;
        private int myCurrentMotion;
        private float myCurrentMotionLength;
        private float myCurrentMotionTimeRemaining;
        final repairBay this$0;

        TBAYPART(repairBay repairbay, WTGroup wTGroup, String str) {
            this.this$0 = repairbay;
            repairbay.getClass();
            try {
                this.actor = wTGroup.getObjectByName(str);
                this.myCurrentMotion = -1;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void update() {
            if (this.actor == null) {
                return;
            }
            try {
                if (this.myCurrentMotionTimeRemaining > 0.0f) {
                    this.myCurrentMotionTimeRemaining -= statics.timingTick;
                    if (this.myCurrentMotionTimeRemaining < this.myCurrentMotionLength * 0.05f) {
                        this.myCurrentMotion = -1;
                        this.myCurrentMotionTimeRemaining = -1.0f;
                        if (Math.random() < 0.5d) {
                            this.myCurrentMotion = 2;
                        } else {
                            this.myCurrentMotion = 3;
                        }
                        this.myCurrentMotionLength = this.actor.getMotionLength(this.this$0.motionNames[this.myCurrentMotion]);
                        this.myCurrentMotionTimeRemaining = this.myCurrentMotionLength + (((float) Math.random()) * 10.0f);
                        this.actor.blendMotion(this.this$0.motionNames[this.myCurrentMotion], 1.0f, 0.0f, Math.min(0.5f, this.myCurrentMotionLength - 0.05f), 0.0f, 1.0f, 0);
                    }
                }
                if (this.this$0.currentMotion < 0 || this.this$0.currentMotion == this.myCurrentMotion || this.this$0.currentMotion >= 4) {
                    return;
                }
                this.myCurrentMotion = this.this$0.currentMotion;
                this.myCurrentMotionLength = this.actor.getMotionLength(this.this$0.motionNames[this.myCurrentMotion]);
                this.myCurrentMotionTimeRemaining = this.myCurrentMotionLength + (((float) Math.random()) * 10.0f);
                this.actor.blendMotion(this.this$0.motionNames[this.myCurrentMotion], 1.0f, 0.0f, Math.min(0.5f, this.myCurrentMotionLength - 0.05f), 0.0f, 1.0f, 0);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void delete() {
            if (this.actor != null) {
                this.actor.stopMotion();
                this.actor = null;
            }
        }
    }

    private void initialize() {
        try {
            if (!this.targetBSPFound) {
                this.targetBSPFound = findTargetBSPObject();
            }
            if (!this.targetBSPFound) {
                this.initialized = true;
                return;
            }
            this.targetBSPLoaded = this.targetBSP.isLoaded();
            if (this.targetBSPLoaded) {
                this.initialized = true;
                this.motionNames = new String[4];
                this.motionNames[0] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/exit").toString());
                this.motionNames[1] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/enter").toString());
                this.motionNames[2] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/idle1").toString());
                this.motionNames[3] = statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Motions/idle2").toString());
                this.numComponents = statics.mapScript.getScriptChildCount(new StringBuffer().append(this.mapScriptHeader).append("/Parts").toString());
                this.components = new TBAYPART[this.numComponents];
                for (int i = 0; i < this.numComponents; i++) {
                    this.components[i] = new TBAYPART(this, this.targetBSP, statics.mapScript.getScriptSetting(new StringBuffer().append(this.mapScriptHeader).append("/Parts").toString(), i));
                }
                this.targetBSP = null;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public repairBay(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        I_Shield i_Shield = this.shield;
        this.shield.s_shieldHp = 1000.0f;
        i_Shield.s_maxShieldHp = 1000.0f;
        this.mobile = false;
        this.shield.s_shieldRecharge = 10.0f;
        this.collisionMask = 2;
        this.shipLeavingOffset = new XYZ_Vector(10.0f, 0.0f, 10.0f);
        this.shipBayPosOffset = new XYZ_Vector(0.0f, 5.0f, 0.0f);
        this.shipBayRotation = new XYZ_Vector(0.0f, 200.0f, 0.0f);
        this.camBayPosOffset = new XYZ_Vector(-15.0f, 30.0f, -15.0f);
        this.currentCamOffset = new XYZ_Vector();
        this.oldCamOffset = new XYZ_Vector();
        this.initialized = false;
        this.targetBSPLoaded = false;
        this.targetBSPFound = false;
    }

    @Override // dark.object
    public void update() {
        if (!this.initialized) {
            initialize();
        }
        switch (this.state) {
            case 0:
                if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) < 140.0f) {
                    this.state = 1;
                    this.currentCamOffset.setTo(statics.parent.Camera.defaultOffsets);
                    this.oldCamOffset.setTo(this.currentCamOffset);
                    statics.parent.currentBay = this;
                    statics.parent.upgrading = true;
                    statics.parent.incStat(6);
                }
                break;
            case 1:
                suckin();
                break;
            case 2:
                updateParts(0);
                statics.parent.Camera.setCamDefaultOffsets(this.oldCamOffset);
                MathMethods.AddScaledDifference(this.currentCamOffset, this.oldCamOffset, statics.timingTick, this.currentCamOffset);
                statics.parent.Camera.setCamOffsets(this.currentCamOffset);
                statics.parent.Ship.isHit = true;
                statics.parent.playerControl = false;
                statics.parent.Ship.setVel = 0.0f;
                MathMethods.VectorSum(this.position, this.shipLeavingOffset, this.cPosition);
                this.cPosition.y = statics.playHeight;
                MathMethods.VectorDifference(this.cPosition, statics.parent.Ship.position, this.scratch1);
                MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 10.0f * statics.timingTick, statics.parent.Ship.velVector);
                statics.parent.Ship.velVector.y = 0.0f;
                MathMethods.AddScaledDifference(statics.parent.Ship.position, this.cPosition, 2.0f * statics.timingTick, statics.parent.Ship.position);
                statics.parent.Ship.desiredHeading = statics.parent.Ship.headingTo(this.cPosition);
                if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.cPosition) < 1.0f) {
                    this.state = 0;
                    statics.parent.Ship.position.y = statics.playHeight;
                    statics.parent.playerControl = true;
                    statics.parent.Camera.setCamDefaultOffsets(this.oldCamOffset);
                }
                break;
            default:
                this.state = 0;
                statics.parent.playerControl = true;
                break;
        }
    }

    public void updateParts(int i) {
        this.currentMotion = i;
        if (this.currentMotion != 1 && this.currentMotion != 0) {
            this.currentMotion = -1;
        }
        for (int i2 = this.numComponents - 1; i2 >= 0; i2--) {
            this.components[i2].update();
        }
    }

    private boolean findTargetBSPObject() {
        if (this.bspLink == 0) {
            return false;
        }
        try {
            int size = statics.parent.BSPList.size();
            for (int i = 0; i < size; i++) {
                object objectVar = (object) statics.parent.BSPList.elementAt(i);
                if (objectVar.trigLink == this.bspLink) {
                    this.targetBSP = objectVar.container;
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override // dark.object
    public void destruct() {
        super.destruct();
        statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, this.setVel);
    }

    public void suckin() {
        if (this.state != 1) {
            if (this.state == 2) {
                updateParts(2);
                return;
            }
            return;
        }
        updateParts(1);
        MathMethods.AddScaledDifference(this.currentCamOffset, this.camBayPosOffset, statics.timingTick, this.currentCamOffset);
        statics.parent.Camera.setCamOffsets(this.currentCamOffset);
        statics.parent.Ship.isHit = true;
        statics.parent.playerControl = false;
        statics.parent.Ship.setVel = 0.0f;
        MathMethods.VectorSum(this.position, this.shipBayPosOffset, this.cPosition);
        MathMethods.VectorDifference(this.cPosition, statics.parent.Ship.position, this.scratch1);
        MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 10.0f * statics.timingTick, statics.parent.Ship.velVector);
        statics.parent.Ship.velVector.y = 0.0f;
        MathMethods.AddScaledDifference(statics.parent.Ship.position, this.cPosition, 2.0f * statics.timingTick, statics.parent.Ship.position);
        float fSquaredDistanceBetweenXZ = MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.cPosition);
        if (fSquaredDistanceBetweenXZ > 10.0f) {
            statics.parent.Ship.desiredHeading = statics.parent.Ship.headingTo(this.cPosition);
        } else {
            statics.parent.Ship.desiredHeading = this.shipBayRotation.y;
        }
        if (fSquaredDistanceBetweenXZ >= 1.0f || MathMethods.SquaredDistanceBetweenXZ(this.currentCamOffset, this.camBayPosOffset) >= 1.0f) {
            return;
        }
        this.state = 2;
        statics.parent.Camera.setCamDefaultOffsets(this.currentCamOffset);
    }

    @Override // dark.object
    public void delete() {
        for (int i = this.numComponents - 1; i >= 0; i--) {
            if (this.components[i] != null) {
                this.components[i].delete();
            }
            this.components[i] = null;
        }
        this.targetBSP = null;
        super.delete();
    }
}
