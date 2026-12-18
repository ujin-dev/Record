# backup 기능 구현 보고서

**대상 브랜치:** `backup` (`main` 대비 6개 커밋, 51개 파일, +1766 / −77)

| 커밋 | 내용 |
|---|---|
| `f7b0c96` | (준비) DB에 이미지 전체 경로 대신 파일 이름만 저장 |
| `0ac659d` | (준비) debug 빌드의 destructive migration fallback 제거 |
| `7e55f25` | 설정 화면, 내보내기·가져오기 추가 |
| `2998b8f` | 작업 중 앱을 종료하면 실패할 수 있다는 안내 문구 추가 |
| `580a0bc` | 백업을 앱 단위 scope에서 실행하고, 백업 중에는 리뷰 쓰기 차단 |
| `d16ab3b` | 내보내기에 실패하면 덜 쓴 백업 파일 삭제 |

---

## 1. 구현 목적

- **데이터 이동과 보관:** 리뷰와 사진 전체를 ZIP 파일 하나로 내보내고, 그 파일로 전체 데이터를 복원합니다. 이를 통해 기기를 옮기거나 재설치한 뒤에도 데이터를 되살릴 수 있습니다.
- **복원 중에도 데이터 보호:** 백업 파일이 잘못되었거나 가져오기에 실패해도 기존 데이터는 그대로 남도록 했습니다. 순서는 "먼저 검증, 임시 폴더에 풀기, 트랜잭션으로 DB 교체, 폴더 교체"입니다.
- **동시성 제어:** 백업이 진행되는 동안 리뷰를 쓰면 DB와 이미지 폴더가 서로 어긋날 수 있습니다. 그래서 백업 중에는 리뷰 작성·수정·삭제를 막습니다.
- **화면과 분리:** 설정 화면을 벗어나도 작업이 취소되지 않고, 다시 들어오면 진행 상태가 보입니다.
- **선행 리팩터링 `f7b0c96`:** 예전에는 DB에 `file:///data/.../images/xxx.jpg` 같은 절대 경로를 저장했습니다. 이 경로는 기기나 설치가 바뀌면 맞지 않습니다. 그래서 파일 이름만 저장하고, 경로는 실행할 때 조합하도록 바꿨습니다. 이 변경이 있어야 백업을 다른 기기로 옮길 수 있습니다.

---

## 2. 변경 대상 파일과 각 파일의 책임

### Domain 계층 (신규)
| 파일 | 책임 |
|---|---|
| `domain/repository/BackupRepository.kt` | 백업 저장소 인터페이스: `backupState`, `exportTo(uri)`, `importFrom(uri)` |
| `domain/model/BackupState.kt` | 앱 전체에서 공유하는 상태: `Idle` / `Exporting` / `Importing` |
| `domain/model/BackupInProgressException.kt` | 백업 중이라 다른 백업이나 리뷰 쓰기를 거절할 때 던지는 예외 |
| `domain/model/InvalidBackupException.kt` | 백업 파일 형식 오류, 지원하지 않는 버전 |
| `domain/usecase/ExportBackupUseCase.kt` | 내보내기를 실행하고, 예외를 `BackupResult`로 바꿈 |
| `domain/usecase/ImportBackupUseCase.kt` | 가져오기를 실행하고, 예외를 `BackupResult`로 바꿈 (`InvalidFile` 포함) |
| `domain/usecase/BackupResult.kt` | `Success` / `InvalidFile` / `AlreadyRunning` / `Failed` |
| `domain/usecase/BackupCoordinator.kt` | `@ApplicationScope`에서 작업을 실행하고, `state`(StateFlow)와 `results`(SharedFlow)를 공개 |

