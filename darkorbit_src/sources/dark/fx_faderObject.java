package dark;

import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_faderObject.class */
public class fx_faderObject extends object {
    int opacity;
    float r;
    boolean koz;
    WTModel model;
    private boolean usesbitmap;

    public fx_faderObject(int i, float f, WTModel wTModel, boolean z) {
        this.opacity = i;
        if (this.opacity > 255) {
            this.opacity = 255;
        }
        if (this.opacity < 0) {
            this.opacity = 0;
        }
        this.r = f;
        this.model = wTModel;
        this.model.setOpacity(this.opacity);
        this.koz = z;
        this.usesbitmap = false;
    }

    @Override // dark.object
    public void update() {
        this.opacity += (int) (this.r * statics.timingTick);
        if (this.opacity > 255) {
            this.opacity = 255;
        }
        if (this.opacity < 0) {
            this.opacity = 0;
        }
        if (this.opacity == 0 && this.koz) {
            this.killme = true;
        }
        this.model.setOpacity(this.opacity);
    }

    @Override // dark.object
    public void destruct() {
        super.destruct();
        delete();
    }

    @Override // dark.object
    public void delete() {
        super.delete();
        this.model = null;
    }
}
