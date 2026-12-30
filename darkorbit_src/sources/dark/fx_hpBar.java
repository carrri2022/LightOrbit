package dark;

import util.ArrayList;
import wildtangent.webdriver.WTDrop;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_hpBar.class */
public class fx_hpBar extends TMOBILEDROP {
    private int iCurrentBarWidth;
    private int iNewBarWidth;
    private float fCurrentPercent;
    private boolean visible;
    private ArrayList parentStack;

    void release() {
        WTDrop wTDrop = this.theDrop;
        this.visible = false;
        wTDrop.setVisible(false);
        if (this.parentStack != null) {
            this.parentStack.push(this);
        }
    }

    public fx_hpBar(ArrayList arrayList) {
        this.parentStack = arrayList;
        this.theBitmap = statics.parent.Wt.createBlankBitmap(statics.screenX / 10, statics.screenY / 64);
        this.theDrop = statics.parent.Camera.cam.addDrop(this.theBitmap, true);
        calcSizes();
        this.theBitmap.setColorKey(0, 0, 0);
        this.iCurrentBarWidth = -1;
        this.theBitmap.setColor(50, 100, 255);
        WTDrop wTDrop = this.theDrop;
        this.visible = false;
        wTDrop.setVisible(false);
        this.theDrop.make3d();
        this.theDrop.sendToBack();
    }

    void setPercent(float f) {
        if (!this.visible) {
            WTDrop wTDrop = this.theDrop;
            this.visible = true;
            wTDrop.setVisible(true);
        }
        if (this.fCurrentPercent != f) {
            float fClamp = MathMethods.Clamp(f, 0.0f, 100.0f);
            this.iNewBarWidth = (int) (fClamp * (this.width - 4));
            if (this.iNewBarWidth != this.iCurrentBarWidth) {
                try {
                    this.fCurrentPercent = fClamp;
                    this.iCurrentBarWidth = this.iNewBarWidth;
                    this.theBitmap.setDrawColor(0, 0, 0);
                    this.theBitmap.drawFillRect(2, 2, this.width - 4, this.height - 4);
                    this.theBitmap.setDrawColor((int) Math.min((1.0f - fClamp) * 511.0f, 255.0f), (int) Math.min(fClamp * 511.0f, 255.0f), 0);
                    this.theBitmap.drawFillRect(2, 2, this.iNewBarWidth, this.height - 4);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