### Data 계층
| 파일 | 구분 | 책임 |
|---|---|---|
| `data/backup/BackupRepositoryImpl.kt` | 신규 | ZIP 쓰기·읽기, staging 폴더에 풀기, DB 교체 트랜잭션, 실패 시 SAF 문서 삭제 |
| `data/backup/BackupLock.kt` | 신규 | `Mutex`와 `StateFlow<BackupState>`. 백업을 한 번에 하나만 실행하고, 리뷰 쓰기와의 배타를 보장 |
| `data/backup/BackupFormat.kt` | 신규 | ZIP 구조 정의(`backup.json`, `images/`), JSON 인코딩·디코딩과 검증 |
| `data/backup/BackupDto.kt` | 신규 | 백업 파일 형식. Room Entity와 분리하고 `version`으로 관리 |
| `data/backup/BackupMapper.kt` | 신규 | `ReviewWithImages`/`ImageEntity`와 `*BackupDto` 사이 변환 |
| `data/storage/ImageStorage.kt` | 수정 | 파일 이름 기반 API(`resolveUri`, `storedFileNameOf`, `imageFile`), `createStagingDirectory`, `replaceImagesWith`, `isValidFileName`(경로 조작 방지) |
| `data/repository/ReviewRepositoryImpl.kt` | 수정 | insert·update·delete를 `backupLock.runReviewWrite`로 감쌈. URI 대신 파일 이름 사용 |
| `data/database/dao/ReviewDao.kt`, `ImageDao.kt` | 수정 | `clear()`, `insertAll()` 추가 |
| `data/database/model/ImageEntity.kt` | 수정 | 컬럼 `uri`를 `file_name`으로 변경 |
| `data/database/mapper/ImageMapper.kt`, `ReviewMapper.kt` | 수정 | `resolveUri` 함수를 주입받아 Uri를 조합 |
| `app/schemas/.../1.json` | 수정 | 스키마 identityHash 변경 |

### DI
| 파일 | 책임 |
|---|---|
| `di/CoroutineScopeModule.kt` (신규) | `@ApplicationScope CoroutineScope(SupervisorJob + Default)` 제공 |
| `di/RepositoryModule.kt` | `BackupRepository`를 `BackupRepositoryImpl`에 바인딩 |
| `di/DatabaseModule.kt` | `fallbackToDestructiveMigration` 제거 |

### Presentation과 Navigation
| 파일 | 책임 |
|---|---|
| `presentation/settings/SettingsRoute.kt` (신규) | SAF 런처(`CreateDocument`, `OpenDocument`) 연결, 이벤트 처리, 스낵바 표시 |
| `presentation/settings/SettingsScreen.kt` (신규) | 백업 섹션 UI, 진행 표시, 가져오기 확인 다이얼로그 |
| `presentation/settings/SettingsViewModel.kt` (신규) | 상태 조합, 기본 파일명 `record_backup_yyMMddHHmm.zip` 생성, 결과를 스낵바 메시지로 변환 |
| `presentation/settings/SettingsUiAction/Event/State.kt` (신규) | UDF 모델 |
| `presentation/calendar/*` | 설정 아이콘과 화면 이동 추가. 백업 중에는 작성 버튼을 비활성화하고 "가져오는 중/내보내는 중" 문구 표시 |
| `presentation/reviewdetail/*` | 백업 중에는 수정·삭제 버튼 비활성화. 가져오기가 끝나면 리뷰를 다시 로드 |
| `reviewdetail/component/TopAppBarIconButton.kt` | `enabled` 파라미터와 disabled 색상 추가 |
| `navigation/RecordRoute.kt`, `RecordNavGraph.kt` | `Settings` 라우트 추가 |
| `res/values/strings.xml` | 문자열 23개 추가 |

### 테스트 (신규)
`BackupFormatTest`, `BackupLockTest`, `BackupMapperTest`, `BackupCoordinatorTest`, `ExportBackupUseCaseTest`, `ImportBackupUseCaseTest`, `FakeBackupRepository`

---

## 3. 호출 관계

실선은 호출, 점선은 Flow 구독입니다.

