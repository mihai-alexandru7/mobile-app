package com.florilegia.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.florilegia.data.model.BookStatus
import com.florilegia.ui.theme.StatusDangerBackground
import com.florilegia.ui.theme.StatusDangerText
import com.florilegia.ui.theme.StatusNeutralBackground
import com.florilegia.ui.theme.StatusNeutralText
import com.florilegia.ui.theme.StatusSuccessBackground
import com.florilegia.ui.theme.StatusSuccessText
import com.florilegia.ui.theme.StatusWarningBackground
import com.florilegia.ui.theme.StatusWarningText

@Composable
fun BookStatusBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = BookStatus.fromValue(statusRaw)
    val (background, foreground) = when (status) {
        BookStatus.APPROVED -> StatusSuccessBackground to StatusSuccessText
        BookStatus.PENDING -> StatusWarningBackground to StatusWarningText
        BookStatus.REJECTED -> StatusDangerBackground to StatusDangerText
        BookStatus.WITHDRAWN -> StatusNeutralBackground to StatusNeutralText
    }
    OvalBadge(
        text = status.label,
        background = background,
        foreground = foreground,
        modifier = modifier,
    )
}