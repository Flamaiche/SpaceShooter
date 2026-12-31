package markershape.editor.ui;

import markershape.config.ConfigParametres;
import markershape.editor.ui.control.Button;
import markershape.editor.ui.control.ColorPanel;
import markershape.editor.ui.control.EntityListPanel;
import markershape.editor.ui.control.FilterPanel;
import markershape.editor.ui.control.LayerPanel;
import markershape.editor.ui.control.ToolParamsPanel;
import markershape.editor.ui.control.PrefabPanel;
import markershape.editor.layer.LayerStack;
import markershape.editor.ui.control.OriginPanel;
import markershape.editor.ui.menu.BlurBackground;
import markershape.editor.ui.menu.ConfirmDeletePopup;
import markershape.editor.ui.menu.ConfirmSavePopup;
import markershape.editor.ui.menu.NewMenu;
import markershape.editor.ui.menu.ToolPalette;
import markershape.editor.ui.util.TextColor;

/**
 * Top-level UI panel for the shape editor: renders side bars with editor tools
 * and manages attached panels/popups (no top/bottom bars).
 */
public class EditorUI extends Panel {
    private int width, height;
    public static final int SIDE_L = 280;
    public static final int SIDE_R = 260;
    public static final int BTN_W = 130;
    public static final int BTN_H = 30;
    public static final int PAD = 10;
    private Button saveBtn, quitBtn, exportGameBtn, filterBtn, newBtn, outilsBtn, origineBtn;
    private String currentFile;

    public boolean transparentBar = true;

    public final FilterPanel filter;
    public final NewMenu newMenu;
    public final ToolPalette toolsPal;
    public final ConfirmSavePopup confirmSave;
    public final ConfirmDeletePopup confirmDelete;
    public final EntityListPanel entityList;
    public final OriginPanel origin;
    public final ColorPanel color;
    public final LayerPanel layerPanel;
    public final markershape.editor.ui.control.MultiSelectionPanel multiSelection;
    public final ToolParamsPanel toolParams;
    public final PrefabPanel prefabs;
    private Runnable onDupliAction, onMoveAction;
    private java.util.function.Consumer<String> onPrimitiveAction;
    private java.util.function.Consumer<String> onPrefabAction;
    private float lastMenuR = -1f, lastMenuG = -1f, lastMenuB = -1f;
    private boolean lastTransparentUI;
    private int hudLodLevel = 0;
    private int hudTotalFaces = 0;
    private int hudRenderedFaces = 0;
    private float hudLodDistance = 0f;
    private boolean hudHasMesh = false;

    /** Stores LOD statistics for the on-screen HUD. */
    public void setLodStats(int level, float dist, int rendered, int total) {
        hudLodLevel = level;
        hudLodDistance = dist;
        hudRenderedFaces = rendered;
        hudTotalFaces = total;
        hudHasMesh = total > 0;
    }

