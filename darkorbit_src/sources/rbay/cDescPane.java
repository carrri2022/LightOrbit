package rbay;

import dark.TFONT;
import dark.TMOBILEDROP;
import dark.rect;
import dark.statics;
import pStats.cBmpSquareStats;
import pStats.cDarkItemStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cDescPane.class */
public class cDescPane extends cControl {
    private boolean[] ishighlighted;
    private rect[] rects;
    private static final int B_SCROLLUP = 0;
    private static final int B_SCROLLDOWN = 1;
    private static final int B_PANE = 2;
    private static final int B_NUMRECTS = 3;
    private cRScrollPane spPane;
    private TMOBILEDROP mdPane;
    private WTBitmap bmpPane;
    private cBmpSquareStats dpane;
    private int currentItemID;
    private int currentItemQuant;
    private String s_buildcost;
    private String s_reccost;
    private String s_perpiece;
    private String s_cantform;
    private String s_damage;
    private String s_delay;
    private String s_energy;
    private String s_dmgsec;
    private String s_ensec;
    private String s_quantity;
    private String s_hp;
    private String s_rechargerate;
    private String s_enginecap;
    private String s_speed;
    private String s_turnrate;
    private String s_cargocap;
    private String s_performance;
    private String s_podcap;

    @Override // rbay.cControl
    void redraw() {
        try {
            if (this.bmpPane != null) {
                this.bmpPane.destroy();
            }
            this.bmpPane = createPane();
            this.spPane.changeSourceBitmap(this.bmpPane);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:7:0x011b, code lost:
    
        r8 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:8:0x011c, code lost:
    
        r8.printStackTrace();
     */
    /* JADX WARN: Code restructure failed: missing block: B:9:0x0120, code lost:
    
        return;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    cDescPane(int r6, int r7) {
        /*
            Method dump skipped, instruction units count: 289
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: rbay.cDescPane.<init>(int, int):void");
    }

    private WTBitmap createPane() {
        try {
            int iGetSelectedID = this.pBay.GetSelectedID();
            int iGetSelectedQuant = this.pBay.GetSelectedQuant();
            cDarkItemStats cdarkitemstats = null;
            if (iGetSelectedID > 0) {
                cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(iGetSelectedID).toString());
                if (!cdarkitemstats.b_valid) {
                    return null;
                }
            }
            if (cdarkitemstats == null) {
                this.currentItemQuant = 0;
                this.currentItemID = 0;
                return this.Wt.createBlankBitmap(20, 20);
            }
            this.currentItemID = iGetSelectedID;
            this.currentItemQuant = iGetSelectedQuant;
            WTBitmap[] wTBitmapArr = new WTBitmap[8];
            TFONT tfont = statics.parent.common.fntBlues[0];
            int i = (int) this.rects[2].x2;
            String str = cdarkitemstats.s_name;
            int iMax = Math.max(tfont.getStringPixelWidth(str) + 6, i);
            int textHeight = tfont.getTextHeight(str, iMax, true) + 5;
            int i2 = 0 + textHeight;
            int i3 = 0 + 1;
            wTBitmapArr[0] = tfont.RenderText(str, null, iMax, textHeight);
            TFONT tfont2 = statics.parent.common.fntBlues[0];
            String string = cdarkitemstats.id != 103 ? new StringBuffer().append(this.s_buildcost).append(cdarkitemstats.i_cost).append(iGetSelectedQuant > 1 ? this.s_perpiece : "").append(this.s_reccost).append(cdarkitemstats.i_cost / 2).append(iGetSelectedQuant > 1 ? this.s_perpiece : "").toString() : this.s_cantform;
            int textHeight2 = tfont2.getTextHeight(string, iMax, true) + 5;
            int i4 = i2 + textHeight2;
            int i5 = i3 + 1;
            wTBitmapArr[i3] = tfont2.RenderText(string, null, iMax, textHeight2);
            TFONT tfont3 = statics.parent.common.fntSmall;
            switch (cdarkitemstats.id / 100) {
                case 1:
                    if (cdarkitemstats.f_del > 0.0f) {
                        String string2 = new StringBuffer().append(this.s_damage).append(cdarkitemstats.i_dmg).toString();
                        int textHeight3 = tfont3.getTextHeight(string2, iMax / 3, true) + 3;
                        int i6 = i4 + textHeight3;
                        int i7 = i5 + 1;
                        wTBitmapArr[i5] = tfont3.RenderText(string2, null, iMax / 3, textHeight3);
                        String string3 = new StringBuffer().append(this.s_delay).append(cdarkitemstats.f_del / 1000.0f).toString();
                        int textHeight4 = tfont3.getTextHeight(string3, iMax / 3, true) + 3;
                        int i8 = i6 + textHeight4;
                        int i9 = i7 + 1;
                        wTBitmapArr[i7] = tfont3.RenderText(string3, null, iMax / 3, textHeight4);
                        String string4 = new StringBuffer().append(this.s_energy).append(cdarkitemstats.f_energy).toString();
                        int textHeight5 = tfont3.getTextHeight(string4, iMax / 3, true) + 3;
                        i4 = i8 + textHeight5;
                        i5 = i9 + 1;
                        wTBitmapArr[i9] = tfont3.RenderText(string4, null, iMax / 3, textHeight5);
                    } else {
                        String string5 = new StringBuffer().append(this.s_dmgsec).append(cdarkitemstats.i_dmg).toString();
                        int textHeight6 = tfont3.getTextHeight(string5, iMax / 2, true) + 3;
                        int i10 = i4 + textHeight6;
                        int i11 = i5 + 1;
                        wTBitmapArr[i5] = tfont3.RenderText(string5, null, iMax / 2, textHeight6);
                        String string6 = new StringBuffer().append(this.s_ensec).append(cdarkitemstats.f_energy).toString();
                        int textHeight7 = tfont3.getTextHeight(string6, iMax / 2, true) + 3;
                        i4 = i10 + textHeight7;
                        i5 = i11 + 1;
                        wTBitmapArr[i11] = tfont3.RenderText(string6, null, iMax / 2, textHeight7);
                    }
                    break;
                case 2:
                    String string7 = new StringBuffer().append(this.s_damage).append(cdarkitemstats.i_dmg).toString();
                    int textHeight8 = tfont3.getTextHeight(string7, iMax / 3, true) + 3;
                    int i12 = i4 + textHeight8;
                    int i13 = i5 + 1;
                    wTBitmapArr[i5] = tfont3.RenderText(string7, null, iMax / 3, textHeight8);
                    String string8 = new StringBuffer().append(this.s_delay).append(cdarkitemstats.f_del / 1000.0f).toString();
                    int textHeight9 = tfont3.getTextHeight(string8, iMax / 3, true) + 3;
                    int i14 = i12 + textHeight9;
                    int i15 = i13 + 1;
                    wTBitmapArr[i13] = tfont3.RenderText(string8, null, iMax / 3, textHeight9);
                    String string9 = new StringBuffer().append(this.s_quantity).append(iGetSelectedQuant).toString();
                    int textHeight10 = tfont3.getTextHeight(string9, iMax / 3, true) + 3;
                    i4 = i14 + textHeight10;
                    i5 = i15 + 1;
                    wTBitmapArr[i15] = tfont3.RenderText(string9, null, iMax / 3, textHeight10);
                    break;
                case 4:
                    String string10 = new StringBuffer().append(this.s_hp).append((int) cdarkitemstats.f_hp).toString();
                    int textHeight11 = tfont3.getTextHeight(string10, iMax / 2, true) + 3;
                    int i16 = i4 + textHeight11;
                    int i17 = i5 + 1;
                    wTBitmapArr[i5] = tfont3.RenderText(string10, null, iMax / 2, textHeight11);
                    String string11 = new StringBuffer().append(this.s_rechargerate).append(cdarkitemstats.f_recharge).toString();
                    int textHeight12 = tfont3.getTextHeight(string11, iMax / 2, true) + 3;
                    i4 = i16 + textHeight12;
                    i5 = i17 + 1;
                    wTBitmapArr[i17] = tfont3.RenderText(string11, null, iMax / 2, textHeight12);
                    break;
                case 5:
                    String string12 = new StringBuffer().append(this.s_enginecap).append((int) cdarkitemstats.f_energy).toString();
                    int textHeight13 = tfont3.getTextHeight(string12, iMax / 2, true) + 3;
                    int i18 = i4 + textHeight13;
                    int i19 = i5 + 1;
                    wTBitmapArr[i5] = tfont3.RenderText(string12, null, iMax / 2, textHeight13);
                    String string13 = new StringBuffer().append(this.s_rechargerate).append(cdarkitemstats.f_recharge).toString();
                    int textHeight14 = tfont3.getTextHeight(string13, iMax / 2, true) + 3;
                    int i20 = i18 + textHeight14;
                    int i21 = i19 + 1;
                    wTBitmapArr[i19] = tfont3.RenderText(string13, null, iMax / 2, textHeight14);
                    String string14 = new StringBuffer().append(this.s_speed).append((int) cdarkitemstats.f_maxvel).toString();
                    int textHeight15 = tfont3.getTextHeight(string14, iMax / 2, true) + 3;
                    int i22 = i20 + textHeight15;
                    int i23 = i21 + 1;
                    wTBitmapArr[i21] = tfont3.RenderText(string14, null, iMax / 2, textHeight15);
                    String string15 = new StringBuffer().append(this.s_turnrate).append((int) cdarkitemstats.f_turnvel).toString();
                    int textHeight16 = tfont3.getTextHeight(string15, iMax / 2, true) + 3;
                    i4 = i22 + textHeight16;
                    i5 = i23 + 1;
                    wTBitmapArr[i23] = tfont3.RenderText(string15, null, iMax / 2, textHeight16);
                    break;
                case 6:
                    String string16 = new StringBuffer().append(this.s_hp).append((int) cdarkitemstats.f_hp).toString();
                    int textHeight17 = tfont3.getTextHeight(string16, iMax / 3, true) + 3;
                    int i24 = i4 + textHeight17;
                    int i25 = i5 + 1;
                    wTBitmapArr[i5] = tfont3.RenderText(string16, null, iMax / 3, textHeight17);
                    String string17 = new StringBuffer().append(this.s_cargocap).append((int) cdarkitemstats.f_resources).toString();
                    int textHeight18 = tfont3.getTextHeight(string17, iMax / 3, true) + 3;
                    int i26 = i24 + textHeight18;
                    int i27 = i25 + 1;
                    wTBitmapArr[i25] = tfont3.RenderText(string17, null, iMax / 3, textHeight18);
                    String string18 = new StringBuffer().append(this.s_performance).append(cdarkitemstats.f_massadjust).toString();
                    int textHeight19 = tfont3.getTextHeight(string18, iMax / 3, true) + 3;
                    i4 = i26 + textHeight19;
                    i5 = i27 + 1;
                    wTBitmapArr[i27] = tfont3.RenderText(string18, null, iMax / 3, textHeight19);
                    break;
                case 8:
                    String string19 = new StringBuffer().append(this.s_podcap).append((int) cdarkitemstats.f_resources).toString();
                    int textHeight20 = tfont3.getTextHeight(string19, iMax, true) + 3;
                    i4 += textHeight20;
                    i5++;
                    wTBitmapArr[i5] = tfont3.RenderText(string19, null, iMax, textHeight20);
                    break;
            }
            TFONT tfont4 = statics.parent.common.fntMedium;
            String str2 = cdarkitemstats.s_desc;
            int textHeight21 = tfont4.getTextHeight(str2, iMax, true) + 5;
            int i28 = i5;
            int i29 = i5 + 1;
            wTBitmapArr[i28] = tfont4.RenderText(str2, null, iMax, textHeight21);
            int i30 = i4 + textHeight21 + 4;
            int height = 0;
            int i31 = 4;
            int i32 = 0;
            for (int i33 = 0; i33 < wTBitmapArr.length; i33++) {
                if (wTBitmapArr[i33] != null) {
                    int width = wTBitmapArr[i33].getWidth();
                    if (i32 + width > iMax) {
                        i31 += height;
                        i32 = 0;
                    }
                    height = wTBitmapArr[i33].getHeight();
                    i32 += width;
                }
            }
            WTBitmap wTBitmapCreateBlankBitmap = this.Wt.createBlankBitmap(iMax, i31 + height);
            int height2 = 0;
            int i34 = 4;
            int i35 = 0;
            for (int i36 = 0; i36 < wTBitmapArr.length; i36++) {
                if (wTBitmapArr[i36] != null) {
                    int width2 = wTBitmapArr[i36].getWidth();
                    if (i35 + width2 > iMax) {
                        i34 += height2;
                        i35 = 0;
                    }
                    height2 = wTBitmapArr[i36].getHeight();
                    wTBitmapCreateBlankBitmap.copyRect(wTBitmapArr[i36], 0, 0, 0, width2, height2, i35, i34, width2, height2);
                    i35 += width2;
                }
            }
            return wTBitmapCreateBlankBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override // rbay.cControl
    boolean update() {
        try {
            if (this.pBay.GetSelectedID() != this.currentItemID || this.pBay.GetSelectedQuant() != this.currentItemQuant) {
                redraw();
            }
            int i = 0;
            do {
                switch (i) {
                    case 0:
                        if (!this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY)) {
                            if (!this.ishighlighted[i]) {
                                pasteImage(this.mdPane.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "tuphl");
                            }
                            this.ishighlighted[i] = true;
                        } else {
                            if (this.ishighlighted[i]) {
                                pasteImage(this.mdPane.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "tup");
                            }
                            this.ishighlighted[i] = false;
                        }
                        break;
                    case 1:
                        if (!this.bLMBPressed && this.rects[i].inRect(this.mouseX, this.mouseY)) {
                            if (!this.ishighlighted[i]) {
                                pasteImage(this.mdPane.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "tdownhl");
                            }
                            this.ishighlighted[i] = true;
                        } else {
                            if (this.ishighlighted[i]) {
                                pasteImage(this.mdPane.theBitmap, ((int) this.rects[i].x1) - this.xPos, ((int) this.rects[i].y1) - this.yPos, "tdown");
                            }
                            this.ishighlighted[i] = false;
                        }
                        break;
                }
                i++;
            } while (i < 3);
            if (this.bLMBPressed) {
                int i2 = 0;
                do {
                    if (this.rects[i2].inRect(this.mouseX, this.mouseY)) {
                        switch (i2) {
                            case 0:
                                this.spPane.scrollUp(5);
                                break;
                            case 1:
                                this.spPane.scrollDown(5);
                                break;
                        }
                    }
                    i2++;
                } while (i2 < 3);
            }
            this.spPane.update();
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override // rbay.cControl
    public void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        try {
            super.init(crbay, wt, wTBitmap);
            this.dpane = cControl.getStats("dpane");
            cBmpSquareStats stats = cControl.getStats("tup");
            cBmpSquareStats stats2 = cControl.getStats("tdown");
            int iMax = Math.max(stats.w, stats2.w) + this.dpane.w;
            int iMax2 = Math.max(stats.h + stats2.h, this.dpane.h);
            this.mdPane.addToGameCam(wt.createBlankBitmap(iMax, iMax2));
            this.yPos = (this.pBay.screenY - 145) - iMax2;
            this.mdPane.calcSizes();
            this.mdPane.setPosition(this.xPos, this.yPos);
            pasteImage(this.mdPane.theBitmap, 0, 0, "dpane");
            this.rects[2].setTo(this.xPos + 0 + 4, this.yPos + 0 + 4, this.dpane.w - 8, this.dpane.h - 8);
            this.bmpPane = createPane();
            this.spPane.init(this.bmpPane, this.mdPane.theBitmap, 13, 0 + 4, 0 + 4, this.dpane.w - 8, this.dpane.h - 8);
            int i = 0 + this.dpane.w;
            pasteImage(this.mdPane.theBitmap, i, 0, "tup");
            this.rects[0].setTo(this.xPos + i, this.yPos + 0, stats.w, stats.h);
            int i2 = 0 + stats.h;
            pasteImage(this.mdPane.theBitmap, i, i2, "tdown");
            this.rects[1].setTo(this.xPos + i, this.yPos + i2, stats2.w, stats2.h);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // rbay.cControl
    void delete() {
        super.delete();
        this.mdPane.deleteFromGameCam();
        this.spPane.delete();
        if (this.bmpPane != null) {
            this.bmpPane.destroy();
        }
        this.bmpPane = null;
        this.dpane = null;
    }
}
