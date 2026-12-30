package dark;

import java.util.Vector;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTDrop;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTOnLoadEvent;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/hud.class */
public class hud implements WTOnLoadEvent {
    static final String VERSION_HEADER = "Dark Orbit 1.8.27.1";
    protected static String sMessageBeepSound;
    private String sText;
    private Vector vRemainingMessages;
    private TMOBILEDROP mdpText;
    private WTBitmap bmpBorder;
    private TFONT tfMessageText;
    private int iPaneTop;
    private int iPaneLeft;
    private int iBorderWidth;
    private int iTextAreaTop;
    private int iTextAreaLeft;
    private int iTextAreaWidth;
    private int iTextAreaHeight;
    private int iBorderHeight;
    private boolean bPaneDown;
    private boolean bDeletePaneWhenStopped;
    private float oldSPercent;
    private float oldEPercent;
    private float oldHPercent;
    private int oldResShip;
    private int oldResStored;
    private int pulseColor;
    public boolean pulseDirection;
    private WTBitmap hull_bmp;
    private WTBitmap shield_bmp;
    private WTBitmap energy_bmp;
    private WTBitmap hull_full_bmp;
    private WTBitmap hull_empty_bmp;
    private WTBitmap shield_full_bmp;
    private WTBitmap shield_empty_bmp;
    private WTBitmap energy_full_bmp;
    private WTBitmap energy_empty_bmp;
    private WTBitmap ship_res_bmp;
    private WTBitmap blue_grad_bmp;
    private WTBitmap fog_bmp;
    private WTBitmap map_bmp;
    private WTBitmap map_frame_bmp;
    private WTBitmap player_bmp;
    private WTBitmap highlight_bmp;
    private WTDrop hud_drop;
    private WTDrop hull_drop;
    private WTDrop shield_drop;
    private WTDrop energy_drop;
    private WTDrop ship_res_drop;
    private WTDrop fog_drop;
    private WTDrop map_frame_drop;
    private WTDrop player_drop;
    private WTBitmap[] missile_text_bmp;
    private WTBitmap[] missile_icon_bmp;
    private WTBitmap[] weapon_icon_bmp;
    private WTBitmap on_ship_res_text_bmp;
    private WTBitmap in_store_res_text_bmp;
    private WTDrop[] highlight_drops;
    private WTDrop[] missile_text_drop;
    private WTDrop[] missile_icon_drop;
    private WTDrop[] weapon_icon_drop;
    private WTDrop on_ship_res_text_drop;
    private WTDrop in_store_res_text_drop;
    private int hullID;
    private int shieldID;
    private int engineID;
    private int[] sWeaponCount;
    private int[] iCurrentPriIcons;
    private int[] iCurrentSecIcons;
    private TFONT hudText;
    private rect[] hotRects;
    private WTDrop[] hudTinyDrops;
    private WTDrop hudsqbgdrp1;
    private WTDrop hudsqbgdrp2;
    private WTDrop hudsqbgdrp3;
    private WTBitmap hudsqbgbmp;
    private WTDrop drpPaused;
    private WTDrop drpMssg;
    private WTBitmap bmpPaused;
    private WTBitmap bmpMssg;
    private byte[] bt_minimap;
    private static final int MAPW = 149;
    private static final int MAPH = 106;
    public int mapForLevel;
    private boolean b_waiting_on_text_border;
    private String s_destroyed1;
    private String s_destroyed2;
    private String s_paused1;
    private String s_paused2;
    private String s_advtext1;
    private String s_advtext2;
    private String s_advtext3;
    private boolean b_bmpBorder_loaded = false;
    private int f_widthOLDh = -1;
    private int f_widthOLDs = -1;
    private int f_widthOLDe = -1;

    public void onLoadComplete(WTObject wTObject) {
        statics.parent.Wt.outDebugString("bmpBorder onLoadComplete()");
        this.b_bmpBorder_loaded = true;
    }

