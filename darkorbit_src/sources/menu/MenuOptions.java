package menu;

import dark.Main;
import dark.TFONT;
import dark.cConfirmBox;
import dark.iConfirmBoxCallback;
import dark.statics;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/MenuOptions.class */
public class MenuOptions extends cMenu implements iConfirmBoxCallback {
    private String s_detail;
    private String s_gamma;
    private String s_sound;
    private String s_fullscreen;
    private String s_nofullscreen;
    private String s_autoswitch;
    private String s_disco;
    private String s_return;
    private String s_discomsg;
    private String s_discook;
    private String s_ok;
    private String s_on;
    private String s_off;
    public static final int NONE = 0;
    public static final int DETAIL = 1;
    public static final int GAMMA = 2;
    public static final int SOUND = 3;
    public static final int FULLSCREEN = 4;
    public static final int DIFF = 5;
    public static final int RETURN = 6;
    public static final int DISCO = 7;
    public static final int ASSISTANT = 8;
    public static final int AUTOSWITCHS = 9;

    @Override // menu.cMenu
    void setup() {
        try {
            this.s_detail = statics.messageScript.getScriptSetting("/menus/options/detail");
            this.s_gamma = statics.messageScript.getScriptSetting("/menus/options/gamma");
            this.s_sound = statics.messageScript.getScriptSetting("/menus/options/sound");
            this.s_fullscreen = statics.messageScript.getScriptSetting("/menus/options/fullscreen");
            this.s_nofullscreen = statics.messageScript.getScriptSetting("/menus/options/nofullscreen");
            this.s_autoswitch = statics.messageScript.getScriptSetting("/menus/options/autoswitch");
            this.s_disco = statics.messageScript.getScriptSetting("/menus/options/disco");
            this.s_return = statics.messageScript.getScriptSetting("/menus/options/return");
            this.s_discomsg = statics.messageScript.getScriptSetting("/menus/options/discomsg");
            this.s_discook = statics.messageScript.getScriptSetting("/menus/options/discook");
            this.s_ok = statics.messageScript.getScriptSetting("/general/ok");
            this.s_on = statics.messageScript.getScriptSetting("/general/on");
            this.s_off = statics.messageScript.getScriptSetting("/general/off");
        } catch (Exception e) {
            e.printStackTrace();
        }
        AddButton(new cButton(this.s_detail, 0, 20, 20, 225, 15, 1, true));
        int i = 20 + 15;
        AddButton(new cButton(this.s_gamma, 0, 20, i, 225, 15, 2, true));
        int i2 = i + 15;
        AddButton(new cButton(this.s_sound, 0, 20, i2, 225, 15, 3, true));
        int i3 = i2 + 15;
        AddButton(new cButton(this.s_fullscreen, 0, 20, i3, 225, 15, 4, true));
        int i4 = i3 + 15;
        AddButton(new cButton(this.s_autoswitch, 0, 20, i4, 225, 15, 9, true));
        int i5 = i4 + 15;
        if (statics.parent.currentLevel > 0) {
            AddButton(new cButton(this.s_disco, 0, 20, i5, 225, 15, 7, true));
        } else {
            AddButton(new cButton(this.s_disco, 0, 20, i5, 225, 15, 0, false));
        }
        AddButton(new cButton(this.s_return, 1, 20, i5 + 15, 225, 25, 6, true));
    }

    public MenuOptions(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        super(wt, wTEventCallback, tfontArr, tfontArr2, wTBitmap);
        initGraphics(160, 130, 260, 155);
    }

    @Override // dark.iConfirmBoxCallback
    public void ConfirmBoxAnswer(int i) {
    }

    @Override // menu.cMenu
    void updateButtonLabel(cButton cbutton) {
        switch (cbutton.action) {
            case 1:
                cbutton.label = new StringBuffer().append(this.s_detail).append(statics.darkScript.getScriptSetting(new StringBuffer().append("/perf/").append(statics.parent.iDetailLevel).append("/name").toString())).toString();
                break;
            case 2:
                cbutton.label = new StringBuffer().append(this.s_gamma).append(statics.parent.getGammaPercent()).toString();
                break;
            case 3:
                cbutton.label = new StringBuffer().append(this.s_sound).append(statics.parent.sounds.soundEnabled ? this.s_on : this.s_off).toString();
                break;
            case 4:
                Main.isFullScreen = this.Wt.getInitStatus(5);
                cbutton.label = new StringBuffer().append(this.s_fullscreen).append(Main.isFullScreen ? this.s_on : this.s_off).toString();
                break;
            case 7:
                cbutton.label = new StringBuffer().append(this.s_disco).append(statics.parent.Camera.iDISCO == 1 ? this.s_on : this.s_off).toString();
                break;
            case 9:
                cbutton.label = new StringBuffer().append(this.s_autoswitch).append(statics.bAutoSwitchSec ? this.s_on : this.s_off).toString();
                break;
        }
    }

    @Override // menu.cMenu
    public void doAction(cButton cbutton) {
        int i;
        int i2;
        switch (cbutton.action) {
            case 1:
                statics.parent.iDetailLevel++;
                if (statics.parent.iDetailLevel < statics.parent.iMinDetailLevel) {
                    statics.parent.iDetailLevel = statics.parent.iMaxDetailLevel;
                }
                if (statics.parent.iDetailLevel > statics.parent.iMaxDetailLevel) {
                    statics.parent.iDetailLevel = statics.parent.iMinDetailLevel;
                }
                break;
            case 2:
                int gamma = statics.parent.getGamma();
                statics.parent.setGamma(gamma + 10);
                if (statics.parent.getGamma() == gamma) {
                    statics.parent.setGamma(0);
                }
                break;
            case 3:
                statics.parent.sounds.setEnabled(!statics.parent.sounds.soundEnabled);
                break;
            case 4:
                Main.isFullScreen = this.Wt.getInitStatus(5);
                if (!Main.isFullScreen) {
                    this.Wt.restoreResolution();
                    int width = this.Wt.getWidth();
                    this.Wt.getHeight();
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
                    Main.isFullScreen = this.Wt.setResolution(i, i2);
                } else {
                    Main.isFullScreen = false;
                    this.Wt.restoreResolution();
                }
                break;
            case 5:
                int i3 = statics.parent.iDifficulty + 1;
                if (i3 > 3) {
                    i3 = 0;
                }
                statics.parent.setMultipliers(i3);
                break;
            case 6:
                statics.parent.setDetailLevel(statics.parent.iDetailLevel);
                statics.parent.savePreferences();
                delete();
                break;
            case 7:
                try {
                    if (statics.parent.Camera.iDISCO == 0) {
                        statics.parent.Camera.iDISCO = 1;
                        try {
                            new cConfirmBox(this.Wt, this.s_discomsg, new String[]{this.s_discook}, this, this, this.fontHL[0], this.mouseX - 50, this.mouseY - 50, 320, true);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        statics.parent.Camera.updateAudio();
                    } else if (statics.parent.Camera.iDISCO == 1) {
                        statics.parent.Camera.iDISCO = 2;
                        statics.parent.Camera.updateAudio();
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
                break;
            case 8:
                statics.parent.bShowBayTips = !statics.parent.bShowBayTips;
                break;
            case 9:
                statics.bAutoSwitchSec = !statics.bAutoSwitchSec;
                break;
        }
        DrawButton(cbutton, true);
    }
}
