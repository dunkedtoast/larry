package app.crimera.patches.newx.misc.notificationtabs

import app.crimera.bytecode.insertHook
import app.crimera.bytecode.methodReference
import app.crimera.patches.common.requireExactlyOne
import app.crimera.patches.common.scopedMatchAll
import app.crimera.patches.newx.misc.extension.newXExtensionPatch
import app.crimera.patches.newx.settings.Categories
import app.crimera.patches.newx.settings.newXSettings
import app.crimera.patches.newx.utils.Constants.COMPATIBILITY_NEW_X
import app.crimera.patches.newx.utils.Constants.EXTENSION_PACKAGE
import app.crimera.patches.newx.utils.unsupportedOnMount
import app.crimera.patches.settings.choice
import app.crimera.patches.settings.multiChoice
import app.crimera.patches.settings.settingStrings
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val OBJECT = "Ljava/lang/Object;"
private const val OBJECT_ARRAY = "[Ljava/lang/Object;"

private object NotificationTabsFingerprint : Fingerprint(
    definingClass = "Lcom/x/notifications/tab/",
    name = "<init>",
    returnType = "V",
    filters = listOf(string("android_notification_redesign_priority_inbox_enabled")),
)

@Suppress("unused")
val customizeNotificationTabsPatch =
    patch(
        name = "NewX: Customize notification tabs",
        description = "Lets you hide the Priority, Mentions and Verified tabs on the notifications screen.",
    ) {
        unsupportedOnMount()
        compatibleWith(COMPATIBILITY_NEW_X)
        category("NewX patches")
        dependsOn(newXExtensionPatch)

        newXSettings {
            category(Categories.NAVIGATION) {
                multiChoice(
                    id = "newx.navigation.hidden_notification_tabs",
                    strings = settingStrings("piko_newx_notification_tabs_title", summary = "piko_newx_notification_tabs_summary"),
                    order = 300,
                    defaultValue = emptySet(),
                    options =
                        listOf(
                            choice("Priority", "piko_newx_notification_tabs_priority"),
                            choice("Mentions", "piko_newx_notification_tabs_mentions"),
                            choice("Verified", "piko_newx_notification_tabs_verified"),
                        ),
                )
            }
        }

        execute {
            val constructor =
                requireExactlyOne("NewX notification tabs", NotificationTabsFingerprint.scopedMatchAll()).originalMethod
            val arrayType =
                requireExactlyOne(
                    "NewX notification tab type",
                    constructor.implementation!!.instructions.mapNotNull { it.tabArrayTypeOrNull() }.distinct(),
                )
            // X builds the list in the constructor and replaces it once it knows the follower
            // count: All, Priority, Mentions or All, Mentions, Verified.
            val owners = mutableSetOf<String>()
            classDefForEach { classDef ->
                if (classDef.methods.any { method ->
                        method.implementation?.instructions?.any { it.tabArrayTypeOrNull() == arrayType } == true
                    }
                ) owners += classDef.type
            }
            var hooks = 0
            owners.forEach { owner ->
                mutableClassDefBy(owner).methods.forEach { method ->
                    if (method.implementation == null) return@forEach
                    val body = method.instructions
                    body.indices.filter { i ->
                        body[i].tabArrayTypeOrNull() == arrayType &&
                            body.getOrNull(i + 1)?.opcode == Opcode.MOVE_RESULT_OBJECT &&
                            body.getOrNull(i + 2)?.getReference<MethodReference>()
                                ?.parameterTypes?.map(CharSequence::toString) == listOf(OBJECT_ARRAY)
                    }.reversed().forEach { index ->
                        val register = (body[index + 1] as OneRegisterInstruction).registerA
                        method.insertHook(index = index + 2, relocateBranchTargets = false) {
                            invokeStatic(
                                methodReference("$EXTENSION_PACKAGE/misc/NotificationTabFilter;->filter($OBJECT)$OBJECT"),
                                register,
                            )
                            moveResult(register, OBJECT)
                            checkCast(register, OBJECT_ARRAY)
                        }
                        hooks++
                    }
                }
            }
            if (hooks < 2) throw PatchException("Expected at least two NewX notification tab lists, found $hooks")
        }
    }

private fun Instruction.tabArrayTypeOrNull(): String? =
    if (opcode != Opcode.FILLED_NEW_ARRAY) null
    else getReference<TypeReference>()?.type?.takeIf { it.startsWith("[Lcom/x/notifications/tab/") }
