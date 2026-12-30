package dark;

import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTOnLoadEvent;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TLOADMETER.class */
public class TLOADMETER implements WTOnLoadEvent {
    private float fPercDone;
    private float fNewPercDone;
    private boolean bLoaded;
    private boolean bDot;
    private int xPos;
    private int yPos;
    private rect dotCoords;
    private int barWidth;
    private int bartype;
    public static final int BARTYPE_BOTTOM = 0;
    public static final int BARTYPE_TOP = 1;
    private WTBitmap bdpic;
    private TMOBILEDROP loadbar = new TMOBILEDROP();
    private TMOBILEDROP loadtext = new TMOBILEDROP();
    private TMOBILEDROP backdrop = new TMOBILEDROP();
    private TMOBILEDROP textdrop = new TMOBILEDROP();
    private TMOBILEDROP theDot = new TMOBILEDROP();
    private TMOBILEDROP prompt = new TMOBILEDROP();
    private TMOBILEDROP blackBar = new TMOBILEDROP();
    private boolean bVisible = true;

    public void SetLoadingText(String str) {
        if (str == null) {
            return;
        }
        if (this.loadtext.theDrop == null) {
            this.loadtext.addToGameCam(statics.parent.Wt.createBlankBitmap(640, 14));
            this.loadtext.theBitmap.setColor(255, 0, 255);
            this.loadtext.theBitmap.setColorKey(255, 0, 255);
            this.loadtext.theBitmap.setTextBkColor(255, 0, 255);
            this.loadtext.theBitmap.setTextColor(255, 255, 255);
            this.loadtext.theBitmap.setTextHeight(8);
            if (this.bartype == 0) {
                this.loadtext.setPosition((statics.screenX - 640) / 2, statics.screenY - (14 + ((statics.screenY - 480) / 2)));
            } else {
                this.loadtext.setPosition((statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
            }
        }
        this.loadtext.theBitmap.setColor(255, 0, 255);
        this.loadtext.theBitmap.drawText(10, 0, str);
    }

    public void initialize(WTCamera wTCamera) {
        initialize(wTCamera, 10, 240);
    }

    public void initialize(WTCamera wTCamera, int i, int i2) {
        initialize(wTCamera, i, i2, "art/menu/dosplash.wjp");
    }

    public void initialize(WTCamera wTCamera, int i, int i2, String str) {
        if (wTCamera == null) {
            return;
        }
        this.backdrop.addToGameCam(statics.parent.Wt.createBlankBitmap(statics.screenX, statics.screenY));
        if (str != null) {
            this.bdpic = statics.parent.Wt.createBitmap(str, statics.READ_TYPE);
            this.bdpic.setName("bdpic");
            this.bdpic.setOnLoad(this);
        }
        this.backdrop.theDrop.setVisible(false);
        this.xPos = i;
        this.yPos = i2;
    }

    public void onLoadComplete(WTObject wTObject) {
        if (wTObject.getName().equalsIgnoreCase("bdpic")) {
            this.backdrop.theBitmap.copyRect(this.bdpic, 0, 0, 0, 640, 480, (statics.screenX / 2) - 320, (statics.screenY / 2) - 240, 640, 480);
            this.backdrop.setPosition(0.0f, 0.0f);
        }
    }

    public TLOADMETER(int i) {
        this.bartype = i;
    }

    public void destroyLoadScreen() {
        delete();
    }

    public void addPrompt(String str, int i, int i2) {
        TFONT tfont;
        if (str == null) {
            return;
        }
        this.prompt.deleteFromGameCam();
        try {
            tfont = statics.parent.common.fntBlues[0];
        } catch (Exception unused) {
            tfont = statics.parent.common.fntMedium;
        }
        this.prompt.addToGameCam(tfont.RenderText(str, null, 640, tfont.getTextHeight(str, 640, true)));
        this.prompt.theDrop.bringToFront();
        this.prompt.setPosition(i, i2, true, true);
        this.prompt.theDrop.setVisible(this.bVisible);
        this.prompt.slideTo((statics.screenX - 640) / 2, (statics.screenY - 480) / 2, 2.0f);
    }

    public void setVisible(boolean z) {
        try {
            this.bVisible = z;
            if (this.loadbar.theDrop != null) {
                this.loadbar.theDrop.setVisible(z);
            }
            if (this.backdrop.theDrop != null) {
                this.backdrop.theDrop.setVisible(z);
            }
            if (this.textdrop.theDrop != null) {
                this.textdrop.theDrop.setVisible(z);
            }
            if (this.prompt.theDrop != null) {
                this.prompt.theDrop.setVisible(z);
            }
            if (this.theDot.theDrop != null) {
                this.theDot.theDrop.setVisible(z);
            }
            if (this.loadtext.theDrop != null) {
                this.loadtext.theDrop.setVisible(z);
            }
            if (this.blackBar.theDrop != null) {
                this.blackBar.theDrop.setVisible(z);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void update() {
        try {
            if (!this.bLoaded) {
                this.bLoaded = true;
                this.loadbar.addToGameCam(statics.parent.Wt.createBlankBitmap(16, 16));
                this.loadbar.theBitmap.setColor(0, 0, 255);
                this.loadbar.calcSizes();
                if (this.bartype == 0) {
                    this.loadbar.setPosition((statics.screenX - 640) / 2, statics.screenY - (14 + ((statics.screenY - 480) / 2)));
                } else {
                    this.loadbar.setPosition((statics.screenX - 640) / 2, 0.0f);
                    this.blackBar.addToGameCam(statics.parent.Wt.createBlankBitmap(16, 16));
                    this.blackBar.calcSizes();
                    this.blackBar.setSize(640, 14);
                    this.blackBar.setPosition((statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
                }
                setVisible(this.bVisible);
                this.backdrop.theDrop.bringToFront();
                setPosition(this.xPos, this.yPos);
                this.fPercDone = 0.0f;
            } else if (this.fNewPercDone != this.fPercDone && this.fNewPercDone <= 100.0f) {
                this.fPercDone = this.fNewPercDone;
                this.barWidth = (int) (640.0f * this.fPercDone * 0.01f);
                this.loadbar.setSize(this.barWidth, 14);
                if (this.bartype == 0) {
                    this.loadbar.setPosition((statics.screenX - 640) / 2, statics.screenY - (14 + ((statics.screenY - 480) / 2)));
                } else {
                    this.loadbar.setPosition((statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
                }
                if (this.bDot) {
                    this.theDot.setPosition(((this.dotCoords.x2 - this.dotCoords.x1) * this.fPercDone * 0.01f) + this.dotCoords.x1, ((this.dotCoords.y2 - this.dotCoords.y1) * this.fPercDone * 0.01f) + this.dotCoords.y1, true);
                }
            }
            if (this.backdrop.theDrop != null) {
                this.backdrop.theDrop.bringToFront();
            }
            if (this.theDot.theDrop != null) {
                this.theDot.theDrop.bringToFront();
            }
            if (this.textdrop.theDrop != null) {
                this.textdrop.theDrop.bringToFront();
            }
            if (this.prompt.theDrop != null) {
                this.prompt.theDrop.bringToFront();
            }
            if (this.blackBar.theDrop != null) {
                this.blackBar.theDrop.bringToFront();
            }
            if (this.loadbar.theDrop != null) {
                this.loadbar.theDrop.bringToFront();
            }
            if (this.loadtext.theDrop != null) {
                this.loadtext.theDrop.bringToFront();
            }
            this.prompt.update();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setPosition(int i, int i2) {
        this.xPos = i;
        this.yPos = i2;
    }

    public void showBar(boolean z) {
        try {
            if (this.loadbar.theDrop != null) {
                this.loadbar.theDrop.setVisible(z);
            }
            if (this.loadtext.theDrop != null) {
                this.loadtext.theDrop.setVisible(z);
            }
            if (this.blackBar.theDrop != null) {
                this.blackBar.theDrop.setVisible(z);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setDone(float f) {
        this.fNewPercDone = f;
    }

    public void delete() {
        try {
            this.loadbar.deleteFromGameCam();
            this.loadtext.deleteFromGameCam();
            this.backdrop.deleteFromGameCam();
            this.textdrop.deleteFromGameCam();
            this.theDot.deleteFromGameCam();
            this.prompt.deleteFromGameCam();
            this.blackBar.deleteFromGameCam();
            System.gc();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void drawText(String str, int i, int i2, int i3) {
        if (str == null) {
            return;
        }
        TFONT tfont = statics.parent.common.fntMedium;
        int textHeight = tfont.getTextHeight(str, i3, true);
        WTBitmap wTBitmapRenderText = tfont.RenderText(str, null, i3, textHeight);
        if (this.textdrop.theBitmap == null) {
            this.textdrop.addToGameCam(statics.parent.Wt.createBlankBitmap(640, 480));
            this.textdrop.calcSizes();
            this.textdrop.theBitmap.setColor(255, 0, 255);
        }
        this.textdrop.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, i3, textHeight, i, i2, i3, textHeight);
        this.textdrop.setPosition((statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
        this.textdrop.theDrop.bringToFront();
        this.textdrop.theDrop.setVisible(this.bVisible);
    }

    public void addDot(int i, int i2, int i3, int i4) {
        this.bDot = true;
        this.dotCoords = new rect(i, i2, i3, i4);
        this.theDot.addToGameCam(statics.parent.Wt.createBlankBitmap(8, 8));
        this.theDot.theBitmap.setColor(250, 20, 75);
        this.theDot.calcSizes();
    }
}
