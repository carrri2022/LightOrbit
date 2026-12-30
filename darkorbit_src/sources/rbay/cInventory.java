package rbay;

import dark.Item;
import dark.ItemList;
import dark.TFONT;
import dark.TMOBILEDROP;
import dark.rect;
import dark.statics;
import java.util.Enumeration;
import pStats.cBmpSquareStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cInventory.class */
public class cInventory extends cControl {
    private int lastSelID;
    private int lastSelQuant;
    private TFONT font;
    private TFONT fontHL;
    static boolean bAutoscroll;
    private boolean[] ishighlighted;
    private rect[] rects;
    private static final int B_SCROLLUP = 0;
    private static final int B_SCROLLDOWN = 1;
    private static final int B_PANEAREA = 2;
    private static final int B_TPRI = 3;
    private static final int B_TSEC = 4;
    private static final int B_TSHIELDS = 5;
    private static final int B_TENGINES = 6;
    private static final int B_THULLS = 7;
    private static final int B_TEQUIP = 8;
    private static final int B_NUMRECTS = 9;
    private cRScrollPane spInv;
    private TMOBILEDROP mdInv;
    private TMOBILEDROP mdTabs;
    private WTBitmap bmpInvStrip;
    private int[] rowItemIds;
    private String s_header;
    private String s_primary;
    private String s_secondary;
    private String s_shields;
    private String s_engines;
    private String s_hulls;
    private String s_cargo;

