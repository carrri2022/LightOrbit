package dark;

import java.util.Hashtable;
import pStats.cEquipPlacementStats;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTFile;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/Script.class */
public class Script {
    static final int STATE_READVAL = 1;
    static final int STATE_READDATA = 2;
    WTFile fp;
    private boolean loaded;
    int m_tabstops;
    final boolean DEBUG = false;
    ScriptElement m_mainRoot = new ScriptElement(this, "", "root");
    private String lastError = "no error";

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/Script$ScriptElement.class */
    class ScriptElement {
        private String m_name;
        private String m_data;
        private int m_childCount;
        public ScriptElement next;
        public ScriptElement root;
        public ScriptElement prev;
        public ScriptElement parent;
        public ScriptElement current;
        Hashtable childhash;
        final Script this$0;

        public ScriptElement getElement(String str) {
            String string = "";
            int length = str.length();
            for (int i = 0; i < length && str.charAt(i) != '/'; i++) {
                string = new StringBuffer().append(string).append(str.charAt(i)).toString();
            }
            if (string.length() <= 0) {
                return this;
            }
            ScriptElement scriptElement = (ScriptElement) this.childhash.get(string);
            if (scriptElement != null) {
                return scriptElement.getElement(str.length() > scriptElement.m_name.length() ? str.substring(scriptElement.m_name.length() + 1) : "");
            }
            return null;
        }

        public ScriptElement(Script script, String str, String str2) {
            this.this$0 = script;
            script.getClass();
            this.m_name = str;
            this.m_data = str2;
            this.m_childCount = 0;
            if (script.DEBUG) {
                System.out.println(new StringBuffer().append("SCRIPT: new [").append(this.m_name).append("][").append(this.m_data).append("]").toString());
            }
            this.childhash = new Hashtable();
            this.current = null;
            this.prev = null;
            this.next = null;
            this.root = null;
            this.parent = null;
        }

        public ScriptElement getChildAt(int i) {
            int i2 = 0;
            for (ScriptElement scriptElement = this.root; scriptElement != null; scriptElement = scriptElement.next) {
                if (i2 == i) {
                    return scriptElement;
                }
                i2++;
            }
            return null;
        }

        public void makeBetter() {
            ScriptElement scriptElement = this.root;
            while (true) {
                ScriptElement scriptElement2 = scriptElement;
                if (scriptElement2 == null) {
                    return;
                }
                this.childhash.put(scriptElement2.m_name, scriptElement2);
                scriptElement2.makeBetter();
                scriptElement = scriptElement2.next;
            }
        }

        public String getChildName(int i) {
            ScriptElement childAt = getChildAt(i);
            if (childAt != null) {
                return childAt.getName();
            }
            return null;
        }

        private boolean containsSpace(String str) {
            int length = str.length();
            for (int i = 0; i < length; i++) {
                if (str.charAt(i) == ' ') {
                    return true;
                }
            }
            return false;
        }

        public String getData() {
            return this.m_data;
        }

        public void addElement(ScriptElement scriptElement) {
            if (this.current == null) {
                this.root = scriptElement;
                scriptElement.prev = null;
            } else {
                scriptElement.prev = this.current;
                scriptElement.next = null;
                this.current.next = scriptElement;
            }
            this.current = scriptElement;
            this.current.parent = this;
            this.m_childCount++;
        }

        public int getChildCount() {
            return this.m_childCount;
        }

        public float getFVal() {
            try {
                return Float.valueOf(this.m_data).floatValue();
            } catch (Exception unused) {
                return 0.0f;
            }
        }

        public void setData(String str) {
            this.m_data = new String(str);
        }

        public String getSetting(String str) {
            ScriptElement element = getElement(str);
            if (element != null) {
                return element.getData();
            }
            return null;
        }

        public float getSettingValue(String str) {
            ScriptElement element = getElement(str);
            if (element != null) {
                return element.getFVal();
            }
            return 0.0f;
        }

