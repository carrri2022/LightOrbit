package rbay;

import dark.TFONT;
import dark.TMOBILEDROP;
import dark.statics;
import pStats.cBmpSquareStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cExit.class */
public class cExit extends cControl {
    private TMOBILEDROP mdPane;
    private cBmpSquareStats exit;
    private boolean ishighlighted;
    private String s_exit;

    @Override // rbay.cControl
    void redraw() {
        try {
            int i = this.exit.w;
            int i2 = this.exit.h;
            if (this.mdPane.theBitmap == null) {
                this.mdPane.addToGameCam(this.Wt.createBlankBitmap(i, i2));
            }
            this.mdPane.theBitmap.setColor(255, 0, 255);
            this.mdPane.calcSizes();
            this.mdPane.setPosition(this.xPos, this.yPos);
            drawPane(false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    cExit(int i, int i2) {
        super(i, i2);
        this.mdPane = new TMOBILEDROP();
        try {
            this.s_exit = statics.messageScript.getScriptSetting("/bay/exit/exit");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void drawPane(boolean z) {
        String str = this.s_exit;
        TFONT tfont = z ? statics.parent.common.fntBlues[0] : statics.parent.common.fntGreys[0];
        this.ishighlighted = z;
        pasteImage(this.mdPane.theBitmap, 0, 0, "help");
        int iMin = Math.min(tfont.getStringPixelWidth(str), this.exit.w);
        int iMin2 = Math.min(tfont.getTextHeight(str, iMin + 5, true), this.exit.h);
        WTBitmap wTBitmapRenderText = tfont.RenderText(str, null, iMin, iMin2);
        this.mdPane.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, iMin, iMin2, (this.exit.w / 2) - (iMin / 2), (0 + (this.exit.h / 2)) - (iMin2 / 2), iMin, iMin2);
        wTBitmapRenderText.destroy();
    }

    @Override // rbay.cControl
    boolean update() {
        if (!this.mdPane.inBox(this.mouseX, this.mouseY)) {
            if (!this.ishighlighted) {
                return false;
            }
            drawPane(false);
            return false;
        }
        if (!this.bLMBPressed && !this.ishighlighted) {
            drawPane(true);
        }
        if (!this.bLMBstatechange || !this.bLMBPressed || this.pBay.GetCursorItem() != null) {
            return false;
        }
        this.pBay.quit();
        return false;
    }

    @Override // rbay.cControl
    public void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        try {
            super.init(crbay, wt, wTBitmap);
            this.exit = cControl.getStats("help");
            redraw();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // rbay.cControl
    void delete() {
        super.delete();
        this.mdPane.deleteFromGameCam();
        this.exit = null;
    }
}
