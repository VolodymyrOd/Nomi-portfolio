// Every string and drawable of the app. A module of its own so that UI modules and the platform
// code (notifications, widgets) can share one generated `Res` class.
plugins {
    id("nomi.kmp.compose")
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.nomi.app.resources"
}
