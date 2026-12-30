package terrain;

import java.util.Vector;
import util.XYZ_Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTContainer;
import wildtangent.webdriver.WTFile;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTStage;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/scape.class */
public class scape implements WTConstants {
    public TMAPDEF[] ActiveMaps;
    public TLOADINGCALLBACK LoaderCallback;
    public WTGroup gWorld;
    public float scaler;
    public WT wt;
    public WTStage stage;
    protected int cmapobj;
    protected int mmapobj;
    protected int cmappatch;
    protected int mmappatch;
    private XYZ_Vector checkPos;
    private Vector maps;
    private Vector tilesets;
    private WTFile file;
    private XYZ_Vector scratch1;
    private TMAPOBJECT[] mapobjects;
    private TMAPPATCH[] mappatches;

    public void UpdateOffsets() {
        if (this.ActiveMaps[0] != null) {
            this.ActiveMaps[0].offsetX = 0;
            this.ActiveMaps[0].offsetZ = 0;
        }
        if (this.ActiveMaps[1] != null) {
            this.ActiveMaps[1].offsetX = -1;
            this.ActiveMaps[1].offsetZ = 1;
        }
        if (this.ActiveMaps[2] != null) {
            this.ActiveMaps[2].offsetX = 0;
            this.ActiveMaps[2].offsetZ = 1;
        }
        if (this.ActiveMaps[3] != null) {
            this.ActiveMaps[3].offsetX = 1;
            this.ActiveMaps[3].offsetZ = 1;
        }
        if (this.ActiveMaps[4] != null) {
            this.ActiveMaps[4].offsetX = -1;
            this.ActiveMaps[4].offsetZ = 0;
        }
        if (this.ActiveMaps[5] != null) {
            this.ActiveMaps[5].offsetX = 1;
            this.ActiveMaps[5].offsetZ = 0;
        }
        if (this.ActiveMaps[6] != null) {
            this.ActiveMaps[6].offsetX = -1;
            this.ActiveMaps[6].offsetZ = -1;
        }
        if (this.ActiveMaps[7] != null) {
            this.ActiveMaps[7].offsetX = 0;
            this.ActiveMaps[7].offsetZ = -1;
        }
        if (this.ActiveMaps[8] != null) {
            this.ActiveMaps[8].offsetX = 1;
            this.ActiveMaps[8].offsetZ = -1;
        }
    }

    public TMAPDEF GetActiveMap() {
        if (this.maps == null) {
            return null;
        }
        return this.ActiveMaps[0];
    }

    public boolean DeleteMap(TMAPDEF tmapdef) {
        if (this.maps == null || tmapdef == null) {
            return false;
        }
        this.maps.removeElement(tmapdef);
        tmapdef.Destroy();
        for (int i = 0; i < this.ActiveMaps.length - 1; i++) {
            if (this.ActiveMaps[i] == tmapdef) {
                this.ActiveMaps[i] = null;
            }
        }
        return true;
    }

    public void UseMap(int i) {
        if (this.maps == null) {
            return;
        }
        UseMap((TMAPDEF) this.maps.elementAt(i));
    }

