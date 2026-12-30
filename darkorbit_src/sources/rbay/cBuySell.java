package rbay;

import dark.Item;
import dark.TFONT;
import dark.TMOBILEDROP;
import dark.cConfirmBox;
import dark.iConfirmBoxCallback;
import dark.rect;
import dark.statics;
import pStats.cBmpSquareStats;
import pStats.cDarkItemStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cBuySell.class */
public class cBuySell extends cControl implements iConfirmBoxCallback {
    private int answerState;
    private cDarkItemStats stats;
    private int lastIDchecked;
    private boolean[] ishighlighted;
    private boolean canBuy;
    private boolean bBought;
    private rect[] rects;
    private static final int B_BUY = 0;
    private static final int B_SELL = 1;
    private static final int B_NUMRECTS = 2;
    private TMOBILEDROP mdPane;
    private cBmpSquareStats buy;
    private cBmpSquareStats sell;
    private TFONT font;
    private TFONT fontHL;
    private String s_build;
    private String s_reclaim;
    private String s_ok;
    private String s_havemax;
    private String s_buildmult1;
    private String s_buildmult2;
    private String s_buildmult3;
    private String s_build1;
    private String s_build2;
    private String s_build3;
    private String s_insufficient;
    private String s_reclaim1;
    private String s_reclaim2;
    private String s_reclaim3;
    private String s_reclaim4;

