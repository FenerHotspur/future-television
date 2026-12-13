package dk.sefblood.futuretelevision.domain

enum class Overlay { NONE, DETAIL, MENU }

data class Focus(val lane: Int = 0, val index: Int = 0)

data class NavState(
    val space: SpaceId = SpaceId.NOW,
    val focus: Focus = Focus(),
    val overlay: Overlay = Overlay.NONE,
    val action: Int = 0,
    val memory: Map<SpaceId, Focus> = emptyMap(),
    val idle: Boolean = false,
)

sealed interface Input {
    data class Move(val dir: Dir, val repeat: Boolean = false) : Input
    data object Ok : Input
    data object Back : Input
    data object Menu : Input
    data object PlayPause : Input
    data object Idle : Input
}

sealed interface Effect {
    data object None : Effect
    data object Exit : Effect
    data class Activate(val item: Item, val action: String) : Effect
}

data class Step(val state: NavState, val effect: Effect = Effect.None, val consumed: Boolean = true)

/**
 * Pure, deterministic remote-control state machine for HORIZON.
 * No Android or Compose types: every navigation path is unit-testable.
 */
object HorizonNav {
    val DETAIL_ACTIONS = listOf("play", "favorite", "back")
    val MENU_ACTIONS = listOf("home", "favorite", "info", "motion")

    fun clamp(f: Focus, spec: SpaceSpec): Focus {
        val lane = f.lane.coerceIn(0, spec.lanes.lastIndex)
        return Focus(lane, f.index.coerceIn(0, spec.lanes[lane].items.lastIndex))
    }

    fun itemAt(spec: SpaceSpec, f: Focus): Item = clamp(f, spec).let { spec.lanes[it.lane].items[it.index] }

    /** (laneDelta, indexDelta) for a direction on a given axis. */
    private fun deltas(dir: Dir, axis: Axis): Pair<Int, Int> =
        if (axis == Axis.ROWS) dir.dr to dir.dc else dir.dc to dir.dr

    /** True when pressing [dir] would leave the current space (travel to a neighbour). */
    fun edgeAhead(s: NavState, spec: SpaceSpec, dir: Dir): Boolean {
        if (s.space.neighbor(dir) == null) return false
        val f = clamp(s.focus, spec)
        val (dl, di) = deltas(dir, spec.axis)
        return if (di != 0) f.index + di !in spec.lanes[f.lane].items.indices
        else f.lane + dl !in spec.lanes.indices
    }

    fun reduce(s: NavState, input: Input, specOf: (SpaceId) -> SpaceSpec): Step {
        if (input == Input.Idle) {
            return if (!s.idle && s.space == SpaceId.NOW && s.overlay == Overlay.NONE) Step(s.copy(idle = true)) else Step(s)
        }
        if (s.idle) return Step(s.copy(idle = false)) // any key only wakes the screen
        return when (s.overlay) {
            Overlay.NONE -> base(s, input, specOf)
            Overlay.DETAIL -> detail(s, input, specOf)
            Overlay.MENU -> menu(s, input, specOf)
        }
    }

    private fun base(s: NavState, input: Input, specOf: (SpaceId) -> SpaceSpec): Step {
        val spec = specOf(s.space)
        val f = clamp(s.focus, spec)
        return when (input) {
            is Input.Move -> {
                val (dl, di) = deltas(input.dir, spec.axis)
                if (di != 0 && f.index + di in spec.lanes[f.lane].items.indices) {
                    Step(s.copy(focus = f.copy(index = f.index + di)))
                } else if (dl != 0 && f.lane + dl in spec.lanes.indices) {
                    val nl = f.lane + dl
                    Step(s.copy(focus = Focus(nl, f.index.coerceAtMost(spec.lanes[nl].items.lastIndex))))
                } else {
                    val next = s.space.neighbor(input.dir)
                    // Held keys never fly across spaces: travel needs a deliberate press.
                    if (next == null || input.repeat) Step(s.copy(focus = f)) else travel(s.copy(focus = f), next, input.dir, specOf)
                }
            }
            Input.Ok -> {
                val item = itemAt(spec, f)
                when {
                    !item.actionable -> Step(s)
                    item.kind == ItemKind.SHORTCUT && item.target != null -> travelTo(s, item.target, specOf)
                    item.kind == ItemKind.TITLE || item.kind == ItemKind.GAME -> Step(s.copy(overlay = Overlay.DETAIL, action = 0))
                    else -> Step(s, Effect.Activate(item, "select"))
                }
            }
            Input.Back -> if (s.space != SpaceId.NOW) travelTo(s, SpaceId.NOW, specOf) else Step(s, Effect.Exit, consumed = false)
            Input.Menu -> Step(s.copy(overlay = Overlay.MENU, action = 0))
            Input.PlayPause -> {
                val item = itemAt(spec, f)
                if (item.kind == ItemKind.TITLE) Step(s, Effect.Activate(item, "play")) else Step(s)
            }
            Input.Idle -> Step(s)
        }
    }

