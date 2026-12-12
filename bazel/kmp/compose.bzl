"""Bazel macro for a KMP-disciplined shared module with Compose UI."""

load("@rules_kotlin//kotlin:android.bzl", "kt_android_library")
load(":kmp.bzl", "kmp_module", "module_sources")

# JetBrains' desktop build of Compose Multiplatform's common API.
_COMPOSE = [
    "@maven_desktop//:org_jetbrains_compose_foundation_foundation_desktop",
    "@maven_desktop//:org_jetbrains_compose_foundation_foundation_layout_desktop",
    "@maven_desktop//:org_jetbrains_compose_material3_material3_desktop",
    "@maven_desktop//:org_jetbrains_compose_runtime_runtime_desktop",
    "@maven_desktop//:org_jetbrains_compose_runtime_runtime_saveable_desktop",
    "@maven_desktop//:org_jetbrains_compose_ui_ui_desktop",
    "@maven_desktop//:org_jetbrains_compose_ui_ui_text_desktop",
    "@maven_desktop//:org_jetbrains_compose_ui_ui_unit_desktop",
]

# Jetpack Compose, the same API for Android.
_COMPOSE_ANDROID = [
    "@maven_android//:androidx_compose_foundation_foundation",
    "@maven_android//:androidx_compose_foundation_foundation_layout",
    "@maven_android//:androidx_compose_material3_material3",
    "@maven_android//:androidx_compose_runtime_runtime",
    "@maven_android//:androidx_compose_runtime_runtime_saveable",
    "@maven_android//:androidx_compose_ui_ui",
    "@maven_android//:androidx_compose_ui_ui_text",
    "@maven_android//:androidx_compose_ui_ui_unit",
]

_COMPOSE_TEST = [
    "@maven_desktop//:org_jetbrains_compose_ui_ui_test_desktop",
    # Compose's native drawing library, for CI's hosts and for the dev machines.
    "@maven_desktop//:org_jetbrains_skiko_skiko_awt_runtime_linux_x64",
    "@maven_desktop//:org_jetbrains_skiko_skiko_awt_runtime_macos_arm64",
]

def kmp_compose_module(name, deps = [], test_deps = [], visibility = ["//visibility:public"]):
    """A kmp_module whose sources and tests can use Compose.

    Also declares <name>_android, the same sources compiled for Android.

    Args:
      name: the library's name.
      deps: library dependencies besides Compose, as for kmp_module. Not another Compose module:
          its Android build isn't used for this one's.
      test_deps: extra dependencies of the commonTest sources.
      visibility: the library's visibility.
    """
    kmp_module(
        name = name,
        plugins = ["//bazel/kmp:compose_plugin"],
        test_jvm_flags = [
            "-Djava.awt.headless=true",
            # Where Skiko unpacks its native library. Its default, the home directory, is outside
            # the sandbox.
            "-Dskiko.data.path=$TEST_TMPDIR/skiko",
        ],
        test_deps = _COMPOSE_TEST + test_deps,
        visibility = visibility,
        deps = _COMPOSE + deps,
    )

    kt_android_library(
        name = name + "_android",
        srcs = module_sources(name).main,
        custom_package = "com.geekinasuit.waxnotes." + name,
        plugins = ["//bazel/kmp:compose_plugin"],
        # Only for --config=android builds, so that others need no Android SDK.
        tags = ["manual"],
        visibility = visibility,
        deps = _COMPOSE_ANDROID + deps,
    )
