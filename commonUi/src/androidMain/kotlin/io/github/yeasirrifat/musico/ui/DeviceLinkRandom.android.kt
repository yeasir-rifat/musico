package io.github.yeasirrifat.musico.ui

import java.security.SecureRandom

internal actual fun deviceLinkRandomBytes(n: Int): ByteArray =
    ByteArray(n).also { SecureRandom().nextBytes(it) }
