package pStats;

import dark.statics;
import java.util.StringTokenizer;
import java.util.Vector;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTFile;
import wildtangent.webdriver.WTObject;
import wildtangent.webdriver.WTOnLoadEvent;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/config_t.class */
public class config_t implements WTOnLoadEvent {
    private Vector entries = new Vector();
    private boolean loaded;
    private int file_type;
    private configLoadEvent cle;
    public static final int CFG_TAGVAL_FILE = 1;
    public static final int CFG_CSV_FILE = 2;
    public static final int CFG_CSV_STRING = 3;
    WTFile darkfileref;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/pStats/config_t$entry_t.class */
    public class entry_t {
        String tag;
        String val;
        config_t cfg;
        final config_t this$0;

        public String toString() {
            return new StringBuffer().append(this.tag).append("=").append(this.val).toString();
        }

        entry_t(config_t config_tVar, String str, String str2) {
            this.this$0 = config_tVar;
            config_tVar.getClass();
            this.tag = null;
            this.val = null;
            this.cfg = null;
            this.tag = str;
            this.val = str2;
        }

        entry_t(config_t config_tVar, String str, String str2, String str3) {
            this.this$0 = config_tVar;
            config_tVar.getClass();
            this.tag = null;
            this.val = null;
            this.cfg = null;
            this.tag = str;
            this.val = null;
            this.cfg = new config_t();
            this.cfg.addEntry(str2, str3);
        }

        entry_t(config_t config_tVar, String str, String str2, String str3, String str4) {
            this.this$0 = config_tVar;
            config_tVar.getClass();
            this.tag = null;
            this.val = null;
            this.cfg = null;
            this.tag = str;
            this.val = null;
            this.cfg = new config_t();
            this.cfg.addEntry(str2, str3, str4);
        }

        entry_t(config_t config_tVar, String str, config_t config_tVar2) {
            this.this$0 = config_tVar;
            config_tVar.getClass();
            this.tag = null;
            this.val = null;
            this.cfg = null;
            this.tag = str;
            this.val = null;
            this.cfg = config_tVar2;
        }

        public String getTag() {
            return this.tag;
        }

        public String getString(String str) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getString(str);
        }

