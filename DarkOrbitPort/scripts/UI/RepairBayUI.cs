using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;
using DarkOrbitPort.Entities;

namespace DarkOrbitPort.UI
{
    /// <summary>Repair Bay / equipment shop screen (port of the rbay package: buy, equip, bank cargo, launch).</summary>
    public sealed partial class RepairBayUI : Control
    {
        public GameManager Gm;
        public int DrawCount;
        private bool _open;
        private int _category;
        private int _selectedId;
        private int _scroll;
        private bool _built;

        private sealed class Hot
        {
            public Rect2 R;
            public int Kind;
            public int Arg;
            public bool Enabled;
        }

        private sealed class StatRow
        {
            public string K = "";
            public string V = "";
        }

        private readonly List<Hot> _hot = new List<Hot>();
        private readonly List<ItemDef> _items = new List<ItemDef>();
        private static readonly string[] CatNames = { "PRIMARY", "SECONDARY", "SHIELDS", "ENGINES", "HULLS", "CARGO" };
        private static readonly string[] CatTitles = { "PRIMARY WEAPONS", "SECONDARY WEAPONS", "SHIELD GENERATORS", "ENGINES", "HULLS", "CARGO PODS" };
        private float _detailY;

        public void Open()
        {
            _open = true;
            _category = 0;
            _selectedId = 0;
            _scroll = 0;
            _built = false;
            _hot.Clear();
        }

        public void Close()
        {
            _open = false;
            _hot.Clear();
            _built = false;
        }

        private static bool InCategory(ItemDef it, int cat)
        {
            return cat switch
            {
                0 => it.IsPrimary,
                1 => it.IsSecondary,
                2 => it.IsShield && it.Id >= 401,
                3 => it.IsEngine,
                4 => it.IsHull,
                5 => it.IsCargo,
                _ => false,
            };
        }

        private void RebuildList()
        {
            _items.Clear();
            var p = Gm.Player;
            foreach (var it in Gm.Items.All)
            {
                if (InCategory(it, _category) && p.Unlocked.Contains(it.Id)) _items.Add(it);
            }
            _items.Sort((a, b) => a.Id.CompareTo(b.Id));
            bool found = false;
            foreach (var it in _items) if (it.Id == _selectedId) found = true;
            if (!found) _selectedId = _items.Count > 0 ? _items[0].Id : 0;
        }

