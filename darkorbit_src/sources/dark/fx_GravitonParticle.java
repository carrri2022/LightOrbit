package dark;

import java.util.Hashtable;
import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTSurfaceShader;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/fx_GravitonParticle.class */
public class fx_GravitonParticle extends object {
    WTModel thePlane;
    public int currentFrame;
    private int framesWide;
    private int framesHigh;
    private float animProgress;
    private float framerate;
    private float uvx1;
    private float uvx2;
    private float uvy1;
    private float uvy2;
    private ArrayList parentStack;
    private float fVelScale;
    private float fScaleRate;
    private float fFadeRate;
    private float fCurrentScale;
    private float fCurrentOpacity;
    private XYZ_Vector destination;
    private boolean bAnimLoops;
    public boolean bLookatCam;
    static int iGravitonCounter = 0;
    private static XYZ_Vector stepVec = new XYZ_Vector();
    private static Hashtable shaders = new Hashtable();
    private static boolean b_shaders = false;

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, float f, WTBitmap wTBitmap, int i, int i2, float f2) {
        return spawn(arrayList, xYZ_Vector, f, wTBitmap, i, i2, f2, false);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, float f, WTBitmap wTBitmap, int i, int i2, float f2, boolean z) {
        fx_GravitonParticle fx_gravitonparticle = null;
        try {
            fx_gravitonparticle = !arrayList.isEmpty() ? (fx_GravitonParticle) arrayList.pop() : new fx_GravitonParticle(arrayList);
            fx_gravitonparticle.init(xYZ_Vector, null, 0.0f, wTBitmap, 0.0f, 0.0f, 1.0f, i, i2, f2, z);
            statics.parent.gameEffectsList.add(fx_gravitonparticle);
            fx_gravitonparticle.container.setAbsoluteScale(f, f, f);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fx_gravitonparticle;
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap) {
        return spawn(arrayList, xYZ_Vector, xYZ_Vector2, f, wTBitmap, 0.0f, 0.0f, 1.0f, 1, 1, 0.0f, false);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, boolean z) {
        return spawn(arrayList, xYZ_Vector, xYZ_Vector2, f, wTBitmap, 0.0f, 0.0f, 1.0f, 1, 1, 0.0f, z);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, float f2, float f3, float f4) {
        return spawn(arrayList, xYZ_Vector, xYZ_Vector2, f, wTBitmap, f2, f3, f4, 1, 1, 0.0f, false);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, float f2, float f3, float f4, boolean z) {
        return spawn(arrayList, xYZ_Vector, xYZ_Vector2, f, wTBitmap, f2, f3, f4, 1, 1, 0.0f, z);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, float f2, float f3, float f4, int i, int i2, float f5) {
        return spawn(arrayList, xYZ_Vector, xYZ_Vector2, f, wTBitmap, f2, f3, f4, i, i2, f5, false);
    }

    public static fx_GravitonParticle spawn(ArrayList arrayList, XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, float f2, float f3, float f4, int i, int i2, float f5, boolean z) {
        fx_GravitonParticle fx_gravitonparticle = null;
        try {
            fx_gravitonparticle = !arrayList.isEmpty() ? (fx_GravitonParticle) arrayList.pop() : new fx_GravitonParticle(arrayList);
            if (fx_gravitonparticle != null) {
                fx_gravitonparticle.init(xYZ_Vector, xYZ_Vector2, f, wTBitmap, f2, f3, f4, i, i2, f5, z);
                statics.parent.gameEffectsList.add(fx_gravitonparticle);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fx_gravitonparticle;
    }

    public fx_GravitonParticle(ArrayList arrayList) {
        this(arrayList, null);
    }

    public fx_GravitonParticle(ArrayList arrayList, WTModel wTModel) {
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("graviton objGroup");
        this.name = "graviton particle";
        this.parentStack = arrayList;
        if (wTModel == null) {
            this.thePlane = statics.parent.Wt.createPlane(1.0f, 1.0f, false, 0.0f, 0.0f, 1);
        } else {
            this.thePlane = wTModel;
        }
        this.thePlane.setName("graviton particle");
        this.thePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        if (iGravitonCounter == 0) {
            if (shaders == null) {
                shaders = new Hashtable();
            } else {
                shaders.clear();
            }
            b_shaders = statics.parent.Wt.checkVersion("2.1") >= 0;
            if (b_shaders) {
                statics.parent.Wt.designedForVersion("2.1");
            }
        }
        iGravitonCounter++;
        this.parentStack = arrayList;
        this.fVelScale = 2.1f;
        this.container.attach(this.thePlane);
    }

    @Override // dark.object
    public void update() {
        if (this.bLookatCam) {
            MathMethods.VectorDifference(statics.parent.Camera.position, this.position, this.scratch1);
            this.container.setOrientationVector(this.scratch1.x, this.scratch1.y, this.scratch1.z, 0.0f, 1.0f, 0.0f);
        }
        if (this.destination != null && !this.position.isEqualTo(this.destination)) {
            if (!this.bAnimLoops) {
                this.timeToLive -= statics.timingTick;
                if (this.timeToLive < 0.0f) {
                    this.killme = true;
                    return;
                }
            }
            MathMethods.AddScaledDifference(this.position, this.destination, this.fVelScale * statics.timingTick, this.position);
            if (MathMethods.VectorSquaredDistance(this.position, this.destination) < 25.0f) {
                this.killme = true;
                return;
            }
            this.container.setPosition(this.position.x, this.position.y, this.position.z);
            if (statics.amap.GetHeight(this.position.x, this.position.z) > this.position.y) {
                this.killme = true;
                return;
            }
        }
        if (this.fScaleRate != 0.0f) {
            this.fCurrentScale += this.fScaleRate * statics.timingTick;
            this.container.setAbsoluteScale(this.fCurrentScale, this.fCurrentScale, this.fCurrentScale);
            if (this.fCurrentScale <= 0.0f && this.fScaleRate < 0.0f) {
                this.killme = true;
            }
        }
        if (this.fFadeRate != 0.0f) {
            this.fCurrentOpacity = MathMethods.Clamp(this.fCurrentOpacity + (this.fFadeRate * statics.timingTick), 0.0f, 255.0f);
            this.thePlane.setOpacity((int) this.fCurrentOpacity);
            if (((int) this.fCurrentOpacity) <= 0 && this.fFadeRate < 0.0f) {
                this.killme = true;
            }
        }
        if (this.framerate > 0.0f) {
            try {
                this.animProgress += this.framerate * statics.timingTick;
                if (((int) this.animProgress) != this.currentFrame) {
                    this.currentFrame = (int) this.animProgress;
                    if (this.currentFrame < this.framesHigh * this.framesWide) {
                        this.uvx1 = (this.currentFrame % this.framesWide) / this.framesWide;
                        this.uvx2 = this.uvx1 + (1.0f / this.framesWide);
                        this.uvy1 = (this.currentFrame / this.framesWide) / this.framesHigh;
                        this.uvy2 = this.uvy1 + (1.0f / this.framesHigh);
                        this.thePlane.setTextureRect("", this.uvx1, this.uvy1, this.uvx2, this.uvy2);
                        return;
                    }
                    if (this.destination == null || this.position.isEqualTo(this.destination)) {
                        if (!this.bAnimLoops) {
                            this.killme = true;
                        } else {
                            this.currentFrame = 0;
                            this.animProgress = 0;
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override // dark.object
    public void destruct() {
        try {
            if (this.parentStack != null) {
                this.parentStack.push(this);
                statics.parent.gGlobalNonColl.removeObject(this.container);
            } else {
                super.destruct();
                this.deleteMe = true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void init(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f, WTBitmap wTBitmap, float f2, float f3, float f4, int i, int i2, float f5, boolean z) {
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader;
        try {
            statics.parent.gGlobalNonColl.addObject(this.container);
            if (b_shaders) {
                Object obj = shaders.get(wTBitmap);
                if (obj == null) {
                    wTSurfaceShaderCreateSurfaceShader = statics.parent.Wt.createSurfaceShader();
                    wTSurfaceShaderCreateSurfaceShader.setNumLayers(1);
                    wTSurfaceShaderCreateSurfaceShader.setFrameBufferOperation(5);
                    wTSurfaceShaderCreateSurfaceShader.setLayerSource(0, 2);
                    wTSurfaceShaderCreateSurfaceShader.setLayerType(0, 3);
                    wTSurfaceShaderCreateSurfaceShader.setTexture(0, wTBitmap);
                    shaders.put(wTBitmap, wTSurfaceShaderCreateSurfaceShader);
                } else {
                    wTSurfaceShaderCreateSurfaceShader = (WTSurfaceShader) obj;
                }
                this.thePlane.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader);
            } else {
                this.thePlane.setTexture(wTBitmap);
            }
            if (i <= 0 || i2 <= 0) {
                this.thePlane.setTextureRect("", 0.0f, 0.0f, 1.0f, 1.0f);
            } else {
                this.thePlane.setTextureRect("", 0.0f, 0.0f, 1.0f / i, 1.0f / i2);
            }
            this.framesWide = i;
            this.framesHigh = i2;
            this.currentFrame = 0;
            this.animProgress = 0;
            this.framerate = f5;
            this.thePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
            this.thePlane.setColor(255, 255, 255);
            this.isdead = false;
            this.killme = false;
            this.position.setTo(xYZ_Vector);
            this.destination = xYZ_Vector2;
            this.fVelScale = f;
            this.container.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
            this.bLookatCam = true;
            MathMethods.VectorDifference(statics.parent.Camera.position, this.position, this.scratch1);
            this.container.setOrientationVector(this.scratch1.x, this.scratch1.y, this.scratch1.z, 0.0f, 1.0f, 0.0f);
            if (z) {
                this.timeToLive = -1.0f;
            } else {
                this.timeToLive = 3.0f;
            }
            this.bAnimLoops = z;
            this.fScaleRate = f2;
            this.fFadeRate = f3;
            this.fCurrentOpacity = 255.0f;
            this.fCurrentScale = f4;
            this.thePlane.setOpacity((int) this.fCurrentOpacity);
            this.container.setAbsoluteScale(f4, f4, f4);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void delete() {
        statics.parent.gGlobalNonColl.removeObject(this.container);
        this.thePlane.removeTexture();
        this.thePlane = null;
        super.delete();
        iGravitonCounter--;
        if (iGravitonCounter <= 0 && shaders != null) {
            shaders.clear();
        }
        shaders = new Hashtable();
    }

    public static void spawnExpRing(XYZ_Vector xYZ_Vector, float f) {
        fx_GravitonParticle fx_gravitonparticleSpawn = spawn(statics.parent.common.s_fx_Gravitons, xYZ_Vector, null, 0.0f, statics.parent.common.getb_nukeringBitmap(), f * 2.0f, -512.0f, 1.0f, 2, 2, 12.0f, true);
        if (fx_gravitonparticleSpawn != null) {
            fx_gravitonparticleSpawn.bLookatCam = false;
            fx_gravitonparticleSpawn.container.setAbsoluteOrientationVector(0.0f, 1.0f, 0.0f, 0.0f, 0.0f, -1.0f);
        }
    }

    public static void spawnExp(XYZ_Vector xYZ_Vector, float f) {
        try {
            if (statics.amap.GetHeight(xYZ_Vector.x, xYZ_Vector.z) + 5.0f <= xYZ_Vector.y) {
                spawn(statics.parent.common.s_fx_Gravitons, xYZ_Vector, f, statics.parent.common.ba_explosionBitmapArray[(int) (Math.random() * ((double) statics.parent.common.ba_explosionBitmapArray.length))], 4, 4, 15.0f);
            } else {
                MathMethods.AddScaledDifference(xYZ_Vector, statics.parent.Camera.position, 0.1f, stepVec);
                spawn(statics.parent.common.s_fx_Gravitons, stepVec, f, statics.parent.common.ba_explosionBitmapArray[(int) (Math.random() * ((double) statics.parent.common.ba_explosionBitmapArray.length))], 4, 4, 15.0f);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
