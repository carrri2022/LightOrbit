using System;
using System.Collections.Generic;
using System.IO;
using System.Text.Json;
using System.Text.Json.Serialization;
using Godot;

namespace DarkOrbitPort.Core
{
    public sealed class SecondarySlotData
    {
        public int ItemId { get; set; }
        public int Ammo { get; set; }
    }

    /// <summary>Everything stored in user://savegame.json.</summary>
    public sealed class SaveData
    {
        public int Version { get; set; } = 1;
        public int Difficulty { get; set; } = 1;
        public int LevelIndex { get; set; } = 1;
        public float PosX { get; set; }
        public float PosY { get; set; }
        public float PosZ { get; set; }
        public float Heading { get; set; }

        public int HullId { get; set; } = 601;
        public int EngineId { get; set; } = 501;
        public int ShieldId { get; set; } = 401;
        public int[] Primary { get; set; } = { 101, 0, 0, 0 };
        public bool[] PrimaryEnabled { get; set; } = { true, true, true, true };
        public SecondarySlotData[] Secondary { get; set; } =
        {
            new SecondarySlotData { ItemId = 201, Ammo = 10 },
            new SecondarySlotData(),
            new SecondarySlotData(),
        };
        public List<int> Unlocked { get; set; } = new List<int>();
        public List<int> Owned { get; set; } = new List<int>();
        public int CargoBonus { get; set; }

        public int Stash { get; set; }
        public float HullResources { get; set; }
        // -1 means "not recorded" (fresh save or new game): ApplySave starts the ship
        // at MaxHull, matching player.java's fresh ship (h_hp = h_maxHp).
        public float HullHp { get; set; } = -1f;
        public float ShieldHp { get; set; }
        public float Mana { get; set; }
        public int Flags { get; set; }

        public int KillsFighter { get; set; }
        public int KillsBonker { get; set; }
        public int KillsHider { get; set; }
        public int KillsTurret { get; set; }
        public int Deaths { get; set; }
        public int TotalKills { get; set; }
        public double TimePlayed { get; set; }
        public bool BossDefeated { get; set; }
        public string SavedAt { get; set; } = "";

        // Controller settings (persisted in the same user://savegame.json).
        public int ControllerProfile { get; set; } = 0;
        public bool ControllerProfileLocked { get; set; } = false;
        public bool VibrationEnabled { get; set; } = true;
        public Dictionary<string, string> JoyBindings { get; set; } = new Dictionary<string, string>();
        public float MusicVolume { get; set; } = 0.8f;
        public float SfxVolume { get; set; } = 1f;
        public float ControllerSensitivity { get; set; } = 0.75f;
        // True when this file only stores controller settings before a game save exists.
        public bool SettingsOnly { get; set; }
    }

    /// <summary>JSON save/load in user://savegame.json (replaces util/DataStorage.java).</summary>
    public static class SaveSystem
    {
        private static readonly JsonSerializerOptions Options = new JsonSerializerOptions
        {
            WriteIndented = true,
            PropertyNameCaseInsensitive = true,
            NumberHandling = JsonNumberHandling.AllowNamedFloatingPointLiterals,
        };

        public static string SavePath => ProjectSettings.GlobalizePath("user://savegame.json");

        public static bool Exists()
        {
            try
            {
                var d = LoadRaw();
                return d != null && !d.SettingsOnly;
            }
            catch { return false; }
        }

        public static bool Save(SaveData data)
        {
            try
            {
                string path = SavePath;
                string dir = Path.GetDirectoryName(path);
                if (!string.IsNullOrEmpty(dir)) Directory.CreateDirectory(dir);
                if (!data.SettingsOnly) data.SavedAt = DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss");
                File.WriteAllText(path, JsonSerializer.Serialize(data, Options));
                return true;
            }
            catch (Exception e)
            {
                GD.PrintErr("Save failed: " + e.Message);
                return false;
            }
        }

        public static SaveData Load()
        {
            var data = LoadRaw();
            return data != null && !data.SettingsOnly ? data : null;
        }

        /// <summary>Reads savegame.json including a settings-only file (used for controller settings).</summary>
        public static SaveData LoadRaw()
        {
            try
            {
                if (!File.Exists(SavePath)) return null;
                string json = File.ReadAllText(SavePath);
                var data = JsonSerializer.Deserialize<SaveData>(json, Options);
                return data;
            }
            catch (Exception e)
            {
                GD.PrintErr("Load failed: " + e.Message);
                return null;
            }
        }

        /// <summary>Stores controller profile, vibration and joypad bindings in savegame.json.</summary>
        public static bool SaveControllerSettings(int profile, bool locked, bool vibration, Dictionary<string, string> bindings,
            float musicVolume = -1f, float sfxVolume = -1f, float sensitivity = -1f)
        {
            try
            {
                var d = LoadRaw() ?? new SaveData { SettingsOnly = true };
                d.ControllerProfile = profile;
                d.ControllerProfileLocked = locked;
                d.VibrationEnabled = vibration;
                d.JoyBindings = bindings ?? new Dictionary<string, string>();
                if (musicVolume >= 0f) d.MusicVolume = musicVolume;
                if (sfxVolume >= 0f) d.SfxVolume = sfxVolume;
                if (sensitivity >= 0f) d.ControllerSensitivity = Mathf.Clamp(sensitivity, 0.25f, 1.5f);
                return Save(d);
            }
            catch (Exception e)
            {
                GD.PrintErr("Settings save failed: " + e.Message);
                return false;
            }
        }

        public static void Delete()
        {
            try { if (File.Exists(SavePath)) File.Delete(SavePath); } catch { /* ignore */ }
        }
    }
}
