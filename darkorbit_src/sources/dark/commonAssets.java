package dark;

import java.util.Enumeration;
import java.util.Hashtable;
import pStats.cDarkItemStats;
import util.ArrayList;
import util.XYZ_Vector;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTSurfaceShader;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/commonAssets.class */
public class commonAssets {
    private boolean bFontsLoaded;
    WTModel m_debris1;
    WTModel m_debris2;
    WTModel m_debris3;
    WTModel m_spark;
    WTModel m_sparkFlare;
    WTModel m_TEMP;
    public WTBitmap b_shadowBitmap;
    private WTBitmap b_contrailBitmap;
    private WTBitmap b_charredFleshBitmap;
    private WTBitmap b_sparkBitmap;
    private WTBitmap b_alienMassDriverBitmap;
    private WTBitmap b_pulseBitmap;
    private WTBitmap b_alienPulseBitmap;
    private WTBitmap b_plasmoidBitmap;
    private WTBitmap b_beamlaserBitmap;
    private WTBitmap b_vulcanFlameBitmap;
    private WTBitmap b_lightningBitmap;
    WTBitmap b_flashBitmap;
    WTBitmap[] ba_Flares;
    WTBitmap[] ba_explosionBitmapArray;
    WTBitmap b_gravitonParticle;
    private WTBitmap b_phasefieldBitmap;
    private WTBitmap b_poisongasParticle;
    private WTBitmap b_nukeringBitmap;
    I_Weapon w_mine;
    private int numUltraWeaponsToPrecreate;
    ArrayList s_fx_Gravitons;
    private int numMissilesToPrecreate;
    ArrayList[] s_missilesStack;
    ArrayList s_debrisStack;
    fx_explosion explosion;
    public TFONT fntMedium;
    public TFONT fntSmall;
    public TFONT[] fntGreys;
    public TFONT[] fntBlues;
    private Hashtable shaders;
    private int i_shaders = 0;
    boolean initialized = false;
    private int iLoadingState = 0;
    private boolean bLoadingDone = false;
    private Hashtable actorsTable = new Hashtable(10, 0.5f);
    private ArrayList s_alienPulseLaserStack = new ArrayList();
    private ArrayList s_pulseLaserStack = new ArrayList();
    private ArrayList s_plasmoidStack = new ArrayList();
    private ArrayList s_alienMassDriverStack = new ArrayList();
    private ArrayList s_pLights = new ArrayList();
    private ArrayList s_hpBars = new ArrayList();
    private ArrayList s_shadows = new ArrayList();
    private ArrayList s_groups = new ArrayList();
    private ArrayList s_resources = new ArrayList(10);
    private ArrayList s_contrails = new ArrayList(5);
    ArrayList s_fx_Sparks = new ArrayList();

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/commonAssets$ActorList.class */
    private class ActorList {
        private WTActor theActor;
        private WTActor[] extras;
        private int iExtraIndex;
        private int iMaxExtras;
        private int iLC;
        private String sActorPath;
        private long lLastAccessed;
        public boolean current;
        final commonAssets this$0;

