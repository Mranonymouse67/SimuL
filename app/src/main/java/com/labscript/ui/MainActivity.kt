package com.labscript.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.labscript.R
import com.labscript.databinding.ActivityMainBinding
import com.labscript.engine.render.JsonParse
import java.io.File

/** Command Window, Figure window, Editor and Settings in one screen with four tabs. All engine work goes through [EngineViewModel]. */
class MainActivity : AppCompatActivity(), EngineViewModel.Listener, FigureView.Callbacks {

    private lateinit var b: ActivityMainBinding
    private val vm: EngineViewModel by viewModels()
    private var shownFigure = -1
    private var histPos = 0
    private var pointMode = false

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

        b.btnTabConsole.setOnClickListener { showTab(0) }
        b.btnTabFigure.setOnClickListener { showTab(1) }
        b.btnTabEditor.setOnClickListener { showTab(2) }
        b.btnTabSettings.setOnClickListener { showSettings() }

        b.btnRun.setOnClickListener { if (vm.busy) vm.cancelRun() else runCommand() }
        b.btnHistUp.setOnClickListener { history(-1) }
        b.btnHistDown.setOnClickListener { history(1) }

        b.figureView.callbacks = this
        b.btnFigPrev.setOnClickListener { stepFigure(-1) }
        b.btnFigNext.setOnClickListener { stepFigure(1) }
        b.btnFigReset.setOnClickListener { b.figureView.resetView() }
        b.btnFigExport.setOnClickListener { exportFigure() }
        b.btnFigCancel.setOnClickListener { vm.cancelPoint() ; endPointMode() }

        b.btnFiles.setOnClickListener { chooseFile() }
        b.btnImport.setOnClickListener { importLauncher.launch(arrayOf("*/*")) }
        b.btnSave.setOnClickListener { saveFile() }
        b.btnEditorRun.setOnClickListener { if (vm.busy) vm.cancelRun() else runEditor() }

        histPos = vm.history.size
        showTab(0)
        onConsole()
        refreshFigure()
    }

    override fun onStart() {
        super.onStart()
        vm.listener = this
        onConsole()
        onBusy(vm.busy)
        b.figureView.dark = vm.darkFigure
        refreshFigure()
        val prompt = vm.pendingPrompt
        if (prompt != null) askInput(prompt)
        if (vm.pendingPointFigure >= 0) onPointRequest(vm.pendingPointFigure)
    }

    override fun onStop() {
        vm.listener = null
        super.onStop()
    }

    // ---- tabs
    private fun showTab(i: Int) {
        b.paneConsole.visibility = if (i == 0) View.VISIBLE else View.GONE
        b.paneFigure.visibility = if (i == 1) View.VISIBLE else View.GONE
        b.paneEditor.visibility = if (i == 2) View.VISIBLE else View.GONE
        b.btnTabConsole.alpha = if (i == 0) 1f else 0.55f
        b.btnTabFigure.alpha = if (i == 1) 1f else 0.55f
        b.btnTabEditor.alpha = if (i == 2) 1f else 0.55f
    }

    // ---- console
    private fun runCommand() {
        val code = b.cmd.text.toString()
        if (code.isBlank()) return
        b.cmd.setText("")
        vm.history.add(code)
        histPos = vm.history.size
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
        b.console.text = vm.consoleText()
        b.scroll.post { b.scroll.fullScroll(View.FOCUS_DOWN) }
    }

    /** While a command runs, both Run buttons turn into Stop. */
    override fun onBusy(busy: Boolean) {
        val label = getString(if (busy) R.string.stop else R.string.run)
        b.btnRun.text = label
        b.btnEditorRun.text = label
        if (!busy && pointMode) endPointMode() // the run was stopped while waiting for a ginput click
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
    }

    private fun refreshFigure() {
        val ids = vm.figureIds()
        if (ids.isEmpty()) {
            b.figLabel.setText(R.string.no_figure)
            b.figureView.clear()
            return
        }
        if (!ids.contains(shownFigure)) shownFigure = ids[ids.size - 1]
        b.figLabel.text = "Figure " + shownFigure + "  (" + (ids.indexOf(shownFigure) + 1) + "/" + ids.size + ")"
        val json = vm.scene(shownFigure)
        if (json != null) b.figureView.setScene(shownFigure, json)
    }

    private fun stepFigure(d: Int) {
        val ids = vm.figureIds()
        if (ids.isEmpty()) return
        val i = (ids.indexOf(shownFigure) + d).coerceIn(0, ids.size - 1)
        shownFigure = ids[i]
        refreshFigure()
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
        b.figureHint.setText(R.string.figure_hint)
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
    private fun chooseFile() {
        val files = vm.files()
        val items = ArrayList<String>()
        items.add(getString(R.string.new_file))
        items.addAll(files)
        AlertDialog.Builder(this)
            .setTitle(R.string.open_file)
            .setItems(items.toTypedArray()) { _, which ->
                if (which == 0) {
                    b.fileName.setText("")
                    b.editor.setText("")
                } else {
                    val name = files[which - 1]
                    b.fileName.setText(name)
                    b.editor.setText(vm.readFile(name))
                }
            }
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
        if (name.endsWith(".mdl")) {
            val model = name.substring(0, name.length - 4)
            Toast.makeText(this, getString(R.string.imported_mdl, name, model), Toast.LENGTH_LONG).show()
        } else {
            b.fileName.setText(name)
            b.editor.setText(text)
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
        b.fileName.setText(name)
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        return name
    }

    private fun runEditor() {
        val name = saveFile() ?: return
        showTab(0)
        vm.run(name.substring(0, name.length - 2))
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
            Toast.makeText(this, R.string.examples_restored, Toast.LENGTH_SHORT).show()
        }
        clear.setOnClickListener {
            vm.clearConsole()
            dialog.dismiss()
        }
        dialog.show()
    }
}
