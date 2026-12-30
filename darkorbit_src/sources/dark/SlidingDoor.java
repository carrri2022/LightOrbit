package dark;

import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;
import wildtangent.webdriver.WTAudioClip;
import wildtangent.webdriver.WTGroup;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/SlidingDoor.class */
public class SlidingDoor extends object {
    private XYZ_Vector defaultPos;
    private XYZ_Vector hiddenPos;
    String sSoundHeader;
    private WTAudioClip acSound;
    private XYZ_Vector currentRotations;
    private XYZ_Vector defaultRotations;
    private XYZ_Vector altRotations;
    private float fRotationSpeed;
    private boolean bRotated;
    private boolean bMoved;
    private boolean initialized;
    private boolean showing;

    public void setState(boolean z) {
        this.showing = z;
        if (this.initialized) {
            return;
        }
        if (z) {
            this.position.setTo(this.defaultPos);
            if (this.fRotationSpeed != 0.0f) {
                this.currentRotations.setTo(this.defaultRotations);
            }
        } else {
            this.position.setTo(this.hiddenPos);
            if (this.fRotationSpeed != 0.0f) {
                this.currentRotations.setTo(this.altRotations);
            }
        }
        if (this.bIsBSP) {
            this.container.setPosition(this.position.x, this.position.y, this.position.z);
        } else {
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
        if (this.fRotationSpeed == 0.0f && this.bIsBSP) {
            return;
        }
        this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, this.currentRotations.x);
        this.container.setRotation(0.0f, 1.0f, 0.0f, this.currentRotations.y);
        this.container.setRotation(0.0f, 0.0f, 1.0f, this.currentRotations.z);
    }

    public void setState() {
        setState(!this.showing);
    }

    public SlidingDoor(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        super(xYZ_Vector, xYZ_Vector2.y);
        this.bUseGroup = false;
        this.mobile = false;
        this.solid = true;
        this.defaultPos = new XYZ_Vector(xYZ_Vector);
        this.hiddenPos = new XYZ_Vector(xYZ_Vector);
        this.currentRotations = new XYZ_Vector(xYZ_Vector2);
        this.defaultRotations = new XYZ_Vector(xYZ_Vector2);
        this.altRotations = new XYZ_Vector(xYZ_Vector2);
        this.fRotationSpeed = 0.0f;
        this.showing = true;
        this.initialized = false;
        this.name = "Standard Sliding Door";
        this.collisionMask = 2;
        this.team = 3;
        this.collisionCheckMask = 0;
        this.hp = 9700.0f;
        this.updateable = true;
        this.setVel = -1.0f;
        this.bIsBSP = false;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("slidingdoor objGroup");
        this.container.setCollisionMask(this.collisionMask);
    }