        public String getString(String str, String str2) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getString(str, str2);
        }

        public String getString(String str, String str2, String str3) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getString(str, str2, str3);
        }

        public config_t getConfig() {
            return this.cfg;
        }

        public config_t getConfig(String str) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getConfig(str);
        }

        public config_t getConfig(String str, String str2) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getConfig(str, str2);
        }

        public config_t getConfig(String str, String str2, String str3) {
            if (this.cfg == null) {
                return null;
            }
            return this.cfg.getConfig(str, str2, str3);
        }

        public boolean isLoaded() {
            return this.cfg != null && this.cfg.isLoaded();
        }

        public boolean tagEquals(String str) {
            return this.tag.equalsIgnoreCase(str);
        }

        public boolean tagValEquals(String str, String str2) {
            return tagEquals(str) && valEquals(str2);
        }

        public void dump() {
            if (this.cfg != null) {
                System.out.print(new StringBuffer().append(this.tag).append(":").toString());
                this.cfg.dump();
            }
            if (this.val != null) {
                System.out.print(new StringBuffer().append(this.tag).append("=").append(this.val).append("\n").toString());
            }
        }

        public void fini() {
            if (this.cfg != null) {
                this.cfg.unload();
            }
            this.tag = null;
            this.val = null;
        }

        public String getVal() {
            return this.val;
        }

        public boolean valEquals(String str) {
            return this.val != null && this.val.equalsIgnoreCase(str);
        }

        public boolean hasVal() {
            return this.val != null;
        }
    }

    public char getChar(String str) {
        return getChar(str, '0');
    }

    public char getChar(String str, char c) {
        String string = getString(str, null);
        return string == null ? c : string.toCharArray()[0];
    }

    public void onLoadComplete(WTObject wTObject) {
        if (this.loaded) {
            return;
        }
        switch (this.file_type) {
            case 2:
                loadCSV(this.darkfileref);
                break;
        }
        this.loaded = true;
        if (this.cle != null) {
            this.cle.notifyConfigLoaded(this);
        }
    }

    public void unload() {
        try {
            int size = this.entries.size();
            for (int i = 0; i < size; i++) {
                ((entry_t) this.entries.elementAt(i)).fini();
            }
            this.entries.removeAllElements();
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("Caught exception while unloading config: ").append(e).toString());
        }
        this.cle = null;
    }

    public entry_t getEntry(int i) {
        if (i >= this.entries.size()) {
            return null;
        }
        return (entry_t) this.entries.elementAt(i);
    }

    public entry_t getEntry(String str) {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                return (entry_t) this.entries.elementAt(i);
            }
        }
        return null;
    }

    public boolean loadCSV(WT wt, String str) {
        WTFile file;
        this.file_type = 2;
        if (str == null || str.length() < 1 || (file = wt.readFile(str, statics.READ_TYPE)) == null) {
            return false;
        }
        this.darkfileref = file;
        file.setOnLoad(this);
        return true;
    }

    public boolean loadCSV(WTFile wTFile) {
        try {
            Vector vector = null;
            new String();
            while (!wTFile.eof()) {
                String line = wTFile.readLine();
                if (line != null && line.length() >= 1) {
                    StringTokenizer stringTokenizer = new StringTokenizer(line, ",\n");
                    if (stringTokenizer.hasMoreTokens()) {
                        String strNextToken = stringTokenizer.nextToken();
                        if (vector == null) {
                            vector = new Vector();
                            while (stringTokenizer.hasMoreTokens()) {
                                vector.addElement(stringTokenizer.nextToken());
                            }
                        } else {
                            config_t config_tVar = new config_t();
                            for (int i = 1; i <= vector.size(); i++) {
                                String str = (String) vector.elementAt(i - 1);
                                String strNextToken2 = !stringTokenizer.hasMoreTokens() ? "" : stringTokenizer.nextToken();
                                if (strNextToken2.startsWith("\"")) {
                                    String strSubstring = strNextToken2.substring(1);
                                    while (stringTokenizer.hasMoreElements()) {
                                        strSubstring = strSubstring.concat(new StringBuffer().append(",").append(stringTokenizer.nextToken()).toString());
                                        if (strSubstring.endsWith("\"")) {
                                            break;
                                        }
                                    }
                                    strNextToken2 = strSubstring.substring(0, strSubstring.length() - 1);
                                }
                                config_tVar.addEntry(str, strNextToken2);
                            }
                            addConfig(strNextToken, config_tVar);
                        }
                    }
                }
            }
            wTFile.close();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String getString(String str) {
        return getString(str, null);
    }

    public String getString(String str, String str2) {
        int size;
        int i;
        try {
            size = this.entries.size();
        } catch (Exception e) {
            System.out.println(new StringBuffer().append("\nconfig_t: Caught exception while getting string ").append(e).toString());
        }
        for (i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                return ((entry_t) this.entries.elementAt(i)).val;
            }
            return str2;
        }
        return str2;
    }

    public String getString(String str, String str2, String str3) {
        config_t config = getConfig(str);
        return config == null ? str3 : config.getString(str2, str3);
    }

    public String getString(String str, String str2, String str3, String str4) {
        config_t config;
        config_t config2 = getConfig(str);
        if (config2 != null && (config = config2.getConfig(str2)) != null) {
            return config.getString(str3, str4);
        }
        return str4;
    }

    public config_t getConfig(String str) {
        try {
            int size = this.entries.size();
            for (int i = 0; i < size; i++) {
                if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                    return ((entry_t) this.entries.elementAt(i)).cfg;
                }
            }
            return null;
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("config_t: Caught exception while getting config(1) ").append(e).toString());
            return null;
        }
    }

    public config_t getConfig(String str, String str2) {
        try {
            int size = this.entries.size();
            for (int i = 0; i < size; i++) {
                if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                    return ((entry_t) this.entries.elementAt(i)).getConfig(str2);
                }
            }
            return null;
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("config_t: Caught exception while getting config(2) ").append(e).toString());
            return null;
        }
    }

    public config_t getConfig(int i) {
        try {
            if (i < this.entries.size()) {
                return ((entry_t) this.entries.elementAt(i)).cfg;
            }
            return null;
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("config_t: Caught exception while getting config(int) ").append(e).toString());
            return null;
        }
    }

    public config_t getConfig(String str, String str2, String str3) {
        try {
            int size = this.entries.size();
            for (int i = 0; i < size; i++) {
                if (((entry_t) this.entries.elementAt(i)).tagEquals(str) && ((entry_t) this.entries.elementAt(i)).cfg != null && ((entry_t) this.entries.elementAt(i)).cfg.tagEqualsVal(str2, str3)) {
                    return ((entry_t) this.entries.elementAt(i)).cfg;
                }
            }
            return null;
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("config_t: Caught exception while getting config(3) ").append(e).toString());
            return null;
        }
    }

    public config_t getConfig(String str, String str2, String str3, String str4) {
        try {
            int size = this.entries.size();
            for (int i = 0; i < size; i++) {
                if (((entry_t) this.entries.elementAt(i)).tagEquals(str) && ((entry_t) this.entries.elementAt(i)).cfg != null) {
                    return ((entry_t) this.entries.elementAt(i)).cfg.getConfig(str2, str3, str4);
                }
            }
            return null;
        } catch (Exception e) {
            System.out.print(new StringBuffer().append("config_t: Caught exception while getting config(4) ").append(e).toString());
            return null;
        }
    }

    public float getFloat(String str) {
        return getFloat(str, 0.0f);
    }

    public float getFloat(String str, float f) {
        String string = getString(str, null);
        if (string == null) {
            return f;
        }
        float fFloatValue = f;
        try {
            fFloatValue = Float.valueOf(string).floatValue();
        } catch (Exception unused) {
            System.out.println(new StringBuffer().append("Couldn't get float for tag ").append(str).append(" val=").append(fFloatValue).toString());
        }
        return fFloatValue;
    }

    public float getFloat(String str, String str2, float f) {
        config_t config = getConfig(str);
        return config == null ? f : config.getFloat(str2, f);
    }

    public float getFloat(String str, String str2, String str3, float f) {
        config_t config;
        config_t config2 = getConfig(str);
        if (config2 != null && (config = config2.getConfig(str2)) != null) {
            return config.getFloat(str3, f);
        }
        return f;
    }

    public boolean entryExists(String str) {
        return getEntry(str) != null;
    }

    public void addConfig(String str, config_t config_tVar) {
        this.entries.addElement(new entry_t(this, str, config_tVar));
    }

    public boolean destroyEntry(String str) {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                ((entry_t) this.entries.elementAt(i)).fini();
                this.entries.removeElementAt(i);
                return true;
            }
        }
        return false;
    }

    public boolean getBool(String str) {
        return getBool(str, false);
    }

    public boolean getBool(String str, boolean z) {
        String string = getString(str, null);
        return string == null ? z : Boolean.valueOf(string).booleanValue();
    }

    public boolean getBool(String str, String str2, boolean z) {
        config_t config = getConfig(str);
        return config == null ? z : config.getBool(str2, z);
    }

    public boolean getBool(String str, String str2, String str3, boolean z) {
        config_t config;
        config_t config2 = getConfig(str);
        if (config2 != null && (config = config2.getConfig(str2)) != null) {
            return config.getBool(str3, z);
        }
        return z;
    }

    public config_t() {
    }

    public config_t(WT wt, String str, int i, configLoadEvent configloadevent) {
        this.cle = configloadevent;
        switch (i) {
            case 2:
                loadCSV(wt, str);
                break;
            default:
                System.out.println(new StringBuffer().append("Type ").append(i).append(" not supported.").toString());
                break;
        }
    }

    public int getInt(String str) {
        return getInt(str, 0);
    }

    public int getInt(String str, int i) {
        String string = getString(str, null);
        if (string == null) {
            return i;
        }
        int iIntValue = i;
        try {
            iIntValue = Integer.valueOf(string).intValue();
        } catch (Exception unused) {
            System.out.println(new StringBuffer().append("Couldn't get int for tag ").append(str).append(" val=").append(iIntValue).toString());
        }
        return iIntValue;
    }

    public int getInt(String str, String str2, int i) {
        config_t config = getConfig(str);
        return config == null ? i : config.getInt(str2, i);
    }

    public int getInt(String str, String str2, String str3, int i) {
        config_t config;
        config_t config2 = getConfig(str);
        if (config2 != null && (config = config2.getConfig(str2)) != null) {
            return config.getInt(str3, i);
        }
        return i;
    }

    public int getEntryCount() {
        return this.entries.size();
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public boolean removeEntry(String str) {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagEquals(str)) {
                this.entries.removeElementAt(i);
                return true;
            }
        }
        return false;
    }

    public boolean removeEntry(String str, String str2) {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagEquals(str) && ((entry_t) this.entries.elementAt(i)).cfg != null) {
                return ((entry_t) this.entries.elementAt(i)).cfg.removeEntry(str2);
            }
        }
        return false;
    }

    public void dump() {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            ((entry_t) this.entries.elementAt(i)).dump();
        }
    }

    public void addEntry(entry_t entry_tVar) {
        this.entries.addElement(entry_tVar);
    }

    public void addEntry(String str, config_t config_tVar) {
        this.entries.addElement(new entry_t(this, str.trim(), config_tVar));
    }

    public void addEntry(String str, String str2) {
        this.entries.addElement(new entry_t(this, str.trim(), str2.trim()));
    }

    public void addEntry(String str, String str2, String str3) {
        this.entries.addElement(new entry_t(this, str.trim(), str2.trim(), str3.trim()));
    }

    public boolean tagEqualsVal(String str, String str2) {
        int size = this.entries.size();
        for (int i = 0; i < size; i++) {
            if (((entry_t) this.entries.elementAt(i)).tagValEquals(str, str2)) {
                return true;
            }
        }
        return false;
    }
}