```mermaid
flowchart TB
    subgraph Presentation
        direction TB
        CalendarScreen["CalendarScreen"]
        CalendarVM["CalendarViewModel"]
        NavGraph["RecordNavGraph"]
        SettingsRoute["SettingsRoute<br/>(SAF CreateDocument / OpenDocument)"]
        SettingsScreen["SettingsScreen"]
        SettingsVM["SettingsViewModel"]
        DetailVM["ReviewDetailViewModel"]
        FormVM["ReviewFormViewModel"]
    end

    subgraph Domain
        direction TB
        Coordinator["BackupCoordinator<br/>(@Singleton, @ApplicationScope)"]
        ExportUC["ExportBackupUseCase"]
        ImportUC["ImportBackupUseCase"]
        BackupRepo[["BackupRepository<br/>(interface)"]]
        SaveUC["SaveReviewUseCase"]
        DeleteUC["DeleteReviewUseCase"]
    end

    subgraph Data
        direction TB
        BackupRepoImpl["BackupRepositoryImpl"]
        ReviewRepoImpl["ReviewRepositoryImpl"]
        Lock["BackupLock<br/>(Mutex + BackupState StateFlow)"]
        Format["BackupFormat<br/>(encode / decode + validate)"]
        Mapper["BackupMapper<br/>(DTO ↔ Entity)"]
        Dao["ReviewDao / ImageDao<br/>(getAll / clear / insertAll)"]
        Storage["ImageStorage<br/>(imageFile / staging / replaceImagesWith)"]
    end

    CalendarScreen -- "SettingsClicked" --> CalendarVM
    CalendarVM -- "NavigateToSettings" --> NavGraph
    NavGraph --> SettingsRoute
    SettingsRoute --> SettingsScreen
    SettingsScreen -- "onAction" --> SettingsVM
    SettingsVM -- "startExport / startImport" --> Coordinator

    Coordinator -- "scope.launch" --> ExportUC
    Coordinator -- "scope.launch" --> ImportUC
    ExportUC -- "exportTo" --> BackupRepo
    ImportUC -- "importFrom" --> BackupRepo
    BackupRepo -. "구현" .- BackupRepoImpl

    BackupRepoImpl -- "runBackup" --> Lock
    BackupRepoImpl --> Format
    BackupRepoImpl --> Mapper
    BackupRepoImpl --> Dao
    BackupRepoImpl --> Storage

    DetailVM -- "deleteReview" --> DeleteUC
    FormVM -- "saveReview" --> SaveUC
    SaveUC -- "insert / updateReview" --> ReviewRepoImpl
    DeleteUC -- "deleteReview" --> ReviewRepoImpl
    ReviewRepoImpl -- "runReviewWrite" --> Lock
    ReviewRepoImpl --> Dao
    ReviewRepoImpl --> Storage

    Lock -. "state" .-> BackupRepoImpl
    BackupRepoImpl -. "backupState" .-> Coordinator
    Coordinator -. "state / results" .-> SettingsVM
    Coordinator -. "state" .-> CalendarVM
    Coordinator -. "state / results(Import)" .-> DetailVM
```

---

## 4. 데이터 흐름

### 4-1. 내보내기

파란 구간은 `mutex.withLock` 안에서 실행됩니다.