    public void UseMap(TMAPDEF tmapdef) {
        if (tmapdef != null) {
            if (!tmapdef.bLoaded) {
                while (!tmapdef.isLoaded()) {
                }
            }
            if (this.ActiveMaps[0] != null) {
                this.ActiveMaps[0].ClearVisList();
            }
            this.ActiveMaps[0] = tmapdef;
            if (tmapdef.N != -1) {
                this.ActiveMaps[2] = (TMAPDEF) this.maps.elementAt(tmapdef.N);
                if (this.ActiveMaps[2].W != -1) {
                    this.ActiveMaps[1] = (TMAPDEF) this.maps.elementAt(this.ActiveMaps[2].W);
                } else {
                    this.ActiveMaps[1] = null;
                }
                if (this.ActiveMaps[2].E != -1) {
                    this.ActiveMaps[3] = (TMAPDEF) this.maps.elementAt(this.ActiveMaps[2].E);
                } else {
                    this.ActiveMaps[3] = null;
                }
            } else {
                this.ActiveMaps[1] = null;
                this.ActiveMaps[2] = null;
                this.ActiveMaps[3] = null;
            }
            if (tmapdef.W != -1) {
                this.ActiveMaps[4] = (TMAPDEF) this.maps.elementAt(tmapdef.W);
            } else {
                this.ActiveMaps[4] = null;
            }
            if (tmapdef.E != -1) {
                this.ActiveMaps[5] = (TMAPDEF) this.maps.elementAt(tmapdef.E);
            } else {
                this.ActiveMaps[5] = null;
            }
            if (tmapdef.S != -1) {
                this.ActiveMaps[7] = (TMAPDEF) this.maps.elementAt(tmapdef.S);
                if (this.ActiveMaps[7].W != -1) {
                    this.ActiveMaps[6] = (TMAPDEF) this.maps.elementAt(this.ActiveMaps[7].W);
                } else {
                    this.ActiveMaps[6] = null;
                }
                if (this.ActiveMaps[7].E != -1) {
                    this.ActiveMaps[8] = (TMAPDEF) this.maps.elementAt(this.ActiveMaps[7].E);
                } else {
                    this.ActiveMaps[8] = null;
                }
            } else {
                this.ActiveMaps[6] = null;
                this.ActiveMaps[7] = null;
                this.ActiveMaps[8] = null;
            }
            UpdateOffsets();
        }
    }

    protected XYZ_Vector AddScaled(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.setTo(xYZ_Vector.x + (xYZ_Vector2.x * f), xYZ_Vector.y + (xYZ_Vector2.y * f), xYZ_Vector.z + (xYZ_Vector2.z * f));
        return xYZ_Vector3;
    }

    public scape(WT wt, WTStage wTStage) {
        this.wt = wt;
        this.stage = wTStage;
        this.gWorld = wt.createGroup();
        this.gWorld.setName("gWorld");
        wTStage.addObject(this.gWorld);
        this.checkPos = new XYZ_Vector();
        this.scratch1 = new XYZ_Vector();
        this.scaler = 250.0f;
        this.ActiveMaps = new TMAPDEF[9];
        this.tilesets = new Vector();
        this.mmappatch = 10;
        this.cmappatch = 10;
        this.cmapobj = 10;
        this.mmapobj = 10;
        this.mapobjects = new TMAPOBJECT[10];
        int i = 9;
        do {
            this.mapobjects[i] = new TMAPOBJECT();
            i--;
        } while (i >= 0);
        this.mappatches = new TMAPPATCH[10];
        int i2 = 9;
        do {
            this.mappatches[i2] = new TMAPPATCH();
            i2--;
        } while (i2 >= 0);
    }

    public int isMapLoaded(TMAPDEF tmapdef) {
        if (tmapdef == null) {
            return -1;
        }
        return tmapdef.isLoaded() ? 1 : 0;
    }

    public int isMapLoaded(int i) {
        TMAPDEF tmapdef;
        if (this.maps == null || i >= this.maps.size() || (tmapdef = (TMAPDEF) this.maps.elementAt(i)) == null) {
            return -1;
        }
        return tmapdef.isLoaded() ? 1 : 0;
    }

    public TTILESET UseTileset(String str) {
        for (int size = this.tilesets.size() - 1; size >= 0; size--) {
            TTILESET ttileset = (TTILESET) this.tilesets.elementAt(size);
            if (ttileset.name.compareTo(str) == 0) {
                ttileset.refCount++;
                return ttileset;
            }
        }
        return null;
    }

    public float SquaredDistanceBetween(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return (float) (Math.pow(xYZ_Vector2.x - xYZ_Vector.x, 2.0d) + Math.pow(xYZ_Vector2.z - xYZ_Vector.z, 2.0d));
    }

    public void Destroy() {
        if (this.wt == null) {
            return;
        }
        CleanGroup(this.gWorld);
        int i = 0;
        do {
            this.ActiveMaps[i] = null;
            i++;
        } while (i < 9);
        this.ActiveMaps = null;
        if (this.maps != null) {
            while (this.maps.size() > 0) {
                ((TMAPDEF) this.maps.firstElement()).Destroy();
                this.maps.removeElementAt(0);
            }
            this.maps.removeAllElements();
        }
        this.mappatches = null;
        this.mapobjects = null;
        this.mmapobj = 0;
        this.mmappatch = 0;
        this.cmappatch = 0;
        this.cmapobj = 0;
        this.maps = null;
        this.stage.removeObject(this.gWorld);
        this.gWorld = null;
        this.LoaderCallback = null;
        this.stage = null;
        this.wt = null;
    }

