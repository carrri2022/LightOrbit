package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/ItemList.class */
public class ItemList {
    private Item temp;
    public Item p_root = null;
    int numWeaps = 0;

    public Item getItem(int i, int i2, boolean z) {
        try {
            this.temp = this.p_root;
            while (this.temp != null) {
                if (this.temp.itemId.id == i && this.temp.itemId.ammo == i2) {
                    if (z) {
                        remove(this.temp);
                    }
                    return this.temp;
                }
                this.temp = this.temp.p_next;
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public void add(Item item) {
        if (item == null) {
            return;
        }
        item.p_next = null;
        item.p_prev = null;
        this.temp = this.p_root;
        Item item2 = this.p_root;
        while (this.temp != null) {
            item2 = this.temp;
            if (this.temp.itemId.id > item.itemId.id) {
                break;
            }
            this.temp = this.temp.p_next;
            if (this.temp == null) {
                item.p_prev = item2;
                item2.p_next = item;
                item2 = null;
            }
        }
        if (item2 != null) {
            if (item2.p_prev != null) {
                item2.p_prev.p_next = item;
                item.p_prev = item2.p_prev;
            }
            item.p_next = item2;
            item2.p_prev = item;
        }
        if (item2 == this.p_root) {
            this.p_root = item;
        }
        this.numWeaps++;
    }

    public int getNumOfId(int i) {
        this.temp = this.p_root;
        int i2 = 0;
        while (this.temp != null) {
            if (this.temp.itemId.id == i) {
                i2++;
            }
            this.temp = this.temp.p_next;
        }
        return i2;
    }

    public Item getItemById(int i, boolean z) {
        this.temp = this.p_root;
        while (this.temp != null) {
            if (this.temp.itemId.id == i) {
                if (z) {
                    remove(this.temp);
                }
                return this.temp;
            }
            this.temp = this.temp.p_next;
        }
        return null;
    }

    public Item getWeap(int i) {
        this.temp = null;
        if (i < 1 || i > this.numWeaps) {
            return null;
        }
        this.temp = this.p_root;
        for (int i2 = 1; i2 < i; i2++) {
            this.temp = this.temp.p_next;
            if (this.temp == null) {
                return null;
            }
        }
        return this.temp;
    }

    public void delete() {
        this.temp = this.p_root;
        while (this.temp != null) {
            Item item = this.temp.p_next;
            remove(this.temp);
            this.temp.delete();
            this.temp = item;
        }
        this.p_root = null;
        this.numWeaps = 0;
    }

    public int getNumWeaps() {
        return this.numWeaps;
    }

    public void remove(Item item) {
        if (item.p_prev != null) {
            item.p_prev.p_next = item.p_next;
        } else {
            this.p_root = item.p_next;
        }
        if (item.p_next != null) {
            item.p_next.p_prev = item.p_prev;
        }
        item.p_next = null;
        item.p_prev = null;
        this.numWeaps--;
    }
}
