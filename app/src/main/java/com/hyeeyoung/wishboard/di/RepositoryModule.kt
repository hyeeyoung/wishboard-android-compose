package com.hyeeyoung.wishboard.di

import com.hyeeyoung.wishboard.data.remote.repository.AuthRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.FolderRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.ItemRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.EventRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.NotiRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.SystemRepositoryImpl
import com.hyeeyoung.wishboard.data.remote.repository.UserRepositoryImpl
import com.hyeeyoung.wishboard.domain.repository.AuthRepository
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import com.hyeeyoung.wishboard.domain.repository.ItemRepository
import com.hyeeyoung.wishboard.domain.repository.EventRepository
import com.hyeeyoung.wishboard.domain.repository.NotiRepository
import com.hyeeyoung.wishboard.domain.repository.SystemRepository
import com.hyeeyoung.wishboard.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindSignRepository(repositoryImpl: AuthRepositoryImpl): AuthRepository

    @Binds
    @ViewModelScoped
    abstract fun bindItemRepository(repositoryImpl: ItemRepositoryImpl): ItemRepository

    // 폴더 상세의 총 개수·가격 합계를 목록 조회와 같은 인스턴스에서 읽어야 하므로 ViewModel 단위로 공유한다.
    @Binds
    @ViewModelScoped
    abstract fun bindFolderRepository(repositoryImpl: FolderRepositoryImpl): FolderRepository

    @Binds
    abstract fun bindNotiRepository(repositoryImpl: NotiRepositoryImpl): NotiRepository

    @Binds
    abstract fun bindEventRepository(repositoryImpl: EventRepositoryImpl): EventRepository

    @Binds
    abstract fun bindUserRepository(repositoryImpl: UserRepositoryImpl): UserRepository

    @Binds
    abstract fun bindSystemRepository(repositoryImpl: SystemRepositoryImpl): SystemRepository
}
