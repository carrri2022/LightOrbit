package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_explosion.class */
public class fx_explosion {
    private XYZ_Vector tempVec = new XYZ_Vector();
    private String[] soundFiles;
    private int iNumSounds;
    private int curSound;

    public void playExpSound() {
        if (!statics.parent.sounds.soundEnabled || this.soundFiles == null) {
            return;
        }
        this.curSound = (int) (Math.random() * ((double) this.iNumSounds));
        statics.parent.sounds.playSound(this.soundFiles[this.curSound]);
    }

    public fx_explosion() {
        if (statics.bSOUNDSUPPORT) {
            this.iNumSounds = statics.bLowBandwidth ? 3 : 5;
            this.soundFiles = new String[this.iNumSounds];
            for (int i = 0; i < this.iNumSounds; i++) {
                this.soundFiles[i] = statics.darkScript.getScriptSetting(new StringBuffer().append("/Sounds/Effects/explosion").append(i + 1).toString());
                if (this.soundFiles[i] != null) {
                    statics.parent.sounds.loadSound(this.soundFiles[i], true);
                }
            }
        }
    }

    public void newExp(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2) {
        newExp(xYZ_Vector, f, xYZ_Vector2, f2, 2);
    }

    public void newExp(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2, int i) {
        newExp(xYZ_Vector, f, xYZ_Vector2, f2, i, -1.0f);
    }

    public void newExp(XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, float f2, int i, float f3) {
        if (statics.amap == null) {
            return;
        }
        playExpSound();
        if (statics.bDebris) {
            for (int i2 = 0; i2 < i; i2++) {
                debris debrisVar = !statics.parent.common.s_debrisStack.isEmpty() ? (debris) statics.parent.common.s_debrisStack.pop() : new debris(statics.parent.common.s_debrisStack);
                if (debrisVar != null) {
                    debrisVar.init(xYZ_Vector);
                    statics.parent.gameEffectsList.add(debrisVar);
                }
            }
        }
        fx_GravitonParticle.spawnExp(xYZ_Vector, (((float) Math.random()) * 10.0f) + 15.0f);
        if (f3 > 0.0f) {
            fx_GravitonParticle.spawnExpRing(xYZ_Vector, f3 * 5.0f);
        }
        if (statics.bExplosionLights) {
            fx_pointLight pLight = statics.parent.common.getPLight();
            pLight.init(xYZ_Vector, 255, 225, 0, -300.0f);
            statics.parent.gameEffectsList.add(pLight);
        }
    }

    public static final void doDamage(XYZ_Vector xYZ_Vector, float f, int i, int i2) {
        doDamage(xYZ_Vector, f, i, i2, 0.0f);
    }

    /* JADX WARN: Removed duplicated region for block: B:56:0x01f3  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static final void doDamage(util.XYZ_Vector r6, float r7, int r8, int r9, float r10) {
        /*
            Method dump skipped, instruction units count: 612
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.fx_explosion.doDamage(util.XYZ_Vector, float, int, int, float):void");
    }

    public void delete() {
        this.soundFiles = null;
    }
}