        public void UpdateBay(float dt)
        {
            if (!_open || Gm == null) return;
            RebuildList();
            Vector2 s = Size;
            Vector2 m = GetGlobalMousePosition();
            bool click = Gm.Controls.UiLeftClicked;
            _hot.Clear();
            _built = true;

            // category tabs
            for (int i = 0; i < CatNames.Length; i++)
            {
                var r = TabRect(s, i);
                _hot.Add(new Hot { R = r, Kind = 1, Arg = i, Enabled = true });
            }
            _hot.Add(new Hot { R = LeaveRect(s), Kind = 2, Enabled = true });

            // item rows
            Rect2 list = ListRect(s);
            int rowH = 60;
            int visible = Mathf.Max(1, (int)((list.Size.Y - 12f) / rowH));
            _scroll = Mathf.Clamp(_scroll, 0, Mathf.Max(0, _items.Count - visible));
            for (int i = 0; i < _items.Count; i++)
            {
                int vis = i - _scroll;
                if (vis < 0 || vis >= visible) continue;
                Rect2 r = new Rect2(list.Position.X + 8f, list.Position.Y + 8f + vis * rowH, list.Size.X - 16f, rowH - 6f);
                _hot.Add(new Hot { R = r, Kind = 3, Arg = _items[i].Id, Enabled = true });
            }

            // detail action buttons
            var sel = Gm.Items.Get(_selectedId);
            if (sel != null)
            {
                float bx = s.X - 690f + 24f;
                float by = _detailY;
                if (sel.IsSecondary)
                {
                    bool owned = Gm.IsOwned(sel.Id);
                    bool canBuy = Gm.CanBuy(sel.Id);
                    _hot.Add(new Hot { R = new Rect2(bx, by, 250f, 48f), Kind = 4, Enabled = canBuy });
                    if (owned)
                    {
                        for (int i = 0; i < 3; i++)
                            _hot.Add(new Hot { R = new Rect2(bx + 270f + i * 122f, by, 114f, 48f), Kind = 6, Arg = i, Enabled = true });
                    }
                }
                else if (sel.IsPrimary)
                {
                    if (!Gm.IsOwned(sel.Id))
                    {
                        _hot.Add(new Hot { R = new Rect2(bx, by, 250f, 48f), Kind = 4, Enabled = Gm.CanBuy(sel.Id) });
                    }
                    else
                    {
                        for (int i = 0; i < 4; i++)
                        {
                            bool allowed = PlayerController.IsAllowedSlot(i, Gm.Player.GunSlots);
                            _hot.Add(new Hot { R = new Rect2(bx + i * 106f, by, 98f, 48f), Kind = 5, Arg = i, Enabled = allowed });
                        }
                        bool canRemove = false;
                        for (int i = 1; i < 4; i++) if (Gm.Player.Primary[i] == sel.Id) canRemove = true;
                        _hot.Add(new Hot { R = new Rect2(bx + 4f * 106f + 8f, by, 112f, 48f), Kind = 7, Enabled = canRemove });
                    }
                }
                else if (sel.IsShield || sel.IsEngine || sel.IsHull)
                {
                    if (!Gm.IsOwned(sel.Id))
                    {
                        _hot.Add(new Hot { R = new Rect2(bx, by, 250f, 48f), Kind = 4, Enabled = Gm.CanBuy(sel.Id) });
                    }
                    else
                    {
                        _hot.Add(new Hot { R = new Rect2(bx, by, 250f, 48f), Kind = 8, Enabled = true });
                    }
                }
                else if (sel.IsCargo)
                {
                    if (!Gm.IsOwned(sel.Id))
                        _hot.Add(new Hot { R = new Rect2(bx, by, 250f, 48f), Kind = 4, Enabled = Gm.CanBuy(sel.Id) });
                }
            }

            if (Input.IsMouseButtonPressed(MouseButton.WheelDown)) _scroll++;
            else if (Input.IsMouseButtonPressed(MouseButton.WheelUp)) _scroll = Mathf.Max(0, _scroll - 1);
            if (click)
            {
                foreach (var h in _hot)
                {
                    if (!h.R.HasPoint(m)) continue;
                    if (!h.Enabled) { Gm.Audio.Play("sounds/bay/menudown", 0.45f); break; }
                    Handle(h);
                    break;
                }
            }
        }

        private void Handle(Hot h)
        {
            switch (h.Kind)
            {
                case 1:
                    if (_category != h.Arg)
                    {
                        _category = h.Arg;
                        _selectedId = 0;
                        _scroll = 0;
                        Gm.Audio.Play("sounds/bay/beep", 0.5f, 0.03f);
                    }
                    break;
                case 2:
                    Gm.LeaveRepairBay();
                    break;
                case 3:
                    _selectedId = h.Arg;
                    Gm.Audio.Play("sounds/bay/beep4", 0.4f, 0.05f);
                    break;
                case 4:
                    Gm.BuyItem(_selectedId);
                    break;
                case 5:
                    Gm.EquipPrimary(h.Arg, _selectedId);
                    break;
                case 6:
                    Gm.EquipSecondary(h.Arg, _selectedId);
                    break;
                case 7:
                    for (int i = 1; i < 4; i++)
                    {
                        if (Gm.Player.Primary[i] == _selectedId) { Gm.UnequipPrimary(i); break; }
                    }
                    break;
                case 8:
                {
                    var it = Gm.Items.Get(_selectedId);
                    if (it == null) break;
                    if (it.IsShield) Gm.EquipShield(it.Id);
                    else if (it.IsEngine) Gm.EquipEngine(it.Id);
                    else if (it.IsHull) Gm.EquipHull(it.Id);
                    break;
                }
            }
        }

        // ---------------------------------------------------------------- layout helpers

