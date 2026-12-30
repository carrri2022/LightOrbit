package dark;

import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_Contrail.class */
public class fx_Contrail {
    private int LENGTH;
    private WTModel thePatch;
    private WTGroup theGroup;
    private float textureoffset;
    private XYZ_Vector[] historic_pos;
    private float[] historic_dir;
    private ArrayList parentStack;
    private float x = 2.0f;
    private XYZ_Vector scratch1 = new XYZ_Vector();

    public void release() {
        statics.parent.gGlobalNonColl.removeObject(this.theGroup);
        if (this.parentStack != null) {
            this.parentStack.push(this);
            return;
        }
        this.theGroup.detach();
        this.theGroup = null;
        this.thePatch = null;
    }

    public fx_Contrail(ArrayList arrayList, WT wt) {
        this.LENGTH = 5;
        this.LENGTH = statics.iContrails;
        this.parentStack = arrayList;
        this.historic_dir = new float[this.LENGTH];
        this.historic_pos = new XYZ_Vector[this.LENGTH];
        for (int i = 0; i < this.LENGTH; i++) {
            this.historic_pos[i] = new XYZ_Vector();
        }
        this.thePatch = wt.createPatch(2, this.LENGTH, this.x, 0.1f, (-0.5f) * this.x, 0.5f);
        this.theGroup = wt.createGroup();
        this.theGroup.attach(this.thePatch);
        this.theGroup.setName("fx_contrailGRP");
        this.thePatch.setName("fx_contrailPATCH");
        this.thePatch.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        this.thePatch.setTexture(statics.parent.common.getb_contrailBitmap());
    }

    public void update(XYZ_Vector xYZ_Vector, float f) {
        for (int i = this.LENGTH - 1; i > 0; i--) {
            this.historic_pos[i].setTo(this.historic_pos[i - 1]);
            this.historic_dir[i] = this.historic_dir[i - 1];
        }
        this.historic_dir[0] = f;
        this.historic_pos[0].setTo(xYZ_Vector);
        this.theGroup.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        for (int i2 = this.LENGTH - 1; i2 >= 0; i2--) {
            this.scratch1.setTo((this.historic_pos[i2].x - xYZ_Vector.x) - trig.cos(this.historic_dir[i2]), this.historic_pos[i2].y - xYZ_Vector.y, (this.historic_pos[i2].z - xYZ_Vector.z) + trig.sin(this.historic_dir[i2]));
            this.thePatch.setPatchPtPos(0, i2, this.scratch1.x, this.scratch1.y, this.scratch1.z);
            this.scratch1.setTo((this.historic_pos[i2].x - xYZ_Vector.x) + trig.cos(this.historic_dir[i2]), this.historic_pos[i2].y - xYZ_Vector.y, (this.historic_pos[i2].z - xYZ_Vector.z) - trig.sin(this.historic_dir[i2]));
            this.thePatch.setPatchPtPos(1, i2, this.scratch1.x, this.scratch1.y, this.scratch1.z);
        }
        this.textureoffset += 0.25f;
        if (this.textureoffset >= 1.0f) {
            this.textureoffset = 0.0f;
        }
        this.thePatch.setPatchAreaUV(0, 0, 1, this.LENGTH, this.textureoffset, 0.0f, this.textureoffset + 0.25f, 1.0f);
    }

    public void init(XYZ_Vector xYZ_Vector, float f) {
        for (int i = 0; i < this.LENGTH; i++) {
            this.historic_pos[i].setTo(xYZ_Vector);
            this.historic_dir[i] = f;
        }
        statics.parent.gGlobalNonColl.addObject(this.theGroup);
        update(xYZ_Vector, f);
    }

    public void delete() {
        if (statics.parent.gGlobalNonColl != null) {
            statics.parent.gGlobalNonColl.removeObject(this.theGroup);
        }
        this.theGroup.detach();
        this.theGroup = null;
        this.thePatch = null;
    }
}
