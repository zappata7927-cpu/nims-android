package ir.nursing.nims.student

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import dagger.hilt.android.AndroidEntryPoint
import ir.nursing.nims.student.ui.theme.NimsTheme
import ir.nursing.nims.student.ui.navigation.NimsNavGraph

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // چیدمان راست‌به‌چپ برای کل اپ
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NimsTheme {
                    NimsNavGraph()
                }
            }
        }
    }
}
