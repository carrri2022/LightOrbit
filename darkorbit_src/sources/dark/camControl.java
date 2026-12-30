package dark;

import util.MATH;
import util.MATRIX4x3;
import util.VEC3D;
import util.XYZ_Vector;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTDrop;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTVisualizer;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/camControl.class */
public class camControl extends object {
    public WTCamera cam;
    object target;
    boolean newTarget;
    private float rfov;
    private float XRatio;
    private float YRatio;
    private float cScale;
    private float XCenter;
    private float YCenter;
    private VEC3D lookingPosition;
    private VEC3D sp;
    private VEC3D na;
    private VEC3D nb;
    private VEC3D nc;
    private VEC3D nd;
    private VEC3D nn;
    private VEC3D vl;
    private VEC3D tp;
    private VEC3D fa;
    private VEC3D fb;
    private VEC3D fc;
    private VEC3D fd;
    private VEC3D pNa;
    private VEC3D pNb;
    private VEC3D pNc;
    private VEC3D pNd;
    private VEC3D r;
    private VEC3D f;
    private VEC3D u;
    private VEC3D fVec;
    private VEC3D uVec;
    private VEC3D rVec;
    private VEC3D n_Position;
    private VEC3D scratch3D;
    public MATRIX4x3 world_to_view;
    public MATRIX4x3 local_matrix;
    public int top;
    public int left;
    public float FOV;
    public float nearClip;
    public float farClip;
    private boolean b_updaterect;
    XYZ_Vector camOffset;
    private XYZ_Vector tVec;
    public hud shipHud;
    private float fMaxDist;
    XYZ_Vector defaultOffsets;
    private XYZ_Vector altOffsets;
    private int iSwingMode;
    public float fRumble;
    public float fOffset;
    private WTModel roseMDL;
    private WTModel arrowMDL;
    private WTGroup rose;
    private WTGroup arrow;
    private XYZ_Vector CompassPos;
    private float fCompassResetTimer;
    private WTVisualizer music;
    private WTLight[] discolight;
    private float[] lx;
    private float[] ly;
    private float[] ldx;
    private float[] ldy;
    public int iDISCO;
    private static final int DISCOLIGHTS = 2;
    private WTBitmap BuyNowBMP;
    private WTDrop BuyNowDRP;
    private String BuyNowSTRING;
    private int BuyNowX;
    private int BuyNowY;
    private boolean BuyNowMouseDown;
    float camspeed;

    public void setTarget(object objectVar) {
        this.newTarget = true;
        try {
            this.target = objectVar;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public camControl(float f, float f2, float f3, WTCamera wTCamera) {
        this(new XYZ_Vector(f, f2, f3), wTCamera);
    }

    public camControl(XYZ_Vector xYZ_Vector, WTCamera wTCamera) {
        this.iDISCO = 0;
        this.BuyNowSTRING = "Buy Now!";
        this.camspeed = 10.0f;
        this.fOffset = 15.0f;
        this.container = statics.parent.Wt.createGroup();
        this.container.setName("Camera Group");
        statics.parent.Stage.addObject(this.container);
        this.tVec = new XYZ_Vector();
        this.camOffset = new XYZ_Vector();
        this.defaultOffsets = new XYZ_Vector();
        this.altOffsets = new XYZ_Vector();
        this.container.setCollisionMask(0);
        this.collisionCheckMask = 0;
        this.cam = wTCamera;
        this.container.addObject(this.cam);
        this.cam.setPosition(0.0f, 0.0f, 0.0f);
        this.position.setTo(-20.0f, -20.0f, -20.0f);
        this.container.setPosition(-20.0f, -20.0f, -20.0f);
        this.left = 0;
        this.top = 0;
        this.lookingPosition = new VEC3D();
        this.nearClip = 1.0f;
        this.farClip = 5000.0f;
        this.na = new VEC3D();
        this.nb = new VEC3D();
        this.nc = new VEC3D();
        this.nd = new VEC3D();
        this.fa = new VEC3D();
        this.fb = new VEC3D();
        this.fc = new VEC3D();
        this.fd = new VEC3D();
        this.nn = new VEC3D();
        this.sp = new VEC3D();
        this.vl = new VEC3D();
        this.tp = new VEC3D();
        this.pNa = new VEC3D();
        this.pNb = new VEC3D();
        this.pNc = new VEC3D();
        this.pNd = new VEC3D();
        this.r = new VEC3D();
        this.f = new VEC3D();
        this.u = new VEC3D();
        this.fVec = new VEC3D(0.0f, 0.0f, 1.0f);
        this.uVec = new VEC3D(0.0f, 1.0f, 0.0f);
        this.rVec = new VEC3D(1.0f, 0.0f, 0.0f);
        this.n_Position = new VEC3D();
        this.scratch3D = new VEC3D();
        this.world_to_view = new MATRIX4x3();
        this.local_matrix = new MATRIX4x3();
        this.local_matrix.SetForward(this.fVec);
        this.local_matrix.SetUp(this.uVec);
        this.local_matrix.SetRight(this.rVec);
        SetFOV(28.6479f);
        setCamDefaultOffsets(-27.0f, 70.0f, -40.0f, true);
        this.defaultOffsets.setTo(this.camOffset);
        this.target = null;
        this.newTarget = false;
        this.CompassPos = new XYZ_Vector();
        this.music = statics.parent.Wt.createAudioVisualizer("audio", "winamp", 3, 0);
        this.lx = new float[2];
        this.ly = new float[2];
        this.ldx = new float[2];
        this.ldy = new float[2];
    }

    public void lookat(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        lookat(xYZ_Vector, xYZ_Vector2, 0.0f);
    }

    public void lookat(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2, float f) {
        this.tVec.setTo(xYZ_Vector2);
        this.tVec.x -= this.fVec.x * f;
        this.tVec.z -= this.fVec.z * f;
        MathMethods.VectorDifference(this.tVec, xYZ_Vector, this.scratch1);
        this.scratch1.Normalize();
        this.fVec.Set(this.scratch1.x, this.scratch1.y, this.scratch1.z);
        this.uVec.Set(0.0f, 1.0f, 0.0f);
        MATH.CrossProduct(this.uVec, this.fVec, this.rVec);
        this.rVec.Normalize();
        MATH.CrossProduct(this.fVec, this.rVec, this.uVec);
        this.uVec.Normalize();
        MATH.CrossProduct(this.uVec, this.fVec, this.rVec);
        this.rVec.Normalize();
        this.container.setOrientationVector(this.fVec.x, this.fVec.y, this.fVec.z, this.uVec.x, this.uVec.y, this.uVec.z);
        if (this.arrow != null) {
            if (this.fCompassResetTimer < 0.0f) {
                this.CompassPos.setTo(this.cam.screenPointToWorldPoint(statics.screenX - 241, statics.screenY - 93, 1.0f + ((640.0f / statics.screenX) * 0.4f)));
                this.arrow.setAbsolutePosition(this.CompassPos.x, this.CompassPos.y, this.CompassPos.z);
                this.fCompassResetTimer = 1.0f;
            } else {
                this.fCompassResetTimer -= statics.timingTick;
            }
            this.arrow.setAbsoluteOrientationVector(0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f);
        }
    }

    public void rotateCamera(float f, boolean z) {
        if (!z || this.target == null) {
            return;
        }
        this.scratch1.setTo(this.defaultOffsets);
        this.scratch1.y = 0.0f;
        float fLength = this.scratch1.Length();
        float fRadiansToDegrees = MathMethods.radiansToDegrees((float) Math.atan2(this.defaultOffsets.x, this.defaultOffsets.z)) + f;
        setCamDefaultOffsets(trig.sin(fRadiansToDegrees) * fLength, this.defaultOffsets.y, trig.cos(fRadiansToDegrees) * fLength, false);
    }

    public void setCompass(boolean z) {
        if (this.rose != null) {
            this.rose.setVisible(z);
        }
        if (this.arrow != null) {
            this.arrow.setVisible(z);
        }
    }

    public void worldToScreen(VEC3D vec3d, VEC3D vec3d2) {
        worldToView(vec3d, vec3d2);
        float fMax = this.cScale / Math.max(vec3d2.z, 4.8828125E-4f);
        vec3d2.x = this.XCenter + (vec3d2.x * fMax);
        vec3d2.y = this.YCenter - (vec3d2.y * fMax);
        vec3d2.z = 0.0f;
    }

    public void worldToScreen(XYZ_Vector xYZ_Vector, VEC3D vec3d) {
        this.scratch3D.Set(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
        worldToView(this.scratch3D, vec3d);
        float fMax = this.cScale / Math.max(vec3d.z, 4.8828125E-4f);
        vec3d.x = this.XCenter + (vec3d.x * fMax);
        vec3d.y = this.YCenter - (vec3d.y * fMax);
        vec3d.z = 0.0f;
    }

    public void screenToWorld(VEC3D vec3d, VEC3D vec3d2) {
        float f = this.XCenter - vec3d.x;
        float f2 = this.YCenter - vec3d.y;
        this.f.x = this.fVec.x * this.cScale;
        this.f.y = this.fVec.y * this.cScale;
        this.f.z = this.fVec.z * this.cScale;
        this.r.x = (-this.rVec.x) * f;
        this.r.y = (-this.rVec.y) * f;
        this.r.z = (-this.rVec.z) * f;
        this.u.x = this.uVec.x * f2;
        this.u.y = this.uVec.y * f2;
        this.u.z = this.uVec.z * f2;
        this.f.x += this.r.x + this.u.x;
        this.f.y += this.r.y + this.u.y;
        this.f.z += this.r.z + this.u.z;
        this.f.Normalize();
        vec3d2.x = this.n_Position.x + (this.f.x * vec3d.z);
        vec3d2.y = this.n_Position.y + (this.f.y * vec3d.z);
        vec3d2.z = this.n_Position.z + (this.f.z * vec3d.z);
    }

    public void screenToWorld(int i, int i2, float f, XYZ_Vector xYZ_Vector) {
        float f2 = this.XCenter - i;
        float f3 = this.YCenter - i2;
        this.f.x = this.fVec.x * this.cScale;
        this.f.y = this.fVec.y * this.cScale;
        this.f.z = this.fVec.z * this.cScale;
        this.r.x = (-this.rVec.x) * f2;
        this.r.y = (-this.rVec.y) * f2;
        this.r.z = (-this.rVec.z) * f2;
        this.u.x = this.uVec.x * f3;
        this.u.y = this.uVec.y * f3;
        this.u.z = this.uVec.z * f3;
        this.f.x += this.r.x + this.u.x;
        this.f.y += this.r.y + this.u.y;
        this.f.z += this.r.z + this.u.z;
        this.f.Normalize();
        xYZ_Vector.x = this.n_Position.x + (this.f.x * f);
        xYZ_Vector.y = this.n_Position.y + (this.f.y * f);
        xYZ_Vector.z = this.n_Position.z + (this.f.z * f);
    }

    public void setBuyNowVis(boolean z) {
        if (this.BuyNowDRP != null) {
            this.BuyNowDRP.setVisible(z);
        }
    }

    public void setCamOffsets(XYZ_Vector xYZ_Vector) {
        setCamOffsets(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
    }

    public void setCamOffsets(float f, float f2, float f3) {
        setCamOffsets(f, f2, f3, false);
    }

    public void setCamOffsets(float f, float f2, float f3, boolean z) {
        if (this.altOffsets.x == f && this.altOffsets.y == f2 && this.altOffsets.z == f3) {
            return;
        }
        this.iSwingMode = 1;
        this.altOffsets.x = f;
        this.altOffsets.y = f2;
        this.altOffsets.z = f3;
        if (z) {
            this.camOffset.x = f;
            this.camOffset.y = f2;
            this.camOffset.z = f3;
        }
    }

    public void resetCamOffsets() {
        setCamOffsets(this.defaultOffsets.x, this.defaultOffsets.y, this.defaultOffsets.z);
    }

    public void setCamDefaultOffsets(XYZ_Vector xYZ_Vector) {
        setCamDefaultOffsets(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z, false);
    }

    public void setCamDefaultOffsets(float f, float f2, float f3, boolean z) {
        this.defaultOffsets.setTo(f, f2, f3);
        resetCamOffsets();
        if (z) {
            this.fMaxDist = (float) Math.sqrt((f * f) + (f2 * f2) + (f3 * f3));
            return;
        }
        this.tFloat = this.defaultOffsets.Length();
        if (this.tFloat > this.fMaxDist) {
            MathMethods.ScaleVector(this.defaultOffsets, this.fMaxDist / this.tFloat, this.defaultOffsets);
            resetCamOffsets();
        }
    }

    @Override // dark.object
    public void update() {
        if (this.b_updaterect) {
            this.left = Math.max(0, this.left);
            this.top = Math.max(0, this.top);
            statics.screenX = Math.max(1, statics.screenX);
            statics.screenY = Math.max(1, statics.screenY);
            float fTan = 1.0f / ((float) Math.tan(this.rfov * 0.5f));
            this.XRatio = statics.screenX * 0.5f * fTan;
            this.YRatio = statics.screenY * 0.5f * fTan;
            this.cScale = Math.max(this.XRatio, this.YRatio);
            this.XCenter = this.left + ((statics.screenX - 1) * 0.5f) + 0.5f;
            this.YCenter = this.top + ((statics.screenY - 1) * 0.5f) + 0.5f;
            this.b_updaterect = false;
        }
        if (this.target != null) {
            if (this.newTarget) {
                this.newTarget = false;
                this.camspeed = 10.0f;
                this.fOffset = 15.0f;
                MathMethods.VectorSum(this.target.position, this.camOffset, this.position);
            }
            if (!this.target.isdead) {
                if (this.iDISCO > 0) {
                    updateAudio();
                }
                if (this.iSwingMode == 1) {
                    MathMethods.AddScaledDifference(this.camOffset, this.altOffsets, (this.camspeed / 3.0f) * statics.timingTick, this.camOffset);
                    resetCamOffsets();
                }
                MathMethods.VectorSum(this.target.position, this.camOffset, this.tVec);
                MathMethods.AddScaledDifference(this.position, this.tVec, this.camspeed * statics.timingTick, this.position);
            }
            lookat(this.position, this.target.position, this.fOffset);
        }
        this.local_matrix.SetForward(this.fVec);
        this.local_matrix.SetUp(this.uVec);
        this.local_matrix.SetRight(this.rVec);
        this.n_Position.Set(this.position.x, this.position.y, this.position.z);
        this.local_matrix.SetTranslation(this.n_Position);
        MATRIX4x3.MatrixInverse(this.local_matrix, this.world_to_view);
        if (this.container != null) {
            if (this.fRumble > 0.001f) {
                this.container.setPosition((this.position.x + (((float) Math.random()) * this.fRumble)) - (this.fRumble / 2.0f), (this.position.y + (((float) Math.random()) * this.fRumble)) - (this.fRumble / 2.0f), (this.position.z + (((float) Math.random()) * this.fRumble)) - (this.fRumble / 2.0f));
            } else {
                this.container.setPosition(this.position.x, this.position.y, this.position.z);
            }
        }
    }

    public void AutoCenterCamera() {
        if (this.target != null) {
            this.scratch1.setTo(this.defaultOffsets);
            this.scratch1.y = 0.0f;
            float fLength = this.scratch1.Length();
            float f = (this.target.heading + 180.0f) % 360.0f;
            setCamDefaultOffsets(trig.sin(f) * fLength, this.defaultOffsets.y, trig.cos(f) * fLength, false);
        }
    }

    public void SetFOV(float f) {
        this.FOV = f;
        this.cam.setFieldOfView(this.FOV);
        this.rfov = (float) (2.0d * Math.atan((3.141592653589793d * ((double) f)) / 180.0d));
        this.b_updaterect = true;
    }

    public final void CheckBuyNow(int i, int i2, boolean z) {
        if (z && z != this.BuyNowMouseDown && i > this.BuyNowX && i2 < this.BuyNowY) {
            statics.parent.Wt.restoreResolution();
            statics.parent.paused = true;
            this.shipHud.setPausedMessage(true);
            TWTIO.io.UnPressAllKeys();
            try {
                Main.host.eval("openBuy();");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        this.BuyNowMouseDown = z;
    }

    public void updateAudio() {
        try {
            if (this.roseMDL == null || this.arrowMDL == null || this.music == null) {
                return;
            }
            this.music.updateData(101, 0.0f, "");
            int binData = (int) this.music.getBinData(0);
            int binData2 = (int) this.music.getBinData(1);
            int binData3 = (int) this.music.getBinData(2);
            this.roseMDL.setMaterial(binData, binData2, binData3, 0.0f, 0, 0, 0);
            this.arrowMDL.setMaterial(binData2, binData3, binData, 0.0f, 0, 0, 0);
            if (statics.parent.Ship.shipLight != null) {
                statics.parent.Ship.shipLight.setColor(binData3, binData, binData2);
            }
            if (statics.parent.Ship.shipPointLight != null) {
                statics.parent.Ship.shipPointLight.setColor(binData3, binData, binData2);
            }
            if (this.discolight == null) {
                this.discolight = new WTLight[2];
                int i = 0;
                do {
                    this.discolight[i] = statics.parent.Wt.createLight(2);
                    this.container.addObject(this.discolight[i]);
                    this.discolight[i].setPosition(0.0f, 0.0f, 2.0f);
                    i++;
                } while (i < 2);
            }
            try {
                this.discolight[0].setColor(binData, binData2, binData3);
                this.discolight[1].setColor(binData2, binData3, binData);
            } catch (Exception unused) {
            }
            int i2 = 0;
            do {
                float[] fArr = this.lx;
                int i3 = i2;
                fArr[i3] = fArr[i3] + ((this.ldx[i2] - this.lx[i2]) * statics.timingTick);
                float[] fArr2 = this.ly;
                int i4 = i2;
                fArr2[i4] = fArr2[i4] + ((this.ldy[i2] - this.ly[i2]) * statics.timingTick);
                if (Math.abs(this.ldx[i2] - this.lx[i2]) < 0.05d) {
                    this.ldx[i2] = (((float) Math.random()) * 1.0f) - 0.5f;
                }
                if (Math.abs(this.ldy[i2] - this.ly[i2]) < 0.05d) {
                    this.ldy[i2] = (((float) Math.random()) * 1.0f) - 0.5f;
                }
                this.discolight[i2].setOrientationVector(this.lx[i2], this.ly[i2], 1.0f, 0.0f, 1.0f, 0.0f);
                i2++;
            } while (i2 < 2);
            float f = (binData / 512.0f) + 1.0f;
            if (this.iDISCO == 2) {
                this.iDISCO = 0;
                this.roseMDL.setMaterial(0, 100, 127, 0.0f, 0, 0, 0);
                this.arrowMDL.setMaterial(0, 200, 255, 0.0f, 0, 0, 0);
                int i5 = 0;
                do {
                    this.container.removeObject(this.discolight[i5]);
                    this.discolight[i5] = null;
                    i5++;
                } while (i5 < 2);
                this.discolight = null;
                statics.parent.Ship.shipLight.setColor(255, 255, 255);
                statics.parent.Ship.shipPointLight.setColor(255, 255, 255);
                f = 1.0f;
            }
            statics.parent.Ship.container.setAbsoluteScale(f, f, f);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void delete() {
        this.target = null;
        super.delete();
    }

    public void addHud() {
        if (this.BuyNowDRP == null && statics.parent.getGameVersion() != 1) {
            this.BuyNowSTRING = statics.messageScript.getScriptSetting("/general/buynow");
            TFONT tfont = statics.parent.common.fntSmall;
            int stringPixelWidth = tfont.getStringPixelWidth(this.BuyNowSTRING);
            int i = tfont.fontSize;
            this.BuyNowBMP = statics.parent.Wt.createBlankBitmap(stringPixelWidth + 4, i + 4);
            this.BuyNowBMP.setColor(10, 100, 250);
            this.BuyNowBMP.setDrawColor(0, 0, 0);
            this.BuyNowBMP.drawFillRect(2, 2, stringPixelWidth, i);
            this.BuyNowBMP.copyRect(tfont.RenderText(this.BuyNowSTRING, null, stringPixelWidth, i), 0, 0, 0, stringPixelWidth, i, 2, 2, stringPixelWidth, i);
            this.BuyNowDRP = this.cam.addDrop(this.BuyNowBMP, true);
            this.BuyNowDRP.bringToFront();
            this.BuyNowX = statics.screenX - (stringPixelWidth + 4);
            this.BuyNowY = i + 4;
            this.BuyNowDRP.setPosition(this.BuyNowX, 0);
        }
        if (this.shipHud == null) {
            this.shipHud = new hud(this);
            update();
            try {
                this.rose = statics.parent.Wt.createGroup();
                this.rose.setName("compass rose group");
                this.arrow = statics.parent.Wt.createGroup();
                this.arrow.setName("compass arrow group");
                float f = 640.0f / statics.screenX;
                float f2 = f * 0.15f;
                this.roseMDL = statics.parent.Wt.createPlane(f2, f2, false, 0.0f, 0.0f, 1);
                this.arrowMDL = statics.parent.Wt.createPlane(f2, f2, false, 0.0f, 0.0f, 1);
                this.rose.attach(this.roseMDL);
                this.arrow.attach(this.arrowMDL);
                this.container.addObject(this.rose);
                this.container.addObject(this.arrow);
                this.CompassPos.setTo(this.cam.screenPointToWorldPoint(statics.screenX - 240, statics.screenY - 93, 1.0f + (f * 0.4f)));
                this.arrow.setAbsolutePosition(this.CompassPos.x, this.CompassPos.y, this.CompassPos.z);
                this.rose.setAbsolutePosition(this.CompassPos.x, this.CompassPos.y, this.CompassPos.z);
                this.rose.setAbsoluteOrientationVector(-this.fVec.x, -this.fVec.y, -this.fVec.z, this.uVec.x, this.uVec.y, this.uVec.z);
                this.roseMDL.setMaterial(0, 100, 127, 0.0f, 0, 0, 0);
                this.arrowMDL.setMaterial(0, 200, 255, 0.0f, 0, 0, 0);
                WTBitmap wTBitmapCreateBlankBitmap = statics.parent.Wt.createBlankBitmap(64, 64);
                wTBitmapCreateBlankBitmap.setColor(255, 255, 255);
                wTBitmapCreateBlankBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap("art/hud/compassrose.wpg", statics.READ_TYPE));
                this.roseMDL.setTexture(wTBitmapCreateBlankBitmap);
                WTBitmap wTBitmapCreateBlankBitmap2 = statics.parent.Wt.createBlankBitmap(64, 64);
                wTBitmapCreateBlankBitmap2.setColor(255, 255, 255);
                wTBitmapCreateBlankBitmap2.setTextureOpacityMask(statics.parent.Wt.createBitmap("art/hud/compassarrow.wpg", statics.READ_TYPE));
                this.arrowMDL.setTexture(wTBitmapCreateBlankBitmap2);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public boolean isOnScreen(XYZ_Vector xYZ_Vector) {
        return isOnScreen(xYZ_Vector, 1.0f);
    }

    public boolean isOnScreen(XYZ_Vector xYZ_Vector, float f) {
        worldToScreen(xYZ_Vector, this.scratch3D);
        float f2 = statics.screenX * f;
        return this.scratch3D.x > 0.0f - f2 && this.scratch3D.x < ((float) statics.screenX) + f2 && this.scratch3D.y > 0.0f - f2 && this.scratch3D.y < ((float) statics.screenY) + f2;
    }

    public void worldToView(VEC3D vec3d, VEC3D vec3d2) {
        MATH.Subtract(vec3d, this.n_Position, vec3d2);
        MATRIX4x3.Transform3x3(this.world_to_view, vec3d2, vec3d2);
    }
}
