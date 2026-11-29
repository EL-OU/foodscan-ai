package com.foodscan.ai

import android.app.Application
import android.content.Context
import androidx.room.Room
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.foodscan.ai.data.ProductRepository
import com.foodscan.ai.data.local.AppDatabase
import com.foodscan.ai.data.prefs.UserPreferences
import com.foodscan.ai.data.remote.OpenFoodFactsApi
import com.foodscan.ai.ocr.OcrService
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

/** Manual dependency container (keeps the build simple and startup fast on low-end devices). */
class AppContainer(context: Context) {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true }

    /** Open Food Facts asks every app to identify itself with a descriptive User-Agent. */
    private val userAgent = "FoodScanAI/${BuildConfig.VERSION_NAME} (Android; ${BuildConfig.APPLICATION_ID})"

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .cache(Cache(File(context.cacheDir, "http"), 15L * 1024 * 1024))
        .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
        .apply {
            if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        }
        .build()

    private val api: OpenFoodFactsApi = Retrofit.Builder()
        .baseUrl(OpenFoodFactsApi.BASE_URL)
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenFoodFactsApi::class.java)

    private val db: AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "foodscan.db").build()

    val repository = ProductRepository(api, db.productDao(), json)
    val preferences = UserPreferences(context)
    val ocr = OcrService(context, okHttp)
}

class FoodScanApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.okHttp })) }
            .crossfade(true)
            .build()
}
