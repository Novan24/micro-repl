package micro.repl.ma7moud3ly.feature.editor

import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.viewinterop.AndroidView
import io.github.dingyi222666.monarch.languages.PythonLanguage
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.langs.monarch.MonarchLanguage
import io.github.rosemoe.sora.langs.monarch.registry.MonarchGrammarRegistry
import io.github.rosemoe.sora.langs.monarch.registry.dsl.monarchLanguages
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import io.github.rosemoe.sora.widget.subscribeAlways
import io.ma7moud3ly.nemo.InternalNemoApi
import io.ma7moud3ly.nemo.model.CodeState
import io.ma7moud3ly.nemo.model.EditorSettings

@Composable
actual fun PlatformCodeEditor(
    state: CodeState,
    settings: EditorSettings,
    modifier: Modifier
) {
    val theme = settings.themeState.value
    val showLineNumbers = settings.showLineNumbersState.value
    val fontSize = settings.fontSizeState.value
    val tabSize = settings.tabSizeState.value
    val useTabs = settings.useTabsState.value
    val readOnly = settings.readOnlyState.value
    var lastSyncedCode by remember(state) { mutableStateOf(state.code) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            CodeEditor(context).apply {
                setEditorLanguage(pythonLanguage(tabSize, useTabs))
                setColorScheme(editorColorScheme(theme))
                tag = theme.name
                setLineNumberEnabled(showLineNumbers)
                setTextSize(fontSize.toFloat())
                setTabWidth(tabSize)
                setWordwrap(false)
                setEditable(!readOnly)
                typefaceText = Typeface.MONOSPACE
                setText(state.code)
                setSelection(
                    text.indexer.getCharPosition(state.selection.start).line,
                    text.indexer.getCharPosition(state.selection.start).column,
                    false
                )

                subscribeAlways<ContentChangeEvent> {
                    val cursor = cursor
                    updateCodeState(
                        state = state,
                        text = text.toString(),
                        selection = TextRange(cursor.left, cursor.right)
                    )
                    lastSyncedCode = state.code
                }
                subscribeAlways<SelectionChangeEvent> {
                    val cursor = cursor
                    updateSelection(state, cursor.left, cursor.right)
                }
            }
        },
        update = { editor ->
            editor.setLineNumberEnabled(showLineNumbers)
            editor.setTextSize(fontSize.toFloat())
            editor.setTabWidth(tabSize)
            editor.setEditable(!readOnly)
            (editor.editorLanguage as? MonarchLanguage)?.let { language ->
                language.tabSize = tabSize
                language.useTab = useTabs
            }
            if (editor.tag != theme.name) {
                editor.setColorScheme(editorColorScheme(theme))
                editor.tag = theme.name
            }

            if (state.code !== lastSyncedCode) {
                editor.setText(state.code)
                lastSyncedCode = state.code
            }

            val selectionStart = state.selection.min
            val selectionEnd = state.selection.max
            val left = editor.text.indexer.getCharPosition(selectionStart)
            val right = editor.text.indexer.getCharPosition(selectionEnd)
            val cursor = editor.cursor
            if (cursor.left != selectionStart || cursor.right != selectionEnd) {
                editor.setSelectionRegion(
                    left.line,
                    left.column,
                    right.line,
                    right.column,
                    false
                )
            }
        }
    )
}

@OptIn(InternalNemoApi::class)
private fun updateCodeState(state: CodeState, text: String, selection: TextRange) {
    state.handleTextChange(TextFieldValue(text, selection))
}

private fun updateSelection(state: CodeState, start: Int, end: Int) {
    if (state.selection.min != start || state.selection.max != end) {
        state.setSelection(start, end)
    }
}

private fun pythonLanguage(tabSize: Int, useTabs: Boolean): MonarchLanguage {
    return PythonLanguageRegistry.create().apply {
        this.tabSize = tabSize
        this.useTab = useTabs
    }
}

private object PythonLanguageRegistry {
    private var initialized = false

    @Synchronized
    fun create(): MonarchLanguage {
        if (!initialized) {
            MonarchGrammarRegistry.INSTANCE.loadGrammars(
                monarchLanguages {
                    language("python") {
                        monarchLanguage = PythonLanguage
                        defaultScopeName()
                    }
                }
            )
            initialized = true
        }
        return MonarchLanguage.create("python", true)
    }
}

private fun editorColorScheme(theme: io.ma7moud3ly.nemo.model.EditorTheme) =
    EditorColorScheme().apply {
        setColor(EditorColorScheme.WHOLE_BACKGROUND, theme.background.toInt())
        setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, theme.gutter.toInt())
        setColor(EditorColorScheme.LINE_NUMBER, theme.lineNumber.toInt())
        setColor(EditorColorScheme.LINE_NUMBER_CURRENT, theme.lineNumberActive.toInt())
        setColor(EditorColorScheme.TEXT_NORMAL, theme.foreground.toInt())
        setColor(EditorColorScheme.CURRENT_LINE, theme.currentLineBackground.toInt())
        setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, theme.selection.toInt())
        setColor(EditorColorScheme.KEYWORD, theme.syntax.keyword.toInt())
        setColor(EditorColorScheme.COMMENT, theme.syntax.comment.toInt())
        setColor(EditorColorScheme.LITERAL, theme.syntax.string.toInt())
        setColor(EditorColorScheme.FUNCTION_NAME, theme.syntax.function.toInt())
        setColor(EditorColorScheme.IDENTIFIER_NAME, theme.syntax.type.toInt())
        setColor(EditorColorScheme.IDENTIFIER_VAR, theme.syntax.variable.toInt())
        setColor(EditorColorScheme.OPERATOR, theme.syntax.operator.toInt())
    }