    private fun detail(s: NavState, input: Input, specOf: (SpaceId) -> SpaceSpec): Step = when (input) {
        is Input.Move -> when (input.dir) {
            Dir.LEFT -> Step(s.copy(action = (s.action - 1).coerceAtLeast(0)))
            Dir.RIGHT -> Step(s.copy(action = (s.action + 1).coerceAtMost(DETAIL_ACTIONS.lastIndex)))
            else -> Step(s)
        }
        Input.Ok -> {
            val a = DETAIL_ACTIONS[s.action]
            if (a == "back") Step(s.copy(overlay = Overlay.NONE))
            else Step(s, Effect.Activate(itemAt(specOf(s.space), s.focus), a))
        }
        Input.PlayPause -> Step(s, Effect.Activate(itemAt(specOf(s.space), s.focus), "play"))
        Input.Back -> Step(s.copy(overlay = Overlay.NONE))
        Input.Menu, Input.Idle -> Step(s)
    }

    private fun menu(s: NavState, input: Input, specOf: (SpaceId) -> SpaceSpec): Step = when (input) {
        is Input.Move -> when (input.dir) {
            Dir.LEFT -> Step(s.copy(action = (s.action - 1).coerceAtLeast(0)))
            Dir.RIGHT -> Step(s.copy(action = (s.action + 1).coerceAtMost(MENU_ACTIONS.lastIndex)))
            else -> Step(s)
        }
        Input.Ok -> {
            val closed = s.copy(overlay = Overlay.NONE)
            when (val a = MENU_ACTIONS[s.action]) {
                "home" -> if (s.space == SpaceId.NOW) Step(closed) else travelTo(closed, SpaceId.NOW, specOf)
                else -> Step(closed, Effect.Activate(itemAt(specOf(s.space), s.focus), a))
            }
        }
        Input.Back, Input.Menu -> Step(s.copy(overlay = Overlay.NONE))
        Input.PlayPause, Input.Idle -> Step(s)
    }

    /** Edge travel: enter the neighbour on the side we came from. */
    private fun travel(s: NavState, next: SpaceId, dir: Dir, specOf: (SpaceId) -> SpaceSpec): Step {
        val spec = specOf(next)
        val lastLane = spec.lanes.lastIndex
        val entry = if (spec.axis == Axis.ROWS) when (dir) {
            Dir.DOWN -> Focus(0, s.focus.index)
            Dir.UP -> Focus(lastLane, s.focus.index)
            Dir.RIGHT -> Focus(s.focus.lane, 0)
            Dir.LEFT -> Focus(s.focus.lane, Int.MAX_VALUE)
        } else when (dir) {
            Dir.RIGHT -> Focus(0, s.focus.index)
            Dir.LEFT -> Focus(lastLane, s.focus.index)
            Dir.DOWN -> Focus(s.focus.lane, 0)
            Dir.UP -> Focus(s.focus.lane, Int.MAX_VALUE)
        }
        val clampedLane = entry.lane.coerceIn(0, lastLane)
        val f = clamp(entry.copy(lane = clampedLane), spec)
        return Step(s.copy(space = next, focus = f, memory = s.memory + (s.space to s.focus)))
    }

    /** Direct jump (BACK, shortcuts, menu): restores the focus remembered for that space. */
    private fun travelTo(s: NavState, target: SpaceId, specOf: (SpaceId) -> SpaceSpec): Step {
        val f = clamp(s.memory[target] ?: Focus(), specOf(target))
        return Step(s.copy(space = target, focus = f, overlay = Overlay.NONE, memory = s.memory + (s.space to s.focus)))
    }
}
