package menu;

import dark.TFONT;
import dark.TMOBILEDROP;
import dark.TWTIO;
import dark.cCLT;
import dark.statics;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/cMenu.class */
public abstract class cMenu implements WTEventCallback {
    static boolean clearmenus = false;
    WT Wt;
    WTBitmap bmpCorners;
    TFONT[] fontN;
    TFONT[] fontHL;
    static final int BORDERTHICKNESS = 10;
    static final int BORDERCORNER = 48;
    private static String[] soundFiles;
    private static final int SND_MOUSEOVER = 0;
    private static final int SND_CLICK = 1;
    private WTEventCallback nextIO;
    private TMOBILEDROP mdMenu;
    private cButton[] buttons;
    int xPos;
    int yPos;
    int mouseX;
    int mouseY;
    private int screenX;
    private int screenY;
    private int width;
    private int height;
    private int state;
    private int i_maxButtons;
    private int i_currentButton;
    private int i_lastButton;
    private int i_numButtons;
    private boolean leftClick;
    private boolean rightClick;
    private boolean mouseMoved;
    private boolean bBorderApplied;
    boolean bAssetsLoaded;

    protected void applyBorder(WTBitmap wTBitmap, WTBitmap wTBitmap2, int i, int i2) {
        applyBorder(wTBitmap, wTBitmap2, i, i2, false);
    }

    private void applyBorder(WTBitmap wTBitmap, WTBitmap wTBitmap2, int i, int i2, boolean z) {
        int width = wTBitmap.getWidth();
        int height = wTBitmap.getHeight();
        int width2 = wTBitmap2.getWidth();
        int height2 = wTBitmap2.getHeight();
        int i3 = height - (i * 2);
        int i4 = width - (i * 2);
        int i5 = height2 - (i * 2);
        int i6 = width2 - (i * 2);
        wTBitmap2.copyRect(wTBitmap, 0, 0, 0, i, i, 0, 0, i, i);
        wTBitmap2.copyRect(wTBitmap, 0, width - i, 0, i, i, width2 - i, 0, i, i);
        wTBitmap2.copyRect(wTBitmap, 0, 0, height - i, i, i, 0, height2 - i, i, i);
        wTBitmap2.copyRect(wTBitmap, 0, width - i, height - i, i, i, width2 - i, height2 - i, i, i);
        wTBitmap2.copyRect(wTBitmap, 0, 0, i, i2, i3, 0, i, i2, i5);
        wTBitmap2.copyRect(wTBitmap, 0, width - i2, i, i2, i3, width2 - i2, i, i2, i5);
        wTBitmap2.copyRect(wTBitmap, 0, i, 0, i4, i2, i, 0, i6, i2);
        wTBitmap2.copyRect(wTBitmap, 0, i, height - i2, i4, i2, i, height2 - i2, i6, i2);
        if (z) {
            this.bBorderApplied = true;
            DrawAllButtons();
        }
    }

    void AddButton(cButton cbutton) {
        if (this.i_numButtons >= this.i_maxButtons) {
            this.i_maxButtons *= 2;
            cButton[] cbuttonArr = new cButton[this.i_maxButtons];
            System.arraycopy(this.buttons, 0, cbuttonArr, 0, this.i_numButtons);
            this.buttons = cbuttonArr;
        }
        cButton[] cbuttonArr2 = this.buttons;
        int i = this.i_numButtons;
        this.i_numButtons = i + 1;
        cbuttonArr2[i] = cbutton;
        DrawButton(cbutton, false);
    }

