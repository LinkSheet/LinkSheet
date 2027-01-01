package app.linksheet.feature.app.core

import app.linksheet.feature.app.fake.ImageFakes

val EmptyPackageIconLoader = DefaultPackageIconLoader(
    ImageFakes.EmptyDrawable,
    { _, _ -> ImageFakes.EmptyDrawable },
    { ImageFakes.EmptyDrawable },
)
