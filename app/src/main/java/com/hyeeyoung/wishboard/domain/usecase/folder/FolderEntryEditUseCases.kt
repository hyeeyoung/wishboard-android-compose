package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import javax.inject.Inject

/** 폴더 · 컬렉션을 만들고, 이름을 바꾸고, 지우는 화면들이 공통으로 쓰는 유스케이스 묶음 */
class FolderEntryEditUseCases @Inject constructor(
    val postNewFolder: PostNewFolderUseCase,
    val postNewCollection: PostNewCollectionUseCase,
    val putName: PutFolderNameUseCase,
    val delete: DeleteFolderUseCase,
    val getMembership: GetMembershipUseCase,
)
