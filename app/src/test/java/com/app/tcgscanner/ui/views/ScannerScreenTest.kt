package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ScannerScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun withoutCameraPermission_displaysPermissionPrompt() {
        composeRule.setContent {
            TcgScannerTheme {
                ScannerScreen(onPhotoCaptured = {})
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText(activity.getString(R.string.camera_permission_title)).assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.camera_permission_grant)).assertIsDisplayed()
    }
}
