package dark;

import java.util.StringTokenizer;
import util.XYZ_Vector;
import wildtangent.webdriver.WTAudioClip;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TSCRIPTEDSEQUENCE.class */
public class TSCRIPTEDSEQUENCE {
    public boolean isReady;
    private TLOADMETER lsWTLoader;
    private int state;
    private int type;
    WTGroup bspRef;
    WTGroup tunnel1;
    WTGroup tunnel2;
    WTGroup Exhaust1;
    WTGroup Exhaust2;
    WTGroup Exhaust3;
    WTGroup Exhaust4;
    private WTGroup[] rings;
    private float[] rotVels;
    private WTGroup[] sphereGroups;
    private WTModel[] sphereModels;
    private int[] sphereOpacities;
    private float[] sphereScales;
    private String[] sounds;
    private static final int SND_RING = 0;
    private static final int SND_HUM = 1;
    private static final int SND_POP = 2;
    private static final int NUM_SNDS = 3;
    private XYZ_Vector shipPos;
    private XYZ_Vector position;
    private XYZ_Vector[] tunnelPresetCams;
    float nShipHeading;
    XYZ_Vector nShipPos;
    private float camRotOffset;
    private float tf;
    private float tunnel1Off;
    private float tunnel2Off;
    private float shipbank;
    private float shipdestbank;
    private float tunnelLength;
    private int lastCamOffset;
    WTAudioClip muzak;
    XYZ_Vector scratch1;
    private float[] ringRot;
    private String s_prompt;
    private float fRingVol = 50.0f;
    private float fHumDel = 0.0f;
    private float fHumVol = 50.0f;
    private int creditsState = 0;
    private int currentJob = 0;
    private int currentName = 0;
    private int numjobs;
    private float credDelay;
    private TMOBILEDROP drpName;
    private TMOBILEDROP drpJob;
    private boolean credscrolling;
    private TFONT fntLD;
    private TFONT fntDL;

