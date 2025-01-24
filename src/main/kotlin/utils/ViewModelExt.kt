package utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlin.reflect.KClass


@Composable
fun <T : ViewModel> rememberDesktopViewModel(
    viewModelClass: KClass<T>,
    factory: ViewModelProvider.Factory = ViewModelProvider.NewInstanceFactory()
): T {
    return remember(viewModelClass, factory) {
        ViewModelProvider.create(ViewModelStore(), factory)[viewModelClass]
    }
}