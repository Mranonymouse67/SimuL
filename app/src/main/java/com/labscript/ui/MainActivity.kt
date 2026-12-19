package com.labscript.ui

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.labscript.R
import com.labscript.databinding.ActivityMainBinding
import com.labscript.engine.render.JsonParse
import java.io.File

/**
 * The R2010a desktop on a phone: menu bar, toolbar, shortcuts bar, docked panels (Current Folder, Command Window or Editor,
 * Workspace, Command History), a figure window with its own menus and toolbar, and a status bar with a Start button.
 * Wide screens (600 dp and up) show the docks side by side as in MATLAB; narrow screens show one panel at a time and switch
 * with the tabs in the status bar. All engine work goes through [EngineViewModel].
 */
class MainActivity : AppCompatActivity(), EngineViewModel.Listener, FigureView.Callbacks {

    private enum class Panel { FOLDER, COMMAND, EDITOR, WORKSPACE, HISTORY, FIGURE }

    private class Hdr(val bar: View, val title: TextView, val close: TextView?)

    private lateinit var b: ActivityMainBinding
    private val vm: EngineViewModel by viewModels()
    private var shownFigure = -1
    private var histPos = 0
    private var pointMode = false

    // ---- desktop state
    private var active = Panel.COMMAND
    private var editorInCenter = false
    private var showFolder = true
    private var showWorkspace = true
    private var showHistory = true
    private var figureOpen = false
    private var figToolbarOn = true
    private var figMode = FigureView.BROWSE
    private var menuForFigure: Boolean? = null
    private val headers = HashMap<Panel, Hdr>()
    private val tabViews = HashMap<Panel, TextView>()

    /** System file picker for .m scripts and Simulink .mdl models (copied into the app's scripts folder). */
    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importFrom(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // targetSdk 36 is edge-to-edge: pad the root by system bars + keyboard
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        if (savedInstanceState != null) restoreState(savedInstanceState)

        addHeader(b.dockFolder, Panel.FOLDER, getString(R.string.title_folder)) { closePanel(Panel.FOLDER) }
        addHeader(b.dockCommand, Panel.COMMAND, getString(R.string.title_command), null)
        addHeader(b.dockEditor, Panel.EDITOR, getString(R.string.title_editor)) { closePanel(Panel.EDITOR) }
        addHeader(b.dockWorkspace, Panel.WORKSPACE, getString(R.string.title_workspace)) { closePanel(Panel.WORKSPACE) }
        addHeader(b.dockHistory, Panel.HISTORY, getString(R.string.title_history)) { closePanel(Panel.HISTORY) }
        buildDockTabs()

        // desktop toolbar
        b.tbNew.setOnClickListener { newScript() }
        b.tbOpen.setOnClickListener { chooseFile() }
        b.tbCut.setOnClickListener { editAction(android.R.id.cut) }
        b.tbCopy.setOnClickListener { editAction(android.R.id.copy) }
        b.tbPaste.setOnClickListener { editAction(android.R.id.paste) }
        b.tbUndo.setOnClickListener { editAction(android.R.id.undo) }
        b.tbRedo.setOnClickListener { editAction(android.R.id.redo) }
        b.tbHelp.setOnClickListener { showAbout() }
        b.tbUp.setOnClickListener { activate(Panel.FOLDER) }

        // shortcuts bar
        b.scExamples.setOnClickListener { chooseFile() }
        b.scClear.setOnClickListener { vm.clearConsole() }
        b.scSettings.setOnClickListener { showSettings() }

        // Start button
        b.btnStart.setOnClickListener { startMenu(it) }

        // Command Window
        b.btnRun.setOnClickListener { if (vm.busy) vm.cancelRun() else runCommand() }
        b.btnHistUp.setOnClickListener { history(-1) }
        b.btnHistDown.setOnClickListener { history(1) }
        b.cmd.setOnFocusChangeListener { _, has -> if (has) setActive(Panel.COMMAND) }

        // Editor
        b.btnFiles.setOnClickListener { chooseFile() }
        b.btnImport.setOnClickListener { importLauncher.launch(arrayOf("*/*")) }
        b.btnSave.setOnClickListener { saveFile() }
        b.btnEditorRun.setOnClickListener { if (vm.busy) vm.cancelRun() else runEditor() }
        b.editor.setOnFocusChangeListener { _, has -> if (has) setActive(Panel.EDITOR) }
        b.fileName.setOnFocusChangeListener { _, has -> if (has) setActive(Panel.EDITOR) }

        // Figure window
        b.figureView.callbacks = this
        b.btnFigPrev.setOnClickListener { stepFigure(-1) }
        b.btnFigNext.setOnClickListener { stepFigure(1) }
        b.btnFigCancel.setOnClickListener { vm.cancelPoint(); endPointMode() }
        b.tbfSave.setOnClickListener { exportFigure() }
        b.tbfPrint.setOnClickListener { exportFigure() }
        b.tbfSelect.setOnClickListener { setFigMode(FigureView.BROWSE) }
        b.tbfZoomIn.setOnClickListener { setFigMode(FigureView.ZOOM_IN) }
        b.tbfZoomOut.setOnClickListener { setFigMode(FigureView.ZOOM_OUT) }
        b.tbfPan.setOnClickListener { setFigMode(FigureView.PAN) }
        b.tbfCursor.setOnClickListener { setFigMode(FigureView.CURSOR) }
        b.tbfReset.setOnClickListener { b.figureView.resetView() }
        setFigMode(figMode)

        if (histPos == 0) histPos = vm.history.size
        refreshFigure()
        applyLayout()
        onConsole()
        refreshHistory()
        refreshWorkspace()
        refreshFolder()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("active", active.ordinal)
        outState.putBoolean("editorInCenter", editorInCenter)
        outState.putBoolean("showFolder", showFolder)
        outState.putBoolean("showWorkspace", showWorkspace)
        outState.putBoolean("showHistory", showHistory)
        outState.putBoolean("figureOpen", figureOpen)
        outState.putBoolean("figToolbarOn", figToolbarOn)
        outState.putInt("figMode", figMode)
        outState.putInt("shownFigure", shownFigure)
    }

    private fun restoreState(s: Bundle) {
        active = Panel.entries[s.getInt("active", Panel.COMMAND.ordinal).coerceIn(0, Panel.entries.size - 1)]
        editorInCenter = s.getBoolean("editorInCenter", false)
        showFolder = s.getBoolean("showFolder", true)
        showWorkspace = s.getBoolean("showWorkspace", true)
        showHistory = s.getBoolean("showHistory", true)
        figureOpen = s.getBoolean("figureOpen", false)
        figToolbarOn = s.getBoolean("figToolbarOn", true)
        figMode = s.getInt("figMode", FigureView.BROWSE)
        shownFigure = s.getInt("shownFigure", -1)
    }

    override fun onStart() {
        super.onStart()
        vm.listener = this
        onConsole()
        onBusy(vm.busy)
        b.figureView.dark = vm.darkFigure
        refreshFigure()
        refreshWorkspace()
        refreshFolder()
        val prompt = vm.pendingPrompt
        if (prompt != null) askInput(prompt)
        if (vm.pendingPointFigure >= 0) onPointRequest(vm.pendingPointFigure)
    }

    override fun onStop() {
        vm.listener = null
        super.onStop()
    }

    // ---- small helpers
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun color(id: Int): Int = ContextCompat.getColor(this, id)

    private fun vis(v: Boolean): Int = if (v) View.VISIBLE else View.GONE

    private fun wide(): Boolean = resources.configuration.screenWidthDp >= 600

    private val selectableRes: Int by lazy {
        val tv = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
        tv.resourceId
    }