    public TSCRIPTEDSEQUENCE(int i, XYZ_Vector xYZ_Vector, int i2, int i3) {
        int i4;
        int i5;
        String scriptSetting;
        this.position = new XYZ_Vector(xYZ_Vector);
        try {
            this.s_prompt = statics.messageScript.getScriptSetting("/general/prompt");
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.shipPos = new XYZ_Vector();
        this.scratch1 = new XYZ_Vector();
        this.nShipPos = new XYZ_Vector();
        this.type = i;
        this.state = 0;
        this.sounds = new String[3];
        this.sounds[0] = statics.darkScript.getScriptSetting("/Sounds/Effects/telering");
        this.sounds[1] = statics.darkScript.getScriptSetting("/Sounds/Effects/telehum");
        this.sounds[2] = statics.darkScript.getScriptSetting("/Sounds/Effects/telepop");
        this.ringRot = new float[3];
        float[] fArr = this.ringRot;
        float[] fArr2 = this.ringRot;
        this.ringRot[2] = 179.5f;
        fArr2[1] = 179.5f;
        fArr[0] = 179.5f;
        this.lsWTLoader = new TLOADMETER(0);
        String string = new StringBuffer().append("/loadscreen/").append(i2).append("to").append(i3).toString();
        String string2 = new StringBuffer().append("/loadscreen/").append(i3).toString();
        try {
            i5 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/x").toString()));
            i4 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/y").toString()));
            i5 = i5 < 0 ? i5 + 640 : i5;
            if (i4 < 0) {
                i4 += 480;
            }
        } catch (Exception unused) {
            try {
                i5 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/x").toString()));
                i4 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/y").toString()));
                i5 = i5 < 0 ? i5 + 640 : i5;
                if (i4 < 0) {
                    i4 += 480;
                }
            } catch (Exception unused2) {
                try {
                    i5 = Integer.parseInt(statics.darkScript.getScriptSetting("/loadscreen/default/x"));
                    i4 = Integer.parseInt(statics.darkScript.getScriptSetting("/loadscreen/default/y"));
                    i5 = i5 < 0 ? i5 + 640 : i5;
                    if (i4 < 0) {
                        i4 += 480;
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                    i4 = 10;
                    i5 = 10;
                }
            }
        }
        String scriptSetting2 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/pic").toString());
        scriptSetting2 = scriptSetting2 == null ? statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/pic").toString()) : scriptSetting2;
        this.lsWTLoader.initialize(statics.parent.Camera.cam, i5 + ((statics.screenX - 640) / 2), i4 + ((statics.screenY - 480) / 2), scriptSetting2 == null ? statics.darkScript.getScriptSetting("/loadscreen/default/pic") : scriptSetting2);
        try {
            int i6 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/dot/x1").toString()));
            int i7 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/dot/y1").toString()));
            int i8 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/dot/x2").toString()));
            int i9 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/dot/y2").toString()));
            this.lsWTLoader.addDot((i6 < 0 ? i6 + 640 : i6) + ((statics.screenX - 640) / 2), (i7 < 0 ? i7 + 480 : i7) + ((statics.screenY - 480) / 2), (i8 < 0 ? i8 + 640 : i8) + ((statics.screenX - 640) / 2), (i9 < 0 ? i9 + 480 : i9) + ((statics.screenY - 480) / 2));
        } catch (Exception unused3) {
            try {
                int i10 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/dot/x1").toString()));
                int i11 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/dot/y1").toString()));
                int i12 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/dot/x2").toString()));
                int i13 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/dot/y2").toString()));
                this.lsWTLoader.addDot((i10 < 0 ? i10 + 640 : i10) + ((statics.screenX - 640) / 2), (i11 < 0 ? i11 + 480 : i11) + ((statics.screenY - 480) / 2), (i12 < 0 ? i12 + 640 : i12) + ((statics.screenX - 640) / 2), (i13 < 0 ? i13 + 480 : i13) + ((statics.screenY - 480) / 2));
            } catch (Exception unused4) {
            }
        }
        this.lsWTLoader.setVisible(false);
        try {
            String string3 = null;
            if (statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/TXTS").toString()) != null) {
                string3 = new StringBuffer().append(string).append("/TXTS").toString();
            } else if (statics.darkScript.getScriptSetting(new StringBuffer().append(string2).append("/TXTS").toString()) != null) {
                string3 = new StringBuffer().append(string2).append("/TXTS").toString();
            } else if (statics.darkScript.getScriptSetting("/loadscreen/default/TXTS") != null) {
                string3 = "/loadscreen/default/TXTS";
            }
            if (string3 != null) {
                int scriptChildCount = statics.darkScript.getScriptChildCount(string3);
                for (int i14 = 0; i14 < scriptChildCount; i14++) {
                    StringTokenizer stringTokenizer = new StringTokenizer(statics.darkScript.getScriptSettingChildName(string3, i14), ".", false);
                    if (stringTokenizer.countTokens() == 3) {
                        int i15 = Integer.parseInt(stringTokenizer.nextToken());
                        int i16 = Integer.parseInt(stringTokenizer.nextToken());
                        int i17 = Integer.parseInt(stringTokenizer.nextToken());
                        i15 = i15 < 0 ? i15 + 640 : i15;
                        i16 = i16 < 0 ? i16 + 480 : i16;
                        i17 = i17 < 0 ? i17 + 640 : i17;
                        String scriptSetting3 = statics.darkScript.getScriptSetting(string3, i14);
                        if (scriptSetting3 != null && (scriptSetting = statics.messageScript.getScriptSetting(new StringBuffer().append("/").append(scriptSetting3).toString())) != null) {
                            this.lsWTLoader.drawText(scriptSetting, i15, i16, i17);
                        }
                    }
                }
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
        this.isReady = false;
        if (statics.parent.Camera.shipHud != null) {
            statics.parent.Camera.shipHud.setVisible(false);
        }
    }

    public void setPercentDone(float f) {
        if (this.lsWTLoader != null) {
            this.lsWTLoader.setDone(f);
        }
    }

    public int update(boolean z) {
        if (this.lsWTLoader != null) {
            this.lsWTLoader.update();
        }
        try {
            switch (this.type) {
                case 2:
                    statics.parent.updateBSPs();
                    statics.parent.gameEffectsList.update();
                    statics.parent.gameWeaponsList.update();
                    switch (this.state) {
                        case 0:
                            if (this.bspRef == null || this.bspRef.isLoaded()) {
                                statics.parent.playerControl = false;
                                this.rings = new WTGroup[3];
                                this.rotVels = new float[3];
                                if (this.bspRef != null) {
                                    try {
                                        this.rings[0] = (WTGroup) this.bspRef.getObjectByName("gate");
                                        this.rings[1] = (WTGroup) this.bspRef.getObjectByName("gate1");
                                        this.rings[2] = (WTGroup) this.bspRef.getObjectByName("gate2");
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }
                                }
                                try {
                                    this.sphereGroups = new WTGroup[3];
                                    this.sphereModels = new WTModel[3];
                                    this.sphereOpacities = new int[3];
                                    this.sphereScales = new float[3];
                                    int i = 0;
                                    do {
                                        this.sphereGroups[i] = statics.parent.Wt.createGroup();
                                        this.sphereModels[i] = statics.parent.Wt.createSphere(1.0f, 20);
                                        this.sphereModels[i].setTexture(statics.parent.common.getb_phasefieldBitmap());
                                        this.sphereGroups[i].attach(this.sphereModels[i]);
                                        statics.parent.gGlobalNonColl.addObject(this.sphereGroups[i]);
                                        this.sphereScales[i] = 25.0f;
                                        this.sphereOpacities[i] = 0;
                                        this.sphereGroups[i].setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                                        this.sphereGroups[i].setAbsoluteScale(this.sphereScales[i], this.sphereScales[i], this.sphereScales[i]);
                                        this.sphereModels[i].setOpacity(this.sphereOpacities[i]);
                                        this.sphereModels[i].setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                                        this.sphereGroups[i].setConstantRotation((((float) Math.random()) * 2.0f) - 1.0f, (((float) Math.random()) * 2.0f) - 1.0f, (((float) Math.random()) * 2.0f) - 1.0f, ((float) Math.random()) * 360.0f);
                                        i++;
                                    } while (i < 3);
                                } catch (Exception e2) {
                                    e2.printStackTrace();
                                }
                                this.bspRef = null;
                                this.camRotOffset = 20.0f;
                                this.isReady = false;
                                this.state++;
                            }
                            break;
                        case 1:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 4.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.update();
                            this.scratch1.setTo(0.0f, 40.0f, -5.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (30.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) < 1.0f) {
                                this.state++;
                            }
                            break;
                        case 2:
                            this.scratch1.setTo(25.0f, 25.0f, 20.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.5f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (20.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (MathMethods.VectorSquaredDistance(statics.parent.Camera.position, this.scratch1) < 3.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                                this.tf = 1.0f;
                                this.state++;
                                statics.parent.screenFader.init(0, 0, 0, 0, 100.0f, 0);
                                statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                statics.parent.screenFader.killme = false;
                            }
                            break;
                        case 3:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            this.scratch1.setTo(-25.0f, 35.0f, 20.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (statics.parent.screenFader.state == 1) {
                                this.state++;
                                this.isReady = true;
                                this.lsWTLoader.setVisible(true);
                                int i2 = 0;
                                do {
                                    try {
                                        this.rings[i2] = null;
                                        statics.parent.gGlobalNonColl.removeObject(this.sphereGroups[i2]);
                                        this.sphereGroups[i2].detach();
                                        this.sphereGroups[i2] = null;
                                        this.sphereModels[i2].removeTexture();
                                        this.sphereModels[i2] = null;
                                    } catch (Exception e3) {
                                        e3.printStackTrace();
                                    }
                                    i2++;
                                    break;
                                } while (i2 < 3);
                                statics.parent.sounds.playSound(this.sounds[2]);
                            }
                            break;
                        case 4:
                            statics.parent.playerControl = false;
                            if (z) {
                                statics.parent.Camera.setTarget(statics.parent.Ship);
                                this.state++;
                                statics.parent.screenFader.init(0, 0, 0, 255, 100.0f, 2);
                                statics.parent.screenFader.killme = false;
                                this.isReady = false;
                                this.lsWTLoader.addPrompt(this.s_prompt, (statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
                            }
                            break;
                        case 5:
                            if (z) {
                                if (statics.parent.screenFader.p_next == null && statics.parent.screenFader.p_prev == null) {
                                    statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                }
                                statics.parent.Camera.shipHud.clearText();
                                this.lsWTLoader.setVisible(false);
                                this.state++;
                            }
                            break;
                        case 6:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.trails = false;
                            statics.parent.Camera.target = statics.parent.Ship;
                            this.state++;
                            break;
                        case 7:
                            statics.parent.playerControl = true;
                            this.state = -1;
                            break;
                        default:
                            this.state = -1;
                            break;
                    }
                    break;
                case 3:
                    statics.parent.Ship.fHarmTouch = 0.5f;
                    statics.parent.updateBSPs();
                    statics.parent.gameEffectsList.update();
                    statics.parent.gameWeaponsList.update();
                    switch (this.state) {
                        case 0:
                            statics.parent.playerControl = false;
                            this.camRotOffset = 20.0f;
                            this.isReady = false;
                            this.state++;
                            break;
                        case 1:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 2.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            statics.parent.Ship.update();
                            this.scratch1.setTo(5.0f, 5.0f, -30.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 2.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (30.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) < 1.0f) {
                                this.state++;
                            }
                            break;
                        case 2:
                            statics.parent.Ship.trails = true;
                            this.scratch1.setTo(8.0f, 0.0f, -27.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (20.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            statics.parent.Ship.fFlareSize = MathMethods.Clamp(statics.parent.Ship.fFlareSize + (4.0f * statics.timingTick), 0.1f, statics.parent.Ship.fMaxFlareSize);
                            statics.parent.Camera.fRumble -= statics.timingTick;
                            if (statics.parent.Camera.fRumble < 0.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                            }
                            if (MathMethods.VectorSquaredDistance(statics.parent.Camera.position, this.scratch1) < 2.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                                this.tf = 1.0f;
                                this.state++;
                            }
                            break;
                        case 3:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.trails = true;
                            statics.parent.Ship.fFlareSize = MathMethods.Clamp(statics.parent.Ship.fFlareSize + (4.0f * statics.timingTick), 0.1f, statics.parent.Ship.fMaxFlareSize);
                            MathMethods.VectorDifference(this.nShipPos, statics.parent.Ship.position, this.scratch1);
                            this.scratch1.Normalize();
                            this.tf = MathMethods.Clamp(this.tf + (((this.tf * 4.0f) - this.tf) * statics.timingTick), 0.0f, 100.0f);
                            MathMethods.ScaleVector(this.scratch1, this.tf, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 8.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            statics.parent.Ship.update();
                            this.scratch1.setTo(10.0f, -5.0f, 0.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.nShipPos) < 5.0f) {
                                this.state++;
                                this.isReady = true;
                                this.lsWTLoader.setVisible(true);
                            }
                            break;
                        case 4:
                            statics.parent.playerControl = false;
                            if (z) {
                                this.nShipPos.setTo(statics.parent.Ship.respawnPoint);
                                statics.parent.Ship.desiredHeading = statics.parent.Ship.headingTo(this.nShipPos);
                                MathMethods.VectorDifference(this.nShipPos, statics.parent.Ship.position, this.scratch1);
                                statics.parent.Camera.target = null;
                                statics.parent.Camera.position.setTo(this.nShipPos);
                                this.camRotOffset = 0.0f;
                                statics.parent.Camera.lookat(this.nShipPos, statics.parent.Ship.position, this.camRotOffset);
                                this.state++;
                                statics.parent.screenFader.init(0, 0, 0, 255, 100.0f, 2);
                                statics.parent.screenFader.killme = false;
                                this.isReady = false;
                                this.lsWTLoader.addPrompt(this.s_prompt, (statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
                            }
                            break;
                        case 5:
                            if (z) {
                                statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                this.isReady = true;
                                statics.parent.Camera.shipHud.clearText();
                                this.lsWTLoader.setVisible(false);
                                this.state++;
                            }
                            break;
                        case 6:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            statics.parent.Ship.trails = true;
                            MathMethods.VectorDifference(this.nShipPos, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 5.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.desiredHeading = statics.parent.Ship.headingTo(this.nShipPos);
                            MathMethods.VectorSum(this.nShipPos, statics.parent.Camera.camOffset, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 0.5f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset + (10.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.nShipPos) < 5.0f) {
                                this.state++;
                            }
                            break;
                        case 7:
                            statics.parent.playerControl = false;
                            statics.parent.Ship.trails = false;
                            statics.parent.Camera.target = statics.parent.Ship;
                            this.state++;
                            break;
                        case 8:
                            statics.parent.playerControl = true;
                            this.state = -1;
                            break;
                        default:
                            this.state = -1;
                            break;
                    }
                    break;
                case 4:
                    statics.parent.Ship.fHarmTouch = 0.5f;
                    statics.parent.updateBSPs();
                    statics.parent.gameEffectsList.update();
                    statics.parent.gameWeaponsList.update();
                    switch (this.state) {
                        case 0:
                            statics.parent.playerControl = false;
                            statics.parent.SetCursorVis(false);
                            this.camRotOffset = 20.0f;
                            this.isReady = true;
                            statics.parent.sounds.playMusic(null);
                            this.muzak = statics.parent.Wt.createAudioClip("sounds/darkorbit.wmd", statics.READ_TYPE);
                            this.muzak.start(1, 1);
                            statics.parent.incStat(1);
                            statics.parent.setStat(7, Math.min(statics.parent.getStat(7), statics.parent.St_BonkerKills + statics.parent.St_FighterKills + statics.parent.St_HiderKills + statics.parent.St_TurretKills));
                            statics.parent.setStat(5, (int) Math.min(statics.parent.getStat(5), statics.parent.St_Cash));
                            statics.parent.setStat(4, (int) Math.max(statics.parent.getStat(4), statics.parent.St_Cash));
                            this.state++;
                            break;
                        case 1:
                            this.isReady = true;
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            this.position.y = statics.parent.Ship.position.y;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 2.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            statics.parent.Ship.update();
                            this.scratch1.setTo(-30.0f, 30.0f, -30.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 2.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (30.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) < 5.0f) {
                                this.state++;
                                break;
                            }
                        case 2:
                            this.isReady = true;
                            this.scratch1.setTo(-20.0f, 10.0f, -20.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (20.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            statics.parent.Ship.fFlareSize = MathMethods.Clamp(statics.parent.Ship.fFlareSize + (4.0f * statics.timingTick), 0.1f, statics.parent.Ship.fMaxFlareSize);
                            statics.parent.Camera.fRumble -= statics.timingTick;
                            if (statics.parent.Camera.fRumble < 0.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                            }
                            if (MathMethods.VectorSquaredDistance(statics.parent.Camera.position, this.scratch1) < 2.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                                this.tf = 1.0f;
                                this.state = 3;
                                statics.parent.screenFader.init(0, 0, 0, 0, 60.0f, 0);
                                statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                statics.parent.screenFader.killme = false;
                            }
                            break;
                        case 3:
                            this.isReady = true;
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.fFlareSize = MathMethods.Clamp(statics.parent.Ship.fFlareSize + (4.0f * statics.timingTick), 0.1f, statics.parent.Ship.fMaxFlareSize);
                            MathMethods.VectorDifference(this.nShipPos, statics.parent.Ship.position, this.scratch1);
                            this.scratch1.Normalize();
                            this.tf = MathMethods.Clamp(this.tf + (((this.tf * 4.0f) - this.tf) * statics.timingTick), 0.0f, 100.0f);
                            MathMethods.ScaleVector(this.scratch1, this.tf, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 8.0f * statics.timingTick, statics.parent.Ship.velVector);
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            statics.parent.Ship.update();
                            this.scratch1.setTo(0.0f, -5.0f, 0.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.nShipPos) < 5.0f || statics.parent.screenFader.state == 1) {
                                this.state++;
                                this.isReady = false;
                                statics.parent.screenFader.state++;
                                statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position);
                                this.tunnel1 = statics.parent.Wt.createGroupFromFile("models/buildings/Ending1.wssc");
                                this.tunnel2 = statics.parent.Wt.createGroupFromFile("models/buildings/Ending2.wssc");
                                statics.parent.Stage.addObject(this.tunnel1);
                                statics.parent.Stage.addObject(this.tunnel2);
                                this.tunnelLength = 384.0f;
                                this.tunnel1Off = 500.0f;
                                this.tunnel2Off = this.tunnel1Off + this.tunnelLength;
                                this.tunnel1.setPosition(500.0f, 500.0f, this.tunnel1Off);
                                this.tunnel2.setPosition(500.0f, 500.0f, this.tunnel2Off);
                                statics.parent.Camera.setCamDefaultOffsets(0.0f, 15.0f, -40.0f, true);
                                statics.parent.Camera.setTarget(statics.parent.Ship);
                                statics.parent.Stage.setFogEnabled(true);
                                statics.parent.Stage.setFogDensity(100.0f);
                                statics.parent.Stage.setFogColor(0, 0, 0);
                                statics.parent.Stage.setFogStartDistance(50.0f);
                                statics.parent.Stage.setFogStartDistance(128.0f);
                                statics.parent.Stage.setBGColor(0, 0, 0);
                                statics.parent.Ship.position.setTo(500.0f, 500.0f, 500.0f);
                                statics.parent.Ship.container.setPosition(500.0f, 500.0f, 500.0f);
                                this.position.setTo(500.0f, 500.0f, 500.0f);
                                this.shipPos.setTo(500.0f, 500.0f, 500.0f);
                                statics.parent.Ship.container.setOrientation(0.0f, 1.0f, 0.0f, 0.0f);
                                statics.parent.Ship.a_thrustSound.start();
                                statics.parent.Ship.a_thrustSound.setVolume(50);
                                this.shipdestbank = 0.0f;
                                this.shipbank = 0.0f;
                                statics.parent.Camera.shipHud.clearText();
                                this.tunnelPresetCams = new XYZ_Vector[11];
                                this.lastCamOffset = 0;
                                this.tunnelPresetCams[0] = new XYZ_Vector(0.0f, 15.0f, -40.0f);
                                this.tunnelPresetCams[1] = new XYZ_Vector(0.0f, 0.0f, -90.0f);
                                this.tunnelPresetCams[2] = new XYZ_Vector(25.0f, 13.0f, -55.0f);
                                this.tunnelPresetCams[3] = new XYZ_Vector(-25.0f, 18.0f, -50.0f);
                                this.tunnelPresetCams[4] = new XYZ_Vector(-25.0f, -4.0f, -60.0f);
                                this.tunnelPresetCams[5] = new XYZ_Vector(25.0f, -7.0f, -50.0f);
                                this.tunnelPresetCams[6] = new XYZ_Vector(0.0f, 10.0f, 90.0f);
                                this.tunnelPresetCams[7] = new XYZ_Vector(15.0f, 15.0f, 55.0f);
                                this.tunnelPresetCams[8] = new XYZ_Vector(-15.0f, 19.0f, 50.0f);
                                this.tunnelPresetCams[9] = new XYZ_Vector(-30.0f, 10.0f, 4.0f);
                                this.tunnelPresetCams[10] = new XYZ_Vector(30.0f, 35.0f, -4.0f);
                                this.tf = 3.0f;
                                statics.parent.Camera.update();
                                statics.parent.Camera.fOffset = 0.0f;
                                break;
                            }
                        case 4:
                            this.isReady = true;
                            statics.parent.SetCursorVis(false);
                            this.tunnel1Off -= 220.0f * statics.timingTick;
                            this.tunnel2Off -= 220.0f * statics.timingTick;
                            if (this.tunnel1Off < 500.0f - this.tunnelLength) {
                                this.tunnel1Off += this.tunnelLength * 2.0f;
                                this.tunnel1.setConstantRotation(0.0f, 0.0f, 1.0f, (((float) Math.random()) * 360.0f) - 180.0f);
                            }
                            if (this.tunnel2Off < 500.0f - this.tunnelLength) {
                                this.tunnel2Off += this.tunnelLength * 2.0f;
                                this.tunnel2.setConstantRotation(0.0f, 0.0f, 1.0f, (((float) Math.random()) * 360.0f) - 180.0f);
                            }
                            if (this.tunnel1.isLoaded() && this.Exhaust1 == null) {
                                try {
                                    if (statics.parent.Wt.checkVersion("2.1.0.0") < 0) {
                                        this.Exhaust1 = this.tunnel1.getObjectByName("Exhaust1");
                                        this.Exhaust2 = this.tunnel1.getObjectByName("Exhaust2");
                                        this.Exhaust3 = this.tunnel1.getObjectByName("Exhaust3");
                                        this.Exhaust4 = this.tunnel1.getObjectByName("Exhaust4");
                                    } else {
                                        this.Exhaust2 = this.tunnel1.getObjectByName("Exhaust1");
                                        this.Exhaust1 = this.tunnel1.getObjectByName("Exhaust2");
                                        this.Exhaust4 = this.tunnel1.getObjectByName("Exhaust3");
                                        this.Exhaust3 = this.tunnel1.getObjectByName("Exhaust4");
                                    }
                                    this.Exhaust2.setAbsolutePosition(-500.0f, -500.0f, -500.0f);
                                    this.Exhaust4.setAbsolutePosition(-500.0f, -500.0f, -500.0f);
                                    this.Exhaust2.setVisible(false);
                                    this.Exhaust4.setVisible(false);
                                    statics.parent.Ship.container.addObject(this.Exhaust1);
                                    this.scratch1.setTo(statics.parent.Ship.grpFlare.getAbsolutePosition());
                                    this.Exhaust1.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
                                    if (statics.parent.Ship.bSecondFlare) {
                                        statics.parent.Ship.container.addObject(this.Exhaust3);
                                        this.scratch1.setTo(statics.parent.Ship.grpFlare2.getAbsolutePosition());
                                        this.Exhaust3.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
                                    } else {
                                        this.Exhaust3.setAbsolutePosition(-500.0f, -500.0f, -500.0f);
                                    }
                                } catch (Exception e4) {
                                    e4.printStackTrace();
                                }
                            }
                            this.tunnel1.setPosition(500.0f, 500.0f, this.tunnel1Off);
                            this.tunnel2.setPosition(500.0f, 500.0f, this.tunnel2Off);
                            statics.parent.Camera.fRumble = 0.0f;
                            statics.parent.Camera.fOffset = 0.0f;
                            statics.parent.Camera.update();
                            if (this.tf <= 0.0f) {
                                this.tf = (((float) Math.random()) * 2.0f) + 3.2f;
                                int iRandom = (int) (Math.random() * 11.0d);
                                while (iRandom == this.lastCamOffset) {
                                    iRandom = (int) (Math.random() * 11.0d);
                                }
                                this.lastCamOffset = iRandom;
                                statics.parent.Camera.setCamDefaultOffsets(this.tunnelPresetCams[iRandom]);
                                float fRandom = (((float) Math.random()) * 20.0f) - 10.0f;
                                this.shipPos.setTo(500.0f + fRandom, 500.0f + ((((float) Math.random()) * 12.0f) - 6.0f), 500.0f + ((((float) Math.random()) * 20.0f) - 10.0f));
                                this.shipdestbank = (fRandom / 10.0f) * 45.0f;
                                if (Math.random() < 0.2d) {
                                    if (Math.random() < 0.5d) {
                                        this.shipdestbank += 360.0f;
                                    } else {
                                        this.shipdestbank -= 360.0f;
                                    }
                                }
                                statics.parent.Camera.camspeed = (((float) Math.random()) * 1.8f) + 0.05f;
                            } else {
                                this.tf -= statics.timingTick;
                            }
                            MathMethods.AddScaledDifference(this.position, this.shipPos, (statics.timingTick * statics.parent.Camera.camspeed) / 2.0f, this.position);
                            statics.parent.Ship.container.setPosition(this.position.x, this.position.y, this.position.z);
                            this.shipbank += (this.shipdestbank - this.shipbank) * ((statics.timingTick * statics.parent.Camera.camspeed) / 2.0f);
                            statics.parent.Ship.container.setOrientation(0.0f, 0.0f, 1.0f, this.shipbank % 360.0f);
                            TWTIO.menuKey.pressed = z;
                            doCredits();
                            break;
                        default:
                            this.isReady = true;
                            statics.parent.playerControl = true;
                            this.state = -1;
                            break;
                    }
                    break;
                case 5:
                    statics.parent.updateBSPs();
                    statics.parent.gameEffectsList.update();
                    statics.parent.gameWeaponsList.update();
                    switch (this.state) {
                        case 0:
                            statics.parent.playerControl = false;
                            this.rings = new WTGroup[3];
                            this.rotVels = new float[3];
                            if (this.bspRef != null) {
                                try {
                                    this.rings[0] = (WTGroup) this.bspRef.getObjectByName("gate");
                                    this.rings[1] = (WTGroup) this.bspRef.getObjectByName("gate1");
                                    this.rings[2] = (WTGroup) this.bspRef.getObjectByName("gate2");
                                } catch (Exception e5) {
                                    e5.printStackTrace();
                                }
                            }
                            try {
                                this.sphereGroups = new WTGroup[3];
                                this.sphereModels = new WTModel[3];
                                this.sphereOpacities = new int[3];
                                this.sphereScales = new float[3];
                                int i3 = 0;
                                do {
                                    this.sphereGroups[i3] = statics.parent.Wt.createGroup();
                                    this.sphereModels[i3] = statics.parent.Wt.createSphere(1.0f, 20);
                                    this.sphereModels[i3].setTexture(statics.parent.common.getb_phasefieldBitmap());
                                    this.sphereGroups[i3].attach(this.sphereModels[i3]);
                                    statics.parent.gGlobalNonColl.addObject(this.sphereGroups[i3]);
                                    this.sphereScales[i3] = 25.0f;
                                    this.sphereOpacities[i3] = 0;
                                    this.sphereGroups[i3].setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                                    this.sphereGroups[i3].setAbsoluteScale(this.sphereScales[i3], this.sphereScales[i3], this.sphereScales[i3]);
                                    this.sphereModels[i3].setOpacity(this.sphereOpacities[i3]);
                                    this.sphereModels[i3].setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                                    this.sphereGroups[i3].setConstantRotation((((float) Math.random()) * 2.0f) - 1.0f, (((float) Math.random()) * 2.0f) - 1.0f, (((float) Math.random()) * 2.0f) - 1.0f, ((float) Math.random()) * 360.0f);
                                    i3++;
                                } while (i3 < 3);
                            } catch (Exception e6) {
                                e6.printStackTrace();
                            }
                            this.bspRef = null;
                            this.camRotOffset = 20.0f;
                            this.isReady = true;
                            statics.parent.incStat(1);
                            statics.parent.setStat(7, Math.min(statics.parent.getStat(7), statics.parent.St_BonkerKills + statics.parent.St_FighterKills + statics.parent.St_HiderKills + statics.parent.St_TurretKills));
                            statics.parent.setStat(5, (int) Math.min(statics.parent.getStat(5), statics.parent.St_Cash));
                            statics.parent.setStat(4, (int) Math.max(statics.parent.getStat(4), statics.parent.St_Cash));
                            this.state++;
                            break;
                        case 1:
                            this.isReady = true;
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            statics.parent.Ship.desiredHeading = this.nShipHeading;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 4.0f * statics.timingTick, statics.parent.Ship.velVector);
                            this.scratch1.setTo(0.0f, 40.0f, -5.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (30.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) < 1.0f) {
                                this.state++;
                            }
                            break;
                        case 2:
                            this.isReady = true;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 4.0f * statics.timingTick, statics.parent.Ship.velVector);
                            this.scratch1.setTo(25.0f, 25.0f, 20.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.5f * statics.timingTick, statics.parent.Camera.position);
                            this.camRotOffset = MathMethods.Clamp(this.camRotOffset - (20.0f * statics.timingTick), 0.0f, 20.0f);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (MathMethods.VectorSquaredDistance(statics.parent.Camera.position, this.scratch1) < 3.0f) {
                                statics.parent.Camera.fRumble = 0.0f;
                                this.tf = 1.0f;
                                this.state++;
                                statics.parent.screenFader.init(0, 0, 0, 0, 100.0f, 0);
                                statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                statics.parent.screenFader.killme = false;
                            }
                            break;
                        case 3:
                            this.isReady = true;
                            statics.parent.playerControl = false;
                            statics.parent.Ship.isHit = true;
                            statics.parent.Ship.setVel = 0.0f;
                            MathMethods.VectorDifference(this.position, statics.parent.Ship.position, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Ship.velVector, this.scratch1, 4.0f * statics.timingTick, statics.parent.Ship.velVector);
                            this.scratch1.setTo(-25.0f, 35.0f, 20.0f);
                            MathMethods.VectorSum(this.position, this.scratch1, this.scratch1);
                            MathMethods.AddScaledDifference(statics.parent.Camera.position, this.scratch1, 1.0f * statics.timingTick, statics.parent.Camera.position);
                            statics.parent.Camera.lookat(statics.parent.Camera.position, statics.parent.Ship.position, this.camRotOffset);
                            statics.parent.Camera.target = null;
                            doRings();
                            if (statics.parent.screenFader.state == 1) {
                                this.state++;
                                this.isReady = true;
                                this.lsWTLoader.setVisible(true);
                                this.lsWTLoader.showBar(false);
                                resetRings();
                                int i4 = 0;
                                do {
                                    try {
                                        this.rings[i4] = null;
                                        statics.parent.gGlobalNonColl.removeObject(this.sphereGroups[i4]);
                                        this.sphereGroups[i4].detach();
                                        this.sphereGroups[i4] = null;
                                        this.sphereModels[i4].removeTexture();
                                        this.sphereModels[i4] = null;
                                    } catch (Exception e7) {
                                        e7.printStackTrace();
                                    }
                                    i4++;
                                    break;
                                } while (i4 < 3);
                                statics.b_eod = true;
                                TWTIO.menuKey.pressed = true;
                            }
                            break;
                        case 4:
                            this.isReady = true;
                            this.lsWTLoader.setVisible(false);
                            this.lsWTLoader.destroyLoadScreen();
                            statics.parent.Ship.trails = false;
                            statics.parent.Camera.target = statics.parent.Ship;
                            this.isReady = true;
                            statics.parent.playerControl = true;
                            statics.parent.screenFader.state++;
                            statics.parent.Ship.velVector.Reset();
                            statics.parent.Ship.setVel = 0.0f;
                            statics.parent.SetCursorVis(true);
                            statics.parent.telePos = statics.parent.Ship.respawnPoint;
                            this.state++;
                            break;
                        default:
                            this.state = -1;
                            break;
                    }
                    break;
                default:
                    switch (this.state) {
                        case 0:
                            this.lsWTLoader.setVisible(true);
                            this.isReady = false;
                            this.state++;
                            break;
                        case 1:
                            this.state++;
                            this.isReady = true;
                            break;
                        case 2:
                            if (z) {
                                statics.parent.Camera.setTarget(statics.parent.Ship);
                                this.state++;
                                statics.parent.screenFader.init(0, 0, 0, 255, 100.0f, 2);
                                statics.parent.screenFader.killme = false;
                                this.lsWTLoader.addPrompt(this.s_prompt, (statics.screenX - 640) / 2, (statics.screenY - 480) / 2);
                                this.isReady = false;
                            }
                            break;
                        case 3:
                            if (z) {
                                statics.parent.gameEffectsList.add(statics.parent.screenFader);
                                statics.parent.Camera.shipHud.clearText();
                                this.lsWTLoader.setVisible(false);
                                this.state++;
                            }
                            break;
                        case 4:
                            this.state++;
                            break;
                        case 5:
                            this.state = -1;
                            break;
                        default:
                            this.state = -1;
                            break;
                    }
                    break;
            }
        } catch (Exception e8) {
            e8.printStackTrace();
        }
        return this.state;
    }

    private void resetRings() {
        int i = 0;
        do {
            try {
                if (this.rings[i] != null) {
                    switch (i) {
                        case 0:
                            this.rotVels[i] = 0.0f;
                            this.rings[i].setOrientation(1.0f, 0.0f, 0.0f, this.rotVels[i]);
                            break;
                        case 1:
                            this.rotVels[i] = 0.0f;
                            this.rings[i].setOrientation(0.0f, 1.0f, 0.0f, this.rotVels[i]);
                            break;
                        case 2:
                            this.rotVels[i] = 0.0f;
                            this.rings[i].setOrientation(1.0f, 0.0f, 0.0f, this.rotVels[i]);
                            break;
                    }
                }
                i++;
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        } while (i < 3);
    }

    private void doRings() {
        WTAudioClip wTAudioClipPlaySound;
        int i = 0;
        do {
            try {
                if (this.rings[i] != null) {
                    switch (i) {
                        case 0:
                            float[] fArr = this.rotVels;
                            int i2 = i;
                            fArr[i2] = fArr[i2] + (3.0f * statics.timingTick);
                            if (this.rotVels[i] > 20.0f) {
                                this.rotVels[i] = 20.0f;
                            }
                            this.rings[i].setRotation(1.0f, 0.0f, 0.0f, this.rotVels[i]);
                            break;
                        case 1:
                            float[] fArr2 = this.rotVels;
                            int i3 = i;
                            fArr2[i3] = fArr2[i3] + (5.0f * statics.timingTick);
                            if (this.rotVels[i] > 30.0f) {
                                this.rotVels[i] = 30.0f;
                            }
                            this.rings[i].setRotation(0.0f, 1.0f, 0.0f, this.rotVels[i]);
                            break;
                        case 2:
                            float[] fArr3 = this.rotVels;
                            int i4 = i;
                            fArr3[i4] = fArr3[i4] + (7.0f * statics.timingTick);
                            if (this.rotVels[i] > 40.0f) {
                                this.rotVels[i] = 40.0f;
                            }
                            this.rings[i].setRotation(1.0f, 0.0f, 0.0f, this.rotVels[i]);
                            break;
                    }
                }
                if (this.ringRot[i] < 180.0f && this.ringRot[i] + this.rotVels[i] >= 180.0f && (wTAudioClipPlaySound = statics.parent.sounds.playSound(this.sounds[0])) != null) {
                    wTAudioClipPlaySound.setVolume((int) this.fRingVol);
                }
                float[] fArr4 = this.ringRot;
                int i5 = i;
                fArr4[i5] = fArr4[i5] + this.rotVels[i];
                float[] fArr5 = this.ringRot;
                int i6 = i;
                fArr5[i6] = fArr5[i6] % 360.0f;
                i++;
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        } while (i < 3);
        this.fRingVol += 15.0f * statics.timingTick;
        if (this.fRingVol > 127.0f) {
            this.fRingVol = 127.0f;
        }
        doSpheres();
    }

    private void doSpheres() {
        int i = 0;
        do {
            try {
                switch (i) {
                    case 0:
                        float[] fArr = this.sphereScales;
                        int i2 = i;
                        fArr[i2] = fArr[i2] - (10.0f * statics.timingTick);
                        this.sphereOpacities[i] = (int) (r0[r1] + (100.0f * statics.timingTick));
                        break;
                    case 1:
                        float[] fArr2 = this.sphereScales;
                        int i3 = i;
                        fArr2[i3] = fArr2[i3] - (20.0f * statics.timingTick);
                        this.sphereOpacities[i] = (int) (r0[r1] + (200.0f * statics.timingTick));
                        break;
                    case 2:
                        float[] fArr3 = this.sphereScales;
                        int i4 = i;
                        fArr3[i4] = fArr3[i4] - (6.0f * statics.timingTick);
                        this.sphereOpacities[i] = (int) (r0[r1] + (60.0f * statics.timingTick));
                        break;
                }
                if (this.sphereScales[i] < 2.0f) {
                    this.sphereScales[i] = 25.0f;
                    this.sphereOpacities[i] = 0;
                }
                if (this.sphereOpacities[i] > 255) {
                    this.sphereOpacities[i] = 255;
                }
                if (this.sphereGroups[i] != null) {
                    this.sphereGroups[i].setAbsoluteScale(this.sphereScales[i], this.sphereScales[i], this.sphereScales[i]);
                }
                if (this.sphereModels[i] != null) {
                    this.sphereModels[i].setOpacity(this.sphereOpacities[i]);
                }
                i++;
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        } while (i < 3);
        this.fHumDel -= statics.timingTick;
        this.fHumVol = Math.min(this.fHumVol + (statics.timingTick * 70.0f), 127.0f);
        if (this.fHumDel < 0.0f) {
            this.fHumDel = 0.38f;
            WTAudioClip wTAudioClipPlaySound = statics.parent.sounds.playSound(this.sounds[1]);
            if (wTAudioClipPlaySound != null) {
                wTAudioClipPlaySound.setVolume((int) this.fHumVol);
            }
        }
    }

    private void deleteCredits() {
        if (this.drpName != null) {
            this.drpName.deleteFromGameCam();
        }
        if (this.drpJob != null) {
            this.drpJob.deleteFromGameCam();
        }
    }

    private void doCredits() {
        String scriptSettingChildName;
        switch (this.creditsState) {
            case 0:
                this.numjobs = statics.messageScript.getScriptChildCount("/credits");
                this.drpJob = new TMOBILEDROP();
                this.drpName = new TMOBILEDROP();
                this.fntLD = new TFONT(statics.parent.Wt, "art/fonts/18ptlightdark.wcfg");
                this.fntDL = new TFONT(statics.parent.Wt, "art/fonts/18ptdarklight.wcfg");
                this.creditsState++;
                break;
            case 1:
                break;
            case 2:
                if (!this.drpName.update() || !(this.credscrolling || this.drpJob.update())) {
                    if (this.credscrolling) {
                        this.creditsState = 5;
                        this.credDelay = 1.0f;
                        if (this.currentJob >= this.numjobs) {
                            this.credDelay += 6.0f;
                            return;
                        }
                        return;
                    }
                    int iMin = (int) Math.min(0.0f - this.drpName.y2, 0.0f - this.drpJob.y2);
                    this.drpName.slideTo((int) this.drpName.x1, iMin, 1.0f);
                    this.drpJob.slideTo((int) this.drpJob.x1, iMin, 1.0f);
                    this.credDelay = 4.0f;
                    this.creditsState++;
                    return;
                }
                return;
            case 3:
                if (this.credDelay <= 0.0f) {
                    this.creditsState++;
                    return;
                } else {
                    this.credDelay -= statics.timingTick;
                    return;
                }
            case 4:
                if (!this.drpName.update() || !this.drpJob.update()) {
                    this.credDelay = 1.0f;
                    if (this.currentJob >= this.numjobs) {
                        this.credDelay += 6.0f;
                    }
                    this.creditsState++;
                    return;
                }
                return;
            case 5:
                if (this.credDelay > 0.0f) {
                    this.credDelay -= statics.timingTick;
                    return;
                }
                if (this.currentJob > this.numjobs) {
                    this.currentJob = 0;
                }
                this.creditsState = 1;
                return;
            default:
                return;
        }
        if (!this.fntLD.isLoaded() || !this.fntDL.isLoaded()) {
            return;
        }
        String string = "";
        if (this.currentJob <= this.numjobs) {
            scriptSettingChildName = statics.messageScript.getScriptSettingChildName("/credits", this.currentJob);
            String string2 = new StringBuffer().append("/credits/").append(scriptSettingChildName).toString();
            int scriptChildCount = statics.messageScript.getScriptChildCount("/credits", this.currentJob);
            this.currentName = 0;
            while (this.currentName < scriptChildCount) {
                string = new StringBuffer().append(string).append(statics.messageScript.getScriptSetting(string2, this.currentName)).append(" \\n ").toString();
                this.currentName++;
            }
            System.out.println(new StringBuffer().append(scriptSettingChildName).append(": ").append(string).toString());
        } else {
            scriptSettingChildName = "scrolling";
            long j = statics.parent.St_Time / 1000;
            string = new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append("Congratulations, ").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(statics.parent.iDifficulty).append("/name").toString())).append("! \\n \\n ").toString()).append("Mission Time \\n \\n ").append((int) (j / 3600)).append(":").append((int) ((j % 3600) / 60)).append(":").append((int) (j % 60)).append(" \\n \\n \\n ").toString()).append("Kill breakdown \\n \\n ").toString()).append("Bruisers     ").append(statics.parent.St_BonkerKills).append(" \\n ").toString()).append("Bloodwasps   ").append(statics.parent.St_FighterKills).append(" \\n ").toString()).append("Demonseeds   ").append(statics.parent.St_HiderKills).append(" \\n ").toString()).append("Turrets      ").append(statics.parent.St_TurretKills).append(" \\n \\n \\n ").toString()).append("Malidium Collected: ").append((int) statics.parent.St_Cash).append(" \\n \\n \\n ").toString()).append("Ships Lost: ").append(statics.parent.St_Deaths).toString();
        }
        this.currentJob++;
        if (this.drpName != null) {
            this.drpName.deleteFromGameCam();
        }
        if (this.drpJob != null) {
            this.drpJob.deleteFromGameCam();
        }
        if (scriptSettingChildName.toLowerCase().startsWith("scrolling")) {
            this.credscrolling = true;
            TFONT tfont = this.fntDL;
            int textHeight = tfont.getTextHeight(string, 400, true);
            WTBitmap wTBitmapRenderText = tfont.RenderText(string, null, 400, textHeight);
            this.drpName.addToGameCam(wTBitmapRenderText);
            this.drpName.calcSizes();
            wTBitmapRenderText.setColorKey(0, 0, 0);
            this.drpName.setPosition(((statics.screenX - 640) / 2) + 110, statics.screenY);
            this.drpName.slideTo((int) this.drpName.x1, 0 - textHeight, ((textHeight + statics.screenY) * 12.0f) / statics.screenY);
        } else {
            this.credscrolling = false;
            TFONT tfont2 = this.fntLD;
            int stringPixelWidth = tfont2.getStringPixelWidth(scriptSettingChildName);
            WTBitmap wTBitmapRenderText2 = tfont2.RenderText(scriptSettingChildName, null, stringPixelWidth, tfont2.getTextHeight(scriptSettingChildName, stringPixelWidth, true));
            this.drpJob.addToGameCam(wTBitmapRenderText2);
            this.drpJob.calcSizes();
            wTBitmapRenderText2.setColorKey(0, 0, 0);
            TFONT tfont3 = this.fntDL;
            int stringPixelWidth2 = tfont3.getStringPixelWidth(string);
            WTBitmap wTBitmapRenderText3 = tfont3.RenderText(string, null, stringPixelWidth2, tfont3.getTextHeight(string, stringPixelWidth2, true));
            this.drpName.addToGameCam(wTBitmapRenderText3);
            this.drpName.calcSizes();
            wTBitmapRenderText3.setColorKey(0, 0, 0);
            this.drpJob.setPosition(0 - this.drpJob.width, 200.0f);
            this.drpJob.slideTo((statics.screenX / 2) - this.drpJob.width, 200, 2.0f);
            this.drpName.setPosition(statics.screenX, 200.0f);
            this.drpName.slideTo((statics.screenX / 2) + 5, 200, 2.0f);
        }
        this.creditsState++;
    }

    public void delete() {
        if (statics.parent.Camera.shipHud != null) {
            statics.parent.Camera.shipHud.setVisible(true);
        }
        deleteCredits();
        if (this.muzak != null) {
            this.muzak.stop();
        }
        this.muzak = null;
        this.shipPos = null;
        this.position = null;
        if (this.Exhaust1 != null) {
            statics.parent.Ship.container.removeObject(this.Exhaust1);
        }
        if (this.Exhaust3 != null) {
            statics.parent.Ship.container.removeObject(this.Exhaust3);
        }
        if (this.tunnel1 != null) {
            statics.parent.Stage.removeObject(this.tunnel1);
        }
        this.tunnel1 = null;
        if (this.tunnel2 != null) {
            statics.parent.Stage.removeObject(this.tunnel2);
        }
        this.tunnel2 = null;
        if (this.lsWTLoader != null) {
            this.lsWTLoader.destroyLoadScreen();
        }
        this.lsWTLoader = null;
        if (this.fntDL != null) {
            this.fntDL.delete();
        }
        if (this.fntLD != null) {
            this.fntLD.delete();
        }
        this.fntDL = null;
        this.fntLD = null;
    }

    public void SetLoadingText(String str) {
        if (this.lsWTLoader != null) {
            this.lsWTLoader.SetLoadingText(str);
        }
    }
}
