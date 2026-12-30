package dark;

import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTDrop;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TMOBILEDROP.class */
public class TMOBILEDROP {
    public WTDrop theDrop;
    public WTBitmap theBitmap;
    float x1;
    float y1;
    float x2;
    float y2;
    private float xVel;
    private float yVel;
    int width;
    int height;
    private int destX;
    private int destY;
    private boolean moved;
    private int tx;
    private int ty;
    private int tw;
    private int th;

    public int boxGrid(int i, int i2, int i3, int i4) {
        if (!inBox(i, i2)) {
            return -1;
        }
        float f = this.width / i3;
        float f2 = this.height / i4;
        for (int i5 = 0; i5 < i4; i5++) {
            for (int i6 = 0; i6 < i3; i6++) {
                float f3 = this.x1 + (i6 * f);
                float f4 = f3 + f;
                float f5 = this.y1 + (i5 * f2);
                float f6 = f5 + f2;
                if (i > f3 && i < f4 && i2 > f5 && i2 < f6) {
                    return (i5 * i3) + i6;
                }
            }
        }
        return -1;
    }

    public void addToGameCam(WTBitmap wTBitmap) {
        this.theBitmap = wTBitmap;
        this.theDrop = statics.parent.Camera.cam.addDrop(this.theBitmap, true);
    }

    public void deleteFromGameCam() {
        if (this.theDrop != null) {
            statics.parent.Camera.cam.removeDrop(this.theDrop);
            this.theDrop.detach();
            this.theDrop = null;
        }
        if (this.theBitmap != null) {
            this.theBitmap.destroy();
            this.theBitmap = null;
        }
        this.th = 0;
        this.tw = 0;
        this.ty = 0;
        this.tx = 0;
        this.destY = 0;
        this.destX = 0;
        this.height = 0;
        this.width = 0;
        float f = 0;
        this.y2 = f;
        this.x2 = f;
        this.y1 = f;
        this.x1 = f;
        this.yVel = f;
        this.xVel = f;
        this.moved = false;
    }

    void slideBy(int i, int i2, float f) {
        slideTo(((int) this.x1) + i, ((int) this.y1) + i2, f);
    }

    public void slideTo(int i, int i2, float f) {
        slideTo(i, i2, f, false);
    }

    public void slideTo(int i, int i2, float f, boolean z) {
        this.destX = i;
        this.destY = i2;
        if (z) {
            this.destX -= this.width / 2;
            this.destY -= this.height / 2;
        }
        this.xVel = (this.destX - this.x1) / f;
        this.yVel = (this.destY - this.y1) / f;
    }

    public boolean update() {
        this.moved = false;
        if (this.yVel != 0.0f) {
            this.moved = true;
            if ((this.y1 < this.destY || this.y1 + (this.yVel * statics.timingTick) > this.destY) && (this.y1 > this.destY || this.y1 + (this.yVel * statics.timingTick) < this.destY)) {
                this.y1 += this.yVel * statics.timingTick;
            } else {
                this.y1 = this.destY;
                this.yVel = 0.0f;
            }
        }
        if (this.xVel != 0.0f) {
            this.moved = true;
            if ((this.x1 < this.destX || this.x1 + (this.xVel * statics.timingTick) > this.destX) && (this.x1 > this.destX || this.x1 + (this.xVel * statics.timingTick) < this.destX)) {
                this.x1 += this.xVel * statics.timingTick;
            } else {
                this.x1 = this.destX;
                this.xVel = 0.0f;
            }
        }
        if (this.moved) {
            setPosition(this.x1, this.y1);
        }
        return this.moved;
    }

    public boolean isLoaded() {
        if (this.theBitmap == null) {
            return false;
        }
        return this.theBitmap.isLoaded();
    }

    public void setPosition(float f, float f2) {
        setPosition(f, f2, false);
    }

    public void setSize(int i, int i2) {
        this.width = i;
        this.height = i2;
        if (this.theDrop != null) {
            this.theDrop.setSize(i, i2);
        }
    }

    public void setPosition(float f, float f2, boolean z) {
        setPosition(f, f2, z, false);
    }

    public void setPosition(float f, float f2, boolean z, boolean z2) {
        this.x1 = f;
        this.y1 = f2;
        if (z) {
            this.x1 -= this.width / 2;
            this.y1 -= this.height / 2;
        }
        if (z2) {
            this.x1 = MathMethods.Clamp(this.x1, 0.0f, statics.screenX - this.width);
            this.y1 = MathMethods.Clamp(this.y1, 0.0f, statics.screenY - this.height);
        }
        this.x2 = this.x1 + this.width;
        this.y2 = this.y1 + this.height;
        if (this.theDrop != null) {
            this.theDrop.setPosition((int) this.x1, (int) this.y1);
        }
    }

    public void calcSizes() {
        while (!this.theBitmap.isLoaded()) {
            statics.parent.Wt.sleep(20);
        }
        this.width = this.theBitmap.getWidth();
        this.height = this.theBitmap.getHeight();
        this.x2 = this.x1 + this.width;
        this.y2 = this.y1 + this.height;
        this.theBitmap.setColorKey(255, 0, 255);
    }

    public boolean inBox(int i, int i2) {
        return ((float) i) > this.x1 && ((float) i) < this.x2 && ((float) i2) > this.y1 && ((float) i2) < this.y2;
    }
}
