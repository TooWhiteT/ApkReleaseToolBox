import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import service.ApkSignerService
import service.CommandRunner
import service.ConfigRepository
import service.VasDollyService

val appModule = module {
    singleOf(::ConfigRepository)
    singleOf(::CommandRunner)
    singleOf(::ApkSignerService)
    singleOf(::VasDollyService)
    viewModelOf(::UiViewModel)
}