    /**
     * Builds the side bars, their buttons, and all attached panels/popups.
     */
    public EditorUI(UIResources res, int w, int h,
                    Runnable onSave, Runnable onQuit) {
        super(res);

        filter = new FilterPanel(res);
        newMenu = new NewMenu(res);
        toolsPal = new ToolPalette(res);
        confirmSave = new ConfirmSavePopup(res);
        confirmDelete = new ConfirmDeletePopup(res);
        entityList = new EntityListPanel(res);
        origin = new OriginPanel(res);
        color = new ColorPanel(res);
        layerPanel = new LayerPanel(res);
        multiSelection = new markershape.editor.ui.control.MultiSelectionPanel(res);
        prefabs = new PrefabPanel(res,
            name -> { if (onPrefabAction != null) onPrefabAction.accept(name); },
            () -> { }, null);
        toolParams = new ToolParamsPanel(res, null,
            () -> { if (onDupliAction != null) onDupliAction.run(); },
            () -> { if (onMoveAction != null) onMoveAction.run(); },
            kind -> { if (onPrimitiveAction != null) onPrimitiveAction.accept(kind); },
            () -> { },
            () -> { },
            (axis, weld) -> { if (onMirrorAction != null) onMirrorAction.accept(axis, weld); },
            () -> { if (onBackgroundChange != null) onBackgroundChange.run(); },
            axis -> { if (onFlattenAction != null) onFlattenAction.accept(axis); });

        saveBtn = new Button(res, "Sauvegarder", 0, 0, BTN_W, BTN_H, onSave);
        saveBtn.textScale = 1.1f;
        quitBtn = new Button(res, "Quitter", 0, 0, BTN_W, BTN_H, onQuit);
        quitBtn.textScale = 1.1f;
        exportGameBtn = new Button(res, "Exporter jeu", 0, 0, BTN_W, BTN_H, () -> { });
        exportGameBtn.textScale = 1.0f;
        newBtn = new Button(res, "Créer", 0, 0, BTN_W, BTN_H, () -> {
            newMenu.toggle();
            toolParams.close();
            prefabs.close();
            toolsPal.close();
            filter.setOpen(false);
            origin.setOpen(false);
        });
        newBtn.textScale = 1.1f;
        filterBtn = new Button(res, "Filtre", 0, 0, BTN_W, BTN_H, () -> {
            filter.toggle();
            toolParams.close();
            prefabs.close();
            newMenu.close();
            toolsPal.close();
            origin.setOpen(false);
        });
        filterBtn.textScale = 1.1f;
        outilsBtn = new Button(res, "Outils", 0, 0, BTN_W, BTN_H, () -> {
            toolsPal.toggle();
            toolParams.close();
            prefabs.close();
            newMenu.close();
            filter.setOpen(false);
            origin.setOpen(false);
        });
        outilsBtn.textScale = 1.1f;
        origineBtn = new Button(res, "Origine", 0, 0, BTN_W, BTN_H, () -> {
            origin.toggle();
            toolParams.close();
            prefabs.close();
            newMenu.close();
            filter.setOpen(false);
            toolsPal.close();
        });
        origineBtn.textScale = 1.1f;

        addChild(saveBtn);
        addChild(quitBtn);
        addChild(exportGameBtn);
        addChild(newBtn);
        addChild(filterBtn);
        addChild(outilsBtn);
        addChild(origineBtn);
        addChild(toolsPal);
        addChild(newMenu);
        addChild(filter);
        addChild(origin);
        addChild(color);
        addChild(layerPanel);
        addChild(multiSelection);
        addChild(toolParams);
        addChild(prefabs);
        addChild(confirmSave);
        addChild(confirmDelete);

        setSize(w, h);
    }

    /** Resizes the UI to the given window dimensions and re-lays-out all panels and buttons. */
    public void setSize(int w, int h) {
        width = w;
        height = h;
        res.setSize(w, h);
        x = 0;
        y = 0;
        this.w = w;
        this.h = h;
        filter.setSize(w, h);
        confirmSave.setSize(w, h);
        confirmDelete.setSize(w, h);
        newMenu.setSize(w, h);
        toolsPal.setSize(w, h);
        entityList.setSize(w, h);
        color.setSize(w, h);
        layerPanel.setPosition(PAD, 172);
        layerPanel.setAvailableHeight(Math.max(120, h * 58f / 100f - 180f));
        multiSelection.setPosition(PAD, layerPanel.y + layerPanel.h + 6);

        float lx = PAD;
        float ly = PAD;
        newBtn.x = lx; newBtn.y = ly; ly += BTN_H + 6;
        outilsBtn.x = lx; outilsBtn.y = ly; ly += BTN_H + 6;
        origineBtn.x = lx; origineBtn.y = ly; ly += BTN_H + 6;
        filterBtn.x = lx; filterBtn.y = ly;

        float rx = width - SIDE_R + PAD;
        float ry = PAD;
        saveBtn.x = rx; saveBtn.y = ry; ry += BTN_H + 6;
        quitBtn.x = rx; quitBtn.y = ry;
        exportGameBtn.x = rx; exportGameBtn.y = ry + BTN_H + 6;

        syncFromConfig();
    }

