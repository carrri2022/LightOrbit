package dark;

import java.util.StringTokenizer;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TFONT.class */
public class TFONT {
    public String FontName;
    public int[] a_fontData = new int[256];
    public int[] a_fontSize = new int[256];
    public int fontSize;
    public WT pWt;
    public WTBitmap fontSource;
    private boolean loaded;
    private Script fntScript;

    public int getTextHeight(String str, int i) {
        return getTextHeight(str, i, false);
    }

    public int getTextHeight(String str, int i, boolean z) {
        int i2 = 0;
        int i3 = 0;
        StringBuffer stringBuffer = new StringBuffer();
        StringTokenizer stringTokenizer = new StringTokenizer(str, " ", true);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            int i4 = 0;
            boolean z2 = false;
            int length = 0;
            while (length < strNextToken.length()) {
                if (length + 1 < strNextToken.length() && strNextToken.charAt(length) == '\\') {
                    switch (strNextToken.charAt(length + 1)) {
                        case 'N':
                        case 'n':
                            z2 = true;
                            strNextToken = strNextToken.substring(0, length);
                            length = strNextToken.length();
                            break;
                        case 'P':
                        case 'p':
                            length += 2;
                            break;
                        case '\\':
                            length++;
                        default:
                            i4 += (this.a_fontSize[strNextToken.charAt(length)] & 65535) + 1;
                            break;
                    }
                } else {
                    i4 += (this.a_fontSize[strNextToken.charAt(length)] & 65535) + 1;
                }
                length++;
            }
            if (i2 + i4 >= i - 1) {
                i3++;
                int i5 = 0;
                while (strNextToken.indexOf(" ") == 0) {
                    strNextToken = strNextToken.substring(1);
                }
                int length2 = 0;
                while (length2 < strNextToken.length()) {
                    if (length2 + 1 < strNextToken.length() && strNextToken.charAt(length2) == '\\') {
                        switch (strNextToken.charAt(length2 + 1)) {
                            case 'N':
                            case 'n':
                                z2 = true;
                                strNextToken = strNextToken.substring(0, length2);
                                length2 = strNextToken.length();
                                break;
                            case 'P':
                            case 'p':
                                length2 += 2;
                                break;
                            case '\\':
                                length2++;
                            default:
                                i5 += (this.a_fontSize[strNextToken.charAt(length2)] & 65535) + 1;
                                break;
                        }
                    } else {
                        i5 += (this.a_fontSize[strNextToken.charAt(length2)] & 65535) + 1;
                    }
                    length2++;
                }
                i2 = i5;
                stringBuffer = new StringBuffer();
                stringBuffer.setLength(0);
                stringBuffer.append(strNextToken);
            } else {
                if (i2 == 0) {
                    while (strNextToken.indexOf(" ") == 0) {
                        strNextToken = strNextToken.substring(1);
                    }
                }
                i2 += i4;
                stringBuffer.append(strNextToken);
            }
            if (z2) {
                i3++;
                stringBuffer = new StringBuffer();
                stringBuffer.setLength(0);
                i2 = 0;
            }
        }
        int i6 = i3 + 1;
        return z ? i6 * this.fontSize : i6;
    }

    public void onLoadComplete() {
        int iCharAt;
        try {
            this.FontName = this.fntScript.getScriptSetting("/name");
            this.fontSource = this.pWt.createBitmap(this.fntScript.getScriptSetting("/image"), statics.READ_TYPE);
            this.fontSize = Integer.parseInt(this.fntScript.getScriptSetting("/leading"));
            int i = Integer.parseInt(this.fntScript.getScriptSetting("/space/x1"));
            int i2 = Integer.parseInt(this.fntScript.getScriptSetting("/space/x2"));
            int i3 = Integer.parseInt(this.fntScript.getScriptSetting("/space/y1"));
            int i4 = i2 - i;
            int i5 = Integer.parseInt(this.fntScript.getScriptSetting("/space/y2")) - i3;
            int i6 = (i3 << 16) | i;
            int i7 = (i5 << 16) | i4;
            for (int length = this.a_fontData.length - 1; length >= 0; length--) {
                this.a_fontData[length] = i6;
                this.a_fontSize[length] = i7;
            }
            int scriptChildCount = this.fntScript.getScriptChildCount("/image");
            for (int i8 = 0; i8 < scriptChildCount; i8++) {
                String string = new StringBuffer().append("/image/cut").append(i8).toString();
                int i9 = Integer.parseInt(this.fntScript.getScriptSetting(new StringBuffer().append(string).append("/x1").toString()));
                int i10 = Integer.parseInt(this.fntScript.getScriptSetting(new StringBuffer().append(string).append("/y1").toString()));
                int i11 = Integer.parseInt(this.fntScript.getScriptSetting(new StringBuffer().append(string).append("/width").toString()));
                int i12 = Integer.parseInt(this.fntScript.getScriptSetting(new StringBuffer().append(string).append("/height").toString()));
                String scriptSetting = this.fntScript.getScriptSetting(new StringBuffer().append(string).append("/name").toString());
                if (scriptSetting.length() == 1) {
                    iCharAt = scriptSetting.charAt(0);
                } else {
                    iCharAt = scriptSetting.equals("singlequote") ? 39 : -1;
                    if (scriptSetting.equals("doublequote")) {
                        iCharAt = 34;
                    }
                }
                if (iCharAt > -1 && iCharAt < this.a_fontData.length) {
                    this.a_fontData[iCharAt] = (i10 << 16) | i9;
                    this.a_fontSize[iCharAt] = (i12 << 16) | i11;
                }
            }
            this.loaded = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public TFONT(WT wt, String str) {
        this.pWt = wt;
        if (!str.equals("medium")) {
            this.fntScript = new Script();
            this.fntScript.addScriptFile(this.pWt, str);
            return;
        }
        this.FontName = new String("medium");
        this.fontSize = 16;
        this.fontSource = wt.createBitmap("art/font_00_a.wpg", statics.READ_TYPE);
        for (int length = this.a_fontData.length - 1; length >= 0; length--) {
            this.a_fontData[length] = 285572907;
        }
        this.a_fontData[65] = 285737219;
        this.a_fontData[66] = 285671696;
        this.a_fontData[67] = 285737244;
        this.a_fontData[68] = 285737257;
        this.a_fontData[69] = 285606199;
        this.a_fontData[70] = 285606212;
        this.a_fontData[71] = 285802832;
        this.a_fontData[72] = 285671774;
        this.a_fontData[73] = 285540717;
        this.a_fontData[74] = 285606264;
        this.a_fontData[75] = 285671813;
        this.a_fontData[76] = 285606292;
        this.a_fontData[77] = 285737375;
        this.a_fontData[78] = 285676291;
        this.a_fontData[79] = 285807375;
        this.a_fontData[80] = 285610782;
        this.a_fontData[81] = 285807401;
        this.a_fontData[82] = 285741879;
        this.a_fontData[83] = 285676356;
        this.a_fontData[84] = 285807440;
        this.a_fontData[85] = 285741917;
        this.a_fontData[86] = 285741931;
        this.a_fontData[87] = 286004086;
        this.a_fontData[88] = 285741956;
        this.a_fontData[89] = 285741970;
        this.a_fontData[90] = 285676447;
        this.a_fontData[97] = 285615363;
        this.a_fontData[98] = 285680912;
        this.a_fontData[99] = 285615389;
        this.a_fontData[100] = 285680938;
        this.a_fontData[101] = 285680951;
        this.a_fontData[102] = 285549893;
        this.a_fontData[103] = 285680977;
        this.a_fontData[104] = 285680990;
        this.a_fontData[105] = 285353326;
        this.a_fontData[106] = 285484409;
        this.a_fontData[107] = 285681029;
        this.a_fontData[108] = 285353365;
        this.a_fontData[109] = 285877661;
        this.a_fontData[110] = 285685507;
        this.a_fontData[111] = 285685520;
        this.a_fontData[112] = 285685533;
        this.a_fontData[113] = 285685546;
        this.a_fontData[114] = 285554488;
        this.a_fontData[115] = 285620037;
        this.a_fontData[116] = 285554514;
        this.a_fontData[117] = 285685598;
        this.a_fontData[118] = 285685612;
        this.a_fontData[119] = 285882231;
        this.a_fontData[120] = 285685637;
        this.a_fontData[121] = 285685651;
        this.a_fontData[122] = 285620128;
        this.a_fontData[49] = 285559044;
        this.a_fontData[50] = 285690128;
        this.a_fontData[51] = 285690141;
        this.a_fontData[52] = 285690154;
        this.a_fontData[53] = 285690167;
        this.a_fontData[54] = 285690180;
        this.a_fontData[55] = 285690193;
        this.a_fontData[56] = 285690206;
        this.a_fontData[57] = 285690219;
        this.a_fontData[48] = 285690232;
        this.a_fontData[33] = 285362567;
        this.a_fontData[64] = 285952400;
        this.a_fontData[35] = 285821342;
        this.a_fontData[36] = 285694723;
        this.a_fontData[37] = 286087949;
        this.a_fontData[94] = 285825820;
        this.a_fontData[38] = 285891369;
        this.a_fontData[42] = 285694775;
        this.a_fontData[40] = 285498181;
        this.a_fontData[41] = 285498194;
        this.a_fontData[95] = 285694814;
        this.a_fontData[45] = 285498220;
        this.a_fontData[61] = 285760376;
        this.a_fontData[43] = 285760389;
        this.a_fontData[44] = 285498260;
        this.a_fontData[60] = 285694879;
        this.a_fontData[46] = 285371653;
        this.a_fontData[62] = 285699344;
        this.a_fontData[47] = 285633821;
        this.a_fontData[63] = 285633834;
        this.a_fontData[59] = 285502776;
        this.a_fontData[58] = 285371718;
        this.a_fontData[39] = 285437267;
        this.a_fontData[34] = 285568351;
        this.a_fontData[91] = 285502828;
        this.a_fontData[93] = 285502841;
        this.a_fontData[123] = 285633925;
        this.a_fontData[125] = 285633939;
        this.a_fontData[124] = 285371810;
        this.a_fontData[92] = 285572868;
        this.a_fontData[96] = 285507345;
        this.a_fontData[126] = 285703964;
        for (int length2 = this.a_fontData.length - 1; length2 >= 0; length2--) {
            int i = this.a_fontData[length2];
            this.a_fontSize[length2] = ((i >> 24) << 16) | ((i >> 16) & 255);
            this.a_fontData[length2] = (((i >> 8) & 255) << 16) | (i & 255);
        }
        this.loaded = true;
    }

    public int getCharPixelHeight(char c) {
        return this.a_fontSize[c] >> 16;
    }

    public boolean isLoaded() {
        try {
            if (this.fntScript != null && this.fntScript.isLoaded()) {
                onLoadComplete();
                this.fntScript = null;
            }
            if (!this.loaded || this.fontSource == null) {
                return false;
            }
            return this.fontSource.isLoaded();
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public int getCharPixelWidth(char c) {
        return (this.a_fontSize[c] & 65535) + 1;
    }

    public int getStringPixelWidth(String str) {
        char c;
        char cCharAt;
        int charPixelWidth = getCharPixelWidth(' ');
        int iMax = charPixelWidth;
        int length = str.length();
        int i = 0;
        while (i < length) {
            char cCharAt2 = str.charAt(i);
            while (true) {
                c = cCharAt2;
                if (c == '\\' && i + 1 < length && ((cCharAt = str.charAt(i + 1)) == 'n' || cCharAt == 'N' || cCharAt == 'p' || cCharAt == 'P')) {
                    iMax = Math.max(charPixelWidth, iMax);
                    charPixelWidth = 5;
                    i += 2;
                    if (i < length) {
                        cCharAt2 = str.charAt(i);
                    }
                }
            }
            charPixelWidth += getCharPixelWidth(c);
            i++;
        }
        return Math.max(charPixelWidth, iMax);
    }

    public WTBitmap alphaText(String str, int i, int i2, int i3, int i4, int i5) {
        WTBitmap wTBitmapCreateBlankBitmap = this.pWt.createBlankBitmap(i4, i5);
        wTBitmapCreateBlankBitmap.setColor(i, i2, i3);
        WTBitmap wTBitmapRenderText = RenderText(str, null, i4, i5);
        wTBitmapRenderText.unsetColorKey();
        wTBitmapCreateBlankBitmap.setTextureOpacityMask(wTBitmapRenderText);
        return wTBitmapCreateBlankBitmap;
    }

    public int getFittedChars(String str, int i, int i2) {
        int length = 0;
        int i3 = 0;
        int i4 = 0;
        StringTokenizer stringTokenizer = new StringTokenizer(str, " ", true);
        while (true) {
            if (stringTokenizer.hasMoreTokens()) {
                boolean z = false;
                String strNextToken = stringTokenizer.nextToken();
                int i5 = 0;
                for (int i6 = 0; i6 < strNextToken.length(); i6++) {
                    if (i6 + 1 < strNextToken.length() && strNextToken.charAt(i6) == '\\') {
                        switch (strNextToken.charAt(i6 + 1)) {
                            case 'N':
                            case 'n':
                                length++;
                                z = true;
                                break;
                            case 'P':
                            case 'p':
                                return length + 2;
                            default:
                                length++;
                                i5 += (this.a_fontSize[strNextToken.charAt(i6)] & 65535) + 1;
                                break;
                        }
                    } else {
                        length++;
                        i5 += (this.a_fontSize[strNextToken.charAt(i6)] & 65535) + 1;
                    }
                }
                if (i3 + i5 >= i - 1) {
                    i4 += this.fontSize;
                    if (i4 + this.fontSize > i2) {
                        length -= strNextToken.length();
                    } else {
                        int i7 = 0;
                        while (strNextToken.indexOf(" ") == 0) {
                            strNextToken = strNextToken.substring(1);
                        }
                        int length2 = 0;
                        while (length2 < strNextToken.length()) {
                            if (length2 + 1 < strNextToken.length() && strNextToken.charAt(length2) == '\\') {
                                switch (strNextToken.charAt(length2 + 1)) {
                                    case 'N':
                                    case 'n':
                                        z = true;
                                        strNextToken = strNextToken.substring(0, length2);
                                        length2 = strNextToken.length();
                                        break;
                                    case 'P':
                                    case 'p':
                                        i4 = i2;
                                        break;
                                    case '\\':
                                        length2++;
                                    default:
                                        i7 += (this.a_fontSize[strNextToken.charAt(length2)] & 65535) + 1;
                                        break;
                                }
                            } else {
                                i7 += (this.a_fontSize[strNextToken.charAt(length2)] & 65535) + 1;
                            }
                            length2++;
                        }
                        i3 = i7;
                    }
                } else {
                    if (i3 == 0) {
                        while (strNextToken.indexOf(" ") == 0) {
                            strNextToken = strNextToken.substring(1);
                        }
                    }
                    i3 += i5;
                }
                if (z) {
                    i4 += this.fontSize;
                    i3 = 0;
                }
            }
        }
        return length;
    }

    public void delete() {
        this.fontSource.destroy();
        this.fontSource = null;
        this.pWt = null;
    }

    /* JADX WARN: Removed duplicated region for block: B:102:0x0373 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:74:0x035b A[Catch: Exception -> 0x036c, LOOP:5: B:75:0x0364->B:74:0x035b, LOOP_END, TryCatch #0 {Exception -> 0x036c, blocks: (B:5:0x002c, B:54:0x026c, B:7:0x0061, B:20:0x011a, B:8:0x0074, B:10:0x0080, B:12:0x008c, B:13:0x0095, B:14:0x00c8, B:19:0x0117, B:15:0x00df, B:16:0x00e5, B:17:0x00e8, B:18:0x0101, B:22:0x0124, B:24:0x012f, B:26:0x0144, B:25:0x013c, B:41:0x01fa, B:29:0x0154, B:31:0x0160, B:33:0x016c, B:34:0x0175, B:35:0x01a8, B:40:0x01f7, B:36:0x01bf, B:37:0x01c5, B:38:0x01c8, B:39:0x01e1, B:43:0x0204, B:53:0x0250, B:48:0x0232, B:47:0x022a, B:50:0x023c, B:56:0x0275, B:57:0x028b, B:58:0x02a2, B:60:0x02b2, B:62:0x02bc, B:66:0x02d3, B:68:0x02dd, B:69:0x02e6, B:72:0x0343, B:74:0x035b, B:6:0x0051), top: B:82:0x0029 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public wildtangent.webdriver.WTBitmap RenderText(java.lang.String r13, wildtangent.webdriver.WTBitmap r14, int r15, int r16) {
        /*
            Method dump skipped, instruction units count: 886
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.TFONT.RenderText(java.lang.String, wildtangent.webdriver.WTBitmap, int, int):wildtangent.webdriver.WTBitmap");
    }

    public WTBitmap copyText(WTBitmap wTBitmap, String str, int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        wTBitmap.copyRect(alphaText(str, i5, i6, i7, i3, i4), 0, 0, 0, i3, i4, i, i2, i3, i4);
        return wTBitmap;
    }
}
