package app.bandcamp.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

/** The package of the extension classes the patches call. */
internal const val FIXES = "Lapp/bandcamp/fixes"

private val RETURNS = setOf(Opcode.RETURN_VOID, Opcode.RETURN, Opcode.RETURN_WIDE, Opcode.RETURN_OBJECT)

/** Runs [smali] at the start of the method. A long parameter takes two p registers. */
internal fun MutableMethod.before(smali: String) = addInstructions(0, smali)

/**
 * Runs code before every return, also when a branch leads to it. [smali] gets the register being returned, or -1.
 * The method may have reused its parameter registers by then, so call cloneParameters() first if the code reads one.
 */
internal fun MutableMethod.after(smali: (returned: Int) -> String) {
    val returns = implementation!!.instructions.withIndex().filter { it.value.opcode in RETURNS }.map { it.index }
    check(returns.isNotEmpty()) { "$definingClass->$name never returns" }
    // Last first, so the indices still to visit don't move.
    for (index in returns.asReversed()) {
        val returned = (getInstruction(index) as? OneRegisterInstruction)?.registerA ?: -1
        addInstructionsAtControlFlowLabel(index, smali(returned))
    }
}

internal fun MutableMethod.after(smali: String) = after { _ -> smali }

/** The index of the only call of [name] on [owner]. */
internal fun MutableMethod.singleCall(owner: String, name: String): Int {
    val calls = implementation!!.instructions.withIndex().filter { (_, instruction) ->
        val method = (instruction as? ReferenceInstruction)?.reference as? MethodReference
        method?.definingClass == owner && method.name == name
    }
    check(calls.size == 1) { "Expected one call of $owner->$name in $definingClass->${this.name}, found ${calls.size}" }
    return calls.single().index
}

/** The registers of the call at [index], the object first for an instance call. */
internal fun MutableMethod.callRegisters(index: Int): List<Int> =
    when (val call = getInstruction(index)) {
        is RegisterRangeInstruction -> List(call.registerCount) { call.startRegister + it }
        is FiveRegisterInstruction ->
            listOf(call.registerC, call.registerD, call.registerE, call.registerF, call.registerG)
                .take(call.registerCount)
        else -> error("Instruction $index of $definingClass->$name is not a call")
    }

/** Sends the call at [index] to the static method [target], which takes the same registers. */
internal fun MutableMethod.redirect(index: Int, target: String) {
    val isRange = getInstruction(index) is RegisterRangeInstruction
    val registers = callRegisters(index)
    val call = if (isRange) {
        "invoke-static/range { v${registers.first()} .. v${registers.last()} }, $target"
    } else {
        "invoke-static { ${registers.joinToString { "v$it" }} }, $target"
    }
    replaceInstruction(index, call)
}

/** The smali reference of the only instance field of [type] in [owner]. */
internal fun fieldOfType(owner: String, type: String): String {
    val fields = classDefBy(owner).instanceFields.filter { it.type == type }
    check(fields.size == 1) { "Expected one $type field in $owner, found ${fields.size}" }
    return "$owner->${fields.single().name}:$type"
}