        private static Rect2 TabRect(Vector2 s, int i) => new Rect2(16f, 92f + i * 50f, 172f, 44f);
        private static Rect2 LeaveRect(Vector2 s) => new Rect2(16f, s.Y - 70f, 172f, 50f);
        private static Rect2 ListRect(Vector2 s) => new Rect2(198f, 92f, 376f, s.Y - 108f);

        private List<StatRow> BuildStats(ItemDef it)
        {
            var rows = new List<StatRow>();
            void Add(string k, string v) => rows.Add(new StatRow { K = k, V = v });
            if (it.IsPrimary || it.IsSecondary)
            {
                if (it.Delay > 0f) Add("Damage", it.Damage.ToString("0.#"));
                else Add("Damage", it.Damage.ToString("0.#") + (it.IsBeamWeapon || it.Id == 107 ? " (burst)" : ""));
                Add("Fire delay", it.Delay > 0f ? it.Delay.ToString("0") + " ms" : "continuous");
                Add("Energy cost", it.Energy.ToString("0"));
                if (it.Range > 0f) Add("Range", it.Range.ToString("0.#") + (it.Range > 20f ? "" : " s"));
                if (it.MaxVel > 0f) Add("Projectile speed", it.MaxVel.ToString("0"));
                Add("Price", it.Cost.ToString("0") + " Malidium");
                string note = it.Id switch
                {
                    102 => "Fusion beam: piercing continuous beam.",
                    104 => "Rail gun: instant hit, pierces every enemy on the line.",
                    106 => "Hold fire to charge. Release for up to full damage.",
                    107 => "Phase field: damages everything around your ship.",
                    108 => "Lightning gun: chains to the target nearest the cursor.",
                    109 => "The Reaper: huge warhead with splash damage.",
                    202 => "Homing seeker missile.",
                    203 => "Launches four missiles in a spread.",
                    204 => "Launches four random flares.",
                    206 => "Lobbed mortar shell that lands on the cursor. Splash damage.",
                    207 => "Drop a proximity mine. It explodes when enemies come close.",
                    208 => "The Bomb: massive splash warhead.",
                    209 => "Translocator: returns you to the respawn point when far away.",
                    210 => "Mercuroboost: restores 50 hull points.",
                    _ => "",
                };
                if (note.Length > 0) Add("Note", note);
            }
            else if (it.IsShield)
            {
                Add("Shield points", it.Hp.ToString("0"));
                Add("Recharge", (it.Recharge * 3f).ToString("0.#") + " / s (after 1.3 s without damage)");
                Add("Price", it.Cost.ToString("0") + " Malidium");
            }
            else if (it.IsEngine)
            {
                Add("Max speed", it.MaxVel.ToString("0.#"));
                Add("Turn rate", it.TurnVel.ToString("0") + " deg/s");
                Add("Acceleration", it.Accel.ToString("0.#"));
                Add("Strafe speed", it.StrafeVel.ToString("0.#"));
                Add("Energy capacity", it.Res.ToString("0"));
                Add("Energy recharge", it.Recharge.ToString("0.#") + " / s");
                Add("Price", it.Cost.ToString("0") + " Malidium");
            }
            else if (it.IsHull)
            {
                var slots = Gm.ShipSlots(it.Id);
                Add("Hull points", it.Hp.ToString("0"));
                Add("Cargo space", it.Res.ToString("0"));
                Add("Mass factor", it.MassAdjust.ToString("0.##") + "  (lower turns and accelerates faster)");
                Add("Gun mounts", (slots != null ? slots.GunCount : 1).ToString());
                Add("Price", it.Cost.ToString("0") + " Malidium");
            }
            else if (it.IsCargo)
            {
                Add("Extra cargo", "+" + it.Res.ToString("0"));
                Add("Price", it.Cost.ToString("0") + " Malidium");
            }
            return rows;
        }

        private static List<string> Wrap(string text, float width, int size)
        {
            var result = new List<string>();
            if (string.IsNullOrEmpty(text)) return result;
            foreach (var para in text.Replace("\r", "").Split('\n'))
            {
                var words = para.Split(' ');
                string cur = "";
                foreach (var wd in words)
                {
                    string cand = cur.Length == 0 ? wd : cur + " " + wd;
                    if (Ui.Measure(cand, size).X > width && cur.Length > 0)
                    {
                        result.Add(cur);
                        cur = wd;
                    }
                    else cur = cand;
                }
                if (cur.Length > 0) result.Add(cur);
            }
            return result;
        }

