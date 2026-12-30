package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/decoration.class */
public class decoration extends object {
    float range;
    boolean b_inworld;
    XYZ_Vector rotations;
    boolean b_LightsDisabled;
    linkList triggersList;
    private float fLightingDelay;

    public decoration(String str, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        super(xYZ_Vector, xYZ_Vector2.y, false);
        this.fLightingDelay = 5.0f;
        this.rotations = new XYZ_Vector(xYZ_Vector2);
        this.name = str;
        this.team = 3;
        this.collisionMask = 2;
        this.bUseGroup = false;
        this.b_LightsDisabled = false;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setCollisionMask(this.collisionMask);
        this.container.setName("decoration objGroup");
        this.collisionCheckMask = 0;
        this.collisionCheckType = 2;
        this.b_inworld = false;
        this.mobile = false;
        if (this.useItems) {
            I_Hull i_Hull = this.hull;
            this.hull.h_maxHp = 1000.0f;
            i_Hull.h_hp = 1000.0f;
        } else {
            this.hp = 1000.0f;
        }
        this.range = 0.0f;
        this.heading = this.rotations.y;
    }

    public void disableLightsAfterGeneration() {
        if (this.b_LightsDisabled || this.tBSPRef == null || !this.tBSPRef.isLoadedWithChildren()) {
            return;
        }
        WTGroup objectByName = this.tBSPRef.getObjectByName("Default");
        try {
            int childCount = objectByName.getChildCount();
            for (int i = 0; i < childCount; i++) {
                WTLight childByIndex = objectByName.getChildByIndex(i);
                switch (childByIndex.getObjectType()) {
                    case 150:
                        WTLight wTLight = childByIndex;
                        wTLight.setCollisionMask(0);
                        if (!wTLight.getName().startsWith("On")) {
                            wTLight.setVisible(false);
                        }
                        break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.b_LightsDisabled = true;
        this.tBSPRef = null;
    }

    @Override // dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 1 || i == 3) {
            this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, this.rotations.x);
            this.container.setRotation(0.0f, 1.0f, 0.0f, this.rotations.y);
            this.container.setRotation(0.0f, 0.0f, 1.0f, this.rotations.z);
        }
    }

    @Override // dark.object
    public void update() {
        if (this.isPositioned) {
            return;
        }
        this.isPositioned = true;
        if (this.bIsBSP) {
            this.container.setPosition(this.position.x, this.position.y, this.position.z);
        } else {
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
        this.container.setOrientation(1.0f, 0.0f, 0.0f, this.rotations.x);
        this.container.setRotation(0.0f, 1.0f, 0.0f, this.rotations.y);
        this.container.setRotation(0.0f, 0.0f, 1.0f, this.rotations.z);
        this.collisionMask = 1;
        this.container.setCollisionMask(this.collisionMask);
        this.collisionCheckMask = 0;
        this.collisionCheckType = 2;
        this.updateable = false;
    }

    public void setPosOr() {
        if (this.isPositioned) {
            return;
        }
        this.isPositioned = true;
        if (this.bIsBSP) {
            this.container.setPosition(this.position.x, this.position.y, this.position.z);
        } else {
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
        this.container.setOrientation(1.0f, 0.0f, 0.0f, this.rotations.x);
        this.container.setRotation(0.0f, 1.0f, 0.0f, this.rotations.y);
        this.container.setRotation(0.0f, 0.0f, 1.0f, this.rotations.z);
        this.collisionMask = 1;
        this.container.setCollisionMask(this.collisionMask);
        this.collisionCheckMask = 0;
        this.collisionCheckType = 2;
    }

    @Override // dark.object
    public void destruct() {
        super.destruct();
    }

    @Override // dark.object
    public void delete() {
        if (this.triggersList != null) {
            this.triggersList.delete();
        }
        this.triggersList = null;
        super.delete();
    }

    public void reInit(String str, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        try {
            this.rotations.setTo(xYZ_Vector2);
            this.name = str;
            this.respawnPoint.setTo(xYZ_Vector);
            this.isPositioned = false;
            this.scratch1.Reset();
            this.nVelocity.Reset();
            this.cNormal.Reset();
            this.cPosition.Reset();
            this.position.setTo(xYZ_Vector);
            this.velVector.Reset();
            this.heading = this.rotations.y;
            this.setVel = 0.0f;
            this.timeToLive = -1.0f;
            this.isdead = false;
            this.killme = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
