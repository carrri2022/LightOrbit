package pStats;

import dark.statics;
import java.util.Enumeration;
import java.util.Hashtable;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/cStatsManager.class */
public class cStatsManager implements configLoadEvent {
    private Hashtable files = new Hashtable(5);
    private Hashtable stats = new Hashtable(10);

    public cStats getStatsRef(String str, String str2, String str3) {
        cStats cstats = (cStats) this.stats.get(new StringBuffer().append(str2).append(":").append(str3).toString());
        if (cstats == null) {
            try {
                cstats = (cStats) Class.forName(str).newInstance();
                this.stats.put(new StringBuffer().append(str2).append(":").append(str3).toString(), cstats);
                cstats.setRowName(str3);
                config_t config_tVar = (config_t) this.files.get(str2);
                if (config_tVar == null) {
                    config_tVar = new config_t(statics.parent.Wt, str2, 2, this);
                    this.files.put(str2, config_tVar);
                }
                cstats.setFileRef(config_tVar);
                if (config_tVar.isLoaded()) {
                    cstats.readStats();
                }
            } catch (Exception e) {
                cstats = null;
                e.printStackTrace();
            }
        }
        return cstats;
    }

    public void delete() {
        this.files.clear();
        this.stats.clear();
        this.files = null;
        this.stats = null;
    }

    @Override // pStats.configLoadEvent
    public void notifyConfigLoaded(config_t config_tVar) {
        try {
            Enumeration enumerationElements = this.files.elements();
            boolean z = true;
            while (enumerationElements.hasMoreElements()) {
                z = z && ((config_t) enumerationElements.nextElement()).isLoaded();
            }
            if (z) {
                Enumeration enumerationElements2 = this.stats.elements();
                while (enumerationElements2.hasMoreElements()) {
                    ((cStats) enumerationElements2.nextElement()).readStats();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
