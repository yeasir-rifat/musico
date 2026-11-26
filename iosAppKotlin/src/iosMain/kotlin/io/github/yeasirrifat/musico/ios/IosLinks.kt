package io.github.yeasirrifat.musico.ios

import io.github.yeasirrifat.musico.ui.IncomingLinks

/** A musico:// url the app was opened with (SwiftUI onOpenURL). */
fun iosOpenUrl(url: String) {
    IncomingLinks.open(url)
}
