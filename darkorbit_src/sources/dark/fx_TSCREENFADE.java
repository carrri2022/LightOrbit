package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_TSCREENFADE.class */
public class fx_TSCREENFADE extends object {
    int state;
    private HUDPlane daplane;
    private int brightness;
    private float rate;

    fx_TSCREENFADE() {
        this.name = "screenfader";
        this.state = 0;
        this.daplane = new HUDPlane(statics.parent.Wt, statics.parent.Camera.container, false, 255, 8, 8);
        this.daplane.setSizePercent(100.0f, 100.0f);
        this.daplane.moveTo(0, 0);
    }

    @Override // dark.object
    public void update() {
        try {
            switch (this.state) {
                case 0:
                    if (this.brightness >= 260) {
                        this.state++;
                    }
                    this.brightness = (int) (this.brightness + Math.max(this.rate * statics.timingTick, 1.0f));
                    if (this.daplane.thePlane != null) {
                        this.daplane.thePlane.setOpacity(MathMethods.Clamp(this.brightness, 0, 255));
                    }
                    break;
                case 2:
                    this.brightness = (int) (this.brightness - Math.max(this.rate * statics.timingTick, 1.0f));
                    this.brightness = MathMethods.Clamp(this.brightness, 0, 255);
                    if (this.daplane.thePlane != null) {
                        this.daplane.thePlane.setOpacity(this.brightness);
                    }
                    if (this.brightness == 0) {
                        this.state++;
                    }
                    break;
                case 3:
                    this.daplane.enable(false);
                    this.killme = true;
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            this.killme = true;
            this.state = 0;
        }
    }

    public void init() {
        init(255, 255, 255);
    }

    public void init(int i, int i2, int i3) {
        init(i, i2, i3, 0, 400.0f, 0);
    }

    public void init(int i, int i2, int i3, int i4, float f, int i5) {
        try {
            if (this.daplane == null) {
                this.daplane = new HUDPlane(statics.parent.Wt, statics.parent.Camera.container, false, 255, 8, 8);
                this.daplane.setSizePercent(100.0f, 100.0f);
                this.daplane.moveTo(0, 0);
            }
            this.state = i5;
            if (this.daplane != null && this.daplane.theTexture != null) {
                this.daplane.theTexture.setColor(i, i2, i3);
            }
            this.brightness = i4;
            this.rate = f;
            this.isdead = false;
            this.killme = false;
            if (this.daplane != null) {
                this.daplane.enable(true);
                if (this.daplane.thePlane != null) {
                    this.daplane.thePlane.setOpacity(MathMethods.Clamp(this.brightness, 0, 255));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void delete() {
        this.daplane.destroy();
        this.daplane = null;
        super.delete();
    }
}
