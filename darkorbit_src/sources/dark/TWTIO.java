package dark;

import java.util.StringTokenizer;
import menu.MenuMain;
import pStats.cEquipPlacementStats;
import rbay.cRBay;
import util.XYZ_Vector;
import wildtangent.webdriver.WTEvent;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TWTIO.class */
public class TWTIO implements WTEventCallback {
    public Main pMain;
    public static TWTIO io;
    private TLOADMETER lsLoadScreen;
    private float fLoadedPercent;
    private boolean leaveBay;
    private io_Key enableWeap1;
    private io_Key enableWeap2;
    private io_Key enableWeap3;
    private io_Key enableWeap4;
    private io_Key firePrimaryKey;
    private io_Key backwardKey;
    private io_Key forwardKey;
    private io_Key pauseKey;
    private io_Key camZoomInKey;
    private io_Key switchSecondaryKey;
    private io_Key fireSecondaryKey;
    private io_Key camZoomOutKey;
    private io_Key camRecenterKey;
    private io_Key strafeLeftKey;
    private io_Key strafeRightKey;
    private io_Key turnLeftKey;
    private io_Key turnRightKey;
    private io_Key hurtSelfKey;
    private io_Key toggleFullscreenKey;
    private io_Key listAllObjectsKey;
    private io_Key lightKey;
    private io_Key advanceTextKey;
    static io_Key menuKey;
    private io_Key[] keys;
    private int key;
    private int tEvtype;
    public Script configScript;
    private boolean splashUp;
    private boolean gameRunning;
    private boolean mouseMoved;
    private int iWidth;
    private int iHeight;
    private int mouseX;
    private int mouseY;
    private float camD;
    private float tFloat;
    private XYZ_Vector tVec;
    private XYZ_Vector tVec2;
    private int iInitState;
    private float fLastTick;
    public final int iMaxKeysToOneControl = 2;
    private boolean bAnomaly = false;

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TWTIO$io_Key.class */
    public class io_Key {
        boolean pressed;
        boolean released;
        final TWTIO this$0;

        public io_Key(TWTIO twtio) {
            this.this$0 = twtio;
            twtio.getClass();
            this.pressed = false;
            this.released = false;
        }
    }

    public void getMouseWorldPos(XYZ_Vector xYZ_Vector) {
        statics.parent.Camera.screenToWorld(this.mouseX, this.mouseY, 5.0f, this.tVec);
        this.tVec.x = statics.parent.Camera.position.x - this.tVec.x;
        this.tVec.y = statics.parent.Camera.position.y - this.tVec.y;
        this.tVec.z = statics.parent.Camera.position.z - this.tVec.z;
        this.tFloat = (statics.parent.Camera.target.position.y - statics.parent.Camera.position.y) / this.tVec.y;
        xYZ_Vector.x = statics.parent.Camera.position.x + (this.tVec.x * this.tFloat);
        xYZ_Vector.y = statics.parent.Camera.position.y + (this.tVec.y * this.tFloat);
        xYZ_Vector.z = statics.parent.Camera.position.z + (this.tVec.z * this.tFloat);
    }

    public void saveBindings() {
        String string = "";
        for (int i = 0; i < this.keys.length; i++) {
            if (this.keys[i] != null) {
                string = new StringBuffer().append(string).append(i).append("=").append(getIOKeyBindString(this.keys[i])).append(":").toString();
            }
        }
        if (statics.parent.getGameVersion() == 1) {
            statics.parent.setData("DOCONTROLS", string);
        } else {
            statics.setCookie("DOCONTROLS", string);
        }
    }

