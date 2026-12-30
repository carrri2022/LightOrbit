package dark;

import java.util.Hashtable;
import java.util.Vector;
import terrain.TMAPDEF;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTAudioClip;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTSurfaceShader;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/player.class */
public class player extends object {
    float minZ;
    float maxZ;
    float minX;
    float maxX;
    WTGroup h_engineGroup;
    WTGroup[] h_weaponGroups;
    public WTAudioClip a_thrustSound;
    String s_ammoWarning;
    private WTLight ltFlare;
    private WTModel mdlFlare;
    WTGroup grpFlare;
    WTGroup grpFlare2;
    float fFlareSize;
    float fMaxFlareSize;
    boolean bSecondFlare;
    boolean trails;
    WTLight shipLight;
    WTLight shipPointLight;
    private boolean lightOn;
    public ItemList invList;
    int currentSWeap;
    int[] visIDs;
    int visEngine;
    int visHull;
    int visGunLayout;
    private WTGroup[] mzlFlashGroups;
    object target;
    public I_Weapon[] primaryWeapon;
    public I_Weapon[] secondaryWeapons;
    public I_Equip[] equipment;
    private int iCurrentCapacity;
    private int iCurrentHullCalculatedFor;
    XYZ_Vector strafeVec;
    XYZ_Vector tVec;
    float tFloatP;
    float bank;
    float desiredHeading;
    float respawnHeading;
    public int stashLevel;
    public int stashCapacity;
    boolean ifbreakerupper;
    private WTGroup shieldGroup;
    private WTActor shieldActor;
    private WTActor engineActor;
    private boolean shieldVisible;
    private boolean shieldLoaded;
    private boolean actorLoaded;
    boolean engineLoaded;
    private float shieldHit;
    private float fTimeToPuff;
    private float fTimeToBlowSmoke;
    private int shieldOpacity;
    private int currentShield;
    public Vector unlockedItems;
    public int dockState;
    String[] sSounds;
    private String sBayStartup;
    private int i_shaders;
    private Hashtable shaders;