        // ---------------------------------------------------------------- drawing

        public override void _Draw()
        {
            DrawCount++;
            if (Gm == null || !_open || !_built) return;
            Vector2 s = Size;
            Vector2 m = GetGlobalMousePosition();
            var p = Gm.Player;

            // background
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0.015f, 0.03f, 0.07f, 1f), true);
            var bayBg = Assets.Texture("art/bay/baybg");
            if (bayBg != null) Ui.TextureKept(this, bayBg, new Rect2(0f, 0f, s.X, s.Y), new Color(0.35f, 0.42f, 0.6f, 0.55f));
            DrawRect(new Rect2(0f, 0f, s.X, 78f), new Color(0.03f, 0.07f, 0.13f, 0.92f), true);
            DrawRect(new Rect2(0f, 78f, s.X, 2f), new Color(0.35f, 0.62f, 0.9f, 0.7f), true);

            Ui.TextShadow(this, new Vector2(22f, 34f), "ORBIT REPAIR BAY", 26, new Color(1f, 0.86f, 0.45f));
            string hullName = Gm.Items.Get(p.HullId)?.Name ?? "Ship";
            string engName = Gm.Items.Get(p.EngineId)?.Name ?? "-";
            string shName = p.ShieldId == 400 ? "No shield" : (Gm.Items.Get(p.ShieldId)?.Name ?? "-");
            Ui.Text(this, new Vector2(24f, 62f), $"{hullName}   |   {engName}   |   {shName}", 15, new Color(0.78f, 0.88f, 1f));
            Ui.Text(this, new Vector2(s.X * 0.52f, 62f), $"Hull {Mathf.CeilToInt(p.Hull)}/{Mathf.RoundToInt(p.MaxHull)}   Shield {Mathf.CeilToInt(p.Shield)}/{Mathf.RoundToInt(p.MaxShield)}   Energy {Mathf.FloorToInt(p.Mana)}/{Mathf.RoundToInt(p.MaxMana)}   Cargo space {Mathf.RoundToInt(p.CargoCapacity)}", 15, new Color(0.7f, 0.82f, 0.96f));
            Ui.TextShadow(this, new Vector2(s.X - 24f, 36f), "MALIDIUM BANK: " + Gm.Stash, 24, new Color(1f, 0.9f, 0.55f), HorizontalAlignment.Right, 380f);
            if (Gm.LastBanked > 0.5f) Ui.Text(this, new Vector2(s.X - 24f, 62f), "Cargo banked on arrival: +" + (int)Gm.LastBanked, 15, new Color(0.55f, 0.95f, 0.75f), HorizontalAlignment.Right, 380f);
            else Ui.Text(this, new Vector2(s.X - 24f, 62f), "Hull, shields and energy fully restored", 15, new Color(0.55f, 0.95f, 0.75f), HorizontalAlignment.Right, 380f);

            // tabs
            for (int i = 0; i < CatNames.Length; i++)
            {
                Rect2 r = TabRect(s, i);
                bool sel = i == _category;
                bool hov = r.HasPoint(m);
                Color fill = sel ? new Color(0.14f, 0.42f, 0.72f, 0.96f) : (hov ? new Color(0.1f, 0.2f, 0.34f, 0.95f) : new Color(0.05f, 0.1f, 0.18f, 0.9f));
                DrawRect(r, fill, true);
                DrawRect(r, sel ? new Color(0.8f, 0.95f, 1f) : new Color(0.3f, 0.45f, 0.65f, 0.75f), false, sel ? 2f : 1.2f);
                Ui.Text(this, new Vector2(r.Position.X, r.Position.Y + 28f), CatNames[i], 17, sel ? Colors.White : new Color(0.8f, 0.88f, 1f), HorizontalAlignment.Center, r.Size.X);
            }
            Rect2 lr = LeaveRect(s);
            Ui.Button(this, lr, "LEAVE BAY", lr.HasPoint(m), true, true, 19);
            Ui.Text(this, new Vector2(18f, lr.Position.Y - 12f), "Click a category, then an item.", 11, new Color(0.6f, 0.7f, 0.85f));
            Ui.Text(this, new Vector2(18f, s.Y - 8f), "Repairs and cargo banking are free.", 11, new Color(0.55f, 0.65f, 0.8f));

