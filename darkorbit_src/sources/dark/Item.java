package dark;

import pStats.cDarkItemStats;
import wildtangent.webdriver.WTAudioClip;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/Item.class */
public abstract class Item {
    cDarkItemStats stats;
    boolean statsApplied;
    public Item p_next;
    public Item p_prev;
    public itemInfo itemId;
    WTAudioClip currentSound;

    public Item(int i) {
        this.itemId = new itemInfo(i);
    }

    public abstract int applyStats();

    public void delete() {
        this.p_next = null;
        this.p_prev = null;
        this.itemId = null;
        this.currentSound = null;
    }
}
