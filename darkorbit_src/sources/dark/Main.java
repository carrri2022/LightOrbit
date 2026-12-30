package dark;

import java.applet.Applet;
import netscape.javascript.JSObject;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTConstants;
import wildtangent.webdriver.wt3dLib;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/Main.class */
public class Main extends Applet implements WTConstants {
    public static Main mref;
    public WT Wt;
    public static boolean isFullScreen = false;
    public static JSObject host;
    private boolean APPLETKILLED;
    private boolean closed;
    public static boolean bSOUNDSUPPORT;
    public static boolean bLowBandwidth;
    public float elapsedTime;
    public String GUID = "";
    public String BUYPAGE = "";
    public String VERSION = "";

    private void kill() {
        try {
            statics.end();
        } catch (Error unused) {
        } catch (Exception unused2) {
        }
    }

    private void close() {
        try {
            this.closed = true;
            host.eval("closeWindow();");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void begin(Object obj, int i) {
        try {
            System.out.println("creating Main");
            this.GUID = "02554DAA-470F-40BC-BF60-675C5BD9920F";
            this.BUYPAGE = "http://register.wildtangent.com/product_purchase.asp?pguid=02554DAA-470F-40BC-BF60-675C5BD9920F";
            this.VERSION = "02/17/2003  08:44 AM";
            mref = this;
            this.APPLETKILLED = false;
            this.elapsedTime = 0.0f;
            isFullScreen = false;
            host = JSObject.getWindow(this);
            bLowBandwidth = i <= 0;
            this.Wt = wt3dLib.getWT(obj);
            this.Wt.outDebugString("WT Object grabbed");
            this.closed = false;
            checkCompatibility();
            if (this.closed) {
                end();
                return;
            }
            System.out.println("passed compatibility check");
            if (this.Wt.checkVersion("2.1") < 0) {
                showAlert("Web Driver version too old");
                return;
            }
            this.Wt.designedForVersion("2.1");
            System.out.println("loading stuff");
            Class.forName("dark.cGameLoader").newInstance();
            this.Wt.setNotifyRenderEvent(true);
            this.Wt.setNotifyKeyboardEvent(true);
            this.Wt.setNotifyMouseEvent(1);
            this.Wt.setErrorHandling(0);
            this.Wt.setMaxFramesPerSecond(25);
            this.Wt.start();
            System.out.println("started wt");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void end() {
        if (this.APPLETKILLED) {
            return;
        }
        try {
            if (this.Wt != null) {
                this.Wt.setMouseCursorState(1);
            }
            System.out.println("ending");
            kill();
            host = null;
            mref = null;
            this.APPLETKILLED = true;
            if (this.Wt != null) {
                this.Wt.shutdown();
            }
            System.out.println("Done.");
        } catch (Error unused) {
        } catch (Exception unused2) {
        }
    }

    void showAlert(String str) {
        try {
            host.eval(new StringBuffer().append("alert(\"").append(str).append("\");").toString());
        } catch (Exception unused) {
        }
    }

    public void focus() {
        if (this.Wt != null) {
            this.Wt.focus();
        }
    }

    public void GetCookieResponse(String str) {
        statics.sCookieResponse = str;
    }

    public void beWindowed() {
        if (this.Wt != null) {
            this.Wt.restoreResolution();
        }
    }

    void wdupdatepage() {
        try {
            this.Wt.restoreResolution();
            isFullScreen = false;
            new TPAGELAUNCHER(host, "http://www.wildtangent.com/download/wdriver/").start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void checkCompatibility() {
        if (this.Wt.checkVersion("2.1") < 0) {
            showAlert("ERROR - The WildTangent webdriver is out of date.  Click OK to go to the webdriver download page, then run Dark Orbit again after you have updated your webdriver.");
            wdupdatepage();
            this.closed = true;
            this.APPLETKILLED = true;
            host = null;
            this.Wt.shutdown();
            this.Wt = null;
            mref = null;
            return;
        }
        if (this.Wt.getInitStatus(-2)) {
            showAlert("WARNING - Your desktop is set to 32 bit color. If you experience poor performance, switch to 16-bit color.");
        }
        if (this.Wt.getInitStatus(7)) {
            showAlert("ERROR - Your desktop is set to 24 bit color. Dark Orbit requires 16 or 32 bit color to run. Please change your desktop settings.");
            close();
            return;
        }
        if (this.Wt.getInitStatus(0)) {
            showAlert("ERROR - The version of DirectX you are using is out of date. Visit www.microsoft.com/directx to update.");
            close();
            return;
        }
        if (this.Wt.getInitStatus(2)) {
            showAlert("ERROR - No 3D hardware acceleration found. Your graphics card may not support 3D acceleration in the current color depth, or your DirectX version may be too old.");
            close();
        } else if (this.Wt.getInitStatus(1)) {
            showAlert("ERROR - Unsupported color depth. Must be played in 16-bit color or better.");
            close();
        } else if (!this.Wt.getInitStatus(3)) {
            bSOUNDSUPPORT = true;
        } else {
            showAlert("WARNING - Your machine does not have ADPCM support. Sounds have been disabled.");
            bSOUNDSUPPORT = false;
        }
    }
}
