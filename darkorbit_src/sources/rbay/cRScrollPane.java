package rbay;

import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cRScrollPane.class */
public class cRScrollPane {
    private WTBitmap src;
    private WTBitmap dst;
    private int rowsize;
    private int w;
    private int h;
    private int srcWid;
    private int srcHeight;
    private int xNew;
    private int yNew;
    private int x;
    private int y;
    private int maxY;
    private int dx;
    private int dy;
    private int iScrollToY;
    private int maxw;
    private int maxh;

    void changeSourceBitmap(WTBitmap wTBitmap) {
        if (wTBitmap == null || this.dst == null) {
            return;
        }
        this.iScrollToY = -1;
        this.src = wTBitmap;
        this.dst.setDrawColor(0, 0, 0);
        this.dst.drawFillRect(this.dx, this.dy, this.w, this.h);
        this.w = Math.min(this.dst.getWidth(), this.src.getWidth());
        this.h = Math.min(this.dst.getHeight(), this.src.getHeight());
        if (this.maxw > 0) {
            this.w = Math.min(this.maxw, this.w);
        }
        if (this.maxh > 0) {
            this.h = Math.min(this.maxh, this.h);
        }
        this.maxY = Math.max(0, this.src.getHeight() - this.h);
        this.iScrollToY = -1;
        if (this.yNew > this.maxY) {
            this.yNew = this.maxY;
        }
        update(true);
    }

    cRScrollPane() {
    }

    void smoothScrollTo(int i) {
        int i2 = i * this.rowsize;
        this.iScrollToY = Math.max(i2, 0);
        this.iScrollToY = Math.min(i2, this.maxY);
    }

    void update() {
        update(false);
    }

    void update(boolean z) {
        if (this.iScrollToY >= 0) {
            if (Math.abs(this.iScrollToY - this.y) < 24) {
                this.yNew = this.iScrollToY;
                this.iScrollToY = -1;
            } else if (this.iScrollToY < this.y) {
                this.yNew = this.y - 24;
            } else if (this.iScrollToY > this.y) {
                this.yNew = this.y + 24;
            }
        }
        if (!z && this.yNew == this.y && this.xNew == this.x) {
            return;
        }
        this.x = this.xNew;
        this.y = this.yNew;
        if (this.dst == null || this.src == null) {
            return;
        }
        this.dst.copyRect(this.src, 0, this.x, this.y, this.w, this.h, this.dx, this.dy, this.w, this.h);
    }

    void scrollUp(int i) {
        this.iScrollToY = -1;
        this.yNew = Math.max(0, this.y - i);
    }

    void scrollTo(int i) {
        this.iScrollToY = -1;
        int i2 = i * this.rowsize;
        if (i2 < 0 || i2 > this.maxY) {
            return;
        }
        this.yNew = i2;
    }

    int getRow(int i, int i2) {
        return ((i2 - this.dy) + this.y) / this.rowsize;
    }

    void init(WTBitmap wTBitmap, WTBitmap wTBitmap2, int i, int i2, int i3, int i4, int i5) {
        this.iScrollToY = -1;
        this.dx = i2;
        this.dy = i3;
        this.src = wTBitmap;
        this.dst = wTBitmap2;
        this.rowsize = i;
        this.maxw = i4;
        this.maxh = i5;
        if (wTBitmap == null || wTBitmap2 == null) {
            return;
        }
        this.w = Math.min(this.dst.getWidth(), this.src.getWidth());
        this.h = Math.min(this.dst.getHeight(), this.src.getHeight());
        if (i4 > 0) {
            this.w = Math.min(i4, this.w);
        }
        if (i5 > 0) {
            this.h = Math.min(i5, this.h);
        }
        this.maxY = Math.max(0, this.src.getHeight() - this.h);
        this.yNew = 0;
        this.xNew = 0;
        this.y = 0;
        this.x = 0;
        update(true);
    }

    void delete() {
        this.dst = null;
        this.src = null;
    }

    void scrollDown(int i) {
        this.iScrollToY = -1;
        this.yNew = Math.min(this.maxY, this.y + i);
    }
}