    public void respawn() {
        try {
            if (this.isdead) {
                statics.parent.Camera.shipHud.setRespawnMessage(false);
                if (this.theShadow != null) {
                    this.theShadow.startShadow();
                }
                statics.parent.telePos = new XYZ_Vector(this.respawnPoint);
                this.hull.h_hp = this.hull.h_maxHp;
                this.shield.s_shieldHp = this.shield.s_maxShieldHp;
                this.engine.e_mana = this.engine.e_maxMana;
                this.setVel = 0.0f;
                this.velVector.setTo(0.0f, 0.0f, 0.0f);
                this.bank = 0.0f;
                this.heading = this.respawnHeading;
                this.isdead = false;
                this.killme = false;
                this.mobile = true;
                this.fTimeToBlowSmoke = 0.0f;
                this.container.setConstantRotation(0.0f, 0.0f, 0.0f, 0.0f);
                statics.parent.Camera.setTarget(this);
                if (statics.parent.Camera.shipHud != null) {
                    statics.parent.Camera.shipHud.setHp((this.hull.h_hp * 100.0f) / this.hull.h_maxHp);
                    statics.parent.Camera.shipHud.setShield((this.shield.s_shieldHp * 100.0f) / this.shield.s_maxShieldHp);
                    statics.parent.Camera.shipHud.setEnergy((this.engine.e_mana * 100.0f) / this.engine.e_maxMana);
                    statics.parent.Camera.shipHud.setResShip((int) this.hull.h_resources, getHullCapacity(), true);
                    statics.parent.Camera.shipHud.setResStored(this.stashLevel, this.stashCapacity, true);
                }
                if (statics.parent.trgTownPortal != null) {
                    statics.parent.trgTownPortal.pressed = true;
                    statics.parent.trgTownPortal.reshootDelay = 1.0f;
                }
                this.engineLoaded = false;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void accelerate(int i) {
        if (this.fControllessTimer > 0.0f || this.trails) {
            return;
        }
        this.setVel += this.engine.e_acceleration * this.hull.h_massAdjustment * statics.timingTick * i;
        if (this.setVel > this.engine.e_maxVel) {
            this.setVel = this.engine.e_maxVel;
        }
        if (this.setVel < this.engine.e_minVel) {
            this.setVel = this.engine.e_minVel;
        }
        this.engine.e_mana -= (statics.timingTick * this.engine.e_manaRecharge) * 0.35f;
        this.fFlareSize = MathMethods.Clamp(this.fFlareSize + (4.0f * statics.timingTick * i), 0.1f, this.fMaxFlareSize);
    }

    public void yaw(int i) {
        this.desiredHeading += this.hull.h_massAdjustment * this.engine.e_turnVel * statics.timingTick * (i > 0 ? 1 : -1);
    }

    public void fireSecondary() {
        if (this.secondaryWeapons[this.currentSWeap] == null) {
            if (statics.parent.sounds.soundEnabled) {
                statics.parent.sounds.playSound(this.s_ammoWarning);
            }
            if (statics.bAutoSwitchSec) {
                switchWeapons(2);
                return;
            }
            return;
        }
        boolean z = false;
        if (this.hull.h_numSimulSecWeaps > 1) {
            for (int i = 0; i < this.hull.h_numSimulSecWeaps; i++) {
                this.tVec.setTo(this.position);
                switch (i) {
                    case 0:
                        this.strafeVec.setTo(0.0f - trig.cos(this.heading), 0.0f, trig.sin(this.heading));
                        this.strafeVec.Normalize();
                        MathMethods.AddScaled(this.position, this.strafeVec, 2.0f, this.position);
                        if (this.secondaryWeapons[this.currentSWeap].fire(this, this.target)) {
                            z = true;
                            statics.parent.incStat(8);
                        }
                        this.position.setTo(this.tVec);
                        break;
                    case 1:
                        if (z) {
                            MathMethods.AddScaled(this.position, this.strafeVec, -2.0f, this.position);
                            if (this.secondaryWeapons[this.currentSWeap].doFire(this, false, this.position, 0.0f, null, this.target)) {
                                statics.parent.incStat(8);
                            }
                            this.position.setTo(this.tVec);
                        }
                        break;
                }
            }
        } else if (this.secondaryWeapons[this.currentSWeap].fire(this, this.target)) {
            statics.parent.incStat(8);
        }
        if (this.secondaryWeapons[this.currentSWeap].itemId.ammo >= 1) {
            if (statics.parent.Camera.shipHud != null) {
                statics.parent.Camera.shipHud.setSecondaryWeaponCount(this.currentSWeap, this.secondaryWeapons[this.currentSWeap].itemId.ammo);
                return;
            }
            return;
        }
        this.secondaryWeapons[this.currentSWeap].delete();
        this.secondaryWeapons[this.currentSWeap] = null;
        if (statics.parent.Camera.shipHud != null) {
            statics.parent.Camera.shipHud.setSecondaryWeaponCount(this.currentSWeap, 0);
        }
        if (statics.parent.sounds.soundEnabled) {
            statics.parent.sounds.playSound(this.s_ammoWarning);
        }
        if (statics.bAutoSwitchSec) {
            switchWeapons(2);
        }
    }

    public final void unLockItem(int i) {
        int size = this.unlockedItems.size();
        boolean z = false;
        int i2 = 0;
        while (true) {
            if (i2 >= size) {
                break;
            }
            int iIntValue = ((Integer) this.unlockedItems.elementAt(i2)).intValue();
            if (iIntValue != i) {
                if (iIntValue > i) {
                    break;
                } else {
                    i2++;
                }
            } else {
                z = true;
                break;
            }
        }
        if (z) {
            return;
        }
        try {
            this.unlockedItems.insertElementAt(new Integer(i), i2);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    final void toggleLight() {
        WTLight wTLight = this.shipLight;
        boolean z = !this.lightOn;
        this.lightOn = z;
        wTLight.setVisible(z);
    }

    public final void setVisibleEquipment() {
        String str;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader;
        try {
            try {
                if (this.i_shaders == 0) {
                    this.shaders = new Hashtable();
                    this.i_shaders = statics.parent.Wt.checkVersion("2.1") >= 0 ? 1 : 2;
                    if (this.i_shaders == 1) {
                        statics.parent.Wt.designedForVersion("2.1");
                    }
                }
                if (this.a_thrustSound != null) {
                    if (statics.parent.sounds.soundEnabled) {
                        this.a_thrustSound.setVolume(1);
                        this.a_thrustSound.start(1);
                    } else {
                        this.a_thrustSound.stop();
                    }
                }
                this.engine.applyStats();
                this.shield.applyStats();
                this.hull.applyStats();
                if (statics.parent.Camera != null && statics.parent.Camera.shipHud != null) {
                    statics.parent.Camera.shipHud.setHudDisplays(this.hull.itemId.id - 600, this.shield.itemId.id - 400, this.engine.itemId.id - 500);
                    statics.parent.Camera.shipHud.setPrimaryWeaponIcons(this.primaryWeapon);
                    statics.parent.Camera.shipHud.setSecondaryWeaponIcon(this.secondaryWeapons[this.currentSWeap]);
                    statics.parent.Camera.shipHud.setHp((this.hull.h_hp * 100.0f) / this.hull.h_maxHp, true);
                    statics.parent.Camera.shipHud.setShield((this.shield.s_shieldHp * 100.0f) / this.shield.s_maxShieldHp, true);
                    statics.parent.Camera.shipHud.setEnergy((this.engine.e_mana * 100.0f) / this.engine.e_maxMana, true);
                    statics.parent.Camera.shipHud.setResShip((int) this.hull.h_resources, getHullCapacity(true), true);
                    statics.parent.Camera.shipHud.setResStored(this.stashLevel, this.stashCapacity, true);
                    int i = 0;
                    do {
                        if (this.secondaryWeapons[i] != null) {
                            statics.parent.Camera.shipHud.setSecondaryWeaponCount(i, this.secondaryWeapons[i].itemId.ammo);
                        } else {
                            statics.parent.Camera.shipHud.setSecondaryWeaponCount(i, 0);
                        }
                        i++;
                    } while (i < 3);
                }
            } catch (Exception unused) {
            }
            int i2 = 0;
            do {
                try {
                    if (i2 >= this.hull.h_numPriWeaps || this.primaryWeapon[i2] == null) {
                        this.h_weaponGroups[i2].removeObject(this.mzlFlashGroups[i2]);
                        this.container.removeObject(this.h_weaponGroups[i2]);
                        this.visIDs[i2] = -1;
                    } else if (this.primaryWeapon[i2].itemId.id != this.visIDs[i2]) {
                        this.container.addObject(this.h_weaponGroups[i2]);
                        this.h_weaponGroups[i2].setPosition(this.hull.h_weaponOffsets[i2].x, this.hull.h_weaponOffsets[i2].y, this.hull.h_weaponOffsets[i2].z);
                        this.h_weaponGroups[i2].setOrientation(0.0f, 1.0f, 0.0f, this.hull.h_weaponDirs[i2]);
                        if (this.mzlFlashGroups[i2] != null) {
                            this.h_weaponGroups[i2].removeObject(this.mzlFlashGroups[i2]);
                        }
                        this.visIDs[i2] = this.primaryWeapon[i2].itemId.id;
                        if (this.visIDs[i2] == 103) {
                            this.primaryWeapon[i2].grpFlame = this.mzlFlashGroups[i2];
                            this.h_weaponGroups[i2].addObject(this.mzlFlashGroups[i2]);
                            this.mzlFlashGroups[i2].setPosition(0.0f, 0.0f, 1.4f);
                            if (this.primaryWeapon[i2].lgtFlash != null && statics.bEngineLight) {
                                this.mzlFlashGroups[i2].addObject(this.primaryWeapon[i2].lgtFlash);
                                this.primaryWeapon[i2].lgtFlash.setPosition(0.0f, 0.0f, 0.0f);
                            }
                            this.mzlFlashGroups[i2].attach(this.primaryWeapon[i2].shotModel);
                            this.mzlFlashGroups[i2].setVisible(false);
                        }
                        WTModel model = statics.parent.assets.getModel(this.primaryWeapon[i2].stats.s_model);
                        if (model == null) {
                            statics.alert(new StringBuffer().append("problem loading weapon model for weapon").append(i2).toString());
                        } else {
                            this.h_weaponGroups[i2].detach();
                            this.h_weaponGroups[i2].attach(model);
                            model.setMaterial(0, 0, 0, 0.0f, 0, 0, 0);
                            WTBitmap bitmap = statics.parent.assets.getBitmap(this.primaryWeapon[i2].stats.s_texture);
                            if (bitmap == null) {
                                statics.alert(new StringBuffer().append("problem loading texture for weapon").append(i2).toString());
                            } else {
                                model.setTexture(bitmap);
                            }
                        }
                    } else if (this.hull.itemId.id != this.visGunLayout) {
                        this.h_weaponGroups[i2].setPosition(this.hull.h_weaponOffsets[i2].x, this.hull.h_weaponOffsets[i2].y, this.hull.h_weaponOffsets[i2].z);
                        this.h_weaponGroups[i2].setOrientation(0.0f, 1.0f, 0.0f, this.hull.h_weaponDirs[i2]);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                i2++;
            } while (i2 < 4);
            this.visGunLayout = this.hull.itemId.id;
            this.container.removeObject(this.h_engineGroup);
            this.container.addObject(this.h_engineGroup);
            this.h_engineGroup.setPosition(this.hull.h_engineOffset.x, this.hull.h_engineOffset.y, this.hull.h_engineOffset.z);
            if (this.engine.itemId.id != this.visEngine || (this.engine.itemId.id == 503 && this.hull.itemId.id != this.visHull)) {
                this.visEngine = this.engine.itemId.id;
                this.visHull = this.hull.itemId.id;
                this.h_engineGroup.removeObject(this.grpFlare);
                this.h_engineGroup.removeObject(this.grpFlare2);
                statics.CleanGroup(this.h_engineGroup);
                this.bSecondFlare = false;
                if (this.visEngine > 500) {
                    this.h_engineGroup.addObject(this.grpFlare);
                    WTBitmap wTBitmap = statics.parent.common.ba_Flares[0];
                    if (this.i_shaders == 1) {
                        Object obj = this.shaders.get(wTBitmap);
                        if (obj == null) {
                            wTSurfaceShaderCreateSurfaceShader = statics.parent.Wt.createSurfaceShader();
                            wTSurfaceShaderCreateSurfaceShader.setNumLayers(1);
                            wTSurfaceShaderCreateSurfaceShader.setFrameBufferOperation(5);
                            wTSurfaceShaderCreateSurfaceShader.setLayerSource(0, 2);
                            wTSurfaceShaderCreateSurfaceShader.setLayerType(0, 3);
                            wTSurfaceShaderCreateSurfaceShader.setTexture(0, wTBitmap);
                            this.shaders.put(wTBitmap, wTSurfaceShaderCreateSurfaceShader);
                        } else {
                            wTSurfaceShaderCreateSurfaceShader = (WTSurfaceShader) obj;
                        }
                        this.mdlFlare.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader);
                    } else {
                        this.mdlFlare.setTexture(wTBitmap);
                    }
                    if (this.engine.itemId.id != 503 || this.hull.itemId.id == 601) {
                        str = new String(this.engine.stats.s_model);
                    } else {
                        str = this.hull.itemId.id == 602 ? new String(this.engine.stats.s_model2) : "";
                        if (this.hull.itemId.id == 603) {
                            str = new String(this.engine.stats.s_model3);
                        }
                        if (this.hull.itemId.id == 604) {
                            str = new String(this.engine.stats.s_model4);
                        }
                    }
                    if (str.endsWith("wsad")) {
                        WTActor wTActorCreateActor = statics.parent.Wt.createActor(str, statics.READ_TYPE);
                        wTActorCreateActor.setName(str);
                        if (wTActorCreateActor == null) {
                            statics.alert("Unrecognized hull/engine combo");
                        } else {
                            this.engineLoaded = false;
                            this.engineActor = wTActorCreateActor;
                        }
                    } else {
                        WTModel model2 = statics.parent.assets.getModel(str);
                        WTBitmap bitmap2 = statics.parent.assets.getBitmap(this.engine.stats.s_texture);
                        if (bitmap2 == null) {
                            statics.alert("problem loading texture for engine");
                        } else {
                            model2.setTexture(bitmap2);
                        }
                    }
                }
            }
            try {
                if (this.currentShield != this.hull.itemId.id) {
                    this.currentShield = this.hull.itemId.id;
                    if (this.shieldActor != null) {
                        this.shieldGroup.removeObject(this.shieldActor);
                        this.shieldActor.setUserData("");
                        this.shieldActor = null;
                    }
                    this.shieldLoaded = false;
                    String str2 = this.shield.stats.s_model;
                    if (str2 != null) {
                        this.shieldActor = statics.parent.Wt.createActor(str2, statics.READ_TYPE);
                        this.shieldActor.setUserData(this);
                        this.shieldActor.setName(str2);
                    }
                }
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    @Override // dark.object
    public final void update() {
        try {
            if (this.isdead) {
                this.setVel = 0.0f;
                updateFlare();
                if (!this.mobile || statics.amap.GetHeight(this.position.x, this.position.z) >= this.position.y - 1.0f) {
                    this.velVector.Reset();
                    if (this.fTimeToPuff >= 0.0f) {
                        this.fTimeToPuff -= statics.timingTick;
                        return;
                    }
                    this.fTimeToPuff = 0.1f;
                    this.scratch1.setTo(this.position.x, this.position.y + (((float) Math.random()) * 20.0f) + 20.0f, this.position.z);
                    fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, this.position, new XYZ_Vector(this.scratch1), 1.0f, statics.parent.common.ba_explosionBitmapArray[(int) (Math.random() * ((double) statics.parent.common.ba_explosionBitmapArray.length))], 5.0f, 0.0f, (float) ((Math.random() * 5.0d) + 5.0d), 4, 4, 15.0f, false);
                    return;
                }
                this.a_thrustSound.setVolume(0);
                if (this.bShadow) {
                    doShadow();
                }
                MathMethods.AddScaled(this.velVector, statics.gravityAccel, 4.0f * statics.timingTick, this.velVector);
                MathMethods.AddScaled(this.position, this.velVector, statics.timingTick, this.scratch1);
                if (this.container.checkCollision(this.scratch1.x, this.scratch1.y, this.scratch1.z, false, 1) != null) {
                    this.mobile = false;
                }
                this.position.setTo(this.scratch1);
                this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                fx_GravitonParticle.spawnExp(this.position, (((float) Math.random()) * 5.0f) + 5.0f);
                if (!this.mobile || statics.amap.GetHeight(this.position.x, this.position.z) >= this.position.y - 1.0f) {
                    if (this.theShadow != null) {
                        this.theShadow.stopShadow();
                    }
                    this.container.setConstantRotation(0.0f, 1.0f, 0.0f, 0.0f);
                    statics.parent.common.explosion.newExp(this.position, 0.0f, new XYZ_Vector(), 0.0f, 1);
                    statics.parent.Camera.shipHud.setRespawnMessage(true);
                    return;
                }
                return;
            }
            if (this.fTimeToBlowSmoke > 0.0f) {
                this.fTimeToBlowSmoke -= statics.timingTick;
                if (this.fTimeToPuff < 0.0f) {
                    this.fTimeToPuff = 0.1f;
                    if (((Math.random() + 0.05000000074505806d) * ((double) this.hull.h_maxHp)) / 2.0d > this.hull.h_hp) {
                        fx_GravitonParticle.spawnExp(this.position, (((float) Math.random()) * 5.0f) + 5.0f);
                    }
                } else {
                    this.fTimeToPuff -= statics.timingTick;
                }
            }
            updateFlare();
            applyActor();
            this.engine.applyStats();
            this.shield.applyStats();
            this.hull.applyStats();
            if (this.desiredHeading >= 360.0f) {
                this.desiredHeading -= 360.0f;
            }
            if (this.desiredHeading < 0.0f) {
                this.desiredHeading += 360.0f;
            }
            this.tFloatP = turnTo(this.heading, this.desiredHeading);
            this.tFloat = this.hull.h_massAdjustment * this.engine.e_turnVel * statics.timingTick;
            if (this.tFloatP < -5.0f) {
                this.bank += this.tFloat * 0.8f;
            }
            if (this.tFloatP > 5.0f) {
                this.bank -= this.tFloat * 0.8f;
            }
            if (this.tFloat < Math.abs(this.tFloatP)) {
                this.heading += this.tFloat * (this.tFloatP / Math.abs(this.tFloatP));
            } else {
                this.heading += this.tFloatP;
            }
            this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
            if (Math.abs(this.bank) > 1.0f) {
                this.bank *= 0.75f;
                if (this.bank > 45.0f) {
                    this.bank = 45.0f;
                }
                if (this.bank < -45.0f) {
                    this.bank = -45.0f;
                }
                if (Math.abs(this.bank) < 1.0f) {
                    this.bank = 0.0f;
                }
                this.container.setRotation(0.0f, 0.0f, 1.0f, this.bank);
            }
            if (this.position.x < this.minX) {
                this.position.x = this.minX;
            }
            if (this.position.x > this.maxX) {
                this.position.x = this.maxX;
            }
            if (this.position.z < this.minZ) {
                this.position.z = this.minZ;
            }
            if (this.position.z > this.maxZ) {
                this.position.z = this.maxZ;
            }
            super.update();
            this.tFloatP = this.engine.e_acceleration * statics.timingTick * 0.5f;
            if (this.setVel > this.tFloatP) {
                this.setVel -= this.tFloatP;
            } else if (this.setVel < 0.0f - this.tFloatP) {
                this.setVel += this.tFloatP;
            } else {
                this.setVel = 0.0f;
            }
            if (this.secondaryWeapons[this.currentSWeap] != null) {
                this.secondaryWeapons[this.currentSWeap].update();
            }
            for (int i = 0; i < this.hull.h_numPriWeaps; i++) {
                if (this.primaryWeapon[i] != null) {
                    this.primaryWeapon[i].update();
                }
            }
            if (this.shieldLoaded) {
                if (this.shieldHit > 0.0f) {
                    this.shieldOpacity = (int) ((this.shieldHit / this.shield.s_maxShieldHp) * 512.0f);
                    if (this.shieldOpacity > 177) {
                        this.shieldOpacity = 177;
                    }
                    if (!this.shieldVisible) {
                        WTGroup wTGroup = this.shieldGroup;
                        this.shieldVisible = true;
                        wTGroup.setVisible(true);
                    }
                    this.shieldActor.setOpacity(this.shieldOpacity);
                    this.shieldHit -= this.shield.s_maxShieldHp * statics.timingTick;
                } else {
                    this.shieldHit = 0.0f;
                    if (this.shieldVisible) {
                        WTGroup wTGroup2 = this.shieldGroup;
                        this.shieldVisible = false;
                        wTGroup2.setVisible(false);
                    }
                }
            } else if (this.shieldVisible) {
                WTGroup wTGroup3 = this.shieldGroup;
                this.shieldVisible = false;
                wTGroup3.setVisible(false);
            }
            if (this.a_thrustSound != null) {
                this.a_thrustSound.setVolume((int) (70.0f * Math.abs(this.setVel / this.engine.e_maxVel)));
            }
            if (statics.parent.Camera.shipHud != null) {
                statics.parent.Camera.shipHud.setHp((this.hull.h_hp * 100.0f) / this.hull.h_maxHp);
                statics.parent.Camera.shipHud.setShield((this.shield.s_shieldHp * 100.0f) / this.shield.s_maxShieldHp);
                statics.parent.Camera.shipHud.setEnergy((this.engine.e_mana * 100.0f) / this.engine.e_maxMana);
                statics.parent.Camera.shipHud.setResShip((int) this.hull.h_resources, getHullCapacity());
                statics.parent.Camera.shipHud.setResStored(this.stashLevel, this.stashCapacity);
            }
            this.trails = false;
            if (this.fHarmTouch > 0.0f) {
                this.fHarmTouch -= statics.timingTick;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void SelectFirstSecondaryWeap() {
        try {
            this.currentSWeap = 0;
            while (this.currentSWeap < 3 && this.secondaryWeapons[this.currentSWeap] == null) {
                this.currentSWeap++;
            }
            if (this.currentSWeap == 3) {
                this.currentSWeap = 0;
            }
            if (statics.parent.Camera.shipHud != null) {
                statics.parent.Camera.shipHud.setSecondaryWeaponIcon(this.secondaryWeapons[this.currentSWeap]);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void updateFlare() {
        this.fFlareSize = Math.max(this.fFlareSize - (4.0f * statics.timingTick), 0.2f);
        if (this.fFlareSize < this.fMaxFlareSize - (4.1f * statics.timingTick)) {
            this.grpFlare.setAbsoluteScale(this.fFlareSize, this.fFlareSize, this.fFlareSize);
            if (this.bSecondFlare) {
                this.grpFlare2.setAbsoluteScale(this.fFlareSize, this.fFlareSize, this.fFlareSize);
            }
            if (statics.bEngineLight) {
                this.tFloat = (this.fFlareSize / this.fMaxFlareSize) * 75.0f;
                this.tFloat = MathMethods.Clamp(this.tFloat, 0.0f, 75.0f);
                this.ltFlare.setColor(((int) this.tFloat) + 10, 0, 0);
            }
        }
        if (this.trails) {
            this.scratch1.setTo(this.grpFlare.getAbsolutePosition());
            fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, this.scratch1, null, 0.0f, statics.parent.common.ba_Flares[0], -2.0f, -30.0f, 5.0f, 1, 1, 0.0f, false);
            if (this.bSecondFlare) {
                this.scratch1.setTo(this.grpFlare2.getAbsolutePosition());
                fx_GravitonParticle.spawn(statics.parent.common.s_fx_Gravitons, this.scratch1, null, 0.0f, statics.parent.common.ba_Flares[0], -2.0f, -30.0f, 5.0f, 1, 1, 0.0f, false);
            }
        }
    }

    public void ImACheatingBastard() {
        if (this.unlockedItems == null) {
            this.unlockedItems = new Vector();
        }
        int i = 101;
        do {
            unLockItem(i);
            i++;
        } while (i < 110);
        int i2 = 201;
        do {
            unLockItem(i2);
            i2++;
        } while (i2 < 211);
        int i3 = 401;
        do {
            unLockItem(i3);
            i3++;
        } while (i3 < 405);
        int i4 = 501;
        do {
            unLockItem(i4);
            i4++;
        } while (i4 < 505);
        int i5 = 601;
        do {
            unLockItem(i5);
            i5++;
        } while (i5 < 605);
        int i6 = 801;
        do {
            unLockItem(i6);
            i6++;
        } while (i6 < 803);
    }

    public final boolean willRemovingTheEngineCrashTheWebdriver() {
        return (this.engineActor == null || this.engineLoaded) ? false : true;
    }

    @Override // dark.object
    public WTObject initResources(float f, float f2, float f3) {
        if (this.actorPath != null && this.actorPath.equals(this.hull.h_modelName)) {
            return null;
        }
        WTActor wTActor = null;
        try {
            if (this.actor != null) {
                this.actor.setUserData("");
                this.actor.stopMotion();
                this.container.removeObject(this.actor);
            }
            this.actor = null;
            this.container.detach();
            this.usesActor = false;
            this.hull.applyStats();
            if (this.hull.h_modelName.endsWith(".wsad")) {
                this.actorPath = new String(this.hull.h_modelName);
                this.actor = statics.parent.Wt.createActor(this.hull.h_modelName, statics.READ_TYPE);
                this.actor.setName(new StringBuffer().append(this.hull.h_modelName).append(" PlayerActor").toString());
                this.container.setName(new StringBuffer().append(this.hull.h_modelName).append(" PlayerGroup").toString());
                this.container.setUserData(this);
                this.actorLoaded = false;
                this.actor.setAbsoluteScale(f, f2, f3);
                this.actor.setUserData(this);
                this.actor.setCollisionMask(this.collisionMask);
                this.usesActor = true;
                wTActor = this.actor;
            } else if (this.hull.h_modelName.endsWith(".wt")) {
                WTActor model = statics.parent.assets.getModel(this.hull.h_modelName);
                this.container.attach(model);
                model.setAbsoluteScale(f, f2, f3);
                for (int i = 0; i < this.hull.h_numParts; i++) {
                    model.setTexture(statics.parent.assets.getBitmap(this.hull.h_partTextures[i][0]), this.hull.h_partTextures[i][1]);
                }
                this.usesActor = false;
                wTActor = model;
            }
            if (this.mobile) {
                if (this.usesActor) {
                    this.actor.setCollisionBox(this.hull.BBoxMin.x, this.hull.BBoxMax.x, this.hull.BBoxMin.y, this.hull.BBoxMax.y, this.hull.BBoxMin.z, this.hull.BBoxMax.z);
                } else {
                    this.container.setCollisionBox(this.hull.BBoxMin.x, this.hull.BBoxMax.x, this.hull.BBoxMin.y, this.hull.BBoxMax.y, this.hull.BBoxMin.z, this.hull.BBoxMax.z);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return wTActor;
    }

    public void acquireTarget() {
        if (this.secondaryWeapons[this.currentSWeap] == null) {
            return;
        }
        float f = 3000.0f;
        this.target = null;
        TMAPDEF tmapdef = statics.amap;
        int i = tmapdef.cPointer;
        for (int i2 = 0; i2 < i; i2++) {
            TMAPPATCH tmappatch = tmapdef.a_VisList[i2];
            if (tmappatch != null) {
                for (int i3 = 0; i3 < tmappatch.ObjCount; i3++) {
                    if (tmappatch.ObjectList[i3].objRef != null) {
                        object objectVar = tmappatch.ObjectList[i3].objRef;
                        if (objectVar.team == 0 && (objectVar.collisionMask & statics.parent.Ship.secondaryWeapons[this.currentSWeap].targetSelectMask) > 0) {
                            float fSquaredDistanceBetweenXZ = MathMethods.SquaredDistanceBetweenXZ(statics.mouseWorldPos, objectVar.position);
                            if (fSquaredDistanceBetweenXZ <= f && Math.abs(objectVar.position.y - statics.parent.Ship.position.y) < 1.0f) {
                                this.target = objectVar;
                                f = fSquaredDistanceBetweenXZ;
                            }
                        }
                    }
                }
            }
        }
    }

    public final void ResetFlarePos() {
        try {
            WTGroup objectByName = this.h_engineGroup.getObjectByName("flare1");
            if (objectByName != null) {
                this.scratch1.setTo(objectByName.getAbsolutePosition());
                this.grpFlare.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
                this.grpFlare.setLookAt(statics.parent.Camera.cam);
            } else {
                this.grpFlare.unsetLookAt();
            }
            WTGroup objectByName2 = this.h_engineGroup.getObjectByName("flare2");
            if (objectByName2 == null) {
                this.grpFlare2.unsetLookAt();
                return;
            }
            this.scratch1.setTo(objectByName2.getAbsolutePosition());
            this.grpFlare2.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
            this.grpFlare2.setLookAt(statics.parent.Camera.cam);
            this.bSecondFlare = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void switchWeapons(int i) {
        if (i == 2) {
            try {
                long j = 0;
                if (this.secondaryWeapons[this.currentSWeap] != null) {
                    j = (this.secondaryWeapons[this.currentSWeap].w_lastFire + this.secondaryWeapons[this.currentSWeap].w_fireInterval) - statics.currentTime;
                }
                int i2 = 0;
                do {
                    this.currentSWeap++;
                    if (this.currentSWeap > 2) {
                        this.currentSWeap = 0;
                    }
                    if (this.secondaryWeapons[this.currentSWeap] != null) {
                        break;
                    } else {
                        i2++;
                    }
                } while (i2 < 3);
                if (i2 >= 2 || this.secondaryWeapons[this.currentSWeap] == null) {
                    statics.parent.sounds.playSound(this.s_ammoWarning);
                } else {
                    statics.parent.sounds.playSound(hud.sMessageBeepSound);
                }
                if (statics.parent.Camera.shipHud != null) {
                    statics.parent.Camera.shipHud.setSecondaryWeaponIcon(this.secondaryWeapons[this.currentSWeap]);
                }
                if (this.secondaryWeapons[this.currentSWeap] != null) {
                    this.secondaryWeapons[this.currentSWeap].w_lastFire = (statics.currentTime - this.secondaryWeapons[this.currentSWeap].w_fireInterval) + j;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public final boolean isUnlocked(int i) {
        int size = this.unlockedItems.size();
        for (int i2 = 0; i2 < size; i2++) {
            if (((Integer) this.unlockedItems.elementAt(i2)).intValue() == i) {
                return true;
            }
        }
        return false;
    }

    public void teleportTo(XYZ_Vector xYZ_Vector) {
        teleportTo(xYZ_Vector, true);
    }

    public final boolean docking() {
        switch (this.dockState) {
            case 0:
                statics.parent.sounds.playSound(this.sBayStartup);
                this.dockState++;
                break;
            case 1:
                break;
            case 2:
                this.dockState++;
                return false;
            default:
                return true;
        }
        updateFlare();
        float f = statics.timingTick / 2.0f;
        this.hull.h_hp = Math.min(this.hull.h_maxHp, this.hull.h_hp + (this.hull.h_maxHp * f));
        this.shield.s_shieldHp = Math.min(this.shield.s_maxShieldHp, this.shield.s_shieldHp + (this.shield.s_maxShieldHp * f));
        this.engine.e_mana = Math.min(this.engine.e_maxMana, this.engine.e_mana + (this.engine.e_maxMana * f));
        this.tFloat = Math.min(Math.min(this.stashCapacity - this.stashLevel, this.hull.h_resources), getHullCapacity() * f);
        if (this.tFloat >= 1.0f || this.tFloat <= 0.0f) {
            this.stashLevel += (int) this.tFloat;
            this.hull.h_resources -= (int) this.tFloat;
        } else {
            this.stashLevel++;
            this.hull.h_resources = 0.0f;
        }
        if (statics.parent.Camera != null && statics.parent.Camera.shipHud != null) {
            statics.parent.Camera.shipHud.setHp((this.hull.h_hp * 100.0f) / this.hull.h_maxHp, true);
            statics.parent.Camera.shipHud.setShield((this.shield.s_shieldHp * 100.0f) / this.shield.s_maxShieldHp, true);
            statics.parent.Camera.shipHud.setEnergy((this.engine.e_mana * 100.0f) / this.engine.e_maxMana, true);
            statics.parent.Camera.shipHud.setResShip((int) this.hull.h_resources, getHullCapacity(), true);
            statics.parent.Camera.shipHud.setResStored(this.stashLevel, this.stashCapacity, true);
        }
        if (this.hull.h_hp != this.hull.h_maxHp || this.shield.s_shieldHp != this.shield.s_maxShieldHp || this.engine.e_mana != this.engine.e_maxMana || this.hull.h_resources != 0.0f) {
            return false;
        }
        this.dockState++;
        return false;
    }

    public player(String str) {
        super(null, 0.0f, false);
        this.i_shaders = 0;
        statics.parent.Ship = this;
        this.name = str;
        this.respawnHeading = this.heading;
        this.stashCapacity = 200000;
        this.stashLevel = 0;
        this.team = 1;
        this.bShadow = true;
        this.useItems = true;
        this.collisionCheckMask = 1946;
        this.collisionMask = 4;
        this.childCollisionCheckMask = 1922;
        this.collisionCheckType = 1;
        this.radius = 3.0f;
        this.unlockedItems = new Vector();
        this.strafeVec = new XYZ_Vector();
        this.tVec = new XYZ_Vector();
        this.invList = new ItemList();
        this.secondaryWeapons = new I_Weapon[3];
        this.primaryWeapon = new I_Weapon[4];
        this.equipment = new I_Equip[4];
        this.mzlFlashGroups = new WTGroup[4];
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("Player group");
        this.container.setCollisionMask(this.collisionMask);
        this.container.setUserData(this);
        statics.parent.Ground.gWorld.addObject(this.container);
        this.h_engineGroup = statics.parent.Wt.createGroup();
        this.h_engineGroup.setName("h_engineGroup");
        this.h_weaponGroups = new WTGroup[4];
        int i = 0;
        do {
            this.h_weaponGroups[i] = statics.parent.Wt.createGroup();
            this.h_weaponGroups[i].setName(new StringBuffer().append("h_weaponGroups[").append(i).append("]").toString());
            this.mzlFlashGroups[i] = statics.parent.Wt.createGroup();
            this.mzlFlashGroups[i].setName(new StringBuffer().append("mzlFlashGroups[").append(i).append("]").toString());
            i++;
        } while (i < 4);
        this.sSounds = new String[6];
        int i2 = 0;
        do {
            this.sSounds[i2] = statics.darkScript.getScriptSetting(new StringBuffer().append("/Sounds/Player/shieldHit").append(i2 + 1).toString());
            i2++;
        } while (i2 < 2);
        int i3 = 2;
        do {
            this.sSounds[i3] = statics.darkScript.getScriptSetting(new StringBuffer().append("/Sounds/Player/hullHit").append(i3 - 1).toString());
            i3++;
        } while (i3 < 6);
        this.visIDs = new int[4];
        int i4 = 0;
        do {
            this.visIDs[i4] = -1;
            i4++;
        } while (i4 < 4);
        this.shieldGroup = statics.parent.Wt.createGroup();
        this.shieldGroup.setName("ShieldGroup");
        this.container.addObject(this.shieldGroup);
        this.shieldGroup.setPosition(0.0f, 0.0f, 0.0f);
        this.shieldVisible = false;
        this.shieldGroup.setVisible(this.shieldVisible);
        this.shieldOpacity = -1;
        this.shipLight = statics.parent.Wt.createLight(2);
        this.shipLight.setName("shipLight");
        this.container.addObject(this.shipLight);
        this.shipLight.setPosition(0.0f, 5.0f, 5.0f);
        this.shipLight.setOrientation(0.0f, 1.0f, 0.0f, 0.0f);
        this.shipLight.setRotation(1.0f, 0.0f, 0.0f, 10.0f);
        this.shipLight.setUmbra(50.0f);
        this.shipLight.setPenumbra(110.0f);
        this.shipLight.setLinearAttenuation(0.05f);
        this.shipLight.setConstantAttenuation(1.0f);
        this.shipLight.setQuadraticAttenuation(0.0f);
        this.shipLight.setRange(100.0f);
        this.shipLight.setCollisionMask(0);
        this.lightOn = true;
        this.shipLight.setVisible(this.lightOn);
        this.shipPointLight = statics.parent.Wt.createLight(1);
        this.shipPointLight.setName("shipPointLight");
        this.container.addObject(this.shipPointLight);
        this.shipPointLight.setPosition(0.0f, 4.0f, 0.0f);
        this.shipPointLight.setLinearAttenuation(0.05f);
        this.shipPointLight.setConstantAttenuation(0.8f);
        this.shipPointLight.setQuadraticAttenuation(0.0f);
        this.shipPointLight.setCollisionMask(0);
        this.shipPointLight.setRange(4.5f);
        this.fFlareSize = 0.1f;
        this.fMaxFlareSize = 5.0f;
        this.mdlFlare = statics.parent.Wt.createPlane(1.0f, 1.0f, false, 0.0f, 0.0f, 1);
        this.mdlFlare.setName("engine flare model");
        this.mdlFlare.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
        this.grpFlare = statics.parent.Wt.createGroup();
        this.grpFlare.setName("grpFlare");
        this.grpFlare.attach(this.mdlFlare);
        this.grpFlare.setPosition(0.0f, 0.0f, -3.0f);
        this.grpFlare2 = statics.parent.Wt.createGroup();
        this.grpFlare2.setName("grpFlare2");
        this.grpFlare2.attach(this.mdlFlare);
        this.grpFlare2.setPosition(0.0f, 0.0f, -3.0f);
        addRemoveLight(true);
        this.sBayStartup = statics.darkScript.getScriptSetting("/Sounds/Bay/startup");
        statics.parent.sounds.loadSound(this.sBayStartup);
    }

    public void teleportTo(XYZ_Vector xYZ_Vector, boolean z) {
        teleportTo(xYZ_Vector.x, xYZ_Vector.y, xYZ_Vector.z, z);
    }

    public void teleportTo(float f, float f2, float f3) {
        teleportTo(f, f2, f3, true);
    }

    public void teleportTo(float f, float f2, float f3, boolean z) {
        this.position.setTo(f, f2, f3);
        statics.amap.ClearVisList();
        if (z) {
            this.velVector.setTo(0.0f, 0.0f, 0.0f);
            this.setVel = 0.0f;
        }
        this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        statics.parent.Camera.setTarget(this);
    }

    public void strafe(int i) {
        if (this.fControllessTimer > 0.0f || this.trails) {
            return;
        }
        if (i < 0) {
            this.strafeVec.setTo(0.0f - trig.cos(this.heading), 0.0f, trig.sin(this.heading));
            this.strafeVec.Normalize();
        } else {
            this.strafeVec.setTo(trig.cos(this.heading), 0.0f, 0.0f - trig.sin(this.heading));
            this.strafeVec.Normalize();
        }
        this.strafeVec.y = 0.0f;
        MathMethods.AddScaled(this.velVector, this.strafeVec, this.engine.e_strafeVel * this.hull.h_massAdjustment * statics.timingTick, this.velVector);
        this.engine.e_mana -= (statics.timingTick * this.engine.e_manaRecharge) * 0.3f;
    }

    public void afterburner() {
        if (this.fControllessTimer > 0.0f || this.engine.e_mana <= statics.timingTick * 200.0f) {
            if (this.setVel > this.engine.e_maxVel) {
                this.setVel = this.engine.e_maxVel;
                return;
            }
            return;
        }
        this.setVel += this.engine.e_acceleration * 2.0f * this.hull.h_massAdjustment * statics.timingTick;
        if (this.setVel > this.engine.e_maxVel * 2.0f) {
            this.setVel = this.engine.e_maxVel * 2.0f;
        }
        if (this.setVel < this.engine.e_minVel) {
            this.setVel = this.engine.e_minVel;
        }
        this.engine.e_mana -= statics.timingTick * 100.0f;
        this.fFlareSize = MathMethods.Clamp(this.fFlareSize + (8.0f * statics.timingTick), 0.1f, this.fMaxFlareSize);
        this.trails = true;
    }

    public final void applyActor() {
        if (!this.shieldLoaded && this.shieldActor != null) {
            this.shieldLoaded = this.shieldActor.isLoaded();
            if (this.shieldLoaded) {
                this.shieldGroup.addObject(this.shieldActor);
                this.shieldActor.setPosition(0.0f, 0.0f, 0.0f);
                this.shieldActor.setColor(255, 255, 255);
            }
        }
        if (!this.engineLoaded && this.engineActor != null) {
            this.engineLoaded = this.engineActor.isLoadedWithChildren();
            if (this.engineLoaded) {
                this.h_engineGroup.addObject(this.engineActor);
                try {
                    this.h_engineGroup.removeObject(this.grpFlare);
                    WTGroup objectByName = this.engineActor.getObjectByName("flare1");
                    if (objectByName != null) {
                        this.h_engineGroup.addObject(this.grpFlare);
                        this.scratch1.setTo(objectByName.getAbsolutePosition());
                        this.grpFlare.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
                        this.grpFlare.setLookAt(statics.parent.Camera.cam);
                    } else {
                        this.grpFlare.unsetLookAt();
                    }
                    this.h_engineGroup.removeObject(this.grpFlare2);
                    WTGroup objectByName2 = this.engineActor.getObjectByName("flare2");
                    if (objectByName2 != null) {
                        this.h_engineGroup.addObject(this.grpFlare2);
                        this.scratch1.setTo(objectByName2.getAbsolutePosition());
                        this.grpFlare2.setAbsolutePosition(this.scratch1.x, this.scratch1.y, this.scratch1.z);
                        this.grpFlare2.setLookAt(statics.parent.Camera.cam);
                        this.bSecondFlare = true;
                    } else {
                        this.grpFlare2.unsetLookAt();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                this.engineActor = null;
            }
        }
        if (!this.usesActor || this.actorLoaded) {
            return;
        }
        this.actorLoaded = this.actor.getIsLoaded();
        if (this.actorLoaded) {
            int childCount = this.container.getChildCount();
            int i = 0;
            while (true) {
                if (i >= childCount) {
                    break;
                }
                WTActor childByIndex = this.container.getChildByIndex(i);
                if (childByIndex.getObjectType() == 262198) {
                    this.container.removeObject(childByIndex);
                    break;
                }
                i++;
            }
            this.container.addObject(this.actor);
        }
    }

    @Override // dark.object
    public void destruct() {
        if (this.isdead) {
            return;
        }
        try {
            statics.parent.fRespawnTimer = 1.0f;
            for (int i = 0; i < this.hull.h_numPriWeaps; i++) {
                if (this.primaryWeapon[i] != null) {
                    this.primaryWeapon[i].doFire(this, true, this.position, this.heading, this.scratch1, null);
                }
            }
            if (statics.parent.iDifficulty >= 3) {
                this.currentSWeap = 0;
                for (int i2 = 0; i2 < this.secondaryWeapons.length; i2++) {
                    if (this.secondaryWeapons[i2] != null) {
                        this.secondaryWeapons[i2].delete();
                    }
                    this.secondaryWeapons[i2] = null;
                    statics.parent.Camera.shipHud.setSecondaryWeaponCount(i2, 0);
                    statics.parent.Camera.shipHud.setSecondaryWeaponIcon(this.secondaryWeapons[i2]);
                }
            }
            int i3 = 0;
            switch (this.hull.itemId.id) {
                case 601:
                    i3 = 6;
                    break;
                case 602:
                    i3 = 8;
                    break;
                case 603:
                    i3 = 10;
                    break;
                case 604:
                    i3 = 14;
                    break;
            }
            statics.parent.common.explosion.newExp(this.position, this.heading, this.velVector, 0.0f, i3, 15.0f);
            this.shieldHit = 0.0f;
            WTGroup wTGroup = this.shieldGroup;
            this.shieldVisible = false;
            wTGroup.setVisible(false);
            this.isdead = true;
            this.container.setConstantRotation(Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, Math.random() < 0.5d ? 0 : 1, ((float) Math.random()) * 300.0f);
            statics.parent.incStat(3);
            statics.parent.St_Deaths++;
            if (this.hull.h_resources > 0.0f) {
                try {
                    if (statics.mapScript.getScriptSetting("/Objects/DroppedRes") != null) {
                        TMAPOBJECT tmapobject = statics.parent.Ground.getmapobj();
                        tmapobject.init(statics.amap);
                        TMAPPATCH tmappatch = statics.amap.patchList[statics.amap.GetPatchId(this.position)];
                        MathMethods.VectorDifference(this.position, tmappatch.Position, tmapobject.Position);
                        tmapobject.Rotation.y = this.heading;
                        tmapobject.name = new StringBuffer().append("DroppedStuff").append((float) Math.random()).toString();
                        statics.parent.CreateObject2(tmapobject, statics.mapScript, "/Objects/DroppedRes", true, tmappatch.Position);
                        tmappatch.AddObject(tmapobject);
                        if (tmapobject.objRef instanceof groundResource) {
                            groundResource groundresource = (groundResource) tmapobject.objRef;
                            groundResource groundresource2 = (groundResource) tmapobject.objRef;
                            groundresource2.h_resources = this.hull.h_resources * 0.75f;
                            groundresource.h_maxResources = (int) r2;
                            this.hull.h_resources = 0.0f;
                        }
                        tmapobject.Id = -1;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    public final int getHullCapacity() {
        return getHullCapacity(false);
    }

    public final int getHullCapacity(boolean z) {
        if (this.iCurrentHullCalculatedFor != this.hull.itemId.id || z) {
            try {
                this.iCurrentHullCalculatedFor = this.hull.itemId.id;
                this.iCurrentCapacity = this.hull.h_maxResources;
                for (int i = 0; i < this.equipment.length; i++) {
                    if (this.equipment[i] != null) {
                        this.equipment[i].applyStats();
                        this.iCurrentCapacity = (int) (this.iCurrentCapacity + this.equipment[i].cargo_res);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return this.iCurrentCapacity;
    }

    public final void addRemoveLight(boolean z) {
        if (!z || !statics.bEngineLight) {
            if (this.ltFlare == null || this.grpFlare == null) {
                return;
            }
            this.grpFlare.removeObject(this.ltFlare);
            this.ltFlare = null;
            return;
        }
        if (this.ltFlare == null) {
            this.ltFlare = statics.parent.Wt.createLight(1);
            this.ltFlare.setName("ltFlare");
            this.grpFlare.addObject(this.ltFlare);
            this.ltFlare.setPosition(0.0f, 0.0f, 0.0f);
            this.ltFlare.setLinearAttenuation(0.05f);
            this.ltFlare.setConstantAttenuation(0.5f);
            this.ltFlare.setQuadraticAttenuation(0.005f);
            this.ltFlare.setCollisionMask(0);
            this.ltFlare.setRange(25.0f);
        }
    }

    @Override // dark.object
    public void delete() {
        if (this.primaryWeapon != null) {
            for (int i = 0; i < this.primaryWeapon.length; i++) {
                if (this.primaryWeapon[i] != null) {
                    this.primaryWeapon[i].delete();
                    this.primaryWeapon[i] = null;
                }
            }
            this.primaryWeapon = null;
        }
        if (this.h_weaponGroups != null) {
            for (int i2 = 0; i2 < this.h_weaponGroups.length; i2++) {
                if (this.h_weaponGroups[i2] != null) {
                    statics.CleanGroup(this.h_weaponGroups[i2]);
                    this.container.removeObject(this.h_weaponGroups[i2]);
                    this.h_weaponGroups[i2] = null;
                }
            }
            this.h_weaponGroups = null;
        }
        if (this.h_engineGroup != null) {
            statics.CleanGroup(this.h_engineGroup);
            statics.RemoveGroupFromWorld(this.h_engineGroup);
            this.h_engineGroup = null;
        }
        if (this.invList != null) {
            this.invList.delete();
        }
        this.invList = null;
        if (this.secondaryWeapons != null) {
            for (int i3 = 0; i3 < this.secondaryWeapons.length; i3++) {
                if (this.secondaryWeapons[i3] != null) {
                    this.secondaryWeapons[i3].delete();
                    this.secondaryWeapons[i3] = null;
                }
            }
            this.secondaryWeapons = null;
        }
        if (this.shipLight != null) {
            statics.RemoveGroupFromWorld(this.shipLight);
        }
        if (this.shipPointLight != null) {
            statics.RemoveGroupFromWorld(this.shipPointLight);
        }
        if (this.ltFlare != null) {
            statics.RemoveGroupFromWorld(this.ltFlare);
        }
        if (this.mdlFlare != null) {
            this.mdlFlare.removeTexture();
        }
        if (this.grpFlare != null) {
            statics.CleanGroup(this.grpFlare);
            statics.RemoveGroupFromWorld(this.grpFlare);
        }
        if (this.grpFlare2 != null) {
            statics.CleanGroup(this.grpFlare2);
            statics.RemoveGroupFromWorld(this.grpFlare2);
        }
        this.grpFlare2 = null;
        this.grpFlare = null;
        this.ltFlare = null;
        this.shipPointLight = null;
        this.shipLight = null;
        super.delete();
        this.shieldGroup = null;
        if (this.shieldActor != null) {
            this.shieldActor.setUserData("");
        }
        if (this.engineActor != null) {
            this.engineActor.setUserData("");
        }
        this.engineActor = null;
        this.shieldActor = null;
        this.a_thrustSound = null;
    }

    public void firePrimary(boolean z) {
        for (int i = 0; i < this.hull.h_numPriWeaps; i++) {
            if (this.primaryWeapon[i] != null && this.primaryWeapon[i].itemId.enable && this.h_weaponGroups[i] != null && (z || this.primaryWeapon[i].checkFire())) {
                this.tVec.setTo(this.h_weaponGroups[i].getAbsolutePosition());
                this.tFloat = this.hull.h_weaponDirs[i] + this.heading;
                this.scratch1.setTo(trig.sin(this.tFloat), 0.0f, trig.cos(this.tFloat));
                this.primaryWeapon[i].fire(this, z, this.tVec, this.tFloat, this.scratch1, null);
            }
        }
    }

    @Override // dark.object
    public void hitFor(float f) {
        if (this.isdead || f <= 0.0f) {
            return;
        }
        float f2 = f * statics.parent.fNMEDamageMultiplier;
        statics.parent.incStat(2, f2);
        if (this.shield.s_shieldHp > f2) {
            this.shield.s_shieldHp -= f2;
            this.shieldHit = Math.max(this.shield.s_maxShieldHp * 0.1f, this.shieldHit + f2);
            statics.parent.sounds.playSound(this.sSounds[(int) (Math.random() * 2.0d)]);
        } else {
            this.hull.h_hp -= f2 - this.shield.s_shieldHp;
            this.shieldHit += this.shield.s_shieldHp;
            this.shield.s_shieldHp = 0.0f;
            statics.parent.sounds.playSound(this.sSounds[((int) (Math.random() * 4.0d)) + 2]);
            this.fTimeToBlowSmoke = 5.0f - (5.0f * (this.hull.h_hp / this.hull.h_maxHp));
            fx_GravitonParticle.spawnExp(this.position, (((float) Math.random()) * 5.0f) + 5.0f);
        }
        if (this.hull.h_hp < 0.0f) {
            this.killme = true;
        }
    }
}
