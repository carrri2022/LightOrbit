package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/collisionObject.class */
public class collisionObject extends object {
    public collisionObject(XYZ_Vector xYZ_Vector) {
        super(null, 0.0f, false);
        this.collisionCheckType = 1;
        this.collisionCheckMask = 0;
        this.collisionMask = 2;
        this.hp = 900000.0f;
        this.solid = true;
        this.mobile = false;
        this.damageOutput = -1;
    }

    @Override // dark.object
    public void update() {
        this.hp = 900000.0f;
        this.damageOutput = -1;
    }
}
