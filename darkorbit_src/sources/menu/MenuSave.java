package menu;

import dark.I_Engine;
import dark.I_Hull;
import dark.I_Shield;
import dark.I_Weapon;
import dark.TFONT;
import dark.cInputBox;
import dark.iConfirmBoxCallback;
import dark.iInputBoxCallback;
import dark.statics;
import java.util.StringTokenizer;
import util.XYZ_Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTEventCallback;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/MenuSave.class */
public class MenuSave extends cMenu implements iInputBoxCallback, iConfirmBoxCallback {
    private int iSaveSlot;
    private boolean bCheatsEnabled;
    private String s_empty;
    private String s_return;
    private String s_description;
    public static final int NONE = 0;
    public static final int SLOT1 = 1;
    public static final int SLOT2 = 2;
    public static final int SLOT3 = 3;
    public static final int SLOT4 = 4;
    public static final int SLOT5 = 5;
    public static final int SLOT6 = 6;
    public static final int RETURN = 7;

    @Override // menu.cMenu
    void setup() {
        try {
            this.s_empty = statics.messageScript.getScriptSetting("/menus/load/empty");
            this.s_return = statics.messageScript.getScriptSetting("/menus/load/return");
            this.s_description = statics.messageScript.getScriptSetting("/menus/load/description");
        } catch (Exception e) {
            e.printStackTrace();
        }
        int i = 20;
        int i2 = 0;
        do {
            String gameName = statics.parent.getGameName(i2);
            if (gameName == null) {
                gameName = this.s_empty;
            }
            AddButton(new cButton(gameName, 0, 20, i, 365, 15, i2 + 1, true));
            i += 15;
            i2++;
        } while (i2 < 6);
        AddButton(new cButton(this.s_return, 1, 20, i, 365, 25, 7, true));
    }

    public MenuSave(WT wt, WTEventCallback wTEventCallback, TFONT[] tfontArr, TFONT[] tfontArr2, WTBitmap wTBitmap) {
        super(wt, wTEventCallback, tfontArr, tfontArr2, wTBitmap);
        this.iSaveSlot = -1;
        this.bCheatsEnabled = false;
        initGraphics(160, 130, 400, 155);
        this.bCheatsEnabled = false;
    }

