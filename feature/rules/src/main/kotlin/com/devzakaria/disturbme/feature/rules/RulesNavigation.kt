package com.devzakaria.disturbme.feature.rules

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.feature.rules.editor.RuleEditor
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Rules screen. */
@Serializable
data object RulesRoute

/**
 * The rule editor. [ruleId] 0 creates a new rule of [kind] named [defaultName] (the name is passed in because
 * it is a translated string); any other id edits that rule.
 */
@Serializable
data class RuleEditorRoute(val ruleId: Long = 0, val kind: String = "", val defaultName: String = "") {
    val isNew: Boolean get() = ruleId == 0L

    companion object {
        fun create(kind: TriggerKind, defaultName: String) =
            RuleEditorRoute(kind = kind.name, defaultName = defaultName)
    }
}

fun NavGraphBuilder.rulesScreen(onOpenEditor: (RuleEditorRoute) -> Unit) {
    composable<RulesRoute> {
        RulesRoute(onOpenEditor = onOpenEditor)
    }
}

fun NavGraphBuilder.ruleEditorScreen(onDone: () -> Unit) {
    composable<RuleEditorRoute> {
        RuleEditor(onDone = onDone)
    }
}
