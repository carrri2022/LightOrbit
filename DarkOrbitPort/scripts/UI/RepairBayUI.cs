using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.UI
{
    /// <summary>
    /// Repair Bay screen rebuilt from the original rbay package: the controls sit at the
    /// original 800x600 positions and draw the pieces of art/inv/composite.wpg, clipped by
    /// the rectangles in baybmps.dat, with the hull slot layouts from bayconfig.dat.
    /// </summary>
    public sealed partial class RepairBayUI : Control
    {
        public GameManager Gm;
        public int DrawCount;

        // Original cRBay uses the real 640x480 screen and anchors the controls to it:
        // inventory (screenX - w - 25, screenY - 475), equipped (25, screenY - 475),
        // buy/sell (inventoryX - 101, screenY - 220), exit (screenX/2 - 45, screenY - 168).
        // Design height is therefore 480 and the width follows the window aspect.
        private const float DesignH = 480f;
        private const int RowH = 34;
        private const int InvVisibleRows = 8;
        private const int DescVisibleLines = 7;
        private float K => Mathf.Max(0.001f, Size.Y / DesignH);
        private float DW => Size.X / K;
        private float EqX => 25f;
        private float EqY => 5f;
        private const float EqW = 230f, EqTop = 20f, Cell = 20f;
        private float DescX => 25f;
        // Original cDescPane: yPos = (screenY - 145) - paneHeight(106) = screenY - 251.
        private float DescY => 229f;
        private const float DpW = 209f;
        private const float InvW = 135f, InvTop = 19f, InvH = 288f;
        private float InvX => DW - InvW - 25f;
        private float InvY => 5f;
        private float TabX => InvX - TabW;
        private const float TabW = 101f, TabH = 35f;
        private float RowX => InvX + 4f;
        private float RowY => InvY + 23f;
        private const float RowW = 127f, RowHgt = 280f;
        private float BuyX => InvX - BuyW;
        private float BuyY => 260f;
        private const float BuyW = 101f, BuyH = 34f;
        private float SellY => BuyY + 34f;
        private const float SellH = 35f;
        private float ExitX => DW * 0.5f - ExitW * 0.5f;
        private float ExitY => 312f;
        private const float ExitW = 90f, ExitH = 40f;

        private static readonly int[] TabCats = { 1, 2, 4, 5, 6, 8 };
        private static readonly Color Blue = new Color(0.62f, 0.82f, 1f);
        private static readonly Color BlueDim = new Color(0.5f, 0.68f, 0.9f);
        private static readonly Color Grey = new Color(0.6f, 0.64f, 0.7f);
        private static readonly Color Hl = new Color(0.8f, 0.94f, 1f);
        private static readonly Color Yellow = new Color(1f, 0.94f, 0.5f);
        private static readonly Color Dim = new Color(0.38f, 0.42f, 0.48f);

        private bool _open, _built, _dataTried;
        private Texture2D _sheet;
        private readonly Dictionary<string, Rect2> _rects = new Dictionary<string, Rect2>();
        private readonly Dictionary<int, Vector2I[]> _slots = new Dictionary<int, Vector2I[]>();
        private readonly List<int> _rows = new List<int>();
        private readonly List<int> _rowCat = new List<int>();
        private int _selectedId;
        private int _listScroll;
        private int _descScroll;
        private int _rowSig = -1;
        private string _descKey = "";
        // Gamepad / flight stick navigation state: 0 inventory, 1 tabs, 2 build, 3 reclaim, 4 exit.
        private int _navZone;
        private int _tabIdx;
        private int _dragId;
        private bool _mouseHeld;
        private SubViewportContainer _previewBox;
        private SubViewport _previewVp;
        private Node3D _previewRoot;
        private int _previewSig = -1;

        private sealed class DescLine
        {
            public string Text = "";
            public int Size = 10;
            public Color Color = Colors.White;
        }
        private readonly List<DescLine> _desc = new List<DescLine>();

        public void Open()
        {
            _open = true;
            _selectedId = 0;
            _listScroll = 0;
            _descScroll = 0;
            _rowSig = -1;
            _descKey = "";
            _built = false;
            _rows.Clear();
            _rowCat.Clear();
            _desc.Clear();
            _navZone = 0;
            _tabIdx = 0;
            _dragId = 0;
            _mouseHeld = false;
            _previewSig = -1;
        }

        public void Close()
        {
            _open = false;
            _built = false;
            _rowSig = -1;
            _descKey = "";
            _previewSig = -1;
            _rows.Clear();
            _rowCat.Clear();
            _desc.Clear();
        }

        // ---------------------------------------------------------------- live 3D ship preview

        private void EnsurePreview()
        {
            if (_previewBox != null) return;
            _previewBox = new SubViewportContainer
            {
                Name = "ShipPreviewBox",
                Stretch = true,
                MouseFilter = MouseFilterEnum.Ignore,
            };
            AddChild(_previewBox);
            _previewVp = new SubViewport
            {
                Name = "ShipPreviewViewport",
                OwnWorld3D = false,
                TransparentBg = true,
                RenderTargetUpdateMode = SubViewport.UpdateMode.Always,
                Size = new Vector2I(320, 214),
                Msaa3D = Viewport.Msaa.Msaa2X,
            };
            _previewBox.AddChild(_previewVp);
            var previewWorld = new World3D();
            previewWorld.Environment = new Godot.Environment
            {
                BackgroundMode = Godot.Environment.BGMode.Color,
                BackgroundColor = new Color(0.02f, 0.045f, 0.09f, 1f),
                AmbientLightSource = Godot.Environment.AmbientSource.Color,
                AmbientLightColor = new Color(0.7f, 0.78f, 1f),
                AmbientLightEnergy = 0.85f,
                TonemapMode = Godot.Environment.ToneMapper.Linear,
            };
            _previewVp.World3D = previewWorld;
            var cam = new Camera3D { Name = "PreviewCam", Fov = 42f, Position = new Vector3(0f, 5.4f, -11.5f), Current = true };
            _previewVp.AddChild(cam);
            cam.LookAt(new Vector3(0f, 0.4f, 0f), Vector3.Up);
            var key = new DirectionalLight3D
            {
                RotationDegrees = new Vector3(-34f, 145f, 0f), LightColor = new Color(0.94f, 0.97f, 1f),
                LightEnergy = 1.8f, ShadowEnabled = false,
            };
            _previewVp.AddChild(key);
            var fill = new DirectionalLight3D
            {
                RotationDegrees = new Vector3(-15f, -55f, 0f), LightColor = new Color(0.65f, 0.8f, 1f),
                LightEnergy = 0.9f, ShadowEnabled = false,
            };
            _previewVp.AddChild(fill);
            _previewRoot = new Node3D { Name = "PreviewShip" };
            _previewVp.AddChild(_previewRoot);
        }

        private void RefreshPreview(bool force = false)
        {
            if (_previewRoot == null || Gm == null || Gm.Player == null) return;
            var p = Gm.Player;
            int sig = p.HullId * 100000 + p.EngineId * 1000 + p.Primary[0] * 131 + p.Primary[1] * 137 + p.Primary[2] * 139 + p.Primary[3] * 149;
            if (!force && sig == _previewSig) return;
            _previewSig = sig;
            foreach (Node ch in _previewRoot.GetChildren()) ch.QueueFree();
            _previewRoot.Rotation = new Vector3(0f, 0.55f, 0f);
            var vis = Models.PlayerShipVisual(p.HullId, out var glow, out var bubble);
            if (bubble != null) bubble.Visible = false;
            _previewRoot.AddChild(vis);
            Vector3[] mountLocal =
            {
                new Vector3(-1.55f, 0.38f, 1.2f), new Vector3(1.55f, 0.38f, 1.2f),
                new Vector3(-2.5f, 0.22f, -0.2f), new Vector3(2.5f, 0.22f, -0.2f),
            };
            for (int i = 0; i < 4; i++)
            {
                int id = p.Primary[i];
                if (id == 0) continue;
                var it = Gm.Items.Get(id);
                if (it == null) continue;
                var mount = new Node3D { Name = "PreviewGun" + i, Position = mountLocal[i] };
                vis.AddChild(mount);
                Color col = new Color(it.R / 255f, it.G / 255f, it.B / 255f);
                MeshInstance3D mi = null;
                string model = it.Models != null && it.Models.Length > 0 ? it.Models[0] : null;
                if (!string.IsNullOrEmpty(model) && model != "0")
                {
                    mi = Assets.ModelNode(model, it.Texture, new Color(0.85f, 0.9f, 1f), 1.9f);
                }
                if (mi == null)
                {
                    mi = Models.Box(mount, new Vector3(0.28f, 0.28f, 1.9f), new Vector3(0f, 0f, 0.6f), Models.Flat(col, false));
                    mi.Name = "Gun";
                }
                else
                {
                    mount.AddChild(mi);
                    mi.RotateY(Mathf.Pi);
                }
            }
        }

        // ---------------------------------------------------------------- original bay data

        private void EnsureData()
        {
            if (_dataTried) return;
            _dataTried = true;
            _sheet = Assets.Texture("art/inv/composite");
            // baybmps.dat: name,x,y,w,h (sprite rectangles inside composite.wpg).
            string bmps = Godot.FileAccess.GetFileAsString("res://assets/data/baybmps.dat");
            bool first = true;
            foreach (var raw in bmps.Split('\n'))
            {
                string line = raw.Trim();
                if (line.Length == 0) continue;
                if (first) { first = false; continue; }
                var c = line.Split(',');
                if (c.Length < 5) continue;
                if (int.TryParse(c[1], out int x) && int.TryParse(c[2], out int y) &&
                    int.TryParse(c[3], out int w) && int.TryParse(c[4], out int h))
                    _rects[c[0]] = new Rect2(x, y, w, h);
            }
            // bayconfig.dat: ship,g1..g4,m1..m3,e1..e4,engine,shield,hull with "x.y.h" cells.
            string cfg = Godot.FileAccess.GetFileAsString("res://assets/data/bayconfig.dat");
            first = true;
            foreach (var raw in cfg.Split('\n'))
            {
                string line = raw.Trim();
                if (line.Length == 0) continue;
                if (first) { first = false; continue; }
                var c = line.Split(',');
                if (c.Length < 15 || !int.TryParse(c[0], out int hull)) continue;
                var cells = new Vector2I[14];
                for (int i = 0; i < 14; i++)
                {
                    var p = c[i + 1].Split('.');
                    if (p.Length == 3 && int.TryParse(p[0], out int px) && int.TryParse(p[1], out int py))
                        cells[i] = new Vector2I(px, py);
                    else
                        cells[i] = new Vector2I(-1, -1);
                }
                _slots[hull] = cells;
            }
        }

        private Rect2 Src(string name) => _rects.TryGetValue(name, out var r) ? r : new Rect2(0, 0, 0, 0);

        private string BayMsg(string key, string fallback)
        {
            string v = Gm != null && Gm.Scripts != null ? Gm.Scripts.Msg("bay/" + key) : "";
            return string.IsNullOrEmpty(v) ? fallback : v;
        }

        private string CategoryName(int cat)
        {
            return cat switch
            {
                1 => BayMsg("inventory/primary", "Primary"),
                2 => BayMsg("inventory/secondary", "Secondary"),
                4 => BayMsg("inventory/shields", "Shields"),
                5 => BayMsg("inventory/engines", "Engines"),
                6 => BayMsg("inventory/hulls", "Hulls"),
                8 => BayMsg("inventory/cargo", "Cargo"),
                _ => "",
            };
        }

        // ---------------------------------------------------------------- list model

        private void RebuildRows()
        {
            var p = Gm.Player;
            int sig = p.Unlocked.Count * 1000 + p.Owned.Count;
            if (sig == _rowSig)
            {
                _listScroll = Mathf.Clamp(_listScroll, 0, Mathf.Max(0, _rows.Count - InvVisibleRows));
                return;
            }
            _rowSig = sig;
            _rows.Clear();
            _rowCat.Clear();
            foreach (int cat in TabCats)
            {
                var ids = new List<int>();
                foreach (var it in Gm.Items.All)
                {
                    if (it.Id / 100 != cat) continue;
                    if (!p.Unlocked.Contains(it.Id) && !p.Owned.Contains(it.Id)) continue;
                    ids.Add(it.Id);
                }
                if (ids.Count == 0) continue;
                ids.Sort();
                _rows.Add(-1);
                _rowCat.Add(cat);
                foreach (int id in ids) { _rows.Add(id); _rowCat.Add(cat); }
            }
            int maxScroll = Mathf.Max(0, _rows.Count - InvVisibleRows);
            _listScroll = Mathf.Clamp(_listScroll, 0, maxScroll);
        }

        private int Quantity(int id)
        {
            var it = Gm.Items.Get(id);
            var p = Gm.Player;
            if (it == null) return 0;
            if (it.IsSecondary)
            {
                int ammo = 0;
                for (int i = 0; i < 3; i++) if (p.Secondary[i].ItemId == id) ammo += p.Secondary[i].Ammo;
                return ammo;
            }
            return p.Owned.Contains(id) ? 1 : 0;
        }

        private bool IsHeld(int id)
        {
            var it = Gm.Items.Get(id);
            if (it == null) return false;
            if (it.IsSecondary) return Quantity(id) > 0;
            return Gm.Player.Owned.Contains(id);
        }

        private static void GetCanvas(Vector2 size, out Vector2 origin, out float scale)
        {
            scale = Mathf.Max(0.001f, size.Y / DesignH);
            origin = Vector2.Zero;
        }

        private Vector2 ToVirtual(Vector2 mouse)
        {
            GetCanvas(Size, out Vector2 origin, out float scale);
            return (mouse - origin) / scale;
        }

        // ---------------------------------------------------------------- update / input

        public void UpdateBay(float dt)
        {
            if (!_open || Gm == null) return;
            EnsureData();
            EnsurePreview();
            RefreshPreview();
            RebuildRows();
            EnsureDesc();
            _built = true;
            if (_previewRoot != null) _previewRoot.RotateY(dt * 0.65f);
            if (_previewBox != null)
            {
                float left = EqX + EqW + 10f;
                float right = InvX - TabW - 8f;
                float pw = Mathf.Clamp(right - left, 150f, 320f);
                float ph = 214f;
                float px = (left + right) * 0.5f - pw * 0.5f;
                _previewBox.Position = new Vector2(px * K, 64f * K);
                _previewBox.Size = new Vector2(pw * K, ph * K);
            }

            Vector2 m = ToVirtual(GetGlobalMousePosition());
            bool click = Gm.Controls != null && Gm.Controls.UiLeftClicked;
            bool mouseDown = Input.IsMouseButtonPressed(MouseButton.Left);
            // Finish a drag-and-drop of an owned item onto a ship slot.
            if (_mouseHeld && !mouseDown && _dragId > 0)
            {
                int hullSel = Mathf.Clamp(Gm.Player.HullId - 600, 1, 4);
                if (_slots.TryGetValue(hullSel, out var dragCells))
                {
                    for (int i = 0; i < 14; i++)
                    {
                        if (dragCells[i].X <= 0 || dragCells[i].Y <= 0) continue;
                        var r = new Rect2(EqX + dragCells[i].X * Cell, EqY + EqTop + dragCells[i].Y * Cell, Cell, Cell);
                        if (!r.HasPoint(m)) continue;
                        EquipItemToSlot(_dragId, i);
                        break;
                    }
                }
                _dragId = 0;
            }
            if (!mouseDown) _dragId = 0;
            _mouseHeld = mouseDown;

            if (Input.IsMouseButtonPressed(MouseButton.WheelDown) || Input.IsMouseButtonPressed(MouseButton.WheelUp))
            {
                int dir = Input.IsMouseButtonPressed(MouseButton.WheelDown) ? 1 : -1;
                ScrollList(_listScroll + dir);
            }

            // category tabs scroll the list to that section
            for (int i = 0; i < TabCats.Length; i++)
            {
                if (!new Rect2(TabX, InvY + i * TabH, TabW, TabH).HasPoint(m) || !click) continue;
                for (int r = 0; r < _rows.Count; r++)
                {
                    if (_rows[r] == -1 && _rowCat[r] == TabCats[i])
                    {
                        ScrollList(r);
                        Gm.Audio.Play("sounds/bay/beep", 0.5f, 0.03f);
                        break;
                    }
                }
            }

            // inventory scroll arrows (66 and 69 px wide pieces below the list)
            if (click && new Rect2(InvX, InvY + InvTop + InvH, 66f, 20f).HasPoint(m)) ScrollList(_listScroll - 3);
            if (click && new Rect2(InvX + 66f, InvY + InvTop + InvH, 69f, 20f).HasPoint(m)) ScrollList(_listScroll + 3);

            // inventory rows
            if (new Rect2(RowX, RowY, RowW, RowHgt).HasPoint(m))
            {
                int row = _listScroll + (int)((m.Y - RowY) / RowH);
                if (row >= 0 && row < _rows.Count && _rows[row] >= 0 && click)
                {
                    _selectedId = _rows[row];
                    _descScroll = 0;
                    if (IsHeld(_selectedId)) _dragId = _selectedId;
                    // Original /Sounds/Bay/select.
                    Gm.Audio.Play("sounds/bay/beep", 0.45f, 0.03f);
                }
            }

            // equipped ship slots
            if (click)
            {
                int hull = Mathf.Clamp(Gm.Player.HullId - 600, 1, 4);
                if (_slots.TryGetValue(hull, out var cells))
                {
                    for (int i = 0; i < 14; i++)
                    {
                        if (cells[i].X <= 0 || cells[i].Y <= 0) continue;
                        var r = new Rect2(EqX + cells[i].X * Cell, EqY + EqTop + cells[i].Y * Cell, Cell, Cell);
                        if (!r.HasPoint(m)) continue;
                        if (_selectedId > 0)
                        {
                            if (IsHeld(_selectedId)) EquipToSlot(i);
                        }
                        else if (i >= 1 && i <= 3 && Gm.Player.Primary[i] != 0) Gm.UnequipPrimary(i);
                        break;
                    }
                }
            }

            // description pane scroll arrows
            bool canDescScroll = _desc.Count > DescVisibleLines;
            if (click && new Rect2(DescX + DpW, DescY, 20f, 47f).HasPoint(m) && canDescScroll)
                _descScroll = Mathf.Max(0, _descScroll - 1);
            if (click && new Rect2(DescX + DpW, DescY + 47f, 20f, 57f).HasPoint(m) && canDescScroll)
                _descScroll = Mathf.Min(Mathf.Max(0, _desc.Count - DescVisibleLines), _descScroll + 1);

            // Build / Reclaim
            if (click && new Rect2(BuyX, BuyY, BuyW, BuyH).HasPoint(m))
            {
                var selItem = _selectedId > 0 ? Gm.Items.Get(_selectedId) : null;
                if (selItem == null) Gm.BaySay("Select an item in the inventory first.");
                else if (!Gm.Player.Unlocked.Contains(_selectedId) && !Gm.IsOwned(_selectedId)) Gm.BaySay("This item is not unlocked yet.");
                else if (!selItem.IsSecondary && Gm.IsOwned(_selectedId))
                {
                    Gm.Audio.Play("sounds/bay/menudown", 0.45f);
                    Gm.BaySay("You already own " + selItem.Name + ".");
                }
                else Gm.BuyItem(_selectedId);
            }
            if (click && new Rect2(BuyX, SellY, BuyW, SellH).HasPoint(m)) TryReclaim();

            // Exit
            if (click && new Rect2(ExitX, ExitY, ExitW, ExitH).HasPoint(m))
                Gm.LeaveRepairBay();

            UpdateBayNav();
        }

        private int RowToSelectable(int from, int dir)
        {
            if (_rows.Count == 0) return -1;
            int r = Mathf.Clamp(from, 0, _rows.Count - 1);
            for (int k = 0; k < _rows.Count; k++)
            {
                r = ((r + dir) % _rows.Count + _rows.Count) % _rows.Count;
                if (_rows[r] >= 0) return r;
            }
            return -1;
        }

        private int CurrentRow()
        {
            for (int i = 0; i < _rows.Count; i++)
                if (_rows[i] == _selectedId && _selectedId > 0) return i;
            int r = RowToSelectable(_listScroll - 1, 1);
            return r >= 0 ? r : 0;
        }

        private void UpdateBayNav()
        {
            var c = Gm.Controls;
            if (c == null) return;
            bool up = c.UiUpPressed, down = c.UiDownPressed, left = c.UiLeftPressed, right = c.UiRightPressed;
            bool confirm = c.UiConfirmPressed, back = c.UiBackPressed;
            if (!up && !down && !left && !right && !confirm && !back) return;
            if (_rows.Count == 0) { if (back) { Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f); Gm.LeaveRepairBay(); } return; }

            void MoveZone(int d)
            {
                _navZone = ((_navZone + d) % 5 + 5) % 5;
                if (_navZone == 1) _tabIdx = Mathf.Clamp(_tabIdx, 0, TabCats.Length - 1);
                Gm.Audio.Play("sounds/bay/beep6", 0.32f, 0.02f);
            }
            void SelectRow(int r)
            {
                if (r < 0 || r >= _rows.Count || _rows[r] < 0) return;
                _selectedId = _rows[r];
                _descScroll = 0;
                if (r < _listScroll) _listScroll = r;
                if (r >= _listScroll + InvVisibleRows) _listScroll = r - InvVisibleRows + 1;
                ScrollList(_listScroll);
                Gm.Audio.Play("sounds/bay/beep", 0.42f, 0.02f);
            }
            int ScrollToCategory(int cat)
            {
                for (int r = 0; r < _rows.Count; r++)
                    if (_rows[r] == -1 && _rowCat[r] == cat) return r;
                return -1;
            }

            if (left) MoveZone(-1);
            if (right) MoveZone(1);
            if (_navZone == 0)
            {
                if (up || down)
                {
                    int cur = CurrentRow();
                    int r = RowToSelectable(cur, up ? -1 : 1);
                    if (r >= 0) SelectRow(r);
                }
                else if (confirm && _selectedId > 0)
                {
                    Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f);
                    var it = Gm.Items.Get(_selectedId);
                    if (it != null && IsHeld(_selectedId))
                    {
                        if (!EquipBestSlot(_selectedId))
                            Gm.BaySay("This item does not fit your ship.");
                    }
                    else if (it != null && (Gm.Player.Unlocked.Contains(_selectedId) || Gm.IsOwned(_selectedId)))
                    {
                        Gm.BuyItem(_selectedId);
                    }
                    else Gm.Audio.Play("sounds/bay/menudown", 0.4f);
                }
            }
            else if (_navZone == 1)
            {
                if (up || down)
                {
                    _tabIdx = ((_tabIdx + (down ? 1 : -1)) % TabCats.Length + TabCats.Length) % TabCats.Length;
                    int r = ScrollToCategory(TabCats[_tabIdx]);
                    if (r >= 0) ScrollList(r);
                    Gm.Audio.Play("sounds/bay/beep6", 0.3f, 0.02f);
                }
                else if (confirm)
                {
                    int r = ScrollToCategory(TabCats[_tabIdx]);
                    if (r >= 0) ScrollList(r);
                    Gm.Audio.Play("sounds/bay/beep", 0.4f, 0.02f);
                }
            }
            else if (_navZone == 2)
            {
                if (confirm && _selectedId > 0)
                {
                    Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f);
                    var selItem = Gm.Items.Get(_selectedId);
                    if (selItem == null) Gm.BaySay("Select an item in the inventory first.");
                    else if (!Gm.Player.Unlocked.Contains(_selectedId) && !Gm.IsOwned(_selectedId)) Gm.BaySay("This item is not unlocked yet.");
                    else if (!selItem.IsSecondary && Gm.IsOwned(_selectedId)) Gm.BaySay("You already own " + selItem.Name + ".");
                    else Gm.BuyItem(_selectedId);
                }
            }
            else if (_navZone == 3)
            {
                if (confirm) { Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f); TryReclaim(); }
            }
            else if (_navZone == 4)
            {
                if (confirm) { Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f); Gm.LeaveRepairBay(); return; }
            }
            if (back) { Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f); Gm.LeaveRepairBay(); }
        }

        private bool EquipBestSlot(int id)
        {
            var it = Gm.Items.Get(id);
            var p = Gm.Player;
            if (it == null || !IsHeld(id)) return false;
            if (it.IsPrimary)
            {
                int slot = -1;
                for (int k = 0; k < Mathf.Min(4, p.GunSlots); k++)
                    if (p.Primary[k] == 0) { slot = k; break; }
                if (slot < 0) slot = 0;
                return Gm.EquipPrimary(slot, id);
            }
            if (it.IsSecondary)
            {
                int slot = 0;
                for (int k = 0; k < 3; k++)
                    if (p.Secondary[k] == null || p.Secondary[k].ItemId == 0 || p.Secondary[k].ItemId == id) { slot = k; break; }
                return Gm.EquipSecondary(slot, id);
            }
            if (it.IsShield) return Gm.EquipShield(id);
            if (it.IsEngine) return Gm.EquipEngine(id);
            if (it.IsHull) return Gm.EquipHull(id);
            return false;
        }

        private void ScrollList(int to)
        {
            int maxScroll = Mathf.Max(0, _rows.Count - InvVisibleRows);
            _listScroll = Mathf.Clamp(to, 0, maxScroll);
        }

        private void EquipToSlot(int slot) => EquipItemToSlot(_selectedId, slot);

        private void EquipItemToSlot(int sel, int slot)
        {
            var item = Gm.Items.Get(sel);
            if (item == null || !IsHeld(sel)) return;
            if (slot <= 3 && item.IsPrimary) Gm.EquipPrimary(slot, sel);
            else if (slot >= 4 && slot <= 6 && item.IsSecondary) Gm.EquipSecondary(slot - 4, sel);
            else if (slot == 11 && item.IsEngine) Gm.EquipEngine(sel);
            else if (slot == 12 && item.IsShield) Gm.EquipShield(sel);
            else if (slot == 13 && item.IsHull) Gm.EquipHull(sel);
            else Gm.BaySay("This item does not fit that slot.");
        }

        private void TryReclaim()
        {
            Gm.Audio.Play("sounds/bay/beep4", 0.42f, 0.03f);
            if (_selectedId <= 0) { Gm.BaySay("Select an item in the inventory first."); return; }
            Gm.SellItem(_selectedId);
        }

        private static bool FitsSlot(ItemDef it, int slot)
        {
            if (it == null) return false;
            if (slot <= 3) return it.IsPrimary;
            if (slot <= 6) return it.IsSecondary;
            if (slot <= 10) return false;
            if (slot == 11) return it.IsEngine;
            if (slot == 12) return it.IsShield;
            if (slot == 13) return it.IsHull;
            return false;
        }

        // ---------------------------------------------------------------- description text

        private static string Num(float v)
        {
            return Mathf.IsEqualApprox(v, Mathf.Round(v)) ? ((int)Mathf.Round(v)).ToString() : v.ToString("0.##");
        }

        private void AddDesc(string text, int size, Color color)
        {
            if (!string.IsNullOrEmpty(text)) _desc.Add(new DescLine { Text = text, Size = size, Color = color });
        }

        private void AddWrapped(string text, int size, Color color, float width)
        {
            if (string.IsNullOrEmpty(text)) return;
            foreach (var para in text.Replace("\r", "").Split('\n'))
            {
                string cur = "";
                foreach (var word in para.Split(' '))
                {
                    if (word.Length == 0) continue;
                    string cand = cur.Length == 0 ? word : cur + " " + word;
                    if (cur.Length > 0 && Ui.Measure(cand, size).X > width)
                    {
                        AddDesc(cur, size, color);
                        cur = word;
                    }
                    else cur = cand;
                }
                if (cur.Length > 0) AddDesc(cur, size, color);
            }
        }

        private void EnsureDesc()
        {
            float qty = _selectedId > 0 ? Quantity(_selectedId) : 0f;
            string key = _selectedId + ":" + qty.ToString("0.##");
            if (key == _descKey) return;
            _descKey = key;
            BuildDesc();
        }

        private void BuildDesc()
        {
            _desc.Clear();
            var it = _selectedId > 0 ? Gm.Items.Get(_selectedId) : null;
            if (it == null) return;
            float qty = Quantity(it.Id);
            float shownQty = it.IsSecondary ? Mathf.Max(1f, qty) : 1f;
            AddDesc(it.Name, 12, Blue);
            string per = shownQty > 1f ? BayMsg("descpane/perpiece", " /pc") : "";
            string cost = "Malidium cost: " + Num(it.Cost) + per + "   Reclaim: " + Num(Mathf.Floor(it.Cost * 0.5f)) + per;
            AddDesc(cost, 10, BlueDim);
            var equipped = EquippedItemFor(it);
            if (equipped != null && equipped.Id != it.Id && IsHeld(it.Id))
            {
                void Delta(string label, float newVal, float oldVal)
                {
                    float d = newVal - oldVal;
                    if (Mathf.Abs(d) < 0.01f) return;
                    AddDesc(label + " " + (d > 0f ? "+" : "") + Num(d), 10, d > 0f ? new Color(0.55f, 1f, 0.62f) : new Color(1f, 0.6f, 0.55f));
                }
                if (it.IsPrimary || it.IsSecondary)
                {
                    Delta("Damage", it.Damage, equipped.Damage);
                    Delta("Recharge", it.Delay > 0f ? 1000f / Mathf.Max(1f, it.Delay) : it.Delay, equipped.Delay > 0f ? 1000f / Mathf.Max(1f, equipped.Delay) : equipped.Delay);
                    Delta("Energy", it.Energy, equipped.Energy);
                }
                else if (it.IsShield)
                {
                    Delta("Shield HP", it.Hp, equipped.Hp);
                    Delta("Recharge", it.Recharge, equipped.Recharge);
                }
                else if (it.IsEngine)
                {
                    Delta("Speed", it.MaxVel, equipped.MaxVel);
                    Delta("Turn", it.TurnVel, equipped.TurnVel);
                    Delta("Energy", it.Res, equipped.Res);
                    Delta("Recharge", it.Recharge, equipped.Recharge);
                }
                else if (it.IsHull)
                {
                    Delta("Hull HP", it.Hp, equipped.Hp);
                    Delta("Cargo", it.Res, equipped.Res);
                    Delta("Handling", it.MassAdjust, equipped.MassAdjust);
                }
            }
            else if (it.IsCargo && IsHeld(it.Id))
            {
                AddDesc("Cargo +" + Num(it.Res > 0f ? it.Res : 50f), 10, new Color(0.55f, 1f, 0.62f));
            }
            if (it.IsPrimary || it.IsSecondary)
            {
                if (it.Delay > 0f)
                {
                    AddDesc(BayMsg("descpane/damage", "Dmg: ") + Num(it.Damage), 10, Colors.White);
                    AddDesc(BayMsg("descpane/delay", "Del: ") + (it.Delay / 1000f).ToString("0.###"), 10, Colors.White);
                    AddDesc(BayMsg("descpane/energy", "En: ") + Num(it.Energy), 10, Colors.White);
                }
                else
                {
                    AddDesc(BayMsg("descpane/dmgsec", "Dmg/sec: ") + Num(it.Damage), 10, Colors.White);
                    AddDesc(BayMsg("descpane/ensec", "En/sec: ") + Num(it.Energy), 10, Colors.White);
                }
                if (it.IsSecondary)
                    AddDesc(BayMsg("descpane/quantity", "Qty: ") + (int)qty, 10, Colors.White);
            }
            else if (it.IsShield)
            {
                AddDesc(BayMsg("descpane/hp", "HP: ") + Num(it.Hp), 10, Colors.White);
                AddDesc(BayMsg("descpane/rechargerate", "Charge: ") + Num(it.Recharge), 10, Colors.White);
            }
            else if (it.IsEngine)
            {
                AddDesc(BayMsg("descpane/enginecap", "Energy: ") + Num(it.Res), 10, Colors.White);
                AddDesc(BayMsg("descpane/rechargerate", "Charge: ") + Num(it.Recharge), 10, Colors.White);
                AddDesc(BayMsg("descpane/speed", "Spd: ") + Num(it.MaxVel), 10, Colors.White);
                AddDesc(BayMsg("descpane/turnrate", "Turn: ") + Num(it.TurnVel), 10, Colors.White);
            }
            else if (it.IsHull)
            {
                AddDesc(BayMsg("descpane/hp", "HP: ") + Num(it.Hp), 10, Colors.White);
                AddDesc(BayMsg("descpane/cargocap", "Hold: ") + Num(it.Res), 10, Colors.White);
                AddDesc(BayMsg("descpane/performance", "Perf: ") + Num(it.MassAdjust), 10, Colors.White);
            }
            else if (it.IsCargo)
            {
                AddDesc(BayMsg("descpane/podcap", "Capacity: ") + Num(it.Res), 10, Colors.White);
            }
            if (!string.IsNullOrEmpty(it.Desc)) AddWrapped(it.Desc, 10, new Color(0.82f, 0.86f, 0.92f), 197f);
            int maxScroll = Mathf.Max(0, _desc.Count - DescVisibleLines);
            _descScroll = Mathf.Clamp(_descScroll, 0, maxScroll);
        }

        private ItemDef EquippedItemFor(ItemDef it)
        {
            var p = Gm.Player;
            if (it.IsPrimary)
            {
                int id = p.Primary[0] != 0 ? p.Primary[0] : 0;
                for (int i = 1; i < 4; i++) if (p.Primary[i] != 0 && (id == 0 || p.Primary[i] == it.Id)) id = p.Primary[i];
                return id > 0 ? Gm.Items.Get(id) : null;
            }
            if (it.IsSecondary)
            {
                for (int i = 0; i < 3; i++) if (p.Secondary[i].ItemId == it.Id && p.Secondary[i].ItemId != 0) return it;
                for (int i = 0; i < 3; i++) if (p.Secondary[i].ItemId != 0) return Gm.Items.Get(p.Secondary[i].ItemId);
            }
            if (it.IsShield) return Gm.Items.Get(p.ShieldId);
            if (it.IsEngine) return Gm.Items.Get(p.EngineId);
            if (it.IsHull) return Gm.Items.Get(p.HullId);
            return null;
        }

        // ---------------------------------------------------------------- drawing

        private void Spr(string name, float x, float y, Color? mod = null)
        {
            if (_sheet == null) return;
            var s = Src(name);
            if (s.Size.X < 1f || s.Size.Y < 1f) return;
            DrawTextureRectRegion(_sheet, new Rect2(x, y, s.Size.X, s.Size.Y), s, mod ?? Colors.White);
        }

        /// <summary>Draws text vertically centered inside a box (original RenderText + copyRect centering).</summary>
        private void Center(string text, float x, float y, float w, float h, int size, Color color)
        {
            if (string.IsNullOrEmpty(text)) return;
            float th = Ui.Font.GetHeight(size);
            float by = y + (h - th) * 0.5f + Ui.Font.GetAscent(size);
            DrawString(Ui.Font, new Vector2(x, by), text, HorizontalAlignment.Center, w, size, color);
        }

        private void Left(string text, float x, float baseline, int size, Color color)
        {
            if (string.IsNullOrEmpty(text)) return;
            DrawString(Ui.Font, new Vector2(x, baseline), text, HorizontalAlignment.Left, -1f, size, color);
        }

        public override void _Draw()
        {
            DrawCount++;
            if (Gm == null || !_open || !_built) return;
            EnsureData();
            EnsurePreview();
            RefreshPreview();
            Vector2 size = Size;
            Vector2 mouse = GetGlobalMousePosition();
            Vector2 m = ToVirtual(mouse);

            // Original cRBay paints no backdrop: the bay controls overlay the live docked
            // 3D view and the HUD strip stays visible below.
            GetCanvas(size, out Vector2 origin, out float scale);
            DrawSetTransform(origin, 0f, new Vector2(scale, scale));
            EnsureDesc();

            // No overlay ship: the real 3D ship is docked in the world and the bay camera
            // frames it in this centre gap, like the original cRBay screen.

            // Subtle dark backing plates: keep the original composite.wpg panels and art,
            // but give text/lists contrast over the bright live 3D ship and bay behind them.
            DrawRect(new Rect2(EqX, EqY, EqW, 262f), new Color(0.01f, 0.03f, 0.07f, 0.38f), true);
            DrawRect(new Rect2(DescX, DescY, DpW + 20f, 106f), new Color(0.01f, 0.03f, 0.07f, 0.42f), true);
            DrawRect(new Rect2(InvX, InvY, InvW, InvTop + InvH + 20f), new Color(0.01f, 0.03f, 0.07f, 0.40f), true);
            DrawRect(new Rect2(TabX, InvY, TabW, TabCats.Length * TabH), new Color(0.01f, 0.03f, 0.07f, 0.35f), true);
            DrawRect(new Rect2(BuyX, BuyY, BuyW, BuyH + SellH), new Color(0.01f, 0.03f, 0.07f, 0.35f), true);

            // Same stacking as the original game camera: equipped panel first, then the
            // description pane on top of it (they overlap between y = 229 and y = 244).
            DrawEquipped(m);
            DrawInventory(m);
            DrawDescPane(m);
            DrawTabs(m);
            DrawBuySell(m);
            DrawExit(m);
            // Frame and caption for the live rotating 3D ship preview in the centre gap.
            {
                float left = EqX + EqW + 10f;
                float right = InvX - TabW - 8f;
                float pw = Mathf.Clamp(right - left, 150f, 320f);
                float px = (left + right) * 0.5f - pw * 0.5f;
                DrawRect(new Rect2(px - 2f, 62f, pw + 4f, 218f), new Color(0.35f, 0.62f, 0.95f, 0.8f), false, 1.5f);
                Center("LIVE 3D SHIP PREVIEW", px, 290f, pw, 18f, 10, new Color(0.72f, 0.88f, 1f));
            }
            if (_dragId > 0 && _mouseHeld)
            {
                string did = _dragId + "i";
                if (Src(did).Size.X > 0f) DrawTextureRectRegion(_sheet, new Rect2(m.X - 10f, m.Y - 10f, 20f, 20f), Src(did), Colors.White);
            }

            // Bay messages (buy/equip feedback) at the top centre gap between the panels.
            float nx = DW * 0.5f - 210f;
            if (Gm.BayNoticeTimer > 0f && !string.IsNullOrEmpty(Gm.BayNotice))
            {
                float a = Mathf.Clamp(Gm.BayNoticeTimer * 2f, 0f, 1f);
                DrawRect(new Rect2(nx, 14f, 420f, 22f), new Color(0f, 0f, 0f, 0.55f * a), true);
                Center(Gm.BayNotice, nx, 14f, 420f, 22f, 12, new Color(1f, 0.93f, 0.6f, a));
            }
            else
            {
                var sel = _selectedId > 0 ? Gm.Items.Get(_selectedId) : null;
                if (sel != null && IsHeld(sel.Id) && (sel.IsPrimary || sel.IsSecondary || sel.IsShield || sel.IsEngine || sel.IsHull))
                    Center("Click a slot on your ship, or press A, to install this item.", nx, 14f, 420f, 22f, 11, BlueDim);
                else if (sel != null && Gm.Controls != null && Gm.Controls.IsJoypadActive)
                    Center("D-Pad: move   Left/Right: switch panel   A: equip/buy/reclaim   B: exit", nx, 14f, 420f, 22f, 11, BlueDim);
                else if (sel != null && IsHeld(sel.Id))
                    Center("Click, drag onto a slot, or press A to install.", nx, 14f, 420f, 22f, 11, BlueDim);
            }

            DrawSetTransform(Vector2.Zero, 0f, Vector2.One);
            Ui.Cursor(this, mouse);
        }

        private void DrawTabs(Vector2 m)
        {
            for (int i = 0; i < TabCats.Length; i++)
            {
                float y = InvY + i * TabH;
                bool hov = new Rect2(TabX, y, TabW, TabH).HasPoint(m) || (_navZone == 1 && i == _tabIdx);
                Spr(hov ? "tabhl" : "tab", TabX, y);
                Center(CategoryName(TabCats[i]), TabX, y, TabW, TabH, 12, hov ? Hl : new Color(0.72f, 0.78f, 0.86f));
            }
        }

        private void DrawInventory(Vector2 m)
        {
            Spr("ipanetop", InvX, InvY);
            Center(BayMsg("inventory/header", "Inventory"), InvX, InvY, InvW, InvTop, 11, Hl);
            Spr("ipane", InvX, InvY + InvTop);

            int hoverRow = -1;
            if (new Rect2(RowX, RowY, RowW, RowHgt).HasPoint(m))
                hoverRow = _listScroll + (int)((m.Y - RowY) / RowH);

            for (int vis = 0; vis < InvVisibleRows; vis++)
            {
                int r = _listScroll + vis;
                if (r >= _rows.Count) break;
                float ry = RowY + vis * RowH;
                if (r == hoverRow && _rows[r] >= 0)
                    DrawRect(new Rect2(RowX, ry, RowW, RowH), new Color(1f, 1f, 1f, 0.07f), true);
                if (_rows[r] < 0)
                {
                    Center(CategoryName(_rowCat[r]), RowX, ry, 128f, RowH, 12, Blue);
                    continue;
                }
                int id = _rows[r];
                var it = Gm.Items.Get(id);
                if (it == null) continue;
                bool held = IsHeld(id);
                if (r == hoverRow)
                    DrawRect(new Rect2(RowX, ry, RowW, RowH), new Color(1f, 1f, 1f, 0.13f), true);
                if (_selectedId == id)
                {
                    DrawRect(new Rect2(RowX, ry, RowW, RowH), new Color(0.45f, 0.7f, 1f, 0.22f), true);
                    DrawRect(new Rect2(RowX, ry, RowW, RowH), new Color(0.7f, 0.9f, 1f, 0.85f), false, 1f);
                }
                Spr(id + "i", RowX, ry + 7f, held ? Colors.White : new Color(0.5f, 0.5f, 0.52f));
                Center("[" + Quantity(id) + "]", RowX + 24f, ry, 48f, RowH, 11, held ? Yellow : new Color(0.52f, 0.55f, 0.6f));
                Spr(held ? id + "s" : id + "w", RowX + 73f, ry, held ? Colors.White : new Color(0.8f, 0.8f, 0.8f));
            }

            float by = InvY + InvTop + InvH;
            bool upHov = new Rect2(InvX, by, 66f, 20f).HasPoint(m);
            bool downHov = new Rect2(InvX + 66f, by, 69f, 20f).HasPoint(m);
            Spr(upHov ? "upglow" : "up", InvX, by);
            Spr(downHov ? "downglow" : "down", InvX + 66f, by);
        }

        private void DrawEquipped(Vector2 m)
        {
            int hull = Mathf.Clamp(Gm.Player.HullId - 600, 1, 4);
            Spr("epanetop", EqX, EqY);
            Center(BayMsg("equipped/header", "Equipped"), EqX, EqY, EqW, EqTop, 11, Blue);
            Spr("epane" + hull, EqX, EqY + EqTop);
            if (!_slots.TryGetValue(hull, out var cells)) return;

            var p = Gm.Player;
            var cargo = new List<int>();
            foreach (int id in p.Owned) if (id == 801 || id == 802) cargo.Add(id);
            cargo.Sort();

            var selItem = _selectedId > 0 ? Gm.Items.Get(_selectedId) : null;
            bool selHeld = _selectedId > 0 && IsHeld(_selectedId);
            for (int i = 0; i < 14; i++)
            {
                if (cells[i].X <= 0 || cells[i].Y <= 0) continue;
                float x = EqX + cells[i].X * Cell;
                float y = EqY + EqTop + cells[i].Y * Cell;
                int itemId = 0;
                if (i <= 3) itemId = p.Primary[i];
                else if (i <= 6) itemId = p.Secondary[i - 4].ItemId;
                else if (i <= 10) itemId = (i - 7) < cargo.Count ? cargo[i - 7] : 0;
                else if (i == 11) itemId = p.EngineId;
                else if (i == 12) itemId = p.ShieldId;
                else if (i == 13) itemId = p.HullId;

                string icon = itemId > 100 && itemId % 100 > 0 && Src(itemId + "i").Size.X > 0f ? itemId + "i" : "blankicon";
                Spr(icon, x, y);
                var slotRect = new Rect2(x, y, Cell, Cell);
                bool compatible = selHeld && selItem != null && FitsSlot(selItem, i);
                if (compatible)
                    DrawRect(slotRect.Grow(1f), new Color(0.4f, 1f, 0.65f, 0.9f), false, 1.4f);
                if (slotRect.HasPoint(m))
                    DrawRect(slotRect.Grow(1f), new Color(1f, 1f, 1f, 0.75f), false, 1.6f);
            }
        }

        private void DrawDescPane(Vector2 m)
        {
            Spr("dpane", DescX, DescY);
            bool canScroll = _desc.Count > DescVisibleLines;
            bool upHov = canScroll && new Rect2(DescX + DpW, DescY, 20f, 47f).HasPoint(m) && _descScroll > 0;
            bool downHov = canScroll && new Rect2(DescX + DpW, DescY + 47f, 20f, 57f).HasPoint(m) && _descScroll < _desc.Count - DescVisibleLines;
            Spr(upHov ? "tuphl" : "tup", DescX + DpW, DescY);
            Spr(downHov ? "tdownhl" : "tdown", DescX + DpW, DescY + 47f);

            for (int n = 0; n < DescVisibleLines; n++)
            {
                int li = _descScroll + n;
                if (li < 0 || li >= _desc.Count) break;
                var line = _desc[li];
                Left(line.Text, DescX + 4f, DescY + 4f + n * 13f + Ui.Font.GetAscent(line.Size) + 1f, line.Size, line.Color);
            }
        }

        private void DrawBuySell(Vector2 m)
        {
            bool hasSel = _selectedId > 0;
            bool unlocked = hasSel && (Gm.Player.Unlocked.Contains(_selectedId) || Gm.IsOwned(_selectedId));
            bool buyHov = new Rect2(BuyX, BuyY, BuyW, BuyH).HasPoint(m) || _navZone == 2;
            Spr("buy", BuyX, BuyY);
            Center(BayMsg("buysell/build", "Build"), BuyX, BuyY, BuyW, BuyH, 12,
                !unlocked ? Dim : (buyHov ? Hl : new Color(0.68f, 0.82f, 0.96f)));
            bool sellHov = new Rect2(BuyX, SellY, BuyW, SellH).HasPoint(m) || _navZone == 3;
            bool canSell = hasSel && Gm.IsOwned(_selectedId) && !Gm.IsEquipped(_selectedId);
            Spr("sell", BuyX, SellY);
            Center(BayMsg("buysell/reclaim", "Reclaim"), BuyX, SellY, BuyW, SellH, 12,
                !canSell ? Dim : (sellHov ? Hl : new Color(0.68f, 0.82f, 0.96f)));
        }

        private void DrawExit(Vector2 m)
        {
            bool hov = new Rect2(ExitX, ExitY, ExitW, ExitH).HasPoint(m) || _navZone == 4;
            Spr("help", ExitX, ExitY);
            Center(BayMsg("exit/exit", "Exit"), ExitX, ExitY, ExitW, ExitH, 13, hov ? Hl : Grey);
        }
    }
}
