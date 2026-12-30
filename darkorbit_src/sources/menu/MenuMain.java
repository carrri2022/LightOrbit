package menu;

import dark.Main;
import dark.TFONT;
import dark.cConfirmBox;
import dark.iConfirmBoxCallback;
import dark.statics;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/MenuMain.class */
public class MenuMain extends cMenu implements iConfirmBoxCallback {
    private int answerstate;
    private static final int AS_QUIT = 0;
    private static final int AS_NEW = 1;
    private static final int AS_NONE = 2;
    private String s_buynow;
    private String s_resume;
    private String s_new;
    private String s_save;
    private String s_load;
    private String s_options;
    private String s_controls;
    private String s_help;
    private String s_quit;
    private String s_diff;
    private String s_cancel;
    private String s_cantsave;
    public static final int NONE = 0;
    public static final int NEW = 1;
    public static final int EXITMENU = 2;
    public static final int SAVEMENU = 3;
    public static final int LOADMENU = 4;
    public static final int OPTIONSMENU = 5;
    public static final int CONTROLSMENU = 6;
    public static final int QUIT = 7;
    public static final int HELP = 9;
    public static final int CANNASAVELOAD = 10;
    public static final int BUYNOW = 11;

    @Override // menu.cMenu
    void setup() {
        int i;
        try {
            this.s_buynow = statics.messageScript.getScriptSetting("/menus/main/buynow");
            this.s_resume = statics.messageScript.getScriptSetting("/menus/main/resume");
            this.s_new = statics.messageScript.getScriptSetting("/menus/main/new");
            this.s_save = statics.messageScript.getScriptSetting("/menus/main/save");
            this.s_load = statics.messageScript.getScriptSetting("/menus/main/load");
            this.s_options = statics.messageScript.getScriptSetting("/menus/main/options");
            this.s_controls = statics.messageScript.getScriptSetting("/menus/main/controls");
            this.s_help = statics.messageScript.getScriptSetting("/menus/main/help");
            this.s_quit = statics.messageScript.getScriptSetting("/menus/main/quit");
            this.s_diff = statics.messageScript.getScriptSetting("/menus/main/diff");
            this.s_cancel = statics.messageScript.getScriptSetting("/menus/main/cancel");
            this.s_cantsave = statics.messageScript.getScriptSetting("/menus/main/cantsave");
        } catch (Exception e) {
            e.printStackTrace();
        }
        int i2 = 20;
        if (statics.parent.getGameVersion() != 1) {
            AddButton(new cButton(this.s_buynow, 1, 20, 20, 100, 25, 11, true));
            i2 = 20 + 25 + 10;
        }
        if (statics.parent.currentLevel > 0) {
            AddButton(new cButton(this.s_resume, 1, 20, i2, 100, 25, 2, true));
            i2 += 25;
        }
        AddButton(new cButton(this.s_new, 1, 20, i2, 100, 25, 1, true));
        int i3 = i2 + 25;
        if (statics.parent.getGameVersion() == 0 || statics.parent.getGameVersion() == 3) {
            AddButton(new cButton(this.s_save, 1, 20, i3, 100, 25, 10, false));
            int i4 = i3 + 25;
            AddButton(new cButton(this.s_load, 1, 20, i4, 100, 25, 10, false));
            i = i4 + 25;
        } else {
            AddButton(new cButton(this.s_save, 1, 20, i3, 100, 25, 3, true));
            int i5 = i3 + 25;
            AddButton(new cButton(this.s_load, 1, 20, i5, 100, 25, 4, true));
            i = i5 + 25;
        }
        AddButton(new cButton(this.s_options, 1, 20, i, 100, 25, 5, true));
        int i6 = i + 25;
        AddButton(new cButton(this.s_controls, 1, 20, i6, 100, 25, 6, true));
        int i7 = i6 + 25;
        AddButton(new cButton(this.s_help, 1, 20, i7, 100, 25, 9, true));
        AddButton(new cButton(this.s_quit, 1, 20, i7 + 25, 100, 25, 7, true));
    }

