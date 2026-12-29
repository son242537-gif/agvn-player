<#
.SYNOPSIS
  Dựng, ký và đăng một bản AGVN Player lên GitHub Releases. Điện thoại nhận bản đó ở
  "Cài đặt > Cập nhật ứng dụng > Kiểm tra cập nhật" (và tự kiểm tra mỗi ngày).

.DESCRIPTION
  Chạy trong C:\AGVN\ap (PowerShell). Cần: Git, khoá ký (keystore.properties) và GitHub CLI đã đăng nhập
  (winget install GitHub.cli, rồi gh auth login một lần). Commit đang dựng phải đã push lên GitHub.

  Hai kênh (quyết định 01/12/2026):
  - Mặc định: bản cho MỌI máy (release v<phiên bản>, GitHub đánh dấu "latest").
  - -BanThu: bản thử. Chỉ máy đã bật "Nhận bản thử" trong Cập nhật ứng dụng mới thấy. Bản thử là MỘT pre-release có
    thẻ cố định "ban-thu", mỗi lần chạy thay bản thử trước; "latest" không bao giờ trỏ tới nó. Trong app bản thử có
    tên <phiên bản>-thu<mã>. Việc lớn nên lên bản thử trước, ổn vài ngày rồi mới phát hành cho mọi máy với mã cao hơn.
  - Phiên bản lấy từ gradle.properties (AGVN_VERSION_CODE, AGVN_VERSION_NAME). Mã phải lớn hơn bản đang đăng,
    vì Android chỉ cài đè bản có mã lớn hơn.
  - Ghi chú lấy từ docs\agvn\release\ghi-chu-phat-hanh-v<phiên bản>.txt, hoặc từ -Notes / -NotesFile. Bản dịch thì ở tệp
    cùng tên thêm mã tiếng trước .txt (.en, .th, .in, .tl, .zh): khách nước đó đọc tiếng của mình, thiếu thì tiếng Anh.

  Script dừng, không đăng gì, khi còn tệp chưa commit, có bài thử hỏng (Java, game web, Python), APK không ký bằng khoá
  ghi trong scripts\agvn\pins.txt, nặng hơn bản đang đăng quá -TangToiDa MB, hoặc Windows Defender báo gì trong APK và
  các gói tải thêm. -DryRun cũng qua đủ các bước này.

  Cùng APK, script đăng các tệp vá: máy đang ở bản thử hay một trong bốn bản gần nhất chỉ tải phần thay đổi. Lần đầu nó tải
  APK của các bản đó về để so, mỗi bản khoảng 600 MB, rồi giữ lại trong app\agvn-downloads\ban-cu.

  Đăng xong, script tải lại bản đó như một điện thoại để kiểm (kiem-ban-dang.ps1). Bản lỗi thì rút: rut-ban.ps1.

  Ra bản từng đợt: thêm -TiLe 20 thì app chỉ tự báo bản này cho 20% số máy. Một hai ngày sau không ai báo lỗi thì báo
  cho mọi máy bằng doi-ti-le.ps1. Ai tự bấm "Kiểm tra cập nhật" vẫn thấy bản mới ngay. Máy đang ở một bản đã rút, hoặc
  bản kể ở -BanLoi, thì được báo ngay, không phải chờ tới lượt.

  Windows mặc định không cho chạy file .ps1, nên gọi qua "powershell -ExecutionPolicy Bypass -File" (chỉ cho lần chạy đó).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -DryRun
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -BanThu
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -TiLe 20
#>
param(
    [string]$Notes = "",
    [string]$NotesFile,
    [string]$Keystore = "C:\AGVN\Keys\keystore.properties",
    [switch]$BanThu,
    [switch]$DryRun,
    [int]$TiLe = 100,   # bao nhiêu phần trăm số máy được app tự báo có bản này (máy nhận bản thử thì luôn được báo)
    [string]$BanLoi,   # tên bản biết là lỗi mà chưa rút, ví dụ 0.1.149; nhiều tên thì cách nhau bằng dấu phẩy
    [int]$TangToiDa = 15,
    [string]$ChoQuaQuet,   # tên cảnh báo virus đã kiểm và chắc là báo nhầm, nhiều tên thì cách nhau bằng dấu ;
    [string]$MayChu   # thư mục đóng vai trang phát hành khi diễn tập (tools\agvn\tests\test_dang_ban.py)
)
# Errors are checked one by one: with "Stop", Windows PowerShell 5.1 turns any stderr line of git/gh into a failure
$ErrorActionPreference = "Continue"
. "$PSScriptRoot\ham-chung.ps1"
. "$PSScriptRoot\ban-va.ps1"

if (-not (Test-Path gradlew.bat)) { Stop-With "Hãy chạy script trong thư mục mã nguồn (C:\AGVN\ap)." }
if ($TiLe -lt 0 -or $TiLe -gt 100) { Stop-With "-TiLe là một số từ 0 tới 100." }
$bad = @($BanLoi -split '[\s,;]+' | Where-Object { $_ })
if ($bad -notmatch '^\d+\.\d+\.\d+(-thu\d+)?$') {
    Stop-With "-BanLoi ghi tên bản đúng như trong app, ví dụ 0.1.149 hoặc 0.1.150-thu165."
}
# The packages no APK holds that this build offers (AgvnParts.TAG): a newer one that is turned on, named after its switch in
# AgvnNewParts, one that has its size in AgvnParts (0: not published, and the app does not offer it), and an engine or a
# sound bank that has its size in a class of its own (AgvnOnsGame, AgvnMidiSound...)
$offered = @(foreach ($place in @("AgvnNewParts", 'static final boolean \w+ = true; // (\S+)'),
        @("AgvnParts", 'new Part\("[^"]+", "(?:[^"]*/)?([^"/]+)",\s*[1-9][\d_]*L?,')) {
    $java = Get-Content -Encoding UTF8 -Raw "app\src\main\java\com\winlator\cmod\agvn\$($place[0]).java" -ErrorAction SilentlyContinue
    if (-not $java) { Stop-With "Không đọc được $($place[0]).java, nên không biết bản này mời người chơi tải những gói nào." }
    [regex]::Matches($java, $place[1]) | ForEach-Object { $_.Groups[1].Value }
}) + @(foreach ($java in Get-ChildItem app\src\main\java\com\winlator\cmod\agvn\Agvn*.java -Exclude AgvnNewParts.java) {
    foreach ($m in [regex]::Matches((Get-Content -Encoding UTF8 -Raw $java.FullName), 'new AgvnParts\.Part\([^;]*?"(?:[^"/;]*/)?([^"/; ]+\.\w+)",\s*[1-9][\d_]*L?,')) { $m.Groups[1].Value }
})
# Without git the checks below would fail silently and the release would have no commit to point at
if (-not (Get-Command git -ErrorAction SilentlyContinue)) { Stop-With "PowerShell này không thấy Git: winget install --id Git.Git -e, rồi mở PowerShell mới." }
if (-not $DryRun) {
    if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Stop-With "Chưa có GitHub CLI: winget install GitHub.cli" }
    cmd /c "gh auth status >nul 2>&1"
    if ($LASTEXITCODE -ne 0) { Stop-With "GitHub CLI chưa đăng nhập: gh auth login" }
}

