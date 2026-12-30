package dark;

import util.XYZ_Vector;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/dark/collectible.class */
public class collectible extends object {
    private static String soundFile;
    private float fScaleRate;
    private float fScale;
    private boolean bSpawning;

    @Override // dark.object
    public void doHitStuff(object objectVar) {
        if (!this.isdead && objectVar == statics.parent.Ship) {
            if (this.hull.h_hp <= 0.0f && this.shield.s_shieldHp <= 0.0f && this.engine.e_mana <= 0.0f && this.inventoryFlags == 0 && this.hull.h_resources <= 0.0f) {
                this.isdead = true;
            }
            if (objectVar.hull.h_hp < objectVar.hull.h_maxHp - 5.0f && this.hull.h_hp > 0.0f) {
                objectVar.hull.h_hp += this.hull.h_hp;
                if (objectVar.hull.h_hp > objectVar.hull.h_maxHp) {
                    objectVar.hull.h_hp = objectVar.hull.h_maxHp;
                }
                this.isdead = true;
            }
            if (objectVar.shield.s_shieldHp < objectVar.shield.s_maxShieldHp - 5.0f && this.shield.s_shieldHp > 0.0f) {
                objectVar.shield.s_shieldHp += this.shield.s_shieldHp;
                if (objectVar.shield.s_shieldHp > objectVar.shield.s_maxShieldHp) {
                    objectVar.shield.s_shieldHp = objectVar.shield.s_maxShieldHp;
                }
                this.isdead = true;
            }
            if (objectVar.engine.e_mana < objectVar.engine.e_maxMana - (this.engine.e_mana / 7.5f) && this.engine.e_mana > 0.0f) {
                objectVar.engine.e_mana += this.engine.e_mana;
                if (objectVar.engine.e_mana > objectVar.engine.e_maxMana) {
                    objectVar.engine.e_mana = objectVar.engine.e_maxMana;
                }
                this.isdead = true;
            }
            if (this.hull.h_resources > 0.0f && objectVar.hull.h_resources < ((player) objectVar).getHullCapacity()) {
                objectVar.hull.h_resources += this.hull.h_resources;
                if (objectVar.hull.h_resources > ((player) objectVar).getHullCapacity()) {
                    objectVar.hull.h_resources = ((player) objectVar).getHullCapacity();
                }
                this.isdead = true;
            }
            if (this.inventoryFlags > 0) {
                objectVar.inventoryFlags = this.inventoryFlags | objectVar.inventoryFlags;
                this.isdead = true;
            }
            if (this.isdead) {
                statics.parent.sounds.playSound(soundFile);
            }
        }
    }

    public collectible(XYZ_Vector xYZ_Vector, float f) {
        super(xYZ_Vector, f);
        this.solid = false;
        this.collisionMask = 16;
        this.collisionCheckMask = 0;
        I_Hull i_Hull = this.hull;
        this.hull.h_maxResources = 0;
        i_Hull.h_resources = 0;
        I_Hull i_Hull2 = this.hull;
        this.hull.h_maxHp = 0.0f;
        i_Hull2.h_hp = 0.0f;
        I_Shield i_Shield = this.shield;
        this.shield.s_maxShieldHp = 0.0f;
        i_Shield.s_shieldHp = 0.0f;
        I_Engine i_Engine = this.engine;
        this.engine.e_maxMana = 0.0f;
        i_Engine.e_mana = 0.0f;
        this.team = 3;
        this.mobile = false;
        this.radius = 10.0f;
        if (soundFile == null) {
            soundFile = statics.darkScript.getScriptSetting("/Sounds/Player/powerup");
            statics.parent.sounds.loadSound(soundFile);
        }
        this.fScaleRate = 5.0f;
        this.fScale = 1.0f;
        this.velVector.y = 15.0f;
        this.bSpawning = true;
        this.position.y += this.velVector.y * statics.timingTick;
    }

    @Override // dark.object
    public void update() {
        if (this.isdead) {
            this.heading += 40.0f * statics.timingTick;
            this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
            this.fScaleRate -= 20.0f * statics.timingTick;
            this.fScale += this.fScaleRate * statics.timingTick;
            if (this.fScale < 0.0f) {
                this.killme = true;
                return;
            } else {
                this.container.setAbsoluteScale(this.fScale);
                return;
            }
        }
        if (!this.isPositioned) {
            this.isPositioned = true;
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
        this.heading += 40.0f * statics.timingTick;
        this.container.setOrientation(0.0f, 1.0f, 0.0f, this.heading);
        if (!this.bSpawning) {
            this.hull.h_hp = this.hull.h_maxHp;
            if (MathMethods.VectorSquaredDistance(this.position, statics.parent.Ship.position) < 25.0f) {
                doHitStuff(statics.parent.Ship);
                return;
            }
            return;
        }
        if (this.position.y != statics.playHeight) {
            this.velVector.y += ((statics.playHeight - this.position.y) - this.velVector.y) * statics.timingTick * 2.0f;
            this.position.y += this.velVector.y * statics.timingTick;
            this.container.setAbsolutePosition(this.position.x, this.position.y, this.position.z);
        }
        if (Math.abs(this.position.y - statics.playHeight) >= 0.2f || this.velVector.y >= 0.0f) {
            return;
        }
        this.velVector.y = 0.0f;
        this.position.y = statics.playHeight;
        this.bSpawning = false;
    }

    @Override // dark.object
    public void destruct() {
        super.destruct();
    }

    @Override // dark.object
    public void hitFor(float f) {
    }
}
