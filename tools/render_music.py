#!/usr/bin/env python3
"""Decode Dark Orbit .wmd MIDI containers and render them to loopable WAV.

Usage: python3 tools/render_music.py [--sf2 PATH] [--out DIR] [--rate 22050]
Requires: tinysoundfont in PYTHONPATH, tools/wld3.py importable, and a GM SF2.
The rendered WAVs are checked in under DarkOrbitPort/assets/audio/sounds/music/.
"""
import argparse
import os
import struct
import sys
import wave
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import wld3  # noqa: E402

TRACKS = [
    ("darkorbit", "sounds/darkorbit.wmd"),
    ("darkorbitboss", "sounds/darkorbitboss.wmd"),
    ("darkorbitboss2", "sounds/darkorbitboss2.wmd"),
    ("darkorbitboss3", "sounds/darkorbitboss3.wmd"),
    ("darkorbitboss4", "sounds/darkorbitboss4.wmd"),
]


def read_vlq(data, pos):
    val = 0
    while True:
        b = data[pos]
        pos += 1
        val = (val << 7) | (b & 0x7F)
        if b < 0x80:
            return val, pos


def parse_midi(data):
    if data[:4] != b"MThd":
        raise ValueError("not a MIDI file")
    hlen = struct.unpack(">I", data[4:8])[0]
    fmt, ntracks, division = struct.unpack(">HHH", data[8:14])
    pos = 8 + hlen
    events = []  # (time_seconds, order, kind, args)
    tempo = 500000
    for _ in range(ntracks):
        if data[pos:pos + 4] != b"MTrk":
            break
        tlen = struct.unpack(">I", data[pos + 4:pos + 8])[0]
        end = pos + 8 + tlen
        p = pos + 8
        tick = 0
        running = 0
        while p < end:
            delta, p = read_vlq(data, p)
            tick += delta
            b = data[p]
            if b & 0x80:
                status = b
                p += 1
                if status < 0xF0:
                    running = status
            else:
                status = running
            if status == 0xFF:
                meta = data[p]
                p += 1
                mlen, p = read_vlq(data, p)
                payload = data[p:p + mlen]
                p += mlen
                if meta == 0x51 and mlen == 3:
                    tempo = (payload[0] << 16) | (payload[1] << 8) | payload[2]
            elif status in (0xF0, 0xF7):
                mlen, p = read_vlq(data, p)
                p += mlen
            else:
                hi = status & 0xF0
                chan = status & 0x0F
                if hi in (0xC0, 0xD0):
                    d1 = data[p]
                    p += 1
                    events.append((tick, tempo, "program" if hi == 0xC0 else "pressure", chan, d1))
                else:
                    d1, d2 = data[p], data[p + 1]
                    p += 2
                    kind = {0x80: "off", 0x90: "on", 0xA0: "after", 0xB0: "cc", 0xE0: "bend"}.get(hi)
                    if kind == "on" and d2 == 0:
                        kind = "off"
                    if kind:
                        events.append((tick, tempo, kind, chan, d1, d2))
        pos = end
        if fmt == 0:
            break
    # Convert ticks to seconds using tempo map. Most of these files use one tempo.
    # Merge per-track tick order is preserved as seen; handles format 0/1 with shared ticks.
    out = []
    for ev in events:
        tick, _, *rest = ev
        out.append((tick * tempo / 1_000_000.0 / division, rest))
    out.sort(key=lambda e: e[0])
    return out, division


def render(midi_path, wav_path, sf2, rate):
    from tinysoundfont import Synth

    events, _ = parse_midi(open(midi_path, "rb").read())
    synth = Synth(gain=-3.0, samplerate=rate)
    sfid = synth.sfload(sf2)
    synth.program_select(9, sfid, 128, 0, is_drums=True)

    last_note_end = 0.0
    active_notes = {}
    for t, ev in events:
        kind = ev[0]
        if kind == "on":
            active_notes[(ev[1], ev[2])] = active_notes.get((ev[1], ev[2]), 0) + 1
        elif kind == "off":
            key = (ev[1], ev[2])
            active_notes[key] = max(0, active_notes.get(key, 0) - 1)
            if active_notes[key] == 0:
                last_note_end = max(last_note_end, t)
    total_seconds = last_note_end + 2.5
    total_frames = int(total_seconds * rate)

    import numpy as np

    chunks = []
    pos = 0
    idx = 0
    chunk = 1024
    buf = bytearray(chunk * 2 * 4)
    view = memoryview(buf)
    while pos < total_frames:
        n = min(chunk, total_frames - pos)
        ct = (pos + n) / rate
        while idx < len(events) and events[idx][0] < ct:
            _, ev = events[idx]
            kind = ev[0]
            if kind == "program":
                _, chan, prog = ev
                if chan != 9:
                    synth.program_change(chan, prog)
            elif kind == "on":
                _, chan, key, vel = ev
                synth.noteon(chan, key, vel)
            elif kind == "off":
                _, chan, key, _ = ev
                synth.noteoff(chan, key)
            elif kind == "cc":
                _, chan, cc, val = ev
                synth.control_change(chan, cc, val)
            elif kind == "bend":
                _, chan, lo, hi = ev
                synth.pitchbend(chan, ((hi << 7) | lo) - 8192)
            idx += 1
        raw = synth.generate_simple(n, buffer=view[:n * 8])
        f = np.frombuffer(raw, dtype="<f4").astype(np.float32).copy()
        chunks.append(f)
        pos += n
    audio = np.concatenate(chunks) if chunks else np.zeros(0, np.float32)
    if audio.size:
        peak = float(np.max(np.abs(audio)))
        rms = float(np.sqrt(np.mean(audio.astype(np.float64) ** 2)))
        # Normalize every track to a comparable listening level, avoiding clipping.
        scale = min(0.92 / peak if peak > 0 else 1.0, 0.16 / rms if rms > 0 else 1.0)
        audio = np.clip(audio * scale, -1.0, 1.0)
    frames = (audio * 32767.0).astype("<i2").tobytes()
    with wave.open(wav_path, "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(bytes(frames))
    print("%s -> %s (%.1fs, %d bytes)" % (os.path.basename(midi_path), os.path.basename(wav_path), total_seconds, len(frames)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sf2", default="/tmp/sf/GeneralUser-GS.sf2")
    ap.add_argument("--out", default="/tmp/music")
    ap.add_argument("--rate", type=int, default=22050)
    ap.add_argument("--zip", default="Wildtangent_Dark_Orbit_1.0_Setup.zip")
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)
    zf = zipfile.ZipFile(args.zip)
    names = zf.namelist()
    for key, rel in TRACKS:
        member = next((n for n in names if n.lower().endswith("localver/" + rel.lower())), None)
        if not member:
            print("missing", rel)
            continue
        _, files = wld3.decode_and_unpack(zf.read(member))
        midi_name, midi_data = files[0]
        mid_tmp = os.path.join(args.out, key + ".mid")
        open(mid_tmp, "wb").write(midi_data)
        render(mid_tmp, os.path.join(args.out, key + ".wav"), args.sf2, args.rate)


if __name__ == "__main__":
    main()