    public void SetVisDistance(float f) {
        this.scaler = f;
        float f2 = this.ActiveMaps[0].tileSize * this.ActiveMaps[0].tileSize;
        float f3 = f2 + f2;
        float f4 = (f / this.ActiveMaps[0].tileSize) * 1.5f;
        this.ActiveMaps[0].VisDist = f3 * (f4 + f4);
    }

    protected TMAPPATCH getmappatch() {
        if (this.cmappatch == 0) {
            return null;
        }
        TMAPPATCH[] tmappatchArr = this.mappatches;
        int i = this.cmappatch - 1;
        this.cmappatch = i;
        TMAPPATCH tmappatch = tmappatchArr[i];
        this.mappatches[this.cmappatch] = null;
        return tmappatch;
    }

    protected void putmappatch(TMAPPATCH tmappatch) {
        if (this.cmappatch == this.mmappatch) {
            TMAPPATCH[] tmappatchArr = new TMAPPATCH[this.mmappatch * 2];
            System.arraycopy(this.mappatches, 0, tmappatchArr, 0, this.cmappatch);
            this.mmappatch *= 2;
            this.mappatches = tmappatchArr;
        }
        TMAPPATCH[] tmappatchArr2 = this.mappatches;
        int i = this.cmappatch;
        this.cmappatch = i + 1;
        tmappatchArr2[i] = tmappatch;
    }

    public void update(float f, float f2, float f3, float f4, float f5, float f6) {
        this.scratch1.setTo(f4, f5, f6);
        this.checkPos.setTo(f, f2, f3);
        update(this.checkPos, this.scratch1);
    }

    private void update(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        if (this.ActiveMaps[0] == null) {
            return;
        }
        this.ActiveMaps[0].UpdateVisList(xYZ_Vector, xYZ_Vector2, this.scaler);
    }

    public void getNormal(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3, XYZ_Vector xYZ_Vector4) {
        xYZ_Vector.x = ((xYZ_Vector2.y - xYZ_Vector3.y) * (xYZ_Vector2.z - xYZ_Vector4.z)) - ((xYZ_Vector2.z - xYZ_Vector3.z) * (xYZ_Vector2.y - xYZ_Vector4.y));
        xYZ_Vector.y = ((xYZ_Vector2.z - xYZ_Vector3.z) * (xYZ_Vector2.x - xYZ_Vector4.x)) - ((xYZ_Vector2.x - xYZ_Vector3.x) * (xYZ_Vector2.z - xYZ_Vector4.z));
        xYZ_Vector.z = ((xYZ_Vector2.x - xYZ_Vector3.x) * (xYZ_Vector2.y - xYZ_Vector4.y)) - ((xYZ_Vector2.y - xYZ_Vector3.y) * (xYZ_Vector2.x - xYZ_Vector4.x));
        float fSqrt = (float) Math.sqrt((xYZ_Vector.x * xYZ_Vector.x) + (xYZ_Vector.y * xYZ_Vector.y) + (xYZ_Vector.z * xYZ_Vector.z));
        if (fSqrt > 0.0f) {
            xYZ_Vector.x /= fSqrt;
            xYZ_Vector.y /= fSqrt;
            xYZ_Vector.z /= fSqrt;
        }
    }

    float Clamp(float f, float f2, float f3) {
        return f < f2 ? f2 : f > f3 ? f3 : f;
    }

    protected XYZ_Vector VectorDifference(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.setTo(xYZ_Vector.x - xYZ_Vector2.x, xYZ_Vector.y - xYZ_Vector2.y, xYZ_Vector.z - xYZ_Vector2.z);
        return xYZ_Vector3;
    }

