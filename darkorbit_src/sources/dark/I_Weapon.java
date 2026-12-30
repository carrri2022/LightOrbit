package dark;

import java.util.Hashtable;
import pStats.cDarkItemStats;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;
import wildtangent.webdriver.WTAudioClip;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCollisionInfo;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTSurfaceShader;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/I_Weapon.class */
public class I_Weapon extends Item implements WTConstants {
    WTModel shotModel;
    private WTGroup shotGroup;
    WTGroup grpFlame;
    WTLight lgtFlash;
    long w_lastFire;
    long w_fireInterval;
    int targetSelectMask;
    int cR;
    int cG;
    int cB;
    private int spec_firedCount;
    private int w_remaining;
    private int burstQuantity;
    private int w_manaCost;
    private int w_damage;
    private int w_lastTarget;
    private float w_range;
    private float w_velocity;
    private float w_power;
    private float w_minPower;
    private float w_maxPower;
    private float[] w_lightningoffsets;
    private float w_textureOffset;
    private float w_lightningHalfWidth;
    private float fadeTime;
    private float tFloat;
    private float chkrnge;
    private boolean w_bool;
    private boolean tReturn;
    private boolean tBool;
    private boolean bLightOn;
    private XYZ_Vector w_tVec;
    private Object tData;
    private WTCollisionInfo tColl;
    private XYZ_Vector tXYZ;
    private XYZ_Vector tVector;
    private XYZ_Vector tVector2;
    private WSP_Missile child;
    private I_Weapon warhead;
    private String soundFile1;
    private String soundFile2;
    private static Hashtable shaders;
    private static int i_shaders = 0;

