package dark;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;
import util.XYZ_Vector;
import wildtangent.webdriver.WTAudioClip;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cSoundManager.class */
public class cSoundManager {
    private int iSoundsForLevel;
    private long lNextWorldSound;
    private long lWorldSoundInterval;
    private String[] sAmbienceSoundNames;
    private float[] f_ambienceCameraShake;
    private float[] f_ambienceCameraShakeTime;
    private float f_WorldSoundTimeRemaining;
    private WTAudioClip backgroundLoop;
    private String backgroundLoopString;
    private boolean backgroundLoopPlaying;
    private WTAudioClip loadingSound;
    private WTAudioClip muzak;
    private float fMuzakTimeRemaining;
    private Hashtable soundsTable = new Hashtable(60, 0.1f);
    private soundListToo updatingSounds = new soundListToo(this);
    Vector SoundsToLoad = new Vector();
    public boolean soundEnabled = true;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cSoundManager$soundList.class */
    private class soundList {
        soundNode p_root;
        soundNode p_end;
        int numNodes;
        boolean current;
        boolean global;
        final cSoundManager this$0;

        public final void addFirst(soundNode soundnode) {
            this.current = true;
            soundnode.p_next = null;
            soundnode.p_prev = null;
            if (this.p_root != null) {
                this.p_root.p_prev = soundnode;
                soundnode.p_next = this.p_root;
            } else {
                this.p_end = soundnode;
            }
            this.p_root = soundnode;
            this.numNodes++;
        }

        soundList(cSoundManager csoundmanager) {
            this.this$0 = csoundmanager;
            csoundmanager.getClass();
            this.numNodes = 0;
            this.current = true;
            this.global = true;
        }

        public final void removeAllNodes() {
            while (this.p_root != null) {
                remove(this.p_root);
            }
        }

        public final void addLast(soundNode soundnode) {
            this.current = true;
            soundnode.p_next = null;
            soundnode.p_prev = null;
            if (this.p_end != null) {
                this.p_end.p_next = soundnode;
                soundnode.p_prev = this.p_end;
            } else {
                this.p_root = soundnode;
            }
            this.p_end = soundnode;
            this.numNodes++;
        }

        public final void delete() {
            while (this.p_root != null) {
                this.p_root.delete();
                remove(this.p_root);
            }
        }

