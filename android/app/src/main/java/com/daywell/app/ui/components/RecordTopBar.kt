package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.ui.theme.DayWellSpacing

/** Fixed navigation with a scrollable form shared by sleep and exercise. @author D */
@Composable
internal fun RecordEditorLayout(
    title: Int, editing: Boolean, busy: Boolean, onBack: () -> Unit,
    onHistory: (() -> Unit)?, status: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < 360.dp
        Column(Modifier.widthIn(max = DayWellSpacing.maxContentWidth).fillMaxSize().padding(horizontal = DayWellSpacing.screenHorizontal)) {
            DayWellTopBar(title, onBack, enabled = !busy, compact = compact) {
                if (onHistory != null) {
                    DayWellTextButton(stringResource(R.string.history), onHistory, enabled = !busy, icon = R.drawable.ic_history)
                }
            }
            Spacer(Modifier.height(if (compact) DayWellSpacing.compact else DayWellSpacing.titleGap))
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Column(
                Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(key(editing) { rememberScrollState() })
                    .padding(top = DayWellSpacing.compact, bottom = DayWellSpacing.screenBottom),
                verticalArrangement = Arrangement.spacedBy(DayWellSpacing.fieldGap),
            ) {
                status()
                content()
            }
        }
    }
}