            // item list
            Rect2 list = ListRect(s);
            Ui.Panel(this, list, new Color(0.03f, 0.06f, 0.12f, 0.88f), new Color(0.3f, 0.48f, 0.7f, 0.7f), 1.5f);
            if (_items.Count == 0)
            {
                Ui.Wrapped(this, new Vector2(list.Position.X + 18f, list.Position.Y + 40f), list.Size.X - 36f, "No items available in this category yet.\n\nExplore the sector: pickups and mission triggers unlock new weapons, shields, engines and hulls for sale here.", 16, new Color(0.65f, 0.75f, 0.9f));
            }
            foreach (var h in _hot)
            {
                if (h.Kind != 3) continue;
                var it = Gm.Items.Get(h.Arg);
                if (it == null) continue;
                bool sel = _selectedId == it.Id;
                bool hov = h.R.HasPoint(m);
                Color fill = sel ? new Color(0.13f, 0.34f, 0.58f, 0.96f) : (hov ? new Color(0.09f, 0.18f, 0.3f, 0.95f) : new Color(0.05f, 0.09f, 0.16f, 0.85f));
                DrawRect(h.R, fill, true);
                DrawRect(h.R, sel ? new Color(0.8f, 0.95f, 1f) : new Color(0.25f, 0.38f, 0.55f, 0.6f), false, sel ? 2f : 1f);
                var icon = Assets.TextureFromDataPath(it.Icon);
                Rect2 ib = new Rect2(h.R.Position.X + 6f, h.R.Position.Y + 5f, 44f, 44f);
                DrawRect(ib, new Color(0.02f, 0.04f, 0.08f, 0.9f), true);
                if (icon != null) DrawTextureRect(icon, new Rect2(ib.Position + new Vector2(3f, 3f), new Vector2(38f, 38f)), false, Colors.White);
                Ui.Text(this, new Vector2(h.R.Position.X + 58f, h.R.Position.Y + 24f), it.Name, 17, Colors.White);
                bool owned = Gm.IsOwned(it.Id);
                string sub;
                Color subCol;
                if (owned)
                {
                    if (it.IsSecondary)
                    {
                        int ammo = 0;
                        for (int k = 0; k < 3; k++) if (p.Secondary[k].ItemId == it.Id) ammo += p.Secondary[k].Ammo;
                        sub = ammo > 0 ? "OWNED  -  " + ammo + " rounds loaded  -  " + it.Cost.ToString("0") + " / 10 rounds" : "OWNED  -  " + it.Cost.ToString("0") + " / 10 rounds";
                        subCol = new Color(0.55f, 0.92f, 0.7f);
                    }
                    else
                    {
                        sub = "OWNED";
                        subCol = new Color(0.55f, 0.92f, 0.7f);
                    }
                }
                else
                {
                    sub = it.Cost.ToString("0") + " Malidium";
                    subCol = p != null && Gm.Stash >= Gm.PriceOf(it) ? new Color(1f, 0.88f, 0.5f) : new Color(1f, 0.55f, 0.45f);
                }
                Ui.Text(this, new Vector2(h.R.Position.X + 58f, h.R.Position.Y + 44f), sub, 13, subCol);
            }
            int rowH = 60;
            int visible = Mathf.Max(1, (int)((list.Size.Y - 12f) / rowH));
            if (_items.Count > visible)
            {
                Ui.Text(this, new Vector2(list.Position.X, list.Position.Y + list.Size.Y - 4f), "Scroll: mouse wheel.  Showing " + (_scroll + 1) + "-" + Mathf.Min(_items.Count, _scroll + visible) + " of " + _items.Count, 11, new Color(0.6f, 0.7f, 0.85f), HorizontalAlignment.Center, list.Size.X);
            }

