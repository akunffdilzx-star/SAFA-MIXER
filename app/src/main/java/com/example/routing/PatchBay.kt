package com.example.routing

import com.example.audio.RackGearType
import com.example.audio.RackModuleItem

enum class PortDirection { OUTPUT, INPUT }

enum class PortKind { AUDIO_LINE, AUX_BUS, INSERT_LOOP, SYSTEM_OUT }

data class PatchPort(
    val id: String,
    val label: String,
    val moduleSlot: Int, // 1=Source, 2=Mixer, 3..N=Rack Modules
    val direction: PortDirection,
    val kind: PortKind,
    val isXlrCombo: Boolean = false
)

data class PatchCable(
    val id: String,
    val fromPortId: String,
    val toPortId: String,
    val colorIndex: Int
)

data class ResolvedRouting(
    val ch1Connected: Boolean,
    val ch2Connected: Boolean,
    val ch1EqxInsert: Boolean,
    val ch2EqxInsert: Boolean,
    val mainOutConnected: Boolean,
    val aux1ReturnActive: Boolean,
    val aux2ReturnActive: Boolean,
    val dynamicsActive: Boolean = true,
    val enhancerActive: Boolean = false
)

data class PatchBayState(
    val ports: List<PatchPort> = defaultPorts(),
    val cables: List<PatchCable> = defaultCables(),
    val selectedPortId: String? = null,
    val showCables: Boolean = true,
    val statusMessage: String = "Sentuh dua jack untuk menyambung atau lepas kabel."
) {
    fun resolve(): ResolvedRouting {
        val pairs = cables.map { it.fromPortId to it.toPortId }.toSet()
        val anyPair: (String, String) -> Boolean = { a, b -> (a to b) in pairs || (b to a) in pairs }

        val hasAnyPbCh1 = cables.any { it.fromPortId == "pb_ch1" || it.toPortId == "pb_ch1" }
        val hasAnyPbCh2 = cables.any { it.fromPortId == "pb_ch2" || it.toPortId == "pb_ch2" }
        val hasMainL = cables.any { it.fromPortId == "mix_main_l" || it.toPortId == "mix_main_l" }
        val hasMainR = cables.any { it.fromPortId == "mix_main_r" || it.toPortId == "mix_main_r" }

        val ch1Eqx = anyPair("mix_ch1_ins", "eqx_a_in") || anyPair("mix_ch1_ins", "eqx_a_out")
        val ch2Eqx = anyPair("mix_ch2_ins", "eqx_b_in") || anyPair("mix_ch2_ins", "eqx_b_out")
        val aux1Ret = cables.any { it.fromPortId == "mix_aux1" || it.toPortId == "mix_ret1" || it.toPortId == "mix_ret2" }
        val aux2Ret = cables.any { it.fromPortId == "mix_aux2" }
        val dynWired = cables.any { it.fromPortId.contains("ZQX_DYNAMICS") || it.toPortId.contains("ZQX_DYNAMICS") }
        val enhWired = cables.any { it.fromPortId.contains("SAFA_ENHANCER") || it.toPortId.contains("SAFA_ENHANCER") }

        return ResolvedRouting(
            ch1Connected = hasAnyPbCh1,
            ch2Connected = hasAnyPbCh2,
            ch1EqxInsert = ch1Eqx,
            ch2EqxInsert = ch2Eqx,
            mainOutConnected = hasMainL || hasMainR,
            aux1ReturnActive = aux1Ret,
            aux2ReturnActive = aux2Ret,
            dynamicsActive = dynWired || ports.none { it.id.contains("ZQX_DYNAMICS") },
            enhancerActive = enhWired
        )
    }

    companion object {
        fun baseFixedPorts(): List<PatchPort> = listOf(
            // Slot 1: SAFA AUDIO SOURCE
            PatchPort("pb_ch1", "CH 1", 1, PortDirection.OUTPUT, PortKind.AUDIO_LINE),
            PatchPort("pb_ch2", "CH 2", 1, PortDirection.OUTPUT, PortKind.AUDIO_LINE),
            PatchPort("sys_l", "SYS L", 1, PortDirection.INPUT, PortKind.SYSTEM_OUT),
            PatchPort("sys_r", "SYS R", 1, PortDirection.INPUT, PortKind.SYSTEM_OUT),

            // Slot 2: SAFA PRO MIXER
            PatchPort("mix_ch1_in", "1 LINE IN", 2, PortDirection.INPUT, PortKind.AUDIO_LINE, isXlrCombo = true),
            PatchPort("mix_ch2_in", "2 LINE IN", 2, PortDirection.INPUT, PortKind.AUDIO_LINE, isXlrCombo = true),
            PatchPort("mix_ch1_ins", "CH1 INSERT", 2, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
            PatchPort("mix_ch2_ins", "CH2 INSERT", 2, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
            PatchPort("mix_aux1", "AUX 1", 2, PortDirection.OUTPUT, PortKind.AUX_BUS),
            PatchPort("mix_aux2", "AUX 2", 2, PortDirection.OUTPUT, PortKind.AUX_BUS),
            PatchPort("mix_ret1", "RET CH1", 2, PortDirection.INPUT, PortKind.AUX_BUS),
            PatchPort("mix_ret2", "RET CH2", 2, PortDirection.INPUT, PortKind.AUX_BUS),
            PatchPort("mix_main_l", "MAIN L", 2, PortDirection.OUTPUT, PortKind.SYSTEM_OUT),
            PatchPort("mix_main_r", "MAIN R", 2, PortDirection.OUTPUT, PortKind.SYSTEM_OUT)
        )

        fun portsForModule(module: RackModuleItem, slotNumber: Int): List<PatchPort> {
            return when (module.type) {
                RackGearType.EQX_GRAPHIC -> {
                    if (module.id == "rack_eqx") {
                        listOf(
                            PatchPort("eqx_a_in", "CH-A IN", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                            PatchPort("eqx_a_out", "CH-A OUT", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
                            PatchPort("eqx_b_in", "CH-B IN", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                            PatchPort("eqx_b_out", "CH-B OUT", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP)
                        )
                    } else {
                        listOf(
                            PatchPort("${module.id}_a_in", "CH-A IN", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                            PatchPort("${module.id}_a_out", "CH-A OUT", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
                            PatchPort("${module.id}_b_in", "CH-B IN", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                            PatchPort("${module.id}_b_out", "CH-B OUT", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP)
                        )
                    }
                }
                RackGearType.ZQX_DYNAMICS,
                RackGearType.SAFA_ENHANCER,
                RackGearType.BRICKWALL_LIMITER,
                RackGearType.NOISE_GATE,
                RackGearType.SUBHARMONIC_SYNTH -> listOf(
                    PatchPort("${module.id}_in_l", "IN L", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_out_l", "OUT L", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_in_r", "IN R", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_out_r", "OUT R", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP)
                )
                RackGearType.ACTIVE_CROSSOVER -> listOf(
                    PatchPort("${module.id}_in_l", "IN L", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_sub_out", "SUB OUT", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT),
                    PatchPort("${module.id}_mid_out", "MID OUT", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT),
                    PatchPort("${module.id}_high_out", "HIGH OUT", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT)
                )
                RackGearType.DLMS_PROCESSOR -> listOf(
                    PatchPort("${module.id}_in_l", "IN A", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_in_r", "IN B", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_out_1", "OUT 1 SUB", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT),
                    PatchPort("${module.id}_out_2", "OUT 2 FOH", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT)
                )
                RackGearType.ZQ_REVERB_DELAY -> listOf(
                    PatchPort("${module.id}_fx1_in", "FX1 IN", slotNumber, PortDirection.INPUT, PortKind.AUX_BUS),
                    PatchPort("${module.id}_fx1_out", "FX1 OUT", slotNumber, PortDirection.OUTPUT, PortKind.AUX_BUS),
                    PatchPort("${module.id}_fx2_in", "FX2 IN", slotNumber, PortDirection.INPUT, PortKind.AUX_BUS),
                    PatchPort("${module.id}_fx2_out", "FX2 OUT", slotNumber, PortDirection.OUTPUT, PortKind.AUX_BUS)
                )
                RackGearType.MATRIX_ZONE_MIXER -> listOf(
                    PatchPort("${module.id}_in_l", "BUS IN L", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_in_r", "BUS IN R", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_z1_out", "ZONE 1", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT),
                    PatchPort("${module.id}_z2_out", "ZONE 2", slotNumber, PortDirection.OUTPUT, PortKind.SYSTEM_OUT)
                )
                RackGearType.DIGITAL_STAGEBOX -> listOf(
                    PatchPort("${module.id}_aes_a", "AES50 A", slotNumber, PortDirection.OUTPUT, PortKind.AUDIO_LINE),
                    PatchPort("${module.id}_aes_b", "AES50 B", slotNumber, PortDirection.OUTPUT, PortKind.AUDIO_LINE),
                    PatchPort("${module.id}_ret_l", "STAGE L", slotNumber, PortDirection.INPUT, PortKind.SYSTEM_OUT),
                    PatchPort("${module.id}_ret_r", "STAGE R", slotNumber, PortDirection.INPUT, PortKind.SYSTEM_OUT)
                )
                RackGearType.RTA_ANALYZER -> listOf(
                    PatchPort("${module.id}_in_l", "SENSE L", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_in_r", "SENSE R", slotNumber, PortDirection.INPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_thru_l", "THRU L", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP),
                    PatchPort("${module.id}_thru_r", "THRU R", slotNumber, PortDirection.OUTPUT, PortKind.INSERT_LOOP)
                )
            }
        }

        fun starterCablesForModule(module: RackModuleItem, existingCables: List<PatchCable>): List<PatchCable> {
            val hasEqx = existingCables.any { it.toPortId == "eqx_a_in" }
            val srcL = if (hasEqx) "eqx_a_out" else "mix_ch1_ins"
            val srcR = if (hasEqx) "eqx_b_out" else "mix_ch2_ins"
            return when (module.type) {
                RackGearType.EQX_GRAPHIC -> {
                    if (module.id == "rack_eqx") {
                        listOf(
                            PatchCable("c_${module.id}_1", "mix_ch1_ins", "eqx_a_in", 3),
                            PatchCable("c_${module.id}_2", "mix_ch2_ins", "eqx_b_in", 2)
                        )
                    } else {
                        listOf(
                            PatchCable("c_${module.id}_1", "eqx_a_out", "${module.id}_a_in", 3),
                            PatchCable("c_${module.id}_2", "eqx_b_out", "${module.id}_b_in", 0)
                        )
                    }
                }
                RackGearType.ZQX_DYNAMICS,
                RackGearType.BRICKWALL_LIMITER,
                RackGearType.NOISE_GATE,
                RackGearType.SUBHARMONIC_SYNTH,
                RackGearType.RTA_ANALYZER -> listOf(
                    PatchCable("c_${module.id}_1", srcL, "${module.id}_in_l", 3),
                    PatchCable("c_${module.id}_2", srcR, "${module.id}_in_r", 0)
                )
                RackGearType.SAFA_ENHANCER -> listOf(
                    PatchCable("c_${module.id}_1", srcL, "${module.id}_in_l", 4),
                    PatchCable("c_${module.id}_2", srcR, "${module.id}_in_r", 1)
                )
                RackGearType.ACTIVE_CROSSOVER -> listOf(
                    PatchCable("c_${module.id}_1", srcL, "${module.id}_in_l", 3),
                    PatchCable("c_${module.id}_2", "${module.id}_sub_out", "sys_l", 1)
                )
                RackGearType.DLMS_PROCESSOR,
                RackGearType.MATRIX_ZONE_MIXER -> listOf(
                    PatchCable("c_${module.id}_1", srcL, "${module.id}_in_l", 2),
                    PatchCable("c_${module.id}_2", srcR, "${module.id}_in_r", 5)
                )
                RackGearType.ZQ_REVERB_DELAY -> listOf(
                    PatchCable("c_${module.id}_1", "mix_aux1", "${module.id}_fx1_in", 2),
                    PatchCable("c_${module.id}_2", "${module.id}_fx1_out", "mix_ret1", 0),
                    PatchCable("c_${module.id}_3", "mix_aux2", "${module.id}_fx2_in", 3),
                    PatchCable("c_${module.id}_4", "${module.id}_fx2_out", "mix_ret2", 5)
                )
                RackGearType.DIGITAL_STAGEBOX -> listOf(
                    PatchCable("c_${module.id}_1", "${module.id}_aes_a", "mix_ch1_in", 0),
                    PatchCable("c_${module.id}_2", "${module.id}_aes_b", "mix_ch2_in", 4)
                )
            }
        }

        fun portsForModules(modules: List<RackModuleItem>): List<PatchPort> {
            val dynamicPorts = modules.flatMapIndexed { index, module ->
                portsForModule(module, slotNumber = index + 3)
            }
            return baseFixedPorts() + dynamicPorts
        }

        fun defaultPorts(): List<PatchPort> = portsForModules(
            listOf(RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = false))
        )

        fun defaultCablesForModules(modules: List<RackModuleItem>): List<PatchCable> {
            val base = mutableListOf(
                PatchCable("c1", "pb_ch1", "mix_ch1_in", 0),
                PatchCable("c2", "pb_ch2", "mix_ch2_in", 0),
                PatchCable("c3", "mix_main_l", "sys_l", 1),
                PatchCable("c4", "mix_main_r", "sys_r", 1),
                PatchCable("c5", "mix_aux1", "mix_ret1", 2),
                PatchCable("c6", "mix_aux2", "mix_ret2", 2)
            )
            modules.forEach { mod ->
                if (mod.type == RackGearType.ZQ_REVERB_DELAY) {
                    base.removeAll { it.id == "c5" || it.id == "c6" }
                }
                base.addAll(starterCablesForModule(mod, base))
            }
            return base
        }

        fun defaultCables(): List<PatchCable> = listOf(
            PatchCable("c1", "pb_ch1", "mix_ch1_in", 0),
            PatchCable("c2", "pb_ch2", "mix_ch2_in", 0),
            PatchCable("c3", "mix_main_l", "sys_l", 1),
            PatchCable("c4", "mix_main_r", "sys_r", 1),
            PatchCable("c5", "mix_aux1", "mix_ret1", 2),
            PatchCable("c6", "mix_aux2", "mix_ret2", 2),
            PatchCable("c7", "mix_ch1_ins", "eqx_a_in", 3),
            PatchCable("c8", "mix_ch2_ins", "eqx_b_in", 2)
        )
    }
}

object PatchBayController {
    fun syncWithRackModules(
        state: PatchBayState,
        modules: List<RackModuleItem>,
        newlyAddedModule: RackModuleItem? = null
    ): PatchBayState {
        val nextPorts = PatchBayState.portsForModules(modules)
        val validIds = nextPorts.map { it.id }.toSet()
        var nextCables = state.cables.filter { it.fromPortId in validIds && it.toPortId in validIds }
        var msg = state.statusMessage

        if (newlyAddedModule != null) {
            if (newlyAddedModule.type == RackGearType.ZQ_REVERB_DELAY) {
                nextCables = nextCables.filterNot {
                    (it.fromPortId == "mix_aux1" && it.toPortId == "mix_ret1") ||
                        (it.fromPortId == "mix_aux2" && it.toPortId == "mix_ret2")
                }
            }
            val addedCables = PatchBayState.starterCablesForModule(newlyAddedModule, nextCables)
                .filter { c ->
                    c.fromPortId in validIds && c.toPortId in validIds &&
                        nextCables.none { ex -> ex.fromPortId == c.fromPortId && ex.toPortId == c.toPortId }
                }
            nextCables = nextCables + addedCables
            msg = "Slot ${modules.size + 2} (${newlyAddedModule.displayTitle}) + ${addedCables.size} kabel ditambahkan"
        }

        val nextSelected = state.selectedPortId?.takeIf { it in validIds }
        return state.copy(
            ports = nextPorts,
            cables = nextCables,
            selectedPortId = nextSelected,
            statusMessage = msg
        )
    }

    fun tapPort(state: PatchBayState, portId: String): PatchBayState {
        val tapped = state.ports.find { it.id == portId } ?: return state
        val selectedId = state.selectedPortId

        if (selectedId == null) {
            val existing = state.cables.filter { it.fromPortId == portId || it.toPortId == portId }
            if (existing.isNotEmpty() && tapped.direction == PortDirection.OUTPUT) {
                return state.copy(
                    cables = state.cables.filterNot { it.fromPortId == portId },
                    selectedPortId = null,
                    statusMessage = "Kabel dari ${tapped.label} dilepas"
                )
            }
            return state.copy(
                selectedPortId = portId,
                statusMessage = "Dipilih: ${tapped.label} — sentuh jack tujuan"
            )
        }

        if (selectedId == portId) {
            return state.copy(selectedPortId = null, statusMessage = "Pilihan dibatalkan")
        }

        val first = state.ports.find { it.id == selectedId } ?: return state.copy(selectedPortId = null)

        val compatible = first.kind == tapped.kind ||
            (first.kind == PortKind.INSERT_LOOP && tapped.kind == PortKind.INSERT_LOOP) ||
            (first.kind == PortKind.AUX_BUS && tapped.kind == PortKind.INSERT_LOOP) ||
            (first.kind == PortKind.INSERT_LOOP && tapped.kind == PortKind.AUX_BUS)
        if (!compatible) {
            return state.copy(
                selectedPortId = null,
                statusMessage = "Jack tidak kompatibel (${first.label} ↔ ${tapped.label})"
            )
        }

        val existingIdx = state.cables.indexOfFirst {
            (it.fromPortId == first.id && it.toPortId == tapped.id) ||
                (it.fromPortId == tapped.id && it.toPortId == first.id)
        }
        if (existingIdx >= 0) {
            val next = state.cables.toMutableList().apply { removeAt(existingIdx) }
            return state.copy(
                cables = next,
                selectedPortId = null,
                statusMessage = "Kabel ${first.label} ↔ ${tapped.label} dilepas"
            )
        }

        val from = if (first.direction == PortDirection.OUTPUT) first else tapped
        val to = if (from == first) tapped else first
        val colorIdx = when (from.kind) {
            PortKind.AUDIO_LINE -> 0
            PortKind.SYSTEM_OUT -> 1
            PortKind.AUX_BUS -> 2
            PortKind.INSERT_LOOP -> if (from.id.contains("1") || to.id.contains("a") || to.id.contains("_l")) 3 else 4
        }
        val newCable = PatchCable(
            id = "c_${from.id}_${to.id}_${state.cables.size}",
            fromPortId = from.id,
            toPortId = to.id,
            colorIndex = colorIdx
        )
        return state.copy(
            cables = state.cables + newCable,
            selectedPortId = null,
            statusMessage = "Tersambung: ${from.label} → ${to.label}"
        )
    }
}