    /** Syncs button colors and transparency from the current configuration. */
    public void syncFromConfig() {
        transparentBar = BlurBackground.transparentUI;
        boolean opaque = !BlurBackground.transparentUI;
        saveBtn.showBackground = opaque;
        quitBtn.showBackground = opaque;
        exportGameBtn.showBackground = opaque;
        newBtn.showBackground = opaque;
        filterBtn.showBackground = opaque;
        outilsBtn.showBackground = opaque;
        origineBtn.showBackground = opaque;

        if (opaque) {
            saveBtn.bgR = BlurBackground.menuR; saveBtn.bgG = BlurBackground.menuG; saveBtn.bgB = BlurBackground.menuB;
            exportGameBtn.bgR = BlurBackground.menuR; exportGameBtn.bgG = BlurBackground.menuG; exportGameBtn.bgB = BlurBackground.menuB;
            quitBtn.bgR = BlurBackground.menuR; quitBtn.bgG = BlurBackground.menuG; quitBtn.bgB = BlurBackground.menuB;
            newBtn.bgR = BlurBackground.menuR; newBtn.bgG = BlurBackground.menuG; newBtn.bgB = BlurBackground.menuB;
            filterBtn.bgR = BlurBackground.menuR; filterBtn.bgG = BlurBackground.menuG; filterBtn.bgB = BlurBackground.menuB;
            outilsBtn.bgR = BlurBackground.menuR; outilsBtn.bgG = BlurBackground.menuG; outilsBtn.bgB = BlurBackground.menuB;
            origineBtn.bgR = BlurBackground.menuR; origineBtn.bgG = BlurBackground.menuG; origineBtn.bgB = BlurBackground.menuB;
        }

        float[] t = res.textColor();
        saveBtn.textR = t[0]; saveBtn.textG = t[1]; saveBtn.textB = t[2];
        quitBtn.textR = t[0]; quitBtn.textG = t[1]; quitBtn.textB = t[2];
        filterBtn.textR = t[0]; filterBtn.textG = t[1]; filterBtn.textB = t[2];
        newBtn.textR = t[0]; newBtn.textG = t[1]; newBtn.textB = t[2];
        outilsBtn.textR = t[0]; outilsBtn.textG = t[1]; outilsBtn.textB = t[2];
        origineBtn.textR = t[0]; origineBtn.textG = t[1]; origineBtn.textB = t[2];

        if (opaque) {
            setActiveMode(newMenu.getActiveMode());
        }
    }

    /** Updates the view with the current file name, re-syncing colors when needed, then renders. */
    public void render(String currentFile) {
        if (BlurBackground.menuR != lastMenuR || BlurBackground.menuG != lastMenuG || BlurBackground.menuB != lastMenuB
            || BlurBackground.transparentUI != lastTransparentUI) {
            lastMenuR = BlurBackground.menuR; lastMenuG = BlurBackground.menuG; lastMenuB = BlurBackground.menuB;
            lastTransparentUI = BlurBackground.transparentUI;
            syncFromConfig();
        }
        this.currentFile = currentFile;
        render();
    }

    /** Draws the side bar backgrounds. */
    @Override
    protected void drawBackground() {
        float[] c = res.menuColor();
        float a = BlurBackground.panelAlpha();
        res.drawQuad(0, 0, SIDE_L, height, c[0], c[1], c[2], a);
        res.drawQuad(width - SIDE_R, 0, SIDE_R, height, c[0], c[1], c[2], a);
        res.drawQuad(SIDE_L, height - 20, width - SIDE_L - SIDE_R, 20,
            c[0] * 0.78f, c[1] * 0.78f, c[2] * 0.78f, a);
    }

