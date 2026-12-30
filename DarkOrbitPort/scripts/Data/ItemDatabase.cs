using System;
using System.Collections.Generic;
using System.Globalization;

namespace DarkOrbitPort.Data
{
    /// <summary>One row of items.dat (weapon, shield, engine, hull, secondary or cargo pod).</summary>
    public sealed class ItemDef
    {
        public int Id;
        public int GridX, GridY, GridH;
        public string Icon;
        public string[] Models = new string[4];
        public string Texture;
        public int R = 255, G = 255, B = 255;
        public string ShotTexture;
        public string ShotAlpha;
        public string Sound1, Sound2;
        public float FlareOffset;
        public float Cost;
        public string Name = "";
        public string Desc = "";
        public float Damage, Delay, Energy, Range, MaxVel, MinVel, TurnVel, Accel, StrafeVel, Recharge, Hp, Res, MassAdjust;

        public bool IsPrimary => Id >= 101 && Id <= 109;
        public bool IsSecondary => Id >= 201 && Id <= 210;
        public bool IsShield => Id >= 400 && Id <= 404;
        public bool IsEngine => Id >= 500 && Id <= 504;
        public bool IsHull => Id >= 601 && Id <= 604;
        public bool IsCargo => Id == 801 || Id == 802;
        public bool IsWeapon => IsPrimary || IsSecondary;

        /// <summary>Camera/beam weapons do not spawn travelling projectiles.</summary>
        public bool IsBeamWeapon => Id == 102 || Id == 108;
        public bool IsInstantWeapon => Id == 104;
        public bool IsChargeWeapon => Id == 106;
        public bool IsAreaWeapon => Id == 107;
        public bool IsDroppedModel => Id == 109;
    }

    public sealed class ItemDatabase
    {
        public readonly Dictionary<int, ItemDef> Items = new Dictionary<int, ItemDef>();
        public readonly List<ItemDef> All = new List<ItemDef>();

        public ItemDef Get(int id) => Items.TryGetValue(id, out var it) ? it : null;

        public static ItemDatabase Load(string text)
        {
            var db = new ItemDatabase();
            var rows = WdatParser.ParseCsv(text);
            if (rows.Count == 0) return db;
            // header: item,igridx,igridy,igridh,icon,model,model2,model3,model4,texture,R,G,B,shotTexture,
            //         shotAlpha,sound1,sound2,flareoffset,cost,name,desc,dmg,del,energy,range,maxvel,minvel,
            //         turnvel,accel,strafevel,recharge,hp,res,massadjust
            const int Expected = 34;
            const int Tail = 13; // numeric columns after desc
            for (int r = 1; r < rows.Count; r++)
            {
                var f = rows[r];
                if (f.Length < Expected) continue;
                if (!int.TryParse(f[0].Trim(), NumberStyles.Integer, CultureInfo.InvariantCulture, out int id)) continue;
                string[] cols;
                if (f.Length == Expected)
                {
                    cols = f;
                }
                else
                {
                    // Unquoted commas inside the description shift the trailing numeric columns.
                    cols = new string[Expected];
                    Array.Copy(f, 0, cols, 0, 20);
                    int descParts = f.Length - Expected;
                    cols[20] = string.Join(",", f, 20, 1 + descParts);
                    Array.Copy(f, 21 + descParts, cols, 21, Tail);
                }

                var it = new ItemDef
                {
                    Id = id,
                    GridX = WdatParser.I(cols[1]),
                    GridY = WdatParser.I(cols[2]),
                    GridH = WdatParser.I(cols[3]),
                    Icon = WdatParser.S(cols[4]),
                    Models = new[]
                    {
                        WdatParser.S(cols[5]), WdatParser.S(cols[6]), WdatParser.S(cols[7]), WdatParser.S(cols[8])
                    },
                    Texture = WdatParser.S(cols[9]),
                    R = WdatParser.I(cols[10], 255),
                    G = WdatParser.I(cols[11], 255),
                    B = WdatParser.I(cols[12], 255),
                    ShotTexture = WdatParser.S(cols[13]),
                    ShotAlpha = WdatParser.S(cols[14]),
                    Sound1 = WdatParser.S(cols[15]),
                    Sound2 = WdatParser.S(cols[16]),
                    FlareOffset = WdatParser.F(cols[17]),
                    Cost = WdatParser.F(cols[18]),
                    Name = cols[19].Trim(),
                    Desc = cols[20].Trim(),
                    Damage = WdatParser.F(cols[21]),
                    Delay = WdatParser.F(cols[22]),
                    Energy = WdatParser.F(cols[23]),
                    Range = WdatParser.F(cols[24]),
                    MaxVel = WdatParser.F(cols[25]),
                    MinVel = WdatParser.F(cols[26]),
                    TurnVel = WdatParser.F(cols[27]),
                    Accel = WdatParser.F(cols[28]),
                    StrafeVel = WdatParser.F(cols[29]),
                    Recharge = WdatParser.F(cols[30]),
                    Hp = WdatParser.F(cols[31]),
                    Res = WdatParser.F(cols[32]),
                    MassAdjust = WdatParser.F(cols[33]),
                };
                db.Items[id] = it;
                db.All.Add(it);
            }
            return db;
        }
    }

    /// <summary>Per-ship equipment mount layout from bayconfig.dat.</summary>
    public sealed class ShipSlots
    {
        public int ShipId;
        public string[] Guns = new string[4];     // g1..g4  (primary weapon mounts)
        public string[] Mods = new string[3];     // m1..m3  (secondary weapon mounts)
        public string[] Equip = new string[4];    // e1..e4
        public string Engine, Shield, Hull;

        public int GunCount
        {
            get
            {
                int c = 0;
                foreach (var g in Guns) if (!string.IsNullOrEmpty(g) && g != "-1") c++;
                return c;
            }
        }
    }

    public static class BayConfig
    {
        public static Dictionary<int, ShipSlots> Load(string text)
        {
            var result = new Dictionary<int, ShipSlots>();
            var rows = WdatParser.ParseCsv(text);
            if (rows.Count == 0) return result;
            for (int r = 1; r < rows.Count; r++)
            {
                var f = rows[r];
                if (f.Length < 15) continue;
                if (!int.TryParse(f[0].Trim(), out int id)) continue;
                var s = new ShipSlots { ShipId = id };
                for (int i = 0; i < 4; i++) s.Guns[i] = f[1 + i].Trim();
                for (int i = 0; i < 3; i++) s.Mods[i] = f[5 + i].Trim();
                for (int i = 0; i < 4; i++) s.Equip[i] = f[8 + i].Trim();
                s.Engine = f[12].Trim();
                s.Shield = f[13].Trim();
                s.Hull = f[14].Trim();
                result[id] = s;
            }
            return result;
        }
    }
}
