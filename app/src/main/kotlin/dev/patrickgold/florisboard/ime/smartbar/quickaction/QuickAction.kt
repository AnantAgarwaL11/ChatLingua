/*
 * Copyright (C) 2022-2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.smartbar.quickaction

import android.content.Context
import androidx.compose.runtime.Composable
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.editorInstance
import dev.patrickgold.florisboard.ime.keyboard.ComputingEvaluator
import dev.patrickgold.florisboard.ime.keyboard.KeyData
import dev.patrickgold.florisboard.ime.text.key.KeyCode
import dev.patrickgold.florisboard.ime.text.keyboard.TextKeyData
import dev.patrickgold.florisboard.keyboardManager
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.florisboard.lib.compose.stringRes

@Serializable
sealed class QuickAction {
    open fun onPointerDown(context: Context) = Unit

    open fun onPointerUp(context: Context) = Unit

    open fun onPointerCancel(context: Context) = Unit

    @Serializable
    @SerialName("insert_key")
    data class InsertKey(val data: KeyData) : QuickAction() {
        override fun onPointerDown(context: Context) {
            val keyboardManager by context.keyboardManager()
            keyboardManager.inputEventDispatcher.sendDown(data)
        }

        override fun onPointerUp(context: Context) {
            val keyboardManager by context.keyboardManager()
            keyboardManager.inputEventDispatcher.sendUp(data)
            if (!keyboardManager.inputEventDispatcher.isRepeatable(data) &&
                data.code != KeyCode.TOGGLE_ACTIONS_OVERFLOW && data.code != KeyCode.CLIPBOARD_SELECT_ALL) {
                keyboardManager.activeState.isActionsOverflowVisible = false
            }
        }

        override fun onPointerCancel(context: Context) {
            val keyboardManager by context.keyboardManager()
            keyboardManager.inputEventDispatcher.sendCancel(data)
        }
    }

    @Serializable
    @SerialName("insert_text")
    data class InsertText(val data: String) : QuickAction() {
        override fun onPointerUp(context: Context) {
            val editorInstance by context.editorInstance()
            editorInstance.commitText(data)
        }
    }
}

fun QuickAction.keyData(): KeyData {
    return if (this is QuickAction.InsertKey) data else TextKeyData.UNSPECIFIED
}

@Composable
fun QuickAction.computeDisplayName(evaluator: ComputingEvaluator): String {
    return when (this) {
        is QuickAction.InsertKey -> when (data.code) {
            KeyCode.ARROW_UP -> stringRes(R.string.quick_action__arrow_up)
            KeyCode.ARROW_DOWN -> stringRes(R.string.quick_action__arrow_down)
            KeyCode.ARROW_LEFT -> stringRes(R.string.quick_action__arrow_left)
            KeyCode.ARROW_RIGHT -> stringRes(R.string.quick_action__arrow_right)
            KeyCode.CLIPBOARD_CLEAR_PRIMARY_CLIP -> stringRes(R.string.quick_action__clipboard_clear_primary_clip)
            KeyCode.CLIPBOARD_COPY -> stringRes(R.string.quick_action__clipboard_copy)
            KeyCode.CLIPBOARD_CUT -> stringRes(R.string.quick_action__clipboard_cut)
            KeyCode.CLIPBOARD_PASTE -> stringRes(R.string.quick_action__clipboard_paste)
            KeyCode.CLIPBOARD_SELECT_ALL -> stringRes(R.string.quick_action__clipboard_select_all)
            KeyCode.FORWARD_DELETE -> stringRes(R.string.quick_action__forward_delete)
            KeyCode.IME_UI_MODE_CLIPBOARD -> stringRes(R.string.quick_action__ime_ui_mode_clipboard)
            KeyCode.IME_UI_MODE_MEDIA -> stringRes(R.string.quick_action__ime_ui_mode_media)
            KeyCode.LANGUAGE_SWITCH -> stringRes(R.string.quick_action__language_switch)
            KeyCode.SETTINGS -> stringRes(R.string.quick_action__settings)
            KeyCode.UNDO -> stringRes(R.string.quick_action__undo)
            KeyCode.REDO -> stringRes(R.string.quick_action__redo)
            KeyCode.TOGGLE_ACTIONS_OVERFLOW -> stringRes(R.string.quick_action__toggle_actions_overflow)
            KeyCode.TOGGLE_INCOGNITO_MODE -> stringRes(R.string.quick_action__toggle_incognito_mode)
            KeyCode.TOGGLE_AUTOCORRECT -> stringRes(R.string.quick_action__toggle_autocorrect)
            KeyCode.VOICE_INPUT -> stringRes(R.string.quick_action__voice_input)
            // TODO: In the future this will be merged into the resize keyboard panel, for now it is a separate action
            KeyCode.TOGGLE_COMPACT_LAYOUT -> stringRes(R.string.quick_action__one_handed_mode)
            KeyCode.DRAG_MARKER -> if (evaluator.state.debugShowDragAndDropHelpers) {
                stringRes(R.string.quick_action__drag_marker)
            } else {
                stringRes(R.string.general__empty_string)
            }
            KeyCode.NOOP -> stringRes(R.string.quick_action__noop)
            // ChatLingua Translation Actions
            KeyCode.TRANSLATE -> "Translate"
            KeyCode.TRANSLATE_TO_ENGLISH -> "To English"
            KeyCode.TRANSLATE_TO_SPANISH -> "To Spanish"
            KeyCode.TRANSLATE_TO_FRENCH -> "To French"
            KeyCode.TRANSLATE_TO_GERMAN -> "To German"
            KeyCode.TRANSLATE_TO_HINDI -> "To Hindi"
            KeyCode.LANGUAGE_PICKER -> "Languages"
            else -> stringRes(R.string.general__invalid_fatal)
        }
        is QuickAction.InsertText -> data
    }
}

@Composable
fun QuickAction.computeTooltip(evaluator: ComputingEvaluator): String {
    return when (this) {
        is QuickAction.InsertKey -> when (data.code) {
            KeyCode.ARROW_UP -> stringRes(R.string.quick_action__arrow_up__tooltip)
            KeyCode.ARROW_DOWN -> stringRes(R.string.quick_action__arrow_down__tooltip)
            KeyCode.ARROW_LEFT -> stringRes(R.string.quick_action__arrow_left__tooltip)
            KeyCode.ARROW_RIGHT -> stringRes(R.string.quick_action__arrow_right__tooltip)
            KeyCode.CLIPBOARD_CLEAR_PRIMARY_CLIP -> stringRes(R.string.quick_action__clipboard_clear_primary_clip__tooltip)
            KeyCode.CLIPBOARD_COPY -> stringRes(R.string.quick_action__clipboard_copy__tooltip)
            KeyCode.CLIPBOARD_CUT -> stringRes(R.string.quick_action__clipboard_cut__tooltip)
            KeyCode.CLIPBOARD_PASTE -> stringRes(R.string.quick_action__clipboard_paste__tooltip)
            KeyCode.CLIPBOARD_SELECT_ALL -> stringRes(R.string.quick_action__clipboard_select_all__tooltip)
            KeyCode.IME_UI_MODE_CLIPBOARD -> stringRes(R.string.quick_action__ime_ui_mode_clipboard__tooltip)
            KeyCode.IME_UI_MODE_MEDIA -> stringRes(R.string.quick_action__ime_ui_mode_media__tooltip)
            KeyCode.LANGUAGE_SWITCH -> stringRes(R.string.quick_action__language_switch__tooltip)
            KeyCode.SETTINGS -> stringRes(R.string.quick_action__settings__tooltip)
            KeyCode.UNDO -> stringRes(R.string.quick_action__undo__tooltip)
            KeyCode.REDO -> stringRes(R.string.quick_action__redo__tooltip)
            KeyCode.TOGGLE_ACTIONS_OVERFLOW -> stringRes(R.string.quick_action__toggle_actions_overflow__tooltip)
            KeyCode.TOGGLE_INCOGNITO_MODE -> stringRes(R.string.quick_action__toggle_incognito_mode__tooltip)
            KeyCode.TOGGLE_AUTOCORRECT -> stringRes(R.string.quick_action__toggle_autocorrect__tooltip)
            KeyCode.VOICE_INPUT -> stringRes(R.string.quick_action__voice_input__tooltip)
            // TODO: In the future this will be merged into the resize keyboard panel, for now it is a separate action
            KeyCode.TOGGLE_COMPACT_LAYOUT -> stringRes(R.string.quick_action__one_handed_mode__tooltip)
            KeyCode.DRAG_MARKER -> if (evaluator.state.debugShowDragAndDropHelpers) {
                stringRes(R.string.quick_action__drag_marker__tooltip)
            } else {
                stringRes(R.string.general__empty_string)
            }
            KeyCode.NOOP -> stringRes(R.string.quick_action__noop__tooltip)
            // ChatLingua Translation Actions
            KeyCode.TRANSLATE -> "Translate selected text"
            KeyCode.TRANSLATE_TO_ENGLISH -> "Translate to English"
            KeyCode.TRANSLATE_TO_SPANISH -> "Translate to Spanish"
            KeyCode.TRANSLATE_TO_FRENCH -> "Translate to French"
            KeyCode.TRANSLATE_TO_GERMAN -> "Translate to German"
            KeyCode.TRANSLATE_TO_HINDI -> "Translate to Hindi"
            KeyCode.LANGUAGE_PICKER -> "Choose target language"
            else -> stringRes(R.string.general__invalid_fatal)
        }
        is QuickAction.InsertText -> "Insert text '$data'"
    }
}
