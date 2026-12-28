package fe.linksheet.module

import android.content.Context
import app.linksheet.feature.app.core.registerAppFeatureFetcher
import app.linksheet.util.buildconfig.StaticBuildInfo
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import fe.linksheet.module.http.CoilLoggerAdapter
import okhttp3.OkHttpClient
import org.koin.dsl.module

val ImageModule = module {
    single<ImageLoader> {
        val context = get<Context>()
        val okHttp = get<OkHttpClient>()
        // There's probably a better way to do this
        val logger = if (StaticBuildInfo.IsDebug) CoilLoggerAdapter() else null
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = okHttp))
                registerAppFeatureFetcher()
            }
            .logger(logger)
            .build()
    }
}
