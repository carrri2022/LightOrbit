package terrain;

import dark.statics;
import java.util.Vector;
import util.VEC3D;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTContainer;
import wildtangent.webdriver.WTFile;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPDEF.class */
public class TMAPDEF implements WTConstants {
    private VEC3D terrain_point;
    private VEC3D terrain_point_a;
    private VEC3D terrain_point_b;
    private VEC3D avg_normal;
    private VEC3D terrain_normal;
    public String s_maploadstatus;
    public WTFile file;
    public WTBitmap[] a_Textures;
    public WTGroup gObjects;
    public WTGroup gLandscape;
    public scape Parent;
    public boolean doMsg;
    public boolean[] blendFlag;
    public boolean doneReading;
    public int asyncLoad;
    public int saveState;
    public int loadPriority;
    public String mFile;
    public String mapVer;
    public boolean bLoaded;
    public boolean bLoading;
    public int mapWidth;
    public int mapHeight;
    public int patchSize;
    public int mapkey;
    public int loadState;
    public int wmWidth;
    public int wmHeight;
    public int oddtri;
    public float tileSize;
    public float worldWidth;
    public float worldHeight;
    public float VisDist;
    public float faceWidth;
    public float hscale;
    public float maxHeight;
    public float minHeight;
    public float playHeight;
    public int tilesWide;
    public int tilesHigh;
    public int vertsWide;
    public int vertsHigh;
    public int mapArea;
    public int N;
    public int S;
    public int E;
    public int W;
    public int offsetX;
    public int offsetZ;
    public String mapName;
    public String tileSet;
    public String resPath;
    public String[] brushList;
    public String[] alphaList;
    public String[] textureList;
    public int brushCount;
    public int textureCount;
    public String[] partList;
    public String[] dataList;
    public String[] meshList;
    public int dataCount;
    public int meshCount;
    public int globalObjectCount;
    public int MaxObjCount;
    public int partCount;
    public char[] tileList;
    public char invBrush;
    public char[] weightMap;
    public int[] heightMap;
    public int[] vertexColors;
    public TMAPOBJECT[] GlobalObjects;
    public TMAPPATCH[] patchList;
    public TMAPPATCH lastPatch;
    private XYZ_Vector checkPos;
    private XYZ_Vector distance;
    private XYZ_Vector[] p;
    private XYZ_Vector scratchD;
    private XYZ_Vector scratchE;
    private XYZ_Vector scratchF;
    private XYZ_Vector scratchG;
    private XYZ_Vector scratchI;
    private XYZ_Vector scratchJ;
    private XYZ_Vector scratchK;
    private XYZ_Vector scratchL;
    public XYZ_Vector[] meshNormals;
    public XYZ_Vector faceNormal;
    public XYZ_Vector facePosition;
    private FileIO fIO;
    public boolean[] VisiblePatches;
    public TileTree tileManager;
    public TTILESET tSetRef;
    public TMAPPATCH[] a_VisList;
    public int cPointer;
    public int mPointer;
    public int blendingThreads;
    private float h_testHeight1;
    private float h_testHeight2;
    private float h_returnHeight;
    private float h_faceX;
    private float h_faceZ;
    private int h_tidx;
    private int h_vidx;
    private int nextObjId;
    private char h_tileId;
    private float h_offsetX;
    private float h_offsetZ;
    private float h_topLeft;
    private float h_topRight;
    private float h_bottomLeft;
    private float h_bottomRight;
    private XYZ_Vector scratch;
    private XYZ_Vector Cstart;
    private XYZ_Vector Vline;
    private XYZ_Vector testP;
    private XYZ_Vector pointa;
    private XYZ_Vector pointb;
    private XYZ_Vector pointc;
    private XYZ_Vector pointd;
    private CCache pcache;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPDEF$CCache.class */
    private class CCache {
        CCacheNode[] items;
        int cptr;
        int mptr;
        int cachelimit;
        CCacheNode[] pool;
        int count;
        CCacheNode head;
        CCacheNode tail;
        final TMAPDEF this$0;

        CCacheNode pop(int i) {
            CCacheNode cCacheNode;
            if (this.count == 0) {
                return null;
            }
            int length = this.items.length;
            if (i < length && this.items[i] != null) {
                cCacheNode = this.items[i];
                this.items[i] = null;
                if (cCacheNode.previous != null) {
                    cCacheNode.previous.next = cCacheNode.next;
                } else {
                    this.head = cCacheNode.next;
                }
                if (cCacheNode.next != null) {
                    cCacheNode.next.previous = cCacheNode.previous;
                } else {
                    this.tail = cCacheNode.previous;
                }
                cCacheNode.previous = null;
                cCacheNode.next = null;
                if (this.tail == null) {
                    this.head = null;
                }
                this.count--;
            } else if (this.count < this.cachelimit) {
                cCacheNode = null;
            } else {
                if (this.tail.id < length) {
                    this.items[this.tail.id] = null;
                }
                if (this.tail.previous != null) {
                    this.tail.previous.next = null;
                }
                cCacheNode = this.tail;
                this.tail = this.tail.previous;
                cCacheNode.previous = null;
                cCacheNode.next = null;
                if (this.tail == null) {
                    this.head = null;
                }
                this.count--;
            }
            return cCacheNode;
        }

        CCache(TMAPDEF tmapdef) {
            this.this$0 = tmapdef;
            tmapdef.getClass();
            this.count = 0;
            this.head = null;
            this.tail = null;
            this.cachelimit = 10;
            this.items = new CCacheNode[500];
            this.tail = null;
            this.head = null;
            this.count = 0;
            this.cptr = 0;
            this.mptr = 100;
            this.pool = new CCacheNode[100];
        }

        void push(CCacheNode cCacheNode) {
            if (this.head == null) {
                this.tail = cCacheNode;
                this.head = cCacheNode;
            } else {
                this.head.previous = cCacheNode;
                cCacheNode.next = this.head;
                this.head = cCacheNode;
            }
            if (cCacheNode.id >= this.items.length) {
                int length = this.items.length;
                CCacheNode[] cCacheNodeArr = new CCacheNode[cCacheNode.id * 2];
                System.arraycopy(this.items, 0, cCacheNodeArr, 0, length);
                this.items = cCacheNodeArr;
            }
            this.items[cCacheNode.id] = cCacheNode;
            this.count++;
        }

        CCacheNode GetFromPool() {
            CCacheNode cCacheNode;
            if (this.cptr == 0) {
                cCacheNode = new CCacheNode(this.this$0);
            } else {
                CCacheNode[] cCacheNodeArr = this.pool;
                int i = this.cptr - 1;
                this.cptr = i;
                cCacheNode = cCacheNodeArr[i];
                this.pool[this.cptr] = null;
            }
            return cCacheNode;
        }

        void AddToPool(CCacheNode cCacheNode) {
            if (this.cptr == this.mptr) {
                CCacheNode[] cCacheNodeArr = new CCacheNode[this.mptr + 100];
                System.arraycopy(this.pool, 0, cCacheNodeArr, 0, this.cptr);
                this.pool = cCacheNodeArr;
                this.mptr += 100;
            }
            this.pool[this.cptr] = cCacheNode;
            this.cptr++;
        }

