import org.gradle.api.Project

/** The version name every platform ships under: `musico.versionName` in gradle.properties. */
fun Project.appVersionName(): String = providers.gradleProperty("musico.versionName").get()

/** The version code every platform ships under: `musico.versionCode` in gradle.properties. */
fun Project.appVersionCode(): Int = providers.gradleProperty("musico.versionCode").get().toInt()