```mermaid
sequenceDiagram
    autonumber
    actor User as 사용자
    participant SR as SettingsRoute
    participant VM as SettingsViewModel
    participant Doc as SAF 문서
    participant BC as BackupCoordinator
    participant UC as ExportBackupUseCase
    participant Repo as BackupRepositoryImpl
    participant Lock as BackupLock
    participant Dao as ReviewDao
    participant IS as ImageStorage

    User->>SR: 데이터 내보내기 클릭
    SR->>VM: ExportClicked
    VM->>VM: isProcessing 확인
    VM-->>SR: LaunchExportPicker(record_backup_yyMMddHHmm.zip)
    SR->>Doc: CreateDocument
    Note over Doc: 위치를 고르면 빈 파일이 먼저 생성됨
    Doc-->>SR: uri
    SR->>VM: ExportDestinationSelected(uri)
    VM->>BC: startExport(uri)
    BC->>UC: ApplicationScope에서 launch
    UC->>Repo: exportTo(uri)
    Repo->>Lock: runBackup(Exporting)

    alt 이미 백업 중 (CAS 실패)
        Lock-->>Repo: BackupInProgressException
        Repo->>Doc: deleteDocument(uri)
        UC-->>BC: AlreadyRunning
    else Idle → Exporting
        Note right of Lock: Calendar, Detail, Settings UI 비활성화
        rect rgb(225, 235, 255)
            Note over Lock,IS: mutex.withLock - 진행 중인 리뷰 쓰기가 끝날 때까지 대기 후 진입
            Lock->>Repo: writeBackup(uri)
            Repo->>Dao: getAll()
            Dao-->>Repo: ReviewWithImages 목록
            Repo->>IS: imageFile(fileName).isFile
            Note over Repo: 파일이 없는 이미지는 빼고 BackupDto(version=1) 생성
            Repo->>Doc: openOutputStream(uri), backup.json 엔트리 쓰기
            loop 이미지마다
                Repo->>IS: imageFile(fileName)
                IS-->>Repo: File
                Repo->>Doc: images/fileName 엔트리 쓰기
            end
        end
        Lock->>Lock: finally state = Idle
        alt 성공
            Repo-->>UC: 정상 반환
            UC-->>BC: Success
        else 실패 또는 취소
            Repo->>Doc: deleteDocument(uri) - 실패해도 로그만 남김
            Repo-->>UC: 원래 예외를 다시 던짐
            UC-->>BC: Failed (취소는 다시 던짐)
        end
    end

    BC-->>VM: results.emit(Export, result)
    VM-->>SR: ShowSnackbar
    SR-->>User: 결과 스낵바
```

### 4-2. 가져오기

초록 구간은 검증 단계라서 실패해도 기존 데이터가 바뀌지 않습니다. 주황 구간은 `NonCancellable`이라 취소되어도 끝까지 진행합니다.

```mermaid
sequenceDiagram
    autonumber
    actor User as 사용자
    participant SR as SettingsRoute
    participant VM as SettingsViewModel
    participant Doc as SAF 문서
    participant BC as BackupCoordinator
    participant UC as ImportBackupUseCase
    participant Repo as BackupRepositoryImpl
    participant Lock as BackupLock
    participant Fmt as BackupFormat
    participant DB as AppDatabase / DAO
    participant IS as ImageStorage
    participant DVM as ReviewDetailViewModel

    User->>SR: 데이터 가져오기 클릭
    SR->>VM: ImportClicked
    VM-->>SR: 확인 다이얼로그 표시
    User->>SR: 가져오기 확인
    SR->>VM: ImportConfirmed
    VM-->>SR: LaunchImportPicker
    SR->>Doc: OpenDocument(zip, x-zip-compressed, octet-stream)
    Doc-->>SR: uri
    SR->>VM: ImportSourceSelected(uri)
    VM->>BC: startImport(uri)
    BC->>UC: ApplicationScope에서 launch
    UC->>Repo: importFrom(uri)
    Repo->>Lock: runBackup(Importing)
    Lock->>Lock: state CAS Idle → Importing
    Note over Lock: mutex.withLock 진입
    Lock->>Repo: restoreBackup(uri)
    Repo->>IS: createStagingDirectory()
    IS-->>Repo: filesDir/images_import

    rect rgb(225, 245, 225)
        Note over Repo,IS: 검증 구간 - 실패해도 기존 데이터는 그대로
        Repo->>Doc: openInputStream(uri)
        loop ZIP 엔트리마다
            alt backup.json
                Repo->>Repo: 문자열로 읽기
            else images/ 로 시작
                Repo->>IS: isValidFileName(name)
                Repo->>Repo: staging 폴더에 파일 쓰기
            end
        end
        Repo->>Fmt: decode(json)
        Fmt->>Fmt: validate - 버전, id 중복, ReviewType, 파일명
        Fmt-->>Repo: BackupDto
        Repo->>Repo: prepareStagedImages - 누락 시 예외, 참조 안 된 파일 삭제
    end

    rect rgb(255, 235, 220)
        Note over Repo,IS: NonCancellable 구간 - 취소되어도 끝까지 진행
        Repo->>DB: withTransaction - images/reviews clear 후 insertAll
        Repo->>IS: replaceImagesWith(staging)
        Note right of IS: images → images_old, images_import → images, images_old 삭제
    end

    Repo->>Repo: finally staging 폴더 삭제
    Lock->>Lock: finally state = Idle

    alt 성공
        UC-->>BC: Success
    else InvalidBackupException
        UC-->>BC: InvalidFile
    else BackupInProgressException (CAS 실패 시 위 단계 없이 바로)
        UC-->>BC: AlreadyRunning
    else 그 밖의 예외
        UC-->>BC: Failed
    end

    par 설정 화면
        BC-->>VM: results.emit(Import, result)
        VM-->>User: 결과 스낵바
    and 상세 화면
        BC-->>DVM: results (Import)
        DVM->>DVM: 결과와 상관없이 loadReview()
    end
    Note over DB: Calendar는 Room Flow를 구독하므로 자동으로 갱신됨
```