    boolean fire(object objectVar, boolean z, XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, object objectVar2) {
        this.tBool = false;
        if (this.w_lastFire + this.w_fireInterval < statics.currentTime || z) {
            this.tBool = doFire(objectVar, z, xYZ_Vector, f, xYZ_Vector2, objectVar2);
            if (this.tBool) {
                this.w_lastFire = statics.currentTime;
            }
        }
        return this.tBool;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public I_Weapon(int i) {
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader2;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader3;
        super(i);
        try {
            if (i_shaders == 0) {
                shaders = new Hashtable();
                i_shaders = statics.parent.Wt.checkVersion("2.1") >= 0 ? 1 : 2;
                if (i_shaders == 1) {
                    statics.parent.Wt.designedForVersion("2.1");
                }
            }
            this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(this.itemId.id).toString());
            this.cB = 255;
            this.cG = 255;
            this.cR = 255;
            this.spec_firedCount = 0;
            this.targetSelectMask = 1922;
            this.itemId.ammo = 1;
            this.w_lastTarget = -1;
            this.w_tVec = new XYZ_Vector();
            this.tXYZ = new XYZ_Vector();
            this.tVector = new XYZ_Vector();
            this.tVector2 = new XYZ_Vector();
            this.w_fireInterval = 0L;
            this.w_range = 3.0f;
            this.w_manaCost = 0;
            this.w_damage = 20;
            this.w_velocity = 60.0f;
            this.fadeTime = 500.0f;
            this.w_lastFire = 0L;
            applyStats();
            try {
                object objectVar = (object) statics.parent.common.getItem(this.itemId.id);
                if (objectVar != null) {
                    objectVar.destruct();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            switch (i) {
                case 101:
                case 105:
                case 106:
                case 109:
                case 201:
                case 202:
                case 204:
                case 301:
                case 701:
                case 705:
                case 711:
                case 715:
                case 721:
                case 725:
                case 731:
                case 735:
                case 741:
                case 745:
                case 751:
                case 755:
                default:
                    applyStats();
                    return;
                case 102:
                case 702:
                case 712:
                case 722:
                case 732:
                case 742:
                case 752:
                    this.w_textureOffset = 0.0f;
                    this.shotModel = statics.parent.Wt.createPatch(2, 3, 2.5f, 0.5f, -1.25f, 0.5f);
                    this.shotModel.setName("beamlaser patch");
                    WTBitmap wTBitmap = statics.parent.common.getb_beamlaserBitmap();
                    if (i_shaders == 1) {
                        Object obj = shaders.get(wTBitmap);
                        if (obj == null) {
                            wTSurfaceShaderCreateSurfaceShader3 = statics.parent.Wt.createSurfaceShader();
                            wTSurfaceShaderCreateSurfaceShader3.setNumLayers(1);
                            wTSurfaceShaderCreateSurfaceShader3.setFrameBufferOperation(5);
                            wTSurfaceShaderCreateSurfaceShader3.setLayerSource(0, 2);
                            wTSurfaceShaderCreateSurfaceShader3.setLayerType(0, 3);
                            wTSurfaceShaderCreateSurfaceShader3.setTexture(0, wTBitmap);
                            shaders.put(wTBitmap, wTSurfaceShaderCreateSurfaceShader3);
                        } else {
                            wTSurfaceShaderCreateSurfaceShader3 = (WTSurfaceShader) obj;
                        }
                        this.shotModel.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader3);
                    } else {
                        this.shotModel.setTexture(wTBitmap);
                    }
                    this.shotModel.setPatchAreaUV(0, 0, 1, 1, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                    this.shotModel.setPatchAreaUV(0, 1, 1, 2, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                    this.shotModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                    this.shotModel.setPatchPtPos(0, 2, -0.55f, 0.0f, -0.5f);
                    this.shotModel.setPatchPtPos(1, 2, 0.55f, 0.0f, -0.5f);
                    applyStats();
                    return;
                case 103:
                    try {
                        this.shotModel = statics.parent.assets.getModel("models/effects/vulcan_flame.wt");
                        WTBitmap wTBitmap2 = statics.parent.common.getb_vulcanFlameBitmap();
                        if (i_shaders == 1) {
                            Object obj2 = shaders.get(wTBitmap2);
                            if (obj2 == null) {
                                wTSurfaceShaderCreateSurfaceShader = statics.parent.Wt.createSurfaceShader();
                                wTSurfaceShaderCreateSurfaceShader.setNumLayers(1);
                                wTSurfaceShaderCreateSurfaceShader.setFrameBufferOperation(5);
                                wTSurfaceShaderCreateSurfaceShader.setLayerSource(0, 2);
                                wTSurfaceShaderCreateSurfaceShader.setLayerType(0, 3);
                                wTSurfaceShaderCreateSurfaceShader.setTexture(0, wTBitmap2);
                                shaders.put(wTBitmap2, wTSurfaceShaderCreateSurfaceShader);
                            } else {
                                wTSurfaceShaderCreateSurfaceShader = (WTSurfaceShader) obj2;
                            }
                            this.shotModel.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader);
                        } else {
                            this.shotModel.setTexture(wTBitmap2);
                        }
                        this.shotModel.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                        this.lgtFlash = statics.parent.Wt.createLight(1);
                        this.lgtFlash.setName("vulcan lightflash");
                        this.lgtFlash.setPosition(0.0f, 2.0f, 4.0f);
                        this.lgtFlash.setLinearAttenuation(0.05f);
                        this.lgtFlash.setConstantAttenuation(0.5f);
                        this.lgtFlash.setQuadraticAttenuation(0.005f);
                        this.lgtFlash.setCollisionMask(0);
                        this.lgtFlash.setRange(25.0f);
                        this.lgtFlash.setColor(85, 67, 33);
                        this.shotGroup = statics.parent.Wt.createGroup();
                        this.shotGroup.setName("vulcan shotGroup");
                        statics.parent.gGlobalNonColl.addObject(this.shotGroup);
                        this.shotGroup.setVisible(false);
                        this.shotGroup.attach(this.shotModel);
                        this.shotGroup.setCollisionMask(0);
                        break;
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                    applyStats();
                    return;
                case 104:
                    this.shotModel = statics.parent.Wt.createCylinder(1.0f, 0.2f, 5, 3);
                    this.shotModel.setName("railgun cylinder");
                    this.shotModel.setColor(255, 255, 255);
                    this.shotModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                    this.shotGroup = statics.parent.Wt.createGroup();
                    this.shotGroup.setName("railgun shotGroup");
                    statics.parent.gGlobalNonColl.addObject(this.shotGroup);
                    this.shotGroup.setVisible(false);
                    this.shotGroup.attach(this.shotModel);
                    this.shotGroup.setCollisionMask(0);
                    this.shotGroup.setCollisionBox(-1.5f, 1.5f, -1.5f, 1.5f, -1.5f, 1.5f);
                    applyStats();
                    return;
                case 108:
                case 708:
                case 718:
                case 728:
                case 738:
                case 748:
                case 758:
                    try {
                        this.w_lightningHalfWidth = 1.75f;
                        if (i == 728) {
                            this.w_lightningHalfWidth = 2.0f;
                        }
                        if (i == 738) {
                            this.w_lightningHalfWidth = 2.25f;
                        }
                        if (i == 748) {
                            this.w_lightningHalfWidth = 2.75f;
                        }
                        this.w_lightningoffsets = new float[11];
                        this.shotModel = statics.parent.Wt.createPatch(2, 11, this.w_lightningHalfWidth * 2.0f, 0.1f, 0.0f - this.w_lightningHalfWidth, 0.5f);
                        this.shotModel.setName("lightning shotModel");
                        this.shotModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                        WTBitmap wTBitmap3 = statics.parent.common.getb_lightningBitmap();
                        if (i_shaders == 1) {
                            Object obj3 = shaders.get(wTBitmap3);
                            if (obj3 == null) {
                                wTSurfaceShaderCreateSurfaceShader2 = statics.parent.Wt.createSurfaceShader();
                                wTSurfaceShaderCreateSurfaceShader2.setNumLayers(1);
                                wTSurfaceShaderCreateSurfaceShader2.setFrameBufferOperation(5);
                                wTSurfaceShaderCreateSurfaceShader2.setLayerSource(0, 2);
                                wTSurfaceShaderCreateSurfaceShader2.setLayerType(0, 3);
                                wTSurfaceShaderCreateSurfaceShader2.setTexture(0, wTBitmap3);
                                shaders.put(wTBitmap3, wTSurfaceShaderCreateSurfaceShader2);
                            } else {
                                wTSurfaceShaderCreateSurfaceShader2 = (WTSurfaceShader) obj3;
                            }
                            this.shotModel.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader2);
                        } else {
                            this.shotModel.setTexture(wTBitmap3);
                        }
                    } catch (Exception e3) {
                        e3.printStackTrace();
                    }
                    applyStats();
                    return;
                case 203:
                    this.w_remaining = 0;
                    this.burstQuantity = 4;
                    this.targetSelectMask = 1920;
                    applyStats();
                    return;
                case 205:
                    this.warhead = (I_Weapon) statics.newItem(303);
                    applyStats();
                    return;
                case 206:
                    this.warhead = (I_Weapon) statics.newItem(303);
                    applyStats();
                    return;
                case 207:
                    this.targetSelectMask = 0;
                    this.warhead = (I_Weapon) statics.newItem(303);
                    applyStats();
                    return;
                case 208:
                    this.warhead = (I_Weapon) statics.newItem(303);
                    applyStats();
                    return;
                case 209:
                    this.targetSelectMask = 0;
                    applyStats();
                    return;
                case 303:
                    this.w_damage = 100;
                    this.w_range = 15.0f;
                    applyStats();
                    return;
                case 719:
                case 729:
                case 739:
                    statics.parent.common.getb_poisongasParticle();
                    applyStats();
                    return;
            }
        } catch (Exception e4) {
            e4.printStackTrace();
        }
        e4.printStackTrace();
    }

    boolean doFire(object objectVar, boolean z, XYZ_Vector xYZ_Vector, float f, XYZ_Vector xYZ_Vector2, object objectVar2) {
        object objectVar3;
        object objectVar4;
        object objectVar5;
        if (applyStats() != 1) {
            return false;
        }
        try {
            this.tReturn = false;
            if (xYZ_Vector2 != null) {
                xYZ_Vector2.y = 0.0f;
            }
            switch (this.itemId.id) {
                case 101:
                case 701:
                case 711:
                case 721:
                case 731:
                case 741:
                case 751:
                    if (!z && objectVar.engine.e_mana >= this.w_manaCost) {
                        statics.parent.sounds.playSound(this.soundFile1, 80);
                        WP_Projectile wP_Projectile = (WP_Projectile) statics.parent.common.getItem(this.itemId.id);
                        wP_Projectile.theModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                        MathMethods.VectorSum(objectVar.velVector, this.w_tVec, this.w_tVec);
                        wP_Projectile.init(this.w_range, xYZ_Vector, f, this.w_tVec, 1.0f, this.w_velocity + objectVar.setVel);
                        wP_Projectile.collisionCheckType = 1;
                        wP_Projectile.spawnerID = objectVar.id;
                        wP_Projectile.team = objectVar.team;
                        wP_Projectile.damageOutput = this.w_damage;
                        wP_Projectile.collisionCheckMask = objectVar.childCollisionCheckMask;
                        statics.parent.gameWeaponsList.add(wP_Projectile);
                        objectVar.engine.e_mana -= this.w_manaCost;
                        this.tReturn = true;
                    }
                    break;
                case 102:
                case 702:
                case 712:
                case 722:
                case 732:
                case 742:
                case 752:
                    if (z || objectVar.engine.e_mana < this.w_manaCost * statics.timingTick) {
                        if (this.currentSound != null) {
                            this.currentSound.stop();
                            this.currentSound = null;
                        }
                        if (this.w_bool) {
                            this.w_bool = false;
                            statics.parent.gGlobalNonColl.removeObject(this.shotGroup);
                            this.shotGroup.detach();
                            statics.parent.common.putGroup(this.shotGroup);
                            this.shotGroup = null;
                        }
                        this.tReturn = false;
                    } else {
                        if (!this.w_bool) {
                            this.w_bool = true;
                            if (this.shotGroup == null) {
                                this.shotGroup = statics.parent.common.getGroup();
                            } else {
                                statics.alert("Hey! beam laser had group");
                            }
                            this.shotGroup.setName("beamlaser shotGroup");
                            this.shotGroup.attach(this.shotModel);
                            this.shotGroup.setCollisionBox(-0.5f, 0.5f, -0.5f, 0.5f, -0.5f, 0.5f);
                            statics.parent.gGlobalNonColl.addObject(this.shotGroup);
                        }
                        this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                        if (this.currentSound != null) {
                            this.currentSound.setVolume(127);
                        }
                        this.chkrnge = CollisionFunctions.checkLandscape(xYZ_Vector, this.w_range, xYZ_Vector2, 5.0f);
                        if (this.chkrnge == -1.0f) {
                            this.chkrnge = this.w_range;
                        }
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.chkrnge, this.w_tVec);
                        this.shotGroup.setOrientation(0.0f, 1.0f, 0.0f, f);
                        this.shotGroup.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        this.tXYZ.setTo(xYZ_Vector.x + this.w_tVec.x, xYZ_Vector.y, xYZ_Vector.z + this.w_tVec.z);
                        this.tColl = this.shotGroup.checkCollision(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z, false, objectVar.childCollisionCheckMask + 1);
                        if (this.tColl != null) {
                            this.tXYZ.setTo(this.tColl.getNewPosition());
                            this.tData = this.tColl.getHitObject().getUserData();
                            if ((this.tData instanceof object) && (objectVar5 = (object) this.tData) != objectVar && objectVar5.team != 3 && objectVar5.team != objectVar.team) {
                                objectVar5.hitFor((int) (this.w_damage * statics.timingTick));
                            }
                            this.tData = null;
                            fx_Spark.spawn(this.tXYZ);
                            statics.parent.sounds.playSound(this.soundFile2, 100);
                        } else if (this.chkrnge < this.w_range) {
                            fx_Spark.spawn(this.tXYZ);
                        }
                        this.w_textureOffset += 2.0f * statics.timingTick;
                        if (this.w_textureOffset > 1.0f) {
                            this.w_textureOffset = 0.0f;
                        }
                        this.shotModel.setPatchAreaUV(0, 0, 1, 1, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                        this.shotModel.setPatchAreaUV(0, 1, 1, 2, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                        MathMethods.VectorDifference(this.tXYZ, xYZ_Vector, this.w_tVec);
                        this.shotGroup.setAbsoluteScale(1.0f, 1.0f, this.w_tVec.Length());
                        MathMethods.AddScaled(xYZ_Vector, this.w_tVec, 0.5f, xYZ_Vector);
                        this.shotGroup.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                        this.tReturn = true;
                    }
                    break;
                case 103:
                    if (z || objectVar.engine.e_mana < this.w_manaCost) {
                        if (this.grpFlame != null) {
                            this.grpFlame.setVisible(false);
                        }
                        this.w_bool = false;
                    } else {
                        statics.parent.sounds.playSound(Math.random() < 0.5d ? this.soundFile1 : this.soundFile2);
                        this.chkrnge = CollisionFunctions.checkLandscape(xYZ_Vector, this.w_range, xYZ_Vector2, 5.0f);
                        if (this.chkrnge == -1.0f) {
                            this.chkrnge = this.w_range;
                        }
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.chkrnge, this.w_tVec);
                        this.shotGroup.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        this.tXYZ.setTo(xYZ_Vector.x + this.w_tVec.x, xYZ_Vector.y, xYZ_Vector.z + this.w_tVec.z);
                        this.tColl = this.shotGroup.checkCollision(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z, false, objectVar.childCollisionCheckMask + 1);
                        if (this.tColl != null) {
                            this.tXYZ.setTo(this.tColl.getNewPosition());
                            this.tData = this.tColl.getHitObject().getUserData();
                            if ((this.tData instanceof object) && (objectVar4 = (object) this.tData) != objectVar && objectVar4.team != 3 && objectVar4.team != objectVar.team) {
                                objectVar4.hitFor(this.w_damage + ((objectVar.engine.e_mana / 1000.0f) * 10.0f));
                                this.w_tVec.Reset();
                            }
                            this.tData = null;
                            for (int i = 0; i < statics.iSparksPerProjectile; i++) {
                                fx_Spark.spawn(this.tXYZ);
                            }
                        } else if (this.chkrnge < this.w_range) {
                            for (int i2 = 0; i2 < statics.iSparksPerProjectile; i2++) {
                                fx_Spark.spawn(this.tXYZ);
                            }
                        }
                        objectVar.engine.e_mana -= this.w_manaCost;
                        this.tReturn = true;
                        this.w_bool = true;
                        this.tFloat = (((float) Math.random()) * 0.7f) + 1.0f;
                        if (this.grpFlame != null) {
                            this.grpFlame.setVisible(true);
                            this.grpFlame.setAbsoluteScale(this.tFloat, this.tFloat, this.tFloat);
                            this.grpFlame.setOrientation(0.0f, 0.0f, 1.0f, (((float) Math.random()) * 90.0f) - 45.0f);
                        }
                    }
                    break;
                case 104:
                    if (!z && objectVar.engine.e_mana >= this.w_manaCost) {
                        statics.parent.sounds.playSound(this.soundFile1);
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.w_range, this.w_tVec);
                        this.shotGroup.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        this.shotGroup.setOrientation(0.0f, 1.0f, 0.0f, f);
                        this.shotGroup.setAbsoluteScale(1.0f, 1.0f, 1.0f);
                        this.shotGroup.setRotation(1.0f, 0.0f, 0.0f, 90.0f);
                        this.tXYZ.setTo(xYZ_Vector.x + this.w_tVec.x, xYZ_Vector.y, xYZ_Vector.z + this.w_tVec.z);
                        this.w_tVec.Normalize();
                        this.tColl = this.shotGroup.checkCollision(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z, false, objectVar.childCollisionCheckMask);
                        while (this.tColl != null) {
                            this.tData = this.tColl.getHitObject().getUserData();
                            this.tVector.setTo(this.tColl.getNewPosition());
                            if ((this.tData instanceof object) && (objectVar3 = (object) this.tData) != objectVar && objectVar3.team != 3 && objectVar3.team != objectVar.team) {
                                objectVar3.hitFor(this.w_damage);
                                if (objectVar3.killme) {
                                    objectVar3.container.setCollisionMask(0);
                                }
                            }
                            this.tData = null;
                            MathMethods.AddScaled(this.tVector, this.w_tVec, 1.0f, this.tVector);
                            this.shotGroup.setPosition(this.tVector.x, this.tVector.y, this.tVector.z);
                            this.tColl = this.shotGroup.checkCollision(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z, false, objectVar.childCollisionCheckMask);
                        }
                        MathMethods.VectorDifference(this.tXYZ, xYZ_Vector, this.w_tVec);
                        this.shotGroup.setAbsoluteScale(1.0f, this.w_tVec.Length(), 1.0f);
                        MathMethods.AddScaled(xYZ_Vector, this.w_tVec, 0.5f, xYZ_Vector);
                        this.shotGroup.setAbsolutePosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        this.shotGroup.setVisible(true);
                        objectVar.engine.e_mana -= this.w_manaCost;
                        this.w_tVec.Reset();
                        statics.parent.gameEffectsList.add(new fx_faderObject(200, -450.0f, this.shotModel, true));
                        this.tReturn = true;
                    }
                    break;
                case 105:
                case 705:
                case 725:
                case 735:
                case 745:
                case 755:
                    if (!z && objectVar.engine.e_mana >= this.w_manaCost) {
                        statics.parent.sounds.playSound(this.soundFile1);
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                        MathMethods.VectorSum(objectVar.velVector, this.w_tVec, this.w_tVec);
                        WP_Projectile wP_Projectile2 = (WP_Projectile) statics.parent.common.getItem(this.itemId.id);
                        wP_Projectile2.theModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                        wP_Projectile2.init(this.w_range, xYZ_Vector, f, this.w_tVec, 1.0f, this.w_velocity);
                        wP_Projectile2.container.setAbsoluteOrientationVector(0.0f, 1.0f, 0.0f, 0.0f, 0.0f, -1.0f);
                        wP_Projectile2.container.setConstantRotation(0.0f, 1.0f, 0.0f, -720.0f);
                        wP_Projectile2.radius = 0.5f;
                        wP_Projectile2.collisionCheckType = 1;
                        wP_Projectile2.spawnerID = objectVar.id;
                        wP_Projectile2.team = objectVar.team;
                        wP_Projectile2.damageOutput = this.w_damage;
                        I_Hull i_Hull = wP_Projectile2.hull;
                        wP_Projectile2.hull.h_maxHp = 300.0f;
                        i_Hull.h_hp = 300.0f;
                        wP_Projectile2.solid = true;
                        wP_Projectile2.collisionCheckMask = objectVar.childCollisionCheckMask;
                        statics.parent.gameWeaponsList.add(wP_Projectile2);
                        objectVar.engine.e_mana -= this.w_manaCost;
                        this.tReturn = true;
                    }
                    break;
                case 106:
                    try {
                        if (z) {
                            if (this.currentSound != null) {
                                this.currentSound.stop();
                                this.currentSound = null;
                            }
                        } else if (objectVar.engine.e_mana >= this.w_manaCost * statics.timingTick) {
                            this.w_power += this.w_damage * statics.timingTick;
                            if (this.w_power > this.w_maxPower) {
                                this.w_power = this.w_maxPower;
                                objectVar.engine.e_mana -= (this.w_manaCost * 0.5f) * statics.timingTick;
                            } else {
                                objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                            }
                            this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                            if (this.currentSound != null) {
                                this.currentSound.setVolume(80);
                                this.currentSound.setFrequency((int) (44010.0f * (((this.w_power / this.w_maxPower) * 0.3f) + 0.9f)));
                            }
                        }
                        if (z && this.w_power > this.w_minPower) {
                            xYZ_Vector2.Normalize();
                            this.w_tVec.setTo(xYZ_Vector2);
                            MathMethods.AddScaled(xYZ_Vector, xYZ_Vector2, 5.0f, xYZ_Vector2);
                            MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                            MathMethods.VectorSum(objectVar.velVector, this.w_tVec, this.w_tVec);
                            WP_Projectile wP_Projectile3 = (WP_Projectile) statics.parent.common.getItem(this.itemId.id);
                            wP_Projectile3.theModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                            wP_Projectile3.init(this.w_range, xYZ_Vector, f, this.w_tVec, 1.0f, this.w_velocity + objectVar.setVel);
                            wP_Projectile3.collisionCheckType = 1;
                            wP_Projectile3.radius = 0.5f * (((this.w_power / this.w_maxPower) * 3.0f) + 0.8f);
                            wP_Projectile3.radius = 3.0f;
                            wP_Projectile3.spawnerID = objectVar.id;
                            wP_Projectile3.team = objectVar.team;
                            wP_Projectile3.damageOutput = (int) this.w_power;
                            wP_Projectile3.collisionCheckMask = objectVar.childCollisionCheckMask;
                            wP_Projectile3.container.setAbsoluteScale(((this.w_power / this.w_maxPower) * 3.0f) + 0.8f, ((this.w_power / this.w_maxPower) * 3.0f) + 0.8f, ((this.w_power / this.w_maxPower) * 3.0f) + 0.8f);
                            statics.parent.gameWeaponsList.add(wP_Projectile3);
                            this.w_power = this.w_minPower;
                            this.tReturn = true;
                            WTAudioClip wTAudioClipPlaySound = statics.parent.sounds.playSound(this.soundFile2);
                            if (wTAudioClipPlaySound != null) {
                                wTAudioClipPlaySound.setVolume((int) (70.0f + ((this.w_power / this.w_maxPower) * 57.0f)));
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    break;
                case 107:
                    if (!this.w_bool) {
                        this.w_bool = true;
                        objectVar.container.addObject(this.shotGroup);
                        this.shotGroup.setPosition(0.0f, 0.0f, 0.0f);
                    }
                    if (z || objectVar.engine.e_mana < this.w_manaCost * statics.timingTick) {
                        if (this.currentSound != null) {
                            this.currentSound.stop();
                            this.currentSound = null;
                        }
                        this.shotGroup.setVisible(false);
                        this.w_bool = false;
                        objectVar.container.removeObject(this.shotGroup);
                        objectVar.damageOutput = 0;
                        this.w_power = 0.0f;
                        this.tReturn = false;
                    } else {
                        this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                        this.currentSound.setVolume((int) ((this.w_power / this.w_maxPower) * 127.0f));
                        this.w_power += this.w_damage * statics.timingTick;
                        if (this.w_power > this.w_maxPower) {
                            this.w_power = this.w_maxPower;
                        }
                        objectVar.damageOutput = (int) this.w_power;
                        objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                        this.shotModel.setOpacity((int) ((this.w_power / this.w_maxPower) * 255.0f));
                        this.shotGroup.setVisible(true);
                        this.tReturn = true;
                    }
                    break;
                case 108:
                    this.tReturn = false;
                    if (!z && objectVar.engine.e_mana >= this.w_manaCost * statics.timingTick) {
                        if (!this.w_bool) {
                            this.w_bool = true;
                            if (this.shotGroup == null) {
                                this.shotGroup = statics.parent.common.getGroup();
                            } else {
                                statics.alert("Hey! 108 shotgroup already existed");
                            }
                            this.shotGroup.setName("lightning shotGroup");
                            this.shotGroup.attach(this.shotModel);
                            this.shotGroup.setCollisionBox(-6.0f, 6.0f, -0.5f, 0.5f, -6.0f, 6.0f);
                            statics.parent.gGlobalNonColl.addObject(this.shotGroup);
                        }
                        this.chkrnge = CollisionFunctions.checkLandscape(xYZ_Vector, this.w_range, xYZ_Vector2, 5.0f);
                        if (this.chkrnge == -1.0f) {
                            this.chkrnge = this.w_range;
                        }
                        this.w_tVec.setTo(xYZ_Vector2);
                        MathMethods.ScaleVector(this.w_tVec, this.chkrnge, this.w_tVec);
                        this.shotGroup.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                        this.tColl = null;
                        this.tXYZ.setTo(xYZ_Vector.x + this.w_tVec.x, xYZ_Vector.y, xYZ_Vector.z + this.w_tVec.z);
                        this.tColl = this.shotGroup.checkCollision(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z, false, objectVar.childCollisionCheckMask + 1);
                        if (this.tColl != null) {
                            this.tData = this.tColl.getHitObject().getUserData();
                            if (this.tData instanceof object) {
                                object objectVar6 = (object) this.tData;
                                if (objectVar6 != objectVar && objectVar6.team != 3 && objectVar6.team != objectVar.team) {
                                    this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                                    objectVar6.hitFor((int) (this.w_damage * statics.timingTick));
                                    this.w_textureOffset += 2.0f * statics.timingTick;
                                    if (this.w_textureOffset > 1.0f) {
                                        this.w_textureOffset = 0.0f;
                                    }
                                    this.shotModel.setPatchAreaUV(0, 0, 1, 11, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                                    this.tXYZ.setTo(objectVar6.position);
                                    MathMethods.AddScaled(xYZ_Vector, xYZ_Vector2, 2.5f, xYZ_Vector);
                                    MathMethods.VectorDifference(this.tXYZ, xYZ_Vector, this.w_tVec);
                                    this.shotGroup.setAbsoluteScale(1.0f, 1.0f, this.w_tVec.Length());
                                    MathMethods.AddScaled(xYZ_Vector, this.w_tVec, 0.5f, xYZ_Vector);
                                    this.shotGroup.setPosition(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z);
                                    if (this.w_lastTarget == objectVar6.id) {
                                        int i3 = 0;
                                        do {
                                            float[] fArr = this.w_lightningoffsets;
                                            int i4 = i3;
                                            fArr[i4] = fArr[i4] + ((((float) Math.random()) * 0.2f) - 0.1f);
                                            if (Math.random() < 0.1d) {
                                                float[] fArr2 = this.w_lightningoffsets;
                                                int i5 = i3;
                                                fArr2[i5] = fArr2[i5] * (-1.0f);
                                            }
                                            this.shotModel.setPatchPtPos(0, i3, this.w_lightningoffsets[i3] - this.w_lightningHalfWidth, 0.0f, 0.5f - (i3 * 0.1f));
                                            this.shotModel.setPatchPtPos(1, i3, this.w_lightningoffsets[i3] + this.w_lightningHalfWidth, 0.0f, 0.5f - (i3 * 0.1f));
                                            i3++;
                                        } while (i3 < 11);
                                    } else {
                                        int i6 = 0;
                                        do {
                                            this.w_lightningoffsets[i6] = (((float) Math.random()) * 1.0f) - 0.5f;
                                            this.shotModel.setPatchPtPos(0, i6, this.w_lightningoffsets[i6] - this.w_lightningHalfWidth, 0.0f, 0.5f - (i6 * 0.1f));
                                            this.shotModel.setPatchPtPos(1, i6, this.w_lightningoffsets[i6] + this.w_lightningHalfWidth, 0.0f, 0.5f - (i6 * 0.1f));
                                            i6++;
                                        } while (i6 < 11);
                                        this.w_lightningoffsets[10] = 0.0f;
                                        this.w_lastTarget = objectVar6.id;
                                    }
                                    this.shotGroup.setOrientationVector(this.w_tVec.x, this.w_tVec.y, this.w_tVec.z, 0.0f, 1.0f, 0.0f);
                                    this.tReturn = true;
                                    objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                                }
                            }
                            this.tData = null;
                        }
                    }
                    if (!this.tReturn) {
                        objectVar.engine.e_mana -= (this.w_manaCost * statics.timingTick) * 0.5f;
                        if (this.currentSound != null) {
                            this.currentSound.stop();
                            this.currentSound = null;
                        }
                        if (this.w_bool) {
                            this.w_bool = false;
                            statics.parent.gGlobalNonColl.removeObject(this.shotGroup);
                            this.shotGroup.detach();
                            this.shotGroup.setCollisionBox(-1.0f, 1.0f, -1.0f, 1.0f, -1.0f, 1.0f);
                            statics.parent.common.putGroup(this.shotGroup);
                            this.shotGroup = null;
                        }
                        this.w_lastTarget = -1;
                    }
                    break;
                case 201:
                    if (this.itemId.ammo > 0) {
                        itemInfo iteminfo = this.itemId;
                        iteminfo.ammo--;
                        this.tFloat = objectVar.heading;
                        statics.parent.sounds.playSound(this.soundFile1);
                        this.w_tVec.x = trig.sin(this.tFloat);
                        this.w_tVec.z = trig.cos(this.tFloat);
                        this.w_tVec.Normalize();
                        MathMethods.ScaleVector(this.w_tVec, this.w_velocity + objectVar.setVel, this.w_tVec);
                        MathMethods.VectorSum(objectVar.velVector, this.w_tVec, this.w_tVec);
                        WSP_Missile wSP_Missile = (WSP_Missile) statics.parent.common.getItem(this.itemId.id);
                        wSP_Missile.init(objectVar.position, objectVar.heading, this.w_tVec, this.w_velocity, null, statics.parent.common.w_mine);
                        wSP_Missile.spawnerID = objectVar.id;
                        wSP_Missile.team = objectVar.team;
                        wSP_Missile.damageOutput = this.w_damage;
                        statics.parent.gameWeaponsList.add(wSP_Missile);
                        this.tReturn = true;
                    }
                    break;
                case 202:
                    if (this.itemId.ammo > 0) {
                        statics.parent.sounds.playSound(this.soundFile1);
                        itemInfo iteminfo2 = this.itemId;
                        iteminfo2.ammo--;
                        this.w_tVec.x = trig.sin(objectVar.heading);
                        this.w_tVec.z = trig.cos(objectVar.heading);
                        this.w_tVec.Normalize();
                        MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                        WSP_Missile wSP_Missile2 = (WSP_Missile) statics.parent.common.getItem(this.itemId.id);
                        wSP_Missile2.init(objectVar.position, objectVar.heading, this.w_tVec, this.w_velocity, objectVar2, statics.parent.common.w_mine);
                        wSP_Missile2.collisionCheckMask = objectVar.childCollisionCheckMask;
                        wSP_Missile2.spawnerID = objectVar.id;
                        wSP_Missile2.team = objectVar.team;
                        wSP_Missile2.damageOutput = this.w_damage;
                        wSP_Missile2.suggestedTurnVel = 100.0f;
                        wSP_Missile2.timeToLive = 6.0f;
                        wSP_Missile2.lockTime = -1.0f;
                        wSP_Missile2.maxLockTime = 1.0f;
                        statics.parent.gameWeaponsList.add(wSP_Missile2);
                        this.tReturn = true;
                    }
                    break;
                case 203:
                    if (this.itemId.ammo > 0) {
                        itemInfo iteminfo3 = this.itemId;
                        iteminfo3.ammo--;
                        this.w_remaining = 0;
                        while (this.w_remaining < this.burstQuantity) {
                            this.tFloat = (objectVar.heading - 8.0f) + (16.0f * (this.w_remaining / (this.burstQuantity - 1.0f)));
                            statics.parent.sounds.playSound(this.soundFile1);
                            this.w_tVec.x = trig.sin(this.tFloat);
                            this.w_tVec.z = trig.cos(this.tFloat);
                            this.w_tVec.Normalize();
                            MathMethods.ScaleVector(this.w_tVec, this.w_velocity + objectVar.setVel, this.w_tVec);
                            MathMethods.VectorSum(objectVar.velVector, this.w_tVec, this.w_tVec);
                            WSP_Missile wSP_Missile3 = (WSP_Missile) statics.parent.common.getItem(this.itemId.id);
                            wSP_Missile3.init(objectVar.position, this.tFloat, this.w_tVec, this.w_velocity, objectVar2, statics.parent.common.w_mine, 0.9f, objectVar.childCollisionCheckMask);
                            wSP_Missile3.spawnerID = objectVar.id;
                            wSP_Missile3.team = objectVar.team;
                            wSP_Missile3.damageOutput = this.w_damage;
                            statics.parent.gameWeaponsList.add(wSP_Missile3);
                            this.tReturn = true;
                            this.w_remaining++;
                        }
                    }
                    break;
                case 204:
                    if (this.itemId.ammo > 0) {
                        itemInfo iteminfo4 = this.itemId;
                        iteminfo4.ammo--;
                        this.w_remaining = 0;
                        while (this.w_remaining < this.burstQuantity) {
                            statics.parent.sounds.playSound(this.soundFile1);
                            this.tFloat = ((float) Math.random()) * 360.0f;
                            this.w_tVec.x = trig.sin(objectVar.heading);
                            this.w_tVec.z = trig.cos(objectVar.heading);
                            this.w_tVec.Normalize();
                            MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                            WSP_Missile wSP_Missile4 = (WSP_Missile) statics.parent.common.getItem(this.itemId.id);
                            wSP_Missile4.init(objectVar.position, this.tFloat, this.w_tVec, this.w_velocity, objectVar2, statics.parent.common.w_mine);
                            wSP_Missile4.collisionCheckMask = objectVar.childCollisionCheckMask;
                            wSP_Missile4.spawnerID = objectVar.id;
                            wSP_Missile4.team = objectVar.team;
                            wSP_Missile4.damageOutput = this.w_damage;
                            wSP_Missile4.suggestedTurnVel = 100.0f;
                            wSP_Missile4.timeToLive = 10.0f;
                            wSP_Missile4.lockTime = -1.0f;
                            wSP_Missile4.maxLockTime = 1.0f;
                            statics.parent.gameWeaponsList.add(wSP_Missile4);
                            this.tReturn = true;
                            this.w_remaining++;
                        }
                    }
                    break;
                case 206:
                    if (this.itemId.ammo > 0) {
                        try {
                            statics.parent.sounds.playSound(this.soundFile1);
                            itemInfo iteminfo5 = this.itemId;
                            iteminfo5.ammo--;
                            WSP_Mortar wSP_Mortar = (WSP_Mortar) statics.parent.common.getItem(this.itemId.id);
                            wSP_Mortar.init(objectVar.position, statics.mouseWorldPos, this.warhead, 2.0f);
                            wSP_Mortar.primaryWeapon.w_damage = this.w_damage;
                            wSP_Mortar.primaryWeapon.w_range = this.w_range;
                            wSP_Mortar.spawnerID = objectVar.id;
                            wSP_Mortar.team = objectVar.team;
                            wSP_Mortar.damageOutput = this.w_damage;
                            statics.parent.gameWeaponsList.add(wSP_Mortar);
                            this.tReturn = true;
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                    }
                    break;
                case 207:
                    if (this.itemId.ammo > 0) {
                        itemInfo iteminfo6 = this.itemId;
                        iteminfo6.ammo--;
                        WSP_Mine wSP_Mine = (WSP_Mine) statics.parent.common.getItem(this.itemId.id);
                        wSP_Mine.init(objectVar.position, objectVar.heading, objectVar.velVector, this.warhead, 30.0f, objectVar.team);
                        wSP_Mine.primaryWeapon.w_damage = this.w_damage;
                        wSP_Mine.primaryWeapon.w_range = this.w_range;
                        wSP_Mine.spawnerID = -1;
                        wSP_Mine.damageOutput = this.w_damage;
                        statics.parent.gameWeaponsList.add(wSP_Mine);
                        this.tReturn = true;
                        statics.parent.sounds.playSound(this.soundFile1);
                    }
                    break;
                case 208:
                    if (this.itemId.ammo > 0) {
                        try {
                            statics.parent.sounds.playSound(this.soundFile1);
                            itemInfo iteminfo7 = this.itemId;
                            iteminfo7.ammo--;
                            this.w_tVec.x = trig.sin(objectVar.heading);
                            this.w_tVec.z = trig.cos(objectVar.heading);
                            this.w_tVec.Normalize();
                            MathMethods.ScaleVector(this.w_tVec, this.w_velocity, this.w_tVec);
                            WSP_Missile wSP_Missile5 = (WSP_Missile) statics.parent.common.getItem(this.itemId.id);
                            wSP_Missile5.init(objectVar.position, objectVar.heading, this.w_tVec, this.w_velocity, null, this.warhead);
                            wSP_Missile5.primaryWeapon.w_damage = this.w_damage;
                            wSP_Missile5.primaryWeapon.w_range = this.w_range;
                            wSP_Missile5.spawnerID = objectVar.id;
                            wSP_Missile5.team = objectVar.team;
                            wSP_Missile5.damageOutput = this.w_damage;
                            wSP_Missile5.timeToLive = 15.0f;
                            wSP_Missile5.engine.e_maxVel = this.w_velocity;
                            wSP_Missile5.engine.e_minVel = this.w_velocity;
                            statics.parent.gameWeaponsList.add(wSP_Missile5);
                            this.tReturn = true;
                        } catch (Exception e3) {
                            e3.printStackTrace();
                        }
                    }
                    break;
                case 209:
                    try {
                        if (MathMethods.SquaredDistanceBetweenXZ(objectVar.position, objectVar.respawnPoint) < 2500.0f) {
                            statics.parent.Camera.shipHud.out(statics.messageScript.getScriptSetting("/tporterror"));
                        } else if (this.itemId.ammo > 0 && statics.parent.playerControl) {
                            itemInfo iteminfo8 = this.itemId;
                            iteminfo8.ammo--;
                            try {
                                if (statics.parent.trgTownPortal == null) {
                                    statics.parent.trgTownPortal = new Trigger(objectVar.respawnPoint);
                                    statics.parent.trgTownPortal.name = "town portal TRIGGER";
                                } else {
                                    if (statics.parent.trgTownPortal.target != null) {
                                        statics.parent.trgTownPortal.target.killme = true;
                                        statics.parent.trgTownPortal.target.deleteMe = true;
                                        statics.parent.trgTownPortal.target = null;
                                    }
                                    statics.parent.trgTownPortal.position.setTo(objectVar.respawnPoint);
                                }
                                statics.parent.gameWeaponsList.add(statics.parent.trgTownPortal);
                                Trigger trigger = new Trigger(objectVar.position);
                                trigger.name = "outer portal TRIGGER";
                                statics.parent.gameWeaponsList.add(trigger);
                                trigger.triggerAction = trigger.ta_teleportStart;
                                trigger.activationRange = 20.0f;
                                statics.parent.trgTownPortal.triggerAction = statics.parent.trgTownPortal.ta_teleportStart;
                                statics.parent.trgTownPortal.activationRange = 20.0f;
                                statics.parent.trgTownPortal.bDestroyTeleportTarget = true;
                                statics.parent.trgTownPortal.pressed = true;
                                statics.parent.trgTownPortal.reshootDelay = 1.0f;
                                statics.parent.trgTownPortal.target = trigger;
                                trigger.target = statics.parent.trgTownPortal;
                                statics.parent.trgTownPortal.initialized = true;
                                trigger.initialized = true;
                                statics.parent.trgTownPortal.loopAction = false;
                                trigger.loopAction = false;
                                try {
                                    statics.parent.trgTownPortal.sSoundHeader = statics.darkScript.getScriptSetting("/Sounds/Effects/teleport");
                                    if (statics.parent.trgTownPortal.sSoundHeader != null) {
                                        statics.parent.sounds.loadSound(statics.parent.trgTownPortal.sSoundHeader);
                                    }
                                    trigger.sSoundHeader = statics.parent.trgTownPortal.sSoundHeader;
                                } catch (Exception e4) {
                                    e4.printStackTrace();
                                }
                                if (statics.parent.prtTownPortalEnd != null) {
                                    statics.parent.prtTownPortalEnd.killme = true;
                                }
                                statics.parent.prtTownPortalEnd = fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, trigger.position, 24.0f, statics.parent.common.b_flashBitmap, 2, 2, 4.0f, true);
                                if (statics.parent.prtTownPortalEnd != null) {
                                    statics.parent.prtTownPortalEnd.bLookatCam = false;
                                    statics.parent.prtTownPortalEnd.container.setAbsoluteOrientationVector(0.0f, 1.0f, 0.0f, 0.0f, 0.0f, -1.0f);
                                    statics.parent.prtTownPortalEnd.container.setConstantRotation(0.0f, 1.0f, 0.0f, 1080.0f);
                                } else {
                                    statics.alert("portal end anim is null");
                                }
                                if (statics.parent.prtTownPortal != null) {
                                    statics.parent.prtTownPortal.killme = true;
                                }
                                statics.parent.prtTownPortal = fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, objectVar.respawnPoint, 24.0f, statics.parent.common.b_flashBitmap, 2, 2, 4.0f, true);
                                if (statics.parent.prtTownPortal != null) {
                                    statics.parent.prtTownPortal.bLookatCam = false;
                                    statics.parent.prtTownPortal.container.setAbsoluteOrientationVector(0.0f, 1.0f, 0.0f, 0.0f, 0.0f, -1.0f);
                                    statics.parent.prtTownPortal.container.setConstantRotation(0.0f, 1.0f, 0.0f, 1080.0f);
                                }
                            } catch (Exception e5) {
                                e5.printStackTrace();
                            }
                        }
                    } catch (Exception e6) {
                        e6.printStackTrace();
                    }
                    break;
                case 210:
                    try {
                        if (objectVar.hull != null && this.itemId.ammo > 0 && objectVar.hull.h_hp < objectVar.hull.h_maxHp) {
                            itemInfo iteminfo9 = this.itemId;
                            iteminfo9.ammo--;
                            this.tReturn = true;
                            objectVar.hull.h_hp += this.w_damage;
                            if (objectVar.hull.h_hp > objectVar.hull.h_maxHp) {
                                objectVar.hull.h_hp = objectVar.hull.h_maxHp;
                            }
                        }
                    } catch (Exception e7) {
                        e7.printStackTrace();
                    }
                    break;
                case 301:
                    if (objectVar2 != null) {
                        objectVar2.hitFor(objectVar.damageOutput);
                    }
                    objectVar.killme = true;
                    this.tReturn = true;
                    break;
                case 303:
                    fx_explosion.doDamage(objectVar.position, this.w_range, 2018, this.w_damage);
                    fx_GravitonParticle.spawnExpRing(objectVar.position, this.w_range);
                    objectVar.killme = true;
                    this.tReturn = true;
                    break;
                case 708:
                case 718:
                case 728:
                case 738:
                case 748:
                case 758:
                    if (objectVar2 == null || objectVar2.isdead || objectVar2.killme || objectVar.engine.e_mana < this.w_manaCost * statics.timingTick || MathMethods.SquaredDistanceBetweenXZ(objectVar2.position, objectVar.position) >= this.w_range * this.w_range || CollisionFunctions.checkLandscape(objectVar.position, objectVar2.position, 5.0f) != -1.0f) {
                        if (this.currentSound != null) {
                            this.currentSound.stop();
                            this.currentSound = null;
                        }
                        if (this.w_bool) {
                            this.w_bool = false;
                            statics.parent.gGlobalNonColl.removeObject(this.shotGroup);
                            this.shotGroup.detach();
                            statics.parent.common.putGroup(this.shotGroup);
                            this.shotGroup.setCollisionBox(-1.0f, 1.0f, -1.0f, 1.0f, -1.0f, 1.0f);
                            this.shotGroup = null;
                        }
                        this.tReturn = false;
                    } else {
                        if (!this.w_bool) {
                            this.w_bool = true;
                            if (this.shotGroup == null) {
                                this.shotGroup = statics.parent.common.getGroup();
                            } else {
                                statics.alert("Hey! x08 shotgroup already existed");
                            }
                            this.shotGroup.setName("lightning shotGroup");
                            this.shotGroup.attach(this.shotModel);
                            this.shotGroup.setCollisionBox(-6.0f, 6.0f, -0.5f, 0.5f, -6.0f, 6.0f);
                            statics.parent.gGlobalNonColl.addObject(this.shotGroup);
                        }
                        this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                        this.tXYZ.setTo(objectVar2.position);
                        objectVar2.hitFor((int) (this.w_damage * statics.timingTick));
                        this.w_textureOffset += 2.0f * statics.timingTick;
                        if (this.w_textureOffset > 1.0f) {
                            this.w_textureOffset = 0.0f;
                        }
                        this.shotModel.setPatchAreaUV(0, 0, 1, 11, 0.0f, this.w_textureOffset, 1.0f, 1.0f + this.w_textureOffset);
                        MathMethods.VectorDifference(objectVar2.position, objectVar.position, this.w_tVec);
                        this.shotGroup.setAbsoluteScale(1.0f, 1.0f, this.w_tVec.Length());
                        MathMethods.AddScaled(objectVar.position, this.w_tVec, 0.5f, this.tXYZ);
                        this.shotGroup.setPosition(this.tXYZ.x, this.tXYZ.y, this.tXYZ.z);
                        if (this.w_lastTarget == objectVar2.id) {
                            int i7 = 1;
                            do {
                                float[] fArr3 = this.w_lightningoffsets;
                                int i8 = i7;
                                fArr3[i8] = fArr3[i8] + ((((float) Math.random()) * 0.2f) - 0.1f);
                                if (Math.random() < 0.1d) {
                                    float[] fArr4 = this.w_lightningoffsets;
                                    int i9 = i7;
                                    fArr4[i9] = fArr4[i9] * (-1.0f);
                                }
                                this.shotModel.setPatchPtPos(0, i7, this.w_lightningoffsets[i7] - this.w_lightningHalfWidth, 0.0f, 0.5f - (i7 * 0.1f));
                                this.shotModel.setPatchPtPos(1, i7, this.w_lightningoffsets[i7] + this.w_lightningHalfWidth, 0.0f, 0.5f - (i7 * 0.1f));
                                i7++;
                            } while (i7 < 9);
                        } else {
                            int i10 = 1;
                            do {
                                this.w_lightningoffsets[i10] = (((float) Math.random()) * 1.0f) - 0.5f;
                                this.shotModel.setPatchPtPos(0, i10, this.w_lightningoffsets[i10] - this.w_lightningHalfWidth, 0.0f, 0.5f - (i10 * 0.1f));
                                this.shotModel.setPatchPtPos(1, i10, this.w_lightningoffsets[i10] + this.w_lightningHalfWidth, 0.0f, 0.5f - (i10 * 0.1f));
                                i10++;
                            } while (i10 < 11);
                            this.w_lightningoffsets[10] = 0.0f;
                        }
                        this.w_lastTarget = objectVar2.id;
                        this.shotGroup.setOrientationVector(this.w_tVec.x, this.w_tVec.y, this.w_tVec.z, 0.0f, 1.0f, 0.0f);
                        this.tReturn = true;
                        objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                    }
                    break;
                case 715:
                    if (!z) {
                        try {
                            TMAPOBJECT tmapobject = statics.parent.Ground.getmapobj();
                            tmapobject.init(statics.amap);
                            TMAPPATCH tmappatch = statics.amap.patchList[statics.amap.GetPatchId(xYZ_Vector)];
                            MathMethods.VectorDifference(xYZ_Vector, tmappatch.Position, tmapobject.Position);
                            tmapobject.Rotation.y = f;
                            tmapobject.name = new StringBuffer().append("minibonker").append((float) Math.random()).toString();
                            tmapobject.BBoxMin.setTo(-1.0f, -1.0f, -1.0f);
                            tmapobject.BBoxMax.setTo(1.0f, 1.0f, 1.0f);
                            statics.parent.CreateObject2(tmapobject, statics.mapScript, "/Objects/MiniBonker", true, tmappatch.Position);
                            try {
                                if (tmapobject.objRef != null) {
                                    object objectVar7 = tmapobject.objRef;
                                    objectVar7.setVel = 30.0f;
                                    objectVar7.heading = tmapobject.Rotation.y;
                                    objectVar7.velVector.setTo(trig.sin(objectVar7.heading), 0.0f, trig.cos(objectVar7.heading));
                                    MathMethods.ScaleVector(objectVar7.velVector, 30.0f, objectVar7.velVector);
                                    objectVar7.solid = false;
                                    objectVar7.isHit = true;
                                    objectVar7.fSolidTimeout = 1.0f;
                                    statics.parent.vSolidCheckList.addElement(objectVar7);
                                    this.tReturn = true;
                                    objectVar7.timeToLive = this.w_range;
                                    if (objectVar7 instanceof nmeBonker) {
                                        nmeBonker nmebonker = (nmeBonker) objectVar7;
                                        nmebonker.bonkDamage = this.w_damage;
                                        nmebonker.damageOutput = this.w_damage;
                                        nmebonker.bVolatile = true;
                                    }
                                }
                                tmappatch.AddObject(tmapobject);
                            } catch (Exception e8) {
                                e8.printStackTrace();
                            }
                            tmapobject.Id = -1;
                        } catch (Exception e9) {
                            e9.printStackTrace();
                        }
                    }
                    break;
                case 719:
                case 729:
                case 739:
                    if (objectVar2 == null || objectVar2.isdead || objectVar2.killme || MathMethods.SquaredDistanceBetweenXZ(objectVar2.position, objectVar.position) >= this.w_range * this.w_range) {
                        if (this.currentSound != null) {
                            this.currentSound.stop();
                            this.currentSound = null;
                        }
                        this.tReturn = false;
                    } else {
                        this.tReturn = false;
                        this.currentSound = statics.parent.sounds.playSound(this.currentSound, this.soundFile1, 1);
                        this.tXYZ.setTo(objectVar2.position);
                        XYZ_Vector xYZ_Vector3 = new XYZ_Vector(objectVar2.position);
                        MathMethods.VectorDifference(xYZ_Vector3, objectVar.position, this.tVector);
                        this.tVector.Normalize();
                        MathMethods.AddScaled(xYZ_Vector3, this.tVector, 15.0f, xYZ_Vector3);
                        switch (this.itemId.id) {
                            case 719:
                                objectVar2.hitFor((int) (this.w_damage * statics.timingTick));
                                this.tFloat = objectVar2.velVector.y;
                                MathMethods.AddScaled(objectVar2.velVector, this.tVector, 50.0f * statics.timingTick, objectVar2.velVector);
                                objectVar2.velVector.y = this.tFloat;
                                break;
                            case 729:
                                this.tVector.Reset();
                                MathMethods.ScaleVector(objectVar2.velVector, 0.5f * statics.timingTick, objectVar2.velVector);
                                break;
                            case 739:
                                float f2 = objectVar2.shield.s_shieldHp;
                                float f3 = this.w_damage * statics.parent.fNMEDamageMultiplier * statics.timingTick;
                                this.tFloat = f3;
                                if (f2 > f3) {
                                    objectVar2.shield.s_shieldHp -= this.tFloat;
                                }
                                break;
                        }
                        this.w_bool = !this.w_bool;
                        if (this.w_bool) {
                            fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, objectVar.position, xYZ_Vector3, (((float) Math.random()) * 4.0f) + 4.0f, statics.parent.common.getb_poisongasParticle(), (((float) Math.random()) * 14.0f) + 12.0f, 0.0f, 5.0f, 2, 2, (((float) Math.random()) * 10.0f) + 10.0f).thePlane.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                        }
                        this.tReturn = true;
                        objectVar.engine.e_mana -= this.w_manaCost * statics.timingTick;
                    }
                    break;
            }
        } catch (Exception e10) {
            e10.printStackTrace();
        }
        this.tColl = null;
        return this.tReturn;
    }

    @Override // dark.Item
    public int applyStats() {
        if (this.statsApplied || this.stats == null) {
            return 1;
        }
        if (!this.stats.b_valid) {
            return 0;
        }
        this.w_fireInterval = (long) this.stats.f_del;
        this.w_damage = this.stats.i_dmg;
        this.w_manaCost = (int) this.stats.f_energy;
        this.w_range = this.stats.f_range;
        this.w_velocity = this.stats.f_maxvel;
        this.soundFile1 = this.stats.s_sound1;
        this.soundFile2 = this.stats.s_sound2;
        this.cR = this.stats.i_R;
        this.cG = this.stats.i_G;
        this.cB = this.stats.i_B;
        this.statsApplied = true;
        this.w_maxPower = this.stats.f_hp;
        statics.parent.sounds.loadSound(this.soundFile1);
        statics.parent.sounds.loadSound(this.soundFile2);
        switch (this.itemId.id) {
            case 102:
            case 108:
            case 702:
            case 708:
            case 712:
            case 718:
            case 722:
            case 728:
            case 732:
            case 738:
            case 742:
            case 748:
            case 752:
            case 758:
                if (this.shotModel != null) {
                    this.shotModel.setMaterial(this.cR, this.cG, this.cB, 0.0f, 0, 0, 0);
                }
                break;
        }
        return 1;
    }

    public void update() {
        switch (this.itemId.id) {
            case 103:
                if (this.w_bool) {
                    WTGroup wTGroup = this.grpFlame;
                    boolean z = !this.bLightOn;
                    this.bLightOn = z;
                    wTGroup.setVisible(z);
                }
                break;
            case 204:
                if (this.spec_firedCount > 0) {
                    if (this.child == null || (this.child != null && (this.child.isdead || this.child.killme))) {
                        this.spec_firedCount = 0;
                        this.child = null;
                        this.fadeTime = 1.0f;
                    } else {
                        this.fadeTime = -1.0f;
                    }
                }
                if (this.fadeTime > 0.0f) {
                    this.fadeTime -= statics.timingTick;
                    if (this.fadeTime <= 0.0f) {
                        statics.parent.Camera.setTarget(statics.parent.Ship);
                    }
                }
                break;
        }
    }

    public boolean checkFire() {
        return this.w_lastFire + this.w_fireInterval < statics.currentTime;
    }

    @Override // dark.Item
    public void delete() {
        if (this.grpFlame != null && this.lgtFlash != null) {
            this.grpFlame.removeObject(this.lgtFlash);
        }
        this.grpFlame = null;
        if (this.shotGroup != null) {
            statics.parent.gGlobalNonColl.removeObject(this.shotGroup);
            this.shotGroup.detach();
            this.shotGroup = null;
        }
        if (this.currentSound != null) {
            this.currentSound.stop();
            this.currentSound = null;
        }
        this.tData = null;
        this.child = null;
        this.warhead = null;
        this.tColl = null;
        this.shotModel = null;
        super.delete();
    }

    boolean fire(object objectVar, object objectVar2) {
        this.tReturn = false;
        if (this.w_lastFire + this.w_fireInterval < statics.currentTime) {
            this.tReturn = doFire(objectVar, true, null, 0.0f, null, objectVar2);
            if (this.tReturn) {
                this.w_lastFire = statics.currentTime;
            }
        }
        return this.tReturn;
    }

    boolean fire(object objectVar, object objectVar2, boolean z) {
        this.tXYZ.setTo(trig.sin(objectVar.heading), 0.0f, trig.cos(objectVar.heading));
        this.tVector2.setTo(objectVar.position);
        return fire(objectVar, z, this.tVector2, objectVar.heading, this.tXYZ, objectVar2);
    }
}