    protected void CrossProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        xYZ_Vector3.x = (xYZ_Vector.y * xYZ_Vector2.z) - (xYZ_Vector.z * xYZ_Vector2.y);
        xYZ_Vector3.y = (xYZ_Vector.z * xYZ_Vector2.x) - (xYZ_Vector.x * xYZ_Vector2.z);
        xYZ_Vector3.z = (xYZ_Vector.x * xYZ_Vector2.y) - (xYZ_Vector.y * xYZ_Vector2.x);
    }

    public TMAPOBJECT getmapobj() {
        if (this.cmapobj == 0) {
            return new TMAPOBJECT();
        }
        TMAPOBJECT[] tmapobjectArr = this.mapobjects;
        int i = this.cmapobj - 1;
        this.cmapobj = i;
        TMAPOBJECT tmapobject = tmapobjectArr[i];
        this.mapobjects[this.cmapobj] = null;
        return tmapobject;
    }

    protected void putmapobj(TMAPOBJECT tmapobject) {
        if (this.cmapobj == this.mmapobj) {
            TMAPOBJECT[] tmapobjectArr = new TMAPOBJECT[this.mmapobj * 2];
            System.arraycopy(this.mapobjects, 0, tmapobjectArr, 0, this.cmapobj);
            this.mmapobj *= 2;
            this.mapobjects = tmapobjectArr;
        }
        TMAPOBJECT[] tmapobjectArr2 = this.mapobjects;
        int i = this.cmapobj;
        this.cmapobj = i + 1;
        tmapobjectArr2[i] = tmapobject;
    }

    public int LoadMap(String str) {
        return LoadMap(str, 0);
    }

    public int LoadMap(String str, int i) {
        TMAPDEF tmapdef = new TMAPDEF(this);
        if (this.maps == null) {
            this.maps = new Vector();
        }
        this.maps.addElement(tmapdef);
        if (i != 0) {
            tmapdef.LoadPriority(i);
            tmapdef.readMap(str, 1);
        } else {
            tmapdef.readMap(str, 0);
            while (isMapLoaded(tmapdef) != 1) {
            }
        }
        return this.maps.size() - 1;
    }

    public TTILESET MakeTileset(String str, int i) {
        TTILESET ttilesetUseTileset = UseTileset(str);
        if (ttilesetUseTileset != null) {
            return ttilesetUseTileset;
        }
        TTILESET ttileset = new TTILESET(this.wt, str, i);
        this.tilesets.addElement(ttileset);
        ttileset.refCount++;
        return ttileset;
    }

    public int ReleaseTileset(TTILESET ttileset) {
        if (ttileset == null) {
            return 0;
        }
        this.tilesets.size();
        ttileset.refCount--;
        if (ttileset.refCount > 0) {
            return ttileset.refCount;
        }
        this.tilesets.removeElementAt(this.tilesets.indexOf(ttileset));
        ttileset.delete();
        return 0;
    }

    public TMAPDEF GetMap(int i) {
        if (this.maps != null && i < this.maps.size()) {
            return (TMAPDEF) this.maps.elementAt(i);
        }
        return null;
    }

    float DotProduct(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        return (xYZ_Vector.x * xYZ_Vector2.x) + (xYZ_Vector.y * xYZ_Vector2.y) + (xYZ_Vector.z * xYZ_Vector2.z);
    }

    public final void CleanGroup(WTGroup wTGroup) {
        if (wTGroup == null) {
            return;
        }
        wTGroup.setUserData("");
        wTGroup.detach();
        while (wTGroup.getChildCount() > 0) {
            WTGroup childByIndex = wTGroup.getChildByIndex(0);
            childByIndex.setUserData("");
            switch (childByIndex.getObjectType()) {
                case 54:
                    CleanGroup(childByIndex);
                    wTGroup.removeObject(childByIndex);
                    break;
                case 86:
                    wTGroup.removeObject((WTCamera) childByIndex);
                    break;
                case 150:
                    wTGroup.removeObject((WTLight) childByIndex);
                    break;
                case 262198:
                    wTGroup.removeObject((WTActor) childByIndex);
                    break;
                default:
                    wTGroup.removeObject((WTContainer) childByIndex);
                    break;
            }
        }
    }
}
