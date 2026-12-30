package dark;

import util.XYZ_Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/HUDPlane.class */
public class HUDPlane {
    WTGroup parentGroup;
    WTModel thePlane;
    WTGroup planeHolder;
    public WTBitmap theTexture;
    float sortPriority;
    boolean visible;
    int width;
    int height;
    int xOffset;
    int yOffset;
    int xMove;
    int yMove;
    int xMoveRate;
    int yMoveRate;
    int collisionMask;
    int maxMoveRate;
    int iWidth;
    int iHeight;
    public float camD;
    float tempH;
    float tempW;
    int tempX;
    int tempY;
    XYZ_Vector CurrentPosition;

    public void recalculateSize() {
        this.tempH = this.sortPriority * (this.height / this.camD);
        this.tempW = this.sortPriority * (this.width / this.camD);
        if (this.tempH == 0.0f && this.tempW == 0.0f) {
            return;
        }
        this.planeHolder.setAbsoluteScale(this.tempW, this.tempH, 0.0f);
        moveTo(this.xOffset, this.yOffset);
    }

    public void setSizePercent(float f, float f2) {
        this.width = (int) ((f / 100.0f) * this.iWidth);
        this.height = (int) ((f2 / 100.0f) * this.iHeight);
        recalculateSize();
    }

    public void setSizePercent(float f) {
        this.width = (int) ((f / 100.0f) * this.iWidth);
        this.height = this.width;
        recalculateSize();
    }

    public void hide() {
        if (this.visible) {
            WTGroup wTGroup = this.planeHolder;
            this.visible = false;
            wTGroup.setVisible(false);
        }
    }

    public boolean renderLoopUpdate() {
        if (this.xMove == 0 && this.yMove == 0) {
            return false;
        }
        if (this.xMove == 0 || this.xMoveRate == 0) {
            this.tempX = 0;
        } else {
            if (Math.abs(this.xMoveRate) > Math.abs(this.xMove)) {
                this.xMoveRate = this.xMove;
            }
            this.tempX = this.xMoveRate;
            this.xMove -= this.xMoveRate;
        }
        if (this.yMove == 0 || this.yMoveRate == 0) {
            this.tempY = 0;
        } else {
            if (Math.abs(this.yMoveRate) > Math.abs(this.yMove)) {
                this.yMoveRate = this.yMove;
            }
            this.tempY = this.yMoveRate;
            this.yMove -= this.yMoveRate;
        }
        moveBy(this.tempX, this.tempY);
        return true;
    }

    public void enable(boolean z) {
        if (!z) {
            hide();
            this.parentGroup.removeObject(this.planeHolder);
        } else {
            show();
            this.parentGroup.addObject(this.planeHolder);
            moveTo(this.xOffset, this.yOffset);
        }
    }

    public void moveBy(int i, int i2) {
        if (i == 0 && i2 == 0) {
            return;
        }
        this.xOffset += i;
        this.yOffset += i2;
        doMovement(this.xOffset, this.yOffset);
    }

    public void setSize(int i, int i2) {
        this.width = i;
        this.height = i2;
        recalculateSize();
    }

    public XYZ_Vector getSize() {
        return new XYZ_Vector(this.width, this.height, 0.0f);
    }

    public int getXOffset() {
        return this.xOffset;
    }

    public XYZ_Vector getOffset() {
        return new XYZ_Vector(this.xOffset, this.yOffset, 0.0f);
    }

    public int getWidth() {
        return this.width;
    }

    public int getYOffset() {
        return this.yOffset;
    }

    public HUDPlane(WT wt, WTGroup wTGroup, int i) {
        screenResize(wt.getWidth(), wt.getHeight());
        setSortOrder(i);
        this.CurrentPosition = new XYZ_Vector();
        this.parentGroup = wTGroup;
        this.planeHolder = wt.createGroup();
        this.thePlane = wt.createPlane(1.0f, 1.0f, false, -0.5f, 0.5f, 1);
        this.planeHolder.setName("HUDPlane planeHolder");
        this.thePlane.setName("HUDPlane plane");
        this.planeHolder.setVisible(false);
        this.planeHolder.attach(this.thePlane);
        wTGroup.addObject(this.planeHolder);
        this.planeHolder.setOrientationVector(0.0f, 0.0f, -1.0f, 0.0f, 1.0f, 0.0f);
        this.thePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        moveTo(0, 0);
    }