    public MenuMain(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        super(wt, wTEventCallback, tfontArr, tfontArr2, wTBitmap);
        this.answerstate = 0;
        int i = statics.parent.currentLevel > 0 ? 240 : 215;
        i = statics.parent.getGameVersion() != 1 ? i + 35 : i;
        initGraphics(10, 340 - i, 150, i);
    }

    @Override // dark.iConfirmBoxCallback
    public void ConfirmBoxAnswer(int i) {
        switch (this.answerstate) {
            case 0:
                if (i == 0 && this.bAssetsLoaded) {
                    this.Wt.setMouseCursorState(0);
                    statics.parent.Wt.restoreResolution();
                    delete();
                    try {
                        Main.host.eval("closeWindow();");
                    } catch (Exception e) {
                        e.printStackTrace();
                        return;
                    }
                    break;
                }
                break;
            case 1:
                if (i >= 0 && i <= 3) {
                    statics.parent.setMultipliers(i);
                    statics.parent.newGame();
                    this.Wt.setMouseCursorState(0);
                    cMenu.clearmenus = true;
                    break;
                }
                break;
        }
    }

    @Override // menu.cMenu
    void updateButtonLabel(cButton cbutton) {
    }

    @Override // menu.cMenu
    public void doAction(cButton cbutton) {
        switch (cbutton.action) {
            case 1:
                if (this.bAssetsLoaded) {
                    String str = this.s_diff;
                    String[] strArr = new String[5];
                    int i = 0;
                    do {
                        strArr[i] = new StringBuffer().append("").append(i).append("- ").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(i).append("/name").toString())).toString();
                        i++;
                    } while (i < 4);
                    strArr[4] = this.s_cancel;
                    this.answerstate = 1;
                    new cConfirmBox(this.Wt, str, strArr, this, this, this.fontHL[0], this.mouseX - 10, this.mouseY - 10, 250, true);
                }
                break;
            case 2:
                if (this.bAssetsLoaded) {
                    this.Wt.setMouseCursorState(0);
                    delete();
                }
                break;
            case 3:
                new MenuSave(this.Wt, this, this.fontN, this.fontHL, this.bmpCorners);
                break;
            case 4:
                new MenuLoad(this.Wt, this, this.fontN, this.fontHL, this.bmpCorners);
                break;
            case 5:
                new MenuOptions(this.Wt, this, this.fontN, this.fontHL, this.bmpCorners);
                break;
            case 6:
                new MenuControls(this.Wt, this, this.fontN, this.fontHL, this.bmpCorners);
                break;
            case 7:
                String[] strArr2 = new String[2];
                int iRandom = (int) (Math.random() * 10.0d);
                String string = statics.messageScript.getScriptSetting(new StringBuffer().append("/menus/quit/").append(iRandom).append("/q").toString()) != null ? new StringBuffer().append("/menus/quit/").append(iRandom).toString() : "/menus/quit/def";
                String scriptSetting = statics.messageScript.getScriptSetting(new StringBuffer().append(string).append("/q").toString());
                strArr2[0] = statics.messageScript.getScriptSetting(new StringBuffer().append(string).append("/a0").toString());
                strArr2[1] = statics.messageScript.getScriptSetting(new StringBuffer().append(string).append("/a1").toString());
                this.answerstate = 0;
                new cConfirmBox(this.Wt, scriptSetting, strArr2, this, this, this.fontHL[0], this.mouseX - 10, this.mouseY - 10, 250, true);
                break;
            case 9:
                statics.launchWebPage(statics.darkScript.getScriptSetting("/HTML/HelpMain"));
                break;
            case 10:
                String[] strArr3 = {statics.messageScript.getScriptSetting("/general/ok")};
                this.answerstate = 2;
                new cConfirmBox(this.Wt, this.s_cantsave, strArr3, this, this, this.fontHL[0], this.mouseX - 50, this.mouseY - 50, 120, true);
                break;
            case 11:
                statics.parent.Wt.restoreResolution();
                try {
                    Main.host.eval("openBuy();");
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
                break;
        }
    }
}
