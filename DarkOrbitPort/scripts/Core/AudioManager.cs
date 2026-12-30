using System.Collections.Generic;
using Godot;

namespace DarkOrbitPort.Core
{
    /// <summary>Pooled 2D sound playback for effects plus a looping ambient bed.</summary>
    public partial class AudioManager : Node
    {
        private const int PoolSize = 16;
        private readonly List<AudioStreamPlayer> _pool = new List<AudioStreamPlayer>();
        private AudioStreamPlayer _ambient;
        private int _next;
        private string _ambientKey = "";
        public float SfxVolume = 0.8f;
        public float AmbientVolume = 0.35f;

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
        }

        public void Play(string rel, float volume = 1f, float pitchJitter = 0f)
        {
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
            player.Stream = stream;
            player.VolumeDb = Mathf.LinearToDb(Mathf.Clamp(volume * SfxVolume, 0.0001f, 1.2f));
            player.PitchScale = 1f + ((float)GD.Randf() * 2f - 1f) * pitchJitter;
            player.Play();
        }

        public void PlayRandom(string sound1, string sound2, float volume = 1f)
        {
            if (string.IsNullOrEmpty(sound1)) { Play(sound2, volume); return; }
            if (!string.IsNullOrEmpty(sound2) && GD.Randf() < 0.4f) Play(sound2, volume, 0.06f);
            else Play(sound1, volume, 0.06f);
        }

        public void SetAmbient(string rel)
        {
            if (rel == _ambientKey) return;
            _ambientKey = rel;
            _ambient.Stop();
            _ambient.Stream = null;
            if (string.IsNullOrEmpty(rel)) return;
            var st = Assets.Sound(rel);
            if (st == null) return;
            st.LoopMode = AudioStreamWav.LoopModeEnum.Forward;
            st.LoopBegin = 0;
            st.LoopEnd = (int)(st.GetLength() * st.MixRate);
            _ambient.Stream = st;
            _ambient.VolumeDb = Mathf.LinearToDb(Mathf.Max(0.001f, AmbientVolume));
            _ambient.Play();
        }

        public void StopAmbient()
        {
            _ambientKey = "";
            _ambient.Stop();
            _ambient.Stream = null;
        }
    }
}