    abstract void setup();

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    public cMenu(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        clearmenus = false;
        if (soundFiles == null) {
            soundFiles = new String[2];
            soundFiles[0] = "sounds/bay/beep6.wwv";
            soundFiles[1] = "sounds/bay/beep4.wwv";
            cCLT cclt = new cCLT();
            cclt.QueueClass("menu.MenuOptions");
            cclt.QueueClass("menu.MenuControls");
            cclt.QueueClass("menu.MenuSave");
            cclt.QueueClass("menu.MenuLoad");
            cclt.QueueClass("dark.cInputBox");
            cclt.QueueClass("dark.cConfirmBox");
            cclt.QueueClass("dark.I_Hull");
            cclt.QueueClass("dark.I_Engine");
            cclt.QueueClass("dark.I_Shield");
            cclt.QueueClass("dark.WP_Projectile");
            cclt.QueueClass("dark.WSP_Missile");
            cclt.QueueClass("dark.WSP_Mine");
            cclt.QueueClass("dark.WSP_Mortar");
            cclt.QueueClass("terrain.TMAPDEF");
            cclt.QueueClass("dark.TSCRIPTEDSEQUENCE");
            cclt.QueueClass("dark.HUDPlane");
            cclt.QueueClass("dark.fx_TSCREENFADE");
            cclt.QueueClass("terrain.TTILEDEF");
            cclt.QueueClass("terrain.UberImage");
            cclt.QueueClass("terrain.TileTree");
            cclt.QueueClass("terrain.TTILESET");
            cclt.QueueClass("terrain.TTILENODE");
            cclt.QueueClass("dark.fx_directionalLight");
            cclt.QueueClass("dark.Trigger");
            cclt.QueueClass("dark.nme");
            cclt.QueueClass("dark.nmeBonker");
            cclt.QueueClass("dark.groundResource");
            cclt.QueueClass("dark.repairBay");
            cclt.QueueClass("dark.nmeTurret");
            cclt.QueueClass("dark.nmeFighter");
            cclt.QueueClass("dark.nmeHider");
            cclt.QueueClass("dark.fx_pointLight");
            cclt.QueueClass("dark.collectible");
            cclt.QueueClass("dark.SlidingDoor");
            cclt.QueueClass("dark.hud");
            cclt.QueueClass("util.MATH");
            cclt.QueueClass("dark.fx_shadow");
            cclt.QueueClass("dark.CollisionFunctions");
            cclt.QueueClass("dark.fx_Contrail");
            cclt.QueueClass("dark.fx_GravitonParticle");
            cclt.QueueClass("dark.fx_hpBar");
            cclt.QueueClass("dark.debris");
            cclt.QueueClass("rbay.cControl");
            cclt.QueueClass("rbay.cRBay");
            cclt.QueueClass("rbay.cBuySell");
            cclt.QueueClass("rbay.cDescPane");
            cclt.QueueClass("rbay.cEquipped");
            cclt.QueueClass("rbay.cExit");
            cclt.QueueClass("rbay.cInventory");
            cclt.QueueClass("rbay.cRScrollPane");
            cclt.start();
        }
        this.Wt = wt;
        this.nextIO = wTEventCallback;
        this.fontN = tfontArr;
        this.fontHL = tfontArr2;
        this.Wt.setOnRenderEvent(this);
        this.Wt.setOnKeyboardEvent(this);
        this.Wt.setOnMouseEvent(this);
        this.screenX = this.Wt.getWidth();
        this.screenY = this.Wt.getHeight();
        this.i_numButtons = 0;
        this.i_lastButton = 10;
        this.i_currentButton = 10;
        this.i_maxButtons = 10;
        this.buttons = new cButton[this.i_maxButtons];
        this.mdMenu = new TMOBILEDROP();
        if (wTBitmap == null) {
            this.bmpCorners = this.Wt.createBitmap("art/menu/corners.wpg", statics.READ_TYPE);
        } else {
            this.bmpCorners = wTBitmap;
        }
        TWTIO.io.UnPressAllKeys();
    }

    void initGraphics(int i, int i2, int i3, int i4) {
        this.xPos = i;
        this.yPos = i2;
        this.width = i3;
        this.height = i4;
        this.mdMenu.addToGameCam(this.Wt.createBlankBitmap(this.width, this.height));
        this.mdMenu.theBitmap.setColor(0, 50, 200);
        this.mdMenu.theBitmap.setDrawColor(0, 0, 0);
        this.mdMenu.theBitmap.drawFillRect(1, 1, this.width - 2, this.height - 2);
        this.mdMenu.calcSizes();
        if (statics.parent.currentLevel <= 0 || statics.parent.scriptedAnim != null) {
            this.xPos += (this.screenX - 640) / 2;
            this.yPos += (this.screenY - 480) / 2;
        }
        this.mdMenu.setPosition(this.xPos, this.yPos);
        if (this.bmpCorners.isLoaded()) {
            applyBorder(this.bmpCorners, this.mdMenu.theBitmap, BORDERCORNER, 10, true);
        }
    }

    void DrawAllButtons() {
        for (int i = 0; i < this.buttons.length; i++) {
            if (this.buttons[i] != null) {
                DrawButton(this.buttons[i], false);
            }
        }
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
    }

