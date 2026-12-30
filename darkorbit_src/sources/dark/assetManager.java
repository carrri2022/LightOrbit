package dark;

import java.util.Enumeration;
import java.util.Hashtable;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTModel;
import wildtangent.webdriver.WTObject;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/assetManager.class */
public class assetManager {
    private Hashtable bitmaps = new Hashtable(70, 0.8f);
    private Hashtable models = new Hashtable(70, 0.8f);
    private WT Wt;

    public assetManager(WT wt) {
        this.Wt = wt;
    }

    public void destroyBitmap(String str) {
        WTBitmap wTBitmap = (WTBitmap) this.bitmaps.get(str);
        if (wTBitmap != null) {
            this.bitmaps.remove(str);
            wTBitmap.destroy();
        }
    }

    public WTBitmap getBitmap(String str) {
        if (str == null) {
            return null;
        }
        String lowerCase = str.toLowerCase();
        WTBitmap wTBitmapCreateBitmap = (WTBitmap) this.bitmaps.get(lowerCase);
        if (wTBitmapCreateBitmap == null) {
            wTBitmapCreateBitmap = this.Wt.createBitmap(lowerCase, statics.READ_TYPE);
            this.bitmaps.put(lowerCase, wTBitmapCreateBitmap);
            wTBitmapCreateBitmap.setName(lowerCase);
        }
        return wTBitmapCreateBitmap;
    }

    public WTModel getModel(String str) {
        return getModel(str, "", true);
    }

    public WTModel getModel(String str, boolean z) {
        return getModel(str, "", z);
    }

    public WTModel getModel(String str, String str2) {
        return getModel(str, str2, true);
    }

    public WTModel getModel(String str, String str2, boolean z) {
        if (str == null) {
            return null;
        }
        String lowerCase = str.toLowerCase();
        WTObject wTObjectCreateModel = (WTModel) this.models.get(lowerCase);
        if (wTObjectCreateModel == null) {
            wTObjectCreateModel = this.Wt.createModel(lowerCase);
            wTObjectCreateModel.setName(new StringBuffer().append(lowerCase).append(" preload").toString());
            wTObjectCreateModel.setName(lowerCase);
            this.models.put(lowerCase, wTObjectCreateModel);
        }
        return wTObjectCreateModel;
    }

    public void shutdown() {
        this.Wt = null;
        Enumeration enumerationElements = this.bitmaps.elements();
        while (enumerationElements.hasMoreElements()) {
            ((WTBitmap) enumerationElements.nextElement()).destroy();
        }
        this.models.clear();
        this.bitmaps.clear();
        this.bitmaps = null;
        this.models = null;
    }
}