    public HUDPlane(WT wt, WTGroup wTGroup, boolean z, int i, int i2, int i3) {
        this(wt, wTGroup, z, i, i2, i3, null);
    }

    public HUDPlane(WT wt, WTGroup wTGroup, boolean z, int i, String str) {
        this(wt, wTGroup, z, i, 0, 0, str);
    }

    public HUDPlane(WT wt, WTGroup wTGroup, boolean z, int i, int i2, int i3, String str) {
        if (this.camD == 0.0f) {
            screenResize(wt.getWidth(), wt.getHeight());
        }
        setSortOrder(i);
        this.CurrentPosition = new XYZ_Vector();
        this.visible = z;
        this.parentGroup = wTGroup;
        this.planeHolder = wt.createGroup();
        this.thePlane = wt.createPlane(1.0f, 1.0f, false, -0.5f, 0.5f, 1);
        this.planeHolder.setName("HUDPlane planeHolder");
        this.thePlane.setName("HUDPlane plane");
        this.planeHolder.attach(this.thePlane);
        if (str == null) {
            newTexture(wt, i2, i3);
        } else {
            newTexture(wt, str);
            if (i2 != 0) {
                this.width = i2;
                this.height = i3;
            }
        }
        wTGroup.addObject(this.planeHolder);
        this.planeHolder.setVisible(z);
        this.planeHolder.setOrientationVector(0.0f, 0.0f, -1.0f, 0.0f, 1.0f, 0.0f);
        this.thePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        moveTo(0, 0);
    }

    private void doMovement(int i, int i2) {
        this.tempW = this.sortPriority * (((this.iWidth * 0.5f) - (this.iWidth - i)) / this.camD);
        this.tempH = this.sortPriority * (((this.iHeight * 0.5f) - i2) / this.camD);
        this.planeHolder.setPosition(this.tempW, this.tempH, this.sortPriority);
        this.CurrentPosition.setTo(this.tempW, this.tempH, this.sortPriority);
    }

    public int newTexture(WT wt, int i, int i2) {
        if (this.theTexture != null) {
            this.theTexture.destroy();
            this.thePlane.removeTexture();
            this.theTexture = null;
        }
        this.theTexture = wt.createBlankBitmap(i, i2);
        while (!this.theTexture.isLoaded()) {
            wt.sleep(10);
        }
        this.width = i;
        this.height = i2;
        this.thePlane.setTexture(this.theTexture);
        recalculateSize();
        return 0;
    }

    public int newTexture(WT wt, String str) {
        if (this.theTexture != null) {
            this.thePlane.removeTexture();
            this.theTexture.destroy();
            this.theTexture = null;
        }
        this.theTexture = statics.parent.assets.getBitmap(str);
        while (!this.theTexture.isLoaded()) {
            wt.sleep(50);
        }
        if (this.theTexture.getErrorNumber() != 0) {
            return this.theTexture.getErrorNumber();
        }
        this.width = this.theTexture.getWidth();
        this.height = this.theTexture.getHeight();
        this.thePlane.setTexture(this.theTexture);
        recalculateSize();
        return 0;
    }

    public void center() {
        this.xOffset = (this.iWidth / 2) - (this.width / 2);
        this.yOffset = (this.iHeight / 2) - (this.height / 2);
        doMovement(this.xOffset, this.yOffset);
    }

    public void destroy() {
        this.parentGroup.removeObject(this.planeHolder);
        this.planeHolder.detach();
        this.thePlane.removeTexture();
        this.theTexture = null;
        this.thePlane = null;
        this.planeHolder.setUserData((Object) null);
        this.planeHolder = null;
        this.parentGroup = null;
        this.CurrentPosition = null;
    }

