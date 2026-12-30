# UI

The HUD, title/difficulty/load/pause/controls/victory menus and the Repair Bay
shop are custom-drawn `Control` canvases created at runtime in
`scripts/Core/GameManager.cs`:

- `scripts/UI/HudLayer.cs`
- `scripts/UI/MenuUI.cs`
- `scripts/UI/RepairBayUI.cs`
- `scripts/UI/UiUtil.cs`

No separate `.tscn` files are needed.
