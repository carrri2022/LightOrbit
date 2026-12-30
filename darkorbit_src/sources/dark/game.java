package dark;

import com.ms.wfc.util.Debug;
import java.lang.reflect.Method;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Stack;
import java.util.StringTokenizer;
import java.util.Vector;
import pStats.cEquipPlacementStats;
import pStats.cStatsManager;
import terrain.TMAPDEF;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import terrain.scape;
import util.DataStorage;
import util.XYZ_Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTActor;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTCamera;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTContainer;
import wildtangent.webdriver.WTDrop;
import wildtangent.webdriver.WTGroup;
import wildtangent.webdriver.WTLight;
import wildtangent.webdriver.WTStage;
import wtgutils.com.gameutils;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/game.class */
public class game implements WTConstants {
    private int i_GameVersion;
    public static final int IGV_DEMO = 0;
    public static final int IGV_FULL = 1;
    public static final int IGV_FULLONLINE = 2;
    public static final int IGV_DEMOONLINE = 3;
    public WT Wt;
    public WTStage Stage;
    public WTGroup gGlobalNonColl;
    public player Ship;
    public scape Ground;
    public camControl Camera;
    public assetManager assets;
    public commonAssets common;
    public cSoundManager sounds;
    Trigger trgTownPortal;
    fx_GravitonParticle prtTownPortal;
    fx_GravitonParticle prtTownPortalEnd;
    Object cdf_DarkFile;
    public int St_BonkerKills;
    public int St_HiderKills;
    public int St_FighterKills;
    public int St_TurretKills;
    public int St_Deaths;
    public float St_Cash;
    public long St_Time;
    public static final int ST_GAMES_STARTED = 0;
    public static final int ST_GAMES_FINISHED = 1;
    public static final int ST_DMG_TAKEN = 2;
    public static final int ST_DEATHS = 3;
    public static final int ST_MAX_RES_COLL = 4;
    public static final int ST_MIN_RES_COLL = 5;
    public static final int ST_BAY_VISITS = 6;
    public static final int ST_MIN_KILLS_FINISH = 7;
    public static final int ST_SECS_FIRED = 8;
    public static final int ST_NUMSTATS = 9;
    private int[] GAMESTATS;
    public cStatsManager statistics;
    DataStorage dsGameData;
    private byte[] bt_objectstatus;
    private int i_objstatForLevel;
    private byte[] bt_map;
    private int i_mapForLevel;
    public WTLight ltGamma;
    public int iGammaLevel;
    public int iMaxGammaLevel;
    public int iDifficulty;
    public int iDetailLevel;
    public int iMinDetailLevel;
    public int iMaxDetailLevel;
    public float fNMEHitpointMultiplier;
    public float fNMEDamageMultiplier;
    public float fResourceMultiplier;
    private Stack sTriggersList;
    public linkList gameEffectsList;
    public linkList gameWeaponsList;
    private TMAPDEF CurrentMap;
    private int i;
    private int j;
    private int k;
    private int l;
    private object tObj;
    private TMAPPATCH tPatch;
    private TMAPPATCH tPatch2;
    private int loopCount;
    public int currentLevel;
    public int prevLevel;
    float fRespawnTimer;
    boolean paused;
    public boolean upgrading;
    private boolean setOffset;
    boolean playerControl;
    boolean levelAdvancing;
    public boolean bShowBayTips;
    public repairBay currentBay;
    XYZ_Vector scapePos;
    XYZ_Vector scapeOffset;
    TMAPDEF loadingMap;
    int transitionAnimation;
    public TSCRIPTEDSEQUENCE scriptedAnim;
    XYZ_Vector miscVec;
    XYZ_Vector animPos;
    public XYZ_Vector telePos;
    fx_TSCREENFADE screenFader;
    public Vector BSPList;
    Vector BSPListOLD;
    Vector vSolidCheckList;
    Vector objectsWithTrigLinks;
    private String sDeactivatedTriggersList;
    String sTriggerReLinks;
    int iLoadingState;
    private float fPercentLoaded;
    private int iNumObjectsThatWillBeCreated;
    public static final boolean memTest = false;
    private Method mthd_sd;
    private Method mthd_gd;
    private Method mthd_dd;
    private char[] table;
    private int cursorWidth2;
    private int cursorHeight2;
    private WTDrop cursorDrop;
    private WTBitmap cursorBitmap;
    private int iProgressBarNum;
    private float fBSPLightingAllowance = 5.0f;
    private int curDelPatch = 0;
    private int curDelObj = 0;
    private final int o_playerStartPoint = 0;
    private final int o_decoration = 1;
    private final int o_turret = 2;
    private final int o_collectible = 3;
    private final int o_repairBay = 6;
    private final int o_nmeFighter = 8;
    private final int o_nmeBoss = 11;
    private final int o_groundResource = 12;
    private final int o_nmeHider = 13;
    private final int o_nmeBonker = 14;
    private final int o_collisionObject = 996;
    private final int o_switch = 997;
    private final int o_slidingDoor = 998;
    private final int o_trigger = 999;
    private final int o_pointLight = 1000;
    private final int o_directionalLight = 1001;
    private int curGlobObj = 0;
    private int curPatch = 0;
    private int curPatchObj = 0;
    private Hashtable objCounterTable;

    private void writeStats() {
        String string = "";
        int i = 0;
        int i2 = 0;
        do {
            switch (i2) {
                case 0:
                    i = 1;
                    break;
                case 1:
                    i = 1;
                    break;
                case 2:
                    i = 4;
                    break;
                case 3:
                    i = 2;
                    break;
                case 4:
                    i = 4;
                    break;
                case 5:
                    i = 4;
                    break;
                case 6:
                    i = 3;
                    break;
                case 7:
                    i = 3;
                    break;
                case 8:
                    i = 3;
                    break;
            }
            int i3 = 0;
            do {
                string = new StringBuffer().append(string).append(encode(this.GAMESTATS[(i3 * 9) + i2], i)).toString();
                i3++;
            } while (i3 < 4);
            i2++;
        } while (i2 < 9);
        statics.setCookie("darkstats", string);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    private String readStats() {
        int i;
        String cookie = statics.getCookie("darkstats");
        if (cookie == null || cookie.length() < 1) {
            return "";
        }
        int i2 = 0;
        int i3 = 0;
        int i4 = 0;
        do {
            switch (i4) {
                case 0:
                    i3 = 1;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 1:
                    i3 = 1;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 2:
                    i3 = 4;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 3:
                    i3 = 2;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 4:
                    i3 = 4;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 5:
                    i3 = 4;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 6:
                    i3 = 3;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 7:
                    i3 = 3;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                case 8:
                    i3 = 3;
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
                default:
                    i = 0;
                    do {
                        this.GAMESTATS[(i * 9) + i4] = decode(cookie, i2, i2 + i3);
                        i2 += i3;
                        i++;
                    } while (i < 4);
                    i4++;
                    break;
            }
        } while (i4 < 9);
        return cookie;
    }

    public boolean getTriggerGroupStatus(String str) {
        return this.sDeactivatedTriggersList.indexOf(str) < 0;
    }

    public void end() {
        try {
            AutoSave();
            if (this.scriptedAnim != null) {
                this.scriptedAnim.delete();
            }
            this.scriptedAnim = null;
            if (this.cursorDrop != null) {
                this.cursorDrop.detach();
                this.Camera.cam.removeDrop(this.cursorDrop);
            }
            this.cursorDrop = null;
            if (this.cursorBitmap != null) {
                this.cursorBitmap.destroy();
            }
            this.cursorBitmap = null;
            this.CurrentMap = this.Ground.GetActiveMap();
            if (this.CurrentMap != null) {
                DeleteAllDarkObjectsFromMap(this.CurrentMap);
            }
            if (this.Camera != null) {
                this.Camera.delete();
            }
            if (this.Ship != null) {
                this.Ship.delete();
            }
            if (this.trgTownPortal != null) {
                this.trgTownPortal.delete();
            }
            if (this.prtTownPortal != null) {
                this.prtTownPortal.delete();
            }
            if (this.prtTownPortalEnd != null) {
                this.prtTownPortalEnd.delete();
            }
            if (this.gameEffectsList != null) {
                this.gameEffectsList.delete();
            }
            if (this.gameWeaponsList != null) {
                this.gameWeaponsList.delete();
            }
            if (this.common != null) {
                this.common.purgeStacks();
            }
            if (this.common != null) {
                this.common.killEmAll();
            }
            if (this.assets != null) {
                this.assets.shutdown();
            }
            if (this.Ground != null) {
                this.Ground.Destroy();
            }
            if (this.sounds != null) {
                this.sounds.delete();
            }
            if (this.statistics != null) {
                this.statistics.delete();
            }
            if (this.objectsWithTrigLinks != null) {
                this.objectsWithTrigLinks.removeAllElements();
            }
            if (this.BSPList != null) {
                int size = this.BSPList.size();
                for (int i = 0; i < size; i++) {
                    try {
                        decoration decorationVar = (decoration) this.BSPList.elementAt(i);
                        decorationVar.delete();
                        statics.CleanGroup(decorationVar.container);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                this.BSPList.removeAllElements();
            }
            int i2 = 0;
            while (this.Stage.getChildCount() > i2) {
                WTGroup childByIndex = this.Stage.getChildByIndex(0);
                System.out.println(new StringBuffer().append("Stage count:  ").append(this.Stage.getChildCount()).append("  - ").append(childByIndex.getName()).toString());
                childByIndex.setUserData("");
                switch (childByIndex.getObjectType()) {
                    case 54:
                        System.out.println(childByIndex.getName());
                        statics.CleanGroup(childByIndex);
                        this.Stage.removeObject(childByIndex);
                        break;
                    case 86:
                        i2++;
                        System.out.println(new StringBuffer().append("CAMERA:  ").append(i2).toString());
                        break;
                    case 150:
                        this.Stage.removeObject((WTLight) childByIndex);
                        break;
                    case 262198:
                        this.Stage.removeObject((WTActor) childByIndex);
                        break;
                    default:
                        this.Stage.removeObject((WTContainer) childByIndex);
                        break;
                }
            }
            this.Stage.setUserData("");
        } catch (Exception e2) {
            e2.printStackTrace();
        }
        this.gameEffectsList = null;
        this.gameWeaponsList = null;
        this.common = null;
        this.assets = null;
        this.Ground = null;
        this.Wt = null;
        this.Stage = null;
        this.gGlobalNonColl = null;
        this.Ship = null;
        this.Camera = null;
        this.sounds = null;
        this.prtTownPortal = null;
        this.prtTownPortalEnd = null;
        this.trgTownPortal = null;
        this.cdf_DarkFile = null;
        this.GAMESTATS = null;
        this.statistics = null;
        this.tPatch = null;
        this.tPatch2 = null;
        this.tObj = null;
        this.scriptedAnim = null;
        this.objectsWithTrigLinks = null;
        this.mthd_dd = null;
        this.mthd_gd = null;
        this.mthd_sd = null;
    }

    public void LoadLevel(int i) {
        try {
            if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i).toString()) == null) {
                return;
            }
            if (this.currentLevel < 0) {
                loadGame(12, i);
                return;
            }
            this.currentLevel = i;
            this.levelAdvancing = true;
            this.transitionAnimation = 0;
            this.animPos = new XYZ_Vector();
            this.loadingMap = this.Ground.GetMap(LoadMap(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).toString()), 10));
            this.miscVec.Reset();
            this.iLoadingState = 0;
            this.playerControl = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setMultipliers() {
        setMultipliers(-1);
    }

    void setStat(int i, int i2) {
        if (i < 0 || i >= 9) {
            return;
        }
        this.GAMESTATS[(this.iDifficulty * 9) + i] = i2;
    }

    int getStat(int i) {
        if (i < 0 || i >= 9) {
            return -1;
        }
        return this.GAMESTATS[(this.iDifficulty * 9) + i];
    }