    public void screenResize(int i, int i2) {
        this.iWidth = i;
        this.iHeight = i2;
        if (this.iHeight > this.iWidth) {
            this.camD = (this.iHeight / 2.0f) / 0.5f;
        } else {
            this.camD = (this.iWidth / 2.0f) / 0.5f;
        }
        this.maxMoveRate = ((int) this.camD) / 20;
        if (this.maxMoveRate < 6) {
            this.maxMoveRate = 6;
        }
    }

    public int moveToOverTime(int i, int i2, int i3) {
        if (i3 == 0) {
            moveTo(i, i2);
            return 0;
        }
        this.xMove = i - this.xOffset;
        this.yMove = i2 - this.yOffset;
        this.xMoveRate = this.xMove / i3;
        if (this.xMoveRate > 0) {
            this.xMoveRate++;
        }
        if (this.xMoveRate < 0) {
            this.xMoveRate--;
        }
        this.yMoveRate = this.yMove / i3;
        if (this.yMoveRate > 0) {
            this.yMoveRate++;
        }
        if (this.yMoveRate < 0) {
            this.yMoveRate--;
        }
        if (this.xMove == 0 && this.yMove == 0) {
            return 0;
        }
        if (Math.abs(this.xMoveRate) > this.maxMoveRate) {
            if (this.xMoveRate > 0) {
                this.xMoveRate = this.maxMoveRate;
            } else {
                this.xMoveRate = -this.maxMoveRate;
            }
            this.tempX = (this.xMove / this.xMoveRate) + 1;
        } else {
            this.tempX = i3;
        }
        if (Math.abs(this.yMoveRate) > this.maxMoveRate) {
            if (this.yMoveRate > 0) {
                this.yMoveRate = this.maxMoveRate;
            } else {
                this.yMoveRate = -this.maxMoveRate;
            }
            this.tempY = (this.yMove / this.yMoveRate) + 1;
        } else {
            this.tempY = i3;
        }
        return Math.max(this.tempX, this.tempY) > i3 ? moveToOverTime(i, i2, Math.max(this.tempX, this.tempY)) : i3;
    }

    public int getSortOrder() {
        return (int) ((1000.0f * this.sortPriority) - 1000.0f);
    }

    public void setSortOrder(int i) {
        if (i < 1) {
            i = 1;
        }
        if (i > 255) {
            i = 255;
        }
        this.sortPriority = (1000.0f + i) / 1000.0f;
    }

    public void show() {
        if (this.visible) {
            return;
        }
        WTGroup wTGroup = this.planeHolder;
        this.visible = true;
        wTGroup.setVisible(true);
    }

    public int getHeight() {
        return this.height;
    }

    public void moveTo(int i, int i2) {
        moveTo(i, i2, false);
    }

    public void moveTo(int i, int i2, boolean z) {
        this.xOffset = i;
        this.yOffset = i2;
        if (z) {
            this.xOffset -= this.width / 2;
            this.yOffset -= this.height / 2;
        }
        doMovement(this.xOffset, this.yOffset);
    }

    public void setMaxMoveRate(int i) {
        if (i < 0) {
            i = Math.abs(i);
        }
        if (i == 0) {
            i = 1;
        }
        this.maxMoveRate = i;
    }

    public void moveToPercent(float f, float f2) {
        moveToPercent(f, f2, false);
    }

    public void moveToPercent(float f, float f2, boolean z) {
        moveTo((int) ((f / 100.0f) * this.iWidth), (int) ((f2 / 100.0f) * this.iHeight), z);
    }

    public void moveByPercent(float f, float f2) {
        if (f == 0.0f && f2 == 0.0f) {
            return;
        }
        this.xOffset += (int) ((f / 100.0f) * this.iWidth);
        this.yOffset += (int) ((f2 / 100.0f) * this.iHeight);
        doMovement(this.xOffset, this.yOffset);
    }
}