    public SlidingDoor(WTGroup wTGroup, XYZ_Vector xYZ_Vector, boolean z) {
        try {
            this.mobile = false;
            this.solid = true;
            this.defaultPos = new XYZ_Vector();
            this.hiddenPos = new XYZ_Vector();
            this.showing = z;
            this.initialized = false;
            this.name = "BSP Sliding Door";
            this.bUseGroup = false;
            this.currentRotations = new XYZ_Vector();
            this.defaultRotations = new XYZ_Vector();
            this.altRotations = new XYZ_Vector();
            this.team = 3;
            this.collisionMask = 1;
            this.collisionCheckMask = 0;
            if (this.container != null) {
                statics.alert("HEY! evil sliding door!");
            }
            this.container = wTGroup;
            this.container.setCollisionMask(this.collisionMask);
            this.hp = 9700.0f;
            this.updateable = true;
            this.defaultPos.setTo(this.container.getPosition());
            this.position.setTo(this.defaultPos);
            MathMethods.AddScaled(this.defaultPos, xYZ_Vector, 1.0f, this.hiddenPos);
            this.setVel = -1.0f;
            this.velVector = new XYZ_Vector();
            this.container.setUserData(this);
            this.bIsBSP = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void update() {
        this.bMoved = false;
        this.bRotated = false;
        try {
            if (!this.initialized) {
                setState(this.showing);
                this.initialized = true;
                if (this.setVel <= 0.0f) {
                    setVelocity(5.0f);
                }
            }
            if (this.showing) {
                this.tFloat = MathMethods.VectorSquaredDistance(this.position, this.defaultPos);
                if (this.tFloat > this.setVel * statics.timingTick * this.setVel * statics.timingTick) {
                    MathMethods.AddScaled(this.position, this.velVector, (0.0f - this.setVel) * statics.timingTick, this.position);
                    if (this.bIsBSP) {
                        this.container.setPosition(this.position.x, this.position.y, this.position.z);
                    } else {
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    }
                    this.bMoved = true;
                } else if (this.tFloat > 0.0f) {
                    this.position.setTo(this.defaultPos);
                    if (this.bIsBSP) {
                        this.container.setPosition(this.position.x, this.position.y, this.position.z);
                    } else {
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    }
                    this.bMoved = true;
                }
                if (this.fRotationSpeed != 0.0f) {
                    if (Math.abs(this.defaultRotations.x - this.currentRotations.x) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.x += turnTo(this.currentRotations.x, this.defaultRotations.x) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.x != this.defaultRotations.x) {
                        this.currentRotations.x = this.defaultRotations.x;
                        this.bRotated = true;
                    }
                    if (Math.abs(this.defaultRotations.y - this.currentRotations.y) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.y += turnTo(this.currentRotations.y, this.defaultRotations.y) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.y != this.defaultRotations.y) {
                        this.currentRotations.y = this.defaultRotations.y;
                        this.bRotated = true;
                    }
                    if (Math.abs(this.defaultRotations.z - this.currentRotations.z) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.z += turnTo(this.currentRotations.z, this.defaultRotations.z) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.z != this.defaultRotations.z) {
                        this.currentRotations.z = this.defaultRotations.z;
                        this.bRotated = true;
                    }
                    if (this.bRotated) {
                        this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, this.currentRotations.x);
                        this.container.setRotation(0.0f, 1.0f, 0.0f, this.currentRotations.y);
                        this.container.setRotation(0.0f, 0.0f, 1.0f, this.currentRotations.z);
                    }
                }
            } else {
                this.tFloat = MathMethods.VectorSquaredDistance(this.position, this.hiddenPos);
                if (this.tFloat > this.setVel * statics.timingTick * this.setVel * statics.timingTick) {
                    MathMethods.AddScaled(this.position, this.velVector, this.setVel * statics.timingTick, this.position);
                    if (this.bIsBSP) {
                        this.container.setPosition(this.position.x, this.position.y, this.position.z);
                    } else {
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    }
                    this.bMoved = true;
                } else if (this.tFloat > 0.0f) {
                    this.position.setTo(this.hiddenPos);
                    if (this.bIsBSP) {
                        this.container.setPosition(this.position.x, this.position.y, this.position.z);
                    } else {
                        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    }
                    this.bMoved = true;
                }
                if (this.fRotationSpeed != 0.0f) {
                    if (Math.abs(this.altRotations.x - this.currentRotations.x) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.x += turnTo(this.currentRotations.x, this.altRotations.x) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.x != this.altRotations.x) {
                        this.currentRotations.x = this.altRotations.x;
                        this.bRotated = true;
                    }
                    if (Math.abs(this.altRotations.y - this.currentRotations.y) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.y += turnTo(this.currentRotations.y, this.altRotations.y) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.y != this.altRotations.y) {
                        this.currentRotations.y = this.altRotations.y;
                        this.bRotated = true;
                    }
                    if (Math.abs(this.altRotations.z - this.currentRotations.z) > this.fRotationSpeed * statics.timingTick) {
                        this.currentRotations.z += turnTo(this.currentRotations.z, this.altRotations.z) * statics.timingTick;
                        this.bRotated = true;
                    } else if (this.currentRotations.z != this.altRotations.z) {
                        this.currentRotations.z = this.altRotations.z;
                        this.bRotated = true;
                    }
                    if (this.bRotated) {
                        this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, this.currentRotations.x);
                        this.container.setRotation(0.0f, 1.0f, 0.0f, this.currentRotations.y);
                        this.container.setRotation(0.0f, 0.0f, 1.0f, this.currentRotations.z);
                    }
                }
            }
            if (!statics.parent.sounds.soundEnabled || (!this.bRotated && !this.bMoved)) {
                if (this.acSound != null) {
                    this.acSound.stop();
                    this.acSound = null;
                    this.sSoundHeader = null;
                    return;
                }
                return;
            }
            if (this.sSoundHeader != null) {
                this.acSound = statics.parent.sounds.playSound(this.acSound, this.sSoundHeader, 1);
                if (this.acSound == null) {
                    this.sSoundHeader = null;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if ((i == 0 || i == 2) && this.acSound != null) {
            this.acSound.stop();
            this.acSound = null;
            this.sSoundHeader = null;
        }
    }

    public void setVelocity(float f) {
        try {
            this.setVel = MathMethods.distance3D(this.defaultPos, this.hiddenPos) / f;
            MathMethods.VectorDifference(this.hiddenPos, this.defaultPos, this.velVector);
            this.velVector.Normalize();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setupRotations(XYZ_Vector xYZ_Vector, float f, float f2) {
        if (f == 0.0f || this.fRotationSpeed != 0.0f) {
            return;
        }
        if (this.bIsBSP) {
            this.currentRotations.setTo(0.0f, f2, 0.0f);
        }
        this.defaultRotations.setTo(this.currentRotations);
        MathMethods.VectorSum(this.defaultRotations, xYZ_Vector, this.altRotations);
        this.fRotationSpeed = f;
    }

    @Override // dark.object
    public void delete() {
        if (this.acSound != null) {
            this.acSound.stop();
        }
        this.acSound = null;
        if (this.bIsBSP) {
            if (this.container != null) {
                this.container.setUserData("");
            }
            try {
                this.position.setTo(this.defaultPos);
                this.container.setPosition(this.position.x, this.position.y, this.position.z);
            } catch (Exception e) {
                e.printStackTrace();
            }
            try {
                this.currentRotations.setTo(this.defaultRotations);
                this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, this.currentRotations.x);
                this.container.setRotation(0.0f, 1.0f, 0.0f, this.currentRotations.y);
                this.container.setRotation(0.0f, 0.0f, 1.0f, this.currentRotations.z);
            } catch (Exception e2) {
                e2.printStackTrace();
            }
            this.container = null;
        }
        super.delete();
    }

    public void initDoor(XYZ_Vector xYZ_Vector, boolean z) {
        MathMethods.VectorSum(this.defaultPos, xYZ_Vector, this.hiddenPos);
        this.showing = z;
        this.updateable = true;
    }
}
