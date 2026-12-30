package dark;

import terrain.TMAPDEF;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTContainer;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTStage;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/statics.class */
public class statics implements WTConstants {
    public static final String s_itemsFile = "items.wdat";
    public static final String s_baybmpsFile = "baybmps.wdat";
    public static final String s_bayconfigFile = "bayconfig.wdat";
    public static boolean bKeypressed;
    public static boolean bKeyChecks;
    static byte[][] masterTileList;
    static int[][] masterHeightmap;
    public static float timingTick;
    public static long currentTime;
    static Script mapScript;
    public static Script darkScript;
    public static Script messageScript;
    public static game parent;
    public static TWTIO io;
    private static char[] table;
    public static String sCookieResponse;
    public static boolean b_eod = false;
    public static int READ_TYPE = 2;
    static int TILESIZE = 50;
    static int MAPWIDTH = 20;
    static int MAPHEIGHT = 20;
    static int MAPAREA = 400;
    static int PATCHSIZE = 15;
    static float MAXHEIGHT = 5.0f;
    static float MINHEIGHT = 0.0f;
    static float faceWidth = 1.0f;
    static final XYZ_Vector gravityAccel = new XYZ_Vector(0.0f, -9.8f, 0.0f);
    static float playHeight = 0.5f;
    static final char[] alpha = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z'};
    static float nextUpgradeDistCheck = 5.0f;
    static int nextGC = 5000;
    public static TMAPDEF amap = null;
    public static boolean bSOUNDSUPPORT = Main.bSOUNDSUPPORT;
    public static boolean bLowBandwidth = Main.bLowBandwidth;
    static int iMaxSounds = 3;
    static int iMaxSparks = 25;
    static float fSparkLife = 1.5f;
    static boolean bEngineLight = true;
    static boolean bExplosionLights = true;
    static int iSparksPerProjectile = 5;
    static int iContrails = 5;
    static boolean bDebris = true;
    public static boolean bAutoSwitchSec = false;
    static boolean bBossChildBonesUpdated = false;
    static int screenX = 640;
    static int screenY = 480;
    static XYZ_Vector mouseWorldPos = new XYZ_Vector();

    public static void end() {
        if (parent != null) {
            parent.end();
        }
        try {
            if (TWTIO.io != null) {
                TWTIO.io.pMain = null;
                io = null;
            }
        } catch (Exception unused) {
        }
        parent = null;
        amap = null;
    }