        public String getFileDesc() {
            String string = "";
            for (int i = 0; i < this.this$0.m_tabstops; i++) {
                string = new StringBuffer().append(string).append("    ").toString();
            }
            if (this != this.this$0.m_mainRoot) {
                string = containsSpace(this.m_name) ? new StringBuffer().append(string).append("\"").append(this.m_name).append("\"").toString() : new StringBuffer().append(string).append(this.m_name).toString();
                if (this.m_data != null && this.m_data.length() > 0) {
                    string = containsSpace(this.m_data) ? new StringBuffer().append(string).append(" = \"").append(this.m_data).append("\"").toString() : new StringBuffer().append(string).append(" = ").append(this.m_data).toString();
                }
            }
            if (this.m_childCount > 0) {
                if (this != this.this$0.m_mainRoot) {
                    String string2 = new StringBuffer().append(string).append("\n").toString();
                    for (int i2 = 0; i2 < this.this$0.m_tabstops; i2++) {
                        string2 = new StringBuffer().append(string2).append("    ").toString();
                    }
                    string = new StringBuffer().append(string2).append("{\n").toString();
                    this.this$0.m_tabstops++;
                }
                ScriptElement scriptElement = this.root;
                while (true) {
                    ScriptElement scriptElement2 = scriptElement;
                    if (scriptElement2 == null) {
                        break;
                    }
                    string = new StringBuffer().append(string).append(scriptElement2.getFileDesc()).toString();
                    scriptElement = scriptElement2.next;
                }
                if (this != this.this$0.m_mainRoot) {
                    Script script = this.this$0;
                    script.m_tabstops--;
                    for (int i3 = 0; i3 < this.this$0.m_tabstops; i3++) {
                        string = new StringBuffer().append(string).append("    ").toString();
                    }
                    string = new StringBuffer().append(string).append("}\n").toString();
                }
            } else {
                string = new StringBuffer().append(string).append(";\n").toString();
            }
            return string;
        }

        public String getName() {
            return this.m_name;
        }
    }