    public boolean modeStatusVisible;
    public String modeStatus = "";
    private java.util.List<String> measureLines = java.util.List.of();
    private String statusLine = "";

    /** Sets the compact bottom status line. */
    public void setStatusLine(String line) { statusLine = line == null ? "" : line; }

    /** Sets permanent measurement lines shown in the right sidebar. */
    public void setMeasureLines(java.util.List<String> lines) {
        measureLines = lines;
    }

    /** Renders labels and positions attached panels relative to side bars. */
    @Override
    protected void renderContent() {
        String label = currentFile != null ? currentFile.replace(".json", "") : "[no shape]";
        float[] t = res.textColor();
        res.drawText("MarkerShape", PAD, 170, 1.0f, t[0], t[1], t[2]);
        res.drawText(label, PAD, 186, 0.9f, t[0] * 0.85f, t[1] * 0.85f, t[2] * 0.85f);

        float ry = PAD + BTN_H * 2 + 18;
        if (modeStatusVisible && modeStatus != null && !modeStatus.isEmpty()) {
            res.drawText(modeStatus, width - SIDE_R + PAD, ry, 0.9f, t[0], t[1], t[2]);
            ry += 16;
        }

        for (String line : measureLines) {
            if (ry > height - 230) break;
            res.drawText(line, width - SIDE_R + PAD, ry, 0.82f, t[0] * 0.9f, t[1] * 0.9f, t[2] * 0.9f);
            ry += 14;
        }

        if (hudHasMesh) {
            String s = String.format("LOD %d  %d/%d", hudLodLevel, hudRenderedFaces, hudTotalFaces);
            res.drawText(s, width - SIDE_R + PAD, height - 48, 0.9f, t[0], t[1], t[2]);
            res.drawText(String.format("d=%.1f", hudLodDistance), width - SIDE_R + PAD, height - 32, 0.9f, t[0], t[1], t[2]);
        }

        if (!statusLine.isEmpty()) {
            res.drawText(statusLine, SIDE_L + PAD, height - 15, 0.9f,
                t[0] * 0.9f, t[1] * 0.9f, t[2] * 0.9f);
        }

        newMenu.setBtnPos(newBtn.x, newBtn.y);
        toolsPal.setBtnPos(outilsBtn.x, outilsBtn.y);
        filter.setPosition(filterBtn.x, filterBtn.y);
        origin.setPosition(origineBtn.x, origineBtn.y);
        toolParams.setBtnPos(outilsBtn.x, outilsBtn.y);
        toolParams.setOpenPrefabs(() -> { prefabs.setOpen(true); toolParams.close(); });
        prefabs.setBtnPos(outilsBtn.x, outilsBtn.y);
        color.setPosition(width - SIDE_R + PAD, height - color.panelHeight() - 70);
    }

    private java.util.function.BiConsumer<Integer, Boolean> onMirrorAction;
    private Runnable onBackgroundChange;
    private java.util.function.IntConsumer onFlattenAction;

    /** Sets the callback invoked when flattening the selection. */
    public void setFlattenCallback(java.util.function.IntConsumer cb) { onFlattenAction = cb; }

    /** Sets the callback invoked when the editor background colour changes. */
    public void setBackgroundChangeCallback(Runnable cb) { onBackgroundChange = cb; }

    /** Sets the callback invoked to export the flattened game shape. */
    public void setExportCallback(Runnable cb) { exportGameBtn.action = cb; }

    /** Sets the callback invoked to save the current selection as a prefab. */
    public void setPrefabSaveCallback(Runnable onSave) { prefabs.setOnSave(onSave); }

    /** Sets the callbacks invoked by the tool-parameters and prefab popups. */
    public void setToolCallbacks(Runnable onDupli, Runnable onMove,
                                 java.util.function.Consumer<String> onPrimitive,
                                 java.util.function.Consumer<String> onPrefab) {
        this.onDupliAction = onDupli;
        this.onMoveAction = onMove;
        this.onPrimitiveAction = onPrimitive;
        this.onPrefabAction = onPrefab;
    }