            // detail panel
            Rect2 det = new Rect2(s.X - 690f, 92f, 674f, s.Y - 108f);
            Ui.Panel(this, det, new Color(0.03f, 0.06f, 0.12f, 0.88f), new Color(0.3f, 0.48f, 0.7f, 0.7f), 1.5f);
            var selItem = Gm.Items.Get(_selectedId);
            if (selItem == null)
            {
                Ui.Text(this, new Vector2(det.Position.X + 24f, det.Position.Y + 44f), "Select an item on the left.", 20, new Color(0.7f, 0.8f, 0.92f));
                return;
            }
            float dx = det.Position.X + 24f, dy = det.Position.Y + 42f;
            Rect2 bigIcon = new Rect2(dx, dy, 66f, 66f);
            DrawRect(bigIcon, new Color(0.02f, 0.04f, 0.08f, 0.9f), true);
            DrawRect(bigIcon, new Color(0.4f, 0.6f, 0.85f, 0.8f), false, 1.5f);
            var bigTex = Assets.TextureFromDataPath(selItem.Icon);
            if (bigTex != null) DrawTextureRect(bigTex, new Rect2(bigIcon.Position + new Vector2(5f, 5f), new Vector2(56f, 56f)), false, Colors.White);
            Ui.TextShadow(this, new Vector2(dx + 82f, dy + 28f), selItem.Name, 30, new Color(1f, 0.9f, 0.55f));
            Ui.Text(this, new Vector2(dx + 82f, dy + 54f), CatTitles[_category] + "   -   Item " + selItem.Id, 14, new Color(0.62f, 0.74f, 0.9f));

            float y = dy + 100f;
            var descLines = Wrap(selItem.Desc, det.Size.X - 48f, 16);
            foreach (var line in descLines)
            {
                Ui.Text(this, new Vector2(dx, y), line, 16, new Color(0.84f, 0.9f, 0.98f));
                y += 23f;
            }
            y += 12f;
            DrawRect(new Rect2(dx, y - 8f, det.Size.X - 48f, 1.5f), new Color(0.4f, 0.55f, 0.75f, 0.5f), true);
            y += 10f;

            var stats = BuildStats(selItem);
            foreach (var st in stats)
            {
                Ui.Text(this, new Vector2(dx, y), st.K, 16, new Color(0.65f, 0.78f, 0.92f));
                if (st.K == "Note")
                {
                    var nl = Wrap(st.V, det.Size.X - 230f, 15);
                    float ny = y;
                    foreach (var l in nl) { Ui.Text(this, new Vector2(dx + 178f, ny), l, 15, new Color(1f, 0.87f, 0.55f)); ny += 21f; }
                    y = ny + 2f;
                }
                else
                {
                    Ui.Text(this, new Vector2(dx + 178f, y), st.V, 16, Colors.White);
                    y += 25f;
                }
            }

