package com.jan.quicktra.fake

import com.jan.quicktra.domain.model.AppConfig
import com.jan.quicktra.domain.repository.ConfigRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeConfigRepository : ConfigRepository {

    override val config = MutableStateFlow(AppConfig())

    /** What the next [refresh] loads. */
    var remote = AppConfig()

    override suspend fun refresh(): Result<Unit> {
        config.value = remote
        return Result.success(Unit)
    }
}
