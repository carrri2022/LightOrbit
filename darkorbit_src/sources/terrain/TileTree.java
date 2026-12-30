package terrain;

import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TileTree.class */
public class TileTree {
    int m_tileWidth;
    int m_tileHeight;
    int m_tileTypeCount;
    int m_brushNum;
    Brush[] m_brushes = new Brush[1];
    int m_uniqueTiles = 0;
    TileNode root = new TileNode(this);

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TileTree$Brush.class */
    private class Brush {
        UberImage srcImage;
        UberImage alphaImage;
        int val;
        final TileTree this$0;

        public Brush(TileTree tileTree, WT wt, String str, int i) {
            this.this$0 = tileTree;
            tileTree.getClass();
            this.val = i;
            this.srcImage = new UberImage(wt, str);
            this.alphaImage = null;
        }

        public Brush(TileTree tileTree, WT wt, String str, String str2, int i) {
            this.this$0 = tileTree;
            tileTree.getClass();
            this.val = i;
            this.srcImage = new UberImage(wt, str);
            this.alphaImage = new UberImage(wt, str2);
        }

        public boolean isLoaded(WT wt) {
            return this.alphaImage == null ? this.srcImage.isLoaded(wt) : this.srcImage.isLoaded(wt) && this.alphaImage.isLoaded(wt);
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TileTree$TileNode.class */
    private class TileNode {
        TileNode[] children;
        int used;
        int topleft;
        int topright;
        int bottomleft;
        int bottomright;
        WTBitmap bmp;
        final TileTree this$0;

        public TileNode getChild(int i) {
            if (this.children[i] == null) {
                this.children[i] = new TileNode(this.this$0);
            }
            return this.children[i];
        }

        public TileNode(TileTree tileTree) {
            this.this$0 = tileTree;
            tileTree.getClass();
            this.used = 0;
            this.bmp = null;
            this.children = new TileNode[tileTree.m_tileTypeCount];
            this.used = 0;
        }
    }

    public TileTree(int i, int i2, int i3) {
        this.m_tileWidth = i;
        this.m_tileHeight = i2;
        this.m_tileTypeCount = i3;
    }

    public boolean isBrushLoaded(WT wt) {
        for (int i = 0; i < this.m_brushNum; i++) {
            if (!this.m_brushes[i].isLoaded(wt)) {
                return false;
            }
        }
        return true;
    }

    private TileNode getTileNode(int i, int i2, int i3, int i4) {
        TileNode child = null;
        try {
            child = this.root.children[i].children[i2].children[i3].children[i4];
        } catch (Exception unused) {
        }
        if (child == null) {
            child = this.root.getChild(i).getChild(i2).getChild(i3).getChild(i4);
        }
        return child;
    }

    public int getUniqueTileNumber() {
        return this.m_uniqueTiles;
    }

    private byte[] getBitmapData(int i) {
        for (int i2 = 0; i2 < this.m_brushNum; i2++) {
            if (this.m_brushes[i2].val == i) {
                return this.m_brushes[i2].srcImage.pngBitmapData;
            }
        }
        return null;
    }

    private byte[] getAlphaData(int i) {
        for (int i2 = 0; i2 < this.m_brushNum; i2++) {
            if (this.m_brushes[i2].val == i) {
                return this.m_brushes[i2].alphaImage.pngBitmapData;
            }
        }
        return null;
    }

    public void resetTiles() {
        this.root = new TileNode(this);
        this.m_uniqueTiles = 0;
    }

    public void addBrush(WT wt, String str, String str2, int i) {
        Brush[] brushArr = new Brush[this.m_brushNum + 1];
        for (int i2 = 0; i2 < this.m_brushNum; i2++) {
            brushArr[i2] = this.m_brushes[i2];
        }
        brushArr[this.m_brushNum] = new Brush(this, wt, str, str2, i);
        this.m_brushNum++;
        this.m_brushes = brushArr;
    }

    public void addBrush(WT wt, String str, int i) {
        Brush[] brushArr = new Brush[this.m_brushNum + 1];
        for (int i2 = 0; i2 < this.m_brushNum; i2++) {
            brushArr[i2] = this.m_brushes[i2];
        }
        brushArr[this.m_brushNum] = new Brush(this, wt, str, i);
        this.m_brushNum++;
        this.m_brushes = brushArr;
    }

    public void delete() {
        resetTiles();
    }

    public WTBitmap getTileNoBlend(WT wt, byte b, byte b2, byte b3, byte b4) {
        if (this.root == null) {
            this.root = new TileNode(this);
        }
        TileNode tileNode = getTileNode(b, b2, b3, b4);
        if (tileNode.used == 0) {
            byte[] bitmapData = getBitmapData(b);
            tileNode.bmp = wt.createBlankBitmap(this.m_tileWidth, this.m_tileHeight);
            tileNode.bmp.copyRectFromByteArray(bitmapData);
            this.m_uniqueTiles++;
        }
        tileNode.used = 1;
        return tileNode.bmp;
    }

    public WTBitmap getTile(WTBitmap wTBitmap, byte b, byte b2, byte b3, byte b4, int i) {
        int i2;
        TileNode tileNode = getTileNode(b, b2, b3, b4);
        if (tileNode.used == 0) {
            getBitmapData(b);
            getBitmapData(b2);
            getBitmapData(b3);
            getBitmapData(b4);
            byte[] bArr = new byte[this.m_tileWidth * this.m_tileHeight * 4];
            int[] iArr = new int[3];
            int i3 = b2 != b ? 1 + 1 : 1;
            if (b3 != b2 && b3 != b) {
                i3++;
            }
            if (b4 != b && b4 != b2 && b4 != b3) {
                i3++;
            }
            int[][] iArr2 = new int[i3][2];
            int i4 = 0;
            iArr2[0][0] = b;
            iArr2[0][1] = 1 | (b <= b2 ? 2 : 0) | (b <= b3 ? 4 : 0) | (b <= b4 ? 8 : 0);
            if (b2 != b) {
                i4 = 0 + 1;
                iArr2[i4][0] = b2;
                iArr2[i4][1] = 2 | (b2 <= b ? 1 : 0) | (b2 <= b3 ? 4 : 0) | (b2 <= b4 ? 8 : 0);
            }
            if (b3 != b2 && b3 != b) {
                i4++;
                iArr2[i4][0] = b3;
                iArr2[i4][1] = 4 | (b3 <= b ? 1 : 0) | (b3 <= b2 ? 2 : 0) | (b3 <= b4 ? 8 : 0);
            }
            if (b4 != b2 && b4 != b && b4 != b3) {
                int i5 = i4 + 1;
                iArr2[i5][0] = b4;
                iArr2[i5][1] = 8 | (b4 <= b ? 1 : 0) | (b4 <= b2 ? 2 : 0) | (b4 <= b3 ? 4 : 0);
            }
            int[] iArr3 = new int[2];
            switch (i3) {
                case 1:
                    break;
                case 2:
                    iArr3[0] = iArr2[0][0];
                    iArr3[1] = iArr2[0][1];
                    if (iArr2[0][0] > iArr2[1][0]) {
                        iArr2[0][0] = iArr2[1][0];
                        iArr2[0][1] = iArr2[1][1];
                        iArr2[1][0] = iArr3[0];
                        iArr2[1][1] = iArr3[1];
                    }
                    break;
                default:
                    for (int i6 = 0; i6 < i3; i6++) {
                        for (int i7 = 0; i7 < i3; i7++) {
                            if (iArr2[i6][0] < iArr2[i7][0]) {
                                iArr3[0] = iArr2[i6][0];
                                iArr3[1] = iArr2[i6][1];
                                iArr2[i6][0] = iArr2[i7][0];
                                iArr2[i6][1] = iArr2[i7][1];
                                iArr2[i7][0] = iArr3[0];
                                iArr2[i7][1] = iArr3[1];
                            }
                        }
                    }
                    break;
            }
            int i8 = this.m_tileWidth * 4;
            for (int i9 = 0; i9 < i3; i9++) {
                byte[] alphaData = getAlphaData(iArr2[i9][0]);
                byte[] bitmapData = getBitmapData(iArr2[i9][0]);
                int i10 = ((this.m_tileWidth * (iArr2[i9][1] % 4)) + (i8 * this.m_tileHeight * (iArr2[i9][1] / 4))) * 4;
                for (int i11 = 0; i11 < this.m_tileHeight; i11++) {
                    for (int i12 = 0; i12 < this.m_tileWidth; i12++) {
                        int i13 = (i12 + (i11 * this.m_tileWidth)) * 4;
                        if (alphaData != null) {
                            i2 = alphaData[i10 + ((i12 + (i11 * i8)) * 4)];
                            if (i2 < 0) {
                                i2 += 256;
                            }
                        } else {
                            i2 = 1;
                        }
                        if (i9 == 0 || i2 == 255 || iArr2[i9][1] == 15) {
                            bArr[i13] = bitmapData[i13];
                            bArr[i13 + 1] = bitmapData[i13 + 1];
                            bArr[i13 + 2] = bitmapData[i13 + 2];
                        } else if (i2 != 0 && iArr2[i9][1] != 0) {
                            int i14 = 0;
                            do {
                                int i15 = bitmapData[i13 + i14];
                                int i16 = bArr[i13 + i14];
                                if (i15 < 0) {
                                    i15 += 256;
                                }
                                if (i16 < 0) {
                                    i16 += 256;
                                }
                                bArr[i13 + i14] = (byte) (((i15 * i2) + (i16 * (256 - i2))) / 256);
                                i14++;
                            } while (i14 < 3);
                        }
                    }
                }
            }
            tileNode.bmp = wTBitmap;
            tileNode.bmp.copyRectFromByteArray(bArr);
            this.m_uniqueTiles++;
        }
        tileNode.used = 1;
        return tileNode.bmp;
    }
}
