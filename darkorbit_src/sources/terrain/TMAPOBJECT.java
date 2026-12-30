package terrain;

import dark.object;
import util.XYZ_Vector;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTOnLoadEvent;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPOBJECT.class */
public class TMAPOBJECT implements WTOnLoadEvent, WTConstants {
    public WTGroup Frame;
    public WTModel Mesh;
    public object objRef;
    public TMAPDEF ParentMap;
    public TMAPPATCH ParentPatch;
    public TVISIBLECALLBACK visCallback;
    public TMAPOBJECTDELETECALLBACK delCallback;
    public int iListIndex;
    public int Id;
    public String name;
    public int Type;
    public int SubType;
    public float sPower;
    public int rColor;
    public int gColor;
    public int bColor;
    public int aColor;
    public int rAmb;
    public int gAmb;
    public int bAmb;
    public int rSpec;
    public int gSpec;
    public int bSpec;
    protected int[] parts;
    protected int[] textures;
    protected int[] datanames;
    protected int[] datatypes;
    protected int tCount;
    protected int dCount;
    protected String[] datavalues;
    protected int meshId;
    public int CollisionMask;
    public boolean materialOverride;
    public boolean colorOverride;
    public XYZ_Vector Position = new XYZ_Vector();
    public XYZ_Vector Rotation = new XYZ_Vector();
    public XYZ_Vector Scaling = new XYZ_Vector();
    public XYZ_Vector BBoxMin = new XYZ_Vector();
    public XYZ_Vector BBoxMax = new XYZ_Vector();

    public void onLoadComplete(WTObject wTObject) {
    }

    public String GetTexturePart(int i) {
        try {
            return this.ParentMap.partList[this.parts[i]];
        } catch (Exception unused) {
            return "";
        }
    }

    public int GetTextureIndex(int i) {
        try {
            return this.textures[i];
        } catch (Exception unused) {
            return -1;
        }
    }

    public String GetMeshFile() {
        try {
            return this.ParentMap.meshList[this.meshId];
        } catch (Exception unused) {
            return "";
        }
    }

    public String GetTextureName(int i) {
        try {
            return this.ParentMap.textureList[this.textures[i]];
        } catch (Exception unused) {
            return "";
        }
    }

    public int GetDataType(int i) {
        try {
            return this.datatypes[i];
        } catch (Exception unused) {
            return -1;
        }
    }

    public String GetDataName(int i) {
        try {
            return this.ParentMap.dataList[this.datanames[i]];
        } catch (Exception unused) {
            return "";
        }
    }

    public int GetTextureCount() {
        return this.tCount;
    }

    public int GetDataCount() {
        return this.dCount;
    }

    public void init(TMAPDEF tmapdef) {
        this.ParentMap = tmapdef;
        this.SubType = 0;
        this.Type = 0;
        this.Id = 0;
        this.sPower = 0.0f;
        this.aColor = 0;
        this.bColor = 0;
        this.gColor = 0;
        this.rColor = 0;
        this.bAmb = 0;
        this.gAmb = 0;
        this.rAmb = 0;
        this.bSpec = 0;
        this.gSpec = 0;
        this.rSpec = 0;
        this.CollisionMask = 0;
        this.colorOverride = false;
        this.materialOverride = false;
        this.Position.setTo(0.0f, 0.0f, 0.0f);
        this.Rotation.setTo(0.0f, 0.0f, 0.0f);
        this.Scaling.setTo(1.0f, 1.0f, 1.0f);
        this.BBoxMin.setTo(0.0f, 0.0f, 0.0f);
        this.BBoxMax.setTo(0.0f, 0.0f, 0.0f);
    }

    public void delete() {
        try {
            if (this.delCallback != null) {
                this.delCallback.ObjectDelete(this);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (this.iListIndex >= 0 && this.ParentMap != null) {
            if (this.ParentPatch == null) {
                this.ParentMap.RemoveObject(this.iListIndex);
                this.ParentMap.Parent.putmapobj(this);
            } else {
                this.ParentPatch.RemoveObject(this.iListIndex);
                this.ParentMap.Parent.putmapobj(this);
            }
        }
        this.iListIndex = -1;
        this.ParentMap = null;
        this.ParentPatch = null;
        this.Frame = null;
        this.Mesh = null;
        this.objRef = null;
        this.delCallback = null;
        this.visCallback = null;
    }

    public String GetDataValue(int i) {
        try {
            return this.datavalues[i];
        } catch (Exception unused) {
            return "";
        }
    }
}
