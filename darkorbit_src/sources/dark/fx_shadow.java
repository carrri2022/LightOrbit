package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_shadow.class */
public class fx_shadow {
    private WTGroup shadowGroup;
    private WTModel shadowPatch = statics.parent.Wt.createPatch(4, 4, 1.0f, 1.0f, 0.0f, 0.0f, false);
    private float lastez;
    private float lastex;
    private ArrayList parentStack;
    private float ex;
    private float ez;
    private float du;
    private float dv;
    private float px;
    private float py;
    private float pz;
    private int s;
    private int t;
    private boolean bActive;

    public fx_shadow(ArrayList arrayList) {
        this.parentStack = arrayList;
        this.shadowPatch.setName("shadowPatch");
        this.shadowPatch.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        this.shadowPatch.setTexture(statics.parent.common.b_shadowBitmap);
        this.shadowGroup = statics.parent.Wt.createGroup();
        this.shadowGroup.setName("shadowGroup");
        this.shadowGroup.attach(this.shadowPatch);
    }

    public void releaseShadow() {
        stopShadow();
        if (this.parentStack != null) {
            this.parentStack.push(this);
        } else {
            delete();
        }
    }

    void stopShadow() {
        if (this.shadowGroup != null) {
            statics.parent.gGlobalNonColl.removeObject(this.shadowGroup);
        }
        this.bActive = false;
    }

    void startShadow() {
        this.bActive = true;
        statics.parent.gGlobalNonColl.addObject(this.shadowGroup);
    }

    public void delete() {
        if (this.shadowGroup != null) {
            statics.parent.gGlobalNonColl.removeObject(this.shadowGroup);
            this.shadowGroup.detach();
            this.shadowGroup = null;
            this.bActive = false;
        }
        this.shadowPatch.removeTexture();
        this.shadowPatch = null;
        this.parentStack = null;
    }

    void doShadow(XYZ_Vector xYZ_Vector) {
        if (this.bActive) {
            this.ex = ((int) (xYZ_Vector.x / statics.faceWidth)) * statics.faceWidth;
            this.ez = ((int) (xYZ_Vector.z / statics.faceWidth)) * statics.faceWidth;
            this.du = 1.0f - ((xYZ_Vector.x - this.ex) / (statics.faceWidth * 3.0f));
            this.dv = (xYZ_Vector.z - this.ez) / (statics.faceWidth * 3.0f);
            this.du += 0.15f;
            this.dv -= 0.15f;
            if (this.lastex != this.ex || this.lastez != this.ez) {
                this.shadowGroup.setPosition(xYZ_Vector.x, 0.0f, xYZ_Vector.z);
                this.lastex = this.ex;
                this.lastez = this.ez;
                this.t = 0;
                while (this.t < 4) {
                    this.px = this.ex - statics.faceWidth;
                    this.pz = this.ez + (statics.faceWidth * (2 - this.t));
                    this.s = 0;
                    while (this.s < 4) {
                        this.py = statics.amap.GetHeight(this.px, this.pz);
                        this.shadowPatch.setPatchPtPos(this.s, this.t, this.px - xYZ_Vector.x, this.py + 0.1f, this.pz - xYZ_Vector.z);
                        this.px += statics.faceWidth;
                        this.s++;
                    }
                    this.t++;
                }
            }
            this.shadowPatch.setPatchAreaUV(0, 0, 4, 4, this.du, this.dv, 1.0f + this.du, 1.0f + this.dv);
        }
    }
}
