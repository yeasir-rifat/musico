package io.github.yeasirrifat.musico.ui

import io.github.yeasirrifat.musico.player.PlayerError
import projectcommon.error.Playability
import projectcommon.error.playabilityOf

internal fun PlayerError.playability(): Playability? = playabilityOf(code)
