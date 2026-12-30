package dark;

import java.util.Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/cCLT.class */
public class cCLT extends Thread {
    private Vector classesToLoad = new Vector(10);

    private String loadClasses() {
        if (this.classesToLoad.isEmpty()) {
            return null;
        }
        String str = (String) this.classesToLoad.elementAt(0);
        try {
            this.classesToLoad.removeElementAt(0);
            Class.forName(str);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return str;
    }

    public void QueueClass(String str) {
        this.classesToLoad.addElement(str);
    }

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() {
        do {
            try {
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        } while (loadClasses() != null);
    }
}
