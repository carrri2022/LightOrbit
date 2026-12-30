package dark;

import pStats.cDarkItemStats;
import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/I_Hull.class */
public class I_Hull extends Item {
    public int h_numPriWeaps;
    int h_numSecWeaps;
    int h_numSimulSecWeaps;
    float h_resources;
    int h_maxResources;
    float h_hp;
    float h_maxHp;
    float h_massAdjustment;
    float[] h_weaponDirs;
    XYZ_Vector[] h_weaponOffsets;
    XYZ_Vector h_engineOffset;
    int h_numParts;
    String[][] h_partTextures;
    String h_modelName;
    XYZ_Vector BBoxMin;
    XYZ_Vector BBoxMax;

    public I_Hull(int i, boolean z) {
        super(i);
        this.BBoxMin = new XYZ_Vector();
        this.BBoxMax = new XYZ_Vector();
        this.h_modelName = "";
        this.h_maxHp = 100.0f;
        this.h_hp = 100.0f;
        this.h_maxResources = 150;
        this.h_massAdjustment = 1.0f;
        if (z) {
            setData();
        }
    }

    @Override // dark.Item
    public int applyStats() {
        if (this.statsApplied) {
            return 1;
        }
        if (this.stats == null) {
            return -1;
        }
        if (!this.stats.b_valid) {
            return 0;
        }
        float f = this.stats.f_hp;
        this.h_hp = f;
        this.h_maxHp = f;
        this.h_maxResources = (int) this.stats.f_resources;
        this.h_massAdjustment = this.stats.f_massadjust;
        this.h_modelName = this.stats.s_model;
        this.statsApplied = true;
        return 1;
    }