    // ---- panels and docking
    /** Adds the blue/grey title bar (title and a close cross) at the top of a dock; the layout holds only the bodies. */
    private fun addHeader(container: LinearLayout, panel: Panel, title: String, onClose: (() -> Unit)?) {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        val t = TextView(this)
        t.text = title
        t.textSize = 12f
        t.setTypeface(null, Typeface.BOLD)
        t.setPadding(dp(8), dp(4), dp(8), dp(4))
        bar.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        var x: TextView? = null
        if (onClose != null) {
            val cross = TextView(this)
            cross.text = "\u2715"
            cross.textSize = 13f
            cross.setPadding(dp(12), dp(4), dp(12), dp(4))
            cross.setOnClickListener { onClose() }
            bar.addView(cross)
            x = cross
        }
        bar.setOnClickListener { setActive(panel) }
        container.addView(bar, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        headers[panel] = Hdr(bar, t, x)
    }

    private fun updateHeaders() {
        for ((p, h) in headers) {
            val on = p == active
            h.bar.setBackgroundColor(color(if (on) R.color.title_active else R.color.title_inactive))
            val fg = color(if (on) R.color.title_active_text else R.color.title_inactive_text)
            h.title.setTextColor(fg)
            h.close?.setTextColor(fg)
        }
    }

    /** Only marks a panel as the active one (blue title bar); it does not change what is visible. */
    private fun setActive(p: Panel) {
        if (active == p) return
        active = p
        updateHeaders()
        updateTabs()
    }

    private fun buildDockTabs() {
        val list = listOf(
            Panel.COMMAND to R.string.title_command,
            Panel.EDITOR to R.string.title_editor,
            Panel.FOLDER to R.string.title_folder,
            Panel.WORKSPACE to R.string.title_workspace,
            Panel.HISTORY to R.string.title_history,
            Panel.FIGURE to R.string.tab_figure
        )
        for ((p, label) in list) {
            val t = TextView(this)
            t.setText(label)
            t.textSize = 12f
            t.setTextColor(color(R.color.text_main))
            t.setPadding(dp(10), dp(9), dp(10), dp(9))
            t.setBackgroundResource(selectableRes)
            t.setOnClickListener { activate(p) }
            b.dockTabs.addView(t)
            tabViews[p] = t
        }
    }

    private fun updateTabs() {
        for ((p, t) in tabViews) {
            val on = if (p == Panel.FIGURE) figureOpen else !figureOpen && p == active
            t.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            if (on) t.setBackgroundColor(color(R.color.title_inactive)) else t.setBackgroundResource(selectableRes)
        }
        tabViews[Panel.FIGURE]?.visibility = vis(vm.figureIds().isNotEmpty())
    }

    /** Brings a panel to the front: shows it if it was closed and makes it the active one. */
    private fun activate(p: Panel) {
        when (p) {
            Panel.COMMAND -> { figureOpen = false; editorInCenter = false; active = p }
            Panel.EDITOR -> { figureOpen = false; editorInCenter = true; active = p }
            Panel.FOLDER -> { figureOpen = false; showFolder = true; active = p }
            Panel.WORKSPACE -> { figureOpen = false; showWorkspace = true; active = p }
            Panel.HISTORY -> { figureOpen = false; showHistory = true; active = p }
            Panel.FIGURE -> figureOpen = true
        }
        applyLayout()
    }

    private fun closePanel(p: Panel) {
        when (p) {
            Panel.FOLDER -> showFolder = false
            Panel.WORKSPACE -> showWorkspace = false
            Panel.HISTORY -> showHistory = false
            Panel.EDITOR -> editorInCenter = false
            else -> {}
        }
        if (active == p || !wide()) active = if (editorInCenter) Panel.EDITOR else Panel.COMMAND
        applyLayout()
    }

    private fun isShown(p: Panel): Boolean {
        if (!wide()) return active == p && !figureOpen
        return when (p) {
            Panel.FOLDER -> showFolder
            Panel.WORKSPACE -> showWorkspace
            Panel.HISTORY -> showHistory
            Panel.EDITOR -> editorInCenter
            Panel.COMMAND -> !editorInCenter
            Panel.FIGURE -> figureOpen
        }
    }

    private fun togglePanel(p: Panel) {
        if (p != Panel.COMMAND && isShown(p) && wide()) closePanel(p) else activate(p)
    }

    /** The old tab numbers: 0 Command Window, 1 Figure window, 2 Editor. */
    private fun showTab(i: Int) {
        when (i) {
            0 -> activate(Panel.COMMAND)
            1 -> activate(Panel.FIGURE)
            else -> activate(Panel.EDITOR)
        }
    }

    private fun applyLayout() {
        val fig = figureOpen
        b.desktopPane.visibility = vis(!fig)
        b.figureWindow.visibility = vis(fig)
        b.toolbarDesktopScroll.visibility = vis(!fig)
        b.toolbarFigureScroll.visibility = vis(fig && figToolbarOn)
        b.shortcutsBar.visibility = vis(!fig)
        if (menuForFigure != fig) rebuildMenuBar()
        if (!fig) {
            val w = wide()
            val a = active
            val ws = if (w) showWorkspace else a == Panel.WORKSPACE
            val hi = if (w) showHistory else a == Panel.HISTORY
            b.dockFolder.visibility = vis(if (w) showFolder else a == Panel.FOLDER)
            b.dockCenter.visibility = vis(w || a == Panel.COMMAND || a == Panel.EDITOR)
            b.dockCommand.visibility = vis(!editorInCenter)
            b.dockEditor.visibility = vis(editorInCenter)
            b.dockWorkspace.visibility = vis(ws)
            b.dockHistory.visibility = vis(hi)
            b.dockRight.visibility = vis(ws || hi)
        }
        updateHeaders()
        updateTabs()
    }

    // ---- menu bar
    private fun rebuildMenuBar() {
        menuForFigure = figureOpen
        b.menuBar.removeAllViews()
        val menus: List<Pair<String, (Menu) -> Unit>> = if (figureOpen) {
            listOf(
                getString(R.string.menu_file) to { m: Menu -> figFileMenu(m) },
                getString(R.string.menu_edit) to { m: Menu -> figEditMenu(m) },
                getString(R.string.menu_view) to { m: Menu -> figViewMenu(m) },
                getString(R.string.menu_insert) to { m: Menu -> figInsertMenu(m) },
                getString(R.string.menu_tools) to { m: Menu -> figToolsMenu(m) },
                getString(R.string.menu_desktop) to { m: Menu -> figDesktopMenu(m) },
                getString(R.string.menu_window) to { m: Menu -> windowMenu(m, false) },
                getString(R.string.menu_help) to { m: Menu -> helpMenu(m) }
            )
        } else {
            listOf(
                getString(R.string.menu_file) to { m: Menu -> fileMenu(m) },
                getString(R.string.menu_edit) to { m: Menu -> editMenu(m) },
                getString(R.string.menu_desktop) to { m: Menu -> desktopMenu(m) },
                getString(R.string.menu_window) to { m: Menu -> windowMenu(m, true) },
                getString(R.string.menu_help) to { m: Menu -> helpMenu(m) }
            )
        }
        for ((title, build) in menus) {
            val t = TextView(this)
            t.text = title
            t.textSize = 14f
            t.gravity = Gravity.CENTER
            t.setTextColor(color(R.color.text_main))
            t.setPadding(dp(12), 0, dp(12), 0)
            t.setBackgroundResource(selectableRes)
            t.setOnClickListener { popup(t, build) }
            b.menuBar.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
    }

    private fun popup(anchor: View, build: (Menu) -> Unit) {
        val pm = PopupMenu(this, anchor)
        build(pm.menu)
        pm.setOnMenuItemClickListener { item ->
            onMenu(item.itemId)
            true
        }
        pm.show()
    }

    private fun Menu.item(id: Int, title: String, checked: Boolean? = null) {
        val mi = add(0, id, 0, title)
        if (checked != null) {
            mi.isCheckable = true
            mi.isChecked = checked
        }
    }

    private fun fileMenu(m: Menu) {
        m.item(F_NEW, "New Script")
        m.item(F_OPEN, "Open\u2026")
        m.item(F_RECENT, "Open Recent\u2026")
        m.item(F_IMPORT, "Import File\u2026")
        m.item(F_SAVE, "Save")
        m.item(F_PREFS, "Preferences\u2026")
        m.item(F_EXIT, "Exit")
    }

    private fun editMenu(m: Menu) {
        m.item(E_UNDO, "Undo")
        m.item(E_REDO, "Redo")
        m.item(E_CUT, "Cut")
        m.item(E_COPY, "Copy")
        m.item(E_PASTE, "Paste")
        m.item(E_SELALL, "Select All")
        m.item(E_CLRCMD, "Clear Command Window")
        m.item(E_CLRHIST, "Clear Command History")
        m.item(E_CLRWS, "Clear Workspace")
    }

    private fun desktopMenu(m: Menu) {
        m.item(D_DEFAULT, "Desktop Layout: Default")
        m.item(D_CMD, getString(R.string.title_command), !editorInCenter)
        m.item(D_HIST, getString(R.string.title_history), isShown(Panel.HISTORY))
        m.item(D_FOLDER, getString(R.string.title_folder), isShown(Panel.FOLDER))
        m.item(D_WS, getString(R.string.title_workspace), isShown(Panel.WORKSPACE))
        m.item(D_EDITOR, getString(R.string.title_editor), isShown(Panel.EDITOR))
    }

    private fun windowMenu(m: Menu, panels: Boolean) {
        m.item(W_CMD, "0 " + getString(R.string.title_command))
        if (panels) {
            m.item(W_HIST, "1 " + getString(R.string.title_history))
            m.item(W_FOLDER, "2 " + getString(R.string.title_folder))
            m.item(W_WS, "3 " + getString(R.string.title_workspace))
            m.item(W_EDITOR, "4 " + getString(R.string.title_editor))
        }
        val ids = vm.figureIds()
        for (i in ids.indices) m.item(W_FIG + i, ('A' + (i % 26)).toString() + " Figure " + ids[i], ids[i] == shownFigure && figureOpen)
    }

    private fun helpMenu(m: Menu) {
        m.item(H_ABOUT, getString(R.string.about_title))
    }

    private fun figFileMenu(m: Menu) {
        m.item(FF_SAVE, "Save As\u2026")
        m.item(FF_PRINT, "Print\u2026")
        m.item(FF_CLOSE, "Close")
    }

    private fun figEditMenu(m: Menu) {
        m.item(FE_CLF, "Clear Figure")
        m.item(FT_RESET, "Reset View")
    }

    private fun figViewMenu(m: Menu) {
        m.item(FV_TOOLBAR, "Figure Toolbar", figToolbarOn)
    }

    private fun figInsertMenu(m: Menu) {
        m.item(FI_XLABEL, getString(R.string.label_xlabel))
        m.item(FI_YLABEL, getString(R.string.label_ylabel))
        m.item(FI_TITLE, getString(R.string.label_title))
    }

    private fun figToolsMenu(m: Menu) {
        m.item(FT_SELECT, "Edit Plot", figMode == FigureView.BROWSE)
        m.item(FT_ZIN, "Zoom In", figMode == FigureView.ZOOM_IN)
        m.item(FT_ZOUT, "Zoom Out", figMode == FigureView.ZOOM_OUT)
        m.item(FT_PAN, "Pan", figMode == FigureView.PAN)
        m.item(FT_CURSOR, "Data Cursor", figMode == FigureView.CURSOR)
        m.item(FT_RESET, "Reset View")
    }

    private fun figDesktopMenu(m: Menu) {
        m.item(FD_DOCK, "Dock Figure " + (if (shownFigure >= 0) shownFigure.toString() else ""))
    }

    private fun onMenu(id: Int) {
        if (id >= W_FIG) {
            val ids = vm.figureIds()
            val i = id - W_FIG
            if (i in ids.indices) {
                shownFigure = ids[i]
                refreshFigure()
                activate(Panel.FIGURE)
            }
            return
        }
        when (id) {
            F_NEW -> newScript()
            F_OPEN -> chooseFile()
            F_RECENT -> chooseRecent()
            F_IMPORT -> importLauncher.launch(arrayOf("*/*"))
            F_SAVE -> saveFile()
            F_PREFS -> showSettings()
            F_EXIT -> finish()
            E_UNDO -> editAction(android.R.id.undo)
            E_REDO -> editAction(android.R.id.redo)
            E_CUT -> editAction(android.R.id.cut)
            E_COPY -> editAction(android.R.id.copy)
            E_PASTE -> editAction(android.R.id.paste)
            E_SELALL -> editAction(android.R.id.selectAll)
            E_CLRCMD -> vm.clearConsole()
            E_CLRHIST -> {
                vm.clearHistory()
                histPos = 0
                refreshHistory()
            }
            E_CLRWS -> if (!vm.busy) vm.run("clear")
            D_DEFAULT -> {
                showFolder = true
                showWorkspace = true
                showHistory = true
                activate(Panel.COMMAND)
            }
            D_CMD, W_CMD, FD_DOCK -> activate(if (id == FD_DOCK && editorInCenter) Panel.EDITOR else Panel.COMMAND)
            D_HIST -> togglePanel(Panel.HISTORY)
            D_FOLDER -> togglePanel(Panel.FOLDER)
            D_WS -> togglePanel(Panel.WORKSPACE)
            D_EDITOR -> togglePanel(Panel.EDITOR)
            W_HIST -> activate(Panel.HISTORY)
            W_FOLDER -> activate(Panel.FOLDER)
            W_WS -> activate(Panel.WORKSPACE)
            W_EDITOR -> activate(Panel.EDITOR)
            H_ABOUT -> showAbout()
            FF_SAVE, FF_PRINT -> exportFigure()
            FF_CLOSE -> if (shownFigure >= 0 && !vm.busy) vm.run("close(" + shownFigure + ")", false)
            FE_CLF -> if (shownFigure >= 0 && !vm.busy) vm.run("figure(" + shownFigure + "); clf", false)
            FV_TOOLBAR -> {
                figToolbarOn = !figToolbarOn
                applyLayout()
            }
            FI_XLABEL -> insertText("xlabel", getString(R.string.label_xlabel))
            FI_YLABEL -> insertText("ylabel", getString(R.string.label_ylabel))
            FI_TITLE -> insertText("title", getString(R.string.label_title))
            FT_SELECT -> setFigMode(FigureView.BROWSE)
            FT_ZIN -> setFigMode(FigureView.ZOOM_IN)
            FT_ZOUT -> setFigMode(FigureView.ZOOM_OUT)
            FT_PAN -> setFigMode(FigureView.PAN)
            FT_CURSOR -> setFigMode(FigureView.CURSOR)
            FT_RESET -> b.figureView.resetView()
            S_EXAMPLES -> chooseFile()
            S_RESTORE -> {
                vm.installExamples(true)
                refreshFolder()
                Toast.makeText(this, R.string.examples_restored, Toast.LENGTH_SHORT).show()
            }
            S_SETTINGS -> showSettings()
            S_CLEAR -> vm.clearConsole()
        }
    }

    private fun startMenu(anchor: View) {
        popup(anchor) { m ->
            m.item(S_EXAMPLES, getString(R.string.sc_examples))
            m.item(S_RESTORE, getString(R.string.setting_examples))
            m.item(S_SETTINGS, getString(R.string.sc_settings))
            m.item(S_CLEAR, getString(R.string.sc_clear))
            m.item(H_ABOUT, getString(R.string.about_title))
        }
    }

    private fun showAbout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.about_title)
            .setMessage(R.string.about_text)
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    /** Edit menu and toolbar: acts on the text box that has the focus (the command line when none has). */
    private fun editAction(id: Int) {
        val f = currentFocus
        if (id == android.R.id.copy && f is TextView && f !is EditText && f.hasSelection()) {
            f.onTextContextMenuItem(id) // text selected in the Command Window output
            return
        }
        val target: EditText = if (f is EditText) f else if (editorInCenter && !figureOpen) b.editor else b.cmd
        target.onTextContextMenuItem(id)
    }

    // ---- Command Window
    private fun runCommand() {
        val code = b.cmd.text.toString()
        if (code.isBlank()) return
        b.cmd.setText("")
        execute(code)
    }

    /** Puts a command in the Command History and runs it. */
    private fun execute(code: String) {
        vm.history.add(code)
        histPos = vm.history.size
        refreshHistory()
        vm.run(code)
    }

    private fun history(step: Int) {
        if (vm.history.isEmpty()) return
        histPos = (histPos + step).coerceIn(0, vm.history.size)
        val text = if (histPos < vm.history.size) vm.history[histPos] else ""
        b.cmd.setText(text)
        b.cmd.setSelection(text.length)
    }

    override fun onConsole() {
        b.console.text = styleConsole(vm.consoleText())
        b.scroll.post { b.scroll.fullScroll(View.FOCUS_DOWN) }
    }

    /** Errors red (from "??? ", "Error: " or "Error in ==>" to the next prompt line), warnings orange, as in MATLAB. */
    private fun styleConsole(text: String): CharSequence {
        if (!text.contains("???") && !text.contains("Error") && !text.contains("Warning:")) return text
        val sb = SpannableStringBuilder(text)
        val red = color(R.color.error_red)
        val orange = color(R.color.warning_orange)
        var errStart = -1
        var i = 0
        val n = text.length
        while (i < n) {
            var e = text.indexOf('\n', i)
            if (e < 0) e = n
            if (text.startsWith(">>", i)) {
                if (errStart >= 0) {
                    sb.setSpan(ForegroundColorSpan(red), errStart, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    errStart = -1
                }
            } else if (errStart < 0) {
                if (text.startsWith("??? ", i) || text.startsWith("Error: ", i) ||
                    text.startsWith("Error in ==>", i) || text.startsWith("Error using ==>", i)
                ) {
                    errStart = i
                } else if (text.startsWith("Warning:", i)) {
                    sb.setSpan(ForegroundColorSpan(orange), i, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            i = e + 1
        }
        if (errStart >= 0) sb.setSpan(ForegroundColorSpan(red), errStart, n, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }

    /** While a command runs, both Run buttons turn into Stop and the status bar says Busy. */
    override fun onBusy(busy: Boolean) {
        val label = getString(if (busy) R.string.stop else R.string.run)
        b.btnRun.text = label
        b.btnEditorRun.text = label
        b.statusText.text = if (busy) getString(R.string.status_busy) else ""
        if (!busy) {
            refreshWorkspace()
            refreshFolder()
            if (pointMode) endPointMode() // the run was stopped while waiting for a ginput click
        }
    }

    // ---- Workspace, Command History, Current Folder
    private fun refreshWorkspace() {
        b.wsList.removeAllViews()
        val rows = vm.workspaceRows()
        if (rows.isEmpty()) {
            val t = TextView(this)
            t.setText(R.string.empty_workspace)
            t.textSize = 12f
            t.setTextColor(color(R.color.text_dim))
            t.setPadding(dp(8), dp(8), dp(8), dp(8))
            b.wsList.addView(t)
            return
        }
        for (r in rows) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(3), 0, dp(3))
            row.setBackgroundResource(selectableRes)
            row.setOnClickListener { setActive(Panel.WORKSPACE) }

            val first = LinearLayout(this)
            first.orientation = LinearLayout.HORIZONTAL
            first.gravity = Gravity.CENTER_VERTICAL
            first.setPadding(dp(4), 0, 0, 0)
            val icon = ImageView(this)
            icon.setImageResource(R.drawable.ic_var)
            first.addView(icon, LinearLayout.LayoutParams(dp(18), dp(18)))
            first.addView(cell(r[0], 1f))
            row.addView(first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2.2f))
            row.addView(cell(r[1], 3f))
            row.addView(cell(r[2], 1.2f))
            row.addView(cell(r[3], 1.2f))
            b.wsList.addView(row)
        }
    }

    /** One Workspace cell: a column of the row with the given layout weight (the columns match the header). */
    private fun cell(text: String, weight: Float): TextView {
        val t = TextView(this, null, 0, R.style.WsCell)
        t.text = text
        t.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        return t
    }

    private fun refreshHistory() {
        b.histList.removeAllViews()
        if (vm.history.isEmpty()) {
            val t = TextView(this)
            t.setText(R.string.empty_history)
            t.textSize = 12f
            t.setTextColor(color(R.color.text_dim))
            t.setPadding(dp(8), dp(8), dp(8), dp(8))
            b.histList.addView(t)
            return
        }
        for (code in vm.history) {
            val t = TextView(this)
            t.text = code
            t.textSize = 12f
            t.typeface = Typeface.MONOSPACE
            t.setTextColor(color(R.color.text_main))
            t.setPadding(dp(8), dp(5), dp(8), dp(5))
            t.setBackgroundResource(selectableRes)
            t.setOnClickListener {
                setActive(Panel.HISTORY)
                b.cmd.setText(code)
                b.cmd.setSelection(code.length)
                if (!wide()) activate(Panel.COMMAND)
            }
            t.setOnLongClickListener {
                if (!vm.busy) {
                    execute(code)
                    if (!wide()) activate(Panel.COMMAND)
                }
                true
            }
            b.histList.addView(t)
        }
        b.histScroll.post { b.histScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun refreshFolder() {
        b.folderPath.text = vm.scriptsDir.absolutePath
        b.folderList.removeAllViews()
        for (name in vm.allFiles()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(6), dp(6), dp(6), dp(6))
            row.setBackgroundResource(selectableRes)
            val icon = ImageView(this)
            icon.setImageResource(if (name.endsWith(".mdl")) R.drawable.ic_file_mdl else R.drawable.ic_file_m)
            row.addView(icon, LinearLayout.LayoutParams(dp(18), dp(18)))
            val t = TextView(this)
            t.text = name
            t.textSize = 13f
            t.setTextColor(color(R.color.text_main))
            t.setPadding(dp(6), 0, 0, 0)
            row.addView(t)
            row.setOnClickListener {
                setActive(Panel.FOLDER)
                if (name.endsWith(".mdl")) {
                    val model = name.substring(0, name.length - 4)
                    Toast.makeText(this, getString(R.string.mdl_hint, name, model), Toast.LENGTH_LONG).show()
                } else {
                    openInEditor(name)
                }
            }
            row.setOnLongClickListener {
                if (name.endsWith(".m") && !vm.busy) {
                    execute(name.substring(0, name.length - 2))
                    if (!wide()) activate(Panel.COMMAND)
                    true
                } else {
                    false
                }
            }
            b.folderList.addView(row)
        }
    }

    // ---- input() requests from the engine
    override fun onInputRequest(prompt: String) {
        askInput(prompt)
    }

    private fun askInput(prompt: String) {
        val et = EditText(this)
        et.setSingleLine(true)
        AlertDialog.Builder(this)
            .setTitle(if (prompt.isBlank()) "input" else prompt)
            .setView(et)
            .setCancelable(false)
            .setPositiveButton(R.string.ok) { _, _ -> vm.submitInput(et.text.toString()) }
            .setNegativeButton(R.string.cancel) { _, _ -> vm.submitInput(null) }
            .show()
    }

    // ---- figures
    override fun onFigures(ids: IntArray) {
        if (ids.isNotEmpty()) {
            shownFigure = ids[ids.size - 1]
            showTab(1)
        }
        refreshFigure()
        refreshWorkspace()
    }

    private fun refreshFigure() {
        val ids = vm.figureIds()
        if (ids.isEmpty()) {
            b.figLabel.setText(R.string.no_figure)
            b.figureView.clear()
            if (figureOpen) figureOpen = false // the last figure was closed: back to the desktop
            applyLayout()
            return
        }
        if (!ids.contains(shownFigure)) shownFigure = ids[ids.size - 1]
        b.figLabel.text = "Figure " + shownFigure + "  (" + (ids.indexOf(shownFigure) + 1) + "/" + ids.size + ")"
        val json = vm.scene(shownFigure)
        if (json != null) b.figureView.setScene(shownFigure, json)
        applyLayout()
    }

    private fun stepFigure(d: Int) {
        val ids = vm.figureIds()
        if (ids.isEmpty()) return
        val i = (ids.indexOf(shownFigure) + d).coerceIn(0, ids.size - 1)
        shownFigure = ids[i]
        refreshFigure()
    }

    /** Figure toolbar: what one finger does on the plot. */
    private fun setFigMode(mode: Int) {
        figMode = mode
        b.figureView.mode = mode
        b.tbfSelect.isActivated = mode == FigureView.BROWSE
        b.tbfZoomIn.isActivated = mode == FigureView.ZOOM_IN
        b.tbfZoomOut.isActivated = mode == FigureView.ZOOM_OUT
        b.tbfPan.isActivated = mode == FigureView.PAN
        b.tbfCursor.isActivated = mode == FigureView.CURSOR
        if (!pointMode) b.figureHint.setText(modeHint())
    }

    private fun modeHint(): Int = when (figMode) {
        FigureView.ZOOM_IN -> R.string.mode_hint_zoom_in
        FigureView.ZOOM_OUT -> R.string.mode_hint_zoom_out
        FigureView.PAN -> R.string.mode_hint_pan
        FigureView.CURSOR -> R.string.mode_hint_cursor
        else -> R.string.figure_hint
    }

    override fun onPointRequest(fig: Int) {
        pointMode = true
        shownFigure = fig
        showTab(1)
        refreshFigure()
        b.figureView.pointMode = true
        b.figureHint.setText(R.string.point_hint)
        b.btnFigCancel.visibility = View.VISIBLE
    }

    private fun endPointMode() {
        pointMode = false
        b.figureView.pointMode = false
        b.figureHint.setText(modeHint())
        b.btnFigCancel.visibility = View.GONE
        showTab(0)
    }

    override fun onPoint(x: Double, y: Double) {
        if (!pointMode) return
        vm.submitPoint(x, y)
        endPointMode()
    }

    override fun onTip(axis: Int, line: Int, x: Double, y: Double) {
        val fig = shownFigure
        vm.tip(fig, axis, line, x, y) { json -> showResult(axis, json) }
    }

    override fun onLongPress(axis: Int, line: Int, x: Double, y: Double) {
        val kind = b.figureView.axisKind(axis)
        if (kind != "step" && kind != "impulse" && kind != "lsim") return
        val names = arrayOf(getString(R.string.char_peak), getString(R.string.char_steady), getString(R.string.char_settling), getString(R.string.char_rise))
        val keys = arrayOf("peak", "steady", "settling", "rise")
        AlertDialog.Builder(this)
            .setItems(names) { _, which ->
                vm.characteristics(shownFigure, axis, line, keys[which]) { json -> showResult(axis, json) }
            }
            .show()
    }

    /** Shows a tip or characteristics result ({x, y, lines}) on the figure. */
    private fun showResult(axis: Int, json: String) {
        try {
            @Suppress("UNCHECKED_CAST")
            val m = JsonParse.parse(json) as Map<String, Any?>
            val x = m["x"] as? Double ?: return
            val y = m["y"] as? Double ?: return
            val lines = (m["lines"] as? List<*>)?.map { it.toString() } ?: return
            b.figureView.showTip(axis, x, y, lines)
        } catch (e: Exception) {
            // "{}" or malformed text: nothing to show
        }
    }

    /** Insert > X Label, Y Label, Title: asks for the text and runs the matching command on the figure on screen. */
    private fun insertText(command: String, title: String) {
        if (shownFigure < 0 || vm.busy) return
        val et = EditText(this)
        et.setSingleLine(true)
        val fig = shownFigure
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(R.string.label_prompt)
            .setView(et)
            .setPositiveButton(R.string.ok) { _, _ ->
                val text = et.text.toString().replace('\n', ' ').replace("'", "''")
                if (text.isNotEmpty()) vm.run("figure($fig); $command('$text')", false)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Saves the figure on screen as a PNG (light colours, 1600 px wide) and opens the share sheet. */
    private fun exportFigure() {
        if (vm.figureIds().isEmpty()) {
            Toast.makeText(this, R.string.export_none, Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val file = File(File(cacheDir, "exports"), "figure" + shownFigure + ".png")
            if (!b.figureView.exportPng(file)) {
                Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            val send = Intent(Intent.ACTION_SEND)
            send.type = "image/png"
            send.putExtra(Intent.EXTRA_STREAM, uri)
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(send, getString(R.string.export_title)))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // ---- editor
    private fun newScript() {
        b.fileName.setText("")
        b.editor.setText("")
        activate(Panel.EDITOR)
    }

    private fun openInEditor(name: String) {
        b.fileName.setText(name)
        b.editor.setText(vm.readFile(name))
        vm.addRecent(name)
        activate(Panel.EDITOR)
    }

    private fun chooseFile() {
        val files = vm.files()
        val items = ArrayList<String>()
        items.add(getString(R.string.new_file))
        items.addAll(files)
        AlertDialog.Builder(this)
            .setTitle(R.string.open_file)
            .setItems(items.toTypedArray()) { _, which ->
                if (which == 0) newScript() else openInEditor(files[which - 1])
            }
            .show()
    }

    private fun chooseRecent() {
        val recent = vm.recentFiles()
        if (recent.isEmpty()) {
            Toast.makeText(this, R.string.no_recent, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.open_file)
            .setItems(recent.toTypedArray()) { _, which -> openInEditor(recent[which]) }
            .show()
    }

    private fun importFrom(uri: Uri) {
        var shown: String? = null
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) shown = c.getString(0)
        }
        val name = shown
        if (name == null || !Regex("[A-Za-z][A-Za-z0-9_]*\\.(m|mdl)").matches(name)) {
            Toast.makeText(this, R.string.import_bad, Toast.LENGTH_LONG).show()
            return
        }
        val text = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) {
            null
        }
        if (text == null) {
            Toast.makeText(this, R.string.import_failed, Toast.LENGTH_LONG).show()
            return
        }
        vm.saveFile(name, text)
        refreshFolder()
        if (name.endsWith(".mdl")) {
            val model = name.substring(0, name.length - 4)
            Toast.makeText(this, getString(R.string.imported_mdl, name, model), Toast.LENGTH_LONG).show()
        } else {
            b.fileName.setText(name)
            b.editor.setText(text)
            vm.addRecent(name)
            Toast.makeText(this, getString(R.string.imported_m, name), Toast.LENGTH_SHORT).show()
        }
    }

    private fun currentName(): String? {
        var n = b.fileName.text.toString().trim()
        if (n.isEmpty()) return null
        if (!n.endsWith(".m")) n += ".m"
        if (n.contains('/') || n.contains('\\') || n.length < 3) return null
        return n
    }

    private fun saveFile(): String? {
        val name = currentName()
        if (name == null) {
            Toast.makeText(this, R.string.need_name, Toast.LENGTH_SHORT).show()
            return null
        }
        vm.saveFile(name, b.editor.text.toString())
        vm.addRecent(name)
        b.fileName.setText(name)
        refreshFolder()
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        return name
    }

    private fun runEditor() {
        val name = saveFile() ?: return
        activate(Panel.COMMAND)
        execute(name.substring(0, name.length - 2))
    }

    // ---- settings
    private fun showSettings() {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 24, 48, 8)
        val strict = CheckBox(this)
        strict.setText(R.string.setting_strict)
        strict.isChecked = vm.strict
        val fmtLong = CheckBox(this)
        fmtLong.setText(R.string.setting_long)
        val dark = CheckBox(this)
        dark.setText(R.string.setting_dark)
        dark.isChecked = vm.darkFigure
        val examples = Button(this)
        examples.setText(R.string.setting_examples)
        val clear = Button(this)
        clear.setText(R.string.setting_clear)
        box.addView(strict)
        box.addView(fmtLong)
        box.addView(dark)
        box.addView(examples)
        box.addView(clear)
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.settings_title)
            .setView(box)
            .setPositiveButton(R.string.close) { _, _ ->
                if (dark.isChecked != vm.darkFigure) {
                    vm.darkFigure = dark.isChecked
                    b.figureView.dark = dark.isChecked
                }
                if (strict.isChecked != vm.strict) vm.strict = strict.isChecked
                if (fmtLong.isChecked) vm.run("format long", false)
            }
            .create()
        examples.setOnClickListener {
            vm.installExamples(true)
            refreshFolder()
            Toast.makeText(this, R.string.examples_restored, Toast.LENGTH_SHORT).show()
        }
        clear.setOnClickListener {
            vm.clearConsole()
            dialog.dismiss()
        }
        dialog.show()
    }

    companion object {
        // menu item ids
        private const val F_NEW = 1
        private const val F_OPEN = 2
        private const val F_RECENT = 3
        private const val F_IMPORT = 4
        private const val F_SAVE = 5
        private const val F_PREFS = 6
        private const val F_EXIT = 7
        private const val E_UNDO = 10
        private const val E_REDO = 11
        private const val E_CUT = 12
        private const val E_COPY = 13
        private const val E_PASTE = 14
        private const val E_SELALL = 15
        private const val E_CLRCMD = 16
        private const val E_CLRHIST = 17
        private const val E_CLRWS = 18
        private const val D_DEFAULT = 20
        private const val D_CMD = 21
        private const val D_HIST = 22
        private const val D_FOLDER = 23
        private const val D_WS = 24
        private const val D_EDITOR = 25
        private const val W_CMD = 30
        private const val W_HIST = 31
        private const val W_FOLDER = 32
        private const val W_WS = 33
        private const val W_EDITOR = 34
        private const val H_ABOUT = 40
        private const val FF_SAVE = 50
        private const val FF_PRINT = 51
        private const val FF_CLOSE = 52
        private const val FE_CLF = 55
        private const val FV_TOOLBAR = 60
        private const val FI_XLABEL = 65
        private const val FI_YLABEL = 66
        private const val FI_TITLE = 67
        private const val FT_SELECT = 70
        private const val FT_ZIN = 71
        private const val FT_ZOUT = 72
        private const val FT_PAN = 73
        private const val FT_CURSOR = 74
        private const val FT_RESET = 75
        private const val FD_DOCK = 80
        private const val S_EXAMPLES = 90
        private const val S_RESTORE = 91
        private const val S_SETTINGS = 92
        private const val S_CLEAR = 93
        /** Window menu: one item per figure, W_FIG + its position in the list. Keep this the largest id. */
        private const val W_FIG = 1000
    }
}
