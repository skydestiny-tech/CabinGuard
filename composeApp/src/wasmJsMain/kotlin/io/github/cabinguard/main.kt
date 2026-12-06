package io.github.cabinguard

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

/** Remembers the language for index.html to apply before the app starts, then reloads. */
private fun switchLanguage(lang: String): Unit = js("{ try { localStorage.setItem('cabinguard-lang', lang); } catch (e) {} location.reload(); }")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(viewportContainerId = "composeApp") {
        App(onLanguage = ::switchLanguage)
    }
}
