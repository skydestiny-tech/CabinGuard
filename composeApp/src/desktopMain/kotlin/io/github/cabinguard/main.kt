package io.github.cabinguard

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "CabinGuard",
        state = rememberWindowState(size = DpSize(1360.dp, 880.dp)),
    ) {
        App()
    }
}