    @Override // rbay.cControl
    void redraw() {
        try {
            int iMax = Math.max(this.buy.w, this.sell.w);
            int i = this.buy.h + this.sell.h;
            if (this.mdPane.theBitmap == null) {
                this.mdPane.addToGameCam(this.Wt.createBlankBitmap(iMax, i));
            }
            this.mdPane.theBitmap.setColor(255, 0, 255);
            this.mdPane.theDrop.setVisible(this.canBuy);
            this.mdPane.calcSizes();
            this.mdPane.setPosition(this.xPos, this.yPos);
            this.rects[0].setTo(this.xPos + 0, this.yPos + 0, this.buy.w, this.buy.h);
            drawButton(0, false);
            this.rects[1].setTo(this.xPos + 0, this.yPos + 0 + this.buy.h, this.sell.w, this.sell.h);
            drawButton(1, false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:7:0x00ec, code lost:
    
        r8 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:8:0x00ed, code lost:
    
        r8.printStackTrace();
     */
    /* JADX WARN: Code restructure failed: missing block: B:9:0x00f1, code lost:
    
        return;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    cBuySell(int r6, int r7) {
        /*
            Method dump skipped, instruction units count: 242
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: rbay.cBuySell.<init>(int, int):void");
    }

    private void sell(int i) {
        if (i > 0) {
            this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(i).toString());
            if (!this.stats.b_valid) {
                return;
            }
        }
        if (this.stats == null) {
            return;
        }
        this.answerState = 3;
        int iMax = Math.max(statics.parent.common.fntMedium.getStringPixelWidth(this.stats.s_name) + 6, 160);
        int i2 = statics.parent.Ship.invList.getItemById(this.stats.id, false).itemId.ammo;
        new cConfirmBox(this.Wt, new StringBuffer().append(this.s_reclaim1).append(i2).append(this.s_reclaim2).append(this.stats.s_name).append(this.s_reclaim3).append((this.stats.i_cost / 2) * i2).append(this.s_reclaim4).toString(), null, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - (iMax / 2), this.mouseY, iMax, true);
    }

    private void buy(int i) {
        if (i > 0) {
            this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(i).toString());
            if (!this.stats.b_valid) {
                return;
            }
        }
        if (this.stats == null) {
            return;
        }
        int i2 = 1;
        switch (this.stats.id / 100) {
            case 1:
                i2 = 4;
                int i3 = 0;
                do {
                    if (statics.parent.Ship.primaryWeapon[i3] != null && statics.parent.Ship.primaryWeapon[i3].itemId.id == this.stats.id) {
                        i2--;
                    }
                    i3++;
                } while (i3 < 4);
                break;
            case 2:
                i2 = 120;
                break;
            case 4:
                if (statics.parent.Ship.shield.itemId.id == this.stats.id) {
                    i2 = 1 - 1;
                }
                break;
            case 5:
                if (statics.parent.Ship.engine.itemId.id == this.stats.id) {
                    i2 = 1 - 1;
                }
                break;
            case 6:
                if (statics.parent.Ship.hull.itemId.id == this.stats.id) {
                    i2 = 1 - 1;
                }
                break;
            case 8:
                i2 = 4;
                int i4 = 0;
                do {
                    if (statics.parent.Ship.equipment[i4] != null && statics.parent.Ship.equipment[i4].itemId.id == this.stats.id) {
                        i2--;
                    }
                    i4++;
                } while (i4 < 4);
                break;
        }
        if (statics.parent.Ship.invList.getNumOfId(this.stats.id) >= i2) {
            this.answerState = -1;
            new cConfirmBox(this.Wt, this.s_havemax, new String[]{this.s_ok}, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - 80, this.mouseY, 160, true);
            return;
        }
        if (statics.parent.Ship.stashLevel < this.stats.i_cost) {
            this.answerState = -1;
            new cConfirmBox(this.Wt, this.s_insufficient, new String[]{this.s_ok}, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - 80, this.mouseY, 160, true);
            return;
        }
        int iMax = Math.max(statics.parent.common.fntMedium.getStringPixelWidth(this.stats.s_name) + 6, 160);
        if (statics.parent.Ship.stashLevel >= this.stats.i_cost * 20 && this.stats.id / 100 == 2) {
            this.answerState = 2;
            new cConfirmBox(this.Wt, new StringBuffer().append(this.s_buildmult1).append(this.stats.s_name).append(this.s_buildmult2).append(this.stats.i_cost).append(this.s_buildmult3).toString(), new String[]{"20", "10", "1", "0"}, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - (iMax / 2), this.mouseY, iMax, true);
        } else if (statics.parent.Ship.stashLevel < this.stats.i_cost * 10 || this.stats.id / 100 != 2) {
            this.answerState = 1;
            new cConfirmBox(this.Wt, new StringBuffer().append(this.s_build1).append(this.stats.s_name).append(this.s_build2).append(this.stats.i_cost).append(this.s_build3).toString(), null, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - (iMax / 2), this.mouseY, iMax, true);
        } else {
            this.answerState = 4;
            new cConfirmBox(this.Wt, new StringBuffer().append(this.s_buildmult1).append(this.stats.s_name).append(this.s_buildmult2).append(this.stats.i_cost).append(this.s_buildmult3).toString(), new String[]{"10", "1", "0"}, this.pBay, this, statics.parent.common.fntMedium, this.mouseX - (iMax / 2), this.mouseY, iMax, true);
        }
    }

    @Override // rbay.cControl
    boolean update() {
        try {
            int iGetSelectedID = this.pBay.GetSelectedID();
            if (iGetSelectedID != this.lastIDchecked) {
                this.lastIDchecked = iGetSelectedID;
                this.canBuy = statics.parent.Ship.isUnlocked(iGetSelectedID);
                if (this.mdPane.theDrop != null) {
                    this.mdPane.theDrop.setVisible(this.canBuy);
                }
            }
            int i = 0;
            do {
                if (!this.ishighlighted[i]) {
                    if (i == 1 && !this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY) && statics.parent.Ship.invList.getItemById(iGetSelectedID, false) != null) {
                        drawButton(i, true);
                    }
                    if (i == 0 && !this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY) && statics.parent.Ship.isUnlocked(iGetSelectedID)) {
                        drawButton(i, true);
                    }
                } else if (this.bLMBPressed || !this.rects[i].inRect(this.mouseX, this.mouseY)) {
                    drawButton(i, false);
                }
                i++;
            } while (i < 2);
            if (this.bLMBstatechange && this.bLMBPressed) {
                int i2 = 0;
                do {
                    if (this.rects[i2].inRect(this.mouseX, this.mouseY)) {
                        switch (i2) {
                            case 0:
                                this.Wt.outDebugString(new StringBuffer().append("buying ").append(iGetSelectedID).toString());
                                buy(iGetSelectedID);
                                break;
                            case 1:
                                if (statics.parent.Ship.invList.getItemById(iGetSelectedID, false) == null) {
                                    this.Wt.outDebugString("Can't sell an item that is not in inventory");
                                } else {
                                    this.Wt.outDebugString(new StringBuffer().append("selling ").append(iGetSelectedID).toString());
                                    sell(iGetSelectedID);
                                }
                                break;
                        }
                    }
                    i2++;
                } while (i2 < 2);
            }
            this.bLMBstatechange = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (!this.bBought) {
            return false;
        }
        this.bBought = false;
        return true;
    }

    @Override // dark.iConfirmBoxCallback
    public void ConfirmBoxAnswer(int i) {
        int i2 = 0;
        switch (this.answerState) {
            case 1:
                if (i != 0) {
                    this.Wt.outDebugString(new StringBuffer().append("NOT Buying ").append(this.stats.s_name).toString());
                } else {
                    try {
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(this.stats.s_name).toString());
                        int i3 = this.stats.i_cost;
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(this.stats.id).append(" for ").append(i3).toString());
                        statics.parent.Ship.stashLevel -= i3;
                        if (this.stats.id / 100 == 2) {
                            Item itemById = statics.parent.Ship.invList.getItemById(this.stats.id, false);
                            if (itemById != null) {
                                itemById.itemId.ammo++;
                            } else {
                                Item itemNewItem = statics.newItem(this.stats.id, true);
                                itemNewItem.applyStats();
                                itemNewItem.itemId.ammo = 1;
                                statics.parent.Ship.invList.add(itemNewItem);
                            }
                        } else {
                            Item itemNewItem2 = statics.newItem(this.stats.id, true);
                            itemNewItem2.applyStats();
                            statics.parent.Ship.invList.add(itemNewItem2);
                        }
                        this.bBought = true;
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                break;
            case 2:
                switch (i) {
                    case 0:
                        i2 = 20;
                        break;
                    case 1:
                        i2 = 10;
                        break;
                    case 2:
                        i2 = 1;
                        break;
                    default:
                        this.Wt.outDebugString("not buying");
                        break;
                }
                if (i2 > 0) {
                    try {
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(i2).append(" of ").append(this.stats.s_name).toString());
                        int i4 = this.stats.i_cost * i2;
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(this.stats.id).append(" for ").append(i4).toString());
                        statics.parent.Ship.stashLevel -= i4;
                        Item itemById2 = statics.parent.Ship.invList.getItemById(this.stats.id, false);
                        if (itemById2 != null) {
                            itemById2.itemId.ammo += i2;
                        } else {
                            Item itemNewItem3 = statics.newItem(this.stats.id, true);
                            itemNewItem3.applyStats();
                            itemNewItem3.itemId.ammo = i2;
                            statics.parent.Ship.invList.add(itemNewItem3);
                        }
                        this.bBought = true;
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                }
                break;
            case 3:
                if (i != 0) {
                    this.Wt.outDebugString(new StringBuffer().append("NOT Buying ").append(this.stats.s_name).toString());
                } else {
                    try {
                        this.Wt.outDebugString(new StringBuffer().append("selling ").append(this.stats.s_name).toString());
                        Item itemById3 = statics.parent.Ship.invList.getItemById(this.stats.id, true);
                        int i5 = (this.stats.i_cost / 2) * itemById3.itemId.ammo;
                        this.Wt.outDebugString(new StringBuffer().append("selling ").append(this.stats.id).append(" for ").append(i5).toString());
                        statics.parent.Ship.stashLevel += i5;
                        itemById3.delete();
                        this.bBought = true;
                    } catch (Exception e3) {
                        e3.printStackTrace();
                    }
                }
                break;
            case 4:
                switch (i) {
                    case 0:
                        i2 = 10;
                        break;
                    case 1:
                        i2 = 1;
                        break;
                    default:
                        this.Wt.outDebugString("not buying");
                        break;
                }
                if (i2 > 0) {
                    try {
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(i2).append(" of ").append(this.stats.s_name).toString());
                        int i6 = this.stats.i_cost * i2;
                        this.Wt.outDebugString(new StringBuffer().append("Buying ").append(this.stats.id).append(" for ").append(i6).toString());
                        statics.parent.Ship.stashLevel -= i6;
                        Item itemById4 = statics.parent.Ship.invList.getItemById(this.stats.id, false);
                        if (itemById4 != null) {
                            itemById4.itemId.ammo += i2;
                        } else {
                            Item itemNewItem4 = statics.newItem(this.stats.id, true);
                            itemNewItem4.applyStats();
                            itemNewItem4.itemId.ammo = i2;
                            statics.parent.Ship.invList.add(itemNewItem4);
                        }
                        this.bBought = true;
                    } catch (Exception e4) {
                        e4.printStackTrace();
                    }
                }
                break;
        }
        this.answerState = -1;
    }

    private void drawButton(int i, boolean z) {
        int i2;
        cBmpSquareStats cbmpsquarestats;
        String str;
        TFONT tfont = z ? this.fontHL : this.font;
        this.ishighlighted[i] = z;
        if (i == 0) {
            i2 = 0;
            pasteImage(this.mdPane.theBitmap, 0, 0, "buy");
            str = this.s_build;
            cbmpsquarestats = this.buy;
        } else {
            i2 = this.buy.h;
            pasteImage(this.mdPane.theBitmap, 0, i2, "sell");
            cbmpsquarestats = this.sell;
            str = this.s_reclaim;
        }
        int iMin = Math.min(tfont.getStringPixelWidth(str), cbmpsquarestats.w);
        int iMin2 = Math.min(tfont.getTextHeight(str, iMin + 5, true), cbmpsquarestats.h);
        WTBitmap wTBitmapRenderText = tfont.RenderText(str, null, iMin, iMin2);
        this.mdPane.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, iMin, iMin2, (cbmpsquarestats.w / 2) - (iMin / 2), (i2 + (cbmpsquarestats.h / 2)) - (iMin2 / 2), iMin, iMin2);
        wTBitmapRenderText.destroy();
    }

    @Override // rbay.cControl
    public void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        try {
            super.init(crbay, wt, wTBitmap);
            this.buy = cControl.getStats("buy");
            this.sell = cControl.getStats("sell");
            this.font = statics.parent.common.fntGreys[0];
            this.fontHL = statics.parent.common.fntBlues[0];
            redraw();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // rbay.cControl
    void delete() {
        super.delete();
        this.mdPane.deleteFromGameCam();
        this.fontHL = null;
        this.font = null;
    }
}
