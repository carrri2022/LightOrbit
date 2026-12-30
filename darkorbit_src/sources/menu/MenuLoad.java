package menu;

import dark.TFONT;
import dark.cConfirmBox;
import dark.iConfirmBoxCallback;
import dark.statics;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/MenuLoad.class */
public class MenuLoad extends cMenu implements iConfirmBoxCallback {
    private int iSaveSlot;
    private String s_empty;
    private String s_load;
    private String s_diff;
    private String s_return;
    public static final int NONE = 0;
    public static final int SLOT1 = 1;
    public static final int SLOT2 = 2;
    public static final int SLOT3 = 3;
    public static final int SLOT4 = 4;
    public static final int SLOT5 = 5;
    public static final int SLOT6 = 6;
    public static final int SLOTQUICK = 7;
    public static final int RETURN = 8;

    @Override // menu.cMenu
    void setup() {
        int i = 20;
        try {
            this.s_empty = statics.messageScript.getScriptSetting("/menus/load/empty");
            this.s_load = statics.messageScript.getScriptSetting("/menus/load/load");
            this.s_diff = statics.messageScript.getScriptSetting("/menus/load/diff");
            this.s_return = statics.messageScript.getScriptSetting("/menus/load/return");
        } catch (Exception e) {
            e.printStackTrace();
        }
        int i2 = 0;
        do {
            String gameName = statics.parent.getGameName(i2);
            if (gameName == null) {
                AddButton(new cButton(this.s_empty, 0, 20, i, 365, 15, 0, false));
            } else {
                AddButton(new cButton(gameName, 0, 20, i, 365, 15, i2 + 1, true));
            }
            i += 15;
            i2++;
        } while (i2 < 7);
        AddButton(new cButton(this.s_return, 1, 20, i, 365, 25, 8, true));
    }

    public MenuLoad(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        super(wt, wTEventCallback, tfontArr, tfontArr2, wTBitmap);
        this.iSaveSlot = -1;
        initGraphics(160, 130, 400, 170);
    }

    @Override // dark.iConfirmBoxCallback
    public void ConfirmBoxAnswer(int i) {
        if (i == 0) {
            try {
                this.Wt.outDebugString(new StringBuffer().append("load slot ").append(this.iSaveSlot).append(", answer: ").append(i).toString());
                statics.parent.ResurrectAllObjects();
                statics.parent.loadGame(this.iSaveSlot);
                cMenu.clearmenus = true;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        this.iSaveSlot = -1;
    }

    @Override // menu.cMenu
    void updateButtonLabel(cButton cbutton) {
    }

    @Override // menu.cMenu
    public void doAction(cButton cbutton) {
        this.iSaveSlot = -1;
        switch (cbutton.action) {
            case 0:
                break;
            case 8:
                delete();
                break;
            default:
                this.Wt.outDebugString(new StringBuffer().append("now confirm loading of slot ").append(cbutton.action).toString());
                this.iSaveSlot = cbutton.action - 1;
                new cConfirmBox(this.Wt, new StringBuffer().append(this.s_load).append(cbutton.label).append(this.s_diff).append(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(cbutton.label.charAt(0)).append("/name").toString())).toString(), null, this, this, this.fontHL[0], this.mouseX - 10, this.mouseY - 10, 320, true);
                break;
        }
    }
}
