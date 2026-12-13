package dk.sefblood.futuretelevision.ui.spaces

import dk.sefblood.futuretelevision.HorizonController
import dk.sefblood.futuretelevision.domain.Focus
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.SpaceSpec

/** What a space needs to draw itself. [focus] is null while the space is not the active one. */
class SpaceProps(val spec: SpaceSpec, val focus: Focus?, val lite: Boolean, val c: HorizonController) {
    fun focused(lane: Int, index: Int) = focus != null && focus.lane == lane && focus.index == index
    val current: Item get() = HorizonNav.itemAt(spec, focus ?: Focus())
    fun lane(i: Int) = spec.lanes[i].items
}
