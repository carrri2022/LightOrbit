package dark;

import pStats.cDarkItemStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/I_Equip.class */
public class I_Equip extends Item {
    float cargo_res;

    public I_Equip(int i, boolean z) {
        super(i);
        if (z) {
            setData();
        } else {
            this.cargo_res = 0.0f;
        }
    }

    @Override // dark.Item
    public int applyStats() {
        if (this.statsApplied) {
            return 1;
        }
        if (this.stats == null) {
            return -1;
        }
        if (!this.stats.b_valid) {
            return 0;
        }
        this.cargo_res = this.stats.f_resources;
        this.statsApplied = true;
        return 1;
    }

    void setData() {
        this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(this.itemId.id).toString());
    }
}
