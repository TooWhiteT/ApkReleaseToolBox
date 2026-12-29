import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import service.ApkSignerService
import service.CommandRunner
import service.ConfigRepository
import service.FixedChannelRepository
import service.ReinforcementService
import service.SignHistoryRepository
import service.TraySettingsRepository
import service.VasDollyService

/**
 * 应用级依赖注册入口。
 *
 * 当前只注册桌面端主流程需要的配置仓库、命令执行器、业务服务和主 ViewModel。
 */
val appModule = module {
    single { ConfigRepository() }
    single { FixedChannelRepository() }
    single { SignHistoryRepository() }
    singleOf(::CommandRunner)
    single { TraySettingsRepository() }
    singleOf(::ReinforcementService)
    singleOf(::ApkSignerService)
    singleOf(::VasDollyService)
    viewModelOf(::UiViewModel)
}
