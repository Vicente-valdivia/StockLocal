pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "stocklocal-microservices"

include("common", "auth-service", "inventory-service", "dispatch-service")
