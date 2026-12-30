package dark;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/rect.class */
public class rect {
    public float x1;
    public float y1;
    public float x2;
    public float y2;

    public String printValues() {
        return new StringBuffer().append("( x1:").append(this.x1).append(", y1:").append(this.y1).append(", x2:").append(this.x2).append(", y2:").append(this.y2).append(" )").toString();
    }

    public boolean inRect(int i, int i2) {
        return ((float) i) >= this.x1 && ((float) i) <= this.x1 + this.x2 && ((float) i2) >= this.y1 && ((float) i2) <= this.y1 + this.y2;
    }

    public rect() {
    }

    public rect(float f, float f2, float f3, float f4) {
        this.x1 = f;
        this.y1 = f2;
        this.x2 = f3;
        this.y2 = f4;
    }

    public rect(int i, int i2, int i3, int i4) {
        this.x1 = i;
        this.y1 = i2;
        this.x2 = i3;
        this.y2 = i4;
    }

    public void setTo(float f, float f2, float f3, float f4) {
        this.x1 = f;
        this.y1 = f2;
        this.x2 = f3;
        this.y2 = f4;
    }

    public void setTo(int i, int i2, int i3, int i4) {
        this.x1 = i;
        this.y1 = i2;
        this.x2 = i3;
        this.y2 = i4;
    }
}
