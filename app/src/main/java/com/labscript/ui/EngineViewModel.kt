package com.labscript.ui

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import com.labscript.engine.Session
import com.labscript.engine.render.FigureRenderer
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue

/**
 * Owns the engine. Every Session call runs on one dedicated thread (a Session is thread-confined), so runs never overlap.
 * Results reach the UI through [Listener] on the main thread. Survives rotation.
 */
class EngineViewModel(app: Application) : AndroidViewModel(app) {

    interface Listener {
        fun onConsole()
        fun onFigures(ids: IntArray)
        fun onBusy(busy: Boolean)
        fun onInputRequest(prompt: String)
        fun onPointRequest(fig: Int)
    }

    private class Reply<T>(val value: T?)

    @Volatile
    var listener: Listener? = null

    val scriptsDir: File = File(app.filesDir, "scripts").also { it.mkdirs() }
    val history = ArrayList<String>()

    @Volatile
    var pendingPrompt: String? = null
    @Volatile
    var pendingPointFigure: Int = -1

    private val prefs = app.getSharedPreferences("settings", 0)
    private val main = Handler(Looper.getMainLooper())
    @Volatile
    private var engineThread: Thread? = null
    private val engine = Executors.newSingleThreadExecutor { r ->
        Thread(null, r, "engine", 16L * 1024 * 1024).also { engineThread = it }
    }

    /** True from the moment a run is queued until it has finished. */
    @Volatile
    var busy: Boolean = false
        private set

    /** True while the engine thread sleeps inside pause(); only then is it safe to interrupt it. */
    @Volatile
    private var inPause = false
    private val lock = Any()
    private val console = StringBuilder()
    private val scenes = HashMap<Int, String>()
    private var workspace: List<Array<String>> = emptyList()
    private val inputReplies = LinkedBlockingQueue<Reply<String>>()
    private val pointReplies = LinkedBlockingQueue<Reply<DoubleArray>>()

    private val host = object : Session.Host {
        override fun input(prompt: String): String? {
            inputReplies.clear()
            pendingPrompt = prompt
            main.post { listener?.onInputRequest(prompt) }
            val r = inputReplies.take()
            pendingPrompt = null
            return r.value
        }

        override fun ginput(fig: Int, n: Int): Array<DoubleArray>? {
            refreshScenes(intArrayOf(fig))
            pointReplies.clear()
            pendingPointFigure = fig
            main.post { listener?.onFigures(intArrayOf(fig)); listener?.onPointRequest(fig) }
            val r = pointReplies.take()
            pendingPointFigure = -1
            val v = r.value ?: return null
            return arrayOf(v)
        }

        override fun pause(seconds: Double) {
            inPause = true
            try {
                Thread.sleep((seconds * 1000.0).toLong().coerceIn(0L, 600000L))
            } catch (e: InterruptedException) {
                // cancelled: the engine stops at the next statement
            } finally {
                inPause = false
            }
        }
    }

    private var session: Session = makeSession()

    init {
        // the lab examples are copied once, so they show up under Files; the user's own edits are never overwritten
        if (prefs.getInt("examples_v", 0) < EXAMPLES_VERSION) {
            installExamples(false)
            prefs.edit().putInt("examples_v", EXAMPLES_VERSION).apply()
        }
        FigureRenderer.measurer = FigureRenderer.Measurer { text, size -> OpPainter.measure(text, size) }
    }

