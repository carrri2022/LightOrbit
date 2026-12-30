package menu;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/menu/cButton.class */
public class cButton {
    public int x1;
    public int y1;
    public int x2;
    public int y2;
    public int width;
    public int height;
    public int action;
    public int state;
    public int font;
    public String label;
    public boolean active;

    public cButton(String str, int i, int i2, int i3, int i4, int i5, int i6, boolean z) {
        this.label = str;
        this.font = i;
        this.x1 = i2;
        this.y1 = i3;
        this.action = i6;
        this.x2 = this.x1 + i4;
        this.y2 = this.y1 + i5;
        this.width = i4;
        this.height = i5;
        this.active = z;
    }

    public void delete() {
    }

    public boolean inBox(int i, int i2) {
        return i >= this.x1 && i <= this.x2 && i2 >= this.y1 && i2 <= this.y2;
    }
}
