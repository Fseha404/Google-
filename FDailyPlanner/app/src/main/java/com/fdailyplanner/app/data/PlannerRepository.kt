package com.fdailyplanner.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.Executors

/**
 * Single source of truth. Data lives in memory as a [StateFlow] and is written to a JSON file
 * in app storage after every change. [onChanged] lets the app refresh reminders and widgets.
 */
class PlannerRepository(context: Context, private val onChanged: (PlannerData) -> Unit = {}) {

    private val file = File(context.filesDir, "planner.json")
    private val io = Executors.newSingleThreadExecutor()
    private val _data = MutableStateFlow(load())
    val data: StateFlow<PlannerData> = _data.asStateFlow()

    private var nextId = (_data.value.tasks.maxOfOrNull { it.id } ?: 0L)
        .coerceAtLeast(_data.value.folders.maxOfOrNull { it.id } ?: 0L) + 1

    private fun newId(): Long = synchronized(this) { nextId++ }

    private fun mutate(block: (PlannerData) -> PlannerData) {
        _data.update(block)
        val snapshot = _data.value
        io.execute { runCatching { file.writeText(toJson(snapshot).toString()) } }
        onChanged(snapshot)
    }

    // ---------- Queries ----------

    fun task(id: Long): Task? = _data.value.tasks.firstOrNull { it.id == id }

    fun children(id: Long, data: PlannerData = _data.value): List<Task> =
        data.tasks.filter { it.parentId == id }.sortedWith(compareBy({ it.order }, { it.id }))

    // ---------- Tasks ----------

    fun addTask(
        title: String,
        parentId: Long? = null,
        folderId: Long? = null,
        date: LocalDate? = null,
    ): Long {
        val id = newId()
        mutate { d ->
            val maxOrder = d.tasks.filter { it.parentId == parentId }.maxOfOrNull { it.order } ?: 0
            d.copy(tasks = d.tasks + Task(
                id = id, title = title.trim(), parentId = parentId,
                folderId = if (parentId == null) folderId else null,
                date = date, order = maxOrder + 1,
            ))
        }
        return id
    }

    fun updateTask(id: Long, change: (Task) -> Task) = mutate { d ->
        d.copy(tasks = d.tasks.map { if (it.id == id) change(it) else it })
    }

    /** Toggle completion. For repeating tasks the occurrence on [day] is toggled. */
    fun toggleDone(id: Long, day: LocalDate?) = mutate { d ->
        val t = d.tasks.firstOrNull { it.id == id } ?: return@mutate d
        if (t.isRepeating() && day != null) {
            val dates = if (day in t.doneDates) t.doneDates - day else t.doneDates + day
            d.copy(tasks = d.tasks.map { if (it.id == id) it.copy(doneDates = dates) else it })
        } else {
            val nowDone = !t.done
            // Completing a task completes all of its subtasks too.
            val affected = if (nowDone) descendants(id, d) + id else setOf(id)
            d.copy(tasks = d.tasks.map {
                when {
                    it.id == id -> it.copy(done = nowDone)
                    it.id in affected && !it.isRepeating() -> it.copy(done = true)
                    else -> it
                }
            })
        }
    }

    fun deleteTask(id: Long) = mutate { d ->
        val gone = descendants(id, d) + id
        d.copy(tasks = d.tasks.filterNot { it.id in gone })
    }

    fun duplicateTask(id: Long) {
        val d = _data.value
        val src = d.tasks.firstOrNull { it.id == id } ?: return
        val copies = mutableListOf<Task>()
        fun copy(t: Task, newParent: Long?) {
            val nid = newId()
            copies += t.copy(id = nid, parentId = newParent, createdAt = System.currentTimeMillis(),
                title = if (t.id == id) "${t.title} (copy)" else t.title)
            d.tasks.filter { it.parentId == t.id }.forEach { copy(it, nid) }
        }
        copy(src, src.parentId)
        mutate { it.copy(tasks = it.tasks + copies) }
    }

    fun moveTask(id: Long, up: Boolean) = mutate { d ->
        val t = d.tasks.firstOrNull { it.id == id } ?: return@mutate d
        val siblings = d.tasks.filter { it.parentId == t.parentId }.sortedWith(compareBy({ it.order }, { it.id }))
        val i = siblings.indexOfFirst { it.id == id }
        val j = if (up) i - 1 else i + 1
        if (j !in siblings.indices) return@mutate d
        val reordered = siblings.toMutableList().apply { add(j, removeAt(i)) }
        val orders = reordered.mapIndexed { idx, s -> s.id to idx.toLong() }.toMap()
        d.copy(tasks = d.tasks.map { orders[it.id]?.let { o -> it.copy(order = o) } ?: it })
    }

    private fun descendants(id: Long, d: PlannerData): Set<Long> {
        val out = mutableSetOf<Long>()
        val stack = ArrayDeque(listOf(id))
        while (stack.isNotEmpty()) {
            val cur = stack.removeLast()
            d.tasks.filter { it.parentId == cur }.forEach { if (out.add(it.id)) stack.add(it.id) }
        }
        return out
    }

    // ---------- Folders ----------

    fun addFolder(name: String, parentId: Long?, color: Long): Long {
        val id = newId()
        mutate { d ->
            val maxOrder = d.folders.filter { it.parentId == parentId }.maxOfOrNull { it.order } ?: 0
            d.copy(folders = d.folders + Folder(id, name.trim(), parentId, color, maxOrder + 1))
        }
        return id
    }

    fun updateFolder(id: Long, change: (Folder) -> Folder) = mutate { d ->
        d.copy(folders = d.folders.map { if (it.id == id) change(it) else it })
    }

