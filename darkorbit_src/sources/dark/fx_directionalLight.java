package dark;

import wildtangent.webdriver.WTLight;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_directionalLight.class */
public class fx_directionalLight extends object {
    WTLight lightRadius = statics.parent.Wt.createLight(3);
    boolean on;

    public fx_directionalLight(float f, float f2, float f3, int i, int i2, int i3) {
        this.lightRadius.setName("Directional Light");
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.addObject(this.lightRadius);
        this.container.setName("dirlight objGroup");
        this.lightRadius.setLinearAttenuation(0.01f);
        this.lightRadius.setConstantAttenuation(0.01f);
        this.lightRadius.setQuadraticAttenuation(0.005f);
        this.lightRadius.setColor(i, i2, i3);
        this.container.setAbsoluteOrientation(1.0f, 0.0f, 0.0f, f);
        this.container.setRotation(0.0f, 1.0f, 0.0f, f2);
        this.container.setRotation(0.0f, 0.0f, 1.0f, f3);
        this.container.setCollisionMask(0);
        this.name = "fx_directionalLight";
        this.on = false;
        this.lightRadius.setVisible(false);
        statics.parent.gGlobalNonColl.addObject(this.container);
    }

    @Override // dark.object
    public void update() {
        if (this.on) {
            return;
        }
        this.lightRadius.setVisible(true);
    }

    @Override // dark.object
    public void delete() {
        super.delete();
        if (this.container != null) {
            this.container.removeObject(this.lightRadius);
            statics.parent.gGlobalNonColl.removeObject(this.container);
        }
        this.lightRadius = null;
    }
}
