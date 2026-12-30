package dark;

import pStats.cDarkItemStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/I_Shield.class */
public class I_Shield extends Item {
    float s_shieldHp;
    float s_maxShieldHp;
    float s_shieldRecharge;

    public I_Shield(int i, boolean z) {
        super(i);
        if (z) {
            setData();
            return;
        }
        this.s_shieldRecharge = 0.0f;
        this.s_shieldHp = 0.0f;
        this.s_maxShieldHp = 0.0f;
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
        this.s_shieldRecharge = this.stats.f_recharge;
        float f = this.stats.f_hp;
        this.s_shieldHp = f;
        this.s_maxShieldHp = f;
        this.statsApplied = true;
        return 1;
    }

    void setData() {
        this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(this.itemId.id).toString());
    }

    public void recharge() {
        if (this.s_shieldRecharge == 0.0f) {
            return;
        }
        this.s_shieldHp += this.s_shieldRecharge * statics.timingTick;
        if (this.s_shieldHp > this.s_maxShieldHp) {
            this.s_shieldHp = this.s_maxShieldHp;
        }
    }
}
