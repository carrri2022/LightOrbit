package dark;

import java.util.StringTokenizer;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cConfirmBox.class */
public class cConfirmBox implements WTEventCallback {
    private iConfirmBoxCallback answerTo;
    private WTEventCallback nextIO;
    private String question;
    private String[] answers;
    private WT Wt;
    private TFONT font;
    private TMOBILEDROP mdBox;
    private TMOBILEDROP[] mdAnswers;
    private TMOBILEDROP mdHighlighter;
    private int x;
    private int y;
    private int width;
    private int mouseX;
    private int mouseY;
    private int lastMouseOver;
    private int state;
    private boolean mouseMoved;
    private boolean mouseClicked;
    private boolean b_verticalAnswers;
    private boolean b_outOfBounds;
    private int answerswidth;
    private static final int BORDER = 5;

    private void mouseOver(TMOBILEDROP tmobiledrop) {
        this.mdHighlighter.deleteFromGameCam();
        if (tmobiledrop != null) {
            WTBitmap wTBitmapCreateBlankBitmap = this.Wt.createBlankBitmap(tmobiledrop.width + 3, tmobiledrop.height + 3);
            wTBitmapCreateBlankBitmap.setColor(0, 10, 255);
            wTBitmapCreateBlankBitmap.setDrawColor(255, 0, 255);
            wTBitmapCreateBlankBitmap.drawFillRect(1, 1, tmobiledrop.width, tmobiledrop.height);
            wTBitmapCreateBlankBitmap.setColorKey(255, 0, 255);
            this.mdHighlighter.addToGameCam(wTBitmapCreateBlankBitmap);
            this.mdHighlighter.calcSizes();
            this.mdHighlighter.setPosition(tmobiledrop.x1 - 2.0f, tmobiledrop.y1 - 2.0f);
            this.mdHighlighter.theDrop.bringToFront();
        }
    }

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    public cConfirmBox(WT wt, String str, String[] strArr, WTEventCallback wTEventCallback, iConfirmBoxCallback iconfirmboxcallback, TFONT tfont, int i, int i2, int i3, boolean z) {
        if (wt == null || str == null || wTEventCallback == null || iconfirmboxcallback == null || tfont == null) {
            return;
        }
        try {
            this.Wt = wt;
            this.question = str;
            if (strArr == null) {
                this.answers = new String[2];
                this.answers[0] = statics.messageScript.getScriptSetting("/general/yes");
                this.answers[1] = statics.messageScript.getScriptSetting("/general/no");
            } else {
                this.answers = strArr;
            }
            this.b_outOfBounds = z;
            this.nextIO = wTEventCallback;
            this.answerTo = iconfirmboxcallback;
            this.font = tfont;
            this.x = i;
            this.y = i2;
            this.width = Math.min(i3, this.font.getStringPixelWidth(this.question) + 10);
            StringTokenizer stringTokenizer = new StringTokenizer(this.question, " ", false);
            while (stringTokenizer.hasMoreTokens()) {
                this.width = Math.max(this.width, this.font.getStringPixelWidth(stringTokenizer.nextToken()) + 10);
            }
            this.Wt.setOnRenderEvent(this);
            this.Wt.setOnKeyboardEvent(this);
            this.Wt.setOnMouseEvent(this);
            this.mdBox = new TMOBILEDROP();
            this.mdHighlighter = new TMOBILEDROP();
            this.answerswidth = 0;
            this.mdAnswers = new TMOBILEDROP[this.answers.length];
            for (int i4 = 0; i4 < this.answers.length; i4++) {
                int iMin = Math.min(this.font.getStringPixelWidth(this.answers[i4]), this.width - 10);
                this.answerswidth += iMin + 5;
                this.mdAnswers[i4] = new TMOBILEDROP();
                this.mdAnswers[i4].addToGameCam(this.font.RenderText(this.answers[i4], null, iMin, this.font.getTextHeight(this.answers[i4], iMin, true)));
                this.mdAnswers[i4].calcSizes();
                this.mdAnswers[i4].theDrop.setVisible(false);
            }
            if (this.answerswidth > this.width) {
                this.b_verticalAnswers = true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void answer(int i) {
        this.answerTo.ConfirmBoxAnswer(i);
        this.Wt.setOnRenderEvent(this.nextIO);
        this.Wt.setOnKeyboardEvent(this.nextIO);
        this.Wt.setOnMouseEvent(this.nextIO);
        this.mdBox.deleteFromGameCam();
        this.mdBox = null;
        this.mdHighlighter.deleteFromGameCam();
        this.mdHighlighter = null;
        for (int i2 = 0; i2 < this.mdAnswers.length; i2++) {
            this.mdAnswers[i2].deleteFromGameCam();
            this.mdAnswers[i2] = null;
        }
        this.mdAnswers = null;
        this.font = null;
        this.Wt = null;
        this.answerTo = null;
        this.nextIO = null;
        this.question = null;
        this.answers = null;
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
    }

    public void onRenderEvent(WTEvent wTEvent) {
        try {
            switch (this.state) {
                case 0:
                    int i = this.width - 10;
                    int textHeight = this.font.getTextHeight(this.question, this.width - 10, true);
                    WTBitmap wTBitmapRenderText = this.font.RenderText(this.question, null, i, textHeight);
                    int iMax = 0;
                    for (int i2 = 0; i2 < this.mdAnswers.length; i2++) {
                        iMax = this.b_verticalAnswers ? iMax + this.mdAnswers[i2].height + 5 : Math.max(iMax, this.mdAnswers[i2].height);
                    }
                    int i3 = textHeight + iMax + 15;
                    this.mdBox.addToGameCam(this.Wt.createBlankBitmap(this.width, i3));
                    this.mdBox.theBitmap.setDrawColor(0, 10, 255);
                    this.mdBox.theBitmap.drawFillRect(0, 0, this.width, i3);
                    this.mdBox.theBitmap.setDrawColor(0, 0, 0);
                    this.mdBox.theBitmap.drawFillRect(2, 2, this.width - 4, i3 - 4);
                    this.mdBox.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, i, textHeight, 5, 5, i, textHeight);
                    this.mdBox.calcSizes();
                    this.mdBox.setPosition(this.x, this.y, false, true);
                    this.mdBox.theDrop.bringToFront();
                    int i4 = 5;
                    for (int i5 = 0; i5 < this.mdAnswers.length; i5++) {
                        if (this.b_verticalAnswers) {
                            this.mdAnswers[i5].setPosition(this.mdBox.x1 + 5.0f, this.mdBox.y1 + 5.0f + textHeight + i4);
                            i4 += 5 + this.mdAnswers[i5].height;
                        } else {
                            this.mdAnswers[i5].setPosition(((this.mdBox.x1 + (this.mdBox.width / 2)) - (this.answerswidth / 2)) + i4, this.mdBox.y1 + 10.0f + textHeight);
                            i4 += 5 + this.mdAnswers[i5].width;
                        }
                        this.mdAnswers[i5].theDrop.bringToFront();
                        this.mdAnswers[i5].theDrop.setVisible(true);
                    }
                    this.state++;
                    break;
                case 1:
                    if (this.mouseMoved) {
                        this.mouseMoved = false;
                        statics.parent.SetCursorPos(this.mouseX, this.mouseY);
                        int i6 = 0;
                        while (true) {
                            if (i6 < this.mdAnswers.length) {
                                if (!this.mdAnswers[i6].inBox(this.mouseX, this.mouseY)) {
                                    i6++;
                                } else if (this.lastMouseOver != i6) {
                                    mouseOver(this.mdAnswers[i6]);
                                }
                            }
                        }
                        if (this.lastMouseOver != i6 && i6 == this.mdAnswers.length) {
                            mouseOver(null);
                        }
                        this.lastMouseOver = i6;
                    }
                    if (this.mouseClicked) {
                        this.mouseClicked = false;
                        int length = this.mdAnswers.length;
                        int i7 = 0;
                        while (true) {
                            if (i7 < length) {
                                if (this.mdAnswers[i7].inBox(this.mouseX, this.mouseY)) {
                                    answer(i7);
                                } else {
                                    i7++;
                                }
                            }
                        }
                        if (this.b_outOfBounds && i7 == length) {
                            answer(-1);
                        } else {
                            statics.parent.Camera.CheckBuyNow(this.mouseX, this.mouseY, this.mouseClicked);
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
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
                this.mouseClicked = true;
                break;
            case 9:
                this.Wt.focus();
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.Wt.focus();
                break;
        }
    }
}
