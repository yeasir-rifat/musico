package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.yeasirrifat.musico.dynamicengine.yt.YtAccountInfo
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.account_liked_videos
import io.github.yeasirrifat.musico.ui.resources.account_sign_out
import io.github.yeasirrifat.musico.ui.resources.account_subscriptions
import io.github.yeasirrifat.musico.ui.resources.account_switch
import io.github.yeasirrifat.musico.ui.resources.account_watch_later
import io.github.yeasirrifat.musico.ui.resources.library_tab_playlists
import io.github.yeasirrifat.musico.ui.resources.profile_history
import io.github.yeasirrifat.musico.ui.resources.profile_login
import io.github.yeasirrifat.musico.ui.resources.section_feedback
import org.jetbrains.compose.resources.stringResource

/**
 * The account photo in the app bar. Its menu: Log in (Switch account instead once signed in), History,
 * Playlists, Subscriptions, Watch later, Liked videos, Feedback, then Sign out last when signed in. The four account pages are the app's own links, the same ones
 * the account library uses; signed out, they send the person to sign in first.
 */
@Composable
internal fun ProfileMenu(
    account: YtAccountInfo?,
    signedIn: Boolean,
    onLogin: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchAccount: () -> Unit,
    onOpenLink: (link: String, title: String?) -> Unit,
    onFeedback: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    HoldVideoOverlay(open)
    val history = stringResource(Res.string.profile_history)
    val playlists = stringResource(Res.string.library_tab_playlists)
    val subscriptions = stringResource(Res.string.account_subscriptions)
    val watchLater = stringResource(Res.string.account_watch_later)
    val liked = stringResource(Res.string.account_liked_videos)
    Box {
        YtMusicProfileButton(account = account, onProfile = { open = true })
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun item(icon: ImageVector, label: String, onClick: () -> Unit) {
                DropdownMenuItem(
                    text = { Text(label, color = DesignColors.Ink) },
                    leadingIcon = { Icon(icon, null, tint = DesignColors.InkMuted) },
                    onClick = {
                        open = false
                        onClick()
                    },
                )
            }
            if (signedIn) {
                if (platformUsesTouch) {
                    item(Icons.Outlined.SwitchAccount, stringResource(Res.string.account_switch), onSwitchAccount)
                }
            } else {
                item(Icons.AutoMirrored.Outlined.Login, stringResource(Res.string.profile_login), onLogin)
            }
            // Account pages need a signed-in session, so signed out each one opens the sign-in browser instead.
            fun page(link: String, title: String) = if (signedIn) ({ onOpenLink(link, title) }) else onLogin
            item(Icons.Outlined.History, history, page("/feed/history", history))
            item(Icons.AutoMirrored.Outlined.QueueMusic, playlists, page("/feed/playlists", playlists))
            item(Icons.Outlined.Subscriptions, subscriptions, page("/feed/subscriptions", subscriptions))
            item(Icons.Outlined.Schedule, watchLater, page("/playlist?list=WL", watchLater))
            item(Icons.Outlined.ThumbUp, liked, page("/playlist?list=LL", liked))
            item(Icons.AutoMirrored.Outlined.Chat, stringResource(Res.string.section_feedback), onFeedback)
            if (signedIn) {
                item(Icons.AutoMirrored.Outlined.Logout, stringResource(Res.string.account_sign_out), onSignOut)
            }
        }
    }
}
