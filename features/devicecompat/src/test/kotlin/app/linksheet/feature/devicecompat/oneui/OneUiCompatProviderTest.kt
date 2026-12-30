package app.linksheet.feature.devicecompat.oneui

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.devicecompat.fake.Device
import app.linksheet.feature.devicecompat.util.BuildInfoFake
import app.linksheet.feature.devicecompat.fake.SamsungA02sAndroid12
import app.linksheet.feature.devicecompat.fake.XiaomiRedmi2a
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import fe.linksheet.feature.systeminfo.RealSystemInfoService
import fe.linksheet.testlib.core.BaseUnitTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
internal class OneUiCompatProviderTest : BaseUnitTest  {
    private fun Device.isProviderRequired(): Boolean {
        val service = RealSystemInfoService(this, buildInfo = BuildInfoFake.Info)
        val provider = RealOneUiCompatProvider(service)

        return provider.isRequired.value
    }

    @Test
    fun `compat required on stock samsung device`() {
        assertThat(SamsungA02sAndroid12.isProviderRequired()).isTrue()
    }

    @Test
    fun `compat not required on xiaomi device`() {
        assertThat(XiaomiRedmi2a.isProviderRequired()).isFalse()
    }
}