    /** Closes all floating tool popups. */
    public void closeToolPopups() {
        toolParams.close();
        prefabs.close();
    }

    /** Shows or hides the colour picker used while placing new geometry. */
    public void setColorPanelVisible(boolean v) { color.setShown(false); }

    /** Renders the entity list panel (drawn separately from side bars). */
    public void renderEntityList() {
        entityList.render();
    }

    /** Returns whether the given point lies over any UI element that should consume mouse events. */
    public boolean isOverUI(float mx, float my) {
        if (mx < SIDE_L || mx > width - SIDE_R) return true;
        if (filter.contains(mx, my)) return true;
        if (origin.contains(mx, my)) return true;
        if (newMenu.contains(mx, my)) return true;
        if (toolsPal.contains(mx, my)) return true;
        if (confirmSave.contains(mx, my)) return true;
        if (confirmDelete.contains(mx, my)) return true;
        if (entityList.contains(mx, my)) return true;
        if (layerPanel.contains(mx, my)) return true;
        if (multiSelection.contains(mx, my)) return true;
        if (color.contains(mx, my)) return true;
        if (toolParams.contains(mx, my)) return true;
        if (prefabs.contains(mx, my)) return true;
        return false;
    }

    /** Returns whether the given point is over the save button. */
    public boolean isSaveClicked(float mx, float my) { return saveBtn.contains(mx, my); }

    /** Returns whether the given point is over the quit button. */
    public boolean isQuitClicked(float mx, float my) { return quitBtn.contains(mx, my); }

    /** Handles a click on the New button or one of its menu items. */
    public int clickNew(float mx, float my) {
        if (newBtn.contains(mx, my)) {
            newBtn.click(mx, my);
            return -2;
        }
        return newMenu.clickItem(mx, my);
    }

    /** Handles a click on the Tools button or one of its tool palette items. */
    public int clickTools(float mx, float my) {
        if (outilsBtn.contains(mx, my)) {
            outilsBtn.click(mx, my);
            return -2;
        }
        return toolsPal.clickItem(mx, my);
    }

    /** Returns whether the tool palette is currently open. */
    public boolean isToolsOpen() { return toolsPal.isOpen(); }
    /** Closes the tool palette. */
    public void closeToolsPal() { toolsPal.close(); }

    /** Handles a click on the entity list and returns the result code. */
    public int clickEntityList(float mx, float my) { return entityList.clickList(mx, my); }

    /** Handles a click on the creation colour panel (returns 1 if consumed). */
    public int clickColor(float mx, float my) { return color.clickColor(mx, my); }

    /** Records the current creation colour as the most recently used one. */
    public void recordCreateColor() { color.recordCurrentColor(); }

    /** Propagates the active creation mode to the New menu and tool palette for highlighting. */
    public void setActiveMode(int mode) {
        newMenu.setActiveMode(mode);
        toolsPal.setActiveMode(mode);
        if (BlurBackground.transparentUI) {
            float[] t = res.textColor();
            newBtn.textR = t[0]; newBtn.textG = t[1]; newBtn.textB = t[2];
        } else {
            if (mode == 0) {
                newBtn.bgR = 0.4f; newBtn.bgG = 0.25f; newBtn.bgB = 0.15f;
            } else if (mode == 1) {
                newBtn.bgR = 0.4f; newBtn.bgG = 0.15f; newBtn.bgB = 0.15f;
            } else {
                newBtn.bgR = 0.25f; newBtn.bgG = 0.3f; newBtn.bgB = 0.25f;
            }
            float tc = TextColor.contrast(newBtn.bgR, newBtn.bgG, newBtn.bgB);
            newBtn.textR = tc; newBtn.textG = tc; newBtn.textB = tc;
        }
    }

