using System;
using System.Collections.Generic;
using System.Globalization;
using Godot;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.Core
{
    /// <summary>
    /// Pooled 2D sound playback for effects, the original per-level world ambience
    /// (/Sounds/World in orbit.cfg: background loop, timed random sounds, camera shake)
    /// and the continuous engine thrust loop (/Sounds/Player/engine).
    /// </summary>
    public partial class AudioManager : Node
    {
        private const int PoolSize = 24;
        private readonly List<AudioStreamPlayer> _pool = new List<AudioStreamPlayer>();
        private AudioStreamPlayer _ambient;
        private AudioStreamPlayer _bgLoop;
        private AudioStreamPlayer _engine;
        private AudioStreamPlayer _fxLoop;
        private AudioStreamPlayer _beamLoop;
        private string _beamKey = "";
        private AudioStreamPlayer _mineLoop;
        private string _mineKey = "";
        private AudioStreamPlayer _music;
        private int _next;
        private string _ambientKey = "";
        private string _musicKey = "";
        private float _engineLevel, _engineTarget;
        // Original cSoundManager plays effects, ambience and music at full 127/127 volume.
        // The port lifts the background music and ambient beds +6 dB relative to SFX
        // (a linear x2 gain); at the default 80% music slider that still lands about
        // +4 dB above full-scale SFX so the soundtrack and sector ambience sit clearly
        // in the mix without touching weapon/engine levels.
        public const float BackgroundBoostDb = 6f;
        public const float BackgroundBoostLinear = 2f;
        private const float MaxBackgroundLinear = 4f;
        public float SfxVolume = 1f;
        public float AmbientVolume = 1f;
        public float MusicVolume = 1f;
        public float MusicGainDb => BackgroundBoostDb;
        public float AmbientGainDb => BackgroundBoostDb;
        public float MusicPlayerDb => _music != null ? _music.VolumeDb : -80f;
        public float AmbientPlayerDb => _ambient != null && _ambient.Stream != null ? _ambient.VolumeDb : -80f;
        public float BgLoopPlayerDb => _bgLoop != null && _bgLoop.Stream != null ? _bgLoop.VolumeDb : -80f;
        /// <summary>Linear gain used for the last /Sounds/World random ambient cue (0 = none yet).</summary>
        public float LastWorldCueLinear { get; private set; }
        /// <summary>Linear music gain for a 0..1 slider value including the +6 dB bus lift.</summary>
        public float EffectiveMusicLinear(float slider) => Mathf.Clamp(slider * BackgroundBoostLinear, 0.0001f, MaxBackgroundLinear);
        /// <summary>Linear ambient-bed gain for a 0..1 SFX slider value including the +6 dB bus lift.</summary>
        public float EffectiveAmbientLinear(float slider) => Mathf.Clamp(slider * BackgroundBoostLinear, 0.0001f, MaxBackgroundLinear);
        // Listener position for continuously updated positional sounds (cSoundManager.soundNode).
        public Vector3 ListenerPos;
        private readonly bool[] _posTracked = new bool[PoolSize];
        private readonly Vector3[] _posWorld = new Vector3[PoolSize];
        private readonly float[] _posBaseVol = new float[PoolSize];
        public string MusicKey => _musicKey;

        // Original world ambience state (cSoundManager.Ambience).
        private readonly List<(string Sound, float Shake, float ShakeTime)> _worldSounds = new List<(string, float, float)>();
        private float _worldDelay = 20f;
        private float _worldTimer = float.MaxValue;
        private float _worldShakeLeft;
        public float WorldShake { get; private set; }
        public int WorldSoundCount => _worldSounds.Count;

        public override void _Ready()
        {
            for (int i = 0; i < PoolSize; i++)
            {
                var p = new AudioStreamPlayer();
                AddChild(p);
                _pool.Add(p);
            }
            _ambient = new AudioStreamPlayer { VolumeDb = -14f };
            AddChild(_ambient);
            _bgLoop = new AudioStreamPlayer();
            AddChild(_bgLoop);
            _engine = new AudioStreamPlayer();
            AddChild(_engine);
            _fxLoop = new AudioStreamPlayer();
            AddChild(_fxLoop);
            _beamLoop = new AudioStreamPlayer();
            AddChild(_beamLoop);
            _mineLoop = new AudioStreamPlayer();
            AddChild(_mineLoop);
            _music = new AudioStreamPlayer();
            AddChild(_music);
        }

        /// <summary>
        /// Original music playback (Trigger action 25 / cSoundManager.playMusic): loops one
        /// of the rendered MIDI tracks (music/darkorbit, music/darkorbitboss...).
        /// </summary>
        public void PlayMusic(string key, float volume = 1f)
        {
            if (string.IsNullOrEmpty(key)) { StopMusic(); return; }
            if (key == _musicKey && _music.Playing)
            {
                _music.VolumeDb = Mathf.LinearToDb(EffectiveMusicLinear(MusicVolume * volume));
                return;
            }
            _musicKey = key;
            _music.Stop();
            _music.Stream = null;
            if (MusicVolume <= 0.001f) return;
            var st = Assets.SoundLoop("music/" + key);
            if (st == null) return;
            _music.Stream = st;
            _music.VolumeDb = Mathf.LinearToDb(EffectiveMusicLinear(MusicVolume * volume));
            _music.Play();
        }

        /// <summary>Applies the Music and SFX sliders to every live audio channel at once.</summary>
        public void ApplyVolumes()
        {
            MusicVolume = Mathf.Clamp(MusicVolume, 0f, 1f);
            SfxVolume = Mathf.Clamp(SfxVolume, 0f, 1f);
            AmbientVolume = SfxVolume;
            if (_musicKey != "" && _music.Stream != null)
            {
                if (MusicVolume > 0.001f)
                {
                    _music.VolumeDb = Mathf.LinearToDb(EffectiveMusicLinear(MusicVolume));
                    if (!_music.Playing) _music.Play();
                }
                else _music.Stop();
            }
            if (_ambient.Stream != null)
            {
                _ambient.VolumeDb = Mathf.LinearToDb(EffectiveAmbientLinear(AmbientVolume));
                if (SfxVolume > 0.001f && !_ambient.Playing) _ambient.Play();
                else if (SfxVolume <= 0.001f) _ambient.Stop();
            }
            if (_bgLoop.Stream != null)
            {
                _bgLoop.VolumeDb = Mathf.LinearToDb(EffectiveAmbientLinear(AmbientVolume));
                if (SfxVolume > 0.001f && !_bgLoop.Playing) _bgLoop.Play();
                else if (SfxVolume <= 0.001f) _bgLoop.Stop();
            }
        }

        public void StopMusic()
        {
            _musicKey = "";
            _music.Stop();
            _music.Stream = null;
        }

        /// <summary>
        /// Pooled playback attenuated by distance from the listener, using the original
        /// cSoundManager.soundNode.update curve:
        /// tVol = Clamp(150 - (squaredXZDistance / 10000) * 127, 10, 127) / 127.
        /// There is no cutoff: distant enemies stay faintly audible (floor 10/127),
        /// so approaching enemy chatter and activate calls can be heard before they are seen.
        /// </summary>
        public void PlayAt(string rel, Vector3 pos, Vector3 listener, float volume = 1f, float pitchJitter = 0f, float maxDist = 0f)
        {
            _lastPoolIndex = -1;
            float att = PositionalAttenuation(pos, listener);
            PlayRaw(rel, volume * att, pitchJitter);
            // Keep attenuating moving sources like the original soundNode.update loop.
            if (_pool.Count > 0 && _lastPoolIndex >= 0)
            {
                _posTracked[_lastPoolIndex] = true;
                _posWorld[_lastPoolIndex] = pos;
                _posBaseVol[_lastPoolIndex] = volume;
            }
        }

        private int _lastPoolIndex = -1;

        private static float PositionalAttenuation(Vector3 pos, Vector3 listener)
        {
            float dx = pos.X - listener.X, dz = pos.Z - listener.Z;
            float sq = dx * dx + dz * dz;
            return Mathf.Clamp(150f - (sq / 10000f) * 127f, 10f, 127f) / 127f;
        }

        public override void _Process(double delta)
        {
            float edt = (float)delta;
            _engineLevel = Mathf.MoveToward(_engineLevel, _engineTarget, 2.4f * edt);
            if (_engineLevel > 0.025f && SfxVolume > 0.001f)
            {
                if (_engine.Stream == null) _engine.Stream = Assets.SoundLoop("sounds/effects/thrust");
                if (_engine.Stream != null)
                {
                    if (!_engine.Playing) _engine.Play();
                    float vol = Mathf.Clamp(0.38f * _engineLevel * SfxVolume, 0.0001f, 1f);
                    _engine.VolumeDb = Mathf.LinearToDb(vol);
                    _engine.PitchScale = 0.85f + 0.35f * _engineLevel;
                }
            }
            else if (_engine.Playing)
            {
                _engine.Stop();
            }
            for (int i = 0; i < _pool.Count; i++)
            {
                if (!_posTracked[i]) continue;
                var p = _pool[i];
                if (!p.Playing) { _posTracked[i] = false; continue; }
                float vol = _posBaseVol[i] * PositionalAttenuation(_posWorld[i], ListenerPos) * SfxVolume;
                p.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(vol, 0.0001f, 1.2f));
            }
        }

        public void StartFxLoop(string rel, float volume = 0.5f)
        {
            StopFxLoop();
            if (string.IsNullOrEmpty(rel)) return;
            var st = Assets.SoundLoop(rel);
            if (st == null) return;
            _fxLoop.Stream = st;
            _fxLoop.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
            _fxLoop.PitchScale = 1f;
            _fxLoop.Play();
        }

        public void StopFxLoop()
        {
            _fxLoop.Stop();
            _fxLoop.Stream = null;
        }

        /// <summary>
        /// Original I_Weapon beam loop: player primary beam weapons (Fusion Beam, mining
        /// laser) loop soundFile1 continuously while the trigger is held.
        /// </summary>
        public void StartBeamLoop(string rel, float volume = 0.45f)
        {
            if (string.IsNullOrEmpty(rel)) return;
            if (_beamLoop.Playing && _beamKey == rel)
            {
                _beamLoop.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
                return;
            }
            var st = Assets.SoundLoop(rel);
            if (st == null) return;
            _beamKey = rel;
            _beamLoop.Stop();
            _beamLoop.Stream = st;
            _beamLoop.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
            _beamLoop.PitchScale = 1f;
            _beamLoop.Play();
        }

        public void StopBeamLoop()
        {
            if (!_beamLoop.Playing && _beamKey == "") return;
            _beamLoop.Stop();
            _beamLoop.Stream = null;
            _beamKey = "";
        }

        public bool BeamLoopPlaying => _beamLoop != null && _beamLoop.Playing && _beamKey != "";
        public float EnginePitch => _engine != null ? _engine.PitchScale : 0f;

        /// <summary>Continuous ground-resource mining beam hum (orbit.cfg /Sounds/Effects/miningLaser).</summary>
        public void StartMiningLoop(string rel, float volume = 0.32f)
        {
            if (string.IsNullOrEmpty(rel)) return;
            if (_mineLoop.Playing && _mineKey == rel)
            {
                _mineLoop.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
                return;
            }
            var st = Assets.SoundLoop(rel);
            if (st == null) return;
            _mineKey = rel;
            _mineLoop.Stop();
            _mineLoop.Stream = st;
            _mineLoop.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
            _mineLoop.PitchScale = 1f;
            _mineLoop.Play();
        }

        public void StopMiningLoop()
        {
            if (!_mineLoop.Playing && _mineKey == "") return;
            _mineLoop.Stop();
            _mineLoop.Stream = null;
            _mineKey = "";
        }

        public bool MiningLoopPlaying => _mineLoop != null && _mineLoop.Playing && _mineKey != "";

        public void Play(string rel, float volume = 1f, float pitchJitter = 0f)
        {
            // Original cSoundManager local playSound calls all use full 127/127 volume;
            // distance attenuation is applied only by PlayAt / world sound nodes.
            PlayRaw(rel, 1f, pitchJitter);
        }

        private void PlayRaw(string rel, float linearVolume, float pitchJitter = 0f, float maxLinear = 1.2f)
        {
            _lastPoolIndex = -1;
            if (string.IsNullOrEmpty(rel) || SfxVolume <= 0.001f) return;
            var stream = Assets.Sound(rel);
            if (stream == null) return;
            AudioStreamPlayer player = null;
            for (int i = 0; i < _pool.Count; i++)
            {
                var cand = _pool[(_next + i) % _pool.Count];
                if (!cand.Playing) { player = cand; _next = (_next + i + 1) % _pool.Count; break; }
            }
            if (player == null) { player = _pool[_next]; _next = (_next + 1) % _pool.Count; }
            _lastPoolIndex = _pool.IndexOf(player);
            if (_lastPoolIndex >= 0) _posTracked[_lastPoolIndex] = false;
            player.Stream = stream;
            player.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(linearVolume * SfxVolume, 0.0001f, maxLinear));
            player.PitchScale = 1f + ((float)GD.Randf() * 2f - 1f) * pitchJitter;
            player.Play();
        }

        public void PlayRandom(string sound1, string sound2, float volume = 1f)
        {
            if (string.IsNullOrEmpty(sound1)) { Play(sound2, volume); return; }
            if (!string.IsNullOrEmpty(sound2) && GD.Randf() < 0.4f) Play(sound2, volume, 0f);
            else Play(sound1, volume, 0f);
        }

        /// <summary>Plays a random sound from a list of original sound paths.</summary>
        public void PlayAny(string[] sounds, float volume = 1f, float pitchJitter = 0f)
        {
            if (sounds == null || sounds.Length == 0) return;
            string s = sounds[(int)(GD.Randf() * sounds.Length) % sounds.Length];
            if (!string.IsNullOrEmpty(s)) Play(s, volume, pitchJitter);
        }

        /// <summary>Simple looping bed (used on the title screen).</summary>
        public void SetAmbient(string rel)
        {
            if (rel == _ambientKey) return;
            _ambientKey = rel;
            _ambient.Stop();
            _ambient.Stream = null;
            if (string.IsNullOrEmpty(rel)) return;
            var st = Assets.SoundLoop(rel);
            if (st == null) return;
            _ambient.Stream = st;
            _ambient.VolumeDb = Mathf.LinearToDb(EffectiveAmbientLinear(AmbientVolume));
            _ambient.Play();
        }

        public void StopAmbient()
        {
            _ambientKey = "";
            _ambient.Stop();
            _ambient.Stream = null;
            _bgLoop.Stop();
            _bgLoop.Stream = null;
            _worldSounds.Clear();
            _worldTimer = float.MaxValue;
            _worldShakeLeft = 0f;
            WorldShake = 0f;
        }

        /// <summary>
        /// Sets up the original world ambience for a level from orbit.cfg /Sounds/World:
        /// &lt;set&gt;BGLOOP loop, &lt;set&gt;Delay interval and the numbered random sounds
        /// with their optional &lt;set&gt;rattle shake amounts/durations.
        /// </summary>
        public void SetWorldAmbient(string setName, CfgSection world)
        {
            _ambientKey = "";
            _ambient.Stop();
            _ambient.Stream = null;
            _bgLoop.Stop();
            _bgLoop.Stream = null;
            _worldSounds.Clear();
            _worldTimer = float.MaxValue;
            _worldShakeLeft = 0f;
            WorldShake = 0f;
            if (string.IsNullOrEmpty(setName) || world == null) return;

            string bg = world.Str(setName + "BGLOOP", "");
            if (!string.IsNullOrEmpty(bg))
            {
                var st = Assets.SoundLoop(bg);
                if (st != null)
                {
                    _bgLoop.Stream = st;
                    _bgLoop.VolumeDb = Mathf.LinearToDb(EffectiveAmbientLinear(AmbientVolume));
                    _bgLoop.Play();
                }
            }

            float delayMs = world.Num(setName + "Delay", 0f);
            if (delayMs > 0f)
            {
                _worldDelay = delayMs / 1000f;
                // Original first event fires immediately, then every delay * (1.0 .. 1.5).
                _worldTimer = 0f;
            }

            var setSec = world.Sec(setName);
            var rattle = world.Sec(setName + "rattle");
            if (setSec != null)
            {
                for (int i = 1; i <= 32; i++)
                {
                    string k = i.ToString(CultureInfo.InvariantCulture);
                    string snd = setSec.Str(k, null);
                    if (string.IsNullOrEmpty(snd)) continue;
                    float shake = rattle != null ? rattle.Num(k, 0f) : 0f;
                    float shakeTime = rattle != null ? rattle.Num(k + "l", 0f) : 0f;
                    _worldSounds.Add((snd, shake, shakeTime));
                }
            }
        }

        /// <summary>Advances the original world ambience timer. Call once per playing frame.</summary>
        public void UpdateWorldAmbient(float dt)
        {
            if (_worldSounds.Count > 0 && _worldDelay > 0f && SfxVolume > 0.001f)
            {
                _worldTimer -= dt;
                if (_worldTimer <= 0f)
                {
                    _worldTimer = _worldDelay * (1f + (float)GD.Randf() * 0.5f);
                    var pick = _worldSounds[(int)(GD.Randf() * _worldSounds.Count) % _worldSounds.Count];
                    if (!string.IsNullOrEmpty(pick.Sound))
                    {
                        LastWorldCueLinear = Mathf.Clamp(BackgroundBoostLinear * SfxVolume, 0.0001f, MaxBackgroundLinear);
                        PlayRaw(pick.Sound, BackgroundBoostLinear, 0f, MaxBackgroundLinear);
                    }
                    WorldShake = pick.Shake;
                    _worldShakeLeft = pick.ShakeTime;
                }
            }
            if (_worldShakeLeft > 0f)
            {
                _worldShakeLeft -= dt;
                if (_worldShakeLeft <= 0f) WorldShake = 0f;
            }
            else if (WorldShake != 0f)
            {
                WorldShake = 0f;
            }
        }

        /// <summary>
        /// Original engine sound: /Sounds/Player/engine loops continuously, volume goes from
        /// 0 to 70/127 (~0.55) with |speed / max speed|.
        /// </summary>
        public void SetEngine(float ratio)
        {
            ratio = Mathf.Clamp(ratio, 0f, 1f);
            _engineTarget = ratio > 0.03f ? ratio : 0f;
        }
    }
}
