package io.github.yeasirrifat.musico.ui

import io.github.yeasirrifat.musico.remoteconfig.RemoteConfigData

/** The app's links and contact address: the remote config's value when it sends one, else the built-in one. */
internal class AppLinks(config: RemoteConfigData?) {
    val website: String = config?.features?.websiteUrl ?: "https://yeasir-rifat.github.io/musico"
    val telegram: String = config?.features?.telegramUrl ?: "https://t.me/+8801838301818"
    val feedbackEmail: String = config?.features?.feedbackEmail ?: "rifatplex@gmail.com"
    val feedbackIssue: String = config?.features?.feedbackIssueUrl ?: "https://github.com/yeasir-rifat/musico/issues/new"
    val sourceCode: String = config?.features?.sourceCodeUrl ?: "https://github.com/yeasir-rifat/musico"
    val terms: String = config?.features?.termsUrl ?: "https://github.com/yeasir-rifat/musico/blob/master/TERMS.md"
    val changelog: String = config?.features?.changelogUrl ?: "https://github.com/yeasir-rifat/musico/blob/master/CHANGELOG.md"
}