### 4-3. 백업 중 리뷰 쓰기

파란 구간은 `mutex.withLock` 안에서 실행됩니다. 잠금을 기다리는 동안 백업이 시작되었거나 끝났다면 데이터가 바뀌었을 수 있으므로 거절합니다.

```mermaid
sequenceDiagram
    autonumber
    participant UC as SaveReviewUseCase / DeleteReviewUseCase
    participant Repo as ReviewRepositoryImpl
    participant Lock as BackupLock
    participant DB as AppDatabase / DAO
    participant IS as ImageStorage

    UC->>Repo: insertReview / updateReview / deleteReview
    Repo->>Lock: runReviewWrite(block)
    Lock->>Lock: ensureIdle()

    alt 백업 중 (state != Idle)
        Lock-->>Repo: BackupInProgressException (즉시 거절)
    else Idle
        Lock->>Lock: countBeforeWait = backupCount
        rect rgb(225, 235, 255)
            Note over Lock,IS: mutex.withLock - 백업이 잠금을 쥐고 있으면 대기
            Lock->>Lock: ensureIdle(), backupCount 비교
            alt 대기 중 백업이 시작됐거나 지나감
                Lock-->>Repo: BackupInProgressException
            else 변화 없음
                Lock->>Repo: block() 실행
                Repo->>DB: withTransaction - 리뷰/이미지 쓰기
                Repo->>IS: backupImage / deleteImages
                Repo-->>Lock: 결과
                Lock-->>Repo: 결과 반환
            end
        end
    end

    alt 성공
        Repo-->>UC: 반환
        UC->>UC: ReviewResult.Success
    else 예외
        Repo-->>UC: 예외 전파
        UC->>UC: catch(Exception) → ReviewResult.Error
    end
```

---

## 5. 예외 처리

| 상황 | 발생 위치 | 처리 | 사용자에게 보이는 결과 |
|---|---|---|---|
| 백업 중에 다시 백업 요청 | `BackupLock.runBackup` CAS 실패 | `BackupInProgressException`을 `AlreadyRunning`으로 변환 | "이미 백업 작업이 진행 중입니다." |
| 백업 중 리뷰 쓰기 | `runReviewWrite` | `BackupInProgressException`을 `ReviewResult.Error`로 변환 | 기존 저장/삭제 실패 메시지 (UI에서 대부분 사전 차단) |
| ZIP 손상 | `ZipInputStream` | `ZipException`을 `InvalidBackupException`으로 감쌈 | "올바른 백업 파일이 아닙니다." |
| JSON 형식 오류 | `BackupFormat.decode` | `IllegalArgumentException`(SerializationException 포함)을 `InvalidBackupException`으로 감쌈 | 위와 같음 |
| 버전, 중복 id, 알 수 없는 type, 파일명 문제 | `BackupFormat.validate` | `InvalidBackupException` | 위와 같음 |
| `backup.json` 없음, 이미지 누락 | `readBackup`, `prepareStagedImages` | `InvalidBackupException` | 위와 같음 |
| Zip Slip(`images/../x`) | `ImageStorage.isValidFileName` | 엔트리를 거부 | 위와 같음 |
| 스트림을 열 수 없음, I/O 오류 | `contentResolver` | `IOException`을 `Failed`로 변환 | "…에 실패했습니다." |
| 내보내기 실패 또는 취소 | `exportTo` catch(Throwable) | `DocumentsContract.deleteDocument`로 빈 파일을 지우고 원래 예외를 다시 던짐. 삭제 실패는 로그만 남김 | 실패 메시지 |
| 가져오기 중 취소 | ⑤단계 | `NonCancellable`로 DB 커밋과 폴더 교체를 끝까지 진행 | - |
| 폴더 교체 실패 | `replaceImagesWith` | staging을 옮기지 못하면 `images_old`를 원래대로 되돌린 뒤 `error()` | 실패 메시지 |
| 코루틴 취소 | 각 UseCase | `CancellationException`은 다시 던짐 | - |
| 작업 후 `state` 복구 | `runBackup` finally | 항상 `Idle`로 되돌림 | UI 다시 활성화 |

