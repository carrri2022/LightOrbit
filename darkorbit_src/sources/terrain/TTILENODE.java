package terrain;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/TTILENODE.class */
public class TTILENODE {
    TTILENODE[] children;
    TTILEDEF tileRef;
    int childCount;

    public final TTILENODE getChild(int i) {
        if (this.children[i] == null) {
            this.children[i] = new TTILENODE(this.childCount);
        }
        return this.children[i];
    }

    public TTILENODE(int i) {
        this.childCount = i;
        this.children = new TTILENODE[this.childCount];
    }
}
