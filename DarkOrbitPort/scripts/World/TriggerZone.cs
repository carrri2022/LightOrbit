using Godot;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>Runtime representation of a map Trigger (action 9/10/11/15/23/24 etc.).</summary>
    public sealed class TriggerZone
    {
        public MapObject Src;
        public string Name = "";
        public Vector3 Pos;
        public float Range;
        public int Action;
        public string Msg = "";
        public string SoundHeader = "";
        public float MsgTime;
        public bool UseOnce;
        public int ReqFlags, ExclFlags, GiveFlags;
        public int MiscInt;
        public float MiscFloat2;
        public float VecX, VecY, VecZ;
        public int UberLink;
        public int TrigLink;
        public bool Fired;
        public bool Enabled = true;
        /// <summary>Original Trigger.pressed latch: set while the ship is inside the radius,
        /// cleared after leaving so teleporter pads fire again on re-entry.</summary>
        public bool Pressed;

        /// <summary>
        /// Horizontal exit/arrival offset from TMAPOBJECT miscVec (action 13 base1
        /// triggers: ice base1 miscVec=(24,0,0), maze/ravines/boss base1 (0,16,0)).
        /// </summary>
        public Vector2 ExitOffsetXZ => new Vector2(VecX, VecZ);

        // Trigger actions from dark.Trigger
        public const int ActDestroy = 1;
        public const int ActDoorOpen = 6;
        public const int ActDoorClose = 7;
        public const int ActEndLevel = 9;
        public const int ActBriefing = 10;
        public const int ActBindSpawn = 11;
        public const int ActTeleportStart = 12;
        public const int ActTeleportEnd = 13;
        public const int ActUnlockItem = 15;
        public const int ActUberTrigger = 16;
        public const int ActGiveFlags = 17;
        public const int ActPlaySound = 18;
        public const int ActSetCamera = 20;
        public const int ActGiveItem = 23;
        public const int ActScriptedSeq = 24;
        public const int ActPlayMusic = 25;

        /// <summary>Actions that GameManager.FireTrigger actually executes.</summary>
        public static bool IsHandledAction(int action)
        {
            return action == ActEndLevel || action == ActBriefing || action == ActBindSpawn ||
                   action == ActTeleportStart || action == ActTeleportEnd ||
                   action == ActUnlockItem || action == ActGiveItem || action == ActScriptedSeq ||
                   action == ActGiveFlags || action == ActUberTrigger ||
                   action == ActPlaySound || action == ActPlayMusic;
        }

        public TriggerZone(MapObject o)
        {
            Src = o;
            Name = o.Name ?? "";
            Pos = o.Position;
            Range = o.F("range", 0f);
            Action = o.I("action", 0);
            Msg = o.S("msgString", "") ?? "";
            SoundHeader = o.S("SoundHeader", "") ?? "";
            MsgTime = o.F("msgTime", 0f);
            UseOnce = o.I("useOnce", 0) != 0;
            ReqFlags = o.I("reqFlags", 0);
            ExclFlags = o.I("excludedFlags", 0);
            GiveFlags = o.I("givenFlags", 0);
            MiscInt = o.I("miscInt", 0);
            MiscFloat2 = o.F("miscFloat2", 0f);
            VecX = o.F("miscVecX");
            VecY = o.F("miscVecY");
            VecZ = o.F("miscVecZ");
            UberLink = o.I("uberLink", 0);
            TrigLink = o.I("trigLink", 0);
        }
    }
}