        public void clearList() {
            this.iLC = 0;
            while (this.iLC < this.iMaxExtras) {
                try {
                    if (this.extras[this.iLC] != null) {
                        this.extras[this.iLC].setUserData("");
                        statics.RemoveGroupFromWorld(this.extras[this.iLC]);
                        this.extras[this.iLC] = null;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                this.iLC++;
            }
            this.iExtraIndex = -1;
        }

        ActorList(commonAssets commonassets, String str) {
            this.this$0 = commonassets;
            commonassets.getClass();
            this.sActorPath = new String(str);
            this.iMaxExtras = 15;
            this.iExtraIndex = -1;
            this.extras = new WTActor[this.iMaxExtras];
            try {
                this.theActor = statics.parent.Wt.createActor(this.sActorPath, statics.READ_TYPE);
                this.theActor.setName(this.sActorPath);
            } catch (Exception e) {
                e.printStackTrace();
            }
            this.current = true;
            this.lLastAccessed = statics.currentTime;
        }

        ActorList(commonAssets commonassets, String str, WTActor wTActor) {
            this.this$0 = commonassets;
            commonassets.getClass();
            this.sActorPath = new String(str);
            this.iMaxExtras = 15;
            this.extras = new WTActor[this.iMaxExtras];
            if (wTActor != null) {
                this.extras[0] = wTActor;
                this.iExtraIndex = 0;
            }
            try {
                this.theActor = statics.parent.Wt.createActor(this.sActorPath, statics.READ_TYPE);
                this.theActor.setName(str);
            } catch (Exception e) {
                e.printStackTrace();
            }
            wTActor.setUserData("");
            this.current = true;
            this.lLastAccessed = statics.currentTime;
        }

        public String printStats() {
            return new StringBuffer().append(this.sActorPath).append(": ").append(this.iExtraIndex).toString();
        }

        public WTActor getActor() {
            this.lLastAccessed = statics.currentTime;
            this.current = true;
            if (this.iExtraIndex < 0) {
                WTActor wTActor = this.theActor;
                this.theActor = statics.parent.Wt.createActor(this.sActorPath, statics.READ_TYPE);
                this.theActor.setName(this.sActorPath);
                return wTActor;
            }
            WTActor wTActor2 = this.extras[this.iExtraIndex];
            WTActor[] wTActorArr = this.extras;
            int i = this.iExtraIndex;
            this.iExtraIndex = i - 1;
            wTActorArr[i] = null;
            return wTActor2;
        }

        public void putActor(WTActor wTActor) {
            if (wTActor != null && this.lLastAccessed - statics.currentTime <= 5000) {
                if (this.iExtraIndex + 1 >= this.iMaxExtras) {
                    this.iMaxExtras *= 2;
                    WTActor[] wTActorArr = new WTActor[this.iMaxExtras];
                    System.arraycopy(this.extras, 0, wTActorArr, 0, this.iExtraIndex + 1);
                    this.extras = wTActorArr;
                }
                WTActor[] wTActorArr2 = this.extras;
                int i = this.iExtraIndex + 1;
                this.iExtraIndex = i;
                wTActorArr2[i] = wTActor;
                wTActor.setUserData("");
            }
        }

        public void delete() {
            this.theActor.setUserData("");
            statics.RemoveGroupFromWorld(this.theActor);
            this.theActor = null;
            clearList();
            this.current = false;
        }
    }

    public boolean loadStuff() {
        if (this.bLoadingDone) {
            return this.bLoadingDone;
        }
        try {
            switch (this.iLoadingState) {
                case 0:
                    try {
                        this.m_debris1 = statics.parent.assets.getModel(statics.darkScript.getScriptSetting("/Debris/1/model"), "debris");
                        this.m_debris2 = statics.parent.assets.getModel(statics.darkScript.getScriptSetting("/Debris/2/model"), "debris");
                        this.m_debris3 = statics.parent.assets.getModel(statics.darkScript.getScriptSetting("/Debris/3/model"), "debris");
                        this.m_debris1.setTexture(statics.parent.assets.getBitmap(statics.darkScript.getScriptSetting("/Debris/1/texture")));
                        this.m_debris2.setTexture(statics.parent.assets.getBitmap(statics.darkScript.getScriptSetting("/Debris/2/texture")));
                        this.m_debris3.setTexture(statics.parent.assets.getBitmap(statics.darkScript.getScriptSetting("/Debris/3/texture")));
                        this.m_debris1.setAbsoluteScale(2.5f, 2.5f, 2.5f);
                        this.m_debris2.setAbsoluteScale(2.5f, 2.5f, 2.5f);
                        this.m_debris3.setAbsoluteScale(2.5f, 2.5f, 2.5f);
                        this.m_debris1.setScaleTare();
                        this.m_debris2.setScaleTare();
                        this.m_debris3.setScaleTare();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    break;
                case 1:
                    try {
                        this.b_sparkBitmap = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Effects/spark/texture"), statics.READ_TYPE);
                        this.b_sparkBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Effects/spark/alpha"), statics.READ_TYPE));
                        this.m_spark = statics.parent.assets.getModel(statics.darkScript.getScriptSetting("/Effects/spark/model"));
                        this.m_spark.setTexture(this.b_sparkBitmap);
                        this.m_spark.setAbsoluteScale(0.07f, 0.07f, 0.07f);
                        this.m_sparkFlare = statics.parent.Wt.createPlane(0.5f, 0.5f, false, 0.0f, 0.0f, 1);
                        this.m_sparkFlare.setName("spark flare model");
                        WTBitmap wTBitmapCreateBlankBitmap = statics.parent.Wt.createBlankBitmap(16, 16);
                        wTBitmapCreateBlankBitmap.setName("spark flare texture");
                        wTBitmapCreateBlankBitmap.setColor(200, 200, 100);
                        WTBitmap wTBitmapCreateBitmap = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Effects/spark/flareAlpha"), statics.READ_TYPE);
                        wTBitmapCreateBlankBitmap.setTextureOpacityMask(wTBitmapCreateBitmap);
                        this.m_sparkFlare.setTexture(wTBitmapCreateBlankBitmap);
                        this.m_sparkFlare.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                        this.m_TEMP = statics.parent.Wt.createPlane(1.0f, 1.0f, false, 0.0f, 0.0f, 1);
                        this.b_gravitonParticle = statics.parent.Wt.createBlankBitmap(16, 16);
                        this.b_gravitonParticle.setColor(10, 100, 255);
                        this.b_gravitonParticle.setTextureOpacityMask(wTBitmapCreateBitmap);
                        this.m_TEMP.setTexture(this.b_gravitonParticle);
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                    break;
                case 2:
                    try {
                        cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "209");
                        if (cdarkitemstats.b_valid) {
                            this.b_flashBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
                            this.b_flashBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
                        } else {
                            this.iLoadingState--;
                        }
                    } catch (Exception e3) {
                        e3.printStackTrace();
                    }
                    break;
                case 3:
                    try {
                        int scriptChildCount = statics.darkScript.getScriptChildCount("/Textures/Explosions");
                        this.ba_explosionBitmapArray = new WTBitmap[scriptChildCount];
                        for (int i = scriptChildCount - 1; i >= 0; i--) {
                            this.ba_explosionBitmapArray[i] = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting(new StringBuffer().append("/Textures/Explosions/").append(i).append("/image").toString()), statics.READ_TYPE);
                            this.ba_explosionBitmapArray[i].setTextureOpacityMask(statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting(new StringBuffer().append("/Textures/Explosions/").append(i).append("/alpha").toString()), statics.READ_TYPE));
                            this.m_TEMP.setTexture(this.ba_explosionBitmapArray[i]);
                        }
                    } catch (Exception e4) {
                        e4.printStackTrace();
                    }
                    break;
                case 4:
                    try {
                        this.ba_Flares = new WTBitmap[1];
                        for (int i2 = 1 - 1; i2 >= 0; i2--) {
                            this.ba_Flares[i2] = statics.parent.Wt.createBitmap("art/ships/engines/engineflare.wjp", statics.READ_TYPE);
                            this.ba_Flares[i2].setTextureOpacityMask(statics.parent.Wt.createBitmap("art/ships/engines/engineflare_alpha.wjp", statics.READ_TYPE));
                            this.m_TEMP.setTexture(this.ba_Flares[i2]);
                        }
                    } catch (Exception e5) {
                        e5.printStackTrace();
                    }
                    break;
                case 5:
                    try {
                        statics.parent.Ship = new player("SpaceJeff");
                    } catch (Exception e6) {
                        e6.printStackTrace();
                    }
                    break;
                case 6:
                    try {
                        if (statics.parent.Ship.a_thrustSound == null && statics.bSOUNDSUPPORT) {
                            statics.parent.Ship.a_thrustSound = statics.parent.Wt.createAudioClip(statics.darkScript.getScriptSetting("/Sounds/Player/engine"), statics.READ_TYPE);
                            statics.parent.Ship.a_thrustSound.setName("thrust sound");
                        }
                    } catch (Exception e7) {
                        e7.printStackTrace();
                    }
                    break;
                case 7:
                    int i3 = 1;
                    do {
                        try {
                            statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting(new StringBuffer().append("/Sounds/Player/shieldHit").append(i3).toString()));
                            i3++;
                        } catch (Exception e8) {
                            e8.printStackTrace();
                        }
                        break;
                    } while (i3 <= 2);
                    int i4 = 1;
                    do {
                        statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting(new StringBuffer().append("/Sounds/Player/hullHit").append(i4).toString()));
                        i4++;
                    } while (i4 <= 4);
                    statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting("/Sounds/Player/missileLock"));
                    statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting("/Sounds/Player/powerup"));
                    if (statics.parent.Ship.s_ammoWarning == null && statics.bSOUNDSUPPORT) {
                        statics.parent.Ship.s_ammoWarning = statics.darkScript.getScriptSetting("/Sounds/Player/ammoWarning");
                        statics.parent.sounds.loadSound(statics.parent.Ship.s_ammoWarning);
                    }
                    break;
                case 8:
                    try {
                        this.b_shadowBitmap = statics.parent.Wt.createBlankBitmap(128, 128);
                        this.b_shadowBitmap.setName("b_shadowBitmap");
                        this.b_shadowBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap("art/effects/shadow_alpha.wjp", statics.READ_TYPE));
                    } catch (Exception e9) {
                        e9.printStackTrace();
                    }
                    break;
                default:
                    this.bLoadingDone = true;
                    break;
            }
        } catch (Exception e10) {
            e10.printStackTrace();
        }
        this.iLoadingState++;
        return this.bLoadingDone;
    }

    public WTBitmap getb_lightningBitmap() {
        if (this.b_lightningBitmap != null) {
            return this.b_lightningBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "108");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_lightningBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_lightningBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            return this.b_lightningBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public void flagActorListsNonCurrent() {
        Enumeration enumerationElements = this.actorsTable.elements();
        while (enumerationElements.hasMoreElements()) {
            ((ActorList) enumerationElements.nextElement()).current = false;
        }
    }

    public boolean fontsLoaded() {
        try {
            if (this.fntGreys[0].isLoaded() && this.fntGreys[1].isLoaded() && this.fntBlues[0].isLoaded() && this.fntBlues[1].isLoaded() && this.fntSmall.isLoaded()) {
                return this.fntMedium.isLoaded();
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void clearActorLists() {
        Enumeration enumerationElements = this.actorsTable.elements();
        while (enumerationElements.hasMoreElements()) {
            ((ActorList) enumerationElements.nextElement()).clearList();
        }
    }

    public fx_pointLight getPLight() {
        return this.s_pLights.isEmpty() ? new fx_pointLight(this.s_pLights) : (fx_pointLight) this.s_pLights.pop();
    }

    public void deleteActorLists() {
        Enumeration enumerationElements = this.actorsTable.elements();
        while (enumerationElements.hasMoreElements()) {
            ((ActorList) enumerationElements.nextElement()).delete();
        }
        this.actorsTable.clear();
    }

    public WTBitmap getb_alienMassDriverBitmap() {
        if (this.b_alienMassDriverBitmap != null) {
            return this.b_alienMassDriverBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "705");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_alienMassDriverBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_alienMassDriverBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            return this.b_alienMassDriverBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_beamlaserBitmap() {
        if (this.b_beamlaserBitmap != null) {
            return this.b_beamlaserBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "102");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_beamlaserBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_beamlaserBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            return this.b_beamlaserBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_contrailBitmap() {
        if (this.b_contrailBitmap != null) {
            return this.b_contrailBitmap;
        }
        try {
            this.b_contrailBitmap = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Effects/contrail/alpha"), statics.READ_TYPE);
            this.b_contrailBitmap.setTextureOpacityMask(this.b_contrailBitmap);
            return this.b_contrailBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTActor getActor(String str) {
        if (str == null) {
            return null;
        }
        ActorList actorList = (ActorList) this.actorsTable.get(str);
        if (actorList == null) {
            Hashtable hashtable = this.actorsTable;
            ActorList actorList2 = new ActorList(this, str);
            actorList = actorList2;
            hashtable.put(str, actorList2);
        }
        return actorList.getActor();
    }

    public void putActor(String str, WTActor wTActor) {
        if (str == null || wTActor == null) {
            return;
        }
        ActorList actorList = (ActorList) this.actorsTable.get(str);
        if (actorList == null) {
            this.actorsTable.put(str, new ActorList(this, str, wTActor));
        } else {
            actorList.putActor(wTActor);
        }
    }

    public void trimActorLists() {
        Enumeration enumerationElements = this.actorsTable.elements();
        Enumeration enumerationKeys = this.actorsTable.keys();
        while (enumerationElements.hasMoreElements()) {
            String str = (String) enumerationKeys.nextElement();
            ActorList actorList = (ActorList) enumerationElements.nextElement();
            if (!actorList.current) {
                actorList.delete();
                this.actorsTable.remove(str);
            }
        }
    }

    public fx_hpBar getHpBar() {
        return this.s_hpBars.isEmpty() ? new fx_hpBar(this.s_hpBars) : (fx_hpBar) this.s_hpBars.pop();
    }

    public WTGroup getGroup() {
        if (!this.s_groups.isEmpty()) {
            return (WTGroup) this.s_groups.pop();
        }
        WTGroup wTGroupCreateGroup = statics.parent.Wt.createGroup();
        wTGroupCreateGroup.setName("groupstack group");
        return wTGroupCreateGroup;
    }

    public void putGroup(WTGroup wTGroup) {
        this.s_groups.push(wTGroup);
    }

    public fx_Contrail getContrail() {
        return this.s_contrails.isEmpty() ? new fx_Contrail(this.s_contrails, statics.parent.Wt) : (fx_Contrail) this.s_contrails.pop();
    }

    public WTBitmap getb_poisongasParticle() {
        if (this.b_poisongasParticle != null) {
            return this.b_poisongasParticle;
        }
        try {
            this.b_poisongasParticle = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Effects/gas/alpha"), statics.READ_TYPE);
            this.b_poisongasParticle.setTextureOpacityMask(this.b_poisongasParticle);
            return this.b_poisongasParticle;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public groundResource getGRes(XYZ_Vector xYZ_Vector, XYZ_Vector xYZ_Vector2) {
        if (this.s_resources.isEmpty()) {
            return new groundResource(this.s_resources, xYZ_Vector, xYZ_Vector2);
        }
        groundResource groundresource = (groundResource) this.s_resources.pop();
        groundresource.reinit(xYZ_Vector, xYZ_Vector2);
        return groundresource;
    }

    public void putGRes(groundResource groundresource) {
        this.s_resources.push(groundresource);
    }

    public Object getItem(int i) {
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader2;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader3;
        WTSurfaceShader wTSurfaceShaderCreateSurfaceShader4;
        if (this.i_shaders == 0) {
            this.shaders = new Hashtable();
            this.i_shaders = statics.parent.Wt.checkVersion("2.1") >= 0 ? 1 : 2;
            if (this.i_shaders == 1) {
                statics.parent.Wt.designedForVersion("2.1");
            }
        }
        switch (i) {
            case 101:
                if (!this.s_pulseLaserStack.isEmpty()) {
                    return this.s_pulseLaserStack.pop();
                }
                WTModel wTModelCreatePlane = statics.parent.Wt.createPlane(1.5f, 1.5f, false, 0.0f, 0.0f, 1);
                WTBitmap wTBitmap = getb_pulseBitmap();
                if (this.i_shaders == 1) {
                    Object obj = this.shaders.get(wTBitmap);
                    if (obj == null) {
                        wTSurfaceShaderCreateSurfaceShader3 = statics.parent.Wt.createSurfaceShader();
                        wTSurfaceShaderCreateSurfaceShader3.setNumLayers(1);
                        wTSurfaceShaderCreateSurfaceShader3.setFrameBufferOperation(5);
                        wTSurfaceShaderCreateSurfaceShader3.setLayerSource(0, 2);
                        wTSurfaceShaderCreateSurfaceShader3.setLayerType(0, 3);
                        wTSurfaceShaderCreateSurfaceShader3.setTexture(0, wTBitmap);
                        this.shaders.put(wTBitmap, wTSurfaceShaderCreateSurfaceShader3);
                    } else {
                        wTSurfaceShaderCreateSurfaceShader3 = (WTSurfaceShader) obj;
                    }
                    wTModelCreatePlane.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader3);
                } else {
                    wTModelCreatePlane.setTexture(wTBitmap);
                }
                wTModelCreatePlane.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                return new WP_Projectile(wTModelCreatePlane, this.s_pulseLaserStack);
            case 106:
                if (!this.s_plasmoidStack.isEmpty()) {
                    return this.s_plasmoidStack.pop();
                }
                WTModel wTModelCreatePlane2 = statics.parent.Wt.createPlane(1.5f, 1.5f, false, 0.0f, 0.0f, 1);
                WTBitmap wTBitmap2 = getb_plasmoidBitmap();
                if (this.i_shaders == 1) {
                    Object obj2 = this.shaders.get(wTBitmap2);
                    if (obj2 == null) {
                        wTSurfaceShaderCreateSurfaceShader = statics.parent.Wt.createSurfaceShader();
                        wTSurfaceShaderCreateSurfaceShader.setNumLayers(1);
                        wTSurfaceShaderCreateSurfaceShader.setFrameBufferOperation(5);
                        wTSurfaceShaderCreateSurfaceShader.setLayerSource(0, 2);
                        wTSurfaceShaderCreateSurfaceShader.setLayerType(0, 3);
                        wTSurfaceShaderCreateSurfaceShader.setTexture(0, wTBitmap2);
                        this.shaders.put(wTBitmap2, wTSurfaceShaderCreateSurfaceShader);
                    } else {
                        wTSurfaceShaderCreateSurfaceShader = (WTSurfaceShader) obj2;
                    }
                    wTModelCreatePlane2.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader);
                } else {
                    wTModelCreatePlane2.setTexture(wTBitmap2);
                }
                wTModelCreatePlane2.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                return new WP_Projectile(wTModelCreatePlane2, this.s_plasmoidStack);
            case 109:
            default:
                if (i / 100 != 2 || i - 201 >= this.s_missilesStack.length) {
                    return null;
                }
                int i2 = i - 201;
                if (!this.s_missilesStack[i2].isEmpty()) {
                    return this.s_missilesStack[i2].pop();
                }
                cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(i).toString());
                if (!cdarkitemstats.b_valid) {
                    return null;
                }
                float f = cdarkitemstats.f_flareoffset;
                switch (i2) {
                    case 0:
                    case 1:
                    case 2:
                    case 7:
                        WTModel model = statics.parent.assets.getModel(cdarkitemstats.s_model);
                        model.setTexture(statics.parent.assets.getBitmap(cdarkitemstats.s_texture));
                        return new WSP_Missile(model, this.s_missilesStack[i2], f);
                    case 3:
                    case 4:
                    case 8:
                    default:
                        return null;
                    case 5:
                        WTModel model2 = statics.parent.assets.getModel(cdarkitemstats.s_model);
                        model2.setTexture(statics.parent.assets.getBitmap(cdarkitemstats.s_texture));
                        return new WSP_Mortar(model2, this.s_missilesStack[i2]);
                    case 6:
                        WTModel model3 = statics.parent.assets.getModel(cdarkitemstats.s_model);
                        model3.setTexture(statics.parent.assets.getBitmap(cdarkitemstats.s_texture));
                        return new WSP_Mine(model3, this.s_missilesStack[i2]);
                }
            case 701:
            case 711:
            case 721:
            case 731:
            case 741:
            case 751:
                if (!this.s_alienPulseLaserStack.isEmpty()) {
                    return this.s_alienPulseLaserStack.pop();
                }
                WTModel wTModelCreatePlane3 = statics.parent.Wt.createPlane(1.5f, 1.5f, false, 0.0f, 0.0f, 1);
                WTBitmap wTBitmap3 = getb_alienPulseBitmap();
                if (this.i_shaders == 1) {
                    Object obj3 = this.shaders.get(wTBitmap3);
                    if (obj3 == null) {
                        wTSurfaceShaderCreateSurfaceShader4 = statics.parent.Wt.createSurfaceShader();
                        wTSurfaceShaderCreateSurfaceShader4.setNumLayers(1);
                        wTSurfaceShaderCreateSurfaceShader4.setFrameBufferOperation(5);
                        wTSurfaceShaderCreateSurfaceShader4.setLayerSource(0, 2);
                        wTSurfaceShaderCreateSurfaceShader4.setLayerType(0, 3);
                        wTSurfaceShaderCreateSurfaceShader4.setTexture(0, wTBitmap3);
                        this.shaders.put(wTBitmap3, wTSurfaceShaderCreateSurfaceShader4);
                    } else {
                        wTSurfaceShaderCreateSurfaceShader4 = (WTSurfaceShader) obj3;
                    }
                    wTModelCreatePlane3.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader4);
                } else {
                    wTModelCreatePlane3.setTexture(wTBitmap3);
                }
                wTModelCreatePlane3.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                return new WP_Projectile(wTModelCreatePlane3, this.s_alienPulseLaserStack);
            case 705:
            case 715:
            case 725:
            case 735:
            case 745:
            case 755:
                if (!this.s_alienMassDriverStack.isEmpty()) {
                    return this.s_alienMassDriverStack.pop();
                }
                WTModel wTModelCreatePlane4 = statics.parent.Wt.createPlane(3.5f, 3.5f, false, 0.0f, 0.0f, 1);
                WTBitmap wTBitmap4 = getb_alienMassDriverBitmap();
                if (this.i_shaders == 1) {
                    Object obj4 = this.shaders.get(wTBitmap4);
                    if (obj4 == null) {
                        wTSurfaceShaderCreateSurfaceShader2 = statics.parent.Wt.createSurfaceShader();
                        wTSurfaceShaderCreateSurfaceShader2.setNumLayers(1);
                        wTSurfaceShaderCreateSurfaceShader2.setFrameBufferOperation(5);
                        wTSurfaceShaderCreateSurfaceShader2.setLayerSource(0, 2);
                        wTSurfaceShaderCreateSurfaceShader2.setLayerType(0, 3);
                        wTSurfaceShaderCreateSurfaceShader2.setTexture(0, wTBitmap4);
                        this.shaders.put(wTBitmap4, wTSurfaceShaderCreateSurfaceShader2);
                    } else {
                        wTSurfaceShaderCreateSurfaceShader2 = (WTSurfaceShader) obj4;
                    }
                    wTModelCreatePlane4.setSurfaceShader(wTSurfaceShaderCreateSurfaceShader2);
                } else {
                    wTModelCreatePlane4.setTexture(wTBitmap4);
                }
                wTModelCreatePlane4.setMaterial(255, 255, 255, 0.0f, 0, 0, 0);
                return new WP_Projectile(wTModelCreatePlane4, this.s_alienMassDriverStack);
        }
    }

    public commonAssets() {
        this.s_fx_Sparks.ensureCapacity(50);
        this.s_fx_Gravitons = new ArrayList();
        this.s_fx_Gravitons.ensureCapacity(30);
        this.s_debrisStack = new ArrayList();
        this.s_debrisStack.ensureCapacity(15);
        this.s_missilesStack = new ArrayList[9];
        int i = 0;
        do {
            this.s_missilesStack[i] = new ArrayList();
            this.s_missilesStack[i].ensureCapacity(5);
            i++;
        } while (i < 9);
    }

    public void LoadFonts() {
        if (this.fntGreys != null) {
            return;
        }
        try {
            this.fntGreys = new TFONT[2];
            this.fntBlues = new TFONT[2];
            this.fntGreys[0] = new TFONT(statics.parent.Wt, "art/fonts/12ptgrey.wcfg");
            this.fntGreys[1] = new TFONT(statics.parent.Wt, "art/fonts/18ptgrey.wcfg");
            this.fntBlues[0] = new TFONT(statics.parent.Wt, "art/fonts/12ptblue.wcfg");
            this.fntBlues[1] = new TFONT(statics.parent.Wt, "art/fonts/18ptblue.wcfg");
            this.fntMedium = new TFONT(statics.parent.Wt, "medium");
            this.fntSmall = new TFONT(statics.parent.Wt, "art/fonts/10pt.wcfg");
            this.fntGreys[0].isLoaded();
            this.fntGreys[1].isLoaded();
            this.fntBlues[0].isLoaded();
            this.fntBlues[1].isLoaded();
            this.fntSmall.isLoaded();
            this.fntMedium.isLoaded();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public WTBitmap getb_charredFleshBitmap() {
        if (this.b_charredFleshBitmap != null) {
            return this.b_charredFleshBitmap;
        }
        try {
            this.b_charredFleshBitmap = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Textures/Misc/charredmeat"), statics.READ_TYPE);
            return this.b_charredFleshBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_alienPulseBitmap() {
        if (this.b_alienPulseBitmap != null) {
            return this.b_alienPulseBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "701");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            statics.parent.Wt.outDebugString(new StringBuffer().append("loading image: ").append(cdarkitemstats.s_shotTexture).toString());
            this.b_alienPulseBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            statics.parent.Wt.outDebugString(new StringBuffer().append("loading alpha: ").append(cdarkitemstats.s_shotAlpha).toString());
            this.b_alienPulseBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            this.m_TEMP.setTexture(this.b_alienPulseBitmap);
            return this.b_alienPulseBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_plasmoidBitmap() {
        if (this.b_plasmoidBitmap != null) {
            return this.b_plasmoidBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "106");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_plasmoidBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_plasmoidBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            this.m_TEMP.setTexture(this.b_plasmoidBitmap);
            return this.b_plasmoidBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_vulcanFlameBitmap() {
        if (this.b_vulcanFlameBitmap != null) {
            return this.b_vulcanFlameBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "103");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_vulcanFlameBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_vulcanFlameBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            return this.b_vulcanFlameBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_nukeringBitmap() {
        if (this.b_nukeringBitmap != null) {
            return this.b_nukeringBitmap;
        }
        try {
            this.b_nukeringBitmap = statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Textures/Misc/nukering"), statics.READ_TYPE);
            this.b_nukeringBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(statics.darkScript.getScriptSetting("/Textures/Misc/nukeringAlpha"), statics.READ_TYPE));
            return this.b_nukeringBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public void loadActor(String str) {
        if (str == null) {
            return;
        }
        ActorList actorList = (ActorList) this.actorsTable.get(str);
        if (actorList == null) {
            this.actorsTable.put(str, new ActorList(this, str));
        } else {
            actorList.current = true;
        }
    }

    public void initNews() {
        if (this.initialized) {
            return;
        }
        this.initialized = true;
        if (this.explosion == null) {
            this.explosion = new fx_explosion();
        }
        if (this.w_mine == null) {
            this.w_mine = (I_Weapon) statics.newItem(301);
        }
        if (this.s_groups.isEmpty()) {
        }
    }

    public void killEmAll() {
        try {
            statics.parent.sounds.delete();
            int i = 0;
            while (true) {
                if (this.s_missilesStack[i] != null && !this.s_missilesStack[i].isEmpty()) {
                    switch (i) {
                        case 5:
                            ((WSP_Mortar) this.s_missilesStack[i].pop()).delete();
                            break;
                        case 6:
                            ((WSP_Mine) this.s_missilesStack[i].pop()).delete();
                            break;
                        default:
                            ((WSP_Missile) this.s_missilesStack[i].pop()).delete();
                            break;
                    }
                } else {
                    i++;
                    if (i >= 9) {
                        while (!this.s_plasmoidStack.isEmpty()) {
                            ((WP_Projectile) this.s_plasmoidStack.pop()).delete();
                        }
                        while (!this.s_debrisStack.isEmpty()) {
                            ((debris) this.s_debrisStack.pop()).delete();
                        }
                        while (!this.s_pulseLaserStack.isEmpty()) {
                            ((WP_Projectile) this.s_pulseLaserStack.pop()).delete();
                        }
                        if (this.w_mine != null) {
                            this.w_mine.delete();
                        }
                        if (this.explosion != null) {
                            this.explosion.delete();
                        }
                        this.explosion = null;
                        this.initialized = false;
                        this.b_sparkBitmap = null;
                        this.b_vulcanFlameBitmap = null;
                        this.b_alienMassDriverBitmap = null;
                        this.b_lightningBitmap = null;
                        this.b_pulseBitmap = null;
                        this.b_alienPulseBitmap = null;
                        this.b_plasmoidBitmap = null;
                        this.b_phasefieldBitmap = null;
                        this.b_beamlaserBitmap = null;
                        this.b_nukeringBitmap = null;
                        return;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void purgeStacks() {
        try {
            clearActorLists();
            int i = 0;
            while (true) {
                if (this.s_missilesStack[i] != null && !this.s_missilesStack[i].isEmpty()) {
                    switch (i) {
                        case 5:
                            ((WSP_Mortar) this.s_missilesStack[i].pop()).delete();
                            break;
                        case 6:
                            ((WSP_Mine) this.s_missilesStack[i].pop()).delete();
                            break;
                        default:
                            ((WSP_Missile) this.s_missilesStack[i].pop()).delete();
                            break;
                    }
                } else {
                    i++;
                    if (i >= 9) {
                        while (!this.s_plasmoidStack.isEmpty()) {
                            ((WP_Projectile) this.s_plasmoidStack.pop()).delete();
                        }
                        while (!this.s_debrisStack.isEmpty()) {
                            ((debris) this.s_debrisStack.pop()).delete();
                        }
                        while (!this.s_pulseLaserStack.isEmpty()) {
                            ((WP_Projectile) this.s_pulseLaserStack.pop()).delete();
                        }
                        while (!this.s_alienMassDriverStack.isEmpty()) {
                            ((WP_Projectile) this.s_alienMassDriverStack.pop()).delete();
                        }
                        while (!this.s_alienPulseLaserStack.isEmpty()) {
                            ((WP_Projectile) this.s_alienPulseLaserStack.pop()).delete();
                        }
                        while (!this.s_hpBars.isEmpty()) {
                            ((fx_hpBar) this.s_hpBars.pop()).deleteFromGameCam();
                        }
                        while (!this.s_shadows.isEmpty()) {
                            ((fx_shadow) this.s_shadows.pop()).delete();
                        }
                        while (!this.s_fx_Sparks.isEmpty()) {
                            ((fx_Spark) this.s_fx_Sparks.pop()).delete();
                        }
                        while (!this.s_fx_Gravitons.isEmpty()) {
                            ((fx_GravitonParticle) this.s_fx_Gravitons.pop()).delete();
                        }
                        while (!this.s_resources.isEmpty()) {
                            ((groundResource) this.s_resources.pop()).nullify();
                        }
                        while (!this.s_contrails.isEmpty()) {
                            ((fx_Contrail) this.s_contrails.pop()).delete();
                        }
                        this.s_groups.removeAllElements();
                        return;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public fx_shadow getShadow() {
        return this.s_shadows.isEmpty() ? new fx_shadow(this.s_shadows) : (fx_shadow) this.s_shadows.pop();
    }

    public WTBitmap getb_pulseBitmap() {
        if (this.b_pulseBitmap != null) {
            return this.b_pulseBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "101");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_pulseBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_pulseBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            this.m_TEMP.setTexture(this.b_pulseBitmap);
            return this.b_pulseBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public WTBitmap getb_phasefieldBitmap() {
        if (this.b_phasefieldBitmap != null) {
            return this.b_phasefieldBitmap;
        }
        try {
            cDarkItemStats cdarkitemstats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, "107");
            if (!cdarkitemstats.b_valid) {
                return null;
            }
            this.b_phasefieldBitmap = statics.parent.Wt.createBitmap(cdarkitemstats.s_shotTexture, statics.READ_TYPE);
            this.b_phasefieldBitmap.setTextureOpacityMask(statics.parent.Wt.createBitmap(cdarkitemstats.s_shotAlpha, statics.READ_TYPE));
            return this.b_phasefieldBitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