---

## 6. 기존 코드에 미친 영향

1. **DB 스키마 변경 (주의 필요):** `images.uri`가 `images.file_name`으로 바뀌었는데 DB `version`은 1 그대로이고 Migration이 없습니다. 게다가 `0ac659d`에서 destructive fallback도 제거했습니다. 그래서 **이전 스키마로 설치된 기기에서는 Room identity hash가 맞지 않아 앱이 시작할 때 크래시**합니다. 아직 출시 전이라 재설치로 해결할 수 있다면 괜찮지만, 그렇지 않다면 `version = 2`와 Migration(`uri`에서 파일 이름 추출)이 필요합니다.
2. **`ImageStorage` API 변경:** `backupImage`는 이제 `Uri` 대신 `String`(파일 이름)을 반환합니다. `deleteImages`는 `List<String>`을 받고, `isBackupImage`는 `storedFileNameOf`로 대체되었습니다. 따라서 `ReviewRepositoryImpl`의 insert·update·delete 로직을 모두 고쳤습니다.
3. **Mapper 시그니처 변경:** `toReview(resolveImageUri)`와 `toImageItem(resolveUri)`가 함수를 인자로 받습니다. 이 Mapper를 쓰는 곳은 모두 영향을 받습니다.
4. **ReviewRepository 동작 변경:** 쓰기 연산은 이제 `BackupLock`을 거칩니다. 백업 중이면 예외가 나고, 백업 시작 대기 중에도 거절될 수 있습니다. 백업이 진행되지 않을 때 동작은 이전과 같습니다.
5. **ViewModel 의존성 추가:** `CalendarViewModel`과 `ReviewDetailViewModel`이 `BackupCoordinator`를 주입받습니다. 기존 ViewModel 테스트가 있다면 생성자를 수정해야 합니다.
6. **UI 변경:** 캘린더 상단 바에 설정 아이콘이 생기고, 작성 버튼에 상태별 문구가 붙습니다. 상세 화면 수정·삭제 버튼에 disabled 상태가 추가되었습니다. `TopAppBarIconButton`의 `enabled`는 기본값이 `true`라서 다른 호출부와 호환됩니다.

### 남아 있는 위험 요소 (참고)
- **리뷰 작성·수정 화면(ReviewForm)은 백업 상태를 보지 않습니다.** 작성 화면에 들어간 뒤 백업이 시작되면, 저장할 때 일반 실패 메시지만 나옵니다.
- **가져오기 중 DB 커밋은 성공했는데 `replaceImagesWith`가 실패하면** DB는 새 데이터, 이미지 폴더는 이전 상태로 남아 서로 어긋납니다. 프로세스가 ⑤단계 중간에 종료되는 경우도 마찬가지입니다. 안내 문구로만 대응하고 있습니다.
- **`BackupCoordinator.results`는 replay가 없는 SharedFlow입니다.** 작업이 끝나는 시점에 설정 화면이 열려 있지 않으면 결과 스낵바가 표시되지 않습니다.
