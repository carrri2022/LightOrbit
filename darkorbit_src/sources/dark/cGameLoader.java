package dark;

import java.util.Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTDrop;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;
import wildtangent.webdriver.WTFile;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTOnLoadEvent;
import wildtangent.webdriver.WTStage;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cGameLoader.class */
public class cGameLoader implements WTEventCallback, WTConstants, WTOnLoadEvent {
    private WT Wt;
    private WTStage Stage;
    private WTCamera cam;
    private WTDrop theDrop;
    private WTDrop barDrop;
    private WTBitmap theBitmap;
    private WTBitmap barBitmap;
    private int state;
    private float numrenders = 41.0f;
    private float currender = 0.0f;
    private Main mainref;
    private Vector classesToLoad;
    boolean alreadyLoaded;

    private String loadClasses() {
        if (this.classesToLoad.isEmpty()) {
            return null;
        }
        String str = (String) this.classesToLoad.elementAt(0);
        try {
            this.classesToLoad.removeElementAt(0);
            Class.forName(str);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return str;
    }

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    public void onLoadComplete(WTObject wTObject) {
        if (this.alreadyLoaded) {
            return;
        }
        try {
            if (wTObject.getErrorNumber() > 0 || !wTObject.isValid()) {
                statics.READ_TYPE = 0;
                this.Wt.outDebugString("Using read mode 0");
            } else {
                statics.READ_TYPE = 2;
                this.Wt.outDebugString("Using read mode 2");
            }
        } catch (Exception e) {
            e.printStackTrace();
            statics.READ_TYPE = 0;
        }
    }

    public cGameLoader() {
        this.alreadyLoaded = false;
        try {
            this.mainref = Main.mref;
            this.Wt = this.mainref.Wt;
            this.Wt.setOnRenderEvent(this);
            this.Wt.setOnExceptionEvent(this);
            this.Wt.setOnMouseEvent(this);
            this.Wt.setOnKeyboardEvent(this);
            this.Stage = this.Wt.createStage();
            this.cam = this.Stage.createCamera();
            this.state = 0;
            this.classesToLoad = new Vector(10);
            this.alreadyLoaded = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initIO() {
        this.Wt.setOnKeyboardEvent(statics.io);
        this.Wt.setNotifyKeyboardEvent(true);
        this.Wt.setOnMouseEvent(statics.io);
        this.Wt.setNotifyMouseEvent(1);
        this.Wt.setOnRenderEvent(statics.io);
        this.Wt.setOnExceptionEvent(statics.io);
        this.Wt.setErrorHandling(0);
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
    }

    private void QueueClass(String str) {
        this.classesToLoad.addElement(str);
    }

    private void outText(String str) {
        this.theBitmap.setColor(255, 0, 255);
        this.theBitmap.drawText(1, 1, str);
    }

    public void onRenderEvent(WTEvent wTEvent) {
        try {
            if (this.currender > 1.0f) {
                Main.mref.elapsedTime += wTEvent.getInterval() / 1000.0f;
            }
            this.currender += 1.0f;
            switch (this.state) {
                case 0:
                    System.out.println("showing");
                    try {
                        Main.host.eval("show()");
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    System.out.println("creating text stuff");
                    this.theBitmap = this.Wt.createBlankBitmap(320, 40);
                    this.theBitmap.setTextHeight(8);
                    this.theBitmap.setTextBkColor(255, 0, 255);
                    this.theBitmap.setTextColor(255, 255, 255);
                    this.theBitmap.setColorKey(255, 0, 255);
                    outText("Loading classes");
                    this.theDrop = this.cam.addDrop(this.theBitmap, true);
                    this.barBitmap = this.Wt.createBlankBitmap(16, 16);
                    this.barBitmap.setColor(0, 0, 255);
                    this.barDrop = this.cam.addDrop(this.barBitmap, true);
                    this.barDrop.setPosition(0, 0);
                    this.theDrop.bringToFront();
                    this.state++;
                    break;
                case 1:
                    QueueClass("util.XYZ_Vector");
                    QueueClass("dark.statics");
                    QueueClass("dark.trig");
                    QueueClass("dark.MathMethods");
                    QueueClass("dark.assetManager");
                    QueueClass("util.MATRIX4x3");
                    QueueClass("util.VEC3D");
                    QueueClass("dark.object");
                    QueueClass("dark.camControl");
                    QueueClass("terrain.TMAPPATCH");
                    QueueClass("terrain.TMAPOBJECT");
                    QueueClass("terrain.scape");
                    QueueClass("util.DataStorage");
                    QueueClass("dark.cSoundManager");
                    QueueClass("pStats.cStatsManager");
                    QueueClass("dark.TLOADMETER");
                    QueueClass("dark.linkList");
                    QueueClass("dark.game");
                    QueueClass("dark.TWTIO");
                    QueueClass("dark.Script");
                    QueueClass("dark.rect");
                    QueueClass("dark.TMOBILEDROP");
                    QueueClass("dark.cCLT");
                    QueueClass("menu.cButton");
                    QueueClass("menu.cMenu");
                    QueueClass("menu.MenuMain");
                    QueueClass("terrain.TMAPDEF");
                    QueueClass("dark.player");
                    QueueClass("dark.hud");
                    QueueClass("rbay.cRBay");
                    QueueClass("dark.commonAssets");
                    QueueClass("dark.Item");
                    QueueClass("dark.I_Shield");
                    QueueClass("dark.itemInfo");
                    QueueClass("dark.fx_TSCREENFADE");
                    this.state++;
                    break;
                case 2:
                    String strLoadClasses = loadClasses();
                    if (strLoadClasses != null) {
                        outText(new StringBuffer().append("Loaded class ").append(strLoadClasses).toString());
                    } else {
                        this.state++;
                        outText("Type2 testing...");
                    }
                    break;
                case 3:
                    testRead();
                    this.state++;
                    break;
                case 4:
                    makeGame();
                    outText("Create IO");
                    this.state++;
                    break;
                case 5:
                    makeIO();
                    outText("Initializing Dark Orbit");
                    this.state++;
                    break;
                case 6:
                    initIO();
                    this.cam.removeDrop(this.theDrop);
                    this.theDrop.detach();
                    this.theBitmap.destroy();
                    this.theDrop = null;
                    this.theBitmap = null;
                    this.barDrop.detach();
                    this.barBitmap.destroy();
                    this.barDrop = null;
                    this.barBitmap = null;
                    this.state++;
                    break;
            }
        } catch (Exception e2) {
            e2.printStackTrace();
        }
        if (this.barDrop != null) {
            this.barDrop.setSize((int) ((this.currender / this.numrenders) * 640.0f), 14);
            this.barDrop.setPosition(0, 0);
            this.barDrop.bringToFront();
        }
        if (this.theDrop != null) {
            this.theDrop.bringToFront();
        }
    }

    public void onMouseEvent(WTEvent wTEvent) {
    }

    private void testRead() {
        try {
            WTFile file = this.Wt.readFile(statics.s_bayconfigFile, 2);
            file.setOnLoad(this);
            if (file.getErrorNumber() > 0 || !file.isValid()) {
                statics.READ_TYPE = 0;
                this.Wt.outDebugString("Using read mode 0");
                onLoadComplete(file);
            }
            outText("Create Game");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void makeIO() {
        statics.io = new TWTIO(this.mainref);
    }

    private void makeGame() {
        trig.makeTables();
        statics.bSOUNDSUPPORT = Main.bSOUNDSUPPORT;
        statics.bLowBandwidth = Main.bLowBandwidth;
        statics.parent = new game(this.Wt, this.Stage, this.cam);
    }
}