    /** Closes the New menu. */
    public void closeNewMenu() { newMenu.close(); }

    /** Shows the save-confirmation popup. */
    public void showConfirmSave() { confirmSave.show(); }
    /** Closes the save-confirmation popup. */
    public void closeConfirmSave() { confirmSave.close(); }
    /** Returns whether the save-confirmation popup is visible. */
    public boolean isConfirmSaveVisible() { return confirmSave.isVisible(); }
    /** Sets the action to run when the save-confirmation popup is confirmed. */
    public void setConfirmSaveAction(Runnable r) { confirmSave.setConfirmAction(r); }
    /** Returns the action stored on the save-confirmation popup. */
    public Runnable getConfirmSaveAction() { return confirmSave.getConfirmAction(); }
    /** Handles a click on the save-confirmation popup buttons. */
    public int clickConfirmSave(float mx, float my) { return confirmSave.clickBtn(mx, my); }

    /** Shows the delete-confirmation popup. */
    public void showConfirmDelete() { confirmDelete.show(); }
    /** Closes the delete-confirmation popup. */
    public void closeConfirmDelete() { confirmDelete.close(); }
    /** Returns whether the delete-confirmation popup is visible. */
    public boolean isConfirmDeleteVisible() { return confirmDelete.isVisible(); }
    /** Sets the action to run when the delete-confirmation popup is confirmed. */
    public void setConfirmDeleteAction(Runnable r) { confirmDelete.setConfirmAction(r); }
    /** Returns the action stored on the delete-confirmation popup. */
    public Runnable getConfirmDeleteAction() { return confirmDelete.getConfirmAction(); }
    /** Handles a click on the delete-confirmation popup buttons. */
    public int clickConfirmDelete(float mx, float my) { return confirmDelete.clickBtn(mx, my); }

    /** Handles a click on the filter button or the filter panel. */
    public int clickFilter(float mx, float my) {
        if (filterBtn.contains(mx, my)) { filterBtn.click(mx, my); newMenu.close(); toolsPal.close(); origin.setOpen(false); return -2; }
        return filter.clickFilter(mx, my);
    }

    /** Handles a click on the origin button or the origin offset panel. */
    public int clickOrigin(float mx, float my) {
        if (origineBtn.contains(mx, my)) { origineBtn.click(mx, my); newMenu.close(); toolsPal.close(); filter.setOpen(false); return 0; }
        return origin.clickOrigin(mx, my);
    }

    /** Closes the origin panel. */
    public void closeOrigin() { origin.setOpen(false); }
    /** Returns whether the origin panel is open. */
    public boolean isOriginOpen() { return origin.isOpen(); }

    /** Returns whether the filter panel is open. */
    public boolean isFilterOpen() { return filter.isOpen(); }
    /** Returns the filter panel's vertex/edge visibility flags. */
    public boolean[] getFilterValues() { return filter.filterValues; }
    /** Returns the filter panel's slider values. */
    public float[] getSliderValues() { return filter.sliderValues; }
    /** Returns the configured grid spacing. */
    public float getGridStep() { return filter.getGridStep(); }
    /** Sets the grid spacing. */
    public void setGridStep(float v) { filter.setGridStep(v); }
    /** Returns whether vertex magnetizing is enabled. */
    public boolean isMagnetEnabled() { return filter.isMagnetEnabled(); }
    /** Enables or disables vertex magnetizing. */
    public void setMagnetEnabled(boolean v) { filter.setMagnetEnabled(v); }
    /** Returns the magnet snap radius in pixels. */
    public float getMagnetRadius() { return filter.getMagnetRadius(); }
    /** Sets the magnet snap radius in pixels. */
    public void setMagnetRadius(float v) { filter.setMagnetRadius(v); }

    /** Registers a callback invoked whenever the filter panel settings change. */
    public void setFilterCallback(Runnable cb) { filter.setFilterCallback(cb); }
}
