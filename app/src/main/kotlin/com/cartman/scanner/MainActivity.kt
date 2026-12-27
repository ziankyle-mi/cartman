package com.cartman.scanner

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cartman.scanner.ui.CartmanRoot
import com.cartman.scanner.ui.CartmanViewModel
import com.cartman.scanner.ui.theme.CartmanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Material 3 Emphasized Decelerate exit animation when opening the app.
        splashScreen.setOnExitAnimationListener { splashView ->
            val emphasizedDecelerate = PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f)
            val viewFade = ObjectAnimator.ofFloat(splashView.view, View.ALPHA, 1f, 0f).apply {
                duration = 320L
                startDelay = 80L
                interpolator = emphasizedDecelerate
            }

            val icon = runCatching { splashView.iconView }.getOrNull()
            val animators = buildList {
                add(viewFade)
                if (icon != null) {
                    add(
                        ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, 1.18f).apply {
                            duration = 340L
                            interpolator = emphasizedDecelerate
                        }
                    )
                    add(
                        ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, 1.18f).apply {
                            duration = 340L
                            interpolator = emphasizedDecelerate
                        }
                    )
                    add(
                        ObjectAnimator.ofFloat(icon, View.ALPHA, 1f, 0f).apply {
                            duration = 260L
                            startDelay = 60L
                            interpolator = emphasizedDecelerate
                        }
                    )
                }
            }

            AnimatorSet().apply {
                playTogether(animators)
                doOnEnd { splashView.remove() }
                start()
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as CartmanApp).container
        setContent {
            CartmanTheme {
                val vm: CartmanViewModel = viewModel(
                    factory = CartmanViewModel.factory(
                        repository = container.repository,
                        preferences = container.preferences,
                    )
                )
                CartmanRoot(viewModel = vm)
            }
        }
    }
}