$commit = "$(git rev-parse HEAD)".Trim()
if ($LASTEXITCODE -ne 0 -or $commit -notmatch '^[0-9a-f]{40}$') { Stop-With "Không đọc được commit đang dựng (git rev-parse HEAD)." }
if (-not $DryRun -and -not (git branch -r --contains $commit)) { Stop-With "Commit $commit chưa được push lên GitHub." }
# The APK must be what the release's commit holds: a changed file anywhere stops here, and so does a new one under app/,
# which is built in too. New files elsewhere (notes, logs) never get into the APK
$dirty = @(git status --porcelain | Where-Object { $_ -notmatch '^\?\? (?!"?app/)' })
if ($dirty) { Stop-With "Còn tệp chưa commit, bản dựng sẽ khác mã trên GitHub:`n$(($dirty | Select-Object -First 15) -join "`n")`nCommit chúng, hoặc cất đi (git stash -u) nếu không phiên nào đang làm dở, rồi chạy lại." }
# A new version is prepared on GitHub by a cloud session: a checkout that has not pulled it would build the old one
if (-not $DryRun) {
    cmd /c "git fetch --quiet origin >nul 2>&1"
    $behind = "$(git rev-list --count 'HEAD..@{u}' 2>$null)".Trim()
    $upstream = "$(git rev-parse --abbrev-ref '@{u}' 2>$null)".Trim()
    if ($behind -match '^\d+$' -and [int]$behind -gt 0) {
        Stop-With "Máy này còn thiếu $behind commit đã có trên GitHub ($upstream). Chạy: git pull, rồi chạy lại script."
    }
}

# Version: the one in gradle.properties, so a build made with gradlew by hand has the same code and installs over it
$props = Get-Content gradle.properties
$code = [int](($props | Select-String '^AGVN_VERSION_CODE=(\d+)').Matches[0].Groups[1].Value)
$name = ($props | Select-String '^AGVN_VERSION_NAME=(.+)$').Matches[0].Groups[1].Value.Trim()
if ($name -notmatch '^\d+\.\d+\.\d+$') { Stop-With "AGVN_VERSION_NAME trong gradle.properties phải có dạng 0.1.3." }
$tag = "v$name"
$buildName = $name
$title = "AGVN Player $name"
# -BanThu: one pre-release with the fixed tag "ban-thu" (AgvnUpdateInfo.BETA_TAG), which "latest" never names
if ($BanThu) { $tag = "ban-thu"; $buildName = "$name-thu$code"; $title = "AGVN Player $name (bản thử, mã $code)" }
$last = Read-Version "latest/download/agvn-update.txt"
if (-not $last -and -not $DryRun) { Stop-With "Không đọc được bản đang đăng trên GitHub, nên không biết mã và dung lượng của nó. Kiểm tra mạng rồi chạy lại." }
# newer than the test build too, and than a version taken back (rut-ban.ps1), all of them pre-releases: a phone on one
# moves on only to a higher code
$others = "ban-thu"
if (-not $DryRun) {
    $others = gh release list --repo $Repo --json tagName,isPrerelease --jq '.[] | select(.isPrerelease) | .tagName'
    if ($LASTEXITCODE -ne 0) { Stop-With "Không đọc được danh sách bản trên GitHub, nên không biết mã của bản thử. Kiểm tra mạng rồi chạy lại." }
}
$before = $last   # the APK the new one's size is compared with: a test build taken back names none
# Bad versions, for the phones that are still on one: those the last file named, and all that were taken back
$bad += @($last.Bad) + @($others | Where-Object { $_ -match '^v\d' } | ForEach-Object { $_.Substring(1) })
foreach ($other in @($others | ForEach-Object { Read-Version "download/$_/agvn-update.txt" })) {
    $bad += $(if ($other.Ok) { $other.Bad } else { $other.Name })
    if ($last -and $other.Code -gt $last.Code) { $last = $other }
    if ($before -and $other.Ok -and $other.Code -gt $before.Code) { $before = $other }
}
if (-not $DryRun) {
    if ($code -le $last.Code) {
        Stop-With "Bản $name (mã $code) không mới hơn bản đang đăng (mã $($last.Code)). Bản mới đã chuẩn bị trên GitHub thì: git fetch origin, git checkout <nhánh của bản đó>, git pull. Nếu chưa có: tăng AGVN_VERSION_CODE và AGVN_VERSION_NAME trong gradle.properties."
    }
    cmd /c "gh release view $tag --repo $Repo >nul 2>&1"
    if ($LASTEXITCODE -eq 0 -and -not $BanThu) {
        # a run that stopped after "gh release create --draft" leaves a draft: phones never see one
        $draft = "$(gh release view $tag --repo $Repo --json isDraft --jq .isDraft 2>$null)".Trim()
        if ($draft -eq "true") {
            Stop-With "Có bản nháp $tag còn sót từ lần chạy trước (chưa công bố, điện thoại không thấy). Xoá nó rồi chạy lại script: gh release delete $tag --repo $Repo --yes"
        }
        Stop-With "Release $tag đã có trên GitHub. Cần tăng phiên bản trong gradle.properties."
    }
    # Proton 11 is never in the APK: the app downloads it from the thanh-phan-1 release when a game needs it
    # (AgvnWine11.ASSET). A build that offers it to players must find it there: see docs/agvn/proton-11.md
    $parts = "$(gh release view thanh-phan-1 --repo $Repo --json assets 2>$null)"
    # So does every other package that is in no APK
    foreach ($part in $offered) {
        if ($parts -notmatch [regex]::Escape($part)) {
            Stop-With "Release thanh-phan-1 chưa có tệp $part, mà bản này mời người chơi tải nó (AgvnNewParts.java, AgvnParts.java, hay lớp của engine đó). Cách đưa lên: docs\agvn\thanh-phan-tai-khi-can.md. Xong thì chạy lại script."
        }
    }
    if ($parts -notmatch 'proton-11\.0-3-arm64ec\.wcp') {
        Stop-With "Release thanh-phan-1 chưa có tệp proton-11.0-3-arm64ec.wcp, mà bản này mời người chơi tải Proton 11 từ đó. Làm theo mục Việc anh Sơn cần làm trong docs\agvn\proton-11.md, rồi chạy lại script."
    }
    # AGVN_OPTIONAL_PARTS=download leaves these four out of the APK as well (app/build.gradle): the app downloads them
    # from the same release (AgvnParts.PROTON10, MONO, MUSIC, PREFIX_X86_64)
    if ($props | Select-String '^AGVN_OPTIONAL_PARTS=download\s*$') {
        foreach ($part in @('proton-10.0-4-arm64ec.wcp', 'wine-mono-9.3.1-x86.tar.xz', 'default_music.mp3',
                'proton-9.0-x86_64_container_pattern.tzst')) {
            if ($parts -notmatch [regex]::Escape($part)) {
                Stop-With "Release thanh-phan-1 chưa có tệp $part, mà bản này không gói sẵn nó trong APK (AGVN_OPTIONAL_PARTS=download). Xem docs\agvn\thanh-phan-tai-khi-can.md, rồi chạy lại script."
            }
        }
    }
    # Ren'Py 8.6.2, once pins.txt names it, is always such a download (AgvnParts.RENPY86, app/agvn-renpy86.gradle)
    if ((Select-String -Path 'scripts\agvn\pins.txt' -Pattern '^renpy86_part_sha256=' -Quiet) -and $parts -notmatch 'renpy-8\.6\.2-arm64\.zip') {
        Stop-With "Release thanh-phan-1 chưa có tệp renpy-8.6.2-arm64.zip, mà bản này mời người chơi tải Ren'Py 8.6.2 từ đó. Xem mục Ren'Py 8.6.2 trong docs\agvn\engine-rieng.md, rồi chạy lại script."
    }
}
$defaultNotes = "docs\agvn\release\ghi-chu-phat-hanh-v$name.txt"
if ($NotesFile) { $Notes = (Get-Content -Encoding UTF8 -Raw -ErrorAction Stop $NotesFile).Trim() }
elseif (-not $Notes -and (Test-Path $defaultNotes)) { $Notes = (Get-Content -Encoding UTF8 -Raw $defaultNotes).Trim() }
if (-not $Notes) { $Notes = "AGVN Player $name" }
$translated = @(foreach ($lang in "en", "th", "in", "tl", "zh") {   # AgvnUpdateInfo.notesFor
    $file = $defaultNotes -replace '\.txt$', ".$lang.txt"
    if (Test-Path $file) { Get-Content -Encoding UTF8 $file | Where-Object { $_.Trim() } | ForEach-Object { "notes.$lang=$($_.Trim())" } }
    elseif ($lang -eq "en") { Write-Host "Nhắc: chưa có $file, nên khách nước ngoài thấy ghi chú tiếng Việt." -ForegroundColor Yellow }
})
# Gradle runs the Java tests with the build; those of the web games, Ren'Py and the toolkit come first, they are quick
cmd /c "python --version >nul 2>&1"
if ($LASTEXITCODE -ne 0) { Stop-With "Chưa có Python, các bài thử nhẹ cần nó: winget install Python.Python.3.13, rồi mở PowerShell mới." }
Write-Host "Chạy các bài thử nhẹ (khoảng một phút)..." -ForegroundColor Cyan
python "$PSScriptRoot\chay-thu-nhe.py"
if ($LASTEXITCODE -ne 0) { Stop-With "Có bài thử hỏng (xem ở trên): sửa xong mới ra bản được." }
Write-Host "Dựng AGVN Player $buildName (mã $code) cho release $tag..." -ForegroundColor Cyan

$env:AGVN_VERSION_CODE = "$code"
$env:AGVN_VERSION_NAME = $buildName
if (-not $env:AGVN_KEYSTORE_PROPS) { $env:AGVN_KEYSTORE_PROPS = $Keystore }
# downloadWine11: no build brings Proton 11, and the virus scan below needs it on a PC that never had it
& .\gradlew.bat downloadWine11 testReleaseUnitTest assembleRelease --no-daemon "-PagvnRequireReleaseSigning=true"
if ($LASTEXITCODE -ne 0) { Stop-With "Dựng APK thất bại (xem lỗi ở trên)." }

$out = "build\agvn-update"
New-Item -ItemType Directory -Force $out -ErrorAction Stop | Out-Null
# Never rename: the public download link releases/latest/download/AGVN-Player.apk (fixed on 2026-10-01) needs
# this name in every release to give the newest APK
$apkName = "AGVN-Player.apk"
$apk = Join-Path $out $apkName
Copy-Item app\build\outputs\apk\release\app-release.apk $apk -Force -ErrorAction Stop
$hash = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
$size = (Get-Item $apk).Length
$wrong = Test-Apk $apk $code $buildName
if ($wrong) { Stop-With "Không đăng được APK này: $wrong." }
# An APK that grew this much was most likely given something by mistake: a package twice, a library with its debug data
$more = $(if ($before) { [math]::Ceiling(($size - $before.Size) / 1MB) } else { 0 })
if ($more -gt $TangToiDa) { Stop-With "APK nặng hơn bản $($before.Name) đang đăng $more MB, quá mức $TangToiDa MB. Xem trong APK có gì mới. Nếu đúng là cần thì chạy lại, thêm: -TangToiDa $more" }
$patches = @(New-Patches $apk $code $out)
# What players download is scanned before it goes out: the APK, and the packages the app fetches later (thanh-phan-1)
$goods = @($apk) + @($patches | ForEach-Object { $_.File })
$later = @(foreach ($part in $offered) {
    $file = "app\agvn-downloads\$part"
    # made or fetched on this PC before it went up; on another PC it comes from the release, as a phone gets it
    if (-not (Test-Path $file)) {
        New-Item -ItemType Directory -Force app\agvn-downloads | Out-Null
        $wrong = Get-Public "download/thanh-phan-1/$part" "$Source\$file"
        if ($wrong) { Write-Host "Không tải được $part từ release thanh-phan-1: $wrong" -ForegroundColor Yellow }
    }
    $file
})
foreach ($part in $later + @("app\src\main\assets\agvn\proton-10.0-4-arm64ec.wcp", "app\src\main\assets\wine-mono-9.3.1-x86.tar.xz",
    "app\agvn-downloads\proton-11.0-3-arm64ec.wcp", "app\src\main\assets\proton-9.0-x86_64_container_pattern.tzst")) {
    if (Test-Path $part) { $goods += $part }
    else { Stop-With "Không quét virus được gói $(Split-Path $part -Leaf), chưa đăng gì: không có tệp $part. Gói vừa đổi tên hay đổi chỗ thì sửa danh sách gói trong dang-ban-cap-nhat.ps1, rồi chạy lại." }
}
Write-Host "Quét virus $($goods.Count) tệp bằng Windows Defender (khoảng năm phút)..." -ForegroundColor Cyan
$found = @(Find-Virus $goods | Where-Object { $_.Name -notin ($ChoQuaQuet -split ';') })
if ($found) {
    # one line for each threat in each file
    $list = $found | Group-Object { "$($_.Name) $(($_.Place -split '->')[0])" } | ForEach-Object {
        "- $($_.Group[0].Name): $($_.Group[0].Place)$(if ($_.Count -gt 1) { " và $($_.Count - 1) chỗ nữa trong tệp đó" })" }
    $names = @($found.Name | Select-Object -Unique) -join ';'
    Stop-With "Quét virus không qua, chưa đăng gì:`n$($list -join "`n")`nPhải biết rõ vì sao trước đã. Đã kiểm cách khác và chắc là không sao thì mới chạy lại, thêm: -ChoQuaQuet `"$names`""
}
$lines = @("# AGVN Player: thông tin bản cập nhật cho mục Cập nhật ứng dụng", "versionCode=$code", "versionName=$buildName",
    "apk=$Releases/download/$tag/$apkName", "size=$size", "sha256=$hash")
if ($TiLe -lt 100) { $lines += "share=$TiLe" }
$bad = @($bad | Where-Object { $_ } | Select-Object -Unique)
if ($bad) { $lines += "bad=$($bad -join ',')" }
$lines += @($patches | ForEach-Object { $_.Line })
foreach ($line in ($Notes -split "`r?`n")) { if ($line.Trim()) { $lines += "notes=$($line.Trim())" } }
$lines += $translated
$manifest = Join-Path $out "agvn-update.txt"
$notesFile = Join-Path $out "ghi-chu.txt"
$utf8 = New-Object Text.UTF8Encoding($false)
[IO.File]::WriteAllLines((Resolve-Path $out).Path + "\agvn-update.txt", [string[]]$lines, $utf8)
[IO.File]::WriteAllText((Resolve-Path $out).Path + "\ghi-chu.txt", $Notes, $utf8)
$compared = $(if ($before) { "$($more.ToString('+0;-0;0')) MB so với bản $($before.Name) đang đăng" } else { "không đọc được bản đang đăng để so" })
Write-Host "APK: $apk ($([math]::Round($size / 1MB)) MB, $compared)"
# Players tell a download that broke off by the size the guide and the download page name: a wrong one misleads them
$guide = "docs\agvn\release\HUONG-DAN-CAI-AGVN-PLAYER.txt"
if ((Test-Path $guide) -and (Get-Content -Encoding UTF8 -Raw $guide) -match 'khoảng (\d+) MB \(có máy ghi' -and
    [math]::Abs($size / 1e6 - [int]$Matches[1]) -gt 20) {
    Write-Host ("Nhắc: hướng dẫn cài và trang tải ghi khoảng $($Matches[1]) MB, còn APK này nặng khoảng " +
        "$([math]::Round($size / 1e6)) MB (có máy ghi $([math]::Round($size / 1MB)) MB). Đúng lúc đăng bản chính " +
        "(bản thử thì chưa) hãy sửa ở $guide, ở mục 'Link tải cho người chơi' trong " +
        "docs\agvn\cap-nhat-ung-dung.md, và trên agvn.io.") -ForegroundColor Yellow
}
if ($DryRun) {
    # The check that follows a release, rehearsed on a folder laid out like the releases page
    $stand = Join-Path (Resolve-Path $out).Path "trang-thu"
    foreach ($folder in "$stand\latest\download", "$stand\download\$tag") {
        New-Item -ItemType Directory -Force $folder | Out-Null
        Copy-Item (@($apk, $manifest) + @($patches | ForEach-Object { $_.File })) $folder -Force
    }
    & "$PSScriptRoot\kiem-ban-dang.ps1" -BanThu:$BanThu -SoVoi $manifest -MayChu $stand
    $checked = $LASTEXITCODE
    Remove-Item $stand -Recurse -Force
    if ($checked -ne 0) { Stop-With "Diễn tập kiểm bản sau khi đăng: có mục hỏng (xem ở trên)." }
    Write-Host "Chạy thử (-DryRun): không đăng lên GitHub."
    exit 0
}

# A draft first, published once all files are in: phones never see agvn-update.txt pointing to a missing APK
$files = @($apk, $manifest) + @($patches | ForEach-Object { $_.File })
if ($BanThu) {
    # the test build before this one goes, with its tag: the tag is made again on the commit built now
    cmd /c "gh release delete $tag --repo $Repo --yes --cleanup-tag >nul 2>&1"
    gh release create $tag $files --repo $Repo --target $commit --title $title --notes-file $notesFile --draft --prerelease
} else {
    gh release create $tag $files --repo $Repo --target $commit --title $title --notes-file $notesFile --draft
}
if ($LASTEXITCODE -ne 0) {
    # the upload broke off: the draft this run made goes, so that the next run starts clean
    $draft = "$(gh release view $tag --repo $Repo --json isDraft --jq .isDraft 2>$null)".Trim()
    if ($draft -eq "true") { cmd /c "gh release delete $tag --repo $Repo --yes >nul 2>&1" }
    Stop-With "Không tạo được release $tag (mạng chập chờn khi tải APK lên?). Chạy lại script."
}
# A pre-release is never "latest": phones without "Nhận bản thử" go on reading the release before it
# GitHub may not find a draft it has just made ("release not found", 0.1.127, 10/12/2026): asked again, a few times
foreach ($try in 1..5) {
    if ($BanThu) { gh release edit $tag --repo $Repo --draft=false --prerelease } else { gh release edit $tag --repo $Repo --draft=false --latest }
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep -Seconds 6
}
if ($LASTEXITCODE -ne 0) { Stop-With "Đã tải lên nhưng chưa công bố được release ${tag}: mở trang Releases trên GitHub và bấm Publish." }
Save-OldApk $apk $code $patches
& "$PSScriptRoot\kiem-ban-dang.ps1" -BanThu:$BanThu -SoVoi $manifest -MayChu $MayChu
if ($LASTEXITCODE -ne 0) {
    Stop-With "Bản $buildName ĐÃ ĐĂNG, nhưng tải lại để kiểm thì hỏng (xem ở trên). Nghi do mạng thì kiểm lần nữa: kiem-ban-dang.ps1$(if ($BanThu) { ' -BanThu' }). Hỏng thật thì rút nó ngay: powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban $buildName"
}
if ($BanThu) {
    Write-Host "Xong: bản thử $buildName đã đăng. Chỉ máy đã bật 'Nhận bản thử' (Cài đặt > Cập nhật ứng dụng) mới thấy." -ForegroundColor Green
} else {
    Write-Host "Xong: AGVN Player $name đã đăng. Trên điện thoại: Cài đặt > Cập nhật ứng dụng > Kiểm tra cập nhật." -ForegroundColor Green
    if ($TiLe -lt 100) {
        Write-Host ("App chỉ tự báo bản này cho $TiLe% số máy. Một hai ngày nữa xem nhật ký khách gửi, không ai báo " +
            "lỗi thì báo cho mọi máy: powershell -ExecutionPolicy Bypass -File .\tools\agvn\doi-ti-le.ps1 -Ban $name " +
            "-TiLe 100") -ForegroundColor Yellow
    }
}
Write-Host "Muốn cài bằng cáp thì dùng đúng APK này: adb install -r $apk"
# The version to go back to gets old unnoticed: said here once the last one chosen is more than a month old
$kept = "$(git for-each-ref --sort=-creatordate --count=1 --format='%(creatordate:unix) %(refname:lstrip=3)' 'refs/remotes/origin/agvn/backup-*')"
if ($kept -match '^(\d+) (.+)$') {
    $days = [math]::Floor(([DateTimeOffset]::UtcNow.ToUnixTimeSeconds() - [long]$Matches[1]) / 86400)
    if ($days -gt 31) {
        Write-Host ("Nhắc: bản dự phòng $($Matches[2]) đã cũ $days ngày. Bản nào chạy ổn vài ngày, không ai báo lỗi nặng, " +
            "thì lấy làm bản dự phòng mới: mục 'Quay về bản cũ khi bản mới lỗi' trong " +
            "docs\agvn\cap-nhat-ung-dung.md.") -ForegroundColor Yellow
    }
}
