package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/iInputBoxCallback.class */
public interface iInputBoxCallback {
    public static final int RT_STRING = 0;
    public static final int RT_CHAR = 1;
    public static final int RT_INT = 2;
    public static final int RT_FLOAT = 3;

    void Input(String str);

    void Input(char c);
}
