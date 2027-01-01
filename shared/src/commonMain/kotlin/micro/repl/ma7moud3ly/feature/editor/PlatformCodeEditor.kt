package micro.repl.ma7moud3ly.feature.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.ma7moud3ly.nemo.model.CodeState
import io.ma7moud3ly.nemo.model.EditorSettings

@Composable
expect fun PlatformCodeEditor(
    state: CodeState,
    settings: EditorSettings,
    modifier: Modifier
)
