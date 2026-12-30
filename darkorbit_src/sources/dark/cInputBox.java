package dark;

import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cInputBox.class */
public class cInputBox implements WTEventCallback {
    private WTEventCallback nextIO;
    private iInputBoxCallback callback;
    private String question;
    private String theAnswer;
    private WT Wt;
    private TFONT font;
    private TMOBILEDROP mdBox;
    private int mouseX;
    private int mouseY;
    private boolean mouseMoved;
    private boolean leftClick;
    private boolean rightClick;
    private boolean bShiftPressed;
    private int x;
    private int y;
    private int w;
    private int h;
    private int retType;
    private int state;
    private int iMaxChars;
    private int iKeyPressed;
    public static final int RT_STRING = 0;
    public static final int RT_CHAR = 1;
    public static final int RT_INT = 2;
    public static final int RT_FLOAT = 3;
    private boolean bOneChance;
    private boolean bMouseAsChar;

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    public cInputBox(WT wt, String str, WTEventCallback wTEventCallback, iInputBoxCallback iinputboxcallback, TFONT tfont, int i, int i2, int i3, int i4, boolean z, int i5, boolean z2) {
        this(wt, str, wTEventCallback, iinputboxcallback, tfont, i, i2, i3, i4, z, i5, z2, null);
    }

    public cInputBox(WT wt, String str, WTEventCallback wTEventCallback, iInputBoxCallback iinputboxcallback, TFONT tfont, int i, int i2, int i3, int i4, boolean z, int i5, boolean z2, String str2) {
        this.iKeyPressed = -1;
        if (wt == null || iinputboxcallback == null || str == null || wTEventCallback == null || tfont == null) {
            return;
        }
        this.bMouseAsChar = z2;
        this.callback = iinputboxcallback;
        this.Wt = wt;
        this.font = tfont;
        this.nextIO = wTEventCallback;
        this.question = new StringBuffer().append("").append(str).toString();
        this.x = i;
        this.y = i2;
        this.w = i3;
        this.retType = i4;
        this.bOneChance = z;
        this.iMaxChars = i5;
        this.Wt.setOnRenderEvent(this);
        this.Wt.setOnKeyboardEvent(this);
        this.Wt.setOnMouseEvent(this);
        if (str2 != null) {
            this.theAnswer = str2;
        } else {
            this.theAnswer = "";
        }
        this.mdBox = new TMOBILEDROP();
    }

