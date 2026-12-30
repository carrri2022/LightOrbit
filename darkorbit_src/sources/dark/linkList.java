package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/linkList.class */
public class linkList {
    private static int iListCounter;
    private int iListID;
    private object p_root;
    private object temp;
    private object next;
    private int iNumElements;

    public linkList() {
        int i = iListCounter + 1;
        iListCounter = i;
        this.iListID = i;
        this.p_root = null;
        this.iNumElements = 0;
    }

    public void add(object objectVar) {
        if (objectVar.iParentListID <= 0 && objectVar.p_next == null && objectVar.p_prev == null) {
            objectVar.iParentListID = this.iListID;
            objectVar.p_next = null;
            objectVar.p_prev = null;
            if (this.p_root != null) {
                this.p_root.p_prev = objectVar;
                objectVar.p_next = this.p_root;
            }
            this.p_root = objectVar;
            this.iNumElements++;
        }
    }

    public void update() {
        this.temp = this.p_root;
        while (this.temp != null) {
            this.next = this.temp.p_next;
            if (this.temp.updateable) {
                this.temp.update();
            }
            if (this.temp.killme) {
                remove(this.temp);
                this.temp.destruct();
                if (this.temp.deleteMe) {
                    this.temp.delete();
                }
            }
            this.temp = this.next;
        }
    }

    public void delete() {
        this.temp = this.p_root;
        while (this.temp != null) {
            object objectVar = this.temp.p_next;
            remove(this.temp);
            this.temp.delete();
            this.temp = objectVar;
        }
        this.next = null;
        this.p_root = null;
    }

    public void remove(object objectVar) {
        if (objectVar == null) {
            return;
        }
        objectVar.iParentListID = -1;
        if (objectVar != this.p_root) {
            objectVar.p_prev.p_next = objectVar.p_next;
        } else {
            this.p_root = objectVar.p_next;
        }
        if (objectVar.p_next != null) {
            objectVar.p_next.p_prev = objectVar.p_prev;
        }
        objectVar.p_next = null;
        objectVar.p_prev = null;
        this.iNumElements--;
    }
}
