package com.devzakaria.disturbme.feature.rules.editor

import com.devzakaria.disturbme.core.model.Rule
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The rule deleted from the editor, so the Rules list can offer Undo (P8.12). */
@Singleton
class RecentlyDeleted @Inject constructor() {
    private val _rule = MutableStateFlow<Rule?>(null)
    val rule: StateFlow<Rule?> = _rule.asStateFlow()

    fun set(rule: Rule) {
        _rule.value = rule
    }

    fun take(): Rule? = _rule.value.also { _rule.value = null }
}