    public static String intsToString(int[] iArr) {
        try {
            byte[] bArr = new byte[iArr.length * 4];
            for (int i = 0; i < iArr.length; i++) {
                bArr[i * 4] = (byte) ((iArr[i] & (-16777216)) >> 24);
                bArr[(i * 4) + 1] = (byte) ((iArr[i] & 16711680) >> 16);
                bArr[(i * 4) + 2] = (byte) ((iArr[i] & 65280) >> 8);
                bArr[(i * 4) + 3] = (byte) (iArr[i] & 255);
            }
            return bytesToString(bArr);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void deleteCookie(String str) {
        try {
            Main.host.eval(new StringBuffer().append("deleteCookie( \"").append(str).append("\" );").toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static byte[] RunLengthEncode(byte[] bArr) {
        try {
            boolean z = false;
            int i = 0;
            int length = bArr.length * 8;
            int i2 = 0;
            byte[] bArr2 = new byte[length * 4];
            boolean z2 = false;
            for (int i3 = 0; i3 <= length; i3++) {
                int i4 = i3 / 8;
                int i5 = i3 % 8;
                if (i3 < length) {
                    z2 = (bArr[i4] & ((byte) ((int) (Math.pow(2.0d, (double) i5) - 128.0d)))) != 0;
                }
                if (i3 >= length || z2 != z) {
                    do {
                        if (i2 > bArr2.length) {
                            byte[] bArr3 = new byte[i2 * 2];
                            System.arraycopy(bArr2, 0, bArr3, 0, i2);
                            bArr2 = bArr3;
                        }
                        if (i >= 0 && i <= 250) {
                            int i6 = i2;
                            i2++;
                            bArr2[i6] = (byte) (i - 128);
                            i = 0;
                            z = !z;
                        } else if (i > 4000) {
                            i -= 4000;
                            int i7 = i2;
                            i2++;
                            bArr2[i7] = 127;
                        } else if (i > 2000) {
                            i -= 2000;
                            int i8 = i2;
                            i2++;
                            bArr2[i8] = 126;
                        } else if (i > 1000) {
                            i -= 1000;
                            int i9 = i2;
                            i2++;
                            bArr2[i9] = 125;
                        } else if (i > 500) {
                            i -= 500;
                            int i10 = i2;
                            i2++;
                            bArr2[i10] = 124;
                        } else {
                            i -= 250;
                            int i11 = i2;
                            i2++;
                            bArr2[i11] = 123;
                        }
                    } while (i > 0);
                    i = 1;
                } else {
                    i++;
                }
            }
            byte[] bArr4 = new byte[i2];
            System.arraycopy(bArr2, 0, bArr4, 0, i2);
            return bArr4;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static int[] stringToInts(String str) {
        try {
            byte[] bArrStringToBytes = stringToBytes(str);
            int[] iArr = new int[bArrStringToBytes.length / 4];
            for (int i = 0; i < iArr.length; i++) {
                iArr[i] = 0;
                int i2 = i;
                iArr[i2] = iArr[i2] | (bArrStringToBytes[i * 4] << 24);
                int i3 = i;
                iArr[i3] = iArr[i3] | (bArrStringToBytes[(i * 4) + 1] << 16);
                int i4 = i;
                iArr[i4] = iArr[i4] | (bArrStringToBytes[(i * 4) + 2] << 8);
                int i5 = i;
                iArr[i5] = iArr[i5] | bArrStringToBytes[(i * 4) + 3];
            }
            return iArr;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void launchWebPage(String str) {
        try {
            parent.Wt.restoreResolution();
            Main.isFullScreen = false;
            new TPAGELAUNCHER(Main.host, str).start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void setCookie(String str, String str2) {
        try {
            Main.host.eval(new StringBuffer().append("setCookie( \"").append(str).append("\", \"").append(str2).append("\" );").toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getCookie(String str) {
        try {
            sCookieResponse = null;
            Main.host.eval(new StringBuffer().append("getCookie( \"").append(str).append("\" );").toString());
            return sCookieResponse;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static Item newItem(int i) {
        return newItem(i, false);
    }

    public static Item newItem(int i, boolean z) {
        switch (i / 100) {
            case 1:
            case 2:
            case 3:
            case 7:
                return new I_Weapon(i);
            case 4:
                return new I_Shield(i, z);
            case 5:
                return new I_Engine(i, z);
            case 6:
                return new I_Hull(i, z);
            case 8:
                return new I_Equip(i, z);
            default:
                return null;
        }
    }

    private static int decode(char c) {
        if (c >= 'a' && c <= 'z') {
            return c - 'a';
        }
        if (c >= 'A' && c <= 'Z') {
            return (c - 'A') + 26;
        }
        if (c >= '0' && c <= '9') {
            return (c - '0') + 52;
        }
        if (c == '_') {
            return 62;
        }
        return c == '-' ? 63 : -1;
    }

    public static byte[] stringToBytes(String str) {
        try {
            int length = str.length();
            byte[] bArr = new byte[str.length() * 2];
            char[] cArr = new char[str.length()];
            str.getChars(0, str.length(), cArr, 0);
            int i = 0;
            int i2 = 0;
            int i3 = 0;
            int i4 = 0;
            int iDecode = 0;
            while (true) {
                if (i2 <= 0 && i4 >= length) {
                    break;
                }
                while (true) {
                    if (i2 >= 8) {
                        break;
                    }
                    if (i4 >= cArr.length) {
                        iDecode = 0;
                        break;
                    }
                    int i5 = i4;
                    i4++;
                    iDecode = decode(cArr[i5]);
                    if (iDecode < 0) {
                        break;
                    }
                    i |= iDecode << i2;
                    i2 += 6;
                }
                if (iDecode < 0) {
                    break;
                }
                int i6 = i3;
                i3++;
                bArr[i6] = (byte) (i & 255);
                i >>= 8;
                i2 -= 8;
            }
            int i7 = i3 - 1;
            byte[] bArr2 = new byte[i7];
            System.arraycopy(bArr, 0, bArr2, 0, i7);
            return bArr2;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static final void CleanGroup(WTGroup wTGroup) {
        WTGroup childByIndex;
        if (wTGroup == null) {
            return;
        }
        wTGroup.setUserData("");
        wTGroup.detach();
        while (wTGroup.getChildCount() > 0 && (childByIndex = wTGroup.getChildByIndex(0)) != null) {
            childByIndex.setUserData("");
            switch (childByIndex.getObjectType()) {
                case 54:
                    wTGroup.removeObject(childByIndex);
                    CleanGroup(childByIndex);
                    break;
                case 86:
                    wTGroup.removeObject((WTCamera) childByIndex);
                    break;
                case 150:
                    wTGroup.removeObject((WTLight) childByIndex);
                    break;
                case 262198:
                    wTGroup.removeObject((WTActor) childByIndex);
                    break;
                default:
                    wTGroup.removeObject((WTContainer) childByIndex);
                    break;
            }
        }
    }

    public static String bytesToString(byte[] bArr) {
        try {
            char[] cArr = new char[bArr.length * 2];
            if (table == null) {
                table = new char[64];
                int i = 0;
                char c = 'a';
                while (c <= 'z') {
                    table[i] = c;
                    c = (char) (c + 1);
                    i++;
                }
                char c2 = 'A';
                while (c2 <= 'Z') {
                    table[i] = c2;
                    c2 = (char) (c2 + 1);
                    i++;
                }
                char c3 = '0';
                while (c3 <= '9') {
                    table[i] = c3;
                    c3 = (char) (c3 + 1);
                    i++;
                }
                int i2 = i;
                int i3 = i + 1;
                table[i2] = '_';
                int i4 = i3 + 1;
                table[i3] = '-';
                if (i4 != 64) {
                    alert("Ouch");
                }
            }
            int i5 = 0;
            int i6 = 0;
            int i7 = 0;
            int i8 = 0;
            while (true) {
                if (i8 <= 0 && i5 >= bArr.length) {
                    String str = new String(cArr);
                    return str.substring(0, str.indexOf(0));
                }
                if (i8 < 6 && i5 < bArr.length) {
                    int i9 = i5;
                    i5++;
                    i7 |= bArr[i9] << i8;
                    i8 += 8;
                }
                int i10 = i6;
                i6++;
                cArr[i10] = table[i7 & 63];
                i7 >>= 6;
                i8 -= 6;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static byte[] RunLengthDecode(byte[] bArr) {
        try {
            int length = bArr.length;
            byte[] bArr2 = new byte[length * 5];
            boolean z = false;
            for (int i = 0; i < length; i++) {
                if (bArr[i] <= 0 || bArr[i] >= 251) {
                    switch (bArr[i]) {
                        case 251:
                            z = !z;
                            break;
                    }
                } else {
                    byte b = bArr[i];
                }
                if (0 > bArr2.length) {
                    byte[] bArr3 = new byte[0 * 2];
                    System.arraycopy(bArr2, 0, bArr3, 0, 0);
                    bArr2 = bArr3;
                }
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void alert(String str) {
        try {
            parent.Wt.restoreResolution();
            Main.host.eval(new StringBuffer().append("alert(\"").append(str).append("\");").toString());
        } catch (Exception unused) {
        }
    }

    public static final void RemoveGroupFromWorld(WTContainer wTContainer) {
        if (wTContainer == null) {
            return;
        }
        WTGroup owner = wTContainer.getOwner();
        if (owner != null) {
            if (owner.getObjectType() == 54) {
                owner.removeObject(wTContainer);
            } else if (owner.getObjectType() == 8194) {
                ((WTStage) owner).removeObject(wTContainer);
            }
        }
    }
}