    /** Deletes the folder, its subfolders and every task stored in them. */
    fun deleteFolder(id: Long) = mutate { d ->
        val folders = mutableSetOf(id)
        var grew = true
        while (grew) {
            grew = d.folders.filter { it.parentId in folders }.any { folders.add(it.id) }
        }
        val roots = d.tasks.filter { it.folderId in folders }.map { it.id }
        val gone = roots.flatMap { descendants(it, d) + it }.toSet()
        d.copy(
            folders = d.folders.filterNot { it.id in folders },
            tasks = d.tasks.filterNot { it.id in gone },
        )
    }

    // ---------- Settings & backup ----------

    fun updateSettings(change: (Settings) -> Settings) = mutate { it.copy(settings = change(it.settings)) }

    fun exportJson(): String = toJson(_data.value).toString(2)

    fun importJson(text: String) {
        val parsed = fromJson(JSONObject(text))
        synchronized(this) {
            nextId = maxOf(nextId, (parsed.tasks.map { it.id } + parsed.folders.map { it.id }).maxOrNull() ?: 0L) + 1
        }
        mutate { parsed }
    }

    // ---------- JSON ----------

    private fun load(): PlannerData = runCatching {
        if (file.exists()) fromJson(JSONObject(file.readText())) else PlannerData()
    }.getOrDefault(PlannerData())

    companion object {
        fun toJson(d: PlannerData): JSONObject = JSONObject().apply {
            put("version", 1)
            put("tasks", JSONArray().apply {
                d.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("title", t.title)
                        t.parentId?.let { put("parentId", it) }
                        t.folderId?.let { put("folderId", it) }
                        put("note", t.note)
                        t.date?.let { put("date", it.toString()) }
                        t.time?.let { put("time", it.toString()) }
                        put("reminder", t.reminder); put("reminderOffset", t.reminderOffset)
                        put("repeat", t.repeat.name); put("repeatInterval", t.repeatInterval)
                        put("repeatDays", JSONArray(t.repeatDays.map { it.name }))
                        t.repeatEnd?.let { put("repeatEnd", it.toString()) }
                        put("priority", t.priority.name)
                        put("done", t.done)
                        put("doneDates", JSONArray(t.doneDates.map { it.toString() }))
                        put("order", t.order); put("createdAt", t.createdAt)
                    })
                }
            })
            put("folders", JSONArray().apply {
                d.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id); put("name", f.name)
                        f.parentId?.let { put("parentId", it) }
                        put("color", f.color); put("order", f.order)
                    })
                }
            })
            put("settings", JSONObject().apply {
                put("themeMode", d.settings.themeMode.name)
                put("accent", d.settings.accent)
                put("firstDayOfWeek", d.settings.firstDayOfWeek.name)
                put("showCompleted", d.settings.showCompleted)
                put("is24Hour", d.settings.is24Hour)
            })
        }

        private fun JSONObject.optLongOrNull(k: String) = if (has(k) && !isNull(k)) getLong(k) else null
        private fun JSONObject.optStr(k: String) = if (has(k) && !isNull(k)) getString(k) else null
        private fun JSONArray.strings() = (0 until length()).map { getString(it) }

        fun fromJson(o: JSONObject): PlannerData {
            val tasks = o.optJSONArray("tasks")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val t = arr.getJSONObject(i)
                    Task(
                        id = t.getLong("id"),
                        title = t.optString("title"),
                        parentId = t.optLongOrNull("parentId"),
                        folderId = t.optLongOrNull("folderId"),
                        note = t.optString("note"),
                        date = t.optStr("date")?.let(LocalDate::parse),
                        time = t.optStr("time")?.let(LocalTime::parse),
                        reminder = t.optBoolean("reminder"),
                        reminderOffset = t.optInt("reminderOffset"),
                        repeat = runCatching { RepeatType.valueOf(t.optString("repeat")) }.getOrDefault(RepeatType.NONE),
                        repeatInterval = t.optInt("repeatInterval", 1),
                        repeatDays = t.optJSONArray("repeatDays")?.strings()?.map(DayOfWeek::valueOf)?.toSet() ?: emptySet(),
                        repeatEnd = t.optStr("repeatEnd")?.let(LocalDate::parse),
                        priority = runCatching { Priority.valueOf(t.optString("priority")) }.getOrDefault(Priority.NONE),
                        done = t.optBoolean("done"),
                        doneDates = t.optJSONArray("doneDates")?.strings()?.map(LocalDate::parse)?.toSet() ?: emptySet(),
                        order = t.optLong("order"),
                        createdAt = t.optLong("createdAt", System.currentTimeMillis()),
                    )
                }
            } ?: emptyList()
            val folders = o.optJSONArray("folders")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val f = arr.getJSONObject(i)
                    Folder(f.getLong("id"), f.optString("name"), f.optLongOrNull("parentId"),
                        f.optLong("color", 0xFF2E7D6B), f.optLong("order"))
                }
            } ?: emptyList()
            val s = o.optJSONObject("settings")
            val settings = if (s == null) Settings() else Settings(
                themeMode = runCatching { ThemeMode.valueOf(s.optString("themeMode")) }.getOrDefault(ThemeMode.SYSTEM),
                accent = s.optInt("accent"),
                firstDayOfWeek = runCatching { DayOfWeek.valueOf(s.optString("firstDayOfWeek")) }.getOrDefault(DayOfWeek.MONDAY),
                showCompleted = s.optBoolean("showCompleted", true),
                is24Hour = s.optBoolean("is24Hour", true),
            )
            return PlannerData(tasks, folders, settings)
        }
    }
}
