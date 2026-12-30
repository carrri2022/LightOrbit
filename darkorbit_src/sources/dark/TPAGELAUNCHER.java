package dark;

import netscape.javascript.JSObject;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/TPAGELAUNCHER.class */
public class TPAGELAUNCHER extends Thread {
    private String pageToLaunch;
    private JSObject host;

    public TPAGELAUNCHER(JSObject jSObject, String str) {
        this.host = jSObject;
        this.pageToLaunch = str;
    }

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() {
        try {
            this.host.eval(new StringBuffer().append("launchWebPage( '").append(this.pageToLaunch).append("' );").toString());
            this.host = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