            // status + action buttons
            _detailY = det.Position.Y + det.Size.Y - 74f;
            bool ownedSel = Gm.IsOwned(selItem.Id);
            if (selItem.IsSecondary)
            {
                bool can = Gm.CanBuy(selItem.Id);
                string label = ownedSel ? "BUY 10 ROUNDS  -  " + Gm.PriceOf(selItem) : "BUY  -  " + Gm.PriceOf(selItem) + " Malidium";
                Ui.Button(this, new Rect2(dx, _detailY, 250f, 48f), label, new Rect2(dx, _detailY, 250f, 48f).HasPoint(m), can, true, 18);
                if (ownedSel)
                {
                    for (int i = 0; i < 3; i++)
                    {
                        Rect2 r = new Rect2(dx + 270f + i * 122f, _detailY, 114f, 48f);
                        bool installed = p.Secondary[i].ItemId == selItem.Id;
                        Ui.Button(this, r, "SLOT " + (i + 1) + (installed ? " *" : ""), r.HasPoint(m), true, installed, 17);
                    }
                }
                else
                {
                    Ui.Text(this, new Vector2(dx + 270f, _detailY + 30f), "Buy it to load 10 rounds into a secondary slot.", 13, new Color(0.62f, 0.74f, 0.9f));
                }
            }
            else if (selItem.IsPrimary)
            {
                if (!ownedSel)
                {
                    Rect2 r = new Rect2(dx, _detailY, 250f, 48f);
                    Ui.Button(this, r, "BUY  -  " + Gm.PriceOf(selItem) + " Malidium", r.HasPoint(m), Gm.CanBuy(selItem.Id), true, 18);
                    Ui.Text(this, new Vector2(dx + 270f, _detailY + 30f), "Buying installs it in the first free gun mount.", 13, new Color(0.62f, 0.74f, 0.9f));
                }
                else
                {
                    for (int i = 0; i < 4; i++)
                    {
                        Rect2 r = new Rect2(dx + i * 106f, _detailY, 98f, 48f);
                        bool allowed = PlayerController.IsAllowedSlot(i, p.GunSlots);
                        bool installed = p.Primary[i] == selItem.Id;
                        string label = "SLOT " + (i + 1) + (installed ? " *" : (allowed ? "" : " -"));
                        Ui.Button(this, r, label, r.HasPoint(m), allowed, installed, 16);
                    }
                    bool canRemove = false;
                    for (int i = 1; i < 4; i++) if (p.Primary[i] == selItem.Id) canRemove = true;
                    Rect2 rr = new Rect2(dx + 4f * 106f + 8f, _detailY, 112f, 48f);
                    Ui.Button(this, rr, "REMOVE", rr.HasPoint(m), canRemove, false, 16);
                    Ui.Text(this, new Vector2(dx, _detailY - 12f), "Click a slot to install (* = installed). REMOVE clears slot 2-4. Slot 1 always works; extra slots need more gun mounts.", 12, new Color(0.62f, 0.74f, 0.9f));
                }
            }
            else if (selItem.IsShield || selItem.IsEngine || selItem.IsHull)
            {
                if (!ownedSel)
                {
                    Rect2 r = new Rect2(dx, _detailY, 250f, 48f);
                    Ui.Button(this, r, "BUY  -  " + Gm.PriceOf(selItem) + " Malidium", r.HasPoint(m), Gm.CanBuy(selItem.Id), true, 18);
                    Ui.Text(this, new Vector2(dx + 270f, _detailY + 30f), "Buying installs it on your ship immediately.", 13, new Color(0.62f, 0.74f, 0.9f));
                }
                else
                {
                    bool installed = (selItem.IsShield && p.ShieldId == selItem.Id) || (selItem.IsEngine && p.EngineId == selItem.Id) || (selItem.IsHull && p.HullId == selItem.Id);
                    Rect2 r = new Rect2(dx, _detailY, 250f, 48f);
                    Ui.Button(this, r, installed ? "INSTALLED" : "EQUIP", r.HasPoint(m), !installed, true, 18);
                }
            }
            else if (selItem.IsCargo)
            {
                if (!ownedSel)
                {
                    Rect2 r = new Rect2(dx, _detailY, 250f, 48f);
                    Ui.Button(this, r, "BUY  -  " + Gm.PriceOf(selItem) + " Malidium", r.HasPoint(m), Gm.CanBuy(selItem.Id), true, 18);
                }
                else
                {
                    Ui.Text(this, new Vector2(dx, _detailY + 30f), "INSTALLED  -  cargo capacity bonus applied.", 17, new Color(0.55f, 0.92f, 0.7f));
                }
            }

            if (Gm.BayNoticeTimer > 0f && !string.IsNullOrEmpty(Gm.BayNotice))
            {
                float a = Mathf.Clamp(Gm.BayNoticeTimer * 2f, 0f, 1f);
                Vector2 size = Ui.Measure(Gm.BayNotice, 17);
                float wN = size.X + 36f;
                Rect2 nr = new Rect2(s.X * 0.5f - wN * 0.5f, 82f, wN, 32f);
                Ui.Panel(this, nr, new Color(0.04f, 0.1f, 0.18f, 0.94f * a), new Color(0.5f, 0.82f, 1f, 0.85f * a), 1.5f);
                Ui.Text(this, new Vector2(nr.Position.X, nr.Position.Y + 22f), Gm.BayNotice, 17, new Color(1f, 0.95f, 0.7f, a), HorizontalAlignment.Center, nr.Size.X);
            }
            Ui.Cursor(this, m);
        }
    }
}
