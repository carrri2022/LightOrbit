package menu;

import dark.TFONT;
import dark.TWTIO;
import dark.cInputBox;
import dark.iInputBoxCallback;
import dark.statics;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/MenuControls.class */
public class MenuControls extends cMenu implements iInputBoxCallback {
    TWTIO io;
    private int iNumControls;
    private int iCurrentRebind;
    private String s_bindmsg;
    private String s_reset;
    private String s_return;
    public static final int NONE = 0;
    public static final int RESET = 1;
    public static final int RETURN = 2;

    @Override // menu.cMenu
    void setup() {
        try {
            this.s_bindmsg = statics.messageScript.getScriptSetting("/menus/controls/bindmsg");
            this.s_reset = statics.messageScript.getScriptSetting("/menus/controls/reset");
            this.s_return = statics.messageScript.getScriptSetting("/menus/controls/return");
        } catch (Exception e) {
            e.printStackTrace();
        }
        int i = 20;
        for (int i2 = 0; i2 < this.iNumControls; i2++) {
            AddButton(new cButton(this.io.configScript.getScriptSetting("/controlnames", i2), 0, 20, i, 240, 15, 0, false));
            AddButton(new cButton(this.io.getIOKey(this.io.configScript.getScriptSettingChildName("/controlnames", i2), 0), 0, 20 + 240, i, 95, 15, (i2 + 3) << 16, true));
            AddButton(new cButton(this.io.getIOKey(this.io.configScript.getScriptSettingChildName("/controlnames", i2), 1), 0, 20 + 240 + 95, i, 95, 15, ((i2 + 3) << 16) | 1, true));
            i += 15;
        }
        AddButton(new cButton(this.s_reset, 1, 20, i, 240, 25, 1, true));
        AddButton(new cButton(this.s_return, 1, 20, i + 25, 240, 25, 2, true));
    }

    public MenuControls(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        super(wt, wTEventCallback, tfontArr, tfontArr2, wTBitmap);
        this.iCurrentRebind = -1;
        this.io = TWTIO.io;
        this.iNumControls = this.io.configScript.getScriptChildCount("/controlnames");
        int i = (15 * (this.iNumControls + 2)) + 50;
        initGraphics(160, statics.parent.currentLevel > 0 ? 1 : 480 - i, 480, i);
    }

    @Override // dark.iInputBoxCallback
    public void Input(String str) {
        if (str == null) {
            return;
        }
        try {
            int i = -1;
            if (str.toLowerCase().equals("mouse1")) {
                i = 255;
            }
            if (str.toLowerCase().equals("mouse2")) {
                i = 256;
            }
            if (str.toLowerCase().equals("mouse3")) {
                i = 257;
            }
            if (i > 0) {
                int i2 = (this.iCurrentRebind >> 16) - 3;
                this.io.unBindKey(this.io.configScript.getScriptSettingChildName("/controlnames", i2), this.iCurrentRebind & 65535);
                this.io.bindKey(i, this.io.getIOKey(this.io.configScript.getScriptSettingChildName("/controlnames", i2)));
                this.io.saveBindings();
            }
            this.iCurrentRebind = -1;
            DrawAllButtons();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.iInputBoxCallback
    public void Input(char c) {
        try {
            if (c == '`' || c == '~' || c == 'h' || c == 'H' || c == 27) {
                this.Wt.outDebugString(new StringBuffer().append("invalid input char was ").append(c).append(", ascii: ").append((int) c).toString());
                return;
            }
            if (this.io.toAscii(this.io.fromAscii(c), true) < 0) {
                this.Wt.outDebugString(new StringBuffer().append("invalid input char was ").append(c).append(", ascii: ").append((int) c).toString());
                return;
            }
            int i = (this.iCurrentRebind >> 16) - 3;
            this.io.unBindKey(this.io.configScript.getScriptSettingChildName("/controlnames", i), this.iCurrentRebind & 65535);
            this.io.bindKey(c, this.io.getIOKey(this.io.configScript.getScriptSettingChildName("/controlnames", i)));
            this.io.saveBindings();
            this.iCurrentRebind = -1;
            DrawAllButtons();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // menu.cMenu
    void updateButtonLabel(cButton cbutton) {
        switch (cbutton.action) {
            case 0:
            case 1:
            case 2:
                break;
            default:
                int i = (cbutton.action >> 16) - 3;
                cbutton.label = this.io.getIOKey(this.io.configScript.getScriptSettingChildName("/controlnames", i), cbutton.action & 65535);
                break;
        }
    }

    @Override // menu.cMenu
    public void doAction(cButton cbutton) {
        switch (cbutton.action) {
            case 0:
                break;
            case 1:
                this.io.resetDefaultBindings();
                this.io.saveBindings();
                DrawAllButtons();
                DrawButton(cbutton, true);
                break;
            case 2:
                this.io = null;
                delete();
                break;
            default:
                this.iCurrentRebind = cbutton.action;
                int i = (cbutton.action >> 16) - 3;
                int i2 = cbutton.action & 65535;
                new cInputBox(this.Wt, this.s_bindmsg, this, this, this.fontHL[0], this.mouseX, this.mouseY, 100, 1, true, 1, true);
                break;
        }
    }
}
