package ir.nursing.nims.student.core.di

import ir.nursing.nims.student.BuildConfig
import ir.nursing.nims.student.core.network.AuthApi
import ir.nursing.nims.student.core.network.AuthInterceptor
import ir.nursing.nims.student.core.network.HostSelectionInterceptor
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.network.TokenAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** کلاینت OkHttp خام مخصوص AuthApi (بدون interceptor/authenticator تا چرخهٔ DI ایجاد نشود) */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthClientOkHttp

/** کلاینت OkHttp اصلی اپ (با افزودن توکن و تمدید خودکار) */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NimsClientOkHttp

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true // فیلدهای ناشناختهٔ سرور نادیده گرفته می‌شوند
        encodeDefaults = true    // مقادیر پیش‌فرض DTO در payload push کامل ارسال شوند
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    @Provides
    @Singleton
    @AuthClientOkHttp
    fun provideAuthOkHttpClient(
        hostSelectionInterceptor: HostSelectionInterceptor,
        logging: HttpLoggingInterceptor,
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(hostSelectionInterceptor)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    @NimsClientOkHttp
    fun provideNimsOkHttpClient(
        hostSelectionInterceptor: HostSelectionInterceptor,
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        logging: HttpLoggingInterceptor,
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(hostSelectionInterceptor)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    fun provideAuthApi(@AuthClientOkHttp client: OkHttpClient, json: Json): AuthApi =
        retrofitBuilder(client, json)
            .build()
            .create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideNimsApi(@NimsClientOkHttp client: OkHttpClient, json: Json): NimsApi =
        retrofitBuilder(client, json)
            .build()
            .create(NimsApi::class.java)

    /** Retrofit مشترک با baseUrl از BuildConfig و مبدل kotlinx-serialization */
    private fun retrofitBuilder(client: OkHttpClient, json: Json): Retrofit.Builder =
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
}
