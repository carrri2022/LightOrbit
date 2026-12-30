package pStats;

import java.util.StringTokenizer;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/cEquipPlacementStats.class */
public class cEquipPlacementStats extends cStats {
    public static final int G1 = 0;
    public static final int G2 = 1;
    public static final int G3 = 2;
    public static final int G4 = 3;
    public static final int M1 = 4;
    public static final int M2 = 5;
    public static final int M3 = 6;
    public static final int E1 = 7;
    public static final int E2 = 8;
    public static final int E3 = 9;
    public static final int E4 = 10;
    public static final int ENGINE = 11;
    public static final int SHIELD = 12;
    public static final int HULL = 13;
    public static final int ARRSIZE = 14;
    public int[] x;
    public int[] y;
    public int[] h;

    @Override // pStats.cStats
    public void read(config_t config_tVar) {
        this.x = new int[14];
        this.y = new int[14];
        this.h = new int[14];
        String string = null;
        int i = 0;
        do {
            switch (i) {
                case 0:
                    string = config_tVar.getString("g1");
                    break;
                case 1:
                    string = config_tVar.getString("g2");
                    break;
                case 2:
                    string = config_tVar.getString("g3");
                    break;
                case 3:
                    string = config_tVar.getString("g4");
                    break;
                case 4:
                    string = config_tVar.getString("m1");
                    break;
                case 5:
                    string = config_tVar.getString("m2");
                    break;
                case 6:
                    string = config_tVar.getString("m3");
                    break;
                case 7:
                    string = config_tVar.getString("e1");
                    break;
                case 8:
                    string = config_tVar.getString("e2");
                    break;
                case 9:
                    string = config_tVar.getString("e3");
                    break;
                case 10:
                    string = config_tVar.getString("e4");
                    break;
                case 11:
                    string = config_tVar.getString("engine");
                    break;
                case SHIELD /* 12 */:
                    string = config_tVar.getString("shield");
                    break;
                case HULL /* 13 */:
                    string = config_tVar.getString("hull");
                    break;
            }
            this.x[i] = part(string, 1);
            this.y[i] = part(string, 2);
            this.h[i] = part(string, 3);
            i++;
        } while (i < 14);
    }

    private int part(String str, int i) {
        StringTokenizer stringTokenizer = new StringTokenizer(str, ".", false);
        if (stringTokenizer.countTokens() != 3) {
            return -1;
        }
        if (i >= 2) {
            stringTokenizer.nextToken();
        }
        if (i >= 3) {
            stringTokenizer.nextToken();
        }
        return Integer.parseInt(stringTokenizer.nextToken());
    }
}
