package app.bloatfree.data

/**
 * Pure, framework-free classification logic for installed packages.
 *
 * All decisions here are derived from a package name plus a couple of boolean
 * flags — no Android types, no I/O — which makes the heuristics deterministic
 * and unit-testable on a plain JVM (no device / Shizuku required).
 *
 * [PackageRepository] delegates to this object so the rules live in exactly one
 * place and can be covered by fast JVM tests.
 */
object BloatHeuristics {

    /**
     * Known bloatware package-name prefixes from common OEMs / pre-installed
     * apps. Curated from public debloat lists (UAD-NG and similar). Matching is
     * by `startsWith`, case-insensitive.
     */
    val bloatPrefixes: List<String> = listOf(
        // Samsung
        "com.samsung.android.bixby", "com.samsung.android.app.spage",
        "com.samsung.android.game", "com.samsung.android.app.tips",
        "com.samsung.android.bixbyvision", "com.samsung.android.kidsinstaller",
        // Xiaomi / MIUI
        "com.miui.analytics", "com.miui.msa", "com.xiaomi.mipicks",
        "com.miui.player", "com.miui.video", "com.miui.cloudservice",
        // Facebook / Meta pre-installs (often disable-only stubs)
        "com.facebook.appmanager", "com.facebook.services",
        "com.facebook.system", "com.facebook.katana",
        // Google add-ons frequently considered bloat
        "com.google.android.apps.tachyon", // Duo / Meet
        "com.google.android.googlequicksearchbox",
        "com.google.android.apps.subscriptions.red", // Google One
        // Carrier / misc
        "com.dti.", "com.aura.", "com.ironsource.", "com.appcloud",
    )

    /**
     * Packages that are dangerous to disable/remove — telephony, system UI,
     * core providers, the active launcher, Shizuku itself, and this app.
     * Anything matching is flagged protected and the UI warns hard.
     */
    val protectedPrefixes: List<String> = listOf(
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.", // contacts / settings / media providers
        "com.android.permissioncontroller",
        "com.android.shell",
        "com.google.android.gms", // Play services
        "com.google.android.gsf", // Google services framework
        "android", // framework
        "com.android.systemui.",
        "rikka.shizuku",
        "moe.shizuku",
        "app.bloatfree", // never let the user nuke us
    )

    /** True if [packageName] matches the protected (critical) list. */
    fun isProtected(packageName: String): Boolean =
        protectedPrefixes.any { packageName.startsWith(it, ignoreCase = true) }

    /**
     * True if [packageName] looks like vendor/OEM bloatware.
     *
     * Protected packages are never reported as bloat — protection wins, so a
     * critical component is never offered up as "safe to remove".
     */
    fun isBloat(packageName: String): Boolean =
        !isProtected(packageName) &&
            bloatPrefixes.any { packageName.startsWith(it, ignoreCase = true) }
}