    public void setData() {
        this.stats = (cDarkItemStats) statics.parent.statistics.getStatsRef("pStats.cDarkItemStats", statics.s_itemsFile, new StringBuffer().append("").append(this.itemId.id).toString());
        try {
            if (this.itemId.id >= 601 && this.itemId.id <= 604 && statics.darkScript != null) {
                this.BBoxMin.x = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/minX").toString())).floatValue();
                this.BBoxMin.y = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/minY").toString())).floatValue();
                this.BBoxMin.z = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/minZ").toString())).floatValue();
                this.BBoxMax.x = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/maxX").toString())).floatValue();
                this.BBoxMax.y = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/maxY").toString())).floatValue();
                this.BBoxMax.z = Float.valueOf(statics.darkScript.getScriptSetting(new StringBuffer().append("/Ships/Ship").append(this.itemId.id - 600).append("/maxZ").toString())).floatValue();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        switch (this.itemId.id) {
            case 601:
                try {
                    this.h_numPriWeaps = 1;
                    this.h_numSecWeaps = 3;
                    this.h_numSimulSecWeaps = 1;
                    this.h_engineOffset = new XYZ_Vector(0.036f, 0.502f, -0.977f);
                    this.h_weaponOffsets = new XYZ_Vector[this.h_numPriWeaps];
                    this.h_weaponDirs = new float[this.h_numPriWeaps];
                    for (int i = 0; i < this.h_numPriWeaps; i++) {
                        this.h_weaponOffsets[i] = new XYZ_Vector();
                        switch (i) {
                            case 0:
                                this.h_weaponOffsets[i].setTo(0.023f, -0.014f, 1.06f);
                                this.h_weaponDirs[i] = 0.0f;
                                break;
                        }
                        break;
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                    return;
                }
                break;
            case 602:
                try {
                    this.h_numPriWeaps = 4;
                    this.h_numSecWeaps = 3;
                    this.h_numSimulSecWeaps = 1;
                    this.h_engineOffset = new XYZ_Vector(0.0f, -0.25f, -1.115f);
                    this.h_weaponOffsets = new XYZ_Vector[this.h_numPriWeaps];
                    this.h_weaponDirs = new float[this.h_numPriWeaps];
                    for (int i2 = 0; i2 < this.h_numPriWeaps; i2++) {
                        this.h_weaponOffsets[i2] = new XYZ_Vector();
                        switch (i2) {
                            case 0:
                                this.h_weaponOffsets[i2].setTo(-3.03f, 0.0f, 0.93f);
                                this.h_weaponDirs[i2] = 0.0f;
                                break;
                            case 1:
                                this.h_weaponOffsets[i2].setTo(-1.94f, 0.0f, 3.18f);
                                this.h_weaponDirs[i2] = 0.0f;
                                break;
                            case 2:
                                this.h_weaponOffsets[i2].setTo(1.68f, 0.0f, 3.23f);
                                this.h_weaponDirs[i2] = 0.0f;
                                break;
                            case 3:
                                this.h_weaponOffsets[i2].setTo(2.84f, 0.0f, 1.09f);
                                this.h_weaponDirs[i2] = 0.0f;
                                break;
                        }
                        break;
                    }
                } catch (Exception e3) {
                    e3.printStackTrace();
                    return;
                }
                break;
            case 603:
                try {
                    this.h_numPriWeaps = 3;
                    this.h_numSecWeaps = 3;
                    this.h_numSimulSecWeaps = 2;
                    this.h_engineOffset = new XYZ_Vector(0.0f, 0.505f, -1.07f);
                    this.h_weaponOffsets = new XYZ_Vector[this.h_numPriWeaps];
                    this.h_weaponDirs = new float[this.h_numPriWeaps];
                    for (int i3 = 0; i3 < this.h_numPriWeaps; i3++) {
                        this.h_weaponOffsets[i3] = new XYZ_Vector();
                        switch (i3) {
                            case 0:
                                this.h_weaponOffsets[i3].setTo(-2.76f, 0.045f, 1.75f);
                                this.h_weaponDirs[i3] = -10.0f;
                                break;
                            case 1:
                                this.h_weaponOffsets[i3].setTo(0.0f, 0.045f, 1.73f);
                                this.h_weaponDirs[i3] = 0.0f;
                                break;
                            case 2:
                                this.h_weaponOffsets[i3].setTo(2.83f, 0.045f, 1.71f);
                                this.h_weaponDirs[i3] = 10.0f;
                                break;
                        }
                        break;
                    }
                } catch (Exception e4) {
                    e4.printStackTrace();
                    return;
                }
                break;
            case 604:
                try {
                    this.h_numPriWeaps = 4;
                    this.h_numSecWeaps = 3;
                    this.h_numSimulSecWeaps = 1;
                    this.h_engineOffset = new XYZ_Vector(0.0f, -1.07f, -0.43f);
                    this.h_weaponOffsets = new XYZ_Vector[this.h_numPriWeaps];
                    this.h_weaponDirs = new float[this.h_numPriWeaps];
                    for (int i4 = 0; i4 < this.h_numPriWeaps; i4++) {
                        this.h_weaponOffsets[i4] = new XYZ_Vector();
                        switch (i4) {
                            case 0:
                                this.h_weaponOffsets[i4].setTo(-2.46f, -0.53f, 3.63f);
                                this.h_weaponDirs[i4] = 1.0f;
                                break;
                            case 1:
                                this.h_weaponOffsets[i4].setTo(2.46f, -0.53f, 3.63f);
                                this.h_weaponDirs[i4] = -1.0f;
                                break;
                            case 2:
                                this.h_weaponOffsets[i4].setTo(-1.05f, -0.136f, -1.55f);
                                this.h_weaponDirs[i4] = 180.0f;
                                break;
                            case 3:
                                this.h_weaponOffsets[i4].setTo(1.05f, -0.136f, -1.55f);
                                this.h_weaponDirs[i4] = 180.0f;
                                break;
                        }
                        break;
                    }
                } catch (Exception e5) {
                    e5.printStackTrace();
                    return;
                }
                break;
        }
    }

    @Override // dark.Item
    public void delete() {
        this.h_modelName = "";
        this.h_partTextures = null;
    }
}
