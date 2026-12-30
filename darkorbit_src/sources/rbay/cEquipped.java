package rbay;

import dark.I_Engine;
import dark.I_Equip;
import dark.I_Hull;
import dark.I_Shield;
import dark.I_Weapon;
import dark.Item;
import dark.TFONT;
import dark.TMOBILEDROP;
import dark.statics;
import pStats.cBmpSquareStats;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/rbay/cEquipped.class */
public class cEquipped extends cControl {
    private TFONT font;
    private TMOBILEDROP mdDrop;
    private int[] grid;
    private final int GW = 11;
    private final int GH = 11;
    private int GBX;
    private int GBY;
    private int GTOPBORDER;
    private cEquipPlacementStats places;
    private String s_header;

    @Override // rbay.cControl
    void redraw() {
        try {
            cBmpSquareStats stats = cControl.getStats("epanetop");
            cBmpSquareStats stats2 = cControl.getStats(new StringBuffer().append("epane").append(statics.parent.Ship.hull.itemId.id - 600).toString());
            cBmpSquareStats stats3 = cControl.getStats("101i");
            cControl.getStats("dpane");
            this.GBX = stats3.w;
            this.GBY = stats3.h;
            int iMax = Math.max(stats.w, stats2.w);
            int i = stats.h + stats2.h;
            if (this.mdDrop.theBitmap == null) {
                this.mdDrop.addToGameCam(this.Wt.createBlankBitmap(iMax, i));
            } else {
                this.mdDrop.theBitmap.setColor(0, 0, 0);
            }
            this.mdDrop.setPosition(this.xPos, this.yPos);
            this.mdDrop.calcSizes();
            pasteImage(this.mdDrop.theBitmap, 0, 0, "epanetop");
            String str = this.s_header;
            int iMin = Math.min(this.font.getStringPixelWidth(str), stats.w);
            int iMin2 = Math.min(this.font.getTextHeight(str, iMin + 5, true), stats.h);
            WTBitmap wTBitmapRenderText = this.font.RenderText(str, null, iMin, iMin2);
            this.mdDrop.theBitmap.copyRect(wTBitmapRenderText, 0, 0, 0, iMin, iMin2, (stats.w / 2) - (iMin / 2), (0 + (stats.h / 2)) - (iMin2 / 2), iMin, iMin2);
            wTBitmapRenderText.destroy();
            this.GTOPBORDER = stats.h;
            pasteImage(this.mdDrop.theBitmap, 0, 0 + stats.h, new StringBuffer().append("epane").append(statics.parent.Ship.hull.itemId.id - 600).toString());
            this.places = (cEquipPlacementStats) statics.parent.statistics.getStatsRef("pStats.cEquipPlacementStats", statics.s_bayconfigFile, new StringBuffer().append("").append(statics.parent.Ship.hull.itemId.id).toString());
            if (!this.places.b_valid) {
                this.Wt.outDebugString("HEY! invalid config ref");
                return;
            }
            for (int i2 = 0; i2 < this.grid.length; i2++) {
                this.grid[i2] = -1;
            }
            int i3 = 0;
            do {
                int i4 = -1;
                switch (i3) {
                    case 0:
                    case 1:
                    case 2:
                    case 3:
                        i4 = statics.parent.Ship.primaryWeapon[i3] != null ? statics.parent.Ship.primaryWeapon[i3].itemId.id : 1;
                        break;
                    case 4:
                    case 5:
                    case 6:
                        i4 = statics.parent.Ship.secondaryWeapons[i3 - 4] != null ? statics.parent.Ship.secondaryWeapons[i3 - 4].itemId.id : 2;
                        break;
                    case 7:
                    case 8:
                    case 9:
                    case 10:
                        i4 = statics.parent.Ship.equipment[i3 - 7] != null ? statics.parent.Ship.equipment[i3 - 7].itemId.id : 8;
                        break;
                    case 11:
                        i4 = statics.parent.Ship.engine != null ? statics.parent.Ship.engine.itemId.id : 5;
                        break;
                    case cEquipPlacementStats.SHIELD /* 12 */:
                        i4 = statics.parent.Ship.shield != null ? statics.parent.Ship.shield.itemId.id : 4;
                        break;
                    case cEquipPlacementStats.HULL /* 13 */:
                        i4 = statics.parent.Ship.hull != null ? statics.parent.Ship.hull.itemId.id : 6;
                        break;
                }
                if (i4 > 0 && this.places.x[i3] > 0 && this.places.y[i3] > 0) {
                    try {
                        int i5 = this.places.x[i3] * this.GBX;
                        int i6 = this.GTOPBORDER + (this.places.y[i3] * this.GBY);
                        this.grid[(11 * this.places.y[i3]) + this.places.x[i3]] = i3;
                        pasteImage(this.mdDrop.theBitmap, i5, i6, (i4 <= 100 || i4 % 100 <= 0) ? "blankicon" : new StringBuffer().append(i4).append("i").toString(), 250, 250, 10);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                i3++;
            } while (i3 < 14);
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    cEquipped(int i, int i2) {
        super(i, i2);
        this.GW = 11;
        this.GH = 11;
        this.font = statics.parent.common.fntBlues[0];
        this.mdDrop = new TMOBILEDROP();
        this.grid = new int[121];
        try {
            this.s_header = statics.messageScript.getScriptSetting("/bay/equipped/header");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Item getShipItem(int i, boolean z) {
        Item item = null;
        try {
            switch (i) {
                case 0:
                case 1:
                case 2:
                case 3:
                    item = statics.parent.Ship.primaryWeapon[i];
                    if (z) {
                        statics.parent.Ship.primaryWeapon[i] = null;
                    }
                    break;
                case 4:
                case 5:
                case 6:
                    item = statics.parent.Ship.secondaryWeapons[i - 4];
                    if (z) {
                        statics.parent.Ship.secondaryWeapons[i - 4] = null;
                    }
                    break;
                case 7:
                case 8:
                case 9:
                case 10:
                    item = statics.parent.Ship.equipment[i - 7];
                    if (z) {
                        statics.parent.Ship.equipment[i - 7] = null;
                    }
                    break;
                case 11:
                    item = statics.parent.Ship.engine;
                    if (z) {
                        statics.parent.Ship.engine = null;
                    }
                    break;
                case cEquipPlacementStats.SHIELD /* 12 */:
                    item = statics.parent.Ship.shield;
                    if (z) {
                        statics.parent.Ship.shield = null;
                    }
                    break;
                case cEquipPlacementStats.HULL /* 13 */:
                    item = statics.parent.Ship.hull;
                    if (z) {
                        statics.parent.Ship.hull = null;
                    }
                    break;
            }
            return item;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void setShipItem(int i, Item item) {
        try {
            switch (i) {
                case 0:
                case 1:
                case 2:
                case 3:
                    statics.parent.Ship.primaryWeapon[i] = (I_Weapon) item;
                    break;
                case 4:
                case 5:
                case 6:
                    statics.parent.Ship.secondaryWeapons[i - 4] = (I_Weapon) item;
                    break;
                case 7:
                case 8:
                case 9:
                case 10:
                    statics.parent.Ship.equipment[i - 7] = (I_Equip) item;
                    break;
                case 11:
                    statics.parent.Ship.engine = (I_Engine) item;
                    break;
                case cEquipPlacementStats.SHIELD /* 12 */:
                    statics.parent.Ship.shield = (I_Shield) item;
                    break;
                case cEquipPlacementStats.HULL /* 13 */:
                    statics.parent.Ship.hull = (I_Hull) item;
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private int getSpotType(int i) {
        try {
            switch (i) {
                case 0:
                case 1:
                case 2:
                case 3:
                    return 1;
                case 4:
                case 5:
                case 6:
                    return 2;
                case 7:
                case 8:
                case 9:
                case 10:
                    return 8;
                case 11:
                    return 5;
                case cEquipPlacementStats.SHIELD /* 12 */:
                    return 4;
                case cEquipPlacementStats.HULL /* 13 */:
                    return 6;
                default:
                    return -1;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    @Override // rbay.cControl
    boolean update() {
        int i;
        int i2;
        Item shipItem;
        int i3;
        Item shipItem2;
        try {
            boolean z = false;
            if (this.bMouseMoved && this.bLMBPressed && this.pBay.GetCursorItem() == null && this.mdDrop.inBox(this.mouseX, this.mouseY) && (i3 = (((this.mouseY - (this.yPos + this.GTOPBORDER)) / this.GBY) * 11) + ((this.mouseX - this.xPos) / this.GBX)) < 121 && i3 >= 0 && this.grid[i3] >= 0 && this.grid[i3] != 13 && (shipItem2 = getShipItem(this.grid[i3], false)) != null && shipItem2.itemId.id % 100 > 0) {
                z = true;
                Item shipItem3 = getShipItem(this.grid[i3], true);
                this.pBay.SetCursorItem(shipItem3);
                if (shipItem3.itemId.id / 100 == 4) {
                    setShipItem(this.grid[i3], statics.newItem(400, true));
                }
                if (shipItem3.itemId.id / 100 == 5) {
                    setShipItem(this.grid[i3], statics.newItem(500, true));
                }
            }
            if (this.bLMBstatechange) {
                if (this.bLMBPressed) {
                    if (this.mdDrop.inBox(this.mouseX, this.mouseY) && (i2 = (((this.mouseY - (this.yPos + this.GTOPBORDER)) / this.GBY) * 11) + ((this.mouseX - this.xPos) / this.GBX)) < 121 && i2 >= 0 && this.grid[i2] >= 0 && (shipItem = getShipItem(this.grid[i2], false)) != null) {
                        cInventory.bAutoscroll = true;
                        this.pBay.SetSelectedID(shipItem.itemId.id, shipItem.itemId.id / 100 == 2 ? shipItem.itemId.ammo : 1);
                    }
                } else if (this.mdDrop.inBox(this.mouseX, this.mouseY) && (i = (((this.mouseY - (this.yPos + this.GTOPBORDER)) / this.GBY) * 11) + ((this.mouseX - this.xPos) / this.GBX)) < 121 && i >= 0 && this.grid[i] >= 0) {
                    this.Wt.outDebugString(new StringBuffer().append("dropped on value: ").append(this.grid[i]).toString());
                    Item itemGetCursorItem = this.pBay.GetCursorItem();
                    Item shipItem4 = getShipItem(this.grid[i], false);
                    if (itemGetCursorItem != null && getSpotType(this.grid[i]) == itemGetCursorItem.itemId.id / 100) {
                        z = true;
                        if (shipItem4 != null && itemGetCursorItem.itemId.id / 100 == 2 && itemGetCursorItem.itemId.id == shipItem4.itemId.id) {
                            shipItem4.itemId.ammo += itemGetCursorItem.itemId.ammo;
                            if (shipItem4.itemId.ammo > 20) {
                                itemGetCursorItem.itemId.ammo = shipItem4.itemId.ammo - 20;
                                shipItem4.itemId.ammo = 20;
                            } else {
                                itemGetCursorItem.delete();
                                this.pBay.SetCursorItem(null);
                            }
                        } else if (itemGetCursorItem.itemId.id / 100 == 5 && statics.parent.Ship.willRemovingTheEngineCrashTheWebdriver()) {
                            this.Wt.outDebugString("Can't remove engine until actor finishes loading");
                        } else {
                            Item shipItem5 = getShipItem(this.grid[i], true);
                            if (shipItem5 != null && shipItem5.itemId.id % 100 == 0) {
                                shipItem5.delete();
                                shipItem5 = null;
                            }
                            this.pBay.SetCursorItem(shipItem5);
                            setShipItem(this.grid[i], itemGetCursorItem);
                            if (itemGetCursorItem.itemId.id / 100 == 2 && itemGetCursorItem.itemId.ammo > 20) {
                                Item itemNewItem = statics.newItem(itemGetCursorItem.itemId.id, true);
                                itemNewItem.applyStats();
                                itemNewItem.itemId.ammo = itemGetCursorItem.itemId.ammo - 20;
                                itemGetCursorItem.itemId.ammo = 20;
                                if (shipItem5 == null) {
                                    this.pBay.SetCursorItem(itemNewItem);
                                } else {
                                    statics.parent.Ship.invList.add(itemNewItem);
                                }
                            }
                            if (this.grid[i] == 13) {
                                int i4 = 0;
                                do {
                                    if (i4 >= statics.parent.Ship.hull.h_numPriWeaps && statics.parent.Ship.primaryWeapon[i4] != null) {
                                        statics.parent.Ship.invList.add(statics.parent.Ship.primaryWeapon[i4]);
                                        statics.parent.Ship.primaryWeapon[i4] = null;
                                    }
                                    i4++;
                                } while (i4 < 4);
                            }
                        }
                    }
                }
            }
            if (z) {
                redraw();
                statics.parent.Ship.initResources(1.0f, 1.0f, 1.0f);
                statics.parent.Ship.setVisibleEquipment();
            }
            this.bLMBstatechange = false;
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override // rbay.cControl
    void init(cRBay crbay, WT wt, WTBitmap wTBitmap) {
        super.init(crbay, wt, wTBitmap);
        redraw();
    }

    @Override // rbay.cControl
    void delete() {
        super.delete();
        this.mdDrop.deleteFromGameCam();
        this.mdDrop = null;
        statics.parent.Ship.SelectFirstSecondaryWeap();
    }
}
