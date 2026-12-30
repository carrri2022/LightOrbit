package terrain;

import util.XYZ_Vector;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPPATCH.class */
public class TMAPPATCH {
    public TMAPDEF Parent;
    public WTModel mesh;
    public WTGroup frame;
    public WTGroup meshFrame;
    public TMAPOBJECT[] ObjectList;
    public XYZ_Vector Position = new XYZ_Vector();
    public int id;
    public int index;
    public byte patchState;
    public int ObjCount;
    public int MaxObjCount;
    public int North;
    public int East;
    public int South;
    public int West;
    public boolean Hidden;
    public boolean Visible;
    public float x1;
    public float z1;
    public float x2;
    public float z2;
    public TTILENODE[] tilerefs;

    public int AddObject(TMAPOBJECT tmapobject) {
        if (this.MaxObjCount <= 0) {
            this.MaxObjCount = 10;
            this.ObjectList = new TMAPOBJECT[10];
            tmapobject.iListIndex = 0;
            this.ObjectList[0] = tmapobject;
            if (this.frame != null) {
                if (tmapobject.visCallback != null) {
                    tmapobject.visCallback.ChangeVisibleState(this, tmapobject, 3);
                } else {
                    this.frame.addObject(tmapobject.Frame);
                }
            }
            this.ObjCount = 1;
            tmapobject.ParentPatch = this;
            return this.ObjCount;
        }
        if (this.ObjCount >= this.MaxObjCount) {
            this.MaxObjCount *= 2;
            TMAPOBJECT[] tmapobjectArr = new TMAPOBJECT[this.MaxObjCount];
            System.arraycopy(this.ObjectList, 0, tmapobjectArr, 0, this.ObjCount);
            this.ObjectList = tmapobjectArr;
        }
        tmapobject.iListIndex = this.ObjCount;
        TMAPOBJECT[] tmapobjectArr2 = this.ObjectList;
        int i = this.ObjCount;
        this.ObjCount = i + 1;
        tmapobjectArr2[i] = tmapobject;
        if (this.frame != null) {
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(this, tmapobject, 3);
            } else {
                this.frame.addObject(tmapobject.Frame);
            }
        }
        tmapobject.ParentPatch = this;
        return this.ObjCount;
    }

    public boolean InPatch(XYZ_Vector xYZ_Vector) {
        return xYZ_Vector.x >= this.x1 && xYZ_Vector.z >= this.z1 && xYZ_Vector.x < this.x2 && xYZ_Vector.z < this.z2;
    }

    public TMAPOBJECT RemoveObject(int i) {
        if (i >= this.ObjCount) {
            return null;
        }
        TMAPOBJECT tmapobject = this.ObjectList[i];
        tmapobject.iListIndex = -1;
        if (this.frame != null) {
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(this, tmapobject, 2);
            } else if (tmapobject.Frame != null) {
                this.frame.removeObject(tmapobject.Frame);
            }
        }
        TMAPOBJECT[] tmapobjectArr = this.ObjectList;
        TMAPOBJECT[] tmapobjectArr2 = this.ObjectList;
        int i2 = this.ObjCount - 1;
        this.ObjCount = i2;
        tmapobjectArr[i] = tmapobjectArr2[i2];
        this.ObjectList[i].iListIndex = i;
        this.ObjectList[this.ObjCount] = null;
        tmapobject.ParentPatch = null;
        return tmapobject;
    }

    public void init(int i, float f, float f2, TMAPDEF tmapdef) {
        this.Parent = tmapdef;
        this.id = i;
        this.x1 = f * this.Parent.tileSize;
        this.z1 = f2 * this.Parent.tileSize;
        this.x2 = (f + 1.0f) * this.Parent.tileSize;
        this.z2 = (f2 + 1.0f) * this.Parent.tileSize;
        this.South = -1;
        this.West = -1;
        this.East = -1;
        this.North = -1;
        this.Hidden = false;
        this.patchState = (byte) -1;
        this.index = -1;
        this.frame = null;
        this.mesh = null;
        this.Visible = false;
        this.tilerefs = new TTILENODE[this.Parent.patchSize * this.Parent.patchSize];
    }

    public void delete() {
        this.mesh = null;
        this.meshFrame = null;
        this.frame = null;
        if (this.ObjectList != null) {
            for (int length = this.ObjectList.length - 1; length >= 0; length--) {
                this.ObjectList[length] = null;
            }
        }
        this.tilerefs = null;
        this.ObjCount = 0;
    }
}
