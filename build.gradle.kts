// Root project: declares plugin versions once without applying them.
// Shared build conventions move to a build-logic convention plugin when a second Kotlin module exists;
// avoid allprojects/subprojects blocks.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.spring.boot) apply false
}
