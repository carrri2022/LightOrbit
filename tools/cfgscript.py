"""Parser for the Dark Orbit .cfg script format (used by orbit.cfg, objects.cfg,
messages.cfg, dark.cfg and the font descriptors).

Grammar (as read by the original darkorbit.pStats Script class):
    script   := (entry)*
    entry    := key section | key '=' value ';' | STRING
    key      := bare token (letters, digits, '_', '/', '-', '.', '+') or a quoted string
    section  := '{' entry* '}'
    value    := quoted string | number | bare word
    comments := '#' to end of line
The parser keeps values as strings; numbers are converted by the caller.
"""
from __future__ import annotations

import re
from typing import Any, Dict, List, Optional, Tuple


class CfgError(Exception):
    pass


class Section(dict):
    """An ordered mapping of keys to values (Section or string)."""

    def get_path(self, path: str, default: Any = None) -> Any:
        """Lookup using the '/A/B/C' style path used by Script.getSetting."""
        cur: Any = self
        for part in [p for p in path.split("/") if p != ""]:
            if not isinstance(cur, dict) or part not in cur:
                return default
            cur = cur[part]
        return cur

    def as_list(self) -> List[Any]:
        """Return numeric-keyed entries (0,1,2...) in order."""
        out = []
        i = 0
        while str(i) in self:
            out.append(self[str(i)])
            i += 1
        return out


_SPECIAL = "{};=#\"\n\r"


def parse_script(text: str) -> Section:
    root = Section()
    stack: List[Section] = [root]
    i = 0
    n = len(text)

    def skip_ws():
        nonlocal i
        while i < n:
            c = text[i]
            if c in " \t\r\n":
                i += 1
            elif c == "#":
                while i < n and text[i] != "\n":
                    i += 1
            else:
                break

    def read_quoted() -> str:
        nonlocal i
        assert text[i] == "\""
        i += 1
        buf = []
        while i < n and text[i] != "\"":
            c = text[i]
            if c == "\\" and i + 1 < n:
                nxt = text[i + 1]
                if nxt == "n":
                    buf.append("\n")
                    i += 2
                    continue
                if nxt == "r":
                    buf.append("\r")
                    i += 2
                    continue
                if nxt == "t":
                    buf.append("\t")
                    i += 2
                    continue
                buf.append(nxt)
                i += 2
                continue
            buf.append(c)
            i += 1
        i += 1  # closing quote
        return "".join(buf)

    def read_bare() -> str:
        nonlocal i
        start = i
        while i < n and text[i] not in _SPECIAL and text[i] not in " \t":
            i += 1
        return text[start:i]

    while True:
        skip_ws()
        if i >= n:
            break
        c = text[i]
        if c == "}":
            i += 1
            if len(stack) > 1:
                stack.pop()
            continue
        if c == "{":
            # anonymous section: attach to last key if possible (handled at key level)
            i += 1
            sec = Section()
            stack.append(sec)
            continue
        if c == ";":
            i += 1
            continue
        if c == "\"":
            key = read_quoted()
        else:
            key = read_bare()
            if key == "":
                i += 1
                continue
        skip_ws()
        if i < n and text[i] == "{":
            i += 1
            sec = Section()
            stack[-1][key] = sec
            stack.append(sec)
            continue
        if i < n and text[i] == "=":
            i += 1
            skip_ws()
            if i < n and text[i] == "\"":
                val = read_quoted()
                skip_ws()
                if i < n and text[i] == ";":
                    i += 1
            else:
                # raw value up to ';' or end of line (supports "3, 0.1" lists)
                start = i
                while i < n and text[i] not in ";\n\r":
                    i += 1
                val = text[start:i].strip()
                if i < n and text[i] == ";":
                    i += 1
            stack[-1][key] = val
            continue
        # bare token with no '=' or '{': store as flag entry
        stack[-1][key] = None
    return root


def load_script(path: str) -> Section:
    with open(path, "r", encoding="latin1") as fh:
        return parse_script(fh.read())


def num(v: Any, default: float = 0.0) -> float:
    if v is None:
        return default
    if isinstance(v, (int, float)):
        return float(v)
    try:
        return float(str(v).strip())
    except ValueError:
        return default


def num_list(v: Any) -> List[float]:
    if v is None or isinstance(v, dict):
        return []
    out = []
    for part in str(v).split(","):
        part = part.strip()
        if part == "":
            continue
        try:
            out.append(float(part))
        except ValueError:
            pass
    return out


if __name__ == "__main__":
    import sys
    s = load_script(sys.argv[1])
    print(list(s.keys()))
