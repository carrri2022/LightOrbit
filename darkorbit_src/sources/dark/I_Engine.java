package dark;

import pStats.cDarkItemStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/I_Engine.class */
public class I_Engine extends Item {
    float e_manaRecharge;
    float e_mana;
    float e_maxMana;
    float e_minVel;
    float e_maxVel;
    float e_turnVel;
    float e_acceleration;
    float e_strafeVel;

    public I_Engine(int i, boolean z) {
        super(i);
        if (z) {
            setData();
            return;
        }
        this.e_manaRecharge = 20.0f;
        this.e_maxMana = 500.0f;
        this.e_mana = 500.0f;
        this.e_minVel = -15.0f;
        this.e_maxVel = 30.0f;
        this.e_turnVel = 275.0f;
        this.e_acceleration = 30.0f;
        this.e_strafeVel = 25.0f;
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
        this.e_manaRecharge = this.stats.f_recharge;
        float f = this.stats.f_energy;
        this.e_mana = f;
        this.e_maxMana = f;
        this.e_minVel = this.stats.f_minvel;
        this.e_maxVel = this.stats.f_maxvel;
        this.e_turnVel = this.stats.f_turnvel;
        this.e_acceleration = this.stats.f_accel;
        this.e_strafeVel = this.stats.f_strafevel;
        this.statsApplied = true;
        return 1;
    }

    void setData() {
        this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(this.itemId.id).toString());
    }

    public void recharge() {
        if (this.e_manaRecharge == 0.0f) {
            return;
        }
        this.e_mana += this.e_manaRecharge * statics.timingTick;
        if (this.e_mana > this.e_maxMana) {
            this.e_mana = this.e_maxMana;
        }
    }
}
