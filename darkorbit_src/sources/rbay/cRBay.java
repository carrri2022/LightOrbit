package rbay;

import dark.Item;
import dark.TFONT;
import dark.TMOBILEDROP;
import dark.statics;
import pStats.cBmpSquareStats;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cRBay.class */
public class cRBay implements WTEventCallback {
    private WT Wt;
    private TFONT[] fontN;
    private TFONT[] fontHL;
    static final int SND_MOUSEOVER = 0;
    static final int SND_CLICK = 1;
    private WTEventCallback nextIO;
    private WTBitmap bmpBayArt;
    int screenX;
    int screenY;
    private int mouseX;
    private int mouseY;
    private int state;
    private boolean leftClick;
    private boolean rightClick;
    private boolean mouseMoved;
    private cControl[] bayControls;
    private int i_maxControls;
    private int i_numControls;
    private cBmpSquareStats statstest;
    private cEquipPlacementStats statstest2;
    private int selectedID;
    private int selectedQuant;
    private Item cursorItem;
    private TMOBILEDROP mdCursorItem;
    private boolean quitting;

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    Item GetCursorItem() {
        return this.cursorItem;
    }

    public cRBay(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2) {
        this.i_numControls = 0;
        this.Wt = wt;
        this.nextIO = wTEventCallback;
        this.fontN = tfontArr;
        this.fontHL = tfontArr2;
        this.Wt.setOnRenderEvent(this);
        this.Wt.setOnKeyboardEvent(this);
        this.Wt.setOnMouseEvent(this);
        this.screenX = this.Wt.getWidth();
        this.screenY = this.Wt.getHeight();
        this.mdCursorItem = new TMOBILEDROP();
        this.i_maxControls = 5;
        this.i_numControls = 0;
        this.bayControls = new cControl[this.i_maxControls];
        this.bmpBayArt = this.Wt.createBitmap("art/inv/composite.wpg", statics.READ_TYPE);
        this.bmpBayArt.setColorKey(255, 0, 255);
        this.statstest = (cBmpSquareStats) statics.parent.statistics.getStatsRef("pStats.cBmpSquareStats", statics.s_baybmpsFile, "ipane");
        this.statstest2 = (cEquipPlacementStats) statics.parent.statistics.getStatsRef("pStats.cEquipPlacementStats", statics.s_bayconfigFile, "601");
        statics.parent.Camera.shipHud.SetMessageState(false);
        statics.parent.Camera.setBuyNowVis(false);
        statics.parent.Camera.fRumble = 0.0f;
    }

    int GetSelectedQuant() {
        return this.selectedQuant;
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
    }

    void quit() {
        this.quitting = true;
    }

    private void AddControl(cControl ccontrol) {
        if (this.i_numControls >= this.i_maxControls) {
            this.i_maxControls *= 2;
            cControl[] ccontrolArr = new cControl[this.i_maxControls];
            System.arraycopy(this.bayControls, 0, ccontrolArr, 0, this.i_numControls);
            this.bayControls = ccontrolArr;
        }
        cControl[] ccontrolArr2 = this.bayControls;
        int i = this.i_numControls;
        this.i_numControls = i + 1;
        ccontrolArr2[i] = ccontrol;
    }

    void SetSelectedID(int i, int i2) {
        this.selectedID = i;
        this.selectedQuant = i2;
    }

    int GetSelectedID() {
        return this.selectedID;
    }

