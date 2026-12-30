package pStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/cBmpSquareStats.class */
public class cBmpSquareStats extends cStats {
    public int x;
    public int y;
    public int w;
    public int h;

    @Override // pStats.cStats
    void read(config_t config_tVar) {
        this.x = config_tVar.getInt("x");
        this.y = config_tVar.getInt("y");
        this.w = config_tVar.getInt("w");
        this.h = config_tVar.getInt("h");
    }
}
