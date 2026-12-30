package util;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/ArrayList.class */
public class ArrayList {
    private Object[] data;
    private Object tObj;
    private int iLastElement;
    private int iMaxSize;

    public Object pop() {
        if (this.iLastElement < 0) {
            return null;
        }
        this.tObj = this.data[this.iLastElement];
        Object[] objArr = this.data;
        int i = this.iLastElement;
        this.iLastElement = i - 1;
        objArr[i] = null;
        return this.tObj;
    }

    public void ensureCapacity(int i) {
        if (this.iMaxSize < i) {
            this.iMaxSize = i;
            Object[] objArr = new Object[this.iMaxSize];
            System.arraycopy(this.data, 0, objArr, 0, this.iLastElement + 1);
            this.data = objArr;
        }
    }

    public ArrayList() {
        this(5);
    }

    public ArrayList(int i) {
        this.iMaxSize = i;
        this.iLastElement = -1;
        this.data = new Object[this.iMaxSize];
    }

    public Object peek() {
        if (this.iLastElement < 0) {
            return null;
        }
        return this.data[this.iLastElement];
    }

    public void removeAllElements() {
        this.iLastElement = -1;
        for (int i = 0; i < this.iMaxSize; i++) {
            this.data[i] = null;
        }
    }

    public int size() {
        return this.iLastElement + 1;
    }

    public void push(Object obj) {
        if (this.iLastElement + 1 >= this.iMaxSize) {
            this.iMaxSize *= 2;
            Object[] objArr = new Object[this.iMaxSize];
            System.arraycopy(this.data, 0, objArr, 0, this.iLastElement + 1);
            this.data = objArr;
        }
        Object[] objArr2 = this.data;
        int i = this.iLastElement + 1;
        this.iLastElement = i;
        objArr2[i] = obj;
    }

    public boolean isEmpty() {
        return this.iLastElement < 0;
    }
}
