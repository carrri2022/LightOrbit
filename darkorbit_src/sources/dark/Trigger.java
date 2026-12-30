package dark;

import java.util.Enumeration;
import java.util.Vector;
import pStats.cEquipPlacementStats;
import terrain.TMAPOBJECT;
import terrain.TMAPPATCH;
import util.VEC3D;
import util.XYZ_Vector;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.WTGroup;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/Trigger.class */
public class Trigger extends object implements WTConstants {
    public int triggerAction;
    public final int ta_destroy = 1;
    public final int ta_create = 2;
    public final int ta_lightup = 3;
    public final int ta_lightdown = 4;
    public final int ta_lightswitch = 5;
    public final int ta_dooropen = 6;
    public final int ta_doorclose = 7;
    public final int ta_doorswitch = 8;
    public final int ta_endLevel = 9;
    public final int ta_briefing = 10;
    public final int ta_bindSpawn = 11;
    public final int ta_teleportStart = 12;
    public final int ta_teleportEnd = 13;
    public final int ta_playActorAnim = 14;
    public final int ta_unlockItem = 15;
    public final int ta_uberTrigger = 16;
    public final int ta_giveFlags = 17;
    public final int ta_playSound = 18;
    public final int ta_disableTrigGroup = 19;
    public final int ta_setCamera = 20;
    public final int ta_expSetup = 21;
    public final int ta_explosions = 22;
    public final int ta_giveItem = 23;
    public final int ta_scriptedSeq = 24;
    public final int ta_playMusic = 25;
    float activationRange;
    int requiredFlags;
    int excludedFlags;
    int givenFlags;
    object target;
    Vector uberTargets;
    int miscInt;
    int uberLink;
    boolean useOnce;
    boolean bDestroyTeleportTarget;
    boolean shootable;
    public XYZ_Vector miscVec;
    public XYZ_Vector miscVec2;
    public boolean isDoorClosed;
    float msgTime;
    float miscFloat2;
    float miscFloat3;
    boolean loopAction;
    boolean pressed;
    boolean initialized;
    String msgString;
    String sSoundHeader;
    float reshootDelay;
    private int iMiscInt;
    private VEC3D screenCoords;
    private fx_hpBar hpBar;
    private float fBarTime;
    private float fBarOffset;
    private float fMaxHp;

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:180:0x0a3b A[Catch: Exception -> 0x0a54, FALL_THROUGH, TryCatch #2 {Exception -> 0x0a54, blocks: (B:2:0x0000, B:4:0x0011, B:6:0x001c, B:7:0x0037, B:8:0x00a8, B:10:0x00af, B:12:0x00b9, B:15:0x0103, B:13:0x00dc, B:14:0x00f9, B:16:0x010b, B:17:0x011d, B:19:0x0127, B:21:0x0139, B:22:0x014a, B:24:0x0154, B:26:0x0166, B:27:0x0177, B:29:0x0181, B:31:0x0192, B:32:0x01a3, B:34:0x01ad, B:36:0x01b4, B:37:0x01c2, B:38:0x01d0, B:40:0x01da, B:42:0x01e1, B:43:0x01ef, B:44:0x01fd, B:46:0x0207, B:48:0x020e, B:49:0x021c, B:50:0x0229, B:52:0x0233, B:54:0x023c, B:56:0x0246, B:58:0x0265, B:60:0x026c, B:61:0x027c, B:63:0x0283, B:65:0x02a4, B:68:0x02b9, B:70:0x02ef, B:71:0x0383, B:72:0x0398, B:74:0x039f, B:75:0x03b2, B:69:0x02d4, B:67:0x02b5, B:76:0x03fb, B:78:0x0402, B:80:0x040e, B:82:0x0425, B:83:0x0436, B:84:0x0449, B:86:0x0450, B:88:0x0457, B:90:0x0482, B:91:0x04a7, B:92:0x04e3, B:94:0x054f, B:96:0x0615, B:97:0x063a, B:99:0x064d, B:101:0x0663, B:102:0x066d, B:104:0x0676, B:105:0x0683, B:107:0x068d, B:111:0x06ad, B:112:0x06b5, B:113:0x06d0, B:115:0x06d7, B:122:0x070c, B:116:0x06e4, B:118:0x06f5, B:121:0x0708, B:120:0x06fc, B:125:0x0718, B:126:0x073c, B:128:0x0743, B:129:0x0758, B:131:0x075f, B:133:0x0769, B:135:0x07a5, B:134:0x077b, B:136:0x07b2, B:138:0x07d4, B:139:0x07dc, B:140:0x07ec, B:141:0x087d, B:143:0x0888, B:145:0x0898, B:147:0x08a1, B:149:0x08a9, B:151:0x08c6, B:153:0x08cd, B:155:0x08e6, B:154:0x08db, B:150:0x08bb, B:156:0x0907, B:157:0x0916, B:158:0x0920, B:159:0x0934, B:166:0x097e, B:160:0x0950, B:162:0x095f, B:164:0x0978, B:165:0x097b, B:170:0x0995, B:172:0x09a4, B:175:0x09be, B:177:0x09df, B:178:0x0a25, B:179:0x0a2e, B:180:0x0a3b, B:182:0x0a42, B:184:0x0a49, B:174:0x09b6), top: B:193:0x0000, inners: #0, #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:182:0x0a42 A[Catch: Exception -> 0x0a54, TryCatch #2 {Exception -> 0x0a54, blocks: (B:2:0x0000, B:4:0x0011, B:6:0x001c, B:7:0x0037, B:8:0x00a8, B:10:0x00af, B:12:0x00b9, B:15:0x0103, B:13:0x00dc, B:14:0x00f9, B:16:0x010b, B:17:0x011d, B:19:0x0127, B:21:0x0139, B:22:0x014a, B:24:0x0154, B:26:0x0166, B:27:0x0177, B:29:0x0181, B:31:0x0192, B:32:0x01a3, B:34:0x01ad, B:36:0x01b4, B:37:0x01c2, B:38:0x01d0, B:40:0x01da, B:42:0x01e1, B:43:0x01ef, B:44:0x01fd, B:46:0x0207, B:48:0x020e, B:49:0x021c, B:50:0x0229, B:52:0x0233, B:54:0x023c, B:56:0x0246, B:58:0x0265, B:60:0x026c, B:61:0x027c, B:63:0x0283, B:65:0x02a4, B:68:0x02b9, B:70:0x02ef, B:71:0x0383, B:72:0x0398, B:74:0x039f, B:75:0x03b2, B:69:0x02d4, B:67:0x02b5, B:76:0x03fb, B:78:0x0402, B:80:0x040e, B:82:0x0425, B:83:0x0436, B:84:0x0449, B:86:0x0450, B:88:0x0457, B:90:0x0482, B:91:0x04a7, B:92:0x04e3, B:94:0x054f, B:96:0x0615, B:97:0x063a, B:99:0x064d, B:101:0x0663, B:102:0x066d, B:104:0x0676, B:105:0x0683, B:107:0x068d, B:111:0x06ad, B:112:0x06b5, B:113:0x06d0, B:115:0x06d7, B:122:0x070c, B:116:0x06e4, B:118:0x06f5, B:121:0x0708, B:120:0x06fc, B:125:0x0718, B:126:0x073c, B:128:0x0743, B:129:0x0758, B:131:0x075f, B:133:0x0769, B:135:0x07a5, B:134:0x077b, B:136:0x07b2, B:138:0x07d4, B:139:0x07dc, B:140:0x07ec, B:141:0x087d, B:143:0x0888, B:145:0x0898, B:147:0x08a1, B:149:0x08a9, B:151:0x08c6, B:153:0x08cd, B:155:0x08e6, B:154:0x08db, B:150:0x08bb, B:156:0x0907, B:157:0x0916, B:158:0x0920, B:159:0x0934, B:166:0x097e, B:160:0x0950, B:162:0x095f, B:164:0x0978, B:165:0x097b, B:170:0x0995, B:172:0x09a4, B:175:0x09be, B:177:0x09df, B:178:0x0a25, B:179:0x0a2e, B:180:0x0a3b, B:182:0x0a42, B:184:0x0a49, B:174:0x09b6), top: B:193:0x0000, inners: #0, #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private void doAction() {
        /*
            Method dump skipped, instruction units count: 2650
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: dark.Trigger.doAction():void");
    }

    public String printTrigger() {
        return new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(new StringBuffer().append(" ").append(this.name).toString()).append(" position: ").append(this.position.printValues()).toString()).append(" triggerAction: ").append(this.triggerAction).toString()).append(" activationRange: ").append(this.activationRange).toString()).append(" requiredFlags: ").append(this.requiredFlags).toString()).append(" trigLink: ").append(this.trigLink).toString()).append(" uberLink: ").append(this.uberLink).toString()).append(" useOnce: ").append(this.useOnce).toString()).append(" shootable: ").append(this.shootable).toString()).append(" hp: ").append(this.hp).toString()).append(" isDoorClosed: ").append(this.isDoorClosed).toString()).append(" miscInt: ").append(this.miscInt).toString()).append(" miscVec: ").append(this.miscVec.printValues()).toString()).append(" miscVec2: ").append(this.miscVec2.printValues()).toString()).append(" msgTime: ").append(this.msgTime).toString()).append(" miscFloat2: ").append(this.miscFloat2).toString()).append(" miscFloat3: ").append(this.miscFloat3).toString()).append(" msgString: ").append(this.msgString).toString()).append(" sSoundHeader: ").append(this.sSoundHeader).toString();
    }

    private boolean findUberTargets(int i) {
        if (i == 0) {
            return false;
        }
        this.uberTargets = new Vector();
        Enumeration enumerationElements = statics.parent.objectsWithTrigLinks.elements();
        while (enumerationElements.hasMoreElements()) {
            this.tData = enumerationElements.nextElement();
            if (this.tData instanceof Trigger) {
                Trigger trigger = (Trigger) this.tData;
                if (trigger.uberLink == i && trigger.triggerAction != 16 && trigger != this) {
                    this.uberTargets.addElement(trigger);
                }
            }
        }
        this.tData = null;
        return !this.uberTargets.isEmpty();
    }

    public Trigger(XYZ_Vector xYZ_Vector) {
        super(xYZ_Vector);
        this.ta_destroy = 1;
        this.ta_create = 2;
        this.ta_lightup = 3;
        this.ta_lightdown = 4;
        this.ta_lightswitch = 5;
        this.ta_dooropen = 6;
        this.ta_doorclose = 7;
        this.ta_doorswitch = 8;
        this.ta_endLevel = 9;
        this.ta_briefing = 10;
        this.ta_bindSpawn = 11;
        this.ta_teleportStart = 12;
        this.ta_teleportEnd = 13;
        this.ta_playActorAnim = 14;
        this.ta_unlockItem = 15;
        this.ta_uberTrigger = 16;
        this.ta_giveFlags = 17;
        this.ta_playSound = 18;
        this.ta_disableTrigGroup = 19;
        this.ta_setCamera = 20;
        this.ta_expSetup = 21;
        this.ta_explosions = 22;
        this.ta_giveItem = 23;
        this.ta_scriptedSeq = 24;
        this.ta_playMusic = 25;
        this.loopAction = false;
        this.pressed = false;
        this.initialized = false;
        this.screenCoords = new VEC3D();
        this.fBarOffset = statics.screenY / 24;
        this.name = "Trigger";
        this.pressed = false;
        this.initialized = false;
        this.loopAction = false;
        this.msgTime = 2.5f;
        this.msgString = "";
        this.useOnce = false;
        this.isDoorClosed = true;
        this.shootable = false;
        this.miscVec = new XYZ_Vector();
        this.miscVec2 = new XYZ_Vector();
        this.uberLink = -1;
        this.collisionCheckMask = 0;
        this.collisionCheckType = 0;
        this.collisionMask = 0;
    }

    public Trigger(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.ta_destroy = 1;
        this.ta_create = 2;
        this.ta_lightup = 3;
        this.ta_lightdown = 4;
        this.ta_lightswitch = 5;
        this.ta_dooropen = 6;
        this.ta_doorclose = 7;
        this.ta_doorswitch = 8;
        this.ta_endLevel = 9;
        this.ta_briefing = 10;
        this.ta_bindSpawn = 11;
        this.ta_teleportStart = 12;
        this.ta_teleportEnd = 13;
        this.ta_playActorAnim = 14;
        this.ta_unlockItem = 15;
        this.ta_uberTrigger = 16;
        this.ta_giveFlags = 17;
        this.ta_playSound = 18;
        this.ta_disableTrigGroup = 19;
        this.ta_setCamera = 20;
        this.ta_expSetup = 21;
        this.ta_explosions = 22;
        this.ta_giveItem = 23;
        this.ta_scriptedSeq = 24;
        this.ta_playMusic = 25;
        this.loopAction = false;
        this.pressed = false;
        this.initialized = false;
        this.bUseGroup = false;
        this.collisionMask = 2;
        if (this.container == null) {
            this.container = statics.parent.Wt.createGroup();
        }
        this.container.setName("shootable trigger objGroup");
        this.container.setCollisionMask(this.collisionMask);
        this.collisionCheckMask = 0;
        this.collisionCheckType = 2;
        this.mobile = false;
        this.name = "Switch";
        this.pressed = false;
        this.initialized = false;
        this.msgTime = 2.5f;
        this.msgString = "";
        this.useOnce = false;
        this.isDoorClosed = true;
        this.shootable = true;
        this.reshootDelay = 0.0f;
        this.miscVec = new XYZ_Vector();
        this.miscVec2 = new XYZ_Vector();
        this.uberLink = -1;
        this.screenCoords = new VEC3D();
    }

    private void setTrigger() {
        try {
            boolean z = false;
            switch (this.triggerAction) {
                case 1:
                case 3:
                case 4:
                case 5:
                case cEquipPlacementStats.SHIELD /* 12 */:
                case cEquipPlacementStats.ARRSIZE /* 14 */:
                    z = true;
                    break;
                case 6:
                case 7:
                case 8:
                    if (this.msgString.length() > 0 && !this.msgString.equals("hi") && this.trigLink != 0) {
                        if (findTargetBSPObject(this.trigLink, this.msgString)) {
                            return;
                        }
                        this.target = null;
                        return;
                    }
                    z = true;
                    break;
                    break;
                case 9:
                    if (!findTargetBSPObject(this.trigLink, null)) {
                        this.target = null;
                    }
                    break;
                case 10:
                    if (this.msgString != null) {
                        this.msgString = statics.messageScript.getScriptSetting(new StringBuffer().append("/").append(this.msgString).toString());
                    }
                    break;
                case 16:
                    findUberTargets(this.uberLink);
                    return;
            }
            if (this.trigLink == 0 || !z) {
                return;
            }
            if (!findTargetObject(this.trigLink)) {
                this.target = null;
                return;
            }
            if ((this.triggerAction == 7 || this.triggerAction == 6 || this.triggerAction == 8) && (this.target instanceof SlidingDoor)) {
                ((SlidingDoor) this.target).initDoor(this.miscVec, this.isDoorClosed);
                ((SlidingDoor) this.target).setVelocity(this.msgTime);
                if (this.miscFloat2 != 0.0f) {
                    ((SlidingDoor) this.target).setupRotations(this.miscVec2, this.miscFloat2, this.target.heading);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // dark.object
    public void update() {
        try {
            if ((statics.parent.Ship.inventoryFlags & this.excludedFlags) > 0) {
                this.deleteMe = true;
                this.killme = true;
                return;
            }
            if (this.loopAction) {
                doAction();
                return;
            }
            if (this.initialized) {
                if (this.shootable) {
                    showHpBar();
                    if (this.reshootDelay > 0.0f) {
                        this.reshootDelay -= statics.timingTick;
                    }
                    if (this.isPositioned) {
                        return;
                    }
                    this.isPositioned = true;
                    this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
                    this.container.setAbsoluteOrientation(0.0f, 1.0f, 0.0f, this.heading);
                    return;
                }
                if (this.reshootDelay > 0.0f) {
                    this.reshootDelay -= statics.timingTick;
                    return;
                }
                if (this.triggerAction == 17 || (statics.parent.Ship.inventoryFlags & this.requiredFlags) >= this.requiredFlags) {
                    if (this.activationRange < 0.0f || (this.activationRange != 0.0f && MathMethods.SquaredDistanceBetweenXZ(statics.parent.Ship.position, this.position) >= this.activationRange * this.activationRange)) {
                        this.pressed = false;
                        return;
                    } else {
                        if (this.pressed) {
                            return;
                        }
                        this.pressed = true;
                        doAction();
                        return;
                    }
                }
                return;
            }
            if (this.triggerAction == 10 && this.useOnce && !statics.parent.getTriggerGroupStatus(this.name.substring(0, 1))) {
                this.deleteMe = true;
                this.killme = true;
                this.updateable = false;
                return;
            }
            try {
                if (this.triggerAction == 9 && ((int) this.msgTime) == 2) {
                    statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting("/Sounds/Effects/telering"));
                    statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting("/Sounds/Effects/telehum"));
                    statics.parent.sounds.loadSound(statics.darkScript.getScriptSetting("/Sounds/Effects/telepop"));
                }
                setTrigger();
                if (this.triggerAction == 12 || this.triggerAction == 13) {
                    this.sSoundHeader = "/Sounds/Effects/teleport";
                }
                if (this.sSoundHeader != null) {
                    if (this.sSoundHeader.equals("/")) {
                        this.sSoundHeader = null;
                    } else {
                        try {
                            this.sSoundHeader = statics.darkScript.getScriptSetting(this.sSoundHeader);
                            if (this.sSoundHeader != null && this.sSoundHeader.endsWith(".wwv")) {
                                statics.parent.sounds.loadSound(this.sSoundHeader);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
                this.initialized = true;
            } catch (Exception e2) {
                e2.printStackTrace();
                this.deleteMe = true;
                this.killme = true;
            }
            if (!this.shootable || this.container == null) {
                return;
            }
            this.container.setVisible(false);
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    @Override // dark.object, terrain.TVISIBLECALLBACK
    public void ChangeVisibleState(TMAPPATCH tmappatch, TMAPOBJECT tmapobject, int i) {
        super.ChangeVisibleState(tmappatch, tmapobject, i);
        if (i == 0 || i == 2) {
            if (this.hpBar != null) {
                this.hpBar.release();
            }
            this.hpBar = null;
        }
    }

    private boolean findTargetBSPObject(int i, String str) {
        try {
            int size = statics.parent.BSPList.size();
            for (int i2 = 0; i2 < size; i2++) {
                decoration decorationVar = (decoration) statics.parent.BSPList.elementAt(i2);
                if (decorationVar.trigLink == this.trigLink) {
                    if (str == null) {
                        this.target = decorationVar;
                        return true;
                    }
                    WTGroup objectByName = decorationVar.container.getObjectByName(str);
                    if (objectByName == null) {
                        statics.alert(new StringBuffer().append(this.name).append(" could not find ").append(str).append(" in ").append(decorationVar.name).toString());
                        return false;
                    }
                    if (objectByName.getUserData() instanceof SlidingDoor) {
                        this.target = (SlidingDoor) objectByName.getUserData();
                        return true;
                    }
                    this.target = new SlidingDoor(objectByName, this.miscVec, this.isDoorClosed);
                    ((SlidingDoor) this.target).setVelocity(this.msgTime);
                    if (this.miscFloat2 != 0.0f) {
                        ((SlidingDoor) this.target).setupRotations(this.miscVec2, this.miscFloat2, decorationVar.heading);
                    }
                    if (decorationVar.triggersList == null) {
                        decorationVar.triggersList = new linkList();
                    }
                    decorationVar.triggersList.add(this.target);
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    void showHpBar() {
        if (this.fBarTime > 0.0f) {
            this.fBarTime -= statics.timingTick;
            statics.parent.Camera.worldToScreen(this.position, this.screenCoords);
            if (this.screenCoords.x > 0.0f && this.screenCoords.x < statics.screenX && this.screenCoords.y > 0.0f && this.screenCoords.y < statics.screenY) {
                if (this.hpBar == null) {
                    this.hpBar = statics.parent.common.getHpBar();
                }
                this.hpBar.setPosition(this.screenCoords.x, this.screenCoords.y - this.fBarOffset, true, true);
                this.hpBar.setPercent(this.hp / this.fMaxHp);
                return;
            }
        }
        if (this.hpBar != null) {
            this.hpBar.release();
            this.hpBar = null;
        }
    }

    @Override // dark.object
    public void delete() {
        if (this.uberTargets != null) {
            this.uberTargets.removeAllElements();
        }
        this.uberTargets = null;
        this.target = null;
        this.triggerAction = -1;
        this.activationRange = -1.0f;
        this.shootable = false;
        this.useOnce = false;
        this.msgString = "";
        this.initialized = false;
        if (this.hpBar != null) {
            this.hpBar.release();
        }
        this.hpBar = null;
        super.delete();
    }

    @Override // dark.object
    public void hitFor(float f) {
        if (this.shootable) {
            if ((statics.parent.Ship.inventoryFlags & this.excludedFlags) > 0) {
                this.deleteMe = true;
                this.killme = true;
                return;
            }
            if ((statics.parent.Ship.inventoryFlags & this.requiredFlags) >= this.requiredFlags) {
                if (this.hp > 0.0f) {
                    if (this.fMaxHp == 0.0f) {
                        this.fMaxHp = this.hp;
                    }
                    this.hp -= f;
                    this.fBarTime = 2.0f;
                }
                if (this.hp <= 0.0f) {
                    if (this.reshootDelay <= 0.0f) {
                        this.reshootDelay = 2.0f;
                        doAction();
                    }
                    if (this.fBarTime > 0.0f) {
                        this.deleteMe = true;
                        this.killme = true;
                    }
                }
            }
        }
    }

    private boolean findTargetObject(int i) {
        if (i == 0) {
            return false;
        }
        Enumeration enumerationElements = statics.parent.objectsWithTrigLinks.elements();
        while (enumerationElements.hasMoreElements()) {
            object objectVar = (object) enumerationElements.nextElement();
            if (objectVar.trigLink == i && !(objectVar instanceof Trigger)) {
                this.target = objectVar;
                return true;
            }
            if (objectVar.trigLink == i && objectVar != this && (this.triggerAction == 1 || (((Trigger) objectVar).triggerAction == 13 && this.triggerAction == 12))) {
                this.target = objectVar;
                return true;
            }
        }
        return false;
    }
}