    public void setMultipliers(int i) {
        if (i >= 0) {
            this.iDifficulty = i;
        }
        if (this.iDifficulty >= 0) {
            try {
                this.fNMEDamageMultiplier = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(this.iDifficulty).append("/enemydmgscaler").toString())).floatValue();
            } catch (Exception e) {
                e.printStackTrace();
                this.fNMEDamageMultiplier = 1.0f;
            }
            try {
                this.fNMEHitpointMultiplier = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(this.iDifficulty).append("/enemyhpscaler").toString())).floatValue();
            } catch (Exception e2) {
                e2.printStackTrace();
                this.fNMEHitpointMultiplier = 1.0f;
            }
            try {
                this.fResourceMultiplier = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/difficulty/").append(this.iDifficulty).append("/resscaler").toString())).floatValue();
            } catch (Exception e3) {
                e3.printStackTrace();
                this.fResourceMultiplier = 1.0f;
            }
        } else {
            this.fResourceMultiplier = 1.0f;
            this.fNMEHitpointMultiplier = 1.0f;
            this.fNMEDamageMultiplier = 1.0f;
        }
        if (this.currentLevel >= 0) {
            try {
                this.fNMEDamageMultiplier *= Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("d").toString())).floatValue();
            } catch (Exception e4) {
                e4.printStackTrace();
            }
            try {
                this.fNMEHitpointMultiplier *= Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("h").toString())).floatValue();
            } catch (Exception e5) {
                e5.printStackTrace();
            }
            try {
                this.fResourceMultiplier *= Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("r").toString())).floatValue();
            } catch (Exception e6) {
                e6.printStackTrace();
            }
        }
    }

    private void advanceLevels() {
        switch (this.iLoadingState) {
            case 0:
                System.gc();
                if (this.scriptedAnim != null && this.scriptedAnim.isReady) {
                    this.scriptedAnim.delete();
                    this.scriptedAnim = null;
                }
                if (this.scriptedAnim == null) {
                    this.scriptedAnim = new TSCRIPTEDSEQUENCE(this.transitionAnimation, this.animPos, this.prevLevel, this.currentLevel);
                }
                if (this.cursorDrop != null) {
                    this.cursorDrop.setVisible(false);
                }
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/1"));
                this.scriptedAnim.update(false);
                TSCRIPTEDSEQUENCE tscriptedsequence = this.scriptedAnim;
                this.fPercentLoaded = 0.26f;
                tscriptedsequence.setPercentDone(0.26f);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case 1:
                if (this.prevLevel > 0) {
                    this.dsGameData.addValue(new StringBuffer().append(this.prevLevel).append("/teleporters").toString(), "relinks", saveTeleporters());
                }
                setMultipliers(this.iDifficulty);
                if (statics.mapScript == null) {
                    this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/2"));
                    statics.mapScript = new Script();
                    statics.mapScript.addScriptFile(this.Wt, new StringBuffer().append("objects").append(this.i_GameVersion == 3 ? "low" : "").append(".wcfg").toString());
                }
                if (this.Ship != null && this.Ship.a_thrustSound != null) {
                    this.Ship.a_thrustSound.stop();
                }
                this.iLoadingState++;
                break;
            case 2:
                TSCRIPTEDSEQUENCE tscriptedsequence2 = this.scriptedAnim;
                float f = this.fPercentLoaded + 0.1f;
                this.fPercentLoaded = f;
                tscriptedsequence2.setPercentDone(f);
                if (this.fPercentLoaded > 5.0f) {
                    this.fPercentLoaded = 5.0f;
                }
                this.scriptedAnim.update(false);
                if (this.scriptedAnim.isReady && statics.mapScript.isLoaded()) {
                    this.BSPListOLD = this.BSPList;
                    this.BSPList = new Vector();
                    this.BSPList.ensureCapacity(20);
                    this.iLoadingState++;
                    this.iProgressBarNum = getNumberOfObjectsInMap(statics.amap);
                    this.scriptedAnim.SetLoadingText(new StringBuffer().append(statics.messageScript.getScriptSetting("/loadmsgs/3")).append(this.iProgressBarNum).toString());
                    break;
                }
                break;
            case 3:
                TSCRIPTEDSEQUENCE tscriptedsequence3 = this.scriptedAnim;
                float f2 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f2;
                tscriptedsequence3.setPercentDone(f2);
                if (this.fPercentLoaded > 30.0f) {
                    this.fPercentLoaded = 30.0f;
                }
                if (this.loadingMap == statics.amap) {
                    this.iLoadingState++;
                } else if (DeleteMostDarkObjectsFromMap(statics.amap, 25)) {
                    this.iLoadingState++;
                    this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/4"));
                } else {
                    TSCRIPTEDSEQUENCE tscriptedsequence4 = this.scriptedAnim;
                    StringBuffer stringBufferAppend = new StringBuffer().append(statics.messageScript.getScriptSetting("/loadmsgs/3"));
                    int i = this.iProgressBarNum - 25;
                    this.iProgressBarNum = i;
                    tscriptedsequence4.SetLoadingText(stringBufferAppend.append(Math.max(0, i)).toString());
                }
                this.scriptedAnim.update(false);
                break;
            case 4:
                if (this.loadingMap.isLoaded()) {
                    this.iLoadingState++;
                    this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/5"));
                }
                if (this.loadingMap.s_maploadstatus != null) {
                    this.scriptedAnim.SetLoadingText(this.loadingMap.s_maploadstatus);
                }
                TSCRIPTEDSEQUENCE tscriptedsequence5 = this.scriptedAnim;
                float f3 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f3;
                tscriptedsequence5.setPercentDone(f3);
                if (this.fPercentLoaded > 50.0f) {
                    this.fPercentLoaded = 50.0f;
                }
                this.scriptedAnim.update(false);
                break;
            case 5:
                TSCRIPTEDSEQUENCE tscriptedsequence6 = this.scriptedAnim;
                float f4 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f4;
                tscriptedsequence6.setPercentDone(f4);
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/6"));
                this.scriptedAnim.update(false);
                this.common.flagActorListsNonCurrent();
                this.sounds.flagSoundListsNonCurrent();
                if (statics.amap != null) {
                    for (int i2 = 0; i2 < statics.amap.globalObjectCount; i2++) {
                        if (statics.amap.GlobalObjects[i2].objRef == statics.parent.Ship) {
                            statics.amap.GlobalObjects[i2].objRef = null;
                        }
                    }
                }
                if (this.loadingMap != null) {
                    statics.MAPAREA = this.loadingMap.mapArea;
                    statics.MAPWIDTH = this.loadingMap.mapWidth;
                    statics.MAPHEIGHT = this.loadingMap.mapHeight;
                    statics.TILESIZE = (int) this.loadingMap.tileSize;
                    statics.MAXHEIGHT = this.loadingMap.maxHeight;
                    statics.MINHEIGHT = this.loadingMap.minHeight;
                    statics.playHeight = this.loadingMap.playHeight;
                    statics.PATCHSIZE = this.loadingMap.patchSize;
                    statics.faceWidth = this.loadingMap.faceWidth;
                    this.Ship.minZ = 2.0f;
                    this.Ship.maxZ = (statics.MAPHEIGHT * statics.TILESIZE) - this.Ship.minZ;
                    this.Ship.minX = 2.0f;
                    this.Ship.maxX = (statics.MAPWIDTH * statics.TILESIZE) - this.Ship.minX;
                }
                if (this.miscVec.EqualsZero()) {
                    this.Ship.isPositioned = false;
                } else {
                    this.Ship.position.x = this.miscVec.x;
                    this.Ship.position.z = this.miscVec.z;
                }
                this.iLoadingState++;
                break;
            case 6:
                try {
                    this.gameEffectsList.delete();
                    this.gameWeaponsList.delete();
                    if (this.BSPListOLD != null) {
                        int size = this.BSPListOLD.size();
                        for (int i3 = 0; i3 < size; i3++) {
                            try {
                                decoration decorationVar = (decoration) this.BSPListOLD.elementAt(i3);
                                if (decorationVar.triggersList != null) {
                                    decorationVar.triggersList.delete();
                                }
                                this.Stage.removeObject(decorationVar.container);
                                decorationVar.b_inworld = false;
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    System.gc();
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
                int numberOfObjectsInMap = getNumberOfObjectsInMap(this.loadingMap);
                this.iNumObjectsThatWillBeCreated = numberOfObjectsInMap;
                this.iProgressBarNum = numberOfObjectsInMap;
                this.scriptedAnim.SetLoadingText(new StringBuffer().append(statics.messageScript.getScriptSetting("/loadmsgs/7")).append(this.iProgressBarNum).toString());
                this.iLoadingState++;
                TSCRIPTEDSEQUENCE tscriptedsequence7 = this.scriptedAnim;
                float f5 = this.fPercentLoaded + 1.0f;
                this.fPercentLoaded = f5;
                tscriptedsequence7.setPercentDone(f5);
                this.scriptedAnim.update(false);
                break;
            case 7:
                if (this.iNumObjectsThatWillBeCreated > 0) {
                    TSCRIPTEDSEQUENCE tscriptedsequence8 = this.scriptedAnim;
                    float f6 = this.fPercentLoaded + ((5.0f / this.iNumObjectsThatWillBeCreated) * 45.0f);
                    this.fPercentLoaded = f6;
                    tscriptedsequence8.setPercentDone(f6);
                    if (this.fPercentLoaded > 95.0f) {
                        this.fPercentLoaded = 95.0f;
                    }
                    TSCRIPTEDSEQUENCE tscriptedsequence9 = this.scriptedAnim;
                    StringBuffer stringBufferAppend2 = new StringBuffer().append(statics.messageScript.getScriptSetting("/loadmsgs/7"));
                    int i4 = this.iProgressBarNum - 5;
                    this.iProgressBarNum = i4;
                    tscriptedsequence9.SetLoadingText(stringBufferAppend2.append(i4).toString());
                    this.scriptedAnim.update(false);
                    if (createObjects(this.loadingMap, 5)) {
                        this.iLoadingState++;
                    }
                } else {
                    this.iLoadingState++;
                }
                break;
            case 8:
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/8"));
                TSCRIPTEDSEQUENCE tscriptedsequence10 = this.scriptedAnim;
                this.fPercentLoaded = 96.0f;
                tscriptedsequence10.setPercentDone(96.0f);
                this.scriptedAnim.update(false);
                if (this.scriptedAnim.isReady) {
                    this.Wt.outDebugString("waiting for anim readiness");
                    this.iLoadingState++;
                }
                break;
            case 9:
                this.Wt.outDebugString("cpt 1");
                if (this.loadingMap != null) {
                    this.Ground.UseMap(this.loadingMap);
                }
                this.Wt.outDebugString("cpt 2");
                if (!this.miscVec.EqualsZero()) {
                    this.Ship.position.x = this.miscVec.x;
                    this.Ship.position.z = this.miscVec.z;
                }
                this.Ship.container.setAbsolutePosition(this.Ship.position.x, this.Ship.position.y, this.Ship.position.z);
                this.Wt.outDebugString("cpt 3");
                if (statics.amap != this.loadingMap) {
                    this.Wt.outDebugString("cpt 4");
                    DeleteAllDarkObjectsFromMap(statics.amap);
                    this.Wt.outDebugString("cpt 5");
                    this.Ground.DeleteMap(statics.amap);
                }
                statics.amap = this.loadingMap;
                this.loadingMap = null;
                this.Wt.outDebugString("cpt 6");
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/9"));
                TSCRIPTEDSEQUENCE tscriptedsequence11 = this.scriptedAnim;
                float f7 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f7;
                tscriptedsequence11.setPercentDone(f7);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                this.Wt.outDebugString("cpt 7");
                break;
            case 10:
                this.Ground.update(this.Ship.position.x, this.Ship.position.y, this.Ship.position.z, 0.0f, 1.0f, 0.0f);
                this.i = this.BSPList.size();
                boolean z = true;
                this.j = 0;
                while (this.j < this.i) {
                    decoration decorationVar2 = (decoration) this.BSPList.elementAt(this.j);
                    if (decorationVar2.LoadBSP()) {
                        decorationVar2.scratch1.x = this.Ship.position.x - decorationVar2.position.x;
                        decorationVar2.scratch1.y = 0.0f;
                        decorationVar2.scratch1.z = this.Ship.position.z - decorationVar2.position.z;
                        if (decorationVar2.scratch1.LengthSquared() < decorationVar2.range) {
                            decorationVar2.b_inworld = true;
                            this.Stage.addObject(decorationVar2.container);
                            decorationVar2.container.setCollisionMask(1);
                            decorationVar2.container.setAbsolutePosition(decorationVar2.position.x, decorationVar2.position.y, decorationVar2.position.z);
                            decorationVar2.container.setOrientation(0.0f, 1.0f, 0.0f, decorationVar2.heading);
                        } else {
                            decorationVar2.b_inworld = false;
                            this.Stage.removeObject(decorationVar2.container);
                        }
                    } else {
                        z = false;
                    }
                    this.j++;
                }
                if (z) {
                    this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/10"));
                    TSCRIPTEDSEQUENCE tscriptedsequence12 = this.scriptedAnim;
                    float f8 = this.fPercentLoaded + 0.15f;
                    this.fPercentLoaded = f8;
                    tscriptedsequence12.setPercentDone(f8);
                    this.scriptedAnim.update(false);
                    this.iLoadingState++;
                }
                break;
            case 11:
                initTriggers();
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/11"));
                TSCRIPTEDSEQUENCE tscriptedsequence13 = this.scriptedAnim;
                float f9 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f9;
                tscriptedsequence13.setPercentDone(f9);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case cEquipPlacementStats.SHIELD /* 12 */:
                if (statics.amap != null) {
                    this.Camera.addHud();
                    if (this.currentLevel == 2 && this.prevLevel > 0 && this.prevLevel != 2) {
                        byte[] mapBits = this.Camera.shipHud.getMapBits();
                        this.bt_map = new byte[mapBits.length];
                        System.arraycopy(mapBits, 0, this.bt_map, 0, this.bt_map.length);
                        this.i_mapForLevel = this.prevLevel;
                    }
                    this.Camera.shipHud.changeMap(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("map").toString()), this.currentLevel);
                    if (this.i_GameVersion == 1 && this.i_mapForLevel == this.currentLevel) {
                        this.Camera.shipHud.setMapBits(this.bt_map);
                    }
                    if (this.Camera != null && this.Camera.shipHud != null) {
                        this.Camera.shipHud.setHudDisplays(this.Ship.hull.itemId.id - 600, this.Ship.shield.itemId.id - 400, this.Ship.engine.itemId.id - 500);
                        this.Ship.setVisibleEquipment();
                        int i5 = 0;
                        do {
                            if (this.Ship.secondaryWeapons[i5] != null) {
                                this.Camera.shipHud.setSecondaryWeaponCount(i5, this.Ship.secondaryWeapons[i5].itemId.ammo);
                            } else {
                                this.Camera.shipHud.setSecondaryWeaponCount(i5, 0);
                            }
                            i5++;
                        } while (i5 < 3);
                        this.Camera.shipHud.setSecondaryWeaponIcon(this.Ship.secondaryWeapons[this.Ship.currentSWeap]);
                        this.Camera.shipHud.setPrimaryWeaponIcons(this.Ship.primaryWeapon);
                    }
                }
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/12"));
                TSCRIPTEDSEQUENCE tscriptedsequence14 = this.scriptedAnim;
                float f10 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f10;
                tscriptedsequence14.setPercentDone(f10);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case cEquipPlacementStats.HULL /* 13 */:
                setGamma(this.iGammaLevel);
                if (this.fPercentLoaded > 99.0f) {
                    this.fPercentLoaded = 99.0f;
                }
                this.common.trimActorLists();
                this.sounds.trimSoundLists();
                if (this.Ship != null && this.Ship.a_thrustSound != null) {
                    if (this.sounds.soundEnabled) {
                        this.Ship.a_thrustSound.start(1);
                        this.Ship.a_thrustSound.setVolume(1);
                    } else {
                        this.Ship.a_thrustSound.stop();
                    }
                }
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/13"));
                TSCRIPTEDSEQUENCE tscriptedsequence15 = this.scriptedAnim;
                float f11 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f11;
                tscriptedsequence15.setPercentDone(f11);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case cEquipPlacementStats.ARRSIZE /* 14 */:
                if (statics.amap != null) {
                    try {
                        if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogSD").toString()) == null || statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogED").toString()) == null) {
                            this.Stage.setFogEnabled(false);
                            this.Stage.setBGColor(0, 0, 0);
                        } else {
                            int i6 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogSD").toString()));
                            int i7 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogED").toString()));
                            int i8 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogR").toString()));
                            int i9 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogG").toString()));
                            int i10 = Integer.parseInt(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("FogB").toString()));
                            this.Stage.setFogEnabled(true);
                            this.Stage.setFogColor(i8, i9, i10);
                            this.Stage.setFogStartDistance(i6);
                            this.Stage.setFogEndDistance(i7);
                            this.Stage.setBGColor(i8, i9, i10);
                        }
                    } catch (Exception e3) {
                        this.Stage.setFogEnabled(false);
                        e3.printStackTrace();
                    }
                }
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/14"));
                TSCRIPTEDSEQUENCE tscriptedsequence16 = this.scriptedAnim;
                float f12 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f12;
                tscriptedsequence16.setPercentDone(f12);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case 15:
                if (statics.amap != null) {
                    try {
                        int i11 = this.currentLevel;
                        if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i11).append("cam").toString()) == null) {
                            i11 = 0;
                        }
                        if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i11).append("cam").toString()) != null) {
                            int i12 = -27;
                            int i13 = 70;
                            int i14 = -40;
                            StringTokenizer stringTokenizer = new StringTokenizer(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i11).append("cam").toString()), ",", false);
                            if (stringTokenizer.countTokens() == 3) {
                                i12 = Integer.parseInt(stringTokenizer.nextToken());
                                i13 = Integer.parseInt(stringTokenizer.nextToken());
                                i14 = Integer.parseInt(stringTokenizer.nextToken());
                            }
                            this.Camera.setCamDefaultOffsets(i12, i13, i14, true);
                        } else {
                            this.Camera.setCamDefaultOffsets(-27.0f, 70.0f, -40.0f, true);
                        }
                    } catch (Exception e4) {
                        e4.printStackTrace();
                        this.Camera.setCamDefaultOffsets(-27.0f, 70.0f, -40.0f, true);
                    }
                }
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/15"));
                TSCRIPTEDSEQUENCE tscriptedsequence17 = this.scriptedAnim;
                float f13 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f13;
                tscriptedsequence17.setPercentDone(f13);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            case 16:
                this.Wt.outDebugString("checkpoint 1");
                this.Ground.SetVisDistance(150.0f);
                this.Wt.outDebugString("checkpoint 2");
                try {
                    if (this.BSPListOLD != null) {
                        this.Wt.outDebugString("checkpoint 3");
                        Enumeration enumerationElements = this.BSPListOLD.elements();
                        while (enumerationElements.hasMoreElements()) {
                            this.Wt.outDebugString("checkpoint 4....");
                            decoration decorationVar3 = (decoration) enumerationElements.nextElement();
                            this.Stage.removeObject(decorationVar3.container);
                            decorationVar3.delete();
                        }
                        this.BSPListOLD.removeAllElements();
                        this.BSPListOLD = null;
                    }
                    this.Wt.outDebugString("checkpoint 5");
                    System.gc();
                    this.Wt.outDebugString("checkpoint 6");
                    this.Wt.outDebugString("checkpoint 7");
                } catch (Exception e5) {
                    e5.printStackTrace();
                }
                this.Wt.outDebugString("checkpoint 8");
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/16"));
                TSCRIPTEDSEQUENCE tscriptedsequence18 = this.scriptedAnim;
                float f14 = this.fPercentLoaded + 0.15f;
                this.fPercentLoaded = f14;
                tscriptedsequence18.setPercentDone(f14);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                this.Wt.outDebugString("checkpoint 9");
                break;
            case 17:
                if (statics.amap != null && this.i_GameVersion != 0 && this.i_GameVersion != 3) {
                    reLinkTeleporters(this.sTriggerReLinks);
                }
                this.sTriggerReLinks = null;
                this.prevLevel = this.currentLevel;
                if (statics.amap == null) {
                    TWTIO.menuKey.pressed = true;
                }
                AutoSave();
                this.scriptedAnim.SetLoadingText(statics.messageScript.getScriptSetting("/loadmsgs/17"));
                TSCRIPTEDSEQUENCE tscriptedsequence19 = this.scriptedAnim;
                this.fPercentLoaded = 100.0f;
                tscriptedsequence19.setPercentDone(100.0f);
                this.scriptedAnim.update(false);
                this.iLoadingState++;
                break;
            default:
                this.fPercentLoaded = -1.0f;
                this.iLoadingState = -1;
                if (this.cursorDrop != null) {
                    this.cursorDrop.setVisible(true);
                }
                this.levelAdvancing = false;
                this.playerControl = true;
                this.scriptedAnim.update(true);
                break;
        }
    }

    public void newGame() {
        this.transitionAnimation = 0;
        loadGame(10);
        incStat(0);
    }

    void loadPreferences() {
        String cookie = this.i_GameVersion == 1 ? (String) getData("DODETAIL") : statics.getCookie("DODETAIL");
        if (cookie != null) {
            try {
                StringTokenizer stringTokenizer = new StringTokenizer(cookie, ":", false);
                if (stringTokenizer.hasMoreTokens()) {
                    this.iDetailLevel = Integer.parseInt(stringTokenizer.nextToken());
                }
                if (stringTokenizer.hasMoreTokens()) {
                    setGamma(Integer.parseInt(stringTokenizer.nextToken()));
                }
                if (stringTokenizer.hasMoreTokens()) {
                    if (statics.bSOUNDSUPPORT) {
                        this.sounds.setEnabled(Integer.parseInt(stringTokenizer.nextToken()) > 0);
                    } else {
                        this.sounds.setEnabled(false);
                    }
                }
                if (stringTokenizer.hasMoreTokens()) {
                    this.bShowBayTips = Integer.parseInt(stringTokenizer.nextToken()) > 0;
                }
                if (stringTokenizer.hasMoreTokens()) {
                    stringTokenizer.nextToken();
                }
                if (stringTokenizer.hasMoreTokens()) {
                    statics.bAutoSwitchSec = Integer.parseInt(stringTokenizer.nextToken()) > 0;
                }
            } catch (Exception e) {
                this.iDetailLevel = 4;
                e.printStackTrace();
            }
        }
    }

    public void SetCursorVis(boolean z) {
        if (this.cursorDrop == null) {
            return;
        }
        this.cursorDrop.setVisible(z);
    }

    public void deactivateTriggerGroup(String str) {
        if (this.sDeactivatedTriggersList.indexOf(str) < 0) {
            this.sDeactivatedTriggersList = new StringBuffer().append(this.sDeactivatedTriggersList).append(str).toString();
        }
    }

    void DeleteAllDarkObjectsFromMap(TMAPDEF tmapdef) {
        if (tmapdef == null) {
            return;
        }
        try {
            this.i = 0;
            while (this.i < tmapdef.GlobalObjects.length - 1) {
                if (tmapdef.GlobalObjects[this.i] != null) {
                    if (tmapdef.GlobalObjects[this.i].objRef != null) {
                        tmapdef.GlobalObjects[this.i].objRef.delete();
                    }
                    tmapdef.GlobalObjects[this.i].objRef = null;
                    tmapdef.GlobalObjects[this.i].visCallback = null;
                }
                this.i++;
            }
            this.i = 0;
            while (this.i < tmapdef.mapArea) {
                this.tPatch = tmapdef.patchList[this.i];
                this.j = 0;
                while (this.j < this.tPatch.ObjCount) {
                    if (this.tPatch.ObjectList[this.j] != null) {
                        if (this.tPatch.ObjectList[this.j].objRef != null) {
                            this.tPatch.ObjectList[this.j].objRef.delete();
                        }
                        this.tPatch.ObjectList[this.j].objRef = null;
                        this.tPatch.ObjectList[this.j].visCallback = null;
                    }
                    this.j++;
                }
                this.i++;
            }
            System.gc();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void setData(Object obj, Object obj2) {
        try {
            this.mthd_sd.invoke(this.cdf_DarkFile, obj, obj2);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    Object getData(Object obj) {
        try {
            return this.mthd_gd.invoke(this.cdf_DarkFile, obj);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public void update() {
        try {
            if (this.levelAdvancing) {
                TWTIO.io.UnPressAllKeys();
                statics.bKeyChecks = true;
                advanceLevels();
                this.Camera.update();
                this.fBSPLightingAllowance = this.i_GameVersion == 3 ? 5 : -1;
                return;
            }
            if (this.scriptedAnim != null) {
                TWTIO.io.UnPressAllKeys();
                statics.bKeyChecks = false;
                if (this.scriptedAnim.update(statics.bKeypressed) < 0) {
                    this.playerControl = true;
                    this.scriptedAnim.delete();
                    this.scriptedAnim = null;
                } else if (!this.scriptedAnim.isReady || this.scriptedAnim.tunnel1 != null) {
                    statics.bKeyChecks = true;
                    statics.bKeypressed = false;
                    return;
                }
            }
            if (this.telePos != null) {
                statics.parent.Ship.teleportTo(this.telePos);
                this.telePos = null;
            }
            if (this.Camera.target != null) {
                this.scapePos.setTo(this.Camera.target.position);
                if (this.Camera.newTarget) {
                    this.Ground.GetActiveMap().ClearVisList();
                }
            } else {
                this.scapePos.setTo(this.Ship.position);
            }
            statics.bBossChildBonesUpdated = false;
            this.Camera.update();
            this.CurrentMap = this.Ground.GetActiveMap();
            if (this.CurrentMap != null) {
                this.Ground.update(this.scapePos.x, this.scapePos.y, this.scapePos.z, 0.25f, 0.75f, 0.0f);
                this.Camera.shipHud.exposeMapArea(this.scapePos.x, this.scapePos.z);
                this.i = 0;
                while (this.i < this.CurrentMap.globalObjectCount) {
                    if (this.CurrentMap.GlobalObjects[this.i].objRef != null) {
                        this.tObj = this.CurrentMap.GlobalObjects[this.i].objRef;
                        if (this.tObj.updateable) {
                            this.tObj.update();
                        }
                        if (this.tObj.killme) {
                            this.tObj.destruct();
                            if (this.tObj != this.Ship) {
                                this.CurrentMap.GlobalObjects[this.i].delete();
                                this.tObj.delete();
                                this.i--;
                            }
                        }
                    }
                    this.i++;
                }
                updateBSPs();
                this.gameWeaponsList.update();
                this.i = Math.min(this.CurrentMap.cPointer, this.CurrentMap.a_VisList.length);
                this.j = 0;
                while (this.j < this.i) {
                    this.tPatch = this.CurrentMap.a_VisList[this.j];
                    if (this.tPatch != null) {
                        this.k = 0;
                        while (this.k < this.tPatch.ObjCount) {
                            if (this.tPatch.ObjectList[this.k].objRef != null) {
                                this.tObj = this.tPatch.ObjectList[this.k].objRef;
                                if (this.tObj.usesActor && (this.tObj.b_isLoading || this.tObj.actor == null)) {
                                    this.tObj.LoadActor();
                                    if (this.tObj.b_loaded) {
                                        this.tObj.container.addObject(this.tObj.actor);
                                    }
                                }
                                if (this.tObj.name.equals("Baseport")) {
                                    this.tObj = this.tObj;
                                }
                                if (this.tObj.updateable) {
                                    this.tObj.update();
                                }
                                if (this.tObj.isdead && this.currentLevel != 2) {
                                    flagObjectDead(this.tPatch.ObjectList[this.k].Id);
                                }
                                if (this.tObj.killme) {
                                    if (this.currentLevel != 2) {
                                        flagObjectDead(this.tPatch.ObjectList[this.k].Id);
                                    }
                                    this.tPatch.ObjectList[this.k].delete();
                                    this.tObj.destruct();
                                    this.tObj.delete();
                                    this.k--;
                                    this.tObj = null;
                                }
                            }
                            this.k++;
                        }
                    }
                    this.j++;
                }
                this.j = 0;
                while (this.j < this.i) {
                    this.tPatch = this.CurrentMap.a_VisList[this.j];
                    if (this.tPatch != null) {
                        this.k = 0;
                        while (this.k < this.tPatch.ObjCount) {
                            this.tObj = this.tPatch.ObjectList[this.k].objRef;
                            if (this.tObj.mobile && !this.tPatch.InPatch(this.tObj.position)) {
                                this.tPatch2 = this.CurrentMap.patchList[this.CurrentMap.GetPatchId(this.tObj.position)];
                                if (this.tPatch2 != null && this.tPatch2.InPatch(this.tObj.position)) {
                                    this.tPatch2.AddObject(this.tPatch.RemoveObject(this.k));
                                    this.k--;
                                }
                            }
                            this.k++;
                        }
                    }
                    this.j++;
                }
            }
            this.gameEffectsList.update();
            this.sounds.update();
            if (this.vSolidCheckList.isEmpty()) {
                return;
            }
            this.i = this.vSolidCheckList.size();
            this.j = 0;
            while (this.j < this.i) {
                this.tObj = (object) this.vSolidCheckList.elementAt(this.j);
                if (this.tObj.fSolidTimeout < 0.0f) {
                    this.tObj.solid = true;
                    this.vSolidCheckList.removeElement(this.tObj);
                    return;
                }
                this.j++;
            }
        } catch (Exception e) {
            try {
                this.Wt.outDebugString(Debug.getExceptionText(e));
                statics.alert("Send contents of WT Debug window to Logan. Click OK to bring up the debug window.");
                this.Wt.debugWindow(true);
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        }
    }

    public void AddCursor() {
        try {
            this.cursorBitmap = this.Wt.createBitmap(statics.darkScript.getScriptSetting("/Textures/Misc/mouseCursor"), statics.READ_TYPE);
            this.cursorBitmap.setColorKey(255, 0, 255);
            this.cursorDrop = this.Camera.cam.addDrop(this.cursorBitmap, true);
            this.cursorDrop.setVisible(false);
            this.Wt.setMouseCursorState(0);
        } catch (Exception e) {
            e.printStackTrace();
            this.Wt.setMouseCursorState(1);
        }
    }

    public void AutoSave() {
        try {
            writeStats();
            if (this.i_GameVersion == 0 || this.i_GameVersion == 3 || this.currentLevel <= 0) {
                return;
            }
            this.Wt.outDebugString("Autosaving");
            saveGame(6, new StringBuffer().append(this.iDifficulty).append("-AutoSave |").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(this.currentLevel).append("name").toString())).toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveGame(int i, String str) {
        String string;
        if (i > 9 || i < 0) {
            return;
        }
        String string2 = "";
        try {
            StringTokenizer stringTokenizer = new StringTokenizer(str, ":", false);
            String string3 = new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(stringTokenizer.hasMoreTokens() ? new StringBuffer().append(string2).append(stringTokenizer.nextToken()).append(":").toString() : new StringBuffer().append(string2).append("Unknown Soldier:").toString()).append(this.currentLevel).append(":").toString()).append(this.Ship.inventoryFlags).append(":").toString()).append(this.Ship.hull.itemId.id).append(":").toString()).append(this.Ship.engine.itemId.id).append(":").toString()).append(this.Ship.shield.itemId.id).append(":").toString();
            int i2 = 0;
            do {
                string3 = this.Ship.primaryWeapon[i2] != null ? new StringBuffer().append(string3).append(this.Ship.primaryWeapon[i2].itemId.id).append(":").toString() : new StringBuffer().append(string3).append("0:").toString();
                i2++;
            } while (i2 < 4);
            int i3 = 0;
            do {
                string3 = this.Ship.secondaryWeapons[i3] != null ? new StringBuffer().append(string3).append(this.Ship.secondaryWeapons[i3].itemId.id).append(",").append(this.Ship.secondaryWeapons[i3].itemId.ammo).append(":").toString() : new StringBuffer().append(string3).append("0,0:").toString();
                i3++;
            } while (i3 < 3);
            Enumeration enumerationElements = this.Ship.unlockedItems.elements();
            while (enumerationElements.hasMoreElements()) {
                string3 = new StringBuffer().append(string3).append(((Integer) enumerationElements.nextElement()).intValue()).append(",").toString();
            }
            String string4 = new StringBuffer().append(string3).append("000:").toString();
            for (int i4 = 1; i4 <= this.Ship.invList.numWeaps; i4++) {
                int i5 = this.Ship.invList.getWeap(i4).itemId.id;
                if (i5 / 100 != 2) {
                    string4 = new StringBuffer().append(string4).append(i5).append(",").toString();
                }
            }
            String string5 = new StringBuffer().append(string4).append("000:").toString();
            for (int i6 = 1; i6 <= this.Ship.invList.numWeaps; i6++) {
                int i7 = this.Ship.invList.getWeap(i6).itemId.id;
                if (i7 / 100 == 2) {
                    string5 = new StringBuffer().append(string5).append(i7).append(".").append(this.Ship.invList.getWeap(i6).itemId.ammo).append(",").toString();
                }
            }
            String string6 = new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(string5).append("000:").toString()).append((int) this.Ship.hull.h_resources).append(":").toString()).append(this.Ship.stashLevel).append(":").toString()).append(this.Ship.stashCapacity).append(":").toString()).append(saveTeleporters()).toString();
            String string7 = new StringBuffer().append(this.sDeactivatedTriggersList != null ? new StringBuffer().append(string6).append(this.sDeactivatedTriggersList).append("00:").toString() : new StringBuffer().append(string6).append("00:").toString()).append("0:").toString();
            int i8 = 0;
            do {
                string7 = this.Ship.equipment[i8] != null ? new StringBuffer().append(string7).append(this.Ship.equipment[i8].itemId.id).append(",").toString() : new StringBuffer().append(string7).append("0,").toString();
                i8++;
            } while (i8 < 4);
            String string8 = new StringBuffer().append(string7).append(":").toString();
            string2 = new StringBuffer().append(new StringBuffer().append((this.bt_objectstatus == null || this.i_objstatForLevel <= 0) ? new StringBuffer().append(string8).append("0:").toString() : new StringBuffer().append(string8).append(new StringBuffer().append(new StringBuffer().append("").append(this.i_objstatForLevel).append(",").toString()).append(statics.bytesToString(this.bt_objectstatus)).toString()).append(":").toString()).append(this.iDifficulty).append(":").toString()).append(this.St_BonkerKills).append(":").append(this.St_HiderKills).append(":").append(this.St_FighterKills).append(":").append(this.St_TurretKills).append(":").append(this.St_Deaths).append(":").append(this.St_Cash).append(":").append(this.St_Time).append(":").toString();
            if (this.Camera.shipHud.mapForLevel > 0 && this.i_GameVersion == 1) {
                byte[] mapBits = this.Camera.shipHud.getMapBits();
                byte[] bArr = new byte[mapBits.length + 1];
                System.arraycopy(mapBits, 0, bArr, 1, mapBits.length);
                bArr[0] = (byte) this.Camera.shipHud.mapForLevel;
                setData(new StringBuffer().append("MAP").append(i).toString(), bArr);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        String cookie = this.i_GameVersion == 1 ? (String) getData("DOSAVES") : statics.getCookie("DOSAVES");
        boolean z = false;
        if (cookie != null) {
            StringTokenizer stringTokenizer2 = new StringTokenizer(cookie, "~", false);
            String string9 = "";
            while (true) {
                string = string9;
                if (!stringTokenizer2.hasMoreTokens()) {
                    break;
                }
                String strNextToken = stringTokenizer2.nextToken();
                if (strNextToken.startsWith(new StringBuffer().append("DOP").append(i).toString())) {
                    z = true;
                    string9 = new StringBuffer().append(string).append("DOP").append(i).append(":").append(string2).append("~").toString();
                } else {
                    string9 = new StringBuffer().append(string).append(strNextToken).append("~").toString();
                }
            }
        } else {
            string = "";
        }
        if (!z) {
            string = new StringBuffer().append(string).append("DOP").append(i).append(":").append(string2).append("~").toString();
        }
        if (this.i_GameVersion == 1) {
            setData("DOSAVES", string);
        } else {
            statics.setCookie("DOSAVES", string);
        }
    }

    public void ResurrectAllObjects() {
        this.bt_objectstatus = null;
        this.dsGameData.Decompress();
        this.dsGameData.clearAll();
    }

    public int LoadMap(String str) {
        return LoadMap(str, 0);
    }

    void incStat(int i) {
        if (i < 0 || i >= 9) {
            return;
        }
        int[] iArr = this.GAMESTATS;
        int i2 = (this.iDifficulty * 9) + i;
        iArr[i2] = iArr[i2] + 1;
    }

    void incStat(int i, float f) {
        if (i < 0 || i >= 9) {
            return;
        }
        int[] iArr = this.GAMESTATS;
        int i2 = (this.iDifficulty * 9) + i;
        iArr[i2] = iArr[i2] + ((int) f);
    }

    public int LoadMap(String str, int i) {
        return this.Ground.LoadMap(str, i);
    }

    public void setDetailLevel(int i) {
        int i2;
        try {
            this.iDetailLevel = i;
            String string = new StringBuffer().append("/perf/").append(this.iDetailLevel).toString();
            if (statics.darkScript.getScriptSetting(string) != null) {
                String scriptSetting = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/sparks").toString());
                if (scriptSetting != null) {
                    statics.iMaxSparks = Integer.parseInt(scriptSetting);
                    while (fx_Spark.iSparkCounter > statics.iMaxSparks) {
                        ((fx_Spark) this.common.s_fx_Sparks.pop()).delete();
                    }
                }
                String scriptSetting2 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/sparklife").toString());
                if (scriptSetting2 != null) {
                    statics.fSparkLife = Float.valueOf(scriptSetting2).floatValue();
                }
                String scriptSetting3 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/sparksperprojectile").toString());
                if (scriptSetting3 != null) {
                    statics.iSparksPerProjectile = Integer.parseInt(scriptSetting3);
                }
                String scriptSetting4 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/soundinstances").toString());
                if (scriptSetting4 != null) {
                    statics.iMaxSounds = Integer.parseInt(scriptSetting4);
                    if (this.common != null) {
                        this.sounds.setNumSounds(statics.iMaxSounds);
                    }
                }
                String scriptSetting5 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/enginelight").toString());
                if (scriptSetting5 != null) {
                    statics.bEngineLight = Integer.parseInt(scriptSetting5) > 0;
                    if (this.Ship != null) {
                        this.Ship.addRemoveLight(statics.bEngineLight);
                    }
                }
                String scriptSetting6 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/debris").toString());
                if (scriptSetting6 != null) {
                    statics.bDebris = Integer.parseInt(scriptSetting6) > 0;
                }
                String scriptSetting7 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/explosionlights").toString());
                if (scriptSetting7 != null) {
                    statics.bExplosionLights = Integer.parseInt(scriptSetting7) > 0;
                }
                String scriptSetting8 = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("/contrails").toString());
                if (scriptSetting8 == null || (i2 = Integer.parseInt(scriptSetting8)) == statics.iContrails) {
                    return;
                }
                statics.iContrails = i2;
                if (this.common != null) {
                    this.common.purgeStacks();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void initTriggers() {
        try {
            Enumeration enumerationElements = this.sTriggersList.elements();
            while (enumerationElements.hasMoreElements()) {
                ((Trigger) enumerationElements.nextElement()).update();
            }
            this.objectsWithTrigLinks.removeAllElements();
            this.sTriggersList.removeAllElements();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String saveTeleporters() {
        String string;
        if (this.currentLevel < 1) {
            return "000:";
        }
        String string2 = "";
        for (int i = 0; i < statics.amap.GlobalObjects.length - 1; i++) {
            try {
                if (statics.amap.GlobalObjects[i] != null && (statics.amap.GlobalObjects[i].objRef instanceof Trigger)) {
                    Trigger trigger = (Trigger) statics.amap.GlobalObjects[i].objRef;
                    if (trigger.triggerAction == trigger.ta_teleportStart && (trigger.target instanceof Trigger) && trigger.msgString.toLowerCase().startsWith("base")) {
                        string2 = new StringBuffer().append(string2).append(trigger.msgString).append(".").append(((Trigger) trigger.target).msgString).append(",").toString();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                string = "000:";
            }
        }
        for (int i2 = 0; i2 < statics.amap.mapArea; i2++) {
            this.tPatch = statics.amap.patchList[i2];
            for (int i3 = 0; i3 < this.tPatch.ObjCount; i3++) {
                if (this.tPatch.ObjectList[i3] != null && (this.tPatch.ObjectList[i3].objRef instanceof Trigger)) {
                    Trigger trigger2 = (Trigger) this.tPatch.ObjectList[i3].objRef;
                    if (trigger2.triggerAction == trigger2.ta_teleportStart && (trigger2.target instanceof Trigger) && trigger2.msgString.toLowerCase().startsWith("base")) {
                        string2 = new StringBuffer().append(string2).append(trigger2.msgString).append(".").append(((Trigger) trigger2.target).msgString).append(",").toString();
                    }
                }
            }
        }
        string = new StringBuffer().append(string2).append("000:").toString();
        return string;
    }

    private void flagObjectDead(int i) {
        if (i <= 0) {
            return;
        }
        try {
            if (this.currentLevel != this.i_objstatForLevel) {
                this.i_objstatForLevel = this.currentLevel;
                this.bt_objectstatus = null;
            }
            byte[] bArr = this.bt_objectstatus;
            int i2 = i / 7;
            int i3 = i % 7;
            if (bArr == null) {
                bArr = new byte[i2 + 1];
                this.bt_objectstatus = bArr;
            } else if (bArr.length < i2 + 1) {
                byte[] bArr2 = new byte[i2 + 1];
                System.arraycopy(bArr, 0, bArr2, 0, bArr.length);
                bArr = bArr2;
                this.bt_objectstatus = bArr;
            }
            bArr[i2] = (byte) (bArr[i2] | ((byte) Math.pow(2.0d, i3)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    boolean DeleteMostDarkObjectsFromMap(TMAPDEF tmapdef, int i) {
        if (tmapdef == null) {
            return true;
        }
        try {
            if (this.curDelPatch >= tmapdef.mapArea) {
                return true;
            }
            int i2 = 0;
            while (this.curDelPatch < tmapdef.mapArea) {
                if (!tmapdef.VisiblePatches[this.curDelPatch]) {
                    this.tPatch = tmapdef.patchList[this.curDelPatch];
                    while (this.curDelObj < this.tPatch.ObjCount) {
                        if (i2 >= i) {
                            return false;
                        }
                        this.tObj = this.tPatch.ObjectList[this.curDelObj].objRef;
                        if (this.tObj != null) {
                            this.tObj.delete();
                            i2++;
                        }
                        this.tPatch.ObjectList[this.curDelObj].objRef = null;
                        this.tPatch.ObjectList[this.curDelObj].visCallback = null;
                        this.curDelObj++;
                    }
                }
                this.curDelObj = 0;
                this.curDelPatch++;
            }
            this.curDelObj = 0;
            this.curDelPatch = 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.gc();
        return true;
    }

    public int getNumberOfObjectsInMap(TMAPDEF tmapdef) {
        if (tmapdef == null) {
            return 0;
        }
        int i = tmapdef.globalObjectCount;
        for (int i2 = 0; i2 < tmapdef.mapArea; i2++) {
            i += tmapdef.patchList[i2].ObjCount;
        }
        return i;
    }

    public void updateBSPs() {
        this.i = this.BSPList.size();
        if (this.fBSPLightingAllowance >= 0.0f) {
            this.fBSPLightingAllowance -= statics.timingTick;
        }
        this.j = 0;
        while (this.j < this.i) {
            decoration decorationVar = (decoration) this.BSPList.elementAt(this.j);
            if (MathMethods.SquaredDistanceBetweenXZ(decorationVar.position, this.Ship.position) < decorationVar.range || this.fBSPLightingAllowance > 0.0f) {
                if (!decorationVar.b_inworld) {
                    decorationVar.b_inworld = true;
                    this.Stage.addObject(decorationVar.container);
                    decorationVar.setPosOr();
                }
                decorationVar.LoadBSP();
                if (!decorationVar.b_LightsDisabled && this.fBSPLightingAllowance <= 0.0f) {
                    decorationVar.disableLightsAfterGeneration();
                }
                if (decorationVar.triggersList != null) {
                    decorationVar.triggersList.update();
                }
            } else if (decorationVar.b_inworld) {
                decorationVar.b_inworld = false;
                this.Stage.removeObject(decorationVar.container);
            }
            this.j++;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:361:0x0f5c A[Catch: Exception -> 0x1337, Exception -> 0x15b5, TryCatch #4 {Exception -> 0x1337, blocks: (B:305:0x0dc3, B:306:0x0e11, B:307:0x0e34, B:313:0x0e52, B:314:0x0e58, B:320:0x0e6f, B:321:0x0e75, B:327:0x0e8c, B:328:0x0e92, B:334:0x0ea9, B:335:0x0eaf, B:337:0x0eba, B:341:0x0ec9, B:342:0x0ecf, B:344:0x0ee1, B:345:0x0eeb, B:347:0x0ef6, B:349:0x0efe, B:350:0x0f0e, B:352:0x0f19, B:353:0x0f23, B:355:0x0f2b, B:357:0x0f36, B:358:0x0f44, B:360:0x0f4f, B:361:0x0f5c, B:363:0x0f64, B:365:0x0f6f, B:366:0x0f7c, B:368:0x0f87, B:369:0x0f94, B:371:0x0fa9, B:372:0x0fb3, B:374:0x0fbe, B:375:0x0fc8, B:377:0x0fd3, B:378:0x0fdd, B:380:0x0fe5, B:382:0x0ff0, B:383:0x1006, B:385:0x1011, B:386:0x1027, B:388:0x1032, B:389:0x1048, B:391:0x1053, B:392:0x1060, B:394:0x106b, B:395:0x1078, B:397:0x1083, B:399:0x1093, B:401:0x109b, B:402:0x10a4, B:404:0x10af, B:405:0x10bc, B:407:0x10c7, B:408:0x10d4, B:410:0x10df, B:411:0x10ec, B:413:0x10f7, B:414:0x1104, B:416:0x110f, B:417:0x111c, B:419:0x1127, B:423:0x114a, B:425:0x1152, B:427:0x115d, B:428:0x116a, B:430:0x1175, B:432:0x1196, B:434:0x119e, B:435:0x11a7, B:437:0x11af, B:439:0x11ba, B:440:0x11c7, B:442:0x11d2, B:443:0x11df, B:445:0x11ea, B:446:0x11f7, B:448:0x1202, B:449:0x120f, B:451:0x1217, B:453:0x1222, B:454:0x122f, B:456:0x123a, B:457:0x1247, B:459:0x124f, B:461:0x125a, B:462:0x1267, B:464:0x1272, B:465:0x127f, B:467:0x128a, B:468:0x1297, B:470:0x129f, B:472:0x12aa, B:473:0x12b7, B:475:0x12c2, B:476:0x12cf, B:478:0x12da, B:479:0x12e7, B:481:0x12f2, B:482:0x12ff, B:484:0x130a, B:485:0x131b, B:487:0x1326, B:420:0x1135, B:422:0x1140), top: B:555:0x0dc3, outer: #6 }] */
    /* JADX WARN: Removed duplicated region for block: B:423:0x114a A[Catch: Exception -> 0x1337, Exception -> 0x15b5, TryCatch #4 {Exception -> 0x1337, blocks: (B:305:0x0dc3, B:306:0x0e11, B:307:0x0e34, B:313:0x0e52, B:314:0x0e58, B:320:0x0e6f, B:321:0x0e75, B:327:0x0e8c, B:328:0x0e92, B:334:0x0ea9, B:335:0x0eaf, B:337:0x0eba, B:341:0x0ec9, B:342:0x0ecf, B:344:0x0ee1, B:345:0x0eeb, B:347:0x0ef6, B:349:0x0efe, B:350:0x0f0e, B:352:0x0f19, B:353:0x0f23, B:355:0x0f2b, B:357:0x0f36, B:358:0x0f44, B:360:0x0f4f, B:361:0x0f5c, B:363:0x0f64, B:365:0x0f6f, B:366:0x0f7c, B:368:0x0f87, B:369:0x0f94, B:371:0x0fa9, B:372:0x0fb3, B:374:0x0fbe, B:375:0x0fc8, B:377:0x0fd3, B:378:0x0fdd, B:380:0x0fe5, B:382:0x0ff0, B:383:0x1006, B:385:0x1011, B:386:0x1027, B:388:0x1032, B:389:0x1048, B:391:0x1053, B:392:0x1060, B:394:0x106b, B:395:0x1078, B:397:0x1083, B:399:0x1093, B:401:0x109b, B:402:0x10a4, B:404:0x10af, B:405:0x10bc, B:407:0x10c7, B:408:0x10d4, B:410:0x10df, B:411:0x10ec, B:413:0x10f7, B:414:0x1104, B:416:0x110f, B:417:0x111c, B:419:0x1127, B:423:0x114a, B:425:0x1152, B:427:0x115d, B:428:0x116a, B:430:0x1175, B:432:0x1196, B:434:0x119e, B:435:0x11a7, B:437:0x11af, B:439:0x11ba, B:440:0x11c7, B:442:0x11d2, B:443:0x11df, B:445:0x11ea, B:446:0x11f7, B:448:0x1202, B:449:0x120f, B:451:0x1217, B:453:0x1222, B:454:0x122f, B:456:0x123a, B:457:0x1247, B:459:0x124f, B:461:0x125a, B:462:0x1267, B:464:0x1272, B:465:0x127f, B:467:0x128a, B:468:0x1297, B:470:0x129f, B:472:0x12aa, B:473:0x12b7, B:475:0x12c2, B:476:0x12cf, B:478:0x12da, B:479:0x12e7, B:481:0x12f2, B:482:0x12ff, B:484:0x130a, B:485:0x131b, B:487:0x1326, B:420:0x1135, B:422:0x1140), top: B:555:0x0dc3, outer: #6 }] */
    /* JADX WARN: Removed duplicated region for block: B:65:0x0588 A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:67:0x058a A[Catch: Exception -> 0x15b5, TryCatch #6 {Exception -> 0x15b5, blocks: (B:6:0x0006, B:12:0x0018, B:13:0x0025, B:15:0x006b, B:17:0x0086, B:18:0x00f8, B:19:0x0110, B:21:0x012b, B:22:0x01ac, B:23:0x01be, B:24:0x0248, B:26:0x025e, B:28:0x028d, B:67:0x058a, B:267:0x0c47, B:70:0x05ae, B:71:0x05b8, B:72:0x05dc, B:74:0x05e4, B:76:0x05f3, B:77:0x0604, B:79:0x0613, B:80:0x0624, B:82:0x063e, B:84:0x0646, B:88:0x0655, B:89:0x065b, B:91:0x066a, B:93:0x0672, B:97:0x0681, B:98:0x0687, B:100:0x0696, B:102:0x069e, B:106:0x06ad, B:107:0x06b3, B:109:0x06cd, B:111:0x06d9, B:112:0x06e5, B:114:0x06f4, B:116:0x06fc, B:117:0x0706, B:119:0x070e, B:121:0x071d, B:123:0x072c, B:125:0x0734, B:126:0x0740, B:128:0x074f, B:129:0x075c, B:131:0x076b, B:132:0x0778, B:134:0x0787, B:135:0x0794, B:137:0x07a3, B:138:0x07b0, B:140:0x07bf, B:141:0x07cc, B:143:0x07d4, B:145:0x07e3, B:146:0x07f0, B:148:0x0806, B:150:0x0815, B:151:0x0822, B:153:0x0831, B:154:0x083e, B:156:0x084d, B:157:0x085d, B:159:0x086c, B:160:0x087c, B:162:0x088b, B:163:0x089b, B:165:0x08aa, B:166:0x08b7, B:168:0x08c6, B:169:0x08d3, B:171:0x08e2, B:172:0x08f2, B:174:0x0901, B:175:0x0911, B:177:0x0920, B:178:0x0930, B:180:0x093f, B:181:0x094c, B:183:0x0954, B:185:0x0963, B:186:0x096d, B:188:0x0975, B:190:0x0984, B:191:0x0996, B:193:0x09a5, B:194:0x09b7, B:196:0x09c6, B:197:0x09d8, B:199:0x09e0, B:201:0x09ef, B:202:0x0a01, B:204:0x0a10, B:205:0x0a22, B:207:0x0a31, B:208:0x0a43, B:210:0x0a52, B:211:0x0a64, B:213:0x0a6c, B:215:0x0a7b, B:216:0x0a8b, B:218:0x0a9a, B:219:0x0aaa, B:221:0x0ab9, B:222:0x0ac9, B:224:0x0ad8, B:225:0x0ae8, B:227:0x0af7, B:228:0x0b07, B:230:0x0b16, B:231:0x0b26, B:233:0x0b35, B:234:0x0b45, B:236:0x0b54, B:237:0x0b64, B:239:0x0b73, B:240:0x0b83, B:242:0x0b96, B:244:0x0bb5, B:246:0x0bc4, B:248:0x0bcc, B:249:0x0bd4, B:251:0x0be3, B:253:0x0beb, B:254:0x0bf6, B:256:0x0c05, B:258:0x0c0d, B:259:0x0c18, B:261:0x0c27, B:263:0x0c2f, B:243:0x0baa, B:266:0x0c44, B:265:0x0c3f, B:269:0x0c50, B:273:0x0c77, B:275:0x0c8e, B:276:0x0c96, B:278:0x0c9e, B:280:0x0ca6, B:282:0x0ce4, B:284:0x0d07, B:285:0x0d14, B:287:0x0d33, B:289:0x0d45, B:292:0x0d5b, B:294:0x0d6c, B:295:0x0d72, B:297:0x0d7a, B:301:0x0d96, B:305:0x0dc3, B:306:0x0e11, B:307:0x0e34, B:313:0x0e52, B:314:0x0e58, B:320:0x0e6f, B:321:0x0e75, B:327:0x0e8c, B:328:0x0e92, B:334:0x0ea9, B:335:0x0eaf, B:337:0x0eba, B:341:0x0ec9, B:342:0x0ecf, B:344:0x0ee1, B:345:0x0eeb, B:347:0x0ef6, B:349:0x0efe, B:350:0x0f0e, B:352:0x0f19, B:353:0x0f23, B:355:0x0f2b, B:357:0x0f36, B:358:0x0f44, B:360:0x0f4f, B:361:0x0f5c, B:363:0x0f64, B:365:0x0f6f, B:366:0x0f7c, B:368:0x0f87, B:369:0x0f94, B:371:0x0fa9, B:372:0x0fb3, B:374:0x0fbe, B:375:0x0fc8, B:377:0x0fd3, B:378:0x0fdd, B:380:0x0fe5, B:382:0x0ff0, B:383:0x1006, B:385:0x1011, B:386:0x1027, B:388:0x1032, B:389:0x1048, B:391:0x1053, B:392:0x1060, B:394:0x106b, B:395:0x1078, B:397:0x1083, B:399:0x1093, B:401:0x109b, B:402:0x10a4, B:404:0x10af, B:405:0x10bc, B:407:0x10c7, B:408:0x10d4, B:410:0x10df, B:411:0x10ec, B:413:0x10f7, B:414:0x1104, B:416:0x110f, B:417:0x111c, B:419:0x1127, B:423:0x114a, B:425:0x1152, B:427:0x115d, B:428:0x116a, B:430:0x1175, B:432:0x1196, B:434:0x119e, B:435:0x11a7, B:437:0x11af, B:439:0x11ba, B:440:0x11c7, B:442:0x11d2, B:443:0x11df, B:445:0x11ea, B:446:0x11f7, B:448:0x1202, B:449:0x120f, B:451:0x1217, B:453:0x1222, B:454:0x122f, B:456:0x123a, B:457:0x1247, B:459:0x124f, B:461:0x125a, B:462:0x1267, B:464:0x1272, B:465:0x127f, B:467:0x128a, B:468:0x1297, B:470:0x129f, B:472:0x12aa, B:473:0x12b7, B:475:0x12c2, B:476:0x12cf, B:478:0x12da, B:479:0x12e7, B:481:0x12f2, B:482:0x12ff, B:484:0x130a, B:485:0x131b, B:487:0x1326, B:420:0x1135, B:422:0x1140, B:490:0x133e, B:489:0x1339, B:303:0x0db5, B:299:0x0d8e, B:291:0x0d50, B:495:0x134d, B:497:0x1355, B:500:0x1363, B:503:0x1374, B:505:0x1399, B:509:0x13aa, B:508:0x13a7, B:511:0x13ca, B:513:0x13d2, B:515:0x13e1, B:516:0x13f6, B:519:0x1460, B:520:0x146a, B:528:0x1536, B:532:0x1542, B:534:0x154f, B:535:0x1576, B:523:0x1491, B:524:0x14a0, B:527:0x14fe, B:538:0x1595, B:539:0x15a2, B:541:0x15aa, B:27:0x027e, B:29:0x02d4, B:31:0x02e5, B:33:0x02f4, B:34:0x0305, B:36:0x0339, B:37:0x0368, B:42:0x0377, B:43:0x03d1, B:46:0x03f2, B:45:0x03ea, B:48:0x040e, B:49:0x042f, B:50:0x045f, B:51:0x0476, B:52:0x048d, B:53:0x04a4, B:54:0x04bb, B:55:0x04d2, B:56:0x04e9, B:57:0x0500, B:58:0x0516, B:59:0x052a, B:60:0x0548, B:61:0x056a), top: B:559:0x0006, inners: #0, #1, #2, #3, #4, #5, #7 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean CreateObject2(terrain.TMAPOBJECT r10, dark.Script r11, java.lang.String r12, boolean r13, util.XYZ_Vector r14) {
        /*
            Method dump skipped, instruction units count: 5566
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.game.CreateObject2(terrain.TMAPOBJECT, dark.Script, java.lang.String, boolean, util.XYZ_Vector):boolean");
    }

    private void addDesc(String str) {
        try {
            Integer num = (Integer) this.objCounterTable.remove(str);
            if (num != null) {
                this.objCounterTable.put(str, new Integer(num.intValue() + 1));
            } else {
                this.objCounterTable.put(str, new Integer(1));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean createObjects(int i, int i2) {
        return createObjects(this.Ground.GetMap(i), i2);
    }

    public boolean createObjects(TMAPDEF tmapdef, int i) {
        int i2 = 0;
        while (this.curGlobObj < tmapdef.globalObjectCount) {
            try {
                if (i2 >= i && i > 0) {
                    return false;
                }
                TMAPOBJECT tmapobject = tmapdef.GlobalObjects[this.curGlobObj];
                for (int i3 = 0; i3 < tmapobject.GetDataCount(); i3++) {
                    if (tmapobject.GetDataType(i3) == 0 && tmapobject.GetDataName(i3).equals("itemDescriptor")) {
                        String string = new StringBuffer().append("/Objects/").append(tmapobject.GetDataValue(i3)).toString();
                        if (CreateObject2(tmapobject, statics.mapScript, string, false, null)) {
                            addDesc(string);
                            i2++;
                        } else {
                            tmapdef.RemoveObject(this.curGlobObj);
                            this.curGlobObj--;
                            if (statics.mapScript.getScriptSetting(string) == null) {
                                statics.alert(new StringBuffer().append(string).append(" for object named: ").append(tmapobject.name).append(" not found in script").toString());
                            }
                        }
                    }
                }
                this.curGlobObj++;
            } catch (Exception e) {
                e.printStackTrace();
                return true;
            }
        }
        while (this.curPatch < tmapdef.mapArea) {
            while (this.curPatchObj < tmapdef.patchList[this.curPatch].ObjCount) {
                if (i2 >= i && i > 0) {
                    return false;
                }
                i2++;
                TMAPOBJECT tmapobject2 = tmapdef.patchList[this.curPatch].ObjectList[this.curPatchObj];
                byte b = 1;
                if (this.i_objstatForLevel == this.currentLevel) {
                    int i4 = tmapobject2.Id;
                    byte[] bArr = this.bt_objectstatus;
                    if (bArr != null) {
                        int i5 = i4 / 7;
                        int i6 = i4 % 7;
                        if (bArr.length > i5) {
                            b = (bArr[i5] & ((byte) ((int) Math.pow(2.0d, (double) i6)))) > 0 ? (byte) -1 : (byte) 1;
                        }
                    }
                }
                if (b >= 0) {
                    for (int i7 = 0; i7 < tmapobject2.GetDataCount(); i7++) {
                        if (tmapobject2.GetDataType(i7) == 0 && tmapobject2.GetDataName(i7).equals("itemDescriptor")) {
                            String string2 = new StringBuffer().append("/Objects/").append(tmapobject2.GetDataValue(i7)).toString();
                            if (CreateObject2(tmapobject2, statics.mapScript, string2, true, tmapdef.patchList[this.curPatch].Position)) {
                                addDesc(string2);
                            } else {
                                tmapdef.patchList[this.curPatch].RemoveObject(this.curPatchObj);
                                this.curPatchObj--;
                                if (statics.mapScript.getScriptSetting(string2) == null) {
                                    statics.alert(new StringBuffer().append(string2).append(" for object named: ").append(tmapobject2.name).append(" not found in script").toString());
                                }
                            }
                        }
                    }
                } else {
                    tmapdef.patchList[this.curPatch].RemoveObject(this.curPatchObj);
                    this.curPatchObj--;
                }
                this.curPatchObj++;
            }
            this.curPatchObj = 0;
            this.curPatch++;
        }
        this.curPatchObj = 0;
        this.curPatch = 0;
        this.curGlobObj = 0;
        return true;
    }

    private final void checkUnlock() {
        this.i_GameVersion = 1;
        try {
            gameutils.setProduct("{02554DAA-470F-40BC-BF60-675C5BD9920F}", (int[]) null, this.Wt);
            Class clsLoadClass = gameutils.loadClass("Props7DA4B8D5CCE643EC8BB81BE6A0ECD8D6", "Props7DA4B8D5CCE643EC8BB81BE6A0ECD8D6");
            if (clsLoadClass != null) {
                this.i_GameVersion = 1;
            } else {
                clsLoadClass.newInstance();
                this.i_GameVersion = 1;
            }
        } catch (Error unused) {
            this.i_GameVersion = 1;
        } catch (Exception unused2) {
            this.i_GameVersion = 1;
        }
    }

    public game(WT wt, WTStage wTStage, WTCamera wTCamera) {
        this.i_GameVersion = 0;
        statics.parent = this;
        this.Wt = wt;
        this.bShowBayTips = true;
        this.iDetailLevel = 4;
        this.playerControl = true;
        this.iMaxGammaLevel = 40;
        this.iMinDetailLevel = 1;
        this.iMaxDetailLevel = 4;
        this.fResourceMultiplier = 1.0f;
        this.fNMEHitpointMultiplier = 1.0f;
        this.fNMEDamageMultiplier = 1.0f;
        this.fRespawnTimer = -1.0f;
        this.iLoadingState = 0;
        this.telePos = null;
        this.prevLevel = -1;
        this.currentLevel = -1;
        object.selfCounter = 0;
        this.paused = false;
        this.upgrading = false;
        this.setOffset = false;
        this.Camera = null;
        this.Ship = null;
        this.iDifficulty = 1;
        this.i_GameVersion = 0;
        this.sDeactivatedTriggersList = "";
        this.GAMESTATS = new int[36];
        createTable();
        this.scapeOffset = new XYZ_Vector();
        this.scapePos = new XYZ_Vector();
        this.gameEffectsList = new linkList();
        this.gameWeaponsList = new linkList();
        this.BSPList = new Vector();
        this.BSPList.ensureCapacity(20);
        this.sTriggersList = new Stack();
        this.vSolidCheckList = new Vector();
        this.objectsWithTrigLinks = new Vector(30, 20);
        this.miscVec = new XYZ_Vector();
        this.animPos = new XYZ_Vector();
        this.statistics = new cStatsManager();
        this.sounds = new cSoundManager();
        this.dsGameData = new DataStorage();
        this.objCounterTable = new Hashtable(20, 0.5f);
        this.Stage = wTStage;
        this.Stage.setUserData(new String("Stage"));
        this.gGlobalNonColl = this.Wt.createGroup();
        this.gGlobalNonColl.setName("gGlobalNonColl");
        this.Stage.addObject(this.gGlobalNonColl);
        this.gGlobalNonColl.setCollisionMask(0);
        if (this.Ground == null) {
            this.Ground = new scape(this.Wt, this.Stage);
        }
        if (this.Camera == null) {
            this.Camera = new camControl(1.0f, 20.0f, 1.0f, wTCamera);
        }
        this.assets = new assetManager(this.Wt);
        checkUnlock();
        try {
            int[] iArr = new int[4];
            Class clsLoadClass = null;
            try {
                clsLoadClass = gameutils.loadClass("cdarkfile.dat", "util.cDarkFile");
            } catch (Error unused) {
                this.i_GameVersion = 0;
            } catch (Exception unused2) {
                this.i_GameVersion = 0;
            }
            this.cdf_DarkFile = clsLoadClass.newInstance();
            this.mthd_sd = clsLoadClass.getMethod("SetData", new Object().getClass(), new Object().getClass());
            this.mthd_gd = clsLoadClass.getMethod("GetData", new Object().getClass());
            this.mthd_dd = clsLoadClass.getMethod("DeleteData", new Object().getClass());
        } catch (Exception e) {
            this.i_GameVersion = 0;
            e.printStackTrace();
        }
        loadPreferences();
        String str = "WildTangent Dark Orbit";
        switch (this.i_GameVersion) {
            case 0:
                str = "WildTangent Dark Orbit: Demo";
                break;
            case 1:
            case 2:
                str = "WildTangent Dark Orbit: Registered Version";
                break;
            case 3:
                str = "WildTangent Dark Orbit: Online Demo";
                break;
        }
        try {
            Main.host.eval(new StringBuffer().append("document.title=\"").append(str).append("\"").toString());
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    private String encode(int i, int i2) {
        String string = "";
        try {
            if (i >= Math.pow(64.0d, i2)) {
                while (i2 > 0) {
                    string = new StringBuffer().append(string).append(this.table[63]).toString();
                    i2--;
                }
            } else {
                while (i2 > 0) {
                    i2--;
                    string = new StringBuffer().append(string).append(this.table[(i >> (i2 * 6)) & 63]).toString();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return string;
    }

    public float getGammaPercent() {
        return (100.0f * this.iGammaLevel) / this.iMaxGammaLevel;
    }

    private void createTable() {
        this.table = new char[64];
        int i = 0;
        char c = 'a';
        while (c <= 'z') {
            this.table[i] = c;
            c = (char) (c + 1);
            i++;
        }
        char c2 = 'A';
        while (c2 <= 'Z') {
            this.table[i] = c2;
            c2 = (char) (c2 + 1);
            i++;
        }
        char c3 = '0';
        while (c3 <= '9') {
            this.table[i] = c3;
            c3 = (char) (c3 + 1);
            i++;
        }
        int i2 = i;
        int i3 = i + 1;
        this.table[i2] = '_';
        int i4 = i3 + 1;
        this.table[i3] = '-';
    }

    void deleteData(Object obj) {
        try {
            this.mthd_dd.invoke(this.cdf_DarkFile, obj);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void loadGame(int i) {
        loadGame(i, -1);
    }

    private void loadGame(int i, int i2) {
        byte[] bArr;
        if (this.Ship != null && i <= 25 && i >= 0) {
            if (this.dsGameData != null) {
                this.dsGameData.Decompress();
                this.dsGameData.clearAll();
            }
            String strNextToken = null;
            try {
                if (i <= 9) {
                    StringTokenizer stringTokenizer = new StringTokenizer(this.i_GameVersion == 1 ? (String) getData("DOSAVES") : statics.getCookie("DOSAVES"), "~", false);
                    while (stringTokenizer.hasMoreTokens()) {
                        strNextToken = stringTokenizer.nextToken();
                        if (strNextToken.startsWith(new StringBuffer().append("DOP").append(i).toString())) {
                            break;
                        } else {
                            strNextToken = null;
                        }
                    }
                } else {
                    switch (i) {
                        case 10:
                            strNextToken = new StringBuffer().append("DOPX:NEW   ne 1:1:0:601:501:401:101:0:0:0:201,10:0,0:0,0:101,201,202,209,210,401,402,501,502,601,801,802,000:000:000:0:0:200000:000:000:0:0,0,0,0,:0:").append(this.iDifficulty).append(":0:0:0:0:0:0:0:").toString();
                            break;
                        case cEquipPlacementStats.SHIELD /* 12 */:
                            if (i2 < 0 || statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i2).toString()) == null) {
                                return;
                            } else {
                                strNextToken = new StringBuffer().append("DOPXII:cheat:").append(i2).append(":0:601:501:401:101:0:0:0:201,10:203,20:209,5:101,201,202,209,210,401,402,501,502,601,801,802,000:000:000:0:0:200000:000:000:0:0,0,0,0,:0:").append(this.iDifficulty).append(":0:0:0:0:0:0:0:").toString();
                            }
                            break;
                        case 21:
                            strNextToken = "DOP0:sales1 |Awakenings:1:0:601:502:402:101:0:0:0:201,10:202,20:209,5:101,201,202,209,210,401,402,501,502,601,801,802,000:000:000:24:350:200000:000:000:0:0,0,0,0,:0:1:0:0:0:0:0:0:0:";
                            break;
                        case 22:
                            strNextToken = "DOP1:sales2 |Transitions:2:0:601:502:402:102:0:0:0:201,6:203,20:209,3:101,201,202,209,210,401,402,501,502,601,801,802,000:000:000:70:620:200000:000:000:0:0,0,0,0,:0:1:0:0:0:0:0:0:0:";
                            break;
                        case 23:
                            strNextToken = "DOP2:sales3 |null:4:196608:604:503:402:102:102:101:101:202,20:203,20:207,20:101,201,202,209,210,401,402,501,502,601,801,802,000:000:000:93:910:200000:000:0H00:0:0,0,0,0,:0:1:0:0:0:0:0:0:0:";
                            break;
                        case 24:
                            strNextToken = "DOP3:sales4 |ISR:3:196608:603:503:403:108:103:108:0:202,16:203,16:206,20:101,201,202,209,210,401,402,501,502,601,604,801,802,000:000:000:35:1023:200000:000:0Hj00:0:0,0,0,0,:0:1:0:0:0:0:0:0:0:";
                            break;
                        case 25:
                            strNextToken = "DOP4:sales5 |null:5:196608:602:504:404:102:108:103:102:202,20:207,20:209,20:101,201,202,209,210,401,402,501,502,601,604,801,802,000:000:000:120:2100:200000:000:0Hj00:0:0,0,0,0,:0:1:0:0:0:0:0:0:0:";
                            break;
                        default:
                            return;
                    }
                }
                if (strNextToken == null) {
                    return;
                }
                try {
                    Main.host.eval("start_product();");
                } catch (Exception e) {
                    e.printStackTrace();
                }
                StringTokenizer stringTokenizer2 = new StringTokenizer(strNextToken, ":", false);
                stringTokenizer2.nextToken();
                stringTokenizer2.nextToken();
                int token = readToken(stringTokenizer2);
                if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(token).toString()) != null) {
                    this.currentLevel = token;
                }
                this.Ship.inventoryFlags = readToken(stringTokenizer2);
                if (this.Ship.hull != null) {
                    this.Ship.hull.delete();
                    this.Ship.hull = null;
                }
                int token2 = readToken(stringTokenizer2);
                if (token2 > 600 && token2 < 700) {
                    this.Ship.hull = (I_Hull) statics.newItem(token2, true);
                    this.Ship.initResources(1.0f, 1.0f, 1.0f);
                }
                if (this.Ship.hull.itemId.id == 601) {
                    this.Ship.hull.h_numPriWeaps = 1;
                }
                if (this.Ship.engine != null) {
                    this.Ship.engine.delete();
                    this.Ship.engine = null;
                }
                int token3 = readToken(stringTokenizer2);
                if (token3 >= 500 && token3 < 600) {
                    this.Ship.engine = (I_Engine) statics.newItem(token3, true);
                }
                if (this.Ship.shield != null) {
                    this.Ship.shield.delete();
                    this.Ship.shield = null;
                }
                int token4 = readToken(stringTokenizer2);
                if (token4 >= 400 && token4 < 500) {
                    this.Ship.shield = (I_Shield) statics.newItem(token4, true);
                }
                int i3 = 0;
                do {
                    this.Ship.visIDs[i3] = -1;
                    if (this.Ship.primaryWeapon[i3] != null) {
                        this.Ship.primaryWeapon[i3].delete();
                        this.Ship.primaryWeapon[i3] = null;
                    }
                    int token5 = readToken(stringTokenizer2);
                    if (token5 > 100 && token5 < 200) {
                        this.Ship.primaryWeapon[i3] = (I_Weapon) statics.newItem(token5, true);
                    }
                    i3++;
                } while (i3 < 4);
                int i4 = 0;
                do {
                    if (this.Ship.secondaryWeapons[i4] != null) {
                        this.Ship.secondaryWeapons[i4].delete();
                        this.Ship.secondaryWeapons[i4] = null;
                    }
                    StringTokenizer stringTokenizer3 = new StringTokenizer(stringTokenizer2.nextToken(), ",", false);
                    int token6 = readToken(stringTokenizer3);
                    if (token6 > 200 && token6 < 300) {
                        this.Ship.secondaryWeapons[i4] = (I_Weapon) statics.newItem(token6, true);
                    }
                    int token7 = readToken(stringTokenizer3);
                    if (token7 > 0 && this.Ship.secondaryWeapons[i4] != null) {
                        this.Ship.secondaryWeapons[i4].itemId.ammo = token7;
                    }
                    i4++;
                } while (i4 < 3);
                this.Ship.SelectFirstSecondaryWeap();
                this.Ship.unlockedItems.removeAllElements();
                StringTokenizer stringTokenizer4 = new StringTokenizer(stringTokenizer2.nextToken(), ",", false);
                while (stringTokenizer4.hasMoreTokens()) {
                    int token8 = readToken(stringTokenizer4);
                    if (token8 > 100) {
                        this.Ship.unLockItem(token8);
                    }
                }
                this.Ship.invList.delete();
                StringTokenizer stringTokenizer5 = new StringTokenizer(stringTokenizer2.nextToken(), ",", false);
                while (stringTokenizer5.hasMoreTokens()) {
                    this.Ship.invList.add(statics.newItem(readToken(stringTokenizer5), true));
                }
                StringTokenizer stringTokenizer6 = new StringTokenizer(stringTokenizer2.nextToken(), ",", false);
                while (stringTokenizer6.hasMoreTokens()) {
                    StringTokenizer stringTokenizer7 = new StringTokenizer(stringTokenizer6.nextToken(), ".", false);
                    int token9 = readToken(stringTokenizer7);
                    if (token9 <= 200 || token9 >= 300) {
                        readToken(stringTokenizer7);
                    } else {
                        Item itemNewItem = statics.newItem(token9, true);
                        itemNewItem.itemId.ammo = readToken(stringTokenizer7);
                        this.Ship.invList.add(itemNewItem);
                    }
                }
                this.Ship.hull.h_resources = readToken(stringTokenizer2);
                this.Ship.stashLevel = readToken(stringTokenizer2);
                this.Ship.stashCapacity = readToken(stringTokenizer2);
                this.sTriggerReLinks = null;
                if (stringTokenizer2.hasMoreTokens()) {
                    this.sTriggerReLinks = stringTokenizer2.nextToken();
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    this.sDeactivatedTriggersList = stringTokenizer2.nextToken();
                } else {
                    this.sDeactivatedTriggersList = "";
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    stringTokenizer2.nextToken();
                }
                for (int i5 = 0; i5 < this.Ship.equipment.length; i5++) {
                    if (this.Ship.equipment[i5] != null) {
                        this.Ship.equipment[i5].delete();
                    }
                    this.Ship.equipment[i5] = null;
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    StringTokenizer stringTokenizer8 = new StringTokenizer(stringTokenizer2.nextToken(), ",", false);
                    int i6 = 0;
                    while (stringTokenizer8.hasMoreTokens()) {
                        try {
                            int i7 = i6;
                            i6++;
                            this.Ship.equipment[i7] = (I_Equip) statics.newItem(Integer.parseInt(stringTokenizer8.nextToken()), true);
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                    }
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    String strNextToken2 = stringTokenizer2.nextToken();
                    int iIndexOf = strNextToken2.indexOf(",");
                    try {
                        if (iIndexOf > 0) {
                            this.i_objstatForLevel = Integer.parseInt(strNextToken2.substring(0, iIndexOf));
                            this.bt_objectstatus = statics.stringToBytes(strNextToken2.substring(iIndexOf + 1));
                        } else {
                            this.i_objstatForLevel = 0;
                            this.bt_objectstatus = null;
                        }
                    } catch (Exception e3) {
                        e3.printStackTrace();
                    }
                } else {
                    this.i_objstatForLevel = 0;
                    this.bt_objectstatus = null;
                }
                if (stringTokenizer2.hasMoreTokens()) {
                    this.iDifficulty = readToken(stringTokenizer2);
                } else {
                    this.iDifficulty = 1;
                }
                this.St_BonkerKills = Math.max(0, readToken(stringTokenizer2));
                this.St_HiderKills = Math.max(0, readToken(stringTokenizer2));
                this.St_FighterKills = Math.max(0, readToken(stringTokenizer2));
                this.St_TurretKills = Math.max(0, readToken(stringTokenizer2));
                this.St_Deaths = Math.max(0, readToken(stringTokenizer2));
                this.St_Cash = stringTokenizer2.hasMoreTokens() ? Float.valueOf(stringTokenizer2.nextToken()).floatValue() : 0.0f;
                this.St_Time = stringTokenizer2.hasMoreTokens() ? Long.parseLong(stringTokenizer2.nextToken()) : 0L;
                this.bt_map = null;
                this.i_mapForLevel = -1;
                if (i < 9) {
                    this.i_mapForLevel = -1;
                    if (this.i_GameVersion == 1 && (bArr = (byte[]) getData(new StringBuffer().append("MAP").append(i).toString())) != null) {
                        this.i_mapForLevel = bArr[0];
                        this.bt_map = new byte[bArr.length - 1];
                        System.arraycopy(bArr, 1, this.bt_map, 0, this.bt_map.length);
                    }
                }
                if (this.Camera != null && this.Camera.shipHud != null) {
                    this.Camera.shipHud.setHudDisplays(this.Ship.hull.itemId.id - 600, this.Ship.shield.itemId.id - 400, this.Ship.engine.itemId.id - 500);
                    this.Ship.setVisibleEquipment();
                    int i8 = 0;
                    do {
                        try {
                            if (this.Ship.secondaryWeapons[i8] != null) {
                                this.Camera.shipHud.setSecondaryWeaponCount(i8, this.Ship.secondaryWeapons[i8].itemId.ammo);
                            } else {
                                this.Camera.shipHud.setSecondaryWeaponCount(i8, 0);
                            }
                        } catch (Exception e4) {
                            e4.printStackTrace();
                        }
                        i8++;
                    } while (i8 < 3);
                    this.Camera.shipHud.setSecondaryWeaponIcon(this.Ship.secondaryWeapons[this.Ship.currentSWeap]);
                    this.Camera.shipHud.setPrimaryWeaponIcons(this.Ship.primaryWeapon);
                }
                LoadLevel(this.currentLevel);
            } catch (Exception e5) {
                e5.printStackTrace();
            }
        }
    }

    private int readToken(StringTokenizer stringTokenizer) {
        try {
            if (stringTokenizer.hasMoreTokens()) {
                return Integer.parseInt(stringTokenizer.nextToken());
            }
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    private void reLinkTeleporters(String str) {
        if (str == null) {
            return;
        }
        try {
            StringTokenizer stringTokenizer = new StringTokenizer(str, ",", false);
            if (stringTokenizer != null) {
                while (stringTokenizer.hasMoreTokens()) {
                    String strNextToken = null;
                    String strNextToken2 = null;
                    Trigger trigger = null;
                    Trigger trigger2 = null;
                    StringTokenizer stringTokenizer2 = new StringTokenizer(stringTokenizer.nextToken(), ".", false);
                    if (stringTokenizer2.hasMoreTokens()) {
                        strNextToken = stringTokenizer2.nextToken();
                    }
                    if (stringTokenizer2.hasMoreTokens()) {
                        strNextToken2 = stringTokenizer2.nextToken();
                    }
                    if (strNextToken != null && strNextToken2 != null) {
                        this.i = 0;
                        while (this.i < statics.amap.GlobalObjects.length - 1 && (trigger == null || trigger2 == null)) {
                            if (statics.amap.GlobalObjects[this.i] != null && (statics.amap.GlobalObjects[this.i].objRef instanceof Trigger)) {
                                Trigger trigger3 = (Trigger) statics.amap.GlobalObjects[this.i].objRef;
                                if (trigger3.triggerAction == trigger3.ta_teleportEnd && trigger3.msgString.toLowerCase().equals(strNextToken)) {
                                    trigger = trigger3;
                                }
                                if (trigger3.triggerAction == trigger3.ta_teleportStart && trigger3.msgString.toLowerCase().equals(strNextToken2)) {
                                    trigger2 = trigger3;
                                }
                            }
                            this.i++;
                        }
                        this.i = 0;
                        while (this.i < statics.amap.mapArea && (trigger == null || trigger2 == null)) {
                            this.tPatch = statics.amap.patchList[this.i];
                            this.j = 0;
                            while (this.j < this.tPatch.ObjCount) {
                                if (this.tPatch.ObjectList[this.j] != null && (this.tPatch.ObjectList[this.j].objRef instanceof Trigger)) {
                                    Trigger trigger4 = (Trigger) this.tPatch.ObjectList[this.j].objRef;
                                    if (trigger4.triggerAction == trigger4.ta_teleportEnd && trigger4.msgString.toLowerCase().equals(strNextToken)) {
                                        trigger = trigger4;
                                    }
                                    if (trigger4.triggerAction == trigger4.ta_teleportStart && trigger4.msgString.toLowerCase().equals(strNextToken2)) {
                                        trigger2 = trigger4;
                                    }
                                }
                                this.j++;
                            }
                            this.i++;
                        }
                        if (trigger != null && trigger2 != null) {
                            this.Camera.shipHud.exposeMapArea(trigger2.position.x, trigger2.position.z);
                            this.Camera.shipHud.exposeMapArea(trigger.position.x, trigger.position.z);
                            trigger.triggerAction = trigger.ta_teleportStart;
                            trigger.target = trigger2;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private int decode(String str, int i, int i2) {
        int i3 = 0;
        try {
            int iDecode = 0;
            int iDecode2 = 0;
            int iDecode3 = 0;
            int iDecode4 = 0;
            int i4 = i2 - 1;
            if (i4 >= i) {
                i4--;
                iDecode = decode(str.charAt(i4));
            }
            if (i4 >= i) {
                int i5 = i4;
                i4--;
                iDecode2 = decode(str.charAt(i5));
            }
            if (i4 >= i) {
                int i6 = i4;
                i4--;
                iDecode3 = decode(str.charAt(i6));
            }
            if (i4 >= i) {
                int i7 = i4;
                int i8 = i4 - 1;
                iDecode4 = decode(str.charAt(i7));
            }
            i3 = (iDecode4 << 24) | (iDecode3 << 16) | (iDecode2 << 8) | iDecode;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return i3;
    }

    private static int decode(char c) {
        if (c >= 'a' && c <= 'z') {
            return c - 'a';
        }
        if (c >= 'A' && c <= 'Z') {
            return (c - 'A') + 26;
        }
        if (c >= '0' && c <= '9') {
            return (c - '0') + 52;
        }
        if (c == '_') {
            return 62;
        }
        return c == '-' ? 63 : -1;
    }

    public void setGamma(int i) {
        try {
            this.iGammaLevel = MathMethods.Clamp(i, 0, this.iMaxGammaLevel);
            if (this.iGammaLevel > 0) {
                if (this.ltGamma == null) {
                    this.ltGamma = this.Wt.createLight(0);
                }
                this.Stage.addObject(this.ltGamma);
                this.ltGamma.setColor(this.iGammaLevel, this.iGammaLevel, this.iGammaLevel);
                return;
            }
            if (this.ltGamma != null) {
                this.Stage.removeObject(this.ltGamma);
                this.ltGamma = null;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public int getGamma() {
        return this.iGammaLevel;
    }

    public void SetCursorPos(int i, int i2) {
        if (this.cursorDrop == null) {
            return;
        }
        if (this.cursorWidth2 == 0 && this.cursorBitmap.isLoaded()) {
            this.cursorWidth2 = this.cursorBitmap.getWidth() / 2;
            this.cursorHeight2 = this.cursorBitmap.getHeight() / 2;
        }
        this.cursorDrop.setVisible(true);
        this.cursorDrop.setPosition(i - this.cursorWidth2, i2 - this.cursorHeight2);
        this.cursorDrop.bringToFront();
    }

    public void savePreferences() {
        if (this.i_GameVersion == 1) {
            setData("DODETAIL", new StringBuffer().append("").append(this.iDetailLevel).append(":").append(this.iGammaLevel).append(":").append(this.sounds.soundEnabled ? "1" : "0").append(":").append(this.bShowBayTips ? "1" : "0").append(":0:").append(statics.bAutoSwitchSec ? "1" : "0").toString());
        } else {
            statics.setCookie("DODETAIL", new StringBuffer().append("").append(this.iDetailLevel).append(":").append(this.iGammaLevel).append(":").append(this.sounds.soundEnabled ? "1" : "0").append(":").append(this.bShowBayTips ? "1" : "0").append(":0:").append(statics.bAutoSwitchSec ? "1" : "0").toString());
        }
    }

    final void saveStats() {
        try {
            String stats = readStats();
            if (this.i_GameVersion == 1) {
                Main.host.eval(new StringBuffer().append("saveStats( \"").append("Dark Orbit 1.8.27.1").append(" FULL\", \"").append(stats).append("\" );").toString());
            } else {
                Main.host.eval(new StringBuffer().append("saveStats( \"").append("Dark Orbit 1.8.27.1").append("\", \"").append(stats).append("\" );").toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final int getGameVersion() {
        return this.i_GameVersion;
    }

    public String getGameName(int i) {
        if (i > 9 || i < 0) {
            return null;
        }
        try {
            String cookie = this.i_GameVersion == 1 ? (String) getData("DOSAVES") : statics.getCookie("DOSAVES");
            if (cookie == null) {
                return null;
            }
            StringTokenizer stringTokenizer = new StringTokenizer(cookie, "~", false);
            String strNextToken = null;
            while (stringTokenizer.hasMoreTokens()) {
                strNextToken = stringTokenizer.nextToken();
                if (strNextToken.startsWith(new StringBuffer().append("DOP").append(i).toString())) {
                    break;
                }
                strNextToken = null;
            }
            if (strNextToken == null) {
                return null;
            }
            StringTokenizer stringTokenizer2 = new StringTokenizer(strNextToken, ":", false);
            if (!stringTokenizer2.hasMoreTokens()) {
                return null;
            }
            stringTokenizer2.nextToken();
            return stringTokenizer2.nextToken();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
