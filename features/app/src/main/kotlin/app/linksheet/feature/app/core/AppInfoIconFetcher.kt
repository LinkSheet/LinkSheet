package app.linksheet.feature.app.core

import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options

class AppInfoIconFetcher(private val appInfo: IAppInfo) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val drawable = appInfo.loadIcon?.invoke() ?: return null
        return ImageFetchResult(image = drawable.asImage(), isSampled = false, dataSource = DataSource.DISK)
    }

    class Factory() : Fetcher.Factory<IAppInfo> {
        override fun create(
            data: IAppInfo,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher {
            return AppInfoIconFetcher(appInfo = data)
        }
    }
}

class AppInfoKeyer : Keyer<IAppInfo> {
    override fun key(data: IAppInfo, options: Options): String {
        return data.uniqueKey
    }
}

fun ComponentRegistry.Builder.registerAppFeatureFetcher() {
    add(AppInfoIconFetcher.Factory())
    add(AppInfoKeyer(), IAppInfo::class)
}