    public void onRenderEvent(WTEvent wTEvent) {
        try {
            statics.parent.SetCursorPos(this.mouseX, this.mouseY);
            statics.timingTick = ((wTEvent.getInterval() / 1000.0f) * 0.25f) + (statics.timingTick * 0.75f);
            if (statics.timingTick > 0.15f) {
                statics.timingTick = 0.15f;
            }
            statics.currentTime = wTEvent.getTime();
            try {
                statics.parent.currentBay.suckin();
                statics.parent.Ship.update();
                statics.parent.updateBSPs();
                statics.parent.gameEffectsList.update();
                statics.parent.Camera.update();
            } catch (Exception e) {
                e.printStackTrace();
            }
            switch (this.state) {
                case 0:
                    if (statics.parent.Ship.docking() && this.bmpBayArt.isLoaded() && this.statstest.b_valid && this.statstest2.b_valid) {
                        statics.parent.Ship.dockState = 0;
                        this.state++;
                    }
                    break;
                case 1:
                    cInventory cinventory = new cInventory((this.screenX - this.statstest.w) - 25, this.screenY - 475);
                    cinventory.init(this, this.Wt, this.bmpBayArt);
                    AddControl(cinventory);
                    cEquipped cequipped = new cEquipped(25, this.screenY - 475);
                    cequipped.init(this, this.Wt, this.bmpBayArt);
                    AddControl(cequipped);
                    cDescPane cdescpane = new cDescPane(25, 0);
                    cdescpane.init(this, this.Wt, this.bmpBayArt);
                    AddControl(cdescpane);
                    cBuySell cbuysell = new cBuySell(((this.screenX - this.statstest.w) - 25) - 101, this.screenY - 220);
                    cbuysell.init(this, this.Wt, this.bmpBayArt);
                    AddControl(cbuysell);
                    cExit cexit = new cExit((this.screenX / 2) - 45, this.screenY - 168);
                    cexit.init(this, this.Wt, this.bmpBayArt);
                    AddControl(cexit);
                    this.state++;
                    break;
                case 2:
                    boolean z = false;
                    for (int i = 0; i < this.i_numControls; i++) {
                        if (this.bayControls[i] != null) {
                            this.bayControls[i].setMouseState(1, this.leftClick, this.mouseX, this.mouseY);
                            if (this.bayControls[i].update()) {
                                z = true;
                            }
                        }
                    }
                    if (z) {
                        for (int i2 = 0; i2 < this.i_numControls; i2++) {
                            if (this.bayControls[i2] != null) {
                                this.bayControls[i2].redraw();
                            }
                        }
                    }
                    if (this.mouseMoved) {
                        this.mdCursorItem.setPosition(this.mouseX, this.mouseY, true, false);
                    }
                    break;
                default:
                    delete();
                    break;
            }
            if (this.mdCursorItem != null && this.mdCursorItem.theDrop != null) {
                this.mdCursorItem.theDrop.bringToFront();
            }
        } catch (Exception e2) {
            e2.printStackTrace();
        }
        if (this.quitting) {
            delete();
        }
    }

    public void onMouseEvent(WTEvent wTEvent) {
        switch (wTEvent.getType()) {
            case 2:
                this.mouseX = wTEvent.getX();
                this.mouseY = wTEvent.getY();
                this.mouseMoved = true;
                break;
            case 6:
                this.leftClick = true;
                break;
            case 7:
                this.leftClick = false;
                break;
            case 9:
                this.rightClick = true;
                this.Wt.focus();
                break;
            case 10:
                this.rightClick = false;
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.Wt.focus();
                break;
        }
    }

    private void delete() {
        try {
            statics.parent.Camera.shipHud.SetMessageState(true);
            if (this.Wt == null) {
                return;
            }
            statics.parent.upgrading = false;
            this.Wt.setOnRenderEvent(this.nextIO);
            this.Wt.setOnKeyboardEvent(this.nextIO);
            this.Wt.setOnMouseEvent(this.nextIO);
            this.Wt.setMouseCursorState(1);
            this.Wt.setMouseCursorState(0);
            this.mdCursorItem.deleteFromGameCam();
            this.mdCursorItem = null;
            this.cursorItem = null;
            for (int i = 0; i < this.bayControls.length; i++) {
                if (this.bayControls[i] != null) {
                    this.bayControls[i].delete();
                }
            }
            this.nextIO = null;
            this.fontN = null;
            this.fontHL = null;
            this.Wt = null;
            statics.parent.Camera.setBuyNowVis(true);
            System.gc();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void SetCursorItem(Item item) {
        this.cursorItem = item;
        this.mdCursorItem.deleteFromGameCam();
        if (item != null) {
            cBmpSquareStats stats = cControl.getStats(new StringBuffer().append(item.itemId.id).append("i").toString());
            if (stats.b_valid) {
                this.mdCursorItem.addToGameCam(this.Wt.createBlankBitmap(stats.w, stats.h));
                this.mdCursorItem.theBitmap.setDrawColor(255, 255, 0);
                this.mdCursorItem.theBitmap.drawFillRect(0, 0, stats.w, stats.h);
                this.mdCursorItem.theBitmap.copyRect(this.bmpBayArt, 0, stats.x, stats.y, stats.w, stats.h, 0, 0, stats.w, stats.h);
                this.mdCursorItem.calcSizes();
            }
        }
    }
}