    @Override // dark.iInputBoxCallback
    public void Input(String str) {
        int i;
        int i2;
        int i3;
        int i4;
        int i5;
        int i6;
        this.Wt.outDebugString(new StringBuffer().append("got back string: ").append(str).toString());
        if (str != null && str.length() >= 1) {
            boolean z = false;
            if (this.iSaveSlot == 5) {
                if (str.equalsIgnoreCase("brucemode on")) {
                    this.bCheatsEnabled = true;
                    z = true;
                }
                if (!z && this.bCheatsEnabled) {
                    if (str.startsWith("money ")) {
                        z = true;
                        try {
                            try {
                                i6 = Integer.parseInt(str.substring(6));
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        } catch (Exception unused) {
                            i6 = -1;
                        }
                        if (i6 > 0) {
                            statics.parent.Ship.stashLevel += i6;
                            if (statics.parent.Ship.stashLevel > statics.parent.Ship.stashCapacity) {
                                statics.parent.Ship.stashLevel = statics.parent.Ship.stashCapacity;
                            }
                        }
                    }
                    if (str.startsWith("level ")) {
                        z = true;
                        try {
                            try {
                                i5 = Integer.parseInt(str.substring(6, 7));
                            } catch (Exception unused2) {
                                i5 = -1;
                            }
                            if (i5 > 0) {
                                statics.parent.loadGame(i5 + 20);
                                cMenu.clearmenus = true;
                            }
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                    }
                    if (str.startsWith("giveflag ")) {
                        try {
                            z = true;
                            StringTokenizer stringTokenizer = new StringTokenizer(str, " ", false);
                            if (stringTokenizer.countTokens() == 2) {
                                stringTokenizer.nextToken();
                                statics.parent.Ship.inventoryFlags = Integer.parseInt(stringTokenizer.nextToken()) | statics.parent.Ship.inventoryFlags;
                            }
                        } catch (Exception e3) {
                            e3.printStackTrace();
                        }
                    }
                    if (str.startsWith("goto ")) {
                        try {
                            z = true;
                            StringTokenizer stringTokenizer2 = new StringTokenizer(str, " ", false);
                            if (stringTokenizer2.countTokens() == 3) {
                                stringTokenizer2.nextToken();
                                statics.parent.telePos = new XYZ_Vector(Float.valueOf(stringTokenizer2.nextToken()).floatValue(), statics.parent.Ship.position.y, Float.valueOf(stringTokenizer2.nextToken()).floatValue());
                            }
                        } catch (Exception e4) {
                            e4.printStackTrace();
                        }
                    }
                    if (str.equals("Say Hi")) {
                        statics.parent.fNMEDamageMultiplier = 0.0f;
                        z = true;
                    }
                    if (str.startsWith("fov ")) {
                        z = true;
                        try {
                            StringTokenizer stringTokenizer3 = new StringTokenizer(str, " ", false);
                            if (stringTokenizer3.countTokens() == 2) {
                                stringTokenizer3.nextToken();
                                statics.parent.Camera.SetFOV(Float.valueOf(stringTokenizer3.nextToken()).floatValue());
                            }
                        } catch (Exception e5) {
                            e5.printStackTrace();
                        }
                    }
                    if (str.equals("Say Bye")) {
                        statics.parent.fNMEDamageMultiplier = 0.1f;
                        statics.parent.fNMEHitpointMultiplier = 10.0f;
                        z = true;
                    }
                    if (str.startsWith("loadmap ")) {
                        z = true;
                        try {
                            i4 = Integer.parseInt(str.substring(8, 9));
                        } catch (Exception unused3) {
                            i4 = -1;
                        }
                        if (i4 >= 0) {
                            if (i4 == statics.parent.currentLevel) {
                                statics.parent.ResurrectAllObjects();
                            }
                            statics.parent.LoadLevel(i4);
                            cMenu.clearmenus = true;
                        }
                    }
                    if (str.equals("MorePowah")) {
                        statics.parent.Ship.ImACheatingBastard();
                        z = true;
                    }
                    if (str.startsWith("gimme ")) {
                        z = true;
                        try {
                            i = Integer.parseInt(str.substring(6, 9));
                        } catch (Exception unused4) {
                            i = 0;
                        }
                        if (i > 0) {
                            switch (i / 100) {
                                case 1:
                                    try {
                                        i3 = Integer.parseInt(str.substring(10, 11));
                                    } catch (Exception unused5) {
                                        i3 = 0;
                                    }
                                    if (i3 > 3) {
                                        int i7 = 0;
                                        do {
                                            if (statics.parent.Ship.hull.h_numPriWeaps > i7) {
                                                if (statics.parent.Ship.primaryWeapon[i7] == null) {
                                                    statics.parent.Ship.primaryWeapon[i7] = (I_Weapon) statics.newItem(i, true);
                                                } else if (statics.parent.Ship.primaryWeapon[i7].itemId.id != i) {
                                                    statics.parent.Ship.primaryWeapon[i7].delete();
                                                    statics.parent.Ship.primaryWeapon[i7] = (I_Weapon) statics.newItem(i, true);
                                                }
                                            }
                                            i7++;
                                        } while (i7 < 4);
                                    } else if (statics.parent.Ship.primaryWeapon[i3] == null) {
                                        statics.parent.Ship.primaryWeapon[i3] = (I_Weapon) statics.newItem(i, true);
                                    } else if (statics.parent.Ship.primaryWeapon[i3].itemId.id != i) {
                                        statics.parent.Ship.primaryWeapon[i3].delete();
                                        statics.parent.Ship.primaryWeapon[i3] = (I_Weapon) statics.newItem(i, true);
                                    }
                                    break;
                                case 2:
                                    try {
                                        i2 = Integer.parseInt(str.substring(10, 11));
                                    } catch (Exception unused6) {
                                        i2 = 0;
                                    }
                                    if (i2 <= 2) {
                                        if (statics.parent.Ship.secondaryWeapons[i2] != null) {
                                            statics.parent.Ship.secondaryWeapons[i2].delete();
                                        }
                                        statics.parent.Ship.secondaryWeapons[i2] = (I_Weapon) statics.newItem(i, true);
                                        statics.parent.Ship.secondaryWeapons[i2].itemId.ammo = 20;
                                    } else {
                                        int i8 = 0;
                                        do {
                                            if (statics.parent.Ship.secondaryWeapons[i8] != null) {
                                                statics.parent.Ship.secondaryWeapons[i8].delete();
                                            }
                                            statics.parent.Ship.secondaryWeapons[i8] = (I_Weapon) statics.newItem(i, true);
                                            statics.parent.Ship.secondaryWeapons[i8].itemId.ammo = 20;
                                            i8++;
                                        } while (i8 < 3);
                                    }
                                    break;
                                case 4:
                                    if (statics.parent.Ship.shield != null) {
                                        statics.parent.Ship.shield.delete();
                                    }
                                    statics.parent.Ship.shield = (I_Shield) statics.newItem(i, true);
                                    break;
                                case 5:
                                    if (statics.parent.Ship.engine != null) {
                                        statics.parent.Ship.engine.delete();
                                    }
                                    statics.parent.Ship.engine = (I_Engine) statics.newItem(i, true);
                                    break;
                                case 6:
                                    if (statics.parent.Ship.hull != null) {
                                        for (int i9 = 0; i9 < statics.parent.Ship.hull.h_numPriWeaps; i9++) {
                                            if (statics.parent.Ship.primaryWeapon[i9] != null) {
                                                statics.parent.Ship.primaryWeapon[i9].delete();
                                                statics.parent.Ship.primaryWeapon[i9] = null;
                                            }
                                        }
                                        statics.parent.Ship.hull.delete();
                                    }
                                    statics.parent.Ship.hull = (I_Hull) statics.newItem(i, true);
                                    statics.parent.Ship.initResources(1.0f, 1.0f, 1.0f);
                                    break;
                            }
                            statics.parent.Ship.setVisibleEquipment();
                        }
                    }
                }
            }
            if (statics.parent.currentLevel >= 0 && !z) {
                statics.parent.saveGame(this.iSaveSlot, new StringBuffer().append(statics.parent.iDifficulty).append("-").append(str).append(" |").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(statics.parent.currentLevel).append("name").toString())).toString());
                DrawAllButtons();
            }
            this.iSaveSlot = -1;
        }
    }

