package ir.nursing.nims.student.core.network

import ir.nursing.nims.student.BuildConfig
import ir.nursing.nims.student.core.datastore.SettingsStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * بازنویسی پویای آدرس سرور برای همهٔ درخواست‌ها.
 *
 * Retrofit در زمان ساخت با [BuildConfig.BASE_URL] ساخته می‌شود، اما اگر کاربر
 * در صفحهٔ ورود آدرس سرور دلخواه (مثلاً سرور دانشگاه یا لینک پیش‌نمایش) ذخیره
 * کرده باشد، این interceptor فقط «مبدا»ی URL را به آدرس ذخیره‌شده تغییر می‌دهد
 * و مسیر و پارامترهای درخواست دست‌نخورده باقی می‌مانند؛ بنابراین یک APK برای
 * هر سروری قابل استفاده است و نیازی به بیلد مجدد نیست.
 *
 * منطق مسیر: اگر URL درخواست با BuildConfig.BASE_URL شروع شود، بخش نسبی جدا
 * می‌شود و روی آدرس جدید resolve می‌گردد (مسیرهای پیشونددار مثل /nims/ هم
 * درست کار می‌کنند)؛ در غیر این صورت مسیر مطلقِ درخواست روی هاست جدید حفظ می‌شود.
 */
@Singleton
class HostSelectionInterceptor @Inject constructor(
    private val settingsStore: SettingsStore,
) : Interceptor {

    @Volatile
    private var cachedOverride: String? = null

    @Volatile
    private var loaded: Boolean = false

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val overrideUrl = effectiveOverride()?.toHttpUrlOrNull()
            ?: return chain.proceed(request)

        val relative = if (request.url.toString().startsWith(BuildConfig.BASE_URL)) {
            request.url.toString().removePrefix(BuildConfig.BASE_URL)
        } else {
            request.url.encodedPath
        }
        val newUrl = overrideUrl.resolve(relative) ?: request.url
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }

    /** آدرس ذخیره‌شده کاربر؛ در نخستین فراخوانی از DataStore خوانده و کش می‌شود */
    private fun effectiveOverride(): String? = synchronized(this) {
        if (!loaded) {
            cachedOverride = runBlocking { settingsStore.serverBaseUrl.first() }
            loaded = true
        }
        cachedOverride?.takeIf { it.isNotBlank() }
    }

    /** پس از تغییر آدرس در صفحهٔ ورود باید صدا زده شود تا کش باطل گردد */
    fun invalidate() {
        synchronized(this) {
            cachedOverride = null
            loaded = false
        }
    }
}
