package pStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/cDarkItemStats.class */
public class cDarkItemStats extends cStats {
    public int id;
    public int i_GridX;
    public int i_GridY;
    public int i_GridH;
    public int i_R;
    public int i_G;
    public int i_B;
    public int i_cost;
    public int i_dmg;
    public String s_class;
    public String s_icon;
    public String s_model;
    public String s_model2;
    public String s_model3;
    public String s_model4;
    public String s_texture;
    public String s_shotTexture;
    public String s_shotAlpha;
    public String s_sound1;
    public String s_sound2;
    public String s_name;
    public String s_desc;
    public float f_range;
    public float f_energy;
    public float f_del;
    public float f_maxvel;
    public float f_minvel;
    public float f_turnvel;
    public float f_strafevel;
    public float f_accel;
    public float f_recharge;
    public float f_hp;
    public float f_resources;
    public float f_massadjust;
    public float f_flareoffset;

    @Override // pStats.cStats
    void read(config_t config_tVar) {
        try {
            this.id = Integer.parseInt(this.rowName);
        } catch (Exception unused) {
        }
        this.i_GridX = config_tVar.getInt("igridx");
        this.i_GridY = config_tVar.getInt("igridy");
        this.i_GridH = config_tVar.getInt("igridh");
        this.s_icon = config_tVar.getString("icon");
        this.s_model = config_tVar.getString("model");
        this.s_model2 = config_tVar.getString("model2");
        this.s_model3 = config_tVar.getString("model3");
        this.s_model4 = config_tVar.getString("model4");
        this.s_texture = config_tVar.getString("texture");
        this.i_R = config_tVar.getInt("R");
        this.i_G = config_tVar.getInt("G");
        this.i_B = config_tVar.getInt("B");
        this.s_shotTexture = config_tVar.getString("shotTexture");
        this.s_shotAlpha = config_tVar.getString("shotAlpha");
        this.s_sound1 = config_tVar.getString("sound1");
        this.s_sound2 = config_tVar.getString("sound2");
        this.f_flareoffset = config_tVar.getFloat("flareoffset");
        this.i_cost = config_tVar.getInt("cost");
        this.s_name = config_tVar.getString("name");
        this.s_desc = config_tVar.getString("desc");
        this.i_dmg = config_tVar.getInt("dmg");
        this.f_del = config_tVar.getFloat("del");
        this.f_energy = config_tVar.getFloat("energy");
        this.f_range = config_tVar.getFloat("range");
        this.f_maxvel = config_tVar.getFloat("maxvel");
        this.f_minvel = config_tVar.getFloat("minvel");
        this.f_turnvel = config_tVar.getFloat("turnvel");
        this.f_accel = config_tVar.getFloat("accel");
        this.f_strafevel = config_tVar.getFloat("strafevel");
        this.f_recharge = config_tVar.getFloat("recharge");
        this.f_hp = config_tVar.getFloat("hp");
        this.f_resources = config_tVar.getFloat("res");
        this.f_massadjust = config_tVar.getFloat("massadjust");
    }
}