    @Override // dark.iInputBoxCallback
    public void Input(char c) {
        this.Wt.outDebugString(new StringBuffer().append("got back char: ").append(c).toString());
    }

    @Override // dark.iConfirmBoxCallback
    public void ConfirmBoxAnswer(int i) {
    }

    @Override // menu.cMenu
    void updateButtonLabel(cButton cbutton) {
        switch (cbutton.action) {
            case 0:
            case 7:
                break;
            default:
                cbutton.label = statics.parent.getGameName(cbutton.action - 1);
                if (cbutton.label == null) {
                    cbutton.label = this.s_empty;
                }
                break;
        }
    }

    @Override // menu.cMenu
    public void doAction(cButton cbutton) {
        this.iSaveSlot = -1;
        switch (cbutton.action) {
            case 0:
                break;
            case 7:
                delete();
                break;
            default:
                this.Wt.outDebugString(new StringBuffer().append("now prompt for game name, slot ").append(cbutton.action).toString());
                this.iSaveSlot = cbutton.action - 1;
                String gameName = statics.parent.getGameName(this.iSaveSlot);
                if (gameName != null) {
                    gameName = gameName.substring(2, gameName.indexOf("|") - 1);
                }
                new cInputBox(this.Wt, this.s_description, this, this, this.fontHL[0], this.xPos + 50, this.mouseY + 50, 350, 0, false, 15, false, gameName);
                break;
        }
    }
}
