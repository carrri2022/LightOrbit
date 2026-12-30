package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/trig.class */
public class trig {
    private static float[] m_sinTable = new float[360];
    private static float[] m_cosTable = new float[360];
    private static float[] m_tanTable = new float[360];
    static int i;

    public static void makeTables() {
        i = 0;
        while (i < 360) {
            m_sinTable[i] = (float) Math.sin(0.017453292519943295d * ((double) i));
            m_cosTable[i] = (float) Math.cos(0.017453292519943295d * ((double) i));
            m_tanTable[i] = (float) Math.tan(0.017453292519943295d * ((double) i));
            i++;
        }
    }

    public static float sin(float f) {
        while (f < 0.0f) {
            f += 360.0f;
        }
        return m_sinTable[((int) f) % 360];
    }

    public static float tan(float f) {
        while (f < 0.0f) {
            f += 360.0f;
        }
        return m_tanTable[((int) f) % 360];
    }

    public static float cos(float f) {
        while (f < 0.0f) {
            f += 360.0f;
        }
        return m_cosTable[((int) f) % 360];
    }
}
