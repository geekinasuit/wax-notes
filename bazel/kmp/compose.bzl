"""Bazel macro for a KMP-disciplined shared module with Compose UI."""

load(":kmp.bzl", "kmp_module")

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

_COMPOSE_TEST = [
    "@maven_desktop//:org_jetbrains_compose_ui_ui_test_desktop",
    # Compose's native drawing library, for CI's hosts and for the dev machines.
    "@maven_desktop//:org_jetbrains_skiko_skiko_awt_runtime_linux_x64",
    "@maven_desktop//:org_jetbrains_skiko_skiko_awt_runtime_macos_arm64",
]

def kmp_compose_module(name, deps = [], test_deps = [], visibility = ["//visibility:public"]):
    """A kmp_module whose sources and tests can use Compose.

    Args:
      name: the library's name.
      deps: library dependencies besides Compose, as for kmp_module.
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