        void flush() {
            int length = this.items.length;
            CCacheNode cCacheNode = this.head;
            while (true) {
                CCacheNode cCacheNode2 = cCacheNode;
                if (cCacheNode2 == null) {
                    break;
                }
                if (cCacheNode2.id < length) {
                    this.items[cCacheNode2.id] = null;
                }
                cCacheNode2.objectgroup = null;
                cCacheNode2.meshgroup = null;
                cCacheNode2.mesh = null;
                cCacheNode2.id = -1;
                cCacheNode2.previous = null;
                CCacheNode cCacheNode3 = cCacheNode2.next;
                cCacheNode2.next = null;
                cCacheNode = cCacheNode3;
            }
            for (int i = this.cptr - 1; i >= 0; i--) {
                this.pool[i] = null;
            }
            this.tail = null;
            this.head = null;
            this.count = 0;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPDEF$CCacheNode.class */
    private class CCacheNode {
        int id;
        CCacheNode previous;
        CCacheNode next;
        WTGroup objectgroup;
        WTGroup meshgroup;
        WTModel mesh;
        final TMAPDEF this$0;

        CCacheNode(TMAPDEF tmapdef) {
            this.this$0 = tmapdef;
            tmapdef.getClass();
            this.id = -1;
            this.previous = null;
            this.next = null;
            this.objectgroup = null;
            this.meshgroup = null;
            this.mesh = null;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPDEF$FileIO.class */
    private class FileIO {
        int pngIndex;
        char[] pngData;
        boolean eof;
        final TMAPDEF this$0;

        public char ReadChar() {
            this.pngIndex++;
            return this.pngData[this.pngIndex - 1];
        }

        public boolean Eof() {
            return this.eof;
        }

        public FileIO(TMAPDEF tmapdef) {
            this.this$0 = tmapdef;
            tmapdef.getClass();
        }

        public FileIO(TMAPDEF tmapdef, byte[] bArr) {
            this.this$0 = tmapdef;
            tmapdef.getClass();
            this.pngData = ByteArrayToCharArray(bArr);
        }

        public int ReadInt() {
            char[] cArrReadBytes = ReadBytes(4);
            if (this.eof) {
                return 0;
            }
            return (cArrReadBytes[3] << 24) | (cArrReadBytes[2] << 16) | (cArrReadBytes[1] << '\b') | cArrReadBytes[0];
        }

        public String ReadString() {
            String string = "";
            while (!Eof() && this.pngData[this.pngIndex] != 0) {
                string = new StringBuffer().append(string).append("").append(this.pngData[this.pngIndex]).toString();
                this.pngIndex++;
            }
            this.pngIndex++;
            return string;
        }

        public byte ReadByte() {
            this.pngIndex++;
            return (byte) this.pngData[this.pngIndex - 1];
        }

        public float ReadFloat() {
            int iReadInt = ReadInt();
            if (this.eof) {
                return 0.0f;
            }
            return Float.intBitsToFloat(iReadInt);
        }

        public String ReadBStr() {
            ReadShort();
            String str = new String(ReadBytes(ReadShort() - 2));
            ReadShort();
            return str;
        }

        public void AdvanceBytes(int i) {
            this.pngIndex += i;
        }

        public byte[] ReadSignedBytes(int i) {
            byte[] bArr = new byte[i];
            int i2 = 0;
            while (i2 < i && this.pngIndex < this.pngData.length) {
                bArr[i2] = (byte) this.pngData[this.pngIndex];
                i2++;
                this.pngIndex++;
            }
            this.eof = this.pngData.length <= this.pngIndex;
            if (this.eof) {
                return null;
            }
            return bArr;
        }

        public char[] ReadBytes(int i) {
            char[] cArr = new char[i];
            int i2 = 0;
            while (i2 < i && this.pngIndex < this.pngData.length) {
                cArr[i2] = this.pngData[this.pngIndex];
                i2++;
                this.pngIndex++;
            }
            this.eof = this.pngData.length <= this.pngIndex;
            if (this.eof) {
                return null;
            }
            return cArr;
        }

        /* JADX WARN: Multi-variable type inference failed */
        /* JADX WARN: Type inference failed for: r2v3 */
        /* JADX WARN: Type inference failed for: r2v8, types: [int] */
        char[] ByteArrayToCharArray(byte[] bArr) {
            char[] cArr = new char[bArr.length];
            for (int i = 0; i < bArr.length; i++) {
                cArr[i] = (char) (bArr[i] < 0 ? (bArr[i] ? 1 : 0) + 256 : bArr[i]);
            }
            return cArr;
        }

        public int ReadShort() {
            char[] cArrReadBytes = ReadBytes(2);
            if (this.eof) {
                return 0;
            }
            return (cArrReadBytes[1] << '\b') | cArrReadBytes[0];
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TMAPDEF$blendMaker.class */
    private class blendMaker extends Thread {
        TMAPDEF parent;
        TTILESET tsetref;
        TileTree ttree;
        WTBitmap destbmp;
        TTILENODE tnode;
        byte a;
        byte b;
        byte c;
        byte d;
        final TMAPDEF this$0;

        blendMaker(TMAPDEF tmapdef) {
            this.this$0 = tmapdef;
            tmapdef.getClass();
        }

        /* JADX WARN: Code restructure failed: missing block: B:12:0x0050, code lost:
        
            r8.destbmp.destroy();
            r8.destbmp = null;
            r8.ttree = null;
            r8.tsetref = null;
            r8.tnode = null;
            r1 = r8.parent;
            r1.blendingThreads--;
            r8.parent = null;
         */
        /* JADX WARN: Code restructure failed: missing block: B:13:0x007f, code lost:
        
            return;
         */
        /* JADX WARN: Type inference failed for: r0v6, types: [java.lang.Throwable, terrain.TTILESET] */
        @Override // java.lang.Thread, java.lang.Runnable
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct add '--show-bad-code' argument
        */
        public void run() {
            /*
                r8 = this;
                r0 = r8
                wildtangent.webdriver.WTBitmap r0 = r0.destbmp
                r1 = 100
                r2 = 50
                r3 = 75
                r0.setColor(r1, r2, r3)
                r0 = r8
                terrain.TileTree r0 = r0.ttree
                r1 = r8
                wildtangent.webdriver.WTBitmap r1 = r1.destbmp
                r2 = r8
                byte r2 = r2.a
                r3 = r8
                byte r3 = r3.b
                r4 = r8
                byte r4 = r4.c
                r5 = r8
                byte r5 = r5.d
                r6 = 0
                wildtangent.webdriver.WTBitmap r0 = r0.getTile(r1, r2, r3, r4, r5, r6)
                r0 = r8
                terrain.TTILESET r0 = r0.tsetref
                r1 = r0
                r9 = r1
                monitor-enter(r0)
                r0 = r8
                terrain.TTILESET r0 = r0.tsetref     // Catch: java.lang.Throwable -> L48
                r1 = r8
                terrain.TTILENODE r1 = r1.tnode     // Catch: java.lang.Throwable -> L48
                r2 = r8
                wildtangent.webdriver.WTBitmap r2 = r2.destbmp     // Catch: java.lang.Throwable -> L48
                r0.AddTile(r1, r2)     // Catch: java.lang.Throwable -> L48
                r0 = jsr -> L4b
            L45:
                goto L50
            L48:
                r1 = move-exception
                monitor-exit(r1)
                throw r0
            L4b:
                r10 = r0
                r0 = r9
                monitor-exit(r0)
                ret r10
            L50:
                r1 = r8
                wildtangent.webdriver.WTBitmap r1 = r1.destbmp
                r1.destroy()
                r1 = r8
                r2 = 0
                r1.destbmp = r2
                r1 = r8
                r2 = 0
                r1.ttree = r2
                r1 = r8
                r2 = 0
                r1.tsetref = r2
                r1 = r8
                r2 = 0
                r1.tnode = r2
                r1 = r8
                terrain.TMAPDEF r1 = r1.parent
                r2 = r1
                int r2 = r2.blendingThreads
                r3 = -1
                int r2 = r2 + r3
                r1.blendingThreads = r2
                r1 = r8
                r2 = 0
                r1.parent = r2
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: terrain.TMAPDEF.blendMaker.run():void");
        }
    }

    private int byteReader(FileIO fileIO) {
        int iReadByte = fileIO.ReadByte();
        if (iReadByte < 0) {
            iReadByte += 256;
        }
        return iReadByte;
    }

    public void DestroyPatch(int i) {
        TMAPPATCH tmappatch = this.patchList[i];
        if (tmappatch.Visible) {
            RemovePatch(tmappatch);
            PutMesh(tmappatch);
            this.VisiblePatches[i] = false;
            tmappatch.Visible = false;
        }
    }

    public void RemovePatch(TMAPPATCH tmappatch) {
        TMAPPATCH[] tmappatchArr = this.a_VisList;
        int i = tmappatch.index;
        TMAPPATCH[] tmappatchArr2 = this.a_VisList;
        int i2 = this.cPointer - 1;
        this.cPointer = i2;
        tmappatchArr[i] = tmappatchArr2[i2];
        this.a_VisList[tmappatch.index].index = tmappatch.index;
        tmappatch.index = -1;
        this.a_VisList[this.cPointer] = null;
    }

    public TMAPDEF(scape scapeVar) {
        this.Parent = scapeVar;
        this.gObjects = scapeVar.wt.createGroup();
        this.gLandscape = scapeVar.wt.createGroup();
        this.gLandscape.setCollisionMask(0);
        scapeVar.gWorld.addObject(this.gLandscape);
        scapeVar.gWorld.addObject(this.gObjects);
        this.gObjects.setName("gObjects");
        this.gLandscape.setName("gLandscape");
        this.loadState = 0;
        this.asyncLoad = 0;
        this.E = -1;
        this.W = -1;
        this.S = -1;
        this.N = -1;
        this.VisDist = 50000.0f;
        this.h_bottomRight = 0.0f;
        this.h_bottomLeft = 0.0f;
        this.h_topRight = 0.0f;
        this.h_topLeft = 0.0f;
        this.h_offsetZ = 0.0f;
        this.h_offsetX = 0.0f;
        this.h_faceZ = 0.0f;
        this.h_faceX = 0.0f;
        this.h_returnHeight = 0.0f;
        this.h_testHeight2 = 0.0f;
        this.h_testHeight1 = 0.0f;
        this.h_vidx = 0;
        this.h_tidx = 0;
        this.nextObjId = 0;
        this.h_tileId = (char) 0;
        this.terrain_point = new VEC3D();
        this.terrain_point_a = new VEC3D();
        this.terrain_point_b = new VEC3D();
        this.avg_normal = new VEC3D();
        this.terrain_normal = new VEC3D();
        this.checkPos = new XYZ_Vector();
        this.distance = new XYZ_Vector();
        this.bLoading = false;
        this.scratchD = new XYZ_Vector();
        this.scratchE = new XYZ_Vector();
        this.scratchF = new XYZ_Vector();
        this.scratchG = new XYZ_Vector();
        this.scratchI = new XYZ_Vector();
        this.scratchJ = new XYZ_Vector();
        this.scratchK = new XYZ_Vector();
        this.scratchL = new XYZ_Vector();
        this.scratch = new XYZ_Vector();
        this.Cstart = new XYZ_Vector();
        this.Vline = new XYZ_Vector();
        this.testP = new XYZ_Vector();
        this.pointa = new XYZ_Vector();
        this.pointb = new XYZ_Vector();
        this.pointc = new XYZ_Vector();
        this.pointd = new XYZ_Vector();
        this.faceNormal = new XYZ_Vector();
        this.facePosition = new XYZ_Vector();
        this.doMsg = true;
        this.invBrush = (char) 65535;
        this.p = new XYZ_Vector[4];
        this.p[0] = new XYZ_Vector();
        this.p[1] = new XYZ_Vector();
        this.p[2] = new XYZ_Vector();
        this.p[3] = new XYZ_Vector();
        this.a_VisList = new TMAPPATCH[300];
        this.cPointer = 0;
        this.mPointer = 300;
        this.blendingThreads = 0;
        this.pcache = new CCache(this);
    }

    public void Destroy() {
        ClearVisList();
        this.Parent.ReleaseTileset(this.tSetRef);
        this.tSetRef = null;
        for (int i = 0; i < this.GlobalObjects.length - 1; i++) {
            if (this.GlobalObjects[i] != null) {
                if (this.GlobalObjects[i].Frame != null) {
                    this.gObjects.removeObject(this.GlobalObjects[i].Frame);
                }
                CleanGroup(this.GlobalObjects[i].Frame);
                this.GlobalObjects[i].delete();
                this.GlobalObjects[i] = null;
            }
        }
        this.GlobalObjects = null;
        for (int i2 = 0; i2 < this.mapArea; i2++) {
            TMAPPATCH tmappatch = this.patchList[i2];
            this.patchList[i2] = null;
            for (int i3 = 0; i3 < tmappatch.ObjCount; i3++) {
                CleanGroup(tmappatch.ObjectList[i3].Frame);
                tmappatch.ObjectList[i3].delete();
                tmappatch.ObjectList[i3] = null;
            }
            tmappatch.delete();
            this.Parent.putmappatch(tmappatch);
        }
        this.pcache.flush();
        this.patchList = null;
        this.tileList = null;
        this.heightMap = null;
        CleanGroup(this.gObjects);
        CleanGroup(this.gLandscape);
        this.Parent.gWorld.removeObject(this.gObjects);
        this.Parent.gWorld.removeObject(this.gLandscape);
        this.gObjects = null;
        this.gLandscape = null;
        System.out.println(new StringBuffer().append("mapobjs:  ").append(this.Parent.cmapobj).toString());
        this.Parent = null;
        this.pointd = null;
        this.pointc = null;
        this.pointb = null;
        this.pointa = null;
        this.testP = null;
        this.Vline = null;
        this.Cstart = null;
        this.scratch = null;
        this.meshNormals = null;
        System.gc();
        System.runFinalization();
    }

    public final int GetPatchId(XYZ_Vector xYZ_Vector) {
        if (xYZ_Vector.x < 0.0f || xYZ_Vector.x >= this.tileSize * this.mapWidth || xYZ_Vector.z < 0.0f || xYZ_Vector.z >= this.tileSize * this.mapHeight) {
            return -1;
        }
        return ((int) (xYZ_Vector.x / this.tileSize)) + (((int) (xYZ_Vector.z / this.tileSize)) * this.mapWidth);
    }

    public int GetPatchId(float f, float f2) {
        this.scratchD.x = f;
        this.scratchD.y = 0.0f;
        this.scratchD.z = f2;
        return GetPatchId(this.scratchD);
    }

    public void LoadBrushes() {
        if (this.blendFlag[this.saveState]) {
            this.Parent.wt.outDebugString(new StringBuffer().append("adding brush:  ").append(this.resPath).append(this.brushList[this.saveState]).toString());
            this.s_maploadstatus = new StringBuffer().append("Imaging Scanners acquiring  ").append(this.resPath).append(this.brushList[this.saveState]).toString();
            this.tileManager.addBrush(this.Parent.wt, new StringBuffer().append(this.resPath).append(this.brushList[this.saveState]).toString(), new StringBuffer().append(this.resPath).append(this.alphaList[this.saveState]).toString(), this.saveState);
        } else {
            int i = 0;
            while (true) {
                if (i >= this.saveState) {
                    break;
                }
                if (this.brushList[i] == this.brushList[this.saveState]) {
                    this.tSetRef.a_Images[this.saveState] = this.tSetRef.a_Images[i];
                    break;
                }
                i++;
            }
            if (this.tSetRef.a_Images[this.saveState] == null && this.brushList[this.saveState] != null) {
                this.tSetRef.a_Images[this.saveState] = this.Parent.wt.createBitmap(new StringBuffer().append(this.resPath).append(this.brushList[this.saveState]).toString(), statics.READ_TYPE);
                this.tSetRef.a_Images[this.saveState].setName(new StringBuffer().append(this.resPath).append(this.brushList[this.saveState]).toString());
            }
        }
        this.saveState++;
        if (this.saveState >= this.brushCount) {
            this.loadState++;
        }
    }

    public final float GetHeight(float f, float f2, boolean z) {
        return GetHeight(f, f2);
    }

    public final float GetHeight(float f, float f2) {
        if (f < 0.0f || f > this.worldWidth || f2 < 0.0f || f2 > this.worldHeight) {
            return -9999.0f;
        }
        this.h_faceX = (float) Math.floor(f / this.faceWidth);
        this.h_faceZ = (float) Math.floor(f2 / this.faceWidth);
        this.h_tidx = ((int) this.h_faceX) + (((int) this.h_faceZ) * this.tilesWide);
        if (this.h_tidx >= this.tileList.length) {
            return -9999.0f;
        }
        this.h_vidx = (int) (this.h_faceX + (this.h_faceZ * this.vertsWide));
        this.h_tileId = this.tileList[this.h_tidx];
        if (this.h_tileId == 65535 || this.h_tileId == this.invBrush) {
            return -9999.0f;
        }
        this.h_offsetX = (f / this.faceWidth) - this.h_faceX;
        this.h_offsetZ = 1.0f - ((f2 / this.faceWidth) - this.h_faceZ);
        this.h_topLeft = this.heightMap[this.h_vidx + this.vertsWide];
        this.h_topRight = this.heightMap[this.h_vidx + 1 + this.vertsWide];
        this.h_bottomLeft = this.heightMap[this.h_vidx];
        this.h_bottomRight = this.heightMap[this.h_vidx + 1];
        if (this.h_offsetX < this.h_offsetZ) {
            if (this.meshNormals[this.h_tidx] == null) {
                this.scratchE.x = this.h_faceX * this.faceWidth;
                this.scratchE.y = (this.h_bottomLeft / this.hscale) + this.minHeight;
                this.scratchE.z = this.h_faceZ * this.faceWidth;
                this.scratchF.x = this.scratchE.x;
                this.scratchF.y = (this.h_topLeft / this.hscale) + this.minHeight;
                this.scratchF.z = (this.h_faceZ + 1.0f) * this.faceWidth;
                this.scratchG.x = (this.h_faceX + 1.0f) * this.faceWidth;
                this.scratchG.y = (this.h_bottomRight / this.hscale) + this.minHeight;
                this.scratchG.z = this.scratchE.z;
                this.Parent.VectorDifference(this.scratchE, this.scratchF, this.scratchI);
                this.Parent.VectorDifference(this.scratchE, this.scratchG, this.scratchJ);
                this.meshNormals[this.h_tidx] = new XYZ_Vector();
                this.Parent.CrossProduct(this.scratchI, this.scratchJ, this.meshNormals[this.h_tidx]);
                this.meshNormals[this.h_tidx].Normalize();
            }
            this.faceNormal.Copy(this.meshNormals[this.h_tidx]);
            this.h_testHeight1 = this.h_topLeft + ((this.h_bottomLeft - this.h_topLeft) * this.h_offsetZ);
            this.h_testHeight2 = (this.h_bottomRight - (this.h_bottomLeft - this.h_topLeft)) + ((this.h_bottomLeft - this.h_topLeft) * this.h_offsetZ);
            this.h_returnHeight = this.h_testHeight1 + ((this.h_testHeight2 - this.h_testHeight1) * this.h_offsetX);
        } else {
            this.h_tidx += this.oddtri;
            if (this.meshNormals[this.h_tidx] == null) {
                this.scratchE.x = (this.h_faceX + 1.0f) * this.faceWidth;
                this.scratchE.y = (this.h_topRight / this.hscale) + this.minHeight;
                this.scratchE.z = (this.h_faceZ + 1.0f) * this.faceWidth;
                this.scratchF.x = this.h_faceX * this.faceWidth;
                this.scratchF.y = (this.h_topLeft / this.hscale) + this.minHeight;
                this.scratchF.z = this.scratchE.z;
                this.scratchG.x = this.scratchE.x;
                this.scratchG.y = (this.h_bottomRight / this.hscale) + this.minHeight;
                this.scratchG.z = this.h_faceZ * this.faceWidth;
                this.Parent.VectorDifference(this.scratchE, this.scratchF, this.scratchI);
                this.Parent.VectorDifference(this.scratchE, this.scratchG, this.scratchJ);
                this.meshNormals[this.h_tidx] = new XYZ_Vector();
                this.Parent.CrossProduct(this.scratchI, this.scratchJ, this.meshNormals[this.h_tidx]);
                this.meshNormals[this.h_tidx].Normalize();
                this.meshNormals[this.h_tidx].x *= -1.0f;
                this.meshNormals[this.h_tidx].y *= -1.0f;
                this.meshNormals[this.h_tidx].z *= -1.0f;
            }
            this.faceNormal.Copy(this.meshNormals[this.h_tidx]);
            this.h_testHeight2 = this.h_topRight + ((this.h_bottomRight - this.h_topRight) * this.h_offsetZ);
            this.h_testHeight1 = this.h_topLeft + ((this.h_bottomRight - this.h_topRight) * this.h_offsetZ);
            this.h_returnHeight = this.h_testHeight1 + ((this.h_testHeight2 - this.h_testHeight1) * this.h_offsetX);
        }
        return (this.h_returnHeight / this.hscale) + this.minHeight;
    }

    public final boolean RayCollision(float f, float f2, float f3, float f4, float f5, float f6) {
        this.scratchK.x = f;
        this.scratchK.y = f2;
        this.scratchK.z = f3;
        this.scratchL.x = f4;
        this.scratchL.y = f5;
        this.scratchL.z = f6;
        return RayCollision(this.scratchK, this.scratchL, this.facePosition);
    }

    public final boolean RayCollision(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, XYZ_Vector xYZ_Vector3) {
        float f = this.faceWidth;
        boolean z = false;
        boolean z2 = false;
        boolean z3 = false;
        char c = 0;
        int i = 0;
        int i2 = 0;
        float fGetHeight = GetHeight(xYZ_Vector2.x, xYZ_Vector2.z);
        if (fGetHeight > xYZ_Vector2.y) {
            fGetHeight = GetHeight(xYZ_Vector.x, xYZ_Vector.z);
            if (fGetHeight > xYZ_Vector.y) {
                xYZ_Vector3.setTo(xYZ_Vector2);
                return false;
            }
        }
        this.Parent.VectorDifference(xYZ_Vector2, xYZ_Vector, this.Vline);
        this.Vline.Normalize();
        if (Math.abs(this.Vline.x) < 1.0E-5f && Math.abs(this.Vline.z) < 1.0E-5f) {
            xYZ_Vector3.setTo(xYZ_Vector2);
            float fGetHeight2 = GetHeight(xYZ_Vector2.x, xYZ_Vector2.z);
            if (fGetHeight2 <= xYZ_Vector2.y) {
                return false;
            }
            xYZ_Vector3.y = fGetHeight2;
            return true;
        }
        this.pointb.setTo(xYZ_Vector);
        if (this.pointb.x >= 0.0f && this.pointb.x <= this.worldWidth && this.pointb.z >= 0.0f && this.pointb.z <= this.worldHeight) {
            z = true;
        }
        if (!z) {
            xYZ_Vector3.setTo(xYZ_Vector2);
            return false;
        }
        this.Cstart.Copy(this.pointb);
        this.scratch.setTo(1.0f, 0.0f, 0.0f);
        if (this.Parent.DotProduct(this.scratch, this.Vline) < -1.0E-4f) {
            i = 0 | 1;
        }
        this.scratch.setTo(0.0f, 0.0f, 1.0f);
        if (this.Parent.DotProduct(this.scratch, this.Vline) < -1.0E-4f) {
            i |= 2;
        }
        this.scratch.setTo(-1.0f, 0.0f, 0.0f);
        if (this.Parent.DotProduct(this.scratch, this.Vline) < -1.0E-4f) {
            i |= 4;
        }
        this.scratch.setTo(0.0f, 0.0f, -1.0f);
        if (this.Parent.DotProduct(this.scratch, this.Vline) < -1.0E-4f) {
            i |= 8;
        }
        this.h_faceX = (float) Math.floor(this.pointb.x / this.faceWidth);
        this.h_faceZ = (float) Math.floor(this.pointb.z / this.faceWidth);
        this.h_faceX *= this.faceWidth;
        this.h_faceZ *= this.faceWidth;
        this.pointd.x = this.h_faceX;
        this.pointd.z = this.h_faceZ;
        this.pointd.y = GetHeight(this.pointd.x, this.pointd.z);
        this.pointa.x = this.pointd.x;
        this.pointa.z = this.pointd.z + this.faceWidth;
        this.pointa.y = GetHeight(this.pointa.x, this.pointa.z);
        this.pointb.x = this.pointd.x + this.faceWidth;
        this.pointb.z = this.pointa.z;
        this.pointb.y = GetHeight(this.pointb.x, this.pointb.z);
        this.pointc.x = this.pointb.x;
        this.pointc.z = this.pointd.z;
        this.pointc.y = GetHeight(this.pointc.x, this.pointc.z);
        while (!z3) {
            i2++;
            this.Parent.VectorDifference(xYZ_Vector2, this.Cstart, this.scratch);
            float fLengthSquared = this.scratch.LengthSquared();
            if ((i & 1) == 1) {
                this.scratch.setTo(1.0f, 0.0f, 0.0f);
                this.Parent.VectorDifference(this.pointd, this.Cstart, this.testP);
                fGetHeight = this.Parent.DotProduct(this.scratch, this.testP) / this.Parent.DotProduct(this.scratch, this.Vline);
                this.Parent.AddScaled(this.Cstart, this.Vline, fGetHeight, this.testP);
                if (this.testP.z >= this.pointd.z && this.testP.z <= this.pointa.z) {
                    c = 1;
                    z2 = true;
                }
            }
            if (!z2 && (i & 2) == 2) {
                this.scratch.setTo(0.0f, 0.0f, 1.0f);
                this.Parent.VectorDifference(this.pointd, this.Cstart, this.testP);
                fGetHeight = this.Parent.DotProduct(this.scratch, this.testP) / this.Parent.DotProduct(this.scratch, this.Vline);
                this.Parent.AddScaled(this.Cstart, this.Vline, fGetHeight, this.testP);
                if (this.testP.x >= this.pointa.x && this.testP.x <= this.pointb.x) {
                    c = 2;
                    z2 = true;
                }
            }
            if (!z2 && (i & 4) == 4) {
                this.scratch.setTo(-1.0f, 0.0f, 0.0f);
                this.Parent.VectorDifference(this.pointb, this.Cstart, this.testP);
                fGetHeight = this.Parent.DotProduct(this.scratch, this.testP) / this.Parent.DotProduct(this.scratch, this.Vline);
                this.Parent.AddScaled(this.Cstart, this.Vline, fGetHeight, this.testP);
                if (this.testP.z >= this.pointd.z && this.testP.z <= this.pointa.z) {
                    c = 3;
                    z2 = true;
                }
            }
            if (!z2 && (i & 8) == 8) {
                this.scratch.setTo(0.0f, 0.0f, -1.0f);
                this.Parent.VectorDifference(this.pointb, this.Cstart, this.testP);
                fGetHeight = this.Parent.DotProduct(this.scratch, this.testP) / this.Parent.DotProduct(this.scratch, this.Vline);
                this.Parent.AddScaled(this.Cstart, this.Vline, fGetHeight, this.testP);
                if (this.testP.x >= this.pointa.x && this.testP.x <= this.pointb.x) {
                    c = 4;
                    z2 = true;
                }
            }
            if (!z2) {
                xYZ_Vector3.Copy(this.Cstart);
                return false;
            }
            if (fGetHeight * fGetHeight <= fLengthSquared) {
                this.testP.setTo(xYZ_Vector2);
                this.Parent.wt.outDebugString("EOL == true");
                z3 = true;
            }
            fGetHeight = GetHeight(this.testP.x, this.testP.z);
            if (this.testP.y <= fGetHeight) {
                char c2 = 0;
                float f2 = 0.0f;
                float f3 = 0.0f;
                float f4 = 0.0f;
                float f5 = 0.0f;
                float f6 = 0.0f;
                float f7 = 0.0f;
                float f8 = 0.0f;
                float f9 = 0.0f;
                this.faceNormal.Reset();
                GetFaceNormal(this.Cstart.x, this.Cstart.z);
                float fAbs = Math.abs(this.faceNormal.x);
                float fAbs2 = Math.abs(this.faceNormal.y);
                if (fAbs2 > fAbs) {
                    fAbs = fAbs2;
                    c2 = 1;
                }
                if (Math.abs(this.faceNormal.z) > fAbs) {
                    c2 = 2;
                }
                this.Parent.VectorDifference(this.pointd, this.Cstart, this.scratch);
                float fDotProduct = this.Parent.DotProduct(this.faceNormal, this.Vline);
                if (fDotProduct == 0.0f) {
                    xYZ_Vector3.setTo(this.testP);
                    xYZ_Vector3.y = GetHeight(xYZ_Vector3.x, xYZ_Vector3.z);
                    return false;
                }
                this.Parent.AddScaled(this.Cstart, this.Vline, this.Parent.DotProduct(this.faceNormal, this.scratch) / fDotProduct, this.scratch);
                if (this.pointd.x - this.Cstart.x <= this.pointd.z - this.Cstart.z) {
                    switch (c2) {
                        case 0:
                            f9 = this.pointd.y;
                            f8 = this.pointd.z;
                            f7 = this.pointc.y;
                            f6 = this.pointc.z;
                            f5 = this.pointb.y;
                            f4 = this.pointb.z;
                            f3 = this.scratch.y;
                            f2 = this.scratch.z;
                            break;
                        case 1:
                            f9 = this.pointd.x;
                            f8 = this.pointd.z;
                            f7 = this.pointc.x;
                            f6 = this.pointc.z;
                            f5 = this.pointb.x;
                            f4 = this.pointb.z;
                            f3 = this.scratch.x;
                            f2 = this.scratch.z;
                            break;
                        case 2:
                            f9 = this.pointd.x;
                            f8 = this.pointd.y;
                            f7 = this.pointc.x;
                            f6 = this.pointc.y;
                            f5 = this.pointb.x;
                            f4 = this.pointb.y;
                            f3 = this.scratch.x;
                            f2 = this.scratch.y;
                            break;
                    }
                } else {
                    switch (c2) {
                        case 0:
                            f9 = this.pointd.y;
                            f8 = this.pointd.z;
                            f7 = this.pointa.y;
                            f6 = this.pointa.z;
                            f5 = this.pointb.y;
                            f4 = this.pointb.z;
                            f3 = this.scratch.y;
                            f2 = this.scratch.z;
                            break;
                        case 1:
                            f9 = this.pointd.x;
                            f8 = this.pointd.z;
                            f7 = this.pointa.x;
                            f6 = this.pointa.z;
                            f5 = this.pointb.x;
                            f4 = this.pointb.z;
                            f3 = this.scratch.x;
                            f2 = this.scratch.z;
                            break;
                        case 2:
                            f9 = this.pointd.x;
                            f8 = this.pointd.y;
                            f7 = this.pointa.x;
                            f6 = this.pointa.y;
                            f5 = this.pointb.x;
                            f4 = this.pointb.y;
                            f3 = this.scratch.x;
                            f2 = this.scratch.y;
                            break;
                    }
                }
                float f10 = ((f9 - f5) * (f6 - f4)) - ((f7 - f5) * (f8 - f4));
                float f11 = (((f3 - f5) * (f6 - f4)) - ((f7 - f5) * (f2 - f4))) / f10;
                float f12 = (((f9 - f5) * (f2 - f4)) - ((f3 - f5) * (f8 - f4))) / f10;
                if (f11 + f12 < 1.0f && f11 > 0.0f && f11 < 1.0f && f12 > 0.0f && f12 < 1.0f) {
                    xYZ_Vector3.setTo(this.scratch);
                    return true;
                }
                GetFaceNormal(this.testP.x, this.testP.z);
                this.Parent.VectorDifference(this.pointd, this.Cstart, this.scratch);
                float fDotProduct2 = this.Parent.DotProduct(this.faceNormal, this.Vline);
                if (fDotProduct2 == 0.0f) {
                    xYZ_Vector3.setTo(this.testP);
                    return true;
                }
                this.Parent.AddScaled(this.Cstart, this.Vline, this.Parent.DotProduct(this.faceNormal, this.scratch) / fDotProduct2, this.scratch);
                xYZ_Vector3.setTo(this.scratch);
                return true;
            }
            if (this.testP.x <= 0.0f && (i & 1) == 1) {
                xYZ_Vector3.setTo(xYZ_Vector2);
                return false;
            }
            if (this.testP.x >= this.worldWidth && (i & 4) == 4) {
                xYZ_Vector3.setTo(xYZ_Vector2);
                return false;
            }
            if (this.testP.z <= 0.0f && (i & 2) == 2) {
                xYZ_Vector3.setTo(xYZ_Vector2);
                return false;
            }
            if (this.testP.z >= this.worldHeight && (i & 8) == 8) {
                xYZ_Vector3.setTo(xYZ_Vector2);
                return false;
            }
            switch (c) {
                case 1:
                    this.pointa.x -= f;
                    this.pointa.y = GetHeight(this.pointa.x, this.pointa.z);
                    this.pointb.x -= f;
                    this.pointb.y = GetHeight(this.pointb.x, this.pointb.z);
                    this.pointc.x -= f;
                    this.pointc.y = GetHeight(this.pointc.x, this.pointc.z);
                    this.pointd.x -= f;
                    this.pointd.y = GetHeight(this.pointd.x, this.pointd.z);
                    break;
                case 2:
                    this.pointa.z -= f;
                    this.pointa.y = GetHeight(this.pointa.x, this.pointa.z);
                    this.pointb.z -= f;
                    this.pointb.y = GetHeight(this.pointb.x, this.pointb.z);
                    this.pointc.z -= f;
                    this.pointc.y = GetHeight(this.pointc.x, this.pointc.z);
                    this.pointd.z -= f;
                    this.pointd.y = GetHeight(this.pointd.x, this.pointd.z);
                    break;
                case 3:
                    this.pointa.x += f;
                    this.pointa.y = GetHeight(this.pointa.x, this.pointa.z);
                    this.pointb.x += f;
                    this.pointb.y = GetHeight(this.pointb.x, this.pointb.z);
                    this.pointc.x += f;
                    this.pointc.y = GetHeight(this.pointc.x, this.pointc.z);
                    this.pointd.x += f;
                    this.pointd.y = GetHeight(this.pointd.x, this.pointd.z);
                    break;
                case 4:
                    this.pointa.z += f;
                    this.pointa.y = GetHeight(this.pointa.x, this.pointa.z);
                    this.pointb.z += f;
                    this.pointb.y = GetHeight(this.pointb.x, this.pointb.z);
                    this.pointc.z += f;
                    this.pointc.y = GetHeight(this.pointc.x, this.pointc.z);
                    this.pointd.z += f;
                    this.pointd.y = GetHeight(this.pointd.x, this.pointd.z);
                    break;
            }
            c = 0;
            this.Cstart.setTo(this.testP);
            z2 = false;
        }
        xYZ_Vector3.setTo(xYZ_Vector2);
        return false;
    }

    public int CreatePatch(int i) {
        TMAPPATCH tmappatch = this.patchList[i];
        if (tmappatch.Visible) {
            return 0;
        }
        tmappatch.Visible = true;
        this.VisiblePatches[i] = true;
        AddPatch(tmappatch);
        if (GetMesh(tmappatch) == 1) {
            return 0;
        }
        texturePatch(0, tmappatch);
        formPatch(tmappatch);
        return 1;
    }

    public void texturePatch(int i, TMAPPATCH tmappatch) {
        int i2 = this.patchSize - 1;
        for (int i3 = i2; i3 >= 0; i3--) {
            for (int i4 = i2; i4 >= 0; i4--) {
                TTILENODE ttilenode = tmappatch.tilerefs[i4 + (i3 * this.patchSize)];
                if (ttilenode == null) {
                    tmappatch.mesh.setPatchTileTexture(i4, i2 - i3, this.tSetRef.hiddenTexture);
                    tmappatch.mesh.setPatchAreaUV(i4, i2 - i3, i4 + 1, (i2 - i3) + 1, 0.0f, 0.0f, 1.0f, 1.0f);
                } else {
                    tmappatch.mesh.setPatchTileTexture(i4, i2 - i3, this.tSetRef.sheets[ttilenode.tileRef.sheetIdx]);
                    tmappatch.mesh.setPatchAreaUV(i4, i2 - i3, i4 + 1, (i2 - i3) + 1, ttilenode.tileRef.u0, ttilenode.tileRef.v0, ttilenode.tileRef.u1, ttilenode.tileRef.v1);
                }
            }
        }
    }

    public void UpdateVisList(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f) {
        int iCreatePatch = 0;
        float f2 = this.tileSize / 2.0f;
        int iGetPatchId = GetPatchId(xYZ_Vector);
        this.saveState = 0;
        if (this.cPointer == 0) {
            for (int i = this.mapArea - 1; i >= 0; i--) {
                TMAPPATCH tmappatch = this.patchList[i];
                if (iGetPatchId == tmappatch.id) {
                    CreatePatch(tmappatch.id);
                } else {
                    float f3 = (tmappatch.Position.x + f2) - xYZ_Vector.x;
                    if (Math.abs((tmappatch.Position.z + f2) - xYZ_Vector.z) < f && Math.abs(f3) < f) {
                        CreatePatch(tmappatch.id);
                    }
                }
            }
            return;
        }
        int i2 = this.cPointer;
        for (int i3 = this.cPointer - 1; i3 >= 0; i3--) {
            TMAPPATCH tmappatch2 = this.a_VisList[i3];
            if (iGetPatchId != tmappatch2.id) {
                float f4 = (tmappatch2.Position.x + f2) - xYZ_Vector.x;
                if (Math.abs((tmappatch2.Position.z + f2) - xYZ_Vector.z) >= f || Math.abs(f4) >= f) {
                    DestroyPatch(tmappatch2.id);
                }
            }
            if (iCreatePatch < 1) {
                if (tmappatch2.North != -1 && !this.patchList[tmappatch2.North].Visible) {
                    TMAPPATCH tmappatch3 = this.patchList[tmappatch2.North];
                    float f5 = (tmappatch3.Position.x + f2) - xYZ_Vector.x;
                    if (Math.abs((tmappatch3.Position.z + f2) - xYZ_Vector.z) < f && Math.abs(f5) < f) {
                        iCreatePatch += CreatePatch(tmappatch3.id);
                    }
                }
                if (tmappatch2.South != -1 && !this.patchList[tmappatch2.South].Visible) {
                    TMAPPATCH tmappatch4 = this.patchList[tmappatch2.South];
                    float f6 = (tmappatch4.Position.x + f2) - xYZ_Vector.x;
                    if (Math.abs((tmappatch4.Position.z + f2) - xYZ_Vector.z) < f && Math.abs(f6) < f) {
                        iCreatePatch += CreatePatch(tmappatch4.id);
                    }
                }
                if (tmappatch2.East != -1 && !this.patchList[tmappatch2.East].Visible) {
                    TMAPPATCH tmappatch5 = this.patchList[tmappatch2.East];
                    float f7 = (tmappatch5.Position.x + f2) - xYZ_Vector.x;
                    if (Math.abs((tmappatch5.Position.z + f2) - xYZ_Vector.z) < f && Math.abs(f7) < f) {
                        iCreatePatch += CreatePatch(tmappatch5.id);
                    }
                }
                if (tmappatch2.West != -1 && !this.patchList[tmappatch2.West].Visible) {
                    TMAPPATCH tmappatch6 = this.patchList[tmappatch2.West];
                    float f8 = (tmappatch6.Position.x + f2) - xYZ_Vector.x;
                    if (Math.abs((tmappatch6.Position.z + f2) - xYZ_Vector.z) < f && Math.abs(f8) < f) {
                        iCreatePatch += CreatePatch(tmappatch6.id);
                    }
                }
            }
        }
    }

    public boolean isLoaded() {
        if (this.bLoaded) {
            return this.bLoaded;
        }
        run();
        return this.bLoaded;
    }

    public final void GetFaceNormal(float f, float f2) {
        if (f < 0.0f || f > this.worldWidth || f2 < 0.0f || f2 > this.worldHeight) {
            return;
        }
        this.h_faceX = (float) Math.floor(f / this.faceWidth);
        this.h_faceZ = (float) Math.floor(f2 / this.faceWidth);
        this.h_tidx = ((int) this.h_faceX) + (((int) this.h_faceZ) * this.tilesWide);
        this.h_vidx = (int) (this.h_faceX + (this.h_faceZ * this.vertsWide));
        this.h_tileId = this.tileList[this.h_tidx];
        if (this.h_tileId == 65535 || this.h_tileId == this.invBrush) {
            return;
        }
        this.h_offsetX = (f / this.faceWidth) - this.h_faceX;
        this.h_offsetZ = 1.0f - ((f2 / this.faceWidth) - this.h_faceZ);
        this.h_topLeft = this.heightMap[this.h_vidx + this.vertsWide];
        this.h_topRight = this.heightMap[this.h_vidx + 1 + this.vertsWide];
        this.h_bottomLeft = this.heightMap[this.h_vidx];
        this.h_bottomRight = this.heightMap[this.h_vidx + 1];
        if (this.h_offsetX < this.h_offsetZ) {
            if (this.meshNormals[this.h_tidx] == null) {
                this.scratchE.x = this.h_faceX * this.faceWidth;
                this.scratchE.y = (this.h_bottomLeft / this.hscale) + this.minHeight;
                this.scratchE.z = this.h_faceZ * this.faceWidth;
                this.scratchF.x = this.scratchE.x;
                this.scratchF.y = (this.h_topLeft / this.hscale) + this.minHeight;
                this.scratchF.z = (this.h_faceZ + 1.0f) * this.faceWidth;
                this.scratchG.x = (this.h_faceX + 1.0f) * this.faceWidth;
                this.scratchG.y = (this.h_bottomRight / this.hscale) + this.minHeight;
                this.scratchG.z = this.scratchE.z;
                this.Parent.VectorDifference(this.scratchE, this.scratchF, this.scratchI);
                this.Parent.VectorDifference(this.scratchE, this.scratchG, this.scratchJ);
                this.meshNormals[this.h_tidx] = new XYZ_Vector();
                this.Parent.CrossProduct(this.scratchI, this.scratchJ, this.meshNormals[this.h_tidx]);
                this.meshNormals[this.h_tidx].Normalize();
            }
            this.faceNormal.Copy(this.meshNormals[this.h_tidx]);
            return;
        }
        this.h_tidx += this.oddtri;
        if (this.meshNormals[this.h_tidx] == null) {
            this.scratchE.x = (this.h_faceX + 1.0f) * this.faceWidth;
            this.scratchE.y = (this.h_topRight / this.hscale) + this.minHeight;
            this.scratchE.z = (this.h_faceZ + 1.0f) * this.faceWidth;
            this.scratchF.x = this.h_faceX * this.faceWidth;
            this.scratchF.y = (this.h_topLeft / this.hscale) + this.minHeight;
            this.scratchF.z = this.scratchE.z;
            this.scratchG.x = this.scratchE.x;
            this.scratchG.y = (this.h_bottomRight / this.hscale) + this.minHeight;
            this.scratchG.z = this.h_faceZ * this.faceWidth;
            this.Parent.VectorDifference(this.scratchE, this.scratchF, this.scratchI);
            this.Parent.VectorDifference(this.scratchE, this.scratchG, this.scratchJ);
            this.meshNormals[this.h_tidx] = new XYZ_Vector();
            this.Parent.CrossProduct(this.scratchI, this.scratchJ, this.meshNormals[this.h_tidx]);
            this.meshNormals[this.h_tidx].Normalize();
            this.meshNormals[this.h_tidx].x *= -1.0f;
            this.meshNormals[this.h_tidx].y *= -1.0f;
            this.meshNormals[this.h_tidx].z *= -1.0f;
        }
        this.faceNormal.Copy(this.meshNormals[this.h_tidx]);
    }

    private void readObject(FileIO fileIO, TMAPOBJECT tmapobject, int i) {
        tmapobject.Id = fileIO.ReadShort();
        int i2 = this.nextObjId;
        this.nextObjId = i2 + 1;
        tmapobject.Id = i2;
        tmapobject.name = fileIO.ReadBStr();
        tmapobject.Type = fileIO.ReadShort();
        tmapobject.SubType = fileIO.ReadShort();
        tmapobject.Position.x = fileIO.ReadFloat();
        tmapobject.Position.y = fileIO.ReadFloat();
        tmapobject.Position.z = fileIO.ReadFloat();
        tmapobject.Rotation.x = fileIO.ReadFloat();
        tmapobject.Rotation.y = fileIO.ReadFloat();
        tmapobject.Rotation.z = fileIO.ReadFloat();
        tmapobject.Scaling.x = fileIO.ReadFloat();
        tmapobject.Scaling.y = fileIO.ReadFloat();
        tmapobject.Scaling.z = fileIO.ReadFloat();
        tmapobject.BBoxMin.x = fileIO.ReadFloat();
        tmapobject.BBoxMin.y = fileIO.ReadFloat();
        tmapobject.BBoxMin.z = fileIO.ReadFloat();
        tmapobject.BBoxMax.x = fileIO.ReadFloat();
        tmapobject.BBoxMax.y = fileIO.ReadFloat();
        tmapobject.BBoxMax.z = fileIO.ReadFloat();
        tmapobject.CollisionMask = fileIO.ReadInt();
        if (fileIO.ReadByte() == 1) {
            tmapobject.colorOverride = true;
            tmapobject.rColor = byteReader(fileIO);
            tmapobject.gColor = byteReader(fileIO);
            tmapobject.bColor = byteReader(fileIO);
            tmapobject.aColor = byteReader(fileIO);
        } else {
            tmapobject.rColor = 255;
            tmapobject.gColor = 255;
            tmapobject.bColor = 255;
            tmapobject.aColor = 255;
        }
        if (fileIO.ReadByte() == 1) {
            tmapobject.materialOverride = true;
            tmapobject.rAmb = byteReader(fileIO);
            tmapobject.gAmb = byteReader(fileIO);
            tmapobject.bAmb = byteReader(fileIO);
            tmapobject.sPower = fileIO.ReadFloat();
            tmapobject.rSpec = byteReader(fileIO);
            tmapobject.gSpec = byteReader(fileIO);
            tmapobject.bSpec = byteReader(fileIO);
        }
        tmapobject.meshId = fileIO.ReadShort();
        tmapobject.tCount = fileIO.ReadByte();
        tmapobject.parts = new int[tmapobject.tCount];
        tmapobject.textures = new int[tmapobject.tCount];
        for (int i3 = 0; i3 < tmapobject.tCount; i3++) {
            tmapobject.parts[i3] = fileIO.ReadShort();
            tmapobject.textures[i3] = fileIO.ReadShort();
        }
        tmapobject.dCount = fileIO.ReadByte();
        tmapobject.datanames = new int[tmapobject.dCount];
        tmapobject.datatypes = new int[tmapobject.dCount];
        tmapobject.datavalues = new String[tmapobject.dCount];
        for (int i4 = 0; i4 < tmapobject.dCount; i4++) {
            tmapobject.datanames[i4] = fileIO.ReadShort();
            tmapobject.datatypes[i4] = fileIO.ReadByte();
            switch (tmapobject.datatypes[i4]) {
                case 0:
                    tmapobject.datavalues[i4] = fileIO.ReadBStr();
                    break;
                case 1:
                    tmapobject.datavalues[i4] = new String(new StringBuffer().append("").append((int) fileIO.ReadByte()).toString());
                    break;
                case 2:
                    tmapobject.datavalues[i4] = new String(new StringBuffer().append("").append(fileIO.ReadShort()).toString());
                    break;
                case 3:
                    tmapobject.datavalues[i4] = new String(new StringBuffer().append("").append(fileIO.ReadFloat()).toString());
                    break;
                case 4:
                    tmapobject.datavalues[i4] = new String(new StringBuffer().append("").append(fileIO.ReadInt()).toString());
                    break;
            }
        }
    }

    public int AddObject(TMAPOBJECT tmapobject) {
        if (this.MaxObjCount <= 0) {
            this.MaxObjCount = 10;
            this.GlobalObjects = new TMAPOBJECT[10];
            tmapobject.iListIndex = 0;
            this.GlobalObjects[0] = tmapobject;
            if (this.gObjects != null) {
                if (tmapobject.visCallback != null) {
                    tmapobject.visCallback.ChangeVisibleState(null, tmapobject, 3);
                } else {
                    this.gObjects.addObject(tmapobject.Frame);
                }
            }
            this.globalObjectCount = 1;
            return this.globalObjectCount;
        }
        if (this.globalObjectCount >= this.MaxObjCount) {
            this.MaxObjCount *= 2;
            TMAPOBJECT[] tmapobjectArr = new TMAPOBJECT[this.MaxObjCount];
            System.arraycopy(this.GlobalObjects, 0, tmapobjectArr, 0, this.globalObjectCount);
            this.GlobalObjects = tmapobjectArr;
        }
        tmapobject.iListIndex = this.globalObjectCount;
        TMAPOBJECT[] tmapobjectArr2 = this.GlobalObjects;
        int i = this.globalObjectCount;
        this.globalObjectCount = i + 1;
        tmapobjectArr2[i] = tmapobject;
        if (this.gObjects != null) {
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(null, tmapobject, 3);
            } else {
                this.gObjects.addObject(tmapobject.Frame);
            }
        }
        return this.globalObjectCount;
    }

    public TMAPOBJECT RemoveObject(int i) {
        if (i >= this.globalObjectCount) {
            return null;
        }
        TMAPOBJECT tmapobject = this.GlobalObjects[i];
        if (this.gObjects != null) {
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(null, tmapobject, 2);
            } else if (tmapobject.Frame != null) {
                this.gObjects.removeObject(tmapobject.Frame);
            }
        }
        tmapobject.iListIndex = -1;
        TMAPOBJECT[] tmapobjectArr = this.GlobalObjects;
        TMAPOBJECT[] tmapobjectArr2 = this.GlobalObjects;
        int i2 = this.globalObjectCount - 1;
        this.globalObjectCount = i2;
        tmapobjectArr[i] = tmapobjectArr2[i2];
        this.GlobalObjects[i].iListIndex = i;
        this.GlobalObjects[this.globalObjectCount] = null;
        return tmapobject;
    }

    public void ClearVisList() {
        if (this.cPointer == 0) {
            return;
        }
        for (int i = this.cPointer - 1; i >= 0; i--) {
            if (this.a_VisList[i] != null) {
                DestroyPatch(this.a_VisList[i].id);
                this.a_VisList[i] = null;
            }
        }
        this.cPointer = 0;
    }

    public void formPatch(TMAPPATCH tmappatch) {
        int i = tmappatch.id % this.mapWidth;
        int i2 = tmappatch.id / this.mapWidth;
        int i3 = i * this.patchSize;
        int i4 = i2 * this.patchSize;
        int i5 = 0;
        int i6 = 0;
        float f = this.tileSize / this.patchSize;
        float f2 = 0.0f;
        float f3 = f * this.patchSize;
        for (int i7 = 0; i7 <= this.patchSize; i7++) {
            for (int i8 = 0; i8 <= this.patchSize; i8++) {
                int i9 = i3 + i8 + (((i4 + this.patchSize) - i7) * this.vertsWide);
                tmappatch.mesh.setPatchPtPos(i6, i5, f2, ((this.heightMap[i9] / 255.0f) * (this.maxHeight - this.minHeight)) + this.minHeight, f3);
                int i10 = this.vertexColors[i9];
                tmappatch.mesh.setPatchPtColor(i6, i5, i10 & 255, (i10 >> 8) & 255, (i10 >> 16) & 255, 255, "top");
                i6++;
                f2 += f;
            }
            i6 = 0;
            f2 = 0.0f;
            f3 -= f;
            i5++;
        }
        tmappatch.mesh.updateNormals(1);
        float f4 = 0.0f;
        for (int i11 = 0; i11 <= this.patchSize; i11++) {
            VEC3D vec3d = this.avg_normal;
            VEC3D vec3d2 = this.avg_normal;
            this.avg_normal.z = 0.0f;
            vec3d2.y = 0.0f;
            vec3d.x = 0.0f;
            float f5 = tmappatch.Position.x + f4;
            float f6 = tmappatch.Position.z + (f * this.patchSize);
            GetFaceNormal(f5 - 0.5f, f6 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 - 0.5f, f6 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 - 0.25f, f6 + 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.5f, f6 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.5f, f6 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.25f, f6 - 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            tmappatch.mesh.setPatchPtNormal(i11, 0, this.avg_normal.x, this.avg_normal.y, -this.avg_normal.z);
            VEC3D vec3d3 = this.avg_normal;
            VEC3D vec3d4 = this.avg_normal;
            this.avg_normal.z = 0.0f;
            vec3d4.y = 0.0f;
            vec3d3.x = 0.0f;
            float f7 = tmappatch.Position.z;
            GetFaceNormal(f5 - 0.5f, f7 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 - 0.5f, f7 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 - 0.25f, f7 + 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.5f, f7 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.5f, f7 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f5 + 0.25f, f7 - 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            tmappatch.mesh.setPatchPtNormal(i11, this.patchSize, this.avg_normal.x, this.avg_normal.y, -this.avg_normal.z);
            f4 += f;
        }
        float f8 = f * this.patchSize;
        for (int i12 = 0; i12 < this.patchSize + 1; i12++) {
            VEC3D vec3d5 = this.avg_normal;
            VEC3D vec3d6 = this.avg_normal;
            this.avg_normal.z = 0.0f;
            vec3d6.y = 0.0f;
            vec3d5.x = 0.0f;
            float f9 = tmappatch.Position.x;
            float f10 = tmappatch.Position.z + f8;
            GetFaceNormal(f9 - 0.5f, f10 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f9 - 0.5f, f10 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f9 - 0.25f, f10 + 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f9 + 0.5f, f10 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f9 + 0.5f, f10 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f9 + 0.25f, f10 - 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            tmappatch.mesh.setPatchPtNormal(0, i12, this.avg_normal.x, this.avg_normal.y, -this.avg_normal.z);
            VEC3D vec3d7 = this.avg_normal;
            VEC3D vec3d8 = this.avg_normal;
            this.avg_normal.z = 0.0f;
            vec3d8.y = 0.0f;
            vec3d7.x = 0.0f;
            float f11 = tmappatch.Position.x + (f * this.patchSize);
            GetFaceNormal(f11 - 0.5f, f10 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f11 - 0.5f, f10 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f11 - 0.25f, f10 + 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f11 + 0.5f, f10 + 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f11 + 0.5f, f10 - 0.25f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            GetFaceNormal(f11 + 0.25f, f10 - 0.5f);
            this.avg_normal.x += this.faceNormal.x;
            this.avg_normal.y += this.faceNormal.y;
            this.avg_normal.z += this.faceNormal.z;
            tmappatch.mesh.setPatchPtNormal(this.patchSize, i12, this.avg_normal.x, this.avg_normal.y, -this.avg_normal.z);
            f8 -= f;
        }
    }

    public void AddPatch(TMAPPATCH tmappatch) {
        if (this.cPointer == this.mPointer) {
            TMAPPATCH[] tmappatchArr = new TMAPPATCH[this.mPointer + 300];
            System.arraycopy(this.a_VisList, 0, tmappatchArr, 0, this.cPointer);
            this.a_VisList = tmappatchArr;
            this.mPointer += 300;
        }
        this.a_VisList[this.cPointer] = tmappatch;
        tmappatch.index = this.cPointer;
        this.cPointer++;
    }

    public void LoadPriority(int i) {
        this.loadPriority = i;
    }

    public void run() {
        switch (this.loadState) {
            case 0:
                if (this.file.isLoaded()) {
                    this.loadState++;
                    this.fIO = new FileIO(this, this.file.readAll());
                    break;
                }
            case 1:
                Vector vector = new Vector(this.brushCount + 1);
                Vector vector2 = new Vector(this.brushCount + 1);
                Vector vector3 = new Vector(this.brushCount + 1);
                Vector vector4 = new Vector(this.brushCount + 1);
                Vector vector5 = new Vector(this.brushCount + 1);
                int i = -1;
                this.mapWidth = this.fIO.ReadShort();
                if (this.mapWidth == 9999) {
                    this.mapVer = new String(this.fIO.ReadBytes(7));
                    this.mapWidth = this.fIO.ReadShort();
                } else {
                    this.mapVer = new String("DAT0000");
                }
                this.mapHeight = this.fIO.ReadShort();
                this.patchSize = this.fIO.ReadByte();
                if (this.patchSize < 0) {
                    this.patchSize += 256;
                }
                this.tileSize = this.fIO.ReadShort();
                this.tilesWide = this.mapWidth * this.patchSize;
                this.tilesHigh = this.mapHeight * this.patchSize;
                this.vertsWide = this.mapWidth * (this.patchSize + 1);
                this.vertsHigh = this.mapHeight * (this.patchSize + 1);
                this.mapArea = this.mapWidth * this.mapHeight;
                this.worldWidth = this.mapWidth * this.tileSize;
                this.worldHeight = this.mapHeight * this.tileSize;
                this.faceWidth = this.tileSize / this.patchSize;
                this.maxHeight = this.fIO.ReadFloat();
                this.minHeight = this.fIO.ReadFloat();
                this.hscale = 255.0f / (this.maxHeight - this.minHeight);
                this.playHeight = this.fIO.ReadFloat();
                this.mapName = this.fIO.ReadBStr();
                this.tileSet = this.fIO.ReadBStr();
                this.fIO.ReadBStr();
                this.resPath = this.fIO.ReadBStr();
                if (statics.bLowBandwidth) {
                    this.resPath = new StringBuffer().append("low/").append(this.resPath).toString();
                }
                System.out.println(new StringBuffer().append("resPath: ").append(this.resPath).toString());
                this.brushCount = this.fIO.ReadShort();
                for (int i2 = 0; i2 < this.brushCount; i2++) {
                    int iReadShort = this.fIO.ReadShort();
                    if (iReadShort > i) {
                        i = iReadShort;
                    }
                    vector2.addElement(new Integer(iReadShort));
                    String strReadBStr = this.fIO.ReadBStr();
                    vector4.addElement(this.fIO.ReadBStr());
                    switch (this.fIO.ReadByte()) {
                        case 0:
                            vector.addElement(new Boolean(true));
                            vector3.addElement(new StringBuffer().append(strReadBStr).append(".png").toString());
                            break;
                        case 1:
                            vector.addElement(new Boolean(false));
                            vector3.addElement(new StringBuffer().append(strReadBStr).append(".wpg").toString());
                            break;
                        case 2:
                            vector.addElement(new Boolean(false));
                            vector3.addElement(new StringBuffer().append(strReadBStr).append(".wjp").toString());
                            break;
                    }
                }
                this.brushList = new String[i + 1];
                this.alphaList = new String[i + 1];
                this.blendFlag = new boolean[i + 1];
                for (int i3 = 0; i3 < this.brushCount; i3++) {
                    int iIntValue = ((Integer) vector2.elementAt(i3)).intValue();
                    this.brushList[iIntValue] = (String) vector3.elementAt(i3);
                    this.alphaList[iIntValue] = (String) vector4.elementAt(i3);
                    this.blendFlag[iIntValue] = ((Boolean) vector.elementAt(i3)).booleanValue();
                }
                vector2.removeAllElements();
                vector3.removeAllElements();
                vector4.removeAllElements();
                vector.removeAllElements();
                vector5.removeAllElements();
                if (this.mapVer.startsWith("DAT101") && this.fIO.ReadByte() > 0) {
                    int iReadShort2 = this.fIO.ReadShort();
                    int iReadShort3 = this.fIO.ReadShort();
                    this.wmWidth = iReadShort2 + 1;
                    this.wmHeight = iReadShort3 + 1;
                    this.weightMap = new char[(this.wmWidth + 1) * (this.wmHeight + 1)];
                    for (int i4 = 0; i4 <= iReadShort3; i4++) {
                        for (int i5 = 0; i5 <= iReadShort2; i5++) {
                            this.weightMap[i5 + (i4 * this.wmWidth)] = (char) byteReader(this.fIO);
                        }
                    }
                }
                this.textureCount = this.fIO.ReadShort();
                this.textureList = new String[this.textureCount];
                this.a_Textures = new WTBitmap[this.textureCount];
                for (int i6 = 0; i6 < this.textureCount; i6++) {
                    this.textureList[i6] = this.fIO.ReadBStr();
                    this.a_Textures[i6] = this.Parent.wt.createBitmap(new StringBuffer().append(this.resPath).append(this.textureList[i6]).toString(), statics.READ_TYPE);
                    this.a_Textures[i6].setName(new StringBuffer().append(this.resPath).append(this.textureList[i6]).toString());
                }
                this.partCount = this.fIO.ReadShort();
                this.partList = new String[this.partCount];
                for (int i7 = 0; i7 < this.partCount; i7++) {
                    this.partList[i7] = this.fIO.ReadBStr();
                }
                this.dataCount = this.fIO.ReadShort();
                this.dataList = new String[this.dataCount];
                for (int i8 = 0; i8 < this.dataCount; i8++) {
                    this.dataList[i8] = this.fIO.ReadBStr();
                }
                this.meshCount = this.fIO.ReadShort();
                this.meshList = new String[this.meshCount];
                for (int i9 = 0; i9 < this.meshCount; i9++) {
                    this.meshList[i9] = this.fIO.ReadBStr();
                }
                this.globalObjectCount = this.fIO.ReadShort();
                this.GlobalObjects = new TMAPOBJECT[this.globalObjectCount * 2];
                this.MaxObjCount = this.globalObjectCount * 2;
                for (int i10 = 0; i10 < this.globalObjectCount; i10++) {
                    this.GlobalObjects[i10] = this.Parent.getmapobj();
                    this.GlobalObjects[i10].init(this);
                    this.GlobalObjects[i10].iListIndex = i10;
                    readObject(this.fIO, this.GlobalObjects[i10], -1);
                    if (this.Parent.LoaderCallback != null) {
                        this.Parent.LoaderCallback.ObjectLoadEvent(this, this.GlobalObjects[i10], -1);
                    }
                }
                this.tileList = new char[this.tilesWide * this.tilesHigh];
                this.meshNormals = new XYZ_Vector[(this.tilesWide * this.tilesHigh * 2) + 1];
                this.oddtri = this.tilesWide * this.tilesHigh;
                this.heightMap = new int[this.vertsWide * this.vertsHigh];
                this.vertexColors = new int[this.vertsWide * this.vertsHigh];
                this.patchList = new TMAPPATCH[this.mapWidth * this.mapHeight];
                this.VisiblePatches = new boolean[this.mapWidth * this.mapHeight];
                this.doneReading = false;
                this.loadState++;
                this.Parent.wt.outDebugString("Loading Patches...");
                this.s_maploadstatus = "Running area scan...";
                break;
            case 2:
                int iReadShort4 = this.fIO.ReadShort();
                int i11 = 0;
                while (!this.fIO.eof && iReadShort4 >= 0 && !this.doneReading) {
                    int i12 = iReadShort4 % this.mapWidth;
                    int i13 = iReadShort4 / this.mapWidth;
                    this.VisiblePatches[iReadShort4] = false;
                    this.patchList[iReadShort4] = this.Parent.getmappatch();
                    if (this.patchList[iReadShort4] == null) {
                        this.patchList[iReadShort4] = new TMAPPATCH();
                    }
                    this.patchList[iReadShort4].init(iReadShort4, i12, i13, this);
                    this.patchList[iReadShort4].Position.x = i12 * this.tileSize;
                    this.patchList[iReadShort4].Position.z = i13 * this.tileSize;
                    if (iReadShort4 == 0) {
                        this.doneReading = true;
                    }
                    this.patchList[iReadShort4].North = (int) this.fIO.ReadFloat();
                    this.patchList[iReadShort4].East = (int) this.fIO.ReadFloat();
                    this.patchList[iReadShort4].South = (int) this.fIO.ReadFloat();
                    this.patchList[iReadShort4].West = (int) this.fIO.ReadFloat();
                    if (this.mapVer.startsWith("DAT101") && this.fIO.ReadByte() == 0) {
                        this.patchList[iReadShort4].Hidden = true;
                    }
                    int i14 = i12 * this.patchSize;
                    int i15 = i13 * this.patchSize;
                    if (this.patchList[iReadShort4].Hidden) {
                        for (int i16 = 0; i16 < this.patchSize; i16++) {
                            for (int i17 = 0; i17 < this.patchSize; i17++) {
                                this.tileList[i14 + i17 + ((i15 + i16) * this.tilesWide)] = 65535;
                            }
                        }
                    } else {
                        for (int i18 = 0; i18 < this.patchSize; i18++) {
                            try {
                                for (int i19 = 0; i19 < this.patchSize; i19++) {
                                    this.tileList[i14 + i19 + ((i15 + i18) * this.tilesWide)] = (char) this.fIO.ReadByte();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            break;
                        }
                        boolean zStartsWith = this.mapVer.startsWith("DAT101A");
                        for (int i20 = 0; i20 <= this.patchSize; i20++) {
                            try {
                                for (int i21 = 0; i21 <= this.patchSize; i21++) {
                                    this.heightMap[i14 + i21 + ((i15 + i20) * this.vertsWide)] = this.fIO.ReadByte();
                                    if (this.heightMap[i14 + i21 + ((i15 + i20) * this.vertsWide)] < 0) {
                                        int[] iArr = this.heightMap;
                                        int i22 = i14 + i21 + ((i15 + i20) * this.vertsWide);
                                        iArr[i22] = iArr[i22] + 256;
                                    }
                                    if (zStartsWith) {
                                        this.vertexColors[i14 + i21 + ((i15 + i20) * this.vertsWide)] = this.fIO.ReadInt();
                                    } else {
                                        this.vertexColors[i14 + i21 + ((i15 + i20) * this.vertsWide)] = -16777217;
                                    }
                                }
                            } catch (Exception e2) {
                                e2.printStackTrace();
                            }
                        }
                    }
                    int iReadShort5 = this.fIO.ReadShort();
                    if (iReadShort5 > 0) {
                        for (int i23 = 0; i23 < iReadShort5; i23++) {
                            try {
                                TMAPOBJECT tmapobject = this.Parent.getmapobj();
                                tmapobject.iListIndex = i23;
                                tmapobject.ParentPatch = this.patchList[iReadShort4];
                                tmapobject.init(this);
                                readObject(this.fIO, tmapobject, iReadShort4);
                                if (this.Parent.LoaderCallback != null) {
                                    this.Parent.LoaderCallback.ObjectLoadEvent(this, tmapobject, iReadShort4);
                                }
                                this.patchList[iReadShort4].AddObject(tmapobject);
                            } catch (Exception e3) {
                                e3.printStackTrace();
                            }
                        }
                    }
                    i11++;
                    if (this.asyncLoad == 0 || i11 < this.loadPriority) {
                        iReadShort4 = this.fIO.ReadShort();
                    }
                    break;
                }
                this.saveState = 0;
                this.loadState++;
                break;
            case 3:
                this.loadState++;
                break;
            case 4:
                this.Parent.wt.outDebugString("Loading Base Textures...");
                this.s_maploadstatus = "Analyzing ground patterns...";
                this.tSetRef = this.Parent.UseTileset(this.tileSet);
                if (this.tSetRef == null) {
                    this.tSetRef = this.Parent.MakeTileset(this.tileSet, this.brushCount);
                }
                this.saveState = 0;
                this.tileManager = new TileTree(this.tSetRef.iTileSize, this.tSetRef.iTileSize, 32);
                LoadBrushes();
                this.loadState++;
            case 5:
                if (this.saveState == 0 || brushesLoaded()) {
                    LoadBrushes();
                }
                break;
            case 6:
                if (brushesLoaded()) {
                    this.saveState = 0;
                    this.loadState++;
                    this.Parent.wt.outDebugString("Generating Blending Textures...");
                    this.s_maploadstatus = "Fractalizing Scanned Landscape...";
                }
                break;
            case 7:
                if (this.blendingThreads == 0) {
                    GenerateTileBitmaps();
                }
                break;
            case 8:
                if (this.blendingThreads == 0) {
                    this.tileManager.delete();
                    this.tileManager = null;
                    this.file = null;
                    this.fIO = null;
                    this.bLoaded = true;
                    System.gc();
                    this.Parent.wt.outDebugString("Map Loading Complete.");
                    this.s_maploadstatus = "Area Scan Complete.";
                }
                break;
        }
    }

    public boolean brushesLoaded() {
        if (!this.tileManager.isBrushLoaded(this.Parent.wt)) {
            return false;
        }
        for (int i = 0; i < this.brushCount; i++) {
            if (this.tSetRef.a_Images[i] != null && !this.tSetRef.a_Images[i].isLoaded()) {
                return false;
            }
        }
        return true;
    }

    public void PutMesh(TMAPPATCH tmappatch) {
        CCacheNode cCacheNodeGetFromPool = this.pcache.GetFromPool();
        cCacheNodeGetFromPool.mesh = tmappatch.mesh;
        cCacheNodeGetFromPool.objectgroup = tmappatch.frame;
        cCacheNodeGetFromPool.meshgroup = tmappatch.meshFrame;
        this.gLandscape.removeObject(tmappatch.meshFrame);
        this.gObjects.removeObject(tmappatch.frame);
        for (int i = tmappatch.ObjCount - 1; i >= 0; i--) {
            TMAPOBJECT tmapobject = tmappatch.ObjectList[i];
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(tmappatch, tmapobject, 0);
            } else if (tmapobject.Frame != null) {
                tmappatch.frame.removeObject(tmapobject.Frame);
            }
        }
        cCacheNodeGetFromPool.id = tmappatch.id;
        this.pcache.push(cCacheNodeGetFromPool);
        tmappatch.patchState = (byte) -1;
        tmappatch.meshFrame = null;
        tmappatch.frame = null;
        tmappatch.mesh = null;
    }

    public void GenerateTileBitmaps() {
        int i = 0;
        while (this.saveState < this.mapArea) {
            int i2 = this.saveState % this.mapWidth;
            int i3 = this.saveState / this.mapWidth;
            int i4 = i2 * this.patchSize;
            int i5 = i3 * this.patchSize;
            for (int i6 = 0; i6 < this.patchSize; i6++) {
                for (int i7 = 0; i7 < this.patchSize; i7++) {
                    TTILENODE child = null;
                    char c = this.tileList[i4 + i7 + ((i5 + i6) * this.tilesWide)];
                    if (c != 65535 && this.blendFlag[c]) {
                        int i8 = (i4 + i7) + 1 >= this.tilesWide ? 0 : 1;
                        int i9 = (i5 + i6) + 1 >= this.tilesHigh ? 0 : 1;
                        char c2 = this.tileList[i4 + i7 + ((i5 + i6 + i9) * this.tilesWide)];
                        if (c2 == 65535 || !this.blendFlag[c2]) {
                            c2 = c;
                        }
                        char c3 = this.tileList[i4 + i7 + i8 + ((i5 + i6 + i9) * this.tilesWide)];
                        if (c3 == 65535 || !this.blendFlag[c3]) {
                            c3 = c;
                        }
                        char c4 = this.tileList[i4 + i7 + i8 + ((i5 + i6) * this.tilesWide)];
                        if (c4 == 65535 || !this.blendFlag[c4]) {
                            c4 = c;
                        }
                        try {
                            child = this.tSetRef.tileData.children[c2].children[c3].children[c].children[c4];
                        } catch (Exception unused) {
                        }
                        if (child == null) {
                            child = this.tSetRef.tileData.getChild(c2).getChild(c3).getChild(c).getChild(c4);
                            WTBitmap wTBitmapCreateBlankBitmap = this.Parent.wt.createBlankBitmap(this.tSetRef.iTileSize, this.tSetRef.iTileSize);
                            blendMaker blendmaker = new blendMaker(this);
                            blendmaker.parent = this;
                            blendmaker.tsetref = this.tSetRef;
                            blendmaker.a = (byte) c2;
                            blendmaker.b = (byte) c3;
                            blendmaker.c = (byte) c;
                            blendmaker.d = (byte) c4;
                            blendmaker.destbmp = wTBitmapCreateBlankBitmap;
                            blendmaker.tnode = child;
                            blendmaker.ttree = this.tileManager;
                            this.blendingThreads++;
                            this.s_maploadstatus = this.tSetRef.CheckSheets();
                            if (this.asyncLoad == 0) {
                                blendmaker.run();
                            } else {
                                blendmaker.start();
                            }
                        }
                        this.patchList[this.saveState].tilerefs[i7 + (i6 * this.patchSize)] = child;
                    } else if (c != 65535 && c != this.invBrush) {
                        TTILENODE child2 = this.tSetRef.tileData.getChild(c);
                        if (child2.tileRef == null) {
                            int i10 = 0;
                            while (true) {
                                if (i10 >= c) {
                                    break;
                                }
                                if (this.brushList[i10] == this.brushList[c]) {
                                    child2.tileRef = this.tSetRef.tileData.getChild(i10).tileRef;
                                    break;
                                }
                                i10++;
                            }
                            if (child2.tileRef == null) {
                                this.s_maploadstatus = this.tSetRef.CheckSheets();
                                this.tSetRef.AddTile(child2, this.tSetRef.a_Images[c]);
                            }
                        }
                        this.patchList[this.saveState].tilerefs[i7 + (i6 * this.patchSize)] = child2;
                    }
                    if (this.blendingThreads > 0) {
                        return;
                    }
                }
            }
            this.saveState++;
            i++;
            if (this.asyncLoad != 0 && i >= this.loadPriority) {
                return;
            }
        }
        this.loadState++;
    }

    public int GetMesh(TMAPPATCH tmappatch) {
        tmappatch.patchState = (byte) 0;
        CCacheNode cCacheNodePop = this.pcache.pop(tmappatch.id);
        if (cCacheNodePop == null) {
            WTModel wTModelCreatePatch = this.Parent.wt.createPatch(this.patchSize + 1, this.patchSize + 1, 1.0f, 1.0f, 0.0f, 0.0f);
            wTModelCreatePatch.setName("terrain patch");
            tmappatch.frame = this.Parent.wt.createGroup();
            tmappatch.frame.setName("terrain objects");
            tmappatch.meshFrame = this.Parent.wt.createGroup();
            tmappatch.meshFrame.setName("terrain piece");
            tmappatch.meshFrame.attach(wTModelCreatePatch);
            tmappatch.mesh = wTModelCreatePatch;
        } else {
            if (cCacheNodePop.id == tmappatch.id) {
                tmappatch.patchState = (byte) 1;
            }
            tmappatch.frame = cCacheNodePop.objectgroup;
            tmappatch.meshFrame = cCacheNodePop.meshgroup;
            tmappatch.mesh = cCacheNodePop.mesh;
            cCacheNodePop.objectgroup = null;
            cCacheNodePop.meshgroup = null;
            cCacheNodePop.mesh = null;
            cCacheNodePop.id = -1;
            this.pcache.AddToPool(cCacheNodePop);
        }
        this.gObjects.addObject(tmappatch.frame);
        tmappatch.frame.setPosition(tmappatch.Position.x, 0.0f, tmappatch.Position.z);
        for (int i = tmappatch.ObjCount - 1; i >= 0; i--) {
            TMAPOBJECT tmapobject = tmappatch.ObjectList[i];
            if (tmapobject.visCallback != null) {
                tmapobject.visCallback.ChangeVisibleState(tmappatch, tmapobject, 1);
            } else if (tmapobject.Frame != null) {
                tmappatch.frame.addObject(tmapobject.Frame);
            }
        }
        if (!tmappatch.Hidden) {
            this.gLandscape.addObject(tmappatch.meshFrame);
            tmappatch.meshFrame.setPosition(tmappatch.Position.x, 0.0f, tmappatch.Position.z);
        } else {
            tmappatch.patchState = (byte) 1;
        }
        return tmappatch.patchState;
    }

    public boolean readMap(String str, int i) {
        this.mFile = str;
        this.file = this.Parent.wt.readFile(this.mFile, statics.READ_TYPE);
        this.file.setName(new StringBuffer().append("MAP FILE:  ").append(this.mFile).toString());
        this.asyncLoad = i;
        this.bLoading = false;
        this.bLoaded = false;
        return true;
    }

    public final void CleanGroup(WTGroup wTGroup) {
        if (wTGroup == null) {
            return;
        }
        wTGroup.setUserData("");
        wTGroup.detach();
        while (wTGroup.getChildCount() > 0) {
            WTGroup childByIndex = wTGroup.getChildByIndex(0);
            childByIndex.getName();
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
