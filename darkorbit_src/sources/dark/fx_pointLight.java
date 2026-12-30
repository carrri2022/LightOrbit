package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTLight;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_pointLight.class */
public class fx_pointLight extends object implements WTConstants {
    WTLight lightRadius;
    private float r;
    private float g;
    private float b;
    private float fade;
    private float oR;
    private float oG;
    private float oB;
    private boolean enabled;
    private ArrayList parentStack;
    boolean bKOZ;

    public fx_pointLight(ArrayList arrayList, XYZ_Vector xYZ_Vector, int i, int i2, int i3, float f) {
        this(arrayList);
        this.position.setTo(xYZ_Vector);
        this.respawnPoint.setTo(xYZ_Vector);
        float f2 = i;
        this.r = f2;
        this.oR = f2;
        float f3 = i2;
        this.g = f3;
        this.oG = f3;
        float f4 = i3;
        this.b = f4;
        this.oB = f4;
        this.fade = f;
    }

    public fx_pointLight(ArrayList arrayList) {
        this.parentStack = arrayList;
        this.name = "fx_PointLight";
        this.lightRadius = statics.parent.Wt.createLight(5);
        this.lightRadius.setName("point light");
        this.bUseGroup = false;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("Pointlight objGroup");
        this.container.addObject(this.lightRadius);
        this.collisionMask = 0;
        this.collisionCheckType = 0;
        this.container.setCollisionMask(this.collisionMask);
        this.lightRadius.setLinearAttenuation(0.1f);
        this.lightRadius.setConstantAttenuation(0.01f);
        this.lightRadius.setQuadraticAttenuation(0.005f);
        this.lightRadius.setColor((int) this.r, (int) this.g, (int) this.b);
        this.lightRadius.setRange(50.0f);
        this.enabled = true;
    }

    public void flick(boolean z) {
        this.enabled = z;
        if (this.enabled) {
            this.fade = 300.0f;
        } else {
            this.fade = -300.0f;
        }
    }

    public void flick() {
        flick(!this.enabled);
    }

    @Override // dark.object
    public void update() {
        if (this.fade != 0.0f) {
            this.r += this.fade * (this.oR / 255.0f) * statics.timingTick;
            this.g += this.fade * (this.oR / 255.0f) * statics.timingTick;
            this.b += this.fade * (this.oR / 255.0f) * statics.timingTick;
            this.r = MathMethods.Clamp(this.r, 0.0f, this.oR);
            this.g = MathMethods.Clamp(this.g, 0.0f, this.oG);
            this.b = MathMethods.Clamp(this.b, 0.0f, this.oB);
            this.lightRadius.setColor((int) this.r, (int) this.g, (int) this.b);
            if (this.bKOZ && this.r + this.g + this.b == 0.0f && this.fade != 0.0f) {
                this.killme = true;
            }
        }
    }

    @Override // dark.object
    public void destruct() {
        try {
            if (this.parentStack == null) {
                super.destruct();
            } else {
                statics.parent.gGlobalNonColl.removeObject(this.container);
                this.parentStack.push(this);
            }
        } catch (Exception unused) {
        }
    }

    public void init(XYZ_Vector xYZ_Vector, int i, int i2, int i3, float f) {
        this.position.setTo(xYZ_Vector);
        float f2 = i;
        this.r = f2;
        this.oR = f2;
        float f3 = i2;
        this.g = f3;
        this.oG = f3;
        float f4 = i3;
        this.b = f4;
        this.oB = f4;
        this.fade = f;
        if (this.fade > 0.0f) {
            this.fade *= -1.0f;
        }
        if (this.fade == 0.0f) {
            this.fade = -100.0f;
        }
        this.isdead = false;
        this.deleteMe = false;
        this.killme = false;
        this.bKOZ = true;
        statics.parent.gGlobalNonColl.addObject(this.container);
        this.container.setPosition(this.position.x, this.position.y, this.position.z);
        this.lightRadius.setColor((int) this.r, (int) this.g, (int) this.b);
    }

    @Override // dark.object
    public void delete() {
        try {
            if (this.container != null && this.lightRadius != null) {
                this.container.removeObject(this.lightRadius);
                this.lightRadius = null;
                this.container = null;
            }
            super.delete();
        } catch (Exception unused) {
        }
    }
}