    public void setPrimaryWeaponIcons(Item[] itemArr) {
        if (itemArr == null) {
            return;
        }
        int i = 3;
        do {
            if (itemArr[i] == null || itemArr[i].itemId.id != this.iCurrentPriIcons[i]) {
                if (this.weapon_icon_bmp[i] != null) {
                    while (!this.weapon_icon_bmp[i].isLoaded()) {
                        statics.parent.Wt.sleep(20);
                    }
                    statics.parent.Camera.cam.removeDrop(this.weapon_icon_drop[i]);
                    this.weapon_icon_drop[i].detach();
                    this.weapon_icon_bmp[i].destroy();
                    this.weapon_icon_bmp[i] = null;
                    this.weapon_icon_drop[i] = null;
                }
                if (this.highlight_drops[i] != null) {
                    this.highlight_drops[i].setVisible(false);
                    this.highlight_drops[i].setPosition(-25, -25);
                }
                if (itemArr[i] != null) {
                    try {
                        this.weapon_icon_bmp[i] = statics.parent.Wt.createBitmap(itemArr[i].stats.s_icon, statics.READ_TYPE);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    if (itemArr[i].itemId.enable) {
                        this.highlight_drops[i].setPosition((int) this.hotRects[3 + i].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[3 + i].y1));
                    } else {
                        this.highlight_drops[i].setPosition(-25, -25);
                    }
                    this.highlight_drops[i].setVisible(itemArr[i].itemId.enable);
                    this.iCurrentPriIcons[i] = itemArr[i].itemId.id;
                } else {
                    this.iCurrentPriIcons[i] = 0;
                    if (i < statics.parent.Ship.hull.h_numPriWeaps) {
                        this.weapon_icon_bmp[i] = statics.parent.Wt.createBlankBitmap((int) this.hotRects[3 + i].x2, (int) this.hotRects[3 + i].y2);
                        this.weapon_icon_bmp[i].setColor(255, 255, 10);
                        this.weapon_icon_bmp[i].setDrawColor(0, 0, 0);
                        this.weapon_icon_bmp[i].drawFillRect(1, 1, ((int) this.hotRects[3 + i].x2) - 2, ((int) this.hotRects[3 + i].y2) - 2);
                    }
                }
                if (this.weapon_icon_bmp[i] != null) {
                    this.weapon_icon_bmp[i].setColorKey(0, 0, 0);
                    this.weapon_icon_drop[i] = statics.parent.Camera.cam.addDrop(this.weapon_icon_bmp[i], true);
                    this.weapon_icon_drop[i].setPosition((int) this.hotRects[3 + i].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[3 + i].y1));
                }
            } else {
                this.weapon_icon_drop[i].setPosition((int) this.hotRects[3 + i].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[3 + i].y1));
                this.highlight_drops[i].setVisible(itemArr[i].itemId.enable);
                if (itemArr[i].itemId.enable) {
                    this.highlight_drops[i].setPosition((int) this.hotRects[3 + i].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[3 + i].y1));
                } else {
                    this.highlight_drops[i].setPosition(-25, -25);
                }
            }
            i--;
        } while (i >= 0);
    }

    public rect getHotRect(int i) {
        if (this.hotRects != null) {
            return new rect(this.hotRects[i].x1, (statics.parent.Wt.getHeight() - 128) + this.hotRects[i].y1, this.hotRects[i].x1 + this.hotRects[i].x2, (statics.parent.Wt.getHeight() - 128) + this.hotRects[i].y1 + this.hotRects[i].y2);
        }
        return null;
    }

    public void exposeMapArea(float f, float f2) {
        try {
            int i = (int) ((f / (statics.MAPWIDTH * statics.TILESIZE)) * 149.0f);
            int i2 = (int) ((1.0f - (f2 / (statics.MAPWIDTH * statics.TILESIZE))) * 106.0f);
            this.player_drop.setPosition(i - 1, i2 - 1);
            if (statics.parent.currentLevel == 2 || statics.parent.currentLevel <= 0) {
                return;
            }
            if (this.map_bmp.isLoaded()) {
                this.fog_bmp.copyRect(this.map_bmp, 0, i - 3, i2 - 3, 8, 8, i - 3, i2 - 3, 8, 8);
            }
            int i3 = -2;
            do {
                int i4 = -2;
                do {
                    int i5 = ((i2 + i3) * MAPW) + i + i4;
                    int i6 = i5 / 7;
                    int i7 = i5 % 7;
                    if (i6 < this.bt_minimap.length && i6 >= 0) {
                        this.bt_minimap[i6] = (byte) (this.bt_minimap[i6] | ((byte) Math.pow(2.0d, i7)));
                    }
                    i4++;
                } while (i4 < 3);
                i3++;
            } while (i3 < 3);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void resetMap() {
        this.fog_bmp.setColor(0, 0, 0);
        for (int i = 0; i < this.bt_minimap.length; i++) {
            this.bt_minimap[i] = 0;
        }
    }

    public void changeMap(String str, int i) {
        try {
            if (this.map_bmp != null) {
                this.map_bmp.destroy();
            }
            if (str == null) {
                this.map_bmp = statics.parent.Wt.createBlankBitmap(MAPW, MAPH);
                this.map_bmp.setColor(0, 150, 150);
            } else {
                this.map_bmp = statics.parent.Wt.createBitmap(str, statics.READ_TYPE);
            }
            if (i == 2) {
                this.fog_bmp.copyRect(this.map_bmp);
            } else {
                this.mapForLevel = i;
                resetMap();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void update() {
        if (this.b_waiting_on_text_border && this.bmpBorder.isLoaded()) {
            statics.parent.Wt.outDebugString("bmpBorder loaded. Displaying text.");
            this.b_waiting_on_text_border = false;
            advanceText();
        }
        if (!this.mdpText.update() && this.bDeletePaneWhenStopped) {
            this.mdpText.deleteFromGameCam();
            this.bPaneDown = false;
        }
        if (this.pulseDirection) {
            this.pulseColor += 5;
            if (this.pulseColor >= 255) {
                this.pulseDirection = false;
            }
        } else {
            this.pulseColor -= 5;
            if (this.pulseColor <= 100) {
                this.pulseDirection = true;
            }
        }
        this.player_bmp.setColor(this.pulseColor, 0, 0);
        this.player_bmp.drawFillRect(1, 1, 2, 2);
    }

    public void highlightPrimaryIcon(int i, boolean z) {
        if (this.highlight_drops[i] != null) {
            this.highlight_drops[i].setVisible(z);
        }
    }

    public void setRespawnMessage(boolean z) {
        try {
            if (this.drpMssg != null) {
                statics.parent.Camera.cam.removeDrop(this.drpMssg);
                this.drpMssg.detach();
                this.drpMssg = null;
            }
            if (this.bmpMssg != null) {
                this.bmpMssg.destroy();
                this.bmpMssg = null;
            }
            if (this.bmpMssg == null) {
                String string = new StringBuffer().append(this.s_destroyed1).append(TWTIO.io.getIOKey("fireprimary", 0)).append(this.s_destroyed2).toString();
                this.bmpMssg = this.tfMessageText.RenderText(string, null, this.tfMessageText.getStringPixelWidth(string) + 2, 20);
            }
            if (this.drpMssg == null) {
                this.drpMssg = statics.parent.Camera.cam.addDrop(this.bmpMssg, true);
            }
            if (!z) {
                this.drpMssg.setVisible(false);
                this.drpMssg.setPosition(-640, -20);
            } else {
                this.drpMssg.setPosition((statics.parent.Wt.getWidth() / 2) - (this.bmpMssg.getWidth() / 2), (statics.parent.Wt.getHeight() / 2) + 10);
                this.drpMssg.setVisible(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateRemainingCounter(int i) {
        try {
            statics.parent.Wt.outDebugString(new StringBuffer().append(i).append(" messages waiting").toString());
            if (this.mdpText == null || this.mdpText.theBitmap == null) {
                return;
            }
            WTBitmap wTBitmapRenderText = i > 0 ? this.hudText.RenderText(new StringBuffer().append(this.s_advtext1).append(TWTIO.io.getIOKey("advancetext", 0)).append(this.s_advtext3).append(i).toString(), null, this.iTextAreaWidth, 11) : this.hudText.RenderText(new StringBuffer().append(this.s_advtext1).append(TWTIO.io.getIOKey("advancetext", 0)).append(this.s_advtext2).toString(), null, this.iTextAreaWidth, 11);
            this.mdpText.theBitmap.setDrawColor(0, 0, 0);
            this.mdpText.theBitmap.drawFillRect(this.iTextAreaLeft, this.iTextAreaTop + this.iTextAreaHeight, this.iTextAreaWidth, 11);
            this.mdpText.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, this.iTextAreaWidth, 11, this.iTextAreaLeft, this.iTextAreaTop + this.iTextAreaHeight, this.iTextAreaWidth, 11);
            wTBitmapRenderText.destroy();
            statics.parent.sounds.playSound(sMessageBeepSound);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setHp(float f) {
        setHp(f, false);
    }

    public void setHp(float f, boolean z) {
        float fClamp = MathMethods.Clamp(f, 0.1f, 100.0f);
        if (fClamp != this.oldHPercent || z) {
            this.oldHPercent = fClamp;
            int i = (int) ((54.0f * fClamp) / 100.0f);
            if (i != this.f_widthOLDh || z) {
                this.f_widthOLDh = i;
                this.hull_bmp.copyRect(this.hull_empty_bmp, 0);
                if (i > 0) {
                    this.hull_bmp.copyRect(this.hull_full_bmp, 0, 5, 0, i, 70, 5, 0, i, 70);
                }
            }
        }
    }

    public void out(String str) {
        statics.parent.Wt.outDebugString(new StringBuffer().append("out: ").append(str).toString());
        if (str != null && str.length() >= 1) {
            int iMax = 0;
            while (true) {
                if (str.indexOf(" ") != 0) {
                    try {
                        iMax = Math.max(0, this.tfMessageText.getFittedChars(str, this.iTextAreaWidth, this.iTextAreaHeight));
                    } catch (Exception unused) {
                    }
                    if (iMax >= str.length()) {
                        break;
                    }
                    this.vRemainingMessages.addElement(str.substring(0, iMax));
                    str = str.substring(iMax);
                } else {
                    str = str.substring(1);
                }
            }
            this.vRemainingMessages.addElement(str);
            if (this.bPaneDown) {
                updateRemainingCounter(this.vRemainingMessages.size());
            } else {
                advanceText();
            }
        }
    }

    public void setShield(float f, boolean z) {
        float fClamp = MathMethods.Clamp(f, 0.1f, 100.0f);
        if (fClamp != this.oldSPercent || z) {
            this.oldSPercent = fClamp;
            int i = 0;
            switch (this.shieldID) {
                case 1:
                    i = (int) ((18.0f * fClamp) / 100.0f);
                    break;
                case 2:
                    i = (int) ((34.0f * fClamp) / 100.0f);
                    break;
                case 3:
                    i = (int) ((50.0f * fClamp) / 100.0f);
                    break;
                case 4:
                    i = (int) ((66.0f * fClamp) / 100.0f);
                    break;
            }
            if (i != this.f_widthOLDs || z) {
                this.f_widthOLDs = i;
                this.shield_bmp.copyRect(this.shield_empty_bmp, 0);
                if (i > 0) {
                    this.shield_bmp.copyRect(this.shield_full_bmp, 0, 0, 0, i, 74, 0, 0, i, 74);
                }
            }
        }
    }

    public void setShield(float f) {
        setShield(f, false);
    }

    public void setResShip(int i, int i2) {
        setResShip(i, i2, false);
    }

    private void outMsg(String str) {
        try {
            statics.parent.Wt.outDebugString(new StringBuffer().append("displaying: ").append(str).toString());
            this.sText = str;
            if (this.sText != null) {
                this.mdpText.deleteFromGameCam();
                WTBitmap wTBitmapRenderText = this.tfMessageText.RenderText(this.sText, null, this.iTextAreaWidth, this.iTextAreaHeight);
                this.mdpText.theBitmap = statics.parent.Wt.createBlankBitmap(this.iBorderWidth, this.iBorderHeight);
                this.mdpText.theBitmap.setColorKey(255, 0, 255);
                this.mdpText.theBitmap.setColor(255, 0, 255);
                this.mdpText.theBitmap.copyRect(this.bmpBorder, 0, 0, 0, this.iBorderWidth, this.iBorderHeight, 0, 0, this.iBorderWidth, this.iBorderHeight);
                this.mdpText.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, this.iTextAreaWidth, this.iTextAreaHeight, this.iTextAreaLeft, this.iTextAreaTop, this.iTextAreaWidth, this.iTextAreaHeight);
                wTBitmapRenderText.destroy();
                updateRemainingCounter(this.vRemainingMessages.size() - 1);
                this.mdpText.theDrop = statics.parent.Camera.cam.addDrop(this.mdpText.theBitmap, true);
                this.mdpText.theDrop.setVisible(true);
                this.mdpText.calcSizes();
                if (this.bPaneDown) {
                    this.mdpText.setPosition(this.iPaneLeft, this.iPaneTop);
                } else {
                    this.mdpText.setPosition(this.iPaneLeft, -200.0f);
                    this.mdpText.slideTo(this.iPaneLeft, this.iPaneTop, 0.25f);
                }
                this.bPaneDown = true;
                this.bDeletePaneWhenStopped = false;
            } else {
                this.mdpText.slideTo(this.iPaneLeft, 0 - this.mdpText.height, 0.25f);
                this.bDeletePaneWhenStopped = true;
                this.bPaneDown = false;
            }
            if (this.mdpText == null || this.mdpText.theDrop == null) {
                return;
            }
            this.mdpText.theDrop.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setResShip(int i, int i2, boolean z) {
        if (this.oldResShip != i || z) {
            if (i > i2) {
                i = i2;
            }
            this.oldResShip = i;
            this.hudText.RenderText(String.valueOf(i), this.on_ship_res_text_bmp, 70, 15);
            int i3 = (int) ((i / i2) * 58.0f);
            this.ship_res_bmp.setColor(0, 0, 0);
            this.ship_res_bmp.copyRect(this.blue_grad_bmp, 0, 0, 58 - i3, 14, i3, 0, 58 - i3, 14, i3);
        }
    }

    public void setResStored(int i, int i2) {
        setResStored(i, i2, false);
    }

    public void setResStored(int i, int i2, boolean z) {
        if (this.oldResStored != i || z) {
            if (i > i2) {
                i = i2;
            }
            this.oldResStored = i;
            this.hudText.RenderText(String.valueOf(i), this.in_store_res_text_bmp, 100, 15);
        }
    }

    public hud(camControl camcontrol) {
        try {
            this.s_destroyed1 = statics.messageScript.getScriptSetting("/hud/destroyed1");
            this.s_destroyed2 = statics.messageScript.getScriptSetting("/hud/destroyed2");
            this.s_paused1 = statics.messageScript.getScriptSetting("/hud/paused1");
            this.s_paused2 = statics.messageScript.getScriptSetting("/hud/paused2");
            this.s_advtext1 = statics.messageScript.getScriptSetting("/hud/advtext1");
            this.s_advtext2 = statics.messageScript.getScriptSetting("/hud/advtext2");
            this.s_advtext3 = statics.messageScript.getScriptSetting("/hud/advtext3");
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            this.bt_minimap = new byte[2257];
            sMessageBeepSound = statics.darkScript.getScriptSetting("/Sounds/Player/messageBeep");
            this.vRemainingMessages = new Vector(6, 3);
            this.iCurrentPriIcons = new int[4];
            this.iCurrentSecIcons = new int[3];
            this.engineID = 0;
            this.shieldID = 0;
            this.hullID = 0;
            float f = 0;
            this.oldSPercent = f;
            this.oldHPercent = f;
            this.oldEPercent = f;
            this.sWeaponCount = new int[3];
            int[] iArr = this.sWeaponCount;
            int[] iArr2 = this.sWeaponCount;
            int[] iArr3 = this.sWeaponCount;
            this.oldResStored = -1;
            this.oldResShip = -1;
            iArr3[2] = -1;
            iArr2[1] = -1;
            iArr[0] = -1;
            this.tfMessageText = statics.parent.common.fntMedium;
            this.hudTinyDrops = new WTDrop[29];
            int height = statics.parent.Wt.getHeight() - 128;
            int i = 0;
            do {
                WTBitmap wTBitmapCreateBitmap = statics.parent.Wt.createBitmap(new StringBuffer().append("art/hud/hud_a_").append(i).append(".wpg").toString(), statics.READ_TYPE);
                wTBitmapCreateBitmap.setColorKey(255, 0, 255);
                WTDrop wTDropAddDrop = camcontrol.cam.addDrop(wTBitmapCreateBitmap, true);
                this.hudTinyDrops[i] = wTDropAddDrop;
                switch (i) {
                    case 0:
                        wTDropAddDrop.setPosition(0, height);
                        break;
                    case 1:
                        wTDropAddDrop.setPosition(32, height);
                        break;
                    case 2:
                        wTDropAddDrop.setPosition(32, 79 + height);
                        break;
                    case 3:
                        wTDropAddDrop.setPosition(96, 21 + height);
                        break;
                    case 4:
                        wTDropAddDrop.setPosition(32, 117 + height);
                        break;
                    case 5:
                        wTDropAddDrop.setPosition(156, 21 + height);
                        break;
                    case 6:
                        wTDropAddDrop.setPosition(155, 79 + height);
                        break;
                    case 7:
                        wTDropAddDrop.setPosition(233, height);
                        break;
                    case 8:
                        wTDropAddDrop.setPosition(177, 79 + height);
                        break;
                    case 9:
                        wTDropAddDrop.setPosition(177, 98 + height);
                        break;
                    case 10:
                        wTDropAddDrop.setPosition(197, 118 + height);
                        break;
                    case 11:
                        wTDropAddDrop.setPosition(301, 98 + height);
                        break;
                }
                i++;
            } while (i < 12);
            int width = statics.parent.Wt.getWidth() - 260;
            int i2 = 0;
            do {
                WTBitmap wTBitmapCreateBitmap2 = statics.parent.Wt.createBitmap(new StringBuffer().append("art/hud/hud_b_").append(i2).append(".wpg").toString(), statics.READ_TYPE);
                wTBitmapCreateBitmap2.setColorKey(255, 0, 255);
                WTDrop wTDropAddDrop2 = camcontrol.cam.addDrop(wTBitmapCreateBitmap2, true);
                this.hudTinyDrops[i2 + 12] = wTDropAddDrop2;
                switch (i2) {
                    case 0:
                        wTDropAddDrop2.setPosition(width, 105 + height);
                        break;
                    case 1:
                        wTDropAddDrop2.setPosition(11 + width, 100 + height);
                        break;
                    case 2:
                        wTDropAddDrop2.setPosition(11 + width, 121 + height);
                        break;
                    case 3:
                        wTDropAddDrop2.setPosition(26 + width, 75 + height);
                        break;
                    case 4:
                        wTDropAddDrop2.setPosition(26 + width, 96 + height);
                        break;
                    case 5:
                        wTDropAddDrop2.setPosition(32 + width, MAPH + height);
                        break;
                    case 6:
                        wTDropAddDrop2.setPosition(62 + width, height);
                        break;
                    case 7:
                        wTDropAddDrop2.setPosition(69 + width, height);
                        break;
                    case 8:
                        wTDropAddDrop2.setPosition(69 + width, 66 + height);
                        break;
                    case 9:
                        wTDropAddDrop2.setPosition(61 + width, 78 + height);
                        break;
                    case 10:
                        wTDropAddDrop2.setPosition(61 + width, MAPH + height);
                        break;
                    case 11:
                        wTDropAddDrop2.setPosition(61 + width, 122 + height);
                        break;
                    case cEquipPlacementStats.SHIELD /* 12 */:
                        wTDropAddDrop2.setPosition(81 + width, height);
                        break;
                    case cEquipPlacementStats.HULL /* 13 */:
                        wTDropAddDrop2.setPosition(86 + width, height);
                        break;
                    case cEquipPlacementStats.ARRSIZE /* 14 */:
                        wTDropAddDrop2.setPosition(107 + width, height);
                        break;
                    case 15:
                        wTDropAddDrop2.setPosition(107 + width, 117 + height);
                        break;
                    case 16:
                        wTDropAddDrop2.setPosition(234 + width, height);
                        break;
                }
                i2++;
            } while (i2 < 17);
            this.hull_full_bmp = statics.parent.Wt.createBitmap("art/hud/ship_1_f.wpg", statics.READ_TYPE);
            this.hull_empty_bmp = statics.parent.Wt.createBitmap("art/hud/ship_1_e.wpg", statics.READ_TYPE);
            this.hull_bmp = statics.parent.Wt.createBlankBitmap(65, 70);
            this.hull_bmp.setColorKey(255, 0, 255);
            this.hull_bmp.copyRect(this.hull_empty_bmp);
            this.hull_drop = camcontrol.cam.addDrop(this.hull_bmp, true);
            this.hull_drop.setPosition(32, 17 + height);
            this.shield_full_bmp = statics.parent.Wt.createBitmap("art/hud/shield_f.wpg", statics.READ_TYPE);
            this.shield_empty_bmp = statics.parent.Wt.createBitmap("art/hud/shield_e.wpg", statics.READ_TYPE);
            this.shield_bmp = statics.parent.Wt.createBlankBitmap(66, 74);
            this.shield_bmp.setColorKey(255, 0, 255);
            this.shield_bmp.copyRect(this.shield_empty_bmp);
            this.shield_drop = camcontrol.cam.addDrop(this.shield_bmp, true);
            this.shield_drop.setPosition(102, 13 + height);
            this.energy_full_bmp = statics.parent.Wt.createBitmap("art/hud/engine_f.wpg", statics.READ_TYPE);
            this.energy_empty_bmp = statics.parent.Wt.createBitmap("art/hud/engine_e.wpg", statics.READ_TYPE);
            this.energy_bmp = statics.parent.Wt.createBlankBitmap(141, 28);
            this.energy_bmp.setColorKey(255, 0, 255);
            this.energy_bmp.copyRect(this.energy_empty_bmp);
            this.energy_drop = camcontrol.cam.addDrop(this.energy_bmp, true);
            this.energy_drop.setPosition(24, 92 + height);
            this.hudText = statics.parent.common.fntSmall;
            this.hudsqbgbmp = statics.parent.Wt.createBlankBitmap(104, 20);
            this.hudsqbgdrp1 = camcontrol.cam.addDrop(this.hudsqbgbmp, true);
            this.hudsqbgdrp1.setPosition(197, (statics.parent.Wt.getHeight() - 128) + 98);
            this.hudsqbgdrp1.setSize(104, 20);
            this.hudsqbgbmp = statics.parent.Wt.createBlankBitmap(55, 54);
            this.hudsqbgdrp2 = camcontrol.cam.addDrop(this.hudsqbgbmp, true);
            this.hudsqbgdrp2.setPosition(178, (statics.parent.Wt.getHeight() - 128) + 25);
            this.hudsqbgdrp2.setSize(55, 54);
            this.hudsqbgbmp = statics.parent.Wt.createBlankBitmap(30, 12);
            this.hudsqbgdrp3 = camcontrol.cam.addDrop(this.hudsqbgbmp, true);
            this.hudsqbgdrp3.setPosition(statics.parent.Wt.getWidth() - 252, (statics.parent.Wt.getHeight() - 128) + 111);
            this.hudsqbgdrp3.setSize(30, 12);
            this.highlight_bmp = statics.parent.Wt.createBlankBitmap(16, 16);
            this.highlight_bmp.setColor(168, 0, 0);
            this.highlight_drops = new WTDrop[5];
            int i3 = 0;
            do {
                this.highlight_drops[i3] = camcontrol.cam.addDrop(this.highlight_bmp, true);
                this.highlight_drops[i3].setSize(20, 20);
                this.highlight_drops[i3].setVisible(false);
                this.highlight_drops[i3].setPosition(-25, -25);
                i3++;
            } while (i3 < 5);
            this.missile_text_bmp = new WTBitmap[3];
            this.missile_text_drop = new WTDrop[3];
            this.missile_text_bmp[0] = statics.parent.Wt.createBlankBitmap(15, 10);
            this.missile_text_bmp[1] = statics.parent.Wt.createBlankBitmap(15, 10);
            this.missile_text_bmp[2] = statics.parent.Wt.createBlankBitmap(15, 10);
            this.missile_text_drop[0] = camcontrol.cam.addDrop(this.missile_text_bmp[0], true);
            this.missile_text_drop[1] = camcontrol.cam.addDrop(this.missile_text_bmp[1], true);
            this.missile_text_drop[2] = camcontrol.cam.addDrop(this.missile_text_bmp[2], true);
            this.missile_text_drop[0].setPosition(215, 102 + height);
            this.missile_text_drop[1].setPosition(254, 102 + height);
            this.missile_text_drop[2].setPosition(293, 102 + height);
            this.weapon_icon_bmp = new WTBitmap[4];
            this.weapon_icon_drop = new WTDrop[4];
            this.missile_icon_bmp = new WTBitmap[3];
            this.missile_icon_drop = new WTDrop[3];
            this.on_ship_res_text_bmp = statics.parent.Wt.createBlankBitmap(54, 12);
            this.on_ship_res_text_bmp.setColor(0, 0, 0);
            this.on_ship_res_text_drop = camcontrol.cam.addDrop(this.on_ship_res_text_bmp, true);
            this.on_ship_res_text_drop.setPosition(statics.parent.Wt.getWidth() - 228, (statics.parent.Wt.getHeight() - 128) + 95);
            this.in_store_res_text_bmp = statics.parent.Wt.createBlankBitmap(54, 12);
            this.in_store_res_text_bmp.setColor(0, 0, 0);
            this.in_store_res_text_drop = camcontrol.cam.addDrop(this.in_store_res_text_bmp, true);
            this.in_store_res_text_drop.setPosition(statics.parent.Wt.getWidth() - 228, (statics.parent.Wt.getHeight() - 128) + 111);
            this.blue_grad_bmp = statics.parent.Wt.createBitmap("art/hud/blue_grad.wpg", statics.READ_TYPE);
            this.ship_res_bmp = statics.parent.Wt.createBlankBitmap(14, 58);
            this.ship_res_bmp.setColor(0, 0, 0);
            this.ship_res_drop = camcontrol.cam.addDrop(this.ship_res_bmp, true);
            this.ship_res_drop.setPosition(statics.parent.Wt.getWidth() - 192, (statics.parent.Wt.getHeight() - 128) + 10);
            this.map_frame_bmp = statics.parent.Wt.createBitmap("art/hud/map_frame.wpg", statics.READ_TYPE);
            this.map_frame_bmp.setColorKey(255, 0, 255);
            this.map_frame_drop = camcontrol.cam.addDrop(this.map_frame_bmp, true);
            this.map_frame_drop.sendToBack();
            this.map_frame_drop.setPosition(statics.parent.Wt.getWidth() - 164, (statics.parent.Wt.getHeight() - 128) + 13);
            this.map_bmp = statics.parent.Wt.createBlankBitmap(MAPW, MAPH);
            this.map_bmp.setColor(0, 150, 150);
            this.fog_bmp = statics.parent.Wt.createBlankBitmap(MAPW, MAPH);
            this.fog_bmp.setColor(0, 0, 0);
            this.fog_drop = this.map_frame_drop.addDrop(this.fog_bmp);
            this.player_bmp = statics.parent.Wt.createBlankBitmap(4, 4);
            this.player_bmp.setDrawColor(0, 255, 0);
            this.pulseColor = 255;
            this.player_bmp.setColor(this.pulseColor, 0, 0);
            this.player_bmp.drawFillRect(1, 1, 2, 2);
            this.player_drop = this.map_frame_drop.addDrop(this.player_bmp);
            try {
                this.b_waiting_on_text_border = false;
                this.bmpBorder = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/HUD/Briefing/bg"), statics.READ_TYPE);
                this.bmpBorder.setOnLoad(this);
                this.bmpBorder.setColorKey(255, 0, 255);
                this.iBorderWidth = 450;
                this.iBorderHeight = 80;
                this.iTextAreaLeft = Integer.parseInt(statics.darkScript.getScriptSetting("/HUD/Briefing/xPosTXT"));
                this.iTextAreaTop = Integer.parseInt(statics.darkScript.getScriptSetting("/HUD/Briefing/yPosTXT"));
                this.iTextAreaWidth = Integer.parseInt(statics.darkScript.getScriptSetting("/HUD/Briefing/xSizeTXT"));
                this.iTextAreaHeight = Integer.parseInt(statics.darkScript.getScriptSetting("/HUD/Briefing/ySizeTXT"));
                this.iPaneLeft = (statics.parent.Wt.getWidth() / 2) - (this.iBorderWidth / 2);
                this.iPaneTop = 0;
                this.mdpText = new TMOBILEDROP();
                this.mdpText.setPosition(this.iPaneLeft, -200.0f);
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    public void SetMessageState(boolean z) {
        if (this.mdpText == null || this.mdpText.theDrop == null) {
            return;
        }
        this.mdpText.theDrop.setVisible(z);
    }

    public void setSecondaryWeaponCount(int i, int i2) {
        if (i < 0 || i > 2 || this.sWeaponCount[i] == i2) {
            return;
        }
        this.sWeaponCount[i] = Math.max(0, i2);
        this.hudText.RenderText(String.valueOf(this.sWeaponCount[i]), this.missile_text_bmp[i], 30, 30);
    }

    public void setVisible(boolean z) {
        setDropVis(this.hud_drop, z);
        setDropVis(this.hull_drop, z);
        setDropVis(this.shield_drop, z);
        setDropVis(this.energy_drop, z);
        setDropVis(this.ship_res_drop, z);
        setDropVis(this.fog_drop, z);
        setDropVis(this.map_frame_drop, z);
        setDropVis(this.player_drop, z);
        setDropVis(this.on_ship_res_text_drop, z);
        setDropVis(this.in_store_res_text_drop, z);
        setDropVis(this.hudsqbgdrp1, z);
        setDropVis(this.hudsqbgdrp2, z);
        setDropVis(this.hudsqbgdrp3, z);
        for (int i = 0; i < this.highlight_drops.length; i++) {
            setDropVis(this.highlight_drops[i], z);
        }
        for (int i2 = 0; i2 < this.missile_text_drop.length; i2++) {
            setDropVis(this.missile_text_drop[i2], z);
        }
        for (int i3 = 0; i3 < this.missile_icon_drop.length; i3++) {
            setDropVis(this.missile_icon_drop[i3], z);
        }
        for (int i4 = 0; i4 < this.weapon_icon_drop.length; i4++) {
            setDropVis(this.weapon_icon_drop[i4], z);
        }
        for (int i5 = 0; i5 < this.hudTinyDrops.length; i5++) {
            setDropVis(this.hudTinyDrops[i5], z);
        }
        statics.parent.Camera.setCompass(z);
    }

    public void setMapBits(byte[] bArr) {
        if (bArr.length == this.bt_minimap.length) {
            this.bt_minimap = bArr;
        }
        try {
            this.fog_bmp.setColor(0, 0, 0);
            int i = 0;
            do {
                int i2 = 0;
                do {
                    int i3 = (i * MAPW) + i2;
                    int i4 = i3 / 7;
                    int i5 = i3 % 7;
                    if (i4 < this.bt_minimap.length && (this.bt_minimap[i4] & ((byte) Math.pow(2.0d, i5))) > 0) {
                        this.fog_bmp.copyRect(this.map_bmp, 0, i2, i, 1, 1, i2, i, 1, 1);
                    }
                    i2++;
                } while (i2 < MAPW);
                i++;
            } while (i < MAPH);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public byte[] getMapBits() {
        return this.bt_minimap;
    }

    public void setPausedMessage(boolean z) {
        try {
            if (this.drpPaused != null) {
                statics.parent.Camera.cam.removeDrop(this.drpPaused);
                this.drpPaused.detach();
                this.drpPaused = null;
            }
            if (this.bmpPaused != null) {
                this.bmpPaused.destroy();
                this.bmpPaused = null;
            }
            if (this.bmpPaused == null) {
                String string = new StringBuffer().append(this.s_paused1).append(TWTIO.io.getIOKey("pause", 0)).append(this.s_paused2).toString();
                this.bmpPaused = this.tfMessageText.RenderText(string, null, this.tfMessageText.getStringPixelWidth(string) + 2, 20);
            }
            if (this.drpPaused == null) {
                this.drpPaused = statics.parent.Camera.cam.addDrop(this.bmpPaused, true);
            }
            if (!z) {
                this.drpPaused.setVisible(false);
                this.drpPaused.setPosition(-640, -20);
            } else {
                this.drpPaused.setPosition((statics.parent.Wt.getWidth() / 2) - (this.bmpPaused.getWidth() / 2), (statics.parent.Wt.getHeight() / 2) - 10);
                this.drpPaused.setVisible(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public int hitTest(int i, int i2) {
        for (int length = this.hotRects.length - 1; length >= 0; length--) {
            if (this.hotRects[length] != null && this.hotRects[length].inRect(i, i2)) {
                return length;
            }
        }
        return -1;
    }

    public void clearText() {
        this.mdpText.deleteFromGameCam();
        this.bPaneDown = false;
        this.vRemainingMessages.removeAllElements();
    }

    public void setEnergy(float f) {
        setEnergy(f, false);
    }

    public void setEnergy(float f, boolean z) {
        float fClamp = MathMethods.Clamp(f, 0.1f, 100.0f);
        if (fClamp != this.oldEPercent || z) {
            this.oldEPercent = fClamp;
            int i = 0;
            switch (this.engineID) {
                case 1:
                    i = (int) ((35.0f * fClamp) / 100.0f);
                    break;
                case 2:
                    i = (int) ((73.0f * fClamp) / 100.0f);
                    break;
                case 3:
                    i = (int) ((110.0f * fClamp) / 100.0f);
                    break;
                case 4:
                    i = (int) ((141.0f * fClamp) / 100.0f);
                    break;
            }
            if (i != this.f_widthOLDe || z) {
                this.f_widthOLDe = i;
                this.energy_bmp.copyRect(this.energy_empty_bmp, 0);
                if (i > 0) {
                    this.energy_bmp.copyRect(this.energy_full_bmp, 0, 0, 0, i, 28, 0, 0, i, 28);
                }
            }
        }
    }

    private void setDropVis(WTDrop wTDrop, boolean z) {
        if (wTDrop != null) {
            wTDrop.setVisible(z);
        }
    }

    public void setHudDisplays(int i, int i2, int i3) {
        if (i2 != this.shieldID) {
            this.shieldID = i2;
        }
        if (i != this.hullID) {
            this.hullID = i;
            this.hull_full_bmp.destroy();
            this.hull_empty_bmp.destroy();
            this.hull_full_bmp = statics.parent.Wt.createBitmap(new StringBuffer().append("art/hud/ship_").append(i).append("_f.wpg").toString(), statics.READ_TYPE);
            this.hull_empty_bmp = statics.parent.Wt.createBitmap(new StringBuffer().append("art/hud/ship_").append(i).append("_e.wpg").toString(), statics.READ_TYPE);
            setHp(100.0f, true);
            this.hotRects = new rect[11];
            this.hotRects[0] = new rect(25, 15, 75, 70);
            this.hotRects[1] = new rect(101, 15, 64, 70);
            this.hotRects[2] = new rect(25, 90, 140, 30);
            switch (this.hullID) {
                case 1:
                    this.hotRects[3] = new rect(196, 36, 20, 20);
                    this.hotRects[4] = new rect(-5, -5, 1, 1);
                    this.hotRects[5] = new rect(-5, -5, 1, 1);
                    this.hotRects[6] = new rect(-5, -5, 1, 1);
                    break;
                case 2:
                case 4:
                    this.hotRects[3] = new rect(181, 23, 20, 20);
                    this.hotRects[4] = new rect(209, 23, 20, 20);
                    this.hotRects[5] = new rect(181, 51, 20, 20);
                    this.hotRects[6] = new rect(209, 51, 20, 20);
                    break;
                case 3:
                    this.hotRects[3] = new rect(181, 51, 20, 20);
                    this.hotRects[4] = new rect(195, 23, 20, 20);
                    this.hotRects[5] = new rect(209, 51, 20, 20);
                    this.hotRects[6] = new rect(-5, -5, 1, 1);
                    break;
            }
            this.hotRects[7] = new rect(193, 98, 38, 20);
            this.hotRects[8] = new rect(232, 98, 38, 20);
            this.hotRects[9] = new rect(271, 98, 38, 20);
            this.hotRects[10] = new rect(statics.parent.Wt.getWidth() - 165, 15, 145, 105);
            if (statics.parent.Ship != null) {
                setPrimaryWeaponIcons(statics.parent.Ship.primaryWeapon);
            }
        }
        if (i3 != this.engineID) {
            this.engineID = i3;
        }
    }

    public void advanceText() {
        try {
            if (this.vRemainingMessages.isEmpty()) {
                outMsg(null);
                return;
            }
            if (!this.bmpBorder.isLoaded() || !this.b_bmpBorder_loaded) {
                statics.parent.Wt.outDebugString("bmpBorder not loaded. Waiting.");
                this.b_waiting_on_text_border = true;
            } else {
                statics.parent.Wt.outDebugString("bmpBorder loaded. displaying.");
                outMsg((String) this.vRemainingMessages.elementAt(0));
                this.vRemainingMessages.removeElementAt(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setSecondaryWeaponIcon(Item item) {
        if (item != null) {
            int i = item.itemId.id;
        }
        this.highlight_drops[4].setVisible(false);
        this.highlight_drops[4].setPosition(-25, -25);
        if (statics.parent.Ship == null || statics.parent.Camera == null) {
            return;
        }
        int i2 = 2;
        do {
            if (statics.parent.Ship.secondaryWeapons[i2] == null || this.iCurrentSecIcons[i2] != statics.parent.Ship.secondaryWeapons[i2].itemId.id) {
                if (this.missile_icon_bmp[i2] != null) {
                    statics.parent.Camera.cam.removeDrop(this.missile_icon_drop[i2]);
                    this.missile_icon_drop[i2].detach();
                    this.missile_icon_bmp[i2].destroy();
                    this.missile_icon_bmp[i2] = null;
                    this.missile_icon_drop[i2] = null;
                }
                if (statics.parent.Ship.secondaryWeapons[i2] != null) {
                    try {
                        this.missile_icon_bmp[i2] = statics.parent.Wt.createBitmap(statics.parent.Ship.secondaryWeapons[i2].stats.s_icon, statics.READ_TYPE);
                        this.missile_icon_bmp[i2].setColorKey(0, 0, 0);
                        this.missile_icon_drop[i2] = statics.parent.Camera.cam.addDrop(this.missile_icon_bmp[i2], true);
                        this.missile_icon_drop[i2].setPosition((int) this.hotRects[7 + i2].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[7 + i2].y1));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
            if (statics.parent.Ship.secondaryWeapons[i2] == item && item != null) {
                this.highlight_drops[4].setPosition((int) this.hotRects[7 + i2].x1, (statics.parent.Wt.getHeight() - 128) + ((int) this.hotRects[7 + i2].y1));
                this.highlight_drops[4].setVisible(true);
            }
            i2--;
        } while (i2 >= 0);
    }
}
