package app.linksheet.feature.app.fake

import app.linksheet.feature.app.util.buildPackageInfoTestFake

val MangaExtensionsPackageInfoFake = buildPackageInfoTestFake("eu.kanade.tachiyomi.extension", "AnyWebpage Scraper") {
    activity(".all.anyweb.AnyWebUrlActivity") {
        addFilter {
            addAction("android.intent.action.VIEW")
            addCategory("android.intent.category.DEFAULT")
            addCategory("android.intent.category.BROWSABLE")
            addDataScheme("http")
            addDataScheme("https")
        }
    }
    activity(".all.anyweb.AnyWebIndexUrlActivity") {
        addFilter {
            addAction("android.intent.action.VIEW")
            addCategory("android.intent.category.DEFAULT")
            addCategory("android.intent.category.BROWSABLE")
            addDataScheme("http")
            addDataScheme("https")
        }
    }
}