    public void resetDefaultBindings() {
        try {
            if (this.configScript.getScriptSetting("/keys") != null) {
                unBindAll();
                int scriptChildCount = this.configScript.getScriptChildCount("/keys");
                for (int i = 0; i < scriptChildCount; i++) {
                    bindKey(this.configScript.getScriptSettingChildName("/keys", i), this.configScript.getScriptSetting("/keys", i));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void UnPressAllKeys() {
        try {
            try {
                if (statics.parent.Ship.a_thrustSound != null) {
                    statics.parent.Ship.a_thrustSound.setVolume(0);
                }
            } catch (Exception unused) {
            }
            if (this.firePrimaryKey.pressed || this.firePrimaryKey.released) {
                this.firePrimaryKey.pressed = false;
                this.firePrimaryKey.released = false;
                if (statics.parent != null && statics.parent.Ship != null) {
                    statics.parent.Ship.firePrimary(true);
                }
            }
            for (int i = 0; i < this.keys.length; i++) {
                if (this.keys[i] != null) {
                    io_Key io_key = this.keys[i];
                    this.keys[i].released = false;
                    io_key.pressed = false;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void bindKey(int i, io_Key io_key) {
        if (io_key == null || countBindings(io_key) > 2 || i < 0 || i >= 259) {
            return;
        }
        this.keys[i] = io_key;
    }

    public void bindKey(String str, String str2) {
        bindKey(toAscii(str, true), getIOKey(str2));
    }

    public void onExceptionEvent(WTEvent wTEvent) {
    }

    public int toAscii(String str, boolean z) {
        char upperCase = 65535;
        if (str.toLowerCase().equals("space")) {
            upperCase = ' ';
        }
        if (str.toLowerCase().equals("mouse1")) {
            upperCase = 255;
        }
        if (str.toLowerCase().equals("mouse2")) {
            upperCase = 256;
        }
        if (str.toLowerCase().equals("mouse3")) {
            upperCase = 257;
        }
        if (str.toLowerCase().equals("semicolon")) {
            upperCase = 186;
        }
        if (str.toLowerCase().equals("equals")) {
            upperCase = 187;
        }
        if (str.toLowerCase().equals("backslash")) {
            upperCase = 220;
        }
        if (str.toLowerCase().equals("comma")) {
            upperCase = 188;
        }
        if (str.toLowerCase().equals("dash")) {
            upperCase = 189;
        }
        if (str.toLowerCase().equals("period")) {
            upperCase = 190;
        }
        if (str.toLowerCase().equals("fslash")) {
            upperCase = 191;
        }
        if (str.toLowerCase().equals("tilde")) {
            upperCase = 192;
        }
        if (str.equals("`") || str.equals("~")) {
            upperCase = 192;
        }
        if (str.toLowerCase().equals("quote")) {
            upperCase = 222;
        }
        if (str.toLowerCase().equals("left")) {
            upperCase = '%';
        }
        if (str.toLowerCase().equals("up")) {
            upperCase = '&';
        }
        if (str.toLowerCase().equals("right")) {
            upperCase = '\'';
        }
        if (str.toLowerCase().equals("down")) {
            upperCase = '(';
        }
        if (str.toLowerCase().equals("enter")) {
            upperCase = '\r';
        }
        if (str.toLowerCase().equals("kp_0")) {
            upperCase = '`';
        }
        if (str.toLowerCase().equals("kp_1")) {
            upperCase = 'a';
        }
        if (str.toLowerCase().equals("kp_2")) {
            upperCase = 'b';
        }
        if (str.toLowerCase().equals("kp_3")) {
            upperCase = 'c';
        }
        if (str.toLowerCase().equals("kp_4")) {
            upperCase = 'd';
        }
        if (str.toLowerCase().equals("kp_5")) {
            upperCase = 'e';
        }
        if (str.toLowerCase().equals("kp_6")) {
            upperCase = 'f';
        }
        if (str.toLowerCase().equals("kp_7")) {
            upperCase = 'g';
        }
        if (str.toLowerCase().equals("kp_8")) {
            upperCase = 'h';
        }
        if (str.toLowerCase().equals("kp_9")) {
            upperCase = 'i';
        }
        if (str.toLowerCase().equals("kp_star")) {
            upperCase = 'j';
        }
        if (str.toLowerCase().equals("kp_plus")) {
            upperCase = 'k';
        }
        if (str.toLowerCase().equals("kp_minus")) {
            upperCase = 'm';
        }
        if (str.toLowerCase().equals("kp_del")) {
            upperCase = 'n';
        }
        if (str.toLowerCase().equals("kp_slash")) {
            upperCase = 'o';
        }
        if (upperCase < 0 && str.length() == 1) {
            upperCase = Character.toUpperCase(str.charAt(0));
            if (z && ((upperCase < 'A' || upperCase > 'Z') && (upperCase < '0' || upperCase > '9'))) {
                upperCase = 65535;
            }
        }
        return upperCase;
    }

    public TWTIO(Main main) {
        io = this;
        this.iInitState = 0;
        this.leaveBay = false;
        this.keys = new io_Key[258];
        this.pMain = main;
        this.enableWeap1 = new io_Key(this);
        this.enableWeap2 = new io_Key(this);
        this.enableWeap3 = new io_Key(this);
        this.enableWeap4 = new io_Key(this);
        this.firePrimaryKey = new io_Key(this);
        this.backwardKey = new io_Key(this);
        this.forwardKey = new io_Key(this);
        this.pauseKey = new io_Key(this);
        this.camZoomInKey = new io_Key(this);
        this.switchSecondaryKey = new io_Key(this);
        this.fireSecondaryKey = new io_Key(this);
        this.camZoomOutKey = new io_Key(this);
        this.camRecenterKey = new io_Key(this);
        this.strafeLeftKey = new io_Key(this);
        this.strafeRightKey = new io_Key(this);
        this.hurtSelfKey = new io_Key(this);
        this.toggleFullscreenKey = new io_Key(this);
        this.listAllObjectsKey = new io_Key(this);
        this.lightKey = new io_Key(this);
        menuKey = new io_Key(this);
        this.advanceTextKey = new io_Key(this);
        this.turnLeftKey = new io_Key(this);
        this.turnRightKey = new io_Key(this);
        this.gameRunning = false;
        this.mouseMoved = false;
        this.tVec = new XYZ_Vector();
        this.tVec2 = new XYZ_Vector();
        this.splashUp = true;
        screenResize(this.pMain.Wt.getWidth(), this.pMain.Wt.getHeight());
        this.mouseY = 0;
        this.mouseX = 0;
    }

    private void screenResize(int i, int i2) {
        this.iWidth = i;
        statics.screenX = i;
        this.iHeight = i2;
        statics.screenY = i2;
        if (this.iHeight > this.iWidth) {
            this.camD = (this.iHeight / 2.0f) / 0.5f;
        } else {
            this.camD = (this.iWidth / 2.0f) / 0.5f;
        }
    }

    public void unBindKey(String str) {
        unBindKey(toAscii(str, false));
    }

    public void unBindKey(int i) {
        if (i < 0 || i >= 259) {
            return;
        }
        this.keys[i] = null;
    }

    public void unBindKey(String str, int i) {
        int i2 = 0;
        io_Key iOKey = getIOKey(str);
        int i3 = 0;
        while (i3 < this.keys.length) {
            if (this.keys[i3] == iOKey) {
                if (i2 == i) {
                    break;
                } else {
                    i2++;
                }
            }
            i3++;
        }
        if (i3 < this.keys.length) {
            unBindKey(i3);
        }
    }

    public String getIOKey(String str, int i) {
        int i2 = 0;
        io_Key iOKey = getIOKey(str);
        int i3 = 0;
        while (i3 < this.keys.length) {
            if (this.keys[i3] == iOKey) {
                if (i2 == i) {
                    break;
                }
                i2++;
            }
            i3++;
        }
        return i3 < this.keys.length ? fromAscii(i3) : "---";
    }

    public io_Key getIOKey(String str) {
        io_Key io_key = null;
        if (str.toLowerCase().equals("fire")) {
            io_key = this.firePrimaryKey;
        }
        if (str.toLowerCase().equals("fireprimary")) {
            io_key = this.firePrimaryKey;
        }
        if (str.toLowerCase().equals("secondaryfire")) {
            io_key = this.fireSecondaryKey;
        }
        if (str.toLowerCase().equals("firesecondary")) {
            io_key = this.fireSecondaryKey;
        }
        if (str.toLowerCase().equals("strafeleft")) {
            io_key = this.strafeLeftKey;
        }
        if (str.toLowerCase().equals("straferight")) {
            io_key = this.strafeRightKey;
        }
        if (str.toLowerCase().equals("forward")) {
            io_key = this.forwardKey;
        }
        if (str.toLowerCase().equals("backward")) {
            io_key = this.backwardKey;
        }
        if (str.toLowerCase().equals("cycleweap")) {
            io_key = this.switchSecondaryKey;
        }
        if (str.toLowerCase().equals("switchweap")) {
            io_key = this.switchSecondaryKey;
        }
        if (str.toLowerCase().equals("fullscreen")) {
            io_key = this.toggleFullscreenKey;
        }
        if (str.toLowerCase().equals("weaptoggle1")) {
            io_key = this.enableWeap1;
        }
        if (str.toLowerCase().equals("weaptoggle2")) {
            io_key = this.enableWeap2;
        }
        if (str.toLowerCase().equals("weaptoggle3")) {
            io_key = this.enableWeap3;
        }
        if (str.toLowerCase().equals("weaptoggle4")) {
            io_key = this.enableWeap4;
        }
        if (str.toLowerCase().equals("pause")) {
            io_key = this.pauseKey;
        }
        if (str.toLowerCase().equals("camzoomin")) {
            io_key = this.camZoomInKey;
        }
        if (str.toLowerCase().equals("camzoomout")) {
            io_key = this.camZoomOutKey;
        }
        if (str.toLowerCase().equals("camrecenter")) {
            io_key = this.camRecenterKey;
        }
        if (str.toLowerCase().equals("selfdamage")) {
            io_key = this.hurtSelfKey;
        }
        if (str.toLowerCase().equals("listobjects")) {
            io_key = this.listAllObjectsKey;
        }
        if (str.toLowerCase().equals("shiplight")) {
            io_key = this.lightKey;
        }
        if (str.toLowerCase().equals("advancetext")) {
            io_key = this.advanceTextKey;
        }
        if (str.toLowerCase().equals("turnleft")) {
            io_key = this.turnLeftKey;
        }
        if (str.toLowerCase().equals("turnright")) {
            io_key = this.turnRightKey;
        }
        if (str.toLowerCase().equals("menu")) {
            io_key = menuKey;
        }
        return io_key;
    }

    public void onKeyboardEvent(WTEvent wTEvent) {
        this.key = wTEvent.getKey();
        if (wTEvent.getKeyState() != 1) {
            if (this.keys[this.key] != null) {
                this.keys[this.key].pressed = false;
                this.keys[this.key].released = true;
                return;
            }
            return;
        }
        if (statics.bKeyChecks) {
            statics.bKeypressed = true;
        } else if (this.keys[this.key] != null) {
            this.keys[this.key].pressed = true;
            this.keys[this.key].released = false;
        }
    }

    private void unBindAll() {
        for (int i = 0; i < this.keys.length; i++) {
            this.keys[i] = null;
        }
    }

    public void onRenderEvent(WTEvent wTEvent) {
        int i;
        int i2;
        if (!this.gameRunning) {
            this.splashUp = false;
            if (this.lsLoadScreen != null) {
                this.lsLoadScreen.update();
                this.lsLoadScreen.setDone((int) this.fLoadedPercent);
            }
            switch (this.iInitState) {
                case 0:
                    if (this.pMain.Wt.checkVersion("2.1") >= 0) {
                        this.pMain.Wt.setOption(0, false);
                    }
                    this.iInitState++;
                case 1:
                    screenResize(this.pMain.Wt.getWidth(), this.pMain.Wt.getHeight());
                    if (statics.parent.getGameVersion() == 3) {
                        this.lsLoadScreen = new TLOADMETER(1);
                    } else {
                        this.lsLoadScreen = new TLOADMETER(0);
                    }
                    this.lsLoadScreen.initialize(statics.parent.Camera.cam);
                    this.lsLoadScreen.update();
                    this.fLoadedPercent = 1.0f;
                    this.lsLoadScreen.setDone(this.fLoadedPercent);
                    this.lsLoadScreen.SetLoadingText("Initializing");
                    this.lsLoadScreen.update();
                    this.iInitState++;
                    break;
                case 2:
                    if (this.configScript == null) {
                        this.lsLoadScreen.SetLoadingText("Adding key config file");
                        this.configScript = new Script();
                        this.configScript.addScriptFile(this.pMain.Wt, "dark.wcfg");
                    }
                    this.fLoadedPercent += 0.5f;
                    if (this.configScript.isLoaded()) {
                        this.iInitState++;
                    }
                    break;
                case 3:
                    this.lsLoadScreen.SetLoadingText("Reading key bindings");
                    if (!loadBindings()) {
                        resetDefaultBindings();
                    }
                    saveBindings();
                    this.fLoadedPercent += 10.0f;
                    this.iInitState++;
                case 4:
                    if (statics.darkScript == null) {
                        this.lsLoadScreen.SetLoadingText("Adding Dark Orbit config file");
                        statics.darkScript = new Script();
                        statics.darkScript.addScriptFile(this.pMain.Wt, new StringBuffer().append("orbit").append(statics.parent.getGameVersion() == 3 ? "low" : "").append(".wcfg").toString());
                    }
                    this.fLoadedPercent += 0.5f;
                    if (statics.darkScript.isLoaded()) {
                        this.iInitState++;
                    }
                    break;
                case 5:
                    if (statics.messageScript == null) {
                        this.lsLoadScreen.SetLoadingText("Adding text messages file");
                        statics.messageScript = new Script();
                        statics.messageScript.addScriptFile(this.pMain.Wt, "messages.wcfg");
                    }
                    this.fLoadedPercent += 0.5f;
                    if (statics.messageScript.isLoaded()) {
                        this.iInitState++;
                    }
                    break;
                case 6:
                    this.lsLoadScreen.SetLoadingText(statics.messageScript.getScriptSetting("/init/pref"));
                    statics.parent.loadPreferences();
                    statics.parent.setDetailLevel(statics.parent.iDetailLevel);
                    this.iInitState++;
                    this.fLoadedPercent += 10.0f;
                    break;
                case 7:
                    this.lsLoadScreen.SetLoadingText(statics.messageScript.getScriptSetting("/init/common"));
                    if (statics.parent.common == null) {
                        statics.parent.common = new commonAssets();
                        statics.parent.common.initNews();
                    }
                    this.fLoadedPercent += 10.0f;
                    this.iInitState++;
                    break;
                case 8:
                    this.lsLoadScreen.SetLoadingText(statics.messageScript.getScriptSetting("/init/reticle"));
                    statics.parent.AddCursor();
                    this.fLoadedPercent += 5.0f;
                    this.iInitState++;
                    break;
                case 9:
                    this.lsLoadScreen.SetLoadingText(statics.messageScript.getScriptSetting("/init/fonts"));
                    statics.parent.common.LoadFonts();
                    this.iInitState++;
                    this.fLoadedPercent += 3.0f;
                    break;
                case 10:
                    if (statics.parent.common.fontsLoaded()) {
                        statics.parent.saveStats();
                        this.lsLoadScreen.SetLoadingText(new StringBuffer().append(statics.messageScript.getScriptSetting("/init/countdown")).append((int) (15.0f - Main.mref.elapsedTime)).toString());
                        this.iInitState++;
                    }
                    this.fLoadedPercent = MathMethods.Clamp(this.fLoadedPercent + 0.3f, this.fLoadedPercent, 90.0f);
                    break;
                case 11:
                    this.fLoadedPercent = MathMethods.Clamp(this.fLoadedPercent + 0.15f, this.fLoadedPercent, 100.0f);
                    this.lsLoadScreen.SetLoadingText(new StringBuffer().append(statics.messageScript.getScriptSetting("/init/countdown")).append((int) (15.0f - Main.mref.elapsedTime)).toString());
                    if (!this.splashUp) {
                        this.iInitState++;
                        this.lsLoadScreen.showBar(false);
                        new MenuMain(this.pMain.Wt, this, statics.parent.common.fntGreys, statics.parent.common.fntBlues, null);
                    }
                    break;
                case cEquipPlacementStats.SHIELD /* 12 */:
                    this.lsLoadScreen.setVisible(false);
                    this.lsLoadScreen.destroyLoadScreen();
                    this.lsLoadScreen = null;
                    this.iInitState++;
                case cEquipPlacementStats.HULL /* 13 */:
                    statics.parent.screenFader = new fx_TSCREENFADE();
                    this.iInitState++;
                default:
                    statics.currentTime = 0L;
                    statics.timingTick = 0.033f;
                    this.gameRunning = true;
                    break;
            }
        } else {
            if (this.keys[255] != null && this.keys[255].pressed) {
                this.pMain.Wt.setMouseCursorState(0);
            }
            statics.timingTick = ((wTEvent.getInterval() / 1000.0f) * 0.25f) + (statics.timingTick * 0.75f);
            if (statics.timingTick > 0.15f) {
                statics.timingTick = 0.15f;
            }
            statics.currentTime = wTEvent.getTime();
            if (statics.timingTick > this.fLastTick + 0.004f) {
                if (!this.bAnomaly) {
                    statics.timingTick = this.fLastTick;
                }
                this.bAnomaly = true;
            } else {
                this.bAnomaly = false;
            }
            this.fLastTick = statics.timingTick;
            statics.parent.Camera.CheckBuyNow(this.mouseX, this.mouseY, this.keys[255].pressed);
            if (statics.parent.paused || statics.parent.upgrading) {
                if (statics.parent.Ship.a_thrustSound != null) {
                    statics.parent.Ship.a_thrustSound.setVolume(0);
                }
                if (this.firePrimaryKey.pressed || this.firePrimaryKey.released) {
                    this.firePrimaryKey.pressed = false;
                    this.firePrimaryKey.released = false;
                    statics.parent.Ship.firePrimary(true);
                }
                if (statics.parent.paused && statics.parent.upgrading) {
                    statics.parent.paused = !statics.parent.paused;
                    statics.parent.Camera.shipHud.setPausedMessage(statics.parent.paused);
                    if (!statics.parent.paused) {
                        UnPressAllKeys();
                    }
                }
                if (statics.parent.upgrading) {
                    new cRBay(this.pMain.Wt, this, statics.parent.common.fntGreys, statics.parent.common.fntBlues);
                    UnPressAllKeys();
                }
            } else {
                if (statics.parent.Ship.isdead) {
                    if (statics.parent.fRespawnTimer >= 0.0f) {
                        statics.parent.fRespawnTimer -= statics.timingTick;
                    }
                    if (this.mouseMoved) {
                        this.mouseMoved = false;
                        statics.parent.SetCursorPos(this.mouseX, this.mouseY);
                    }
                    if (this.firePrimaryKey.released) {
                        this.firePrimaryKey.released = false;
                        this.firePrimaryKey.pressed = false;
                        if (statics.parent.fRespawnTimer < 0.0f) {
                            System.gc();
                            statics.parent.Ship.respawn();
                        }
                    }
                } else {
                    if (this.mouseMoved && statics.parent.playerControl && statics.parent.Camera.target != null && statics.parent.Camera.target.position != null) {
                        this.mouseMoved = false;
                        statics.parent.SetCursorPos(this.mouseX, this.mouseY);
                        getMouseWorldPos(statics.mouseWorldPos);
                        statics.parent.Ship.desiredHeading = statics.parent.Camera.target.headingTo(statics.mouseWorldPos);
                    }
                    if (this.turnLeftKey.released || this.turnRightKey.released) {
                        io_Key io_key = this.turnLeftKey;
                        this.turnRightKey.released = false;
                        io_key.released = false;
                        if (!this.turnLeftKey.pressed && !this.turnRightKey.pressed && statics.parent.playerControl && statics.parent.Camera.target != null) {
                            statics.parent.Ship.desiredHeading = statics.parent.Camera.target.heading;
                        }
                    }
                    if (this.turnLeftKey.pressed && statics.parent.playerControl && statics.parent.Camera.target != null) {
                        statics.parent.Ship.desiredHeading = statics.parent.Camera.target.heading - 90.0f;
                        if (statics.parent.Ship.desiredHeading < 0.0f) {
                            statics.parent.Ship.desiredHeading += 360.0f;
                        }
                    }
                    if (this.turnRightKey.pressed && statics.parent.playerControl && statics.parent.Camera.target != null) {
                        statics.parent.Ship.desiredHeading = statics.parent.Camera.target.heading + 90.0f;
                        if (statics.parent.Ship.desiredHeading > 360.0f) {
                            statics.parent.Ship.desiredHeading -= 360.0f;
                        }
                    }
                    if (this.switchSecondaryKey.pressed) {
                        this.switchSecondaryKey.pressed = false;
                        statics.parent.Ship.switchWeapons(2);
                    }
                    if (this.forwardKey.pressed && statics.parent.playerControl) {
                        statics.parent.Ship.accelerate(2);
                    }
                    if (this.backwardKey.pressed && statics.parent.playerControl) {
                        statics.parent.Ship.accelerate(-2);
                    }
                    if (this.camZoomInKey.pressed) {
                        statics.parent.Camera.rotateCamera((-135.0f) * statics.timingTick, true);
                    }
                    if (this.camZoomOutKey.pressed) {
                        statics.parent.Camera.rotateCamera(135.0f * statics.timingTick, true);
                    }
                    if (this.camRecenterKey.pressed) {
                        statics.parent.Camera.AutoCenterCamera();
                    }
                    if (this.strafeLeftKey.pressed && statics.parent.playerControl) {
                        statics.parent.Ship.strafe(-1);
                    }
                    if (this.strafeRightKey.pressed && statics.parent.playerControl) {
                        statics.parent.Ship.strafe(1);
                    }
                    if (this.listAllObjectsKey.pressed) {
                        this.listAllObjectsKey.pressed = false;
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Ship position: ").append(statics.parent.Ship.position.printValues()).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Player Inventory Flags: ").append(statics.parent.Ship.inventoryFlags).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Bonkers: ").append(statics.parent.St_BonkerKills).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Fighters: ").append(statics.parent.St_FighterKills).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Hiders: ").append(statics.parent.St_HiderKills).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Turrets: ").append(statics.parent.St_TurretKills).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Cash: ").append(statics.parent.St_Cash).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Time: ").append(statics.parent.St_Time).toString());
                        this.pMain.Wt.outDebugString(new StringBuffer().append("Deaths: ").append(statics.parent.St_Deaths).toString());
                    }
                    if (this.enableWeap1.pressed) {
                        this.enableWeap1.pressed = false;
                        if (statics.parent.Ship.primaryWeapon[0] != null) {
                            if (this.firePrimaryKey.pressed) {
                                statics.parent.Ship.firePrimary(true);
                            }
                            statics.parent.Ship.primaryWeapon[0].itemId.enable = !statics.parent.Ship.primaryWeapon[0].itemId.enable;
                            statics.parent.Camera.shipHud.highlightPrimaryIcon(0, statics.parent.Ship.primaryWeapon[0].itemId.enable);
                        }
                    }
                    if (this.enableWeap2.pressed) {
                        this.enableWeap2.pressed = false;
                        if (statics.parent.Ship.primaryWeapon[1] != null) {
                            if (this.firePrimaryKey.pressed) {
                                statics.parent.Ship.firePrimary(true);
                            }
                            statics.parent.Ship.primaryWeapon[1].itemId.enable = !statics.parent.Ship.primaryWeapon[1].itemId.enable;
                            statics.parent.Camera.shipHud.highlightPrimaryIcon(1, statics.parent.Ship.primaryWeapon[1].itemId.enable);
                        }
                    }
                    if (this.enableWeap3.pressed) {
                        this.enableWeap3.pressed = false;
                        if (statics.parent.Ship.primaryWeapon[2] != null) {
                            if (this.firePrimaryKey.pressed) {
                                statics.parent.Ship.firePrimary(true);
                            }
                            statics.parent.Ship.primaryWeapon[2].itemId.enable = !statics.parent.Ship.primaryWeapon[2].itemId.enable;
                            statics.parent.Camera.shipHud.highlightPrimaryIcon(2, statics.parent.Ship.primaryWeapon[2].itemId.enable);
                        }
                    }
                    if (this.enableWeap4.pressed) {
                        this.enableWeap4.pressed = false;
                        if (statics.parent.Ship.primaryWeapon[3] != null) {
                            if (this.firePrimaryKey.pressed) {
                                statics.parent.Ship.firePrimary(true);
                            }
                            statics.parent.Ship.primaryWeapon[3].itemId.enable = !statics.parent.Ship.primaryWeapon[3].itemId.enable;
                            statics.parent.Camera.shipHud.highlightPrimaryIcon(3, statics.parent.Ship.primaryWeapon[3].itemId.enable);
                        }
                    }
                }
                statics.parent.update();
                if (!statics.parent.Ship.isdead && statics.parent.playerControl) {
                    statics.parent.St_Time = (long) (r0.St_Time + (statics.timingTick * 1000.0f));
                    if (this.firePrimaryKey.pressed && !statics.parent.Ship.isdead) {
                        statics.parent.Ship.firePrimary(false);
                    }
                    if (this.firePrimaryKey.released) {
                        this.firePrimaryKey.released = false;
                        statics.parent.Ship.firePrimary(true);
                    }
                    if (this.fireSecondaryKey.pressed) {
                        this.fireSecondaryKey.pressed = false;
                        getMouseWorldPos(statics.mouseWorldPos);
                        statics.parent.Ship.acquireTarget();
                        statics.parent.Ship.fireSecondary();
                    }
                }
            }
            if (this.advanceTextKey.pressed) {
                this.advanceTextKey.pressed = false;
                statics.parent.Camera.shipHud.advanceText();
            }
            if (this.pauseKey.pressed) {
                this.pauseKey.pressed = false;
                statics.parent.paused = !statics.parent.paused;
                statics.parent.Camera.shipHud.setPausedMessage(statics.parent.paused);
                statics.parent.Ship.engineLoaded = false;
                statics.parent.Ship.ResetFlarePos();
            }
            if (menuKey.pressed) {
                menuKey.pressed = false;
                new MenuMain(this.pMain.Wt, this, statics.parent.common.fntGreys, statics.parent.common.fntBlues, null);
                statics.b_eod = false;
                if (this.firePrimaryKey.pressed) {
                    this.firePrimaryKey.pressed = false;
                    this.firePrimaryKey.released = true;
                }
            }
            if (this.toggleFullscreenKey.pressed) {
                this.toggleFullscreenKey.pressed = false;
                Main.isFullScreen = this.pMain.Wt.getInitStatus(5);
                if (Main.isFullScreen) {
                    Main.isFullScreen = false;
                    statics.parent.Wt.restoreResolution();
                    screenResize(this.pMain.Wt.getWidth(), this.pMain.Wt.getHeight());
                } else {
                    this.pMain.Wt.restoreResolution();
                    int width = this.pMain.Wt.getWidth();
                    this.pMain.Wt.getHeight();
                    if (width <= 640) {
                        i = 640;
                        i2 = 480;
                    } else if (width <= 800) {
                        i = 800;
                        i2 = 600;
                    } else if (width <= 1024) {
                        i = 1024;
                        i2 = 768;
                    } else if (width > 1280) {
                        i = 1600;
                        i2 = 1200;
                    } else {
                        i = 1280;
                        i2 = 960;
                    }
                    Main.isFullScreen = this.pMain.Wt.setResolution(i, i2);
                    screenResize(this.pMain.Wt.getWidth(), this.pMain.Wt.getHeight());
                }
            }
            if (statics.parent.Camera.shipHud != null) {
                statics.parent.Camera.shipHud.update();
            }
        }
        statics.bKeypressed = false;
    }

    public void onMouseEvent(WTEvent wTEvent) {
        this.key = -1;
        switch (wTEvent.getType()) {
            case 2:
                this.mouseX = wTEvent.getX();
                this.mouseY = wTEvent.getY();
                this.mouseMoved = true;
                break;
            case 6:
                this.pMain.Wt.setMouseCursorState(0);
                this.key = 255;
                this.tEvtype = 1;
                break;
            case 7:
                this.key = 255;
                this.tEvtype = 0;
                break;
            case 9:
                this.pMain.Wt.focus();
                this.pMain.Wt.setMouseCursorState(0);
                this.key = 256;
                this.tEvtype = 1;
                break;
            case 10:
                this.key = 256;
                this.tEvtype = 0;
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                this.pMain.Wt.focus();
                this.pMain.Wt.setMouseCursorState(0);
                this.key = 257;
                this.tEvtype = 1;
                break;
            case cEquipPlacementStats.HULL /* 13 */:
                this.key = 257;
                this.tEvtype = 0;
                break;
        }
        if (this.key <= 0 || this.keys[this.key] == null) {
            return;
        }
        if (statics.bKeyChecks && this.tEvtype == 1) {
            statics.bKeypressed = true;
        } else if (this.tEvtype == 1) {
            this.keys[this.key].pressed = true;
            this.keys[this.key].released = false;
        } else {
            this.keys[this.key].pressed = false;
            this.keys[this.key].released = true;
        }
    }

    public String fromAscii(int i) {
        String string = null;
        if (i == 255) {
            string = "mouse1";
        }
        if (i == 256) {
            string = "mouse2";
        }
        if (i == 257) {
            string = "mouse3";
        }
        if (i == 37) {
            string = "left";
        }
        if (i == 38) {
            string = "up";
        }
        if (i == 39) {
            string = "right";
        }
        if (i == 40) {
            string = "down";
        }
        if (i == 13) {
            string = "enter";
        }
        if (i == 32) {
            string = "space";
        }
        if (i == 186) {
            string = "semicolon";
        }
        if (i == 187) {
            string = "equals";
        }
        if (i == 188) {
            string = "comma";
        }
        if (i == 189) {
            string = "dash";
        }
        if (i == 190) {
            string = "period";
        }
        if (i == 191) {
            string = "fslash";
        }
        if (i == 192) {
            string = "~";
        }
        if (i == 220) {
            string = "backslash";
        }
        if (i == 222) {
            string = "quote";
        }
        if (i == 96) {
            string = "kp_0";
        }
        if (i == 97) {
            string = "kp_1";
        }
        if (i == 98) {
            string = "kp_2";
        }
        if (i == 99) {
            string = "kp_3";
        }
        if (i == 100) {
            string = "kp_4";
        }
        if (i == 101) {
            string = "kp_5";
        }
        if (i == 102) {
            string = "kp_6";
        }
        if (i == 103) {
            string = "kp_7";
        }
        if (i == 104) {
            string = "kp_8";
        }
        if (i == 105) {
            string = "kp_9";
        }
        if (i == 106) {
            string = "kp_star";
        }
        if (i == 107) {
            string = "kp_plus";
        }
        if (i == 109) {
            string = "kp_minus";
        }
        if (i == 110) {
            string = "kp_del";
        }
        if (i == 111) {
            string = "kp_slash";
        }
        if (string == null) {
            string = new StringBuffer().append("").append((char) i).toString();
        }
        return string;
    }

    public String getIOKeyBindString(io_Key io_key) {
        String str = io_key == this.firePrimaryKey ? "fireprimary" : "";
        if (io_key == this.fireSecondaryKey) {
            str = "firesecondary";
        }
        if (io_key == this.strafeLeftKey) {
            str = "strafeleft";
        }
        if (io_key == this.strafeRightKey) {
            str = "straferight";
        }
        if (io_key == this.forwardKey) {
            str = "forward";
        }
        if (io_key == this.backwardKey) {
            str = "backward";
        }
        if (io_key == this.switchSecondaryKey) {
            str = "cycleweap";
        }
        if (io_key == this.switchSecondaryKey) {
            str = "switchweap";
        }
        if (io_key == this.toggleFullscreenKey) {
            str = "fullscreen";
        }
        if (io_key == this.enableWeap1) {
            str = "weaptoggle1";
        }
        if (io_key == this.enableWeap2) {
            str = "weaptoggle2";
        }
        if (io_key == this.enableWeap3) {
            str = "weaptoggle3";
        }
        if (io_key == this.enableWeap4) {
            str = "weaptoggle4";
        }
        if (io_key == this.pauseKey) {
            str = "pause";
        }
        if (io_key == this.camZoomInKey) {
            str = "camzoomin";
        }
        if (io_key == this.camZoomOutKey) {
            str = "camzoomout";
        }
        if (io_key == this.camRecenterKey) {
            str = "camrecenter";
        }
        if (io_key == this.listAllObjectsKey) {
            str = "listobjects";
        }
        if (io_key == this.lightKey) {
            str = "shiplight";
        }
        if (io_key == this.advanceTextKey) {
            str = "advancetext";
        }
        if (io_key == this.turnLeftKey) {
            str = "turnleft";
        }
        if (io_key == this.turnRightKey) {
            str = "turnright";
        }
        if (io_key == menuKey) {
            str = "menu";
        }
        return str;
    }

    public boolean loadBindings() {
        boolean z = false;
        String cookie = statics.parent.getGameVersion() == 1 ? (String) statics.parent.getData("DOCONTROLS") : statics.getCookie("DOCONTROLS");
        if (cookie != null) {
            StringTokenizer stringTokenizer = new StringTokenizer(cookie, ":", false);
            if (stringTokenizer.hasMoreTokens()) {
                z = true;
            }
            while (stringTokenizer.hasMoreTokens()) {
                StringTokenizer stringTokenizer2 = new StringTokenizer(stringTokenizer.nextToken(), "=", false);
                String strNextToken = null;
                String strNextToken2 = null;
                if (stringTokenizer2.hasMoreTokens()) {
                    strNextToken = stringTokenizer2.nextToken();
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    strNextToken2 = stringTokenizer2.nextToken();
                }
                if (strNextToken != null && strNextToken2 != null) {
                    try {
                        bindKey(Integer.parseInt(strNextToken), getIOKey(strNextToken2));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }
        return z;
    }

    public int countBindings(String str) {
        return countBindings(getIOKey(str));
    }

    public int countBindings(io_Key io_key) {
        int i = 0;
        for (int i2 = 0; i2 < this.keys.length; i2++) {
            if (this.keys[i2] == io_key) {
                i++;
            }
        }
        return i;
    }
}
