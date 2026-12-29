# CityVoice – Community Problem Reporting

An Android app (Java, XML layouts, SQLite) for reporting public-area problems and following their
status. It is a local prototype: all data stays on one phone.

## Open and run it

1. In Android Studio choose **File > Open** and select this `CityVoice` folder.
2. Wait for the Gradle sync to finish. The first sync downloads libraries, so it needs internet.
   If Android Studio offers to install Android SDK 35, accept.
3. Start an emulator or connect a phone with Android 8.0 or later, then press **Run**.

## Demo accounts

| Role | Email | Phone | Password |
|---|---|---|---|
| Administrator | admin@cityvoice.local | 0500000001 | Admin@123 |
| Citizen | citizen@cityvoice.local | 0500000002 | Citizen@123 |
| Citizen | neighbour@cityvoice.local | 0500000003 | Citizen@123 |

They are created with six sample reports by `SampleData.java` the first time the app opens.
Administrators use the same login screen; the `role` column decides which interface opens.
Before a real release, remove the `SampleData.insert(...)` call in `DatabaseHelper.onCreate()`.

## Try the whole workflow

1. Log in as the citizen, open **Report**, fill in the form and submit it.
2. Open **Profile > Log out** and log in as the administrator.
3. Open the report, choose a new status, write a response and press **Save update**.
4. Log out and log in as the citizen. The new status, response and notification are there.

## Where every file belongs

In Android Studio's **Android** view, `java` and `res` appear under `app`.

### Project files
| File | Purpose |
|---|---|
| `settings.gradle`, `build.gradle`, `gradle.properties` | Project-wide Gradle setup |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/` | Downloads the right Gradle version |
| `app/build.gradle` | App id, Android versions and libraries |
| `app/src/main/AndroidManifest.xml` | Permissions, screens and the camera file provider |

### Java: `app/src/main/java/com/cityvoice/app/`
| Package | Files |
|---|---|
| `activities` | `SplashActivity`, `LoginActivity`, `RegisterActivity`, `HomeActivity`, `ReportProblemActivity`, `MyReportsActivity`, `ReportDetailsActivity`, `PhotoViewerActivity`, `NotificationsActivity`, `ProfileActivity`, `EditProfileActivity`, `AdminDashboardActivity`, `AdminReportsActivity`, `AdminReportDetailsActivity`; shared code in `BaseActivity` and `CitizenNavActivity` |
| `adapters` | `ReportAdapter`, `HistoryAdapter`, `NotificationAdapter`, `DropdownAdapter` |
| `models` | `User`, `Report`, `ReportHistory`, `Notification`, `ReportStatus`, `ReportCategory`, `ReportFilter` |
| `database` | `DatabaseHelper` (all SQL), `SampleData`, `CityVoiceRepository` (interface), `RepositoryProvider` |
| `utils` | `ImageUtils`, `LocationHelper`, `PasswordUtils`, `ValidationUtils`, `SessionManager`, `ReportUi`, `DateUtils`, `AppExecutors`, `SimpleTextWatcher` |

### Resources: `app/src/main/res/`
| Folder | Contents |
|---|---|
| `layout` | `activity_*.xml` for each screen, `item_*.xml` for list rows, `view_*.xml` for shared parts |
| `menu` | Bottom navigation and toolbar buttons |
| `drawable` | Logo, category icons, navigation icons and shapes |
| `mipmap-anydpi-v26` | Launcher icon |
| `values` | Colors, texts, ids and the theme |
| `xml` | `file_paths.xml`, the folder the camera may write to |

`app/src/main/assets/samples/` holds the illustrations for the sample reports.
`app/src/test/` holds automatic tests. Run them with `gradlew testDebugUnitTest`.

## Database

`CityVoiceDB` has the tables `Users`, `Reports`, `ReportHistory` and `Notifications`, with foreign
keys, unique email and phone, and checks on role, status and category. A report, its history entry
and its notification are always saved together in one transaction. Dates are stored as milliseconds.
Passwords are stored as salted hashes, not as readable text.

## Permissions

* **Camera** is requested when the user presses Camera.
* **Location** is requested when the user presses Use my current location. Approximate is accepted.
* **Gallery** needs no permission. The Android photo picker gives the app only the chosen photo.

Refusing a permission never blocks a report: the gallery and a typed address still work.

## Adding a server later

Screens use only the `CityVoiceRepository` interface. To use a server, write a class that implements
it and return that class from `RepositoryProvider`. Its methods return results directly, so network
calls must run through `AppExecutors.background(...)`, as login and registration already do.
A server must also check passwords and admin rights itself, because a phone cannot be trusted to.