    void DrawButton(cButton cbutton, boolean z) {
        if (cbutton == null || this.Wt == null || this.mdMenu == null) {
            return;
        }
        try {
            updateButtonLabel(cbutton);
            TFONT tfont = (z && cbutton.active) ? cbutton.font >= this.fontHL.length ? this.fontHL[this.fontHL.length - 1] : this.fontHL[cbutton.font] : cbutton.font >= this.fontN.length ? this.fontN[this.fontN.length - 1] : this.fontN[cbutton.font];
            if (cbutton.label != null) {
                WTBitmap wTBitmapRenderText = tfont.RenderText(cbutton.label, null, cbutton.width, cbutton.height);
                wTBitmapRenderText.unsetColorKey();
                this.mdMenu.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, cbutton.width, cbutton.height, cbutton.x1, cbutton.y1, cbutton.width, cbutton.height);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void LeftClick() {
        checkMouseOver();
        if (this.i_currentButton >= this.i_numButtons || this.buttons[this.i_currentButton] == null) {
            return;
        }
        doAction(this.buttons[this.i_currentButton]);
        statics.parent.sounds.playSound(new StringBuffer().append("").append(soundFiles[1]).toString());
    }

    private void checkMouseOver() {
        this.i_currentButton = 0;
        while (this.i_currentButton < this.i_numButtons && (this.buttons[this.i_currentButton] == null || !this.buttons[this.i_currentButton].inBox(this.mouseX - this.xPos, this.mouseY - this.yPos))) {
            this.i_currentButton++;
        }
        if (this.i_currentButton != this.i_lastButton) {
            if (this.i_lastButton < this.i_numButtons) {
                DrawButton(this.buttons[this.i_lastButton], false);
            }
            if (this.i_currentButton < this.i_numButtons) {
                DrawButton(this.buttons[this.i_currentButton], true);
                if (this.buttons[this.i_currentButton].active) {
                    statics.parent.sounds.playSound(new StringBuffer().append("").append(soundFiles[0]).toString());
                }
            }
            this.i_lastButton = this.i_currentButton;
        }
    }

    public void onRenderEvent(WTEvent wTEvent) {
        try {
            statics.parent.SetCursorPos(this.mouseX, this.mouseY);
            statics.timingTick = ((wTEvent.getInterval() / 1000.0f) * 0.25f) + (statics.timingTick * 0.75f);
            if (statics.timingTick > 0.15f) {
                statics.timingTick = 0.15f;
            }
            statics.currentTime = wTEvent.getTime();
            statics.parent.Camera.CheckBuyNow(this.mouseX, this.mouseY, this.leftClick);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (clearmenus) {
            if (this.bAssetsLoaded) {
                delete();
                return;
            } else {
                this.bAssetsLoaded = statics.parent.common.loadStuff();
                return;
            }
        }
        if (!this.bAssetsLoaded) {
            this.bAssetsLoaded = statics.parent.common.loadStuff();
        }
        switch (this.state) {
            case 0:
                this.state++;
                break;
            case 1:
                setup();
                this.state++;
                break;
            case 2:
                this.state++;
                break;
            case 3:
                if (!this.bBorderApplied && this.bmpCorners.isLoaded()) {
                    applyBorder(this.bmpCorners, this.mdMenu.theBitmap, BORDERCORNER, 10, true);
                }
                if (this.mouseMoved) {
                    checkMouseOver();
                }
                if (this.leftClick) {
                    LeftClick();
                }
                if (this.rightClick) {
                }
                break;
            default:
                delete();
                break;
        }
        this.mouseMoved = false;
        this.rightClick = false;
        this.leftClick = false;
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
            case 9:
                this.rightClick = true;
                this.Wt.focus();
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.Wt.focus();
                break;
        }
    }

    public void delete() {
        try {
            if (this.Wt == null) {
                return;
            }
            this.Wt.setOnRenderEvent(this.nextIO);
            this.Wt.setOnKeyboardEvent(this.nextIO);
            this.Wt.setOnMouseEvent(this.nextIO);
            this.Wt.setMouseCursorState(1);
            this.Wt.setMouseCursorState(0);
            for (int i = 0; i < this.i_maxButtons; i++) {
                if (this.buttons[i] != null) {
                    this.buttons[i].delete();
                    this.buttons[i] = null;
                }
            }
            this.buttons = null;
            this.nextIO = null;
            this.fontN = null;
            this.fontHL = null;
            this.Wt = null;
            this.bmpCorners = null;
            this.mdMenu.deleteFromGameCam();
            this.mdMenu = null;
            TWTIO.io.UnPressAllKeys();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    abstract void updateButtonLabel(cButton cbutton);

    abstract void doAction(cButton cbutton);
}