    private void answer() {
        switch (this.retType) {
            case 0:
                this.callback.Input(this.theAnswer);
                break;
            case 1:
                try {
                    if (this.theAnswer != null) {
                        this.callback.Input(this.theAnswer.charAt(0));
                    } else {
                        this.callback.Input((String) null);
                    }
                } catch (Exception unused) {
                    return;
                }
                break;
        }
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
        try {
            if (this.bOneChance) {
                if (wTEvent.getKeyState() == 1) {
                    this.iKeyPressed = wTEvent.getKey();
                }
                if (this.iKeyPressed == 192) {
                    this.iKeyPressed = -1;
                }
                return;
            }
            this.iKeyPressed = wTEvent.getKey();
            if (this.iKeyPressed == 27) {
                return;
            }
            if (wTEvent.getKeyState() != 1) {
                switch (this.iKeyPressed) {
                    case 16:
                        this.bShiftPressed = false;
                        break;
                }
            }
            if (this.iKeyPressed == 16) {
                this.bShiftPressed = true;
            }
            if (this.theAnswer == null) {
                this.theAnswer = "";
            }
            if (this.theAnswer.length() >= this.iMaxChars) {
                switch (this.iKeyPressed) {
                    case 8:
                        this.theAnswer = this.theAnswer.substring(0, this.theAnswer.length() - 1);
                        break;
                    case cEquipPlacementStats.HULL /* 13 */:
                        delete();
                        break;
                    case 192:
                        this.theAnswer = null;
                        delete();
                        break;
                }
            }
            if (this.iKeyPressed >= 65 && this.iKeyPressed <= 90) {
                if (this.bShiftPressed) {
                    this.theAnswer = new StringBuffer().append(this.theAnswer).append((char) this.iKeyPressed).toString();
                } else {
                    this.theAnswer = new StringBuffer().append(this.theAnswer).append((char) (this.iKeyPressed + 32)).toString();
                }
            }
            if (this.iKeyPressed >= 48 && this.iKeyPressed <= 57) {
                this.theAnswer = new StringBuffer().append(this.theAnswer).append((char) this.iKeyPressed).toString();
            }
            if (this.iKeyPressed >= 96 && this.iKeyPressed <= 105) {
                this.theAnswer = new StringBuffer().append(this.theAnswer).append(this.iKeyPressed - 96).toString();
            }
            switch (this.iKeyPressed) {
                case 8:
                    if (this.theAnswer.length() > 0) {
                        this.theAnswer = this.theAnswer.substring(0, this.theAnswer.length() - 1);
                    }
                    break;
                case cEquipPlacementStats.HULL /* 13 */:
                    delete();
                    break;
                case 32:
                    this.theAnswer = new StringBuffer().append(this.theAnswer).append(" ").toString();
                    break;
                case 192:
                    this.theAnswer = null;
                    delete();
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void drawAnswer() {
        try {
            if (this.theAnswer == null) {
                this.theAnswer = "";
            }
            WTBitmap wTBitmapRenderText = this.font.RenderText(new StringBuffer().append("-").append(this.theAnswer).append("_").toString(), null, this.w - 4, this.font.fontSize);
            wTBitmapRenderText.unsetColorKey();
            this.mdBox.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, this.w - 4, this.font.fontSize, 2, this.h - (this.font.fontSize + 4), this.w - 4, this.font.fontSize);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void onRenderEvent(WTEvent wTEvent) {
        try {
            switch (this.state) {
                case 0:
                    this.h = this.font.getTextHeight(this.question, this.w) + (this.font.fontSize * 3);
                    this.mdBox.addToGameCam(this.Wt.createBlankBitmap(this.w, this.h));
                    this.mdBox.theBitmap.setColor(0, 0, 255);
                    WTBitmap wTBitmapRenderText = this.font.RenderText(this.question, null, this.w - 4, this.h - 4);
                    wTBitmapRenderText.unsetColorKey();
                    this.mdBox.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, this.w - 4, this.h - 4, 2, 2, this.w - 4, this.h - 4);
                    if (!this.bOneChance) {
                        drawAnswer();
                    }
                    this.mdBox.calcSizes();
                    this.mdBox.setPosition(this.x, this.y, false, true);
                    this.state++;
                    break;
                case 1:
                    this.state++;
                    break;
                case 2:
                    this.state++;
                    drawAnswer();
                    break;
                case 3:
                    if (this.mouseMoved) {
                    }
                    if (this.leftClick) {
                        statics.parent.Camera.CheckBuyNow(this.mouseX, this.mouseY, this.leftClick);
                    }
                    if (this.rightClick) {
                    }
                    if (this.iKeyPressed > 0) {
                        if (!this.bOneChance) {
                            drawAnswer();
                        } else {
                            this.theAnswer = new StringBuffer().append(this.theAnswer).append("").append((char) this.iKeyPressed).toString();
                            delete();
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.mouseMoved = false;
        this.rightClick = false;
        this.leftClick = false;
        this.iKeyPressed = -1;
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
                if (this.bOneChance && this.bMouseAsChar) {
                    this.callback.Input("mouse1");
                    this.theAnswer = null;
                    this.retType = -1;
                    delete();
                    break;
                }
                break;
            case 9:
                this.rightClick = true;
                this.Wt.focus();
                if (this.bOneChance && this.bMouseAsChar) {
                    this.callback.Input("mouse2");
                    this.theAnswer = null;
                    this.retType = -1;
                    delete();
                    break;
                }
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.Wt.focus();
                if (this.bOneChance && this.bMouseAsChar) {
                    this.callback.Input("mouse3");
                    this.theAnswer = null;
                    this.retType = -1;
                    delete();
                    break;
                }
                break;
        }
    }

    public void delete() {
        answer();
        this.Wt.setOnRenderEvent(this.nextIO);
        this.Wt.setOnKeyboardEvent(this.nextIO);
        this.Wt.setOnMouseEvent(this.nextIO);
        this.Wt = null;
        this.font = null;
        this.callback = null;
        this.nextIO = null;
        this.mdBox.deleteFromGameCam();
        this.mdBox = null;
    }
}
