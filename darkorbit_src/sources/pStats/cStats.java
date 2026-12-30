package pStats;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/cStats.class */
public abstract class cStats {
    protected String rowName;
    protected config_t fileRef;
    public boolean b_valid;

    void readStats() {
        config_t config;
        if (this.b_valid || this.fileRef == null || this.rowName == null || !this.fileRef.isLoaded() || (config = this.fileRef.getConfig(this.rowName)) == null) {
            return;
        }
        read(config);
        this.b_valid = true;
    }

    abstract void read(config_t config_tVar);

    public void setFileRef(config_t config_tVar) {
        this.fileRef = config_tVar;
    }

    public void setRowName(String str) {
        this.rowName = new String(str);
    }
}