    public String setScriptElementData(String str, String str2) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element == null) {
            return "";
        }
        String data = element.getData();
        element.setData(str2);
        return data;
    }

    public int getScriptChildCount(String str) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            return element.getChildCount();
        }
        return -1;
    }

    public int getScriptChildCount(String str, int i) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element = element.getChildAt(i);
        }
        if (element != null) {
            return element.getChildCount();
        }
        return -1;
    }

    public void addScriptElement(String str, String str2, String str3) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element.addElement(new ScriptElement(this, str2, str3));
        }
    }

    public String getScriptSetting(String str) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            return element.getData();
        }
        return null;
    }

    public int getScriptSettingInt(String str) {
        int iIntValue;
        try {
            iIntValue = Integer.valueOf(getScriptSetting(str)).intValue();
        } catch (Exception unused) {
            iIntValue = 0;
        }
        return iIntValue;
    }

    public String getScriptSetting(String str, int i) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element = element.getChildAt(i);
        }
        if (element != null) {
            return element.getData();
        }
        return null;
    }

    public String getScriptText() {
        this.m_tabstops = 0;
        return this.m_mainRoot.getFileDesc();
    }

    public String getScriptSettingChildName(String str, int i) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element = element.getChildAt(i);
        }
        if (element != null) {
            return element.getName();
        }
        return null;
    }

    public ScriptElement getScriptElement(String str) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            return element;
        }
        return null;
    }

    public boolean isLoaded() {
        if (!this.loaded) {
            this.loaded = this.fp.isLoaded();
            if (this.loaded) {
                ScriptElement scriptElement = this.m_mainRoot;
                char c = 1;
                boolean z = false;
                boolean z2 = false;
                String string = "";
                String string2 = "";
                while (!this.fp.eof()) {
                    char c2 = (char) this.fp.readByte();
                    if (z) {
                        switch (c2) {
                            case '\"':
                                z = false;
                                break;
                            default:
                                switch (c) {
                                    case 1:
                                        string = new StringBuffer().append(string).append(c2).toString();
                                        break;
                                    case 2:
                                        string2 = new StringBuffer().append(string2).append(c2).toString();
                                        break;
                                }
                                break;
                        }
                    } else {
                        switch (c2) {
                            case '\t':
                            case '\n':
                            case cEquipPlacementStats.HULL /* 13 */:
                            case ' ':
                                break;
                            case '\"':
                                z = true;
                                break;
                            case '#':
                                while (c2 != '\n' && !this.fp.eof()) {
                                    c2 = (char) this.fp.readByte();
                                }
                                break;
                            case '$':
                                z2 = true;
                                break;
                            case ';':
                                switch (c) {
                                    case 1:
                                        if (z2) {
                                            z2 = false;
                                            string = getScriptSetting(string);
                                        }
                                        scriptElement.addElement(new ScriptElement(this, string, ""));
                                        string2 = "";
                                        string = "";
                                        c = 1;
                                        break;
                                    case 2:
                                        if (z2) {
                                            z2 = false;
                                            string2 = getScriptSetting(string2);
                                        }
                                        c = 1;
                                        scriptElement.addElement(new ScriptElement(this, string, string2));
                                        string2 = "";
                                        string = "";
                                        break;
                                }
                                break;
                            case '=':
                                if (z2) {
                                    string = getScriptSetting(string);
                                    z2 = false;
                                }
                                switch (c) {
                                    case 1:
                                        c = 2;
                                        break;
                                }
                                break;
                            case '{':
                                switch (c) {
                                    case 1:
                                        if (z2) {
                                            z2 = false;
                                            string = getScriptSetting(string);
                                        }
                                        ScriptElement scriptElement2 = new ScriptElement(this, string, "");
                                        scriptElement.addElement(scriptElement2);
                                        string2 = "";
                                        string = "";
                                        c = 1;
                                        scriptElement = scriptElement2;
                                        break;
                                    case 2:
                                        if (z2) {
                                            z2 = false;
                                            string2 = getScriptSetting(string2);
                                        }
                                        ScriptElement scriptElement3 = new ScriptElement(this, string, string2);
                                        scriptElement.addElement(scriptElement3);
                                        string2 = "";
                                        string = "";
                                        c = 1;
                                        scriptElement = scriptElement3;
                                        break;
                                }
                                break;
                            case '}':
                                switch (c) {
                                    case 1:
                                        if (scriptElement.parent != null) {
                                            scriptElement = scriptElement.parent;
                                        }
                                        break;
                                    case 2:
                                        if (scriptElement.parent != null) {
                                            scriptElement = scriptElement.parent;
                                        }
                                        break;
                                }
                                break;
                            default:
                                switch (c) {
                                    case 1:
                                        string = new StringBuffer().append(string).append(c2).toString();
                                        break;
                                    case 2:
                                        string2 = new StringBuffer().append(string2).append(c2).toString();
                                        break;
                                }
                                break;
                        }
                    }
                }
                this.fp.close();
                this.fp = null;
                if (z) {
                    this.lastError = "error reading the file, the file has unmatched \"\"'s";
                    return false;
                }
                this.m_mainRoot.makeBetter();
                return true;
            }
        }
        return this.loaded;
    }

    public ScriptElement getScriptElement(String str, int i) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element = element.getChildAt(i);
        }
        if (element != null) {
            return element;
        }
        return null;
    }

    public float getScriptValue(String str) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            return element.getFVal();
        }
        return 0.0f;
    }

    public float getScriptValue(String str, int i) {
        ScriptElement element = this.m_mainRoot.getElement(str.substring(1));
        if (element != null) {
            element = element.getChildAt(i);
        }
        if (element != null) {
            return element.getFVal();
        }
        return 0.0f;
    }

    public String getLastError() {
        return this.lastError;
    }

    public boolean addScriptFile(WT wt, String str) {
        this.fp = wt.readFile(str, statics.READ_TYPE);
        if (this.fp != null) {
            return true;
        }
        this.lastError = "Couldn't load script file!";
        return false;
    }
}