    /** Dark figure window (black axes become light on a dark background). Default follows the system night mode. */
    var darkFigure: Boolean
        get() = prefs.getBoolean(
            "dark_figure",
            (getApplication<Application>().resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        )
        set(value) { prefs.edit().putBoolean("dark_figure", value).apply() }

    /**
     * Copies the bundled examples (assets/examples, .m and .mdl) into the scripts folder.
     * With [overwrite] false an existing file is left alone; with true every example is restored to its original text.
     */
    fun installExamples(overwrite: Boolean) {
        val am = getApplication<Application>().assets
        val copied = ArrayList<String>()
        fun walk(dir: String) {
            for (n in am.list(dir) ?: emptyArray()) {
                val path = "$dir/$n"
                if (n.endsWith(".m") || n.endsWith(".mdl")) {
                    val target = File(scriptsDir, n)
                    if (overwrite || !target.exists()) {
                        am.open(path).use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                        copied.add(n)
                    }
                } else if (!n.contains('.')) {
                    walk(path)
                }
            }
        }
        try {
            walk("examples")
        } catch (e: Exception) {
            // no assets: nothing to install
        }
        if (overwrite && copied.isNotEmpty()) {
            engine.execute { for (n in copied) session.setFile(n, File(scriptsDir, n).readText()) }
        }
    }

    /** Stops the running command: it ends at the next statement or solver step with "Operation terminated by user". */
    fun cancelRun() {
        if (!busy) return
        Session.cancel()
        if (pendingPrompt != null) inputReplies.offer(Reply(null))
        if (pendingPointFigure >= 0) pointReplies.offer(Reply<DoubleArray>(null))
        if (inPause) engineThread?.interrupt()
    }

    var strict: Boolean
        get() = prefs.getBoolean("strict", true)
        set(value) {
            prefs.edit().putBoolean("strict", value).apply()
            engine.execute {
                session = makeSession()
                synchronized(lock) {
                    scenes.clear()
                    workspace = emptyList()
                }
                main.post { listener?.onFigures(IntArray(0)) }
            }
        }

    private fun makeSession(): Session {
        val s = Session(strict, scriptsDir)
        s.setHost(host)
        return s
    }

    // ---- console
    fun consoleText(): String = synchronized(lock) { console.toString() }

    fun clearConsole() {
        synchronized(lock) { console.setLength(0) }
        main.post { listener?.onConsole() }
    }

    private fun append(s: String) {
        synchronized(lock) {
            console.append(s)
            if (console.length > 200000) console.delete(0, console.length - 150000)
        }
    }

    // ---- workspace and command history
    /** Rows {name, value, min, max, class} of the base workspace as it was after the last run, sorted by name. */
    fun workspaceRows(): List<Array<String>> = synchronized(lock) { workspace }

    fun clearHistory() {
        history.clear()
    }

    // ---- figures
    fun figureIds(): List<Int> = synchronized(lock) { scenes.keys.sorted() }

    fun scene(id: Int): String? = synchronized(lock) { scenes[id] }

    /** Re-reads the scenes of the given figures and of all known ones (engine thread only). */
    private fun refreshScenes(changed: IntArray) {
        val ids = HashSet<Int>()
        synchronized(lock) { ids.addAll(scenes.keys) }
        for (c in changed) ids.add(c)
        for (id in ids) {
            val j = try { session.scene(id) } catch (t: Throwable) { "{}" }
            synchronized(lock) {
                if (j == "{}") scenes.remove(id) else scenes[id] = j
            }
        }
    }

    // ---- running code
    fun run(code: String, echo: Boolean = true) {
        if (echo) {
            append(">> " + code + "\n")
            main.post { listener?.onConsole() }
        }
        busy = true
        main.post { listener?.onBusy(true) }
        engine.execute {
            Thread.interrupted() // a late cancel must not cut the next pause short
            var out: String
            var figs = IntArray(0)
            try {
                val r = session.run(code)
                out = r.out
                figs = r.figs
            } catch (t: Throwable) {
                out = "??? Internal error: " + t + "\n"
            }
            val cut = out.lastIndexOf('\u000c')
            if (cut >= 0) {
                synchronized(lock) { console.setLength(0) }
                out = out.substring(cut + 1)
            }
            append(out)
            refreshScenes(figs)
            val rows = try { session.workspace().toList() } catch (t: Throwable) { emptyList() }
            synchronized(lock) { workspace = rows }
            busy = false
            main.post {
                listener?.onConsole()
                listener?.onFigures(figs)
                listener?.onBusy(false)
            }
        }
    }

    // ---- interaction
    fun submitInput(text: String?) {
        inputReplies.put(Reply(text))
    }

    fun submitPoint(x: Double, y: Double) {
        pointReplies.put(Reply(doubleArrayOf(x, y)))
    }

    fun cancelPoint() {
        pointReplies.put(Reply<DoubleArray>(null))
    }

    fun tip(fig: Int, axis: Int, line: Int, x: Double, y: Double, cb: (String) -> Unit) {
        engine.execute {
            val j = try { session.tip(fig, axis, line, x, y) } catch (t: Throwable) { "{}" }
            main.post { cb(j) }
        }
    }

    fun characteristics(fig: Int, axis: Int, line: Int, item: String, cb: (String) -> Unit) {
        engine.execute {
            val j = try { session.characteristics(fig, axis, line, item) } catch (t: Throwable) { "{}" }
            main.post { cb(j) }
        }
    }

    // ---- files (the .m files live in scriptsDir, which is the engine's current folder)
    fun files(): List<String> =
        scriptsDir.listFiles()?.filter { it.isFile && it.name.endsWith(".m") }?.map { it.name }?.sorted() ?: emptyList()

    /** Every script and Simulink model in the folder, A to Z ignoring case: what the Current Folder panel lists. */
    fun allFiles(): List<String> =
        scriptsDir.listFiles()?.filter { it.isFile && (it.name.endsWith(".m") || it.name.endsWith(".mdl")) }
            ?.map { it.name }?.sortedBy { it.lowercase() } ?: emptyList()

    /** The files opened or saved most recently, newest first (File > Open Recent). */
    fun recentFiles(): List<String> {
        val have = files().toSet()
        return (prefs.getString("recent", "") ?: "").split('\n').filter { it.isNotEmpty() && it in have }
    }

    fun addRecent(name: String) {
        val list = ArrayList<String>()
        list.add(name)
        for (n in (prefs.getString("recent", "") ?: "").split('\n')) if (n.isNotEmpty() && n != name) list.add(n)
        prefs.edit().putString("recent", list.take(MAX_RECENT).joinToString("\n")).apply()
    }

    fun readFile(name: String): String = File(scriptsDir, name).readText()

    fun saveFile(name: String, text: String) {
        File(scriptsDir, name).writeText(text)
        engine.execute { session.setFile(name, text) }
    }

    override fun onCleared() {
        Session.cancel()
        FigureRenderer.measurer = null
        engine.shutdownNow()
        super.onCleared()
    }

    companion object {
        /** Bump when the bundled examples change, so the new ones are copied on the next start. */
        const val EXAMPLES_VERSION = 1
        const val MAX_RECENT = 8
    }
}