    @Override // rbay.cControl
    void redraw() {
        try {
            this.bmpInvStrip.destroy();
            this.bmpInvStrip = createInvStrip();
            this.spInv.changeSourceBitmap(this.bmpInvStrip);
            if (this.lastSelID > 100) {
                int i = 0;
                while (true) {
                    if (i >= this.rowItemIds.length) {
                        break;
                    }
                    if (this.rowItemIds[i] == this.lastSelID) {
                        if (bAutoscroll) {
                            this.spInv.smoothScrollTo(Math.max(0, i - 4));
                        }
                        int width = this.bmpInvStrip.getWidth();
                        WTBitmap wTBitmapCreateBlankBitmap = this.Wt.createBlankBitmap(width, 36);
                        wTBitmapCreateBlankBitmap.setColorKey(255, 0, 255);
                        wTBitmapCreateBlankBitmap.setColor(255, 255, 0);
                        wTBitmapCreateBlankBitmap.setDrawColor(255, 0, 255);
                        wTBitmapCreateBlankBitmap.drawFillRect(2, 2, width - 4, 32);
                        this.bmpInvStrip.copyRect(wTBitmapCreateBlankBitmap, 0, 0, 0, width, 36, 0, i * 34, width, 36);
                        wTBitmapCreateBlankBitmap.destroy();
                        this.spInv.update(true);
                    } else {
                        i++;
                    }
                }
            }
            bAutoscroll = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:7:0x00c7, code lost:
    
        r8 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:8:0x00c8, code lost:
    
        r8.printStackTrace();
     */
    /* JADX WARN: Code restructure failed: missing block: B:9:0x00cc, code lost:
    
        return;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    cInventory(int r6, int r7) {
        /*
            Method dump skipped, instruction units count: 205
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: rbay.cInventory.<init>(int, int):void");
    }

    private void drawTab(int i, boolean z) {
        try {
            this.ishighlighted[i] = z;
            cBmpSquareStats stats = cControl.getStats("tab");
            String str = "";
            int i2 = 0;
            switch (i) {
                case 3:
                    str = this.s_primary;
                    i2 = 0;
                    break;
                case 4:
                    str = this.s_secondary;
                    i2 = 1;
                    break;
                case 5:
                    str = this.s_shields;
                    i2 = 2;
                    break;
                case 6:
                    str = this.s_engines;
                    i2 = 3;
                    break;
                case 7:
                    str = this.s_hulls;
                    i2 = 4;
                    break;
                case 8:
                    str = this.s_cargo;
                    i2 = 5;
                    break;
            }
            int i3 = i2 * stats.h;
            pasteImage(this.mdTabs.theBitmap, 0, i3, z ? "tabhl" : "tab");
            TFONT tfont = z ? this.fontHL : this.font;
            int iMin = Math.min(tfont.getStringPixelWidth(str), stats.w);
            int iMin2 = Math.min(tfont.getTextHeight(str, iMin + 5, true), stats.h);
            WTBitmap wTBitmapRenderText = tfont.RenderText(str, null, iMin, iMin2);
            this.mdTabs.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, iMin, iMin2, (stats.w / 2) - (iMin / 2), (i3 + (stats.h / 2)) - (iMin2 / 2), iMin, iMin2);
            wTBitmapRenderText.destroy();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // rbay.cControl
    boolean update() {
        try {
            boolean z = false;
            Item itemGetCursorItem = this.pBay.GetCursorItem();
            int iGetSelectedID = this.pBay.GetSelectedID();
            if (iGetSelectedID != this.lastSelID) {
                this.lastSelID = iGetSelectedID;
                z = true;
            }
            int i = 0;
            do {
                switch (i) {
                    case 0:
                        if (!this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY)) {
                            if (!this.ishighlighted[i]) {
                                pasteImage(this.mdInv.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "upglow");
                            }
                            this.ishighlighted[i] = true;
                        } else {
                            if (this.ishighlighted[i]) {
                                pasteImage(this.mdInv.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "up");
                            }
                            this.ishighlighted[i] = false;
                        }
                        break;
                    case 1:
                        if (!this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY)) {
                            if (!this.ishighlighted[i]) {
                                pasteImage(this.mdInv.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "downglow");
                            }
                            this.ishighlighted[i] = true;
                        } else {
                            if (this.ishighlighted[i]) {
                                pasteImage(this.mdInv.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "down");
                            }
                            this.ishighlighted[i] = false;
                        }
                        break;
                    case 3:
                    case 4:
                    case 5:
                    case 6:
                    case 7:
                    case 8:
                        if (!this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY)) {
                            if (!this.ishighlighted[i]) {
                                drawTab(i, true);
                            }
                        } else if (this.ishighlighted[i]) {
                            drawTab(i, false);
                        }
                        break;
                }
                i++;
            } while (i < 9);
            if (this.bLMBPressed) {
                int i2 = 0;
                do {
                    if (this.rects[i2].inRect(this.mouseX, this.mouseY)) {
                        int i3 = -1;
                        switch (i2) {
                            case 0:
                                if (itemGetCursorItem == null) {
                                    this.spInv.scrollUp(5);
                                }
                                break;
                            case 1:
                                if (itemGetCursorItem == null) {
                                    this.spInv.scrollDown(5);
                                }
                                break;
                            case 2:
                                if (this.pBay.GetCursorItem() == null) {
                                    int row = this.spInv.getRow(this.mouseX - this.xPos, this.mouseY - this.yPos);
                                    Item itemById = statics.parent.Ship.invList.getItemById(this.rowItemIds[row], this.bMouseMoved);
                                    if (this.bMouseMoved) {
                                        this.pBay.SetCursorItem(itemById);
                                    }
                                    if (itemById != null) {
                                        z = true;
                                        this.pBay.SetSelectedID(itemById.itemId.id, itemById.itemId.ammo);
                                    } else if (this.bLMBstatechange) {
                                        this.pBay.SetSelectedID(this.rowItemIds[row], 0);
                                    }
                                }
                                break;
                            case 3:
                                i3 = 1;
                                break;
                            case 4:
                                i3 = 2;
                                break;
                            case 5:
                                i3 = 4;
                                break;
                            case 6:
                                i3 = 5;
                                break;
                            case 7:
                                i3 = 6;
                                break;
                            case 8:
                                i3 = 8;
                                break;
                        }
                        if (i3 > 0 && this.bLMBstatechange) {
                            int i4 = 0;
                            while (true) {
                                if (i4 < this.rowItemIds.length) {
                                    if (this.rowItemIds[i4] / 100 == i3) {
                                        this.spInv.smoothScrollTo(i4 - 1);
                                    } else {
                                        i4++;
                                    }
                                }
                            }
                        }
                    }
                    i2++;
                } while (i2 < 9);
            }
            if (!this.bLMBPressed && this.bLMBstatechange && itemGetCursorItem != null && this.rects[2].inRect(this.mouseX, this.mouseY)) {
                ItemList itemList = statics.parent.Ship.invList;
                Item itemById2 = itemList.getItemById(itemGetCursorItem.itemId.id, false);
                if (itemGetCursorItem.itemId.id / 100 != 2 || itemById2 == null) {
                    itemList.add(itemGetCursorItem);
                } else {
                    itemById2.itemId.ammo += itemGetCursorItem.itemId.ammo;
                    itemGetCursorItem.delete();
                }
                z = true;
                this.pBay.SetCursorItem(null);
            }
            this.bLMBstatechange = false;
            if (z) {
                redraw();
            }
            this.spInv.update();
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private WTBitmap createInvStrip() {
        boolean z;
        String str;
        try {
            int i = 0;
            ItemList itemList = statics.parent.Ship.invList;
            int i2 = 0;
            Enumeration enumerationElements = statics.parent.Ship.unlockedItems.elements();
            int iIntValue = -1;
            Item item = itemList.p_root;
            int i3 = 0;
            while (true) {
                if (item == null && !enumerationElements.hasMoreElements()) {
                    break;
                }
                int i4 = item == null ? 10000 : item.itemId.id;
                if (iIntValue < 0 && enumerationElements.hasMoreElements()) {
                    iIntValue = ((Integer) enumerationElements.nextElement()).intValue();
                }
                if (iIntValue < i4) {
                    i4 = iIntValue;
                    iIntValue = -1;
                } else {
                    if (iIntValue == i4) {
                        iIntValue = -1;
                    }
                    while (item != null && i4 == item.itemId.id) {
                        item = item.p_next;
                    }
                }
                if (i4 / 100 != i2) {
                    i2 = i4 / 100;
                    i3++;
                }
                i3++;
            }
            int i5 = i3 + 1;
            this.rowItemIds = new int[i5];
            WTBitmap wTBitmapCreateBlankBitmap = this.Wt.createBlankBitmap(128, 34 * i5);
            int i6 = 0;
            Enumeration enumerationElements2 = statics.parent.Ship.unlockedItems.elements();
            int iIntValue2 = -1;
            Item item2 = statics.parent.Ship.invList.p_root;
            int i7 = 0;
            while (true) {
                if (item2 == null && !enumerationElements2.hasMoreElements()) {
                    while (i7 < i5 - 1) {
                        int i8 = i7;
                        i7++;
                        this.rowItemIds[i8] = -1;
                    }
                    return wTBitmapCreateBlankBitmap;
                }
                int i9 = 0;
                int i10 = item2 == null ? 10000 : item2.itemId.id;
                if (iIntValue2 < 0 && enumerationElements2.hasMoreElements()) {
                    iIntValue2 = ((Integer) enumerationElements2.nextElement()).intValue();
                }
                if (iIntValue2 < i10) {
                    i10 = iIntValue2;
                    iIntValue2 = -1;
                    z = false;
                } else {
                    z = true;
                    if (iIntValue2 == i10) {
                        iIntValue2 = -1;
                    }
                    while (item2 != null && i10 == item2.itemId.id) {
                        i9 += i10 / 100 == 2 ? item2.itemId.ammo : 1;
                        item2 = item2.p_next;
                    }
                }
                if (i10 / 100 != i6) {
                    i6 = i10 / 100;
                    switch (i6) {
                        case 1:
                            str = this.s_primary;
                            break;
                        case 2:
                            str = this.s_secondary;
                            break;
                        case 3:
                        case 7:
                        default:
                            str = "Unknown";
                            break;
                        case 4:
                            str = this.s_shields;
                            break;
                        case 5:
                            str = this.s_engines;
                            break;
                        case 6:
                            str = this.s_hulls;
                            break;
                        case 8:
                            str = this.s_cargo;
                            break;
                    }
                    int iMin = Math.min(this.fontHL.getStringPixelWidth(str), 128);
                    int iMin2 = Math.min(this.fontHL.getTextHeight(str, iMin + 5, true), 34);
                    wTBitmapCreateBlankBitmap.copyRect(this.fontHL.RenderText(str, null, iMin, iMin2), 0, 0, 0, iMin, iMin2, (128 / 2) - (iMin / 2), (i + (34 / 2)) - (iMin2 / 2), iMin, iMin2);
                    i += 34;
                    int i11 = i7;
                    i7++;
                    this.rowItemIds[i11] = -1;
                }
                if (z) {
                    pasteImage(wTBitmapCreateBlankBitmap, 0, i + 7, new StringBuffer().append(i10).append("i").toString(), 255, 255, 0);
                } else {
                    pasteImage(wTBitmapCreateBlankBitmap, 0, i + 7, new StringBuffer().append(i10).append("i").toString(), 120, 120, 120);
                }
                pasteImage(wTBitmapCreateBlankBitmap, -55, i, new StringBuffer().append(i10).append(z ? "s" : "w").toString());
                TFONT tfont = this.font;
                String string = "[0]";
                if (z) {
                    string = new StringBuffer().append("[").append(i9).append("]").toString();
                    tfont = this.fontHL;
                }
                int iMin3 = Math.min(tfont.getStringPixelWidth(string), 128);
                int iMin4 = Math.min(tfont.getTextHeight(string, iMin3 + 5, true), 34);
                wTBitmapCreateBlankBitmap.copyRect(tfont.RenderText(string, null, iMin3, iMin4), 0, 0, 0, iMin3, iMin4, 48 - (iMin3 / 2), (i + (34 / 2)) - (iMin4 / 2), iMin3, iMin4);
                i += 34;
                int i12 = i7;
                i7++;
                this.rowItemIds[i12] = i10;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override // rbay.cControl
    public void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        try {
            super.init(crbay, wt, wTBitmap);
            cBmpSquareStats stats = cControl.getStats("ipane");
            cBmpSquareStats stats2 = cControl.getStats("ipanetop");
            cBmpSquareStats stats3 = cControl.getStats("up");
            cBmpSquareStats stats4 = cControl.getStats("down");
            this.mdInv.addToGameCam(wt.createBlankBitmap(Math.max(Math.max(stats.w, stats2.w), stats3.w + stats4.w), stats.h + stats2.h + Math.max(stats3.h, stats4.h)));
            this.mdInv.calcSizes();
            this.mdInv.setPosition(this.xPos, this.yPos);
            pasteImage(this.mdInv.theBitmap, 0, 0, "ipanetop");
            String str = this.s_header;
            int iMin = Math.min(this.fontHL.getStringPixelWidth(str), stats2.w);
            int iMin2 = Math.min(this.fontHL.getTextHeight(str, iMin + 5, true), stats2.h);
            WTBitmap wTBitmapRenderText = this.fontHL.RenderText(str, null, iMin, iMin2);
            this.mdInv.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, iMin, iMin2, (stats2.w / 2) - (iMin / 2), (0 + (stats2.h / 2)) - (iMin2 / 2), iMin, iMin2);
            wTBitmapRenderText.destroy();
            int i = 0 + stats2.h;
            pasteImage(this.mdInv.theBitmap, 0, i, "ipane");
            this.rects[2].setTo(this.xPos + 0, this.yPos + i, stats.w, stats.h);
            this.bmpInvStrip = createInvStrip();
            this.spInv.init(this.bmpInvStrip, this.mdInv.theBitmap, 34, 0 + 4, i + 4, stats.w - 8, stats.h - 8);
            int i2 = i + stats.h;
            pasteImage(this.mdInv.theBitmap, 0, i2, "up");
            this.rects[0].setTo(this.xPos + 0, this.yPos + i2, stats3.w, stats3.h);
            int i3 = 0 + stats3.w;
            pasteImage(this.mdInv.theBitmap, i3, i2, "down");
            this.rects[1].setTo(this.xPos + i3, this.yPos + i2, stats4.w, stats4.h);
            cBmpSquareStats stats5 = cControl.getStats("tab");
            this.mdTabs.addToGameCam(wt.createBlankBitmap(stats5.w, stats5.h * 6));
            this.mdTabs.calcSizes();
            this.mdTabs.theBitmap.setColor(255, 0, 255);
            this.mdTabs.setPosition(this.xPos - stats5.w, this.yPos);
            int i4 = 0;
            int i5 = stats5.w;
            int i6 = 3;
            do {
                drawTab(i6, false);
                this.rects[i6].setTo(this.xPos - stats5.w, this.yPos + i4, stats5.w, stats5.h);
                i4 += stats5.h;
                i6++;
            } while (i6 <= 8);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // rbay.cControl
    public void delete() {
        super.delete();
        this.font = null;
        this.rects = null;
        this.spInv.delete();
        this.spInv = null;
        this.mdInv.deleteFromGameCam();
        this.mdInv = null;
        this.mdTabs.deleteFromGameCam();
        this.mdTabs = null;
        if (this.bmpInvStrip != null) {
            this.bmpInvStrip.destroy();
        }
        this.bmpInvStrip = null;
    }
}
