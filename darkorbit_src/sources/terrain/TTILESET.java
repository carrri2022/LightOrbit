package terrain;

import dark.statics;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TTILESET.class */
public class TTILESET {
    private float txl;
    public WT pWt;
    public WTBitmap[] a_Images;
    public WTBitmap[] sheets;
    public WTBitmap hiddenTexture;
    public TTILENODE tileData;
    public int refCount = 0;
    public int brushCount;
    public int nextTile;
    public int numSheets;
    public int slotCount;
    public int iBitmapSize;
    public int iTileSize;
    public int iMaxSheets;
    public String name;

    public TTILESET(WT wt, String str, int i) {
        this.pWt = wt;
        this.name = str;
        this.brushCount = i;
        this.tileData = new TTILENODE(this.brushCount);
        WTModel wTModelCreatePlane = this.pWt.createPlane(1.0f, 1.0f);
        this.slotCount = 8;
        this.iBitmapSize = 512;
        this.iTileSize = statics.bLowBandwidth ? 32 : 64;
        this.iMaxSheets = 64;
        this.sheets = new WTBitmap[this.iMaxSheets];
        int i2 = 0;
        do {
            this.sheets[i2] = wt.createBlankBitmap(this.iBitmapSize, this.iBitmapSize);
            this.sheets[i2].setColor(100, 0, 20);
            this.sheets[i2].setColorKey(255, 0, 255);
            wTModelCreatePlane.setTexture(this.sheets[i2]);
            i2--;
        } while (i2 > -1);
        this.hiddenTexture = wt.createBlankBitmap(16, 16);
        this.hiddenTexture.setColor(255, 0, 255);
        this.hiddenTexture.setColorKey(255, 0, 255);
        wTModelCreatePlane.setTexture(this.hiddenTexture);
        this.numSheets = 1;
        this.nextTile = 0;
        this.a_Images = new WTBitmap[this.brushCount];
    }

    public void AddTile(TTILENODE ttilenode, WTBitmap wTBitmap) {
        ttilenode.tileRef = new TTILEDEF();
        ttilenode.tileRef.sheetIdx = (byte) (this.numSheets - 1);
        ttilenode.tileRef.slotIdx = (byte) this.nextTile;
        this.txl = 1.0f / this.iBitmapSize;
        ttilenode.tileRef.u0 = (((this.nextTile % this.slotCount) * this.iTileSize) + 0.5f) * this.txl;
        ttilenode.tileRef.u1 = ttilenode.tileRef.u0 + ((this.iTileSize - 1) * this.txl);
        ttilenode.tileRef.v0 = (((this.nextTile / this.slotCount) * this.iTileSize) + 0.5f) * this.txl;
        ttilenode.tileRef.v1 = ttilenode.tileRef.v0 + ((this.iTileSize - 1) * this.txl);
        this.sheets[this.numSheets - 1].copyRect(wTBitmap, 0, -1, -1, -1, -1, (this.nextTile % this.slotCount) * this.iTileSize, (this.nextTile / this.slotCount) * this.iTileSize, this.iTileSize, this.iTileSize);
        this.nextTile++;
    }

    public String CheckSheets() {
        String string = null;
        if (this.nextTile == this.slotCount * this.slotCount) {
            if (this.sheets[this.numSheets] == null) {
                string = new StringBuffer().append("Scanning terrain features...").append(this.numSheets + 1).toString();
                this.pWt.outDebugString("Making new sheet");
                this.sheets[this.numSheets] = this.pWt.createBlankBitmap(this.iBitmapSize, this.iBitmapSize);
                this.sheets[this.numSheets].setColor(100, 50, 80);
                this.sheets[this.numSheets].setColorKey(255, 0, 255);
            }
            this.numSheets++;
            this.nextTile = 0;
        }
        return string;
    }

    public void delete() {
        this.pWt = null;
        for (int i = this.numSheets - 1; i >= 0; i--) {
            this.sheets[i].destroy();
        }
        cleanBitmaps();
        this.sheets = null;
    }

    public void cleanBitmaps() {
        if (this.a_Images != null) {
            for (int length = this.a_Images.length - 1; length >= 0; length--) {
                if (this.a_Images[length] != null) {
                    this.a_Images[length].destroy();
                }
            }
        }
        this.a_Images = null;
    }
}
