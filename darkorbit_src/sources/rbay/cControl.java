package rbay;

import dark.statics;
import pStats.cBmpSquareStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cControl.class */
public abstract class cControl {
    WT Wt;
    WTBitmap bmpSrc;
    cRBay pBay;
    int mouseX;
    int mouseY;
    int xPos;
    int yPos;
    boolean bLMBPressed;
    boolean bLMBstatechange;
    boolean bMouseMoved;

    WTBitmap pasteImage(WTBitmap wTBitmap, int i, int i2, String str) {
        return pasteImage(wTBitmap, i, i2, str, -1, -1, -1);
    }

    WTBitmap pasteImage(WTBitmap wTBitmap, int i, int i2, String str, int i3, int i4, int i5) {
        cBmpSquareStats stats = getStats(str);
        if (stats.b_valid) {
            if (wTBitmap == null) {
                wTBitmap = this.Wt.createBlankBitmap(stats.w + Math.max(i, 0), stats.h + Math.max(i2, 0));
            }
            if (i < 0) {
                i = wTBitmap.getWidth() + i;
            }
            if (i2 < 0) {
                i2 = wTBitmap.getHeight() + i2;
            }
            if (i3 >= 0 && i4 >= 0 && i5 >= 0) {
                wTBitmap.setDrawColor(i3, i4, i5);
                wTBitmap.drawFillRect(i, i2, stats.w, stats.h);
            }
            wTBitmap.copyRect(this.bmpSrc, 0, stats.x, stats.y, stats.w, stats.h, i, i2, stats.w, stats.h);
        }
        return wTBitmap;
    }

    abstract void redraw();

    cControl(int i, int i2) {
        this.xPos = i;
        this.yPos = i2;
    }

    public void setMouseState(int i, boolean z, int i2, int i3) {
        if (i == 1) {
            if (this.bLMBPressed != z) {
                this.bLMBstatechange = true;
            }
            this.bLMBPressed = z;
        }
        if (i2 == this.mouseX && i3 == this.mouseY) {
            this.bMouseMoved = false;
        } else {
            this.bMouseMoved = true;
        }
        this.mouseX = i2;
        this.mouseY = i3;
    }

    abstract boolean update();

    static final cBmpSquareStats getStats(String str) {
        return (cBmpSquareStats) statics.parent.statistics.getStatsRef("pStats.cBmpSquareStats", statics.s_baybmpsFile, str);
    }

    void delete() {
        this.Wt = null;
        this.bmpSrc = null;
        this.pBay = null;
    }

    void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        this.Wt = wt;
        this.bmpSrc = wTBitmap;
        this.pBay = crbay;
    }
}
