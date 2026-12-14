package com.amtocapcut.converter

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private var lastReport: JSONObject? = null
    private var lastTimeline: JSONObject? = null
    private var lastConversion: JSONObject? = null
    private var lastImportDirectory: File? = null
    private var savingTimeline = false
    private val pickProject = 1001
    private val saveReport = 1002
    private val saveTimeline = 1003
    private val saveConversion = 1004
    private val saveBundle = 1005

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 10, 18)
        window.navigationBarColor = android.graphics.Color.rgb(5, 10, 18)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(18))
            setBackgroundColor(android.graphics.Color.rgb(5, 10, 18))
        }
        val title = TextView(this).apply {
            text = "AM TO CAPCUT\nCONVERTER"
            textSize = 27f
            setTextColor(0xFF00C8FF.toInt())
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(title, LinearLayout.LayoutParams(-1, dp(92)))
        val subtitle = TextView(this).apply {
            text = "ALIGHT MOTION PROJECT ANALYZER"
            textSize = 11f
            letterSpacing = .18f
            gravity = Gravity.CENTER
            setTextColor(0xFF8BA9C2.toInt())
        }
        root.addView(subtitle, LinearLayout.LayoutParams(-1, dp(30)))
        val import = makeButton("IMPORT PROJECT (.ZIP / .XML)") { openProject() }
        root.addView(import, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(22) })
        status = TextView(this).apply {
            text = "Belum ada proyek yang diimpor.\nPilih ZIP berisi XML dan aset, atau file XML saja."
            textSize = 14f
            setTextColor(0xFFB9C9D8.toInt())
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFF101C2A.toInt())
        }
        root.addView(status, LinearLayout.LayoutParams(-1, dp(92)).apply { topMargin = dp(16) })
        val heading = TextView(this).apply {
            text = "HASIL ANALISIS"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF00C8FF.toInt())
            setPadding(0, dp(18), 0, dp(8))
        }
        root.addView(heading)
        details = TextView(this).apply {
            text = "Ringkasan proyek akan muncul di sini."
            textSize = 13f
            setTextColor(0xFFE0EAF3.toInt())
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFF0B1420.toInt())
        }
        val scroll = ScrollView(this)
        scroll.addView(details)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val export = makeButton("EXPORT ANALYSIS JSON") { exportReport() }
        root.addView(export, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(14) })
        val timelineExport = makeButton("EXPORT TIMELINE + KEYFRAMES JSON") { exportTimeline() }
        root.addView(timelineExport, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        val conversionExport = makeButton("EXPORT DATA KONVERSI (JSON)") { exportConversion() }
        root.addView(conversionExport, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        val bundleExport = makeButton("EXPORT PAKET KONVERSI (ZIP)") { exportBundle() }
        root.addView(bundleExport, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        val foot = TextView(this).apply {
            text = "Versi 0.7.0  •  Black / Neon Blue\nPaket analisis + timeline + aset sumber."
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(0xFF71879A.toInt())
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(foot)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTextColor(0xFF00131D.toInt())
        backgroundTintList = android.content.res.ColorStateList.valueOf(0xFF00C8FF.toInt())
        setOnClickListener { action() }
    }

    private fun openProject() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/zip", "application/x-zip-compressed", "text/xml", "application/xml", "text/plain"))
        }
        startActivityForResult(i, pickProject)
    }

    @Deprecated("Legacy activity result used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data?.data == null) return
        if (requestCode == pickProject) {
            try {
                val report = analyze(data.data!!)
                lastReport = report
                lastTimeline = report.optJSONObject("timelineExport")
                lastConversion = report.optJSONObject("conversionExport")
                status.text = "Proyek berhasil dibaca: ${report.optString("projectTitle")}"
                details.text = formatReport(report)
                Toast.makeText(this, "Analisis selesai", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                status.text = "Gagal membaca proyek. Pastikan ZIP/XML valid."
                details.text = e.message ?: "Kesalahan tidak diketahui"
            }
        } else if (requestCode == saveReport || requestCode == saveTimeline || requestCode == saveConversion || requestCode == saveBundle) {
            try {
                if (requestCode == saveBundle) {
                    contentResolver.openOutputStream(data.data!!)?.use { raw ->
                        ZipOutputStream(raw).use { zip ->
                            fun addText(name: String, value: String) {
                                zip.putNextEntry(java.util.zip.ZipEntry(name))
                                zip.write(value.toByteArray(Charsets.UTF_8)); zip.closeEntry()
                            }
                            addText("analysis.json", lastReport?.toString(2) ?: "{}")
                            addText("timeline_keyframes.json", lastTimeline?.toString(2) ?: "{}")
                            addText("conversion_draft.json", lastConversion?.toString(2) ?: "{}")
                            val dir = lastImportDirectory
                            if (dir != null && dir.exists()) dir.walkTopDown().filter { it.isFile && it.length() < 150L * 1024 * 1024 }.forEach { file ->
                                val rel = file.relativeTo(dir).invariantSeparatorsPath
                                if (!rel.startsWith("../")) {
                                    zip.putNextEntry(java.util.zip.ZipEntry("source_assets/$rel"))
                                    file.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                                }
                            }
                        }
                    }
                    Toast.makeText(this, "Paket konversi ZIP berhasil disimpan", Toast.LENGTH_LONG).show()
                } else {
                    val payload = when (requestCode) { saveTimeline -> lastTimeline; saveConversion -> lastConversion; else -> lastReport }
                    contentResolver.openOutputStream(data.data!!)?.use { it.write(payload?.toString(2)?.toByteArray() ?: byteArrayOf()) }
                    Toast.makeText(this, "JSON berhasil disimpan", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) { Toast.makeText(this, "Gagal menyimpan JSON", Toast.LENGTH_LONG).show() }
        }
    }

    private fun analyze(uri: Uri): JSONObject {
        val work = File(cacheDir, "am_import").apply { deleteRecursively(); mkdirs() }
        val name = queryName(uri).lowercase()
        var xmlFile: File? = null
        var assetCount = 0
        if (name.endsWith(".zip")) {
            contentResolver.openInputStream(uri).use { input ->
                ZipInputStream(BufferedInputStream(input!!)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val out = File(work, entry.name).canonicalFile
                        if (!out.toPath().startsWith(work.canonicalFile.toPath())) throw IllegalArgumentException("ZIP berisi path tidak valid")
                        if (entry.isDirectory) out.mkdirs() else {
                            out.parentFile?.mkdirs()
                            FileOutputStream(out).use { zip.copyTo(it) }
                            if (out.extension.equals("xml", true)) xmlFile = out
                            if (out.extension.lowercase() in listOf("png", "jpg", "jpeg", "webp", "mp4", "mp3", "wav", "m4a")) assetCount++
                        }
                        zip.closeEntry(); entry = zip.nextEntry
                    }
                }
            }
        } else {
            val out = File(work, queryName(uri).ifBlank { "project.xml" })
            contentResolver.openInputStream(uri).use { input -> FileOutputStream(out).use { input!!.copyTo(it) } }
            xmlFile = out
        }
        val xml = xmlFile ?: throw IllegalArgumentException("Tidak ditemukan file XML di dalam ZIP")
        lastImportDirectory = work
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD, "")
            setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
            isExpandEntityReferences = false
        }
        val doc = factory.newDocumentBuilder().parse(xml)
        val scene = doc.documentElement
        val shapes = scene.getElementsByTagName("shape").length
        val audios = scene.getElementsByTagName("audio").length
        val nulls = scene.getElementsByTagName("nullobj").length
        val keyframes = scene.getElementsByTagName("kf").length
        val bookmarks = scene.getElementsByTagName("bookmark").length
        val effectCounts = linkedMapOf<String, Int>()
        val effectNodes = scene.getElementsByTagName("effect")
        for (i in 0 until effectNodes.length) {
            val e = effectNodes.item(i) as? Element ?: continue
            val id = e.getAttribute("type").ifBlank { e.getAttribute("id") }.ifBlank { "unknown" }
            effectCounts[id] = (effectCounts[id] ?: 0) + 1
        }
        val refs = linkedSetOf<String>()
        val all = scene.getElementsByTagName("*")
        for (i in 0 until all.length) {
            val el = all.item(i) as? Element ?: continue
            for (j in 0 until el.attributes.length) {
                val value = el.attributes.item(j).nodeValue ?: ""
                if (value.startsWith("content://")) refs.add(value)
            }
        }
        val timeline = JSONArray()
        val layerTags = setOf("shape", "audio", "nullobj", "group")
        for (i in 0 until scene.childNodes.length) {
            val layer = scene.childNodes.item(i) as? Element ?: continue
            if (layer.tagName !in layerTags) continue
            timeline.put(extractLayer(layer))
        }
        val timelineExport = JSONObject().apply {
            put("format", "am-to-capcut-intermediate-timeline")
            put("schemaVersion", 2)
            put("sourceApp", "Alight Motion")
            put("project", JSONObject().put("title", scene.getAttribute("title"))
                .put("width", scene.getAttribute("width").toIntOrNull() ?: 0)
                .put("height", scene.getAttribute("height").toIntOrNull() ?: 0)
                .put("fps", scene.getAttribute("fps").toIntOrNull() ?: 0)
                .put("durationMs", scene.getAttribute("totalTime").toLongOrNull() ?: 0L))
            put("layers", timeline)
            put("warning", "Format perantara internal, bukan file proyek CapCut. Properti/effect yang tidak dikenali dipertahankan sebagai data mentah.")
        }
        val conversionLayers = JSONArray()
        for (i in 0 until timeline.length()) {
            val layer = timeline.optJSONObject(i) ?: continue
            conversionLayers.put(layer.optJSONObject("conversionMapping") ?: JSONObject())
        }
        val conversionExport = JSONObject().apply {
            put("format", "am-to-capcut-conversion-draft")
            put("schemaVersion", 1)
            put("target", "CapCut Android - compatibility not yet validated")
            put("project", timelineExport.optJSONObject("project") ?: JSONObject())
            put("layers", conversionLayers)
            put("limitations", JSONArray().put("Ini bukan file proyek native CapCut.")
                .put("Pemetaan transformasi bersifat heuristik dan harus diuji.")
                .put("Efek tanpa padanan terverifikasi disimpan sebagai unsupported/needs_manual_rebuild.")
                .put("Aset media perlu ditautkan ulang bila referensi lokal tidak cocok."))
        }
        val effectJson = JSONObject(); effectCounts.forEach { (k,v) -> effectJson.put(k,v) }
        return JSONObject().apply {
            put("app", "AM TO CAPCUT CONVERTER")
            put("appVersion", "0.4.0")
            put("projectTitle", scene.getAttribute("title"))
            put("width", scene.getAttribute("width").toIntOrNull() ?: 0)
            put("height", scene.getAttribute("height").toIntOrNull() ?: 0)
            put("exportWidth", scene.getAttribute("exportWidth").toIntOrNull() ?: 0)
            put("exportHeight", scene.getAttribute("exportHeight").toIntOrNull() ?: 0)
            put("fps", scene.getAttribute("fps").toIntOrNull() ?: 0)
            put("durationMs", scene.getAttribute("totalTime").toLongOrNull() ?: 0L)
            put("shapeLayers", shapes); put("audioLayers", audios); put("nullObjects", nulls)
            put("keyframes", keyframes); put("bookmarks", bookmarks)
            put("effects", effectJson); put("effectNodeCount", effectNodes.length)
            put("timelineExport", timelineExport)
            put("conversionExport", conversionExport)
            put("embeddedMediaReferences", JSONArray(refs))
            put("assetsFoundInZip", assetCount)
            put("conversionStatus", "ANALYZED_NOT_EXPORTED")
            put("notes", JSONArray().put("Laporan ini menganalisis struktur XML; belum membuat file proyek CapCut.")
                .put("Media content:// pada XML perlu dicocokkan dengan aset proyek.")
                .put("Efek dan kurva keyframe perlu dipetakan serta diuji di CapCut sebelum dinyatakan editable."))
        }
    }

    private fun extractLayer(layer: Element): JSONObject {
        val out = JSONObject()
        out.put("elementType", layer.tagName)
        out.put("attributes", attributesOf(layer))
        val keyframes = JSONArray()
        val effects = JSONArray()
        val properties = JSONArray()
        fun walk(parent: Element, path: String) {
            for (i in 0 until parent.childNodes.length) {
                val child = parent.childNodes.item(i) as? Element ?: continue
                val childPath = if (path.isEmpty()) child.tagName else "$path/${child.tagName}"
                when (child.tagName.lowercase()) {
                    "kf" -> keyframes.put(JSONObject().put("path", childPath).put("attributes", attributesOf(child)))
                    "effect" -> effects.put(JSONObject().put("path", childPath).put("attributes", attributesOf(child)))
                    else -> if (child.childNodes.length == 0) {
                        properties.put(JSONObject().put("path", childPath).put("attributes", attributesOf(child)))
                    }
                }
                walk(child, childPath)
            }
        }
        walk(layer, "")
        out.put("keyframes", keyframes)
        out.put("effects", effects)
        out.put("leafProperties", properties)
        out.put("keyframeCount", keyframes.length())
        out.put("conversionMapping", buildConversionMapping(layer, keyframes, effects))
        return out
    }

    private fun buildConversionMapping(layer: Element, keyframes: JSONArray, effects: JSONArray): JSONObject {
        val tracks = JSONArray()
        val recognized = linkedMapOf("position" to listOf("position", "translation", "translate"),
            "scale" to listOf("scale"), "rotation" to listOf("rotation", "rotate", "angle"),
            "opacity" to listOf("opacity", "alpha"))
        for (i in 0 until keyframes.length()) {
            val kf = keyframes.optJSONObject(i) ?: continue
            val path = kf.optString("path").lowercase()
            val attrs = kf.optJSONObject("attributes") ?: JSONObject()
            val property = recognized.entries.firstOrNull { (_, terms) -> terms.any { path.contains(it) || attrs.keys().asSequence().any { key -> key.lowercase().contains(it) } } }?.key
            tracks.put(JSONObject().apply {
                put("sourcePath", kf.optString("path"))
                put("candidateProperty", property ?: "unknown")
                put("status", if (property == null) "needs_manual_mapping" else "candidate_only")
                put("rawAttributes", attrs)
                put("timeMs", firstNumeric(attrs, listOf("time", "t", "frame", "timestamp")))
                put("value", firstValue(attrs, listOf("value", "v", "x", "y", "z")))
            })
        }
        val mappedEffects = JSONArray()
        for (i in 0 until effects.length()) {
            val e = effects.optJSONObject(i) ?: continue
            val attrs = e.optJSONObject("attributes") ?: JSONObject()
            val id = attrs.optString("type", attrs.optString("id", "unknown"))
            val known = when {
                id.contains("motionblur", true) -> "motion_blur"
                id.contains("transform", true) -> "transform"
                id.contains("exposure", true) -> "exposure"
                id.contains("glow", true) -> "glow"
                else -> null
            }
            mappedEffects.put(JSONObject().put("sourceEffect", id)
                .put("candidateTargetEffect", known ?: JSONObject.NULL)
                .put("status", if (known == null) "unsupported_needs_manual_rebuild" else "candidate_unverified")
                .put("rawAttributes", attrs))
        }
        return JSONObject().apply {
            put("sourceElementType", layer.tagName)
            put("sourceAttributes", attributesOf(layer))
            put("tracks", tracks)
            put("effects", mappedEffects)
            put("assetReferences", collectContentUris(layer))
        }
    }

    private fun firstNumeric(obj: JSONObject, keys: List<String>): Double? {
        for (key in keys) { val v = obj.optString(key, "").toDoubleOrNull(); if (v != null) return v }
        return null
    }

    private fun firstValue(obj: JSONObject, keys: List<String>): Any {
        for (key in keys) if (obj.has(key)) return obj.opt(key)
        return JSONObject.NULL
    }

    private fun collectContentUris(element: Element): JSONArray {
        val refs = JSONArray(); val nodes = element.getElementsByTagName("*")
        for (i in 0 until nodes.length) {
            val child = nodes.item(i) as? Element ?: continue
            for (j in 0 until child.attributes.length) {
                val value = child.attributes.item(j).nodeValue ?: ""
                if (value.startsWith("content://")) refs.put(value)
            }
        }
        return refs
    }

    private fun exportBundle() {
        if (lastReport == null) { Toast.makeText(this, "Impor proyek terlebih dahulu", Toast.LENGTH_SHORT).show(); return }
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/zip"
            putExtra(Intent.EXTRA_TITLE, "AM_TO_CAPCUT_conversion_package.zip")
        }
        startActivityForResult(i, saveBundle)
    }

    private fun exportConversion() {
        val payload = lastConversion
        if (payload == null) { Toast.makeText(this, "Impor proyek terlebih dahulu", Toast.LENGTH_SHORT).show(); return }
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "AM_TO_CAPCUT_conversion_draft.json")
        }
        startActivityForResult(i, saveConversion)
    }

    private fun attributesOf(element: Element): JSONObject {
        val attrs = JSONObject()
        for (i in 0 until element.attributes.length) {
            val a = element.attributes.item(i)
            attrs.put(a.nodeName, a.nodeValue)
        }
        return attrs
    }

    private fun exportTimeline() {
        if (lastTimeline == null) {
            Toast.makeText(this, "Impor proyek terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "AM_TO_CAPCUT_timeline_keyframes.json")
        }
        startActivityForResult(i, saveTimeline)
    }

    private fun formatReport(r: JSONObject): String {
        val b = StringBuilder()
        b.append("Nama: ${r.optString("projectTitle")}\n")
        b.append("Kanvas: ${r.optInt("width")} × ${r.optInt("height")} px\n")
        b.append("Resolusi ekspor: ${r.optInt("exportWidth")} × ${r.optInt("exportHeight")} px\n")
        b.append("Frame rate: ${r.optInt("fps")} FPS\n")
        b.append("Durasi: ${r.optLong("durationMs")} ms\n\n")
        b.append("Layer gambar/bentuk: ${r.optInt("shapeLayers")}\nAudio: ${r.optInt("audioLayers")}\nObjek null: ${r.optInt("nullObjects")}\n")
        b.append("Keyframe: ${r.optInt("keyframes")}\nBookmark: ${r.optInt("bookmarks")}\nAset di ZIP: ${r.optInt("assetsFoundInZip")}\n\n")
        b.append("EFEK TERDETEKSI\n")
        val effects = r.optJSONObject("effects") ?: JSONObject()
        effects.keys().forEach { b.append("• $it: ${effects.optInt(it)}\n") }
        b.append("\nSTATUS\nTimeline dan data keyframe per layer dapat diekspor sebagai JSON perantara. Ini belum merupakan proyek CapCut editable.")
        return b.toString()
    }

    private fun exportReport() {
        if (lastReport == null) { Toast.makeText(this, "Impor proyek terlebih dahulu", Toast.LENGTH_SHORT).show(); return }
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"; putExtra(Intent.EXTRA_TITLE, "AM_TO_CAPCUT_analysis.json")
        }
        startActivityForResult(i, saveReport)
    }

    private fun queryName(uri: Uri): String {
        var result = ""
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) result = c.getString(idx) ?: ""
        }
        return result
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