        public final void remove(soundNode soundnode) {
            try {
                if (soundnode.p_prev != null) {
                    soundnode.p_prev.p_next = soundnode.p_next;
                } else {
                    this.p_root = soundnode.p_next;
                }
                if (soundnode.p_next != null) {
                    soundnode.p_next.p_prev = soundnode.p_prev;
                } else {
                    this.p_end = soundnode.p_prev;
                }
                soundnode.p_next = null;
                soundnode.p_prev = null;
                this.numNodes--;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cSoundManager$soundListToo.class */
    public class soundListToo {
        soundNode p_root;
        soundNode p_end;
        int numNodes;
        final cSoundManager this$0;

        public final int addFirst(soundNode soundnode) {
            if (soundnode == null) {
                return -1;
            }
            if (soundnode.inList) {
                return -2;
            }
            soundnode.updNext = null;
            soundnode.updPrev = null;
            if (this.p_root != null) {
                this.p_root.updPrev = soundnode;
                soundnode.updNext = this.p_root;
            } else {
                this.p_end = soundnode;
            }
            this.p_root = soundnode;
            soundnode.inList = true;
            this.numNodes++;
            return this.numNodes;
        }

        soundListToo(cSoundManager csoundmanager) {
            this.this$0 = csoundmanager;
            csoundmanager.getClass();
            this.numNodes = 0;
        }

        public final void update() {
            soundNode soundnode = this.p_root;
            while (soundnode != null) {
                soundNode soundnode2 = soundnode.updNext;
                if (!soundnode.update()) {
                    remove(soundnode);
                }
                soundnode = soundnode2;
            }
        }

        public final void removeAllNodes() {
            while (this.p_root != null) {
                remove(this.p_root);
            }
        }

        public final void addLast(soundNode soundnode) {
            soundnode.updNext = null;
            soundnode.updPrev = null;
            if (this.p_end != null) {
                this.p_end.updNext = soundnode;
                soundnode.updPrev = this.p_end;
            } else {
                this.p_root = soundnode;
            }
            this.p_end = soundnode;
            soundnode.inList = true;
            this.numNodes++;
        }

        public final void remove(soundNode soundnode) {
            try {
                if (soundnode.updPrev != null) {
                    soundnode.updPrev.updNext = soundnode.updNext;
                } else {
                    this.p_root = soundnode.updNext;
                }
                if (soundnode.updNext != null) {
                    soundnode.updNext.updPrev = soundnode.updPrev;
                } else {
                    this.p_end = soundnode.updPrev;
                }
                soundnode.updNext = null;
                soundnode.updPrev = null;
                this.numNodes--;
                soundnode.inList = false;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cSoundManager$soundNode.class */
    private class soundNode {
        soundNode p_next;
        soundNode p_prev;
        WTAudioClip sound;
        soundNode updNext;
        soundNode updPrev;
        boolean inList;
        int pan;
        int vol;
        int tPan;
        int tVol;
        XYZ_Vector pos;
        long timeStarted;
        final cSoundManager this$0;

        soundNode(cSoundManager csoundmanager, String str) {
            this.this$0 = csoundmanager;
            csoundmanager.getClass();
            if (str != null && str.endsWith(".wwv")) {
                csoundmanager.SoundsToLoad.addElement(str);
            }
            this.tPan = 0;
            this.pan = 0;
            this.tVol = 127;
            this.vol = 127;
            this.pos = new XYZ_Vector();
            this.inList = false;
            this.timeStarted = -1L;
        }

        public final boolean update() {
            if (this.sound == null) {
                return false;
            }
            this.tVol = MathMethods.Clamp(150 - ((int) ((MathMethods.SquaredDistanceBetweenXZ(this.pos, statics.parent.Ship.position) / 10000.0f) * 127.0f)), 10, 127);
            if (this.tVol != this.vol) {
                this.vol = this.tVol;
                this.sound.setVolume(this.vol);
            }
            return this.sound.isPlaying();
        }

        public final boolean isLoaded() {
            if (this.sound == null) {
                return false;
            }
            return this.sound.isLoaded();
        }

        public final void delete() {
            if (this.sound != null) {
                this.sound.stop();
            }
            this.sound = null;
            this.pos = null;
            this.updPrev = null;
            this.updNext = null;
            this.p_prev = null;
            this.p_next = null;
            this.inList = false;
        }

        public final boolean isAvailable() {
            return (this.sound == null || !this.sound.isLoaded() || this.sound.isPlaying() || this.inList) ? false : true;
        }
    }

    public final void playMusic(String str) {
        if (this.muzak != null) {
            this.muzak.stop();
        }
        this.muzak = null;
        if (statics.parent.Camera.iDISCO == 1 || !this.soundEnabled || !statics.bSOUNDSUPPORT || str == null) {
            return;
        }
        this.muzak = statics.parent.Wt.createAudioClip(str);
        this.muzak.start(0, 1);
        this.fMuzakTimeRemaining = 60.0f;
    }

    public final WTAudioClip playSound(WTAudioClip wTAudioClip, String str, int i) {
        if (i != 0) {
            i = 1;
        }
        try {
            if (wTAudioClip == null) {
                soundNode soundnodePlaySound = playSound(str, 1, i, 0, 127, false, true);
                if (soundnodePlaySound != null) {
                    return soundnodePlaySound.sound;
                }
            } else if (!wTAudioClip.isLoaded()) {
                wTAudioClip.stop();
            } else if (!wTAudioClip.isPlaying()) {
                wTAudioClip.start(i);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return wTAudioClip;
    }

    public final WTAudioClip playSound(String str, XYZ_Vector xYZ_Vector) {
        return playSound(str, xYZ_Vector, 0, 0);
    }

    public final WTAudioClip playSound(String str, XYZ_Vector xYZ_Vector, int i, int i2) {
        if (this.updatingSounds.addFirst(playSound(str, i, i2, 0, 127, true, true)) <= 0) {
            return null;
        }
        this.updatingSounds.p_root.pos = xYZ_Vector;
        this.updatingSounds.p_root.vol = 127;
        this.updatingSounds.p_root.pan = 0;
        this.updatingSounds.p_root.update();
        return this.updatingSounds.p_root.sound;
    }

    public final WTAudioClip playSound(String str, int i) {
        soundNode soundnodePlaySound = playSound(str, 1, 0, 0, i, true, true);
        if (soundnodePlaySound != null) {
            return soundnodePlaySound.sound;
        }
        return null;
    }

    public final WTAudioClip playSound(String str) {
        soundNode soundnodePlaySound = playSound(str, 1, 0, 0, 127, true, true);
        if (soundnodePlaySound != null) {
            return soundnodePlaySound.sound;
        }
        return null;
    }

    private final soundNode playSound(String str, int i, int i2, int i3, int i4, boolean z, boolean z2) {
        soundNode soundnode = null;
        try {
            if (!this.soundEnabled || !statics.bSOUNDSUPPORT || str == null) {
                return null;
            }
            soundList soundlist = (soundList) this.soundsTable.get(str);
            if (soundlist == null) {
                soundlist = new soundList(this);
                soundlist.global = z2;
                this.soundsTable.put(str, soundlist);
            }
            soundlist.current = true;
            soundnode = soundlist.p_root;
            while (soundnode != null && !soundnode.isAvailable()) {
                soundnode = soundnode.p_next;
            }
            if (soundnode == null) {
                if (soundlist.numNodes < statics.iMaxSounds) {
                    soundlist.addLast(new soundNode(this, str));
                    soundnode = soundlist.p_end;
                } else if (z) {
                    if (i2 == 1) {
                        return null;
                    }
                    soundnode = soundlist.p_end;
                    if (soundnode.inList) {
                        this.updatingSounds.remove(soundnode);
                    }
                }
            }
            if (z && soundnode.isLoaded()) {
                if (soundnode.timeStarted < statics.currentTime - ((long) statics.timingTick)) {
                    soundnode.sound.stop();
                    soundnode.sound.start(i2, i);
                    soundnode.timeStarted = statics.currentTime;
                }
                soundnode.sound.setVolume(MathMethods.Clamp(i4, 0, 127));
                soundnode.sound.setPan(MathMethods.Clamp(i3, -127, 127));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return soundnode;
    }

    public void trimSoundLists() {
        try {
            Enumeration enumerationKeys = this.soundsTable.keys();
            while (enumerationKeys.hasMoreElements()) {
                String str = (String) enumerationKeys.nextElement();
                soundList soundlist = (soundList) this.soundsTable.get(str);
                if (soundlist != null && !soundlist.current && !soundlist.global) {
                    soundlist.delete();
                    this.soundsTable.remove(str);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void update() {
        this.updatingSounds.update();
        if (!LoadSounds()) {
            Ambience();
        }
        if (this.fMuzakTimeRemaining > 0.0f) {
            this.fMuzakTimeRemaining -= statics.timingTick;
            if (this.fMuzakTimeRemaining <= 0.0f) {
                if (this.muzak != null) {
                    this.muzak.stop();
                }
                this.muzak = null;
            }
        }
    }

    public final void loadSound(String str, boolean z) {
        playSound(str, 0, 0, 0, 0, false, z);
    }

    public final void loadSound(String str) {
        playSound(str, 0, 0, 0, 0, false, true);
    }

    private final boolean LoadSounds() {
        try {
            if (this.SoundsToLoad.isEmpty()) {
                return false;
            }
            if (this.loadingSound != null && this.loadingSound.isLoaded()) {
                this.loadingSound = null;
                this.SoundsToLoad.removeElementAt(0);
                if (!this.SoundsToLoad.isEmpty()) {
                    return true;
                }
                statics.parent.Wt.setMaxDownloads(4);
                return true;
            }
            if (this.loadingSound != null || this.SoundsToLoad.isEmpty()) {
                return true;
            }
            statics.parent.Wt.setMaxDownloads(1);
            String str = (String) this.SoundsToLoad.elementAt(0);
            while (str == null) {
                this.SoundsToLoad.removeElementAt(0);
                str = (String) this.SoundsToLoad.elementAt(0);
            }
            this.loadingSound = statics.parent.Wt.createAudioClip(str, statics.READ_TYPE);
            this.loadingSound.setName(str);
            soundList soundlist = (soundList) this.soundsTable.get(str);
            if (soundlist == null) {
                return true;
            }
            soundlist.current = true;
            for (soundNode soundnode = soundlist.p_root; soundnode != null; soundnode = soundnode.p_next) {
                if (soundnode.sound == null) {
                    soundnode.sound = this.loadingSound;
                    return true;
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    public void setNumSounds(int i) {
        try {
            if (this.soundsTable == null) {
                return;
            }
            Enumeration enumerationElements = this.soundsTable.elements();
            Enumeration enumerationKeys = this.soundsTable.keys();
            while (enumerationElements.hasMoreElements()) {
                soundList soundlist = (soundList) enumerationElements.nextElement();
                Object objNextElement = enumerationKeys.nextElement();
                while (soundlist.numNodes > i) {
                    soundNode soundnode = soundlist.p_end;
                    soundlist.remove(soundnode);
                    if (soundnode.inList) {
                        this.updatingSounds.remove(soundnode);
                    }
                    soundnode.delete();
                }
                if (i == 0) {
                    this.soundsTable.remove(objNextElement);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void delete() {
        setNumSounds(0);
        if (this.backgroundLoop != null) {
            this.backgroundLoop.stop();
        }
        this.backgroundLoop = null;
        this.SoundsToLoad.removeAllElements();
        this.loadingSound = null;
    }

    public final void setEnabled(boolean z) {
        if (z == this.soundEnabled) {
            return;
        }
        this.soundEnabled = z;
        try {
            if (this.soundEnabled) {
                statics.parent.Ship.a_thrustSound.start(1);
                statics.parent.Ship.a_thrustSound.setVolume(1);
            } else {
                statics.parent.Ship.a_thrustSound.stop();
            }
        } catch (Exception unused) {
        }
        if (this.soundEnabled) {
            return;
        }
        if (this.muzak != null) {
            this.muzak.stop();
        }
        this.muzak = null;
        if (this.backgroundLoopPlaying && this.backgroundLoop != null) {
            this.backgroundLoop.stop();
        }
        this.backgroundLoopPlaying = false;
    }

    public void flagSoundListsNonCurrent() {
        try {
            Enumeration enumerationElements = this.soundsTable.elements();
            while (enumerationElements.hasMoreElements()) {
                soundList soundlist = (soundList) enumerationElements.nextElement();
                if (soundlist != null) {
                    soundlist.current = false;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final void Ambience() {
        if (this.soundEnabled && statics.bSOUNDSUPPORT && !statics.parent.levelAdvancing) {
            if (this.backgroundLoop != null && !this.backgroundLoopPlaying && this.backgroundLoop.isLoaded()) {
                this.backgroundLoopPlaying = true;
                this.backgroundLoop.start(1);
                this.backgroundLoop.setVolume(127);
            }
            if (this.iSoundsForLevel != statics.parent.currentLevel) {
                try {
                    this.iSoundsForLevel = statics.parent.currentLevel;
                    int i = this.iSoundsForLevel;
                    if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i).append("snd").toString()) == null) {
                        i = 0;
                    }
                    if (statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i).append("snd").toString()) != null) {
                        String string = new StringBuffer().append("/Sounds/World/").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i).append("snd").toString())).toString();
                        String string2 = new StringBuffer().append("/Sounds/World/").append(statics.darkScript.getScriptSetting(new StringBuffer().append("/levels/").append(i).append("snd").toString())).append("rattle").toString();
                        int scriptChildCount = statics.darkScript.getScriptChildCount(string);
                        this.sAmbienceSoundNames = new String[scriptChildCount];
                        this.f_ambienceCameraShake = new float[scriptChildCount];
                        this.f_ambienceCameraShakeTime = new float[scriptChildCount];
                        for (int i2 = 0; i2 < scriptChildCount; i2++) {
                            this.sAmbienceSoundNames[i2] = statics.darkScript.getScriptSetting(string, i2);
                            try {
                                this.f_ambienceCameraShake[i2] = Float.valueOf(statics.darkScript.getScriptSetting(string2, i2 * 2)).floatValue();
                                this.f_ambienceCameraShakeTime[i2] = Float.valueOf(statics.darkScript.getScriptSetting(string2, (i2 * 2) + 1)).floatValue();
                            } catch (Exception unused) {
                            }
                        }
                        this.lWorldSoundInterval = (long) Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("Delay").toString())).floatValue();
                        this.lNextWorldSound = statics.currentTime;
                        String scriptSetting = statics.darkScript.getScriptSetting(new StringBuffer().append(string).append("BGLOOP").toString());
                        if (scriptSetting == null) {
                            if (this.backgroundLoop != null) {
                                this.backgroundLoop.stop();
                            }
                            this.backgroundLoop = null;
                            this.backgroundLoopString = null;
                        } else if (this.backgroundLoopString == null || !this.backgroundLoopString.equals(scriptSetting)) {
                            if (this.backgroundLoop != null) {
                                this.backgroundLoop.stop();
                            }
                            this.backgroundLoop = null;
                            this.backgroundLoopString = scriptSetting;
                            this.backgroundLoop = statics.parent.Wt.createAudioClip(this.backgroundLoopString, statics.READ_TYPE);
                            this.backgroundLoopPlaying = false;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (statics.currentTime > this.lNextWorldSound) {
                this.lNextWorldSound = statics.currentTime + (this.lWorldSoundInterval * ((long) ((Math.random() * 0.5d) + 1.0d)));
                try {
                    if (this.sAmbienceSoundNames != null) {
                        int iRandom = (int) (Math.random() * ((double) this.sAmbienceSoundNames.length));
                        statics.parent.Camera.fRumble = this.f_ambienceCameraShake[iRandom];
                        playSound(this.sAmbienceSoundNames[iRandom], 1, 0, 0, 127, true, false);
                        this.f_WorldSoundTimeRemaining = this.f_ambienceCameraShakeTime[iRandom];
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
            }
        } else {
            statics.parent.Camera.fRumble = 0.0f;
        }
        if (this.f_WorldSoundTimeRemaining > 0.0f) {
            this.f_WorldSoundTimeRemaining -= statics.timingTick;
            if (this.f_WorldSoundTimeRemaining <= 0.0f) {
                statics.parent.Camera.fRumble = 0.0f;
            }
        }
    }
}
