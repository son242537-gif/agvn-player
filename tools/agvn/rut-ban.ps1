<#
.SYNOPSIS
  Rút một bản AGVN Player đang đăng mà bị lỗi, để không máy nào nhận thêm nó. Bản cho mọi máy thì bản liền trước trở lại
  làm bản mới nhất. Bản thử thì máy bật "Nhận bản thử" chỉ còn thấy bản cho mọi máy.

.DESCRIPTION
  Rút chỉ giúp máy CHƯA cập nhật và người tải từ link chung. Máy đã lên bản lỗi thì vẫn ở bản đó: Android không cho cài
  đè bản có mã thấp hơn, phải chờ một bản mới mang mã cao hơn. Xem mục "Quay về bản cũ khi bản mới lỗi" trong
  docs\agvn\cap-nhat-ung-dung.md.

  Không xoá APK nào: bản bị rút vẫn còn trên trang Releases, tên có thêm "(đã rút)". Xong việc, script đọc lại trang như
  một điện thoại (kiem-ban-dang.ps1). -DryRun chỉ nói sẽ làm gì.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban 0.1.149 -DryRun
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban 0.1.149
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban 0.1.149-thu163
#>
param(
    [Parameter(Mandatory = $true)][string]$Ban,   # tên bản đang đăng, gõ đủ để khỏi rút nhầm bản khác
    [switch]$DryRun,
    [string]$MayChu   # thư mục đóng vai trang Releases khi diễn tập
)
$ErrorActionPreference = "Continue"
. "$PSScriptRoot\ham-chung.ps1"

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Stop-With "Chưa có GitHub CLI: winget install GitHub.cli" }
cmd /c "gh auth status >nul 2>&1"
if ($LASTEXITCODE -ne 0) { Stop-With "GitHub CLI chưa đăng nhập: gh auth login" }

$isTest = $Ban -match '-thu\d+$'
$channel = $(if ($isTest) { "download/ban-thu" } else { "latest/download" })
$bad = Read-Version "$channel/agvn-update.txt"
if (-not $bad) { Stop-With "Không đọc được bản đang đăng trên GitHub. Kiểm tra mạng rồi chạy lại." }
if ($bad.Name -cne $Ban) { Stop-With "Bản đang đăng là $($bad.Name), không phải ${Ban}: chưa rút gì." }
if ($isTest -and -not $bad.Ok) { Stop-With "Bản thử $Ban đã rút rồi: không máy nào còn thấy nó." }

$box = Join-Path ([IO.Path]::GetTempPath()) "agvn-rut-$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory $box -ErrorAction Stop | Out-Null
$file = "$box\agvn-update.txt"
try {
    if ($isTest) {
        if ($DryRun) { Write-Host "Chạy thử (-DryRun): sẽ rút bản thử $Ban (mã $($bad.Code)). Chưa đổi gì."; exit 0 }
        # Without an "apk=" line a phone finds no version in the file and goes by the release for every phone. The code
        # stays in it, for dang-ban-cap-nhat.ps1: a phone already on this build moves on only to a higher one. So do the size
        # and SHA-256 of its APK, which stays on the release: the next version's patch for those phones is made from it
        $lines = @("# Bản thử này đã rút", "versionCode=$($bad.Code)", "versionName=$($bad.Name)",
            "size=$($bad.Size)", "sha256=$($bad.Sha256)")
        [IO.File]::WriteAllLines($file, [string[]]$lines, (New-Object Text.UTF8Encoding($false)))
        gh release upload ban-thu $file --repo $Repo --clobber
        if ($LASTEXITCODE -ne 0) { Stop-With "GitHub chưa nhận tệp phiên bản mới của bản thử. Chạy lại lệnh này." }
        gh release edit ban-thu --repo $Repo --title "AGVN Player $Ban (đã rút)"
        $now = Read-Version "$channel/agvn-update.txt"
        if ($now -and $now.Ok) { Stop-With "Trang Releases vẫn còn mời $($now.Name). Vài phút nữa chạy lại lệnh này." }
        Write-Host "Đã rút bản thử ${Ban}: máy bật 'Nhận bản thử' chỉ còn thấy bản cho mọi máy." -ForegroundColor Green
    } else {
        # The version before it: the newest release for every phone with a lower code. A withdrawn one is a pre-release
        $older = $null
        $tags = gh release list --repo $Repo --exclude-drafts --exclude-pre-releases --json tagName --jq '.[].tagName'
        foreach ($tag in @($tags | Where-Object { $_ -match '^v\d+\.\d+\.\d+$' })) {
            $older = Read-Version "download/$tag/agvn-update.txt"
            if ($older -and $older.Ok -and $older.Code -lt $bad.Code) { break }
            $older = $null
        }
        if (-not $older) { Stop-With "Không thấy bản nào cũ hơn $Ban trên trang Releases để đưa về: chưa rút gì." }
        $wrong = Get-Public "download/v$($older.Name)/agvn-update.txt" $file
        if ($wrong -or (Get-PublicSize $older.Apk.Substring("$Releases/".Length)) -ne $older.Size) {
            Stop-With "Bản liền trước ($($older.Name)) không còn đủ tệp trên trang Releases: chưa rút gì."
        }
        Write-Host "Bản cho mọi máy: từ $Ban (mã $($bad.Code)) trở lại $($older.Name) (mã $($older.Code))."
        if ($DryRun) { Write-Host "Chạy thử (-DryRun): chưa đổi gì trên GitHub."; exit 0 }
        gh release edit "v$($older.Name)" --repo $Repo --latest
        if ($LASTEXITCODE -ne 0) { Stop-With "GitHub chưa nhận lệnh, bản $Ban vẫn đang đăng. Chạy lại lệnh này." }
        gh release edit "v$Ban" --repo $Repo --prerelease --title "AGVN Player $Ban (đã rút)"
        if ($LASTEXITCODE -ne 0) { Write-Host "Chưa ghi được chữ (đã rút) vào v$Ban." -ForegroundColor Yellow }
        & "$PSScriptRoot\kiem-ban-dang.ps1" -SoVoi $file -MayChu $MayChu
        if ($LASTEXITCODE -ne 0) { Stop-With "Đã ra lệnh rút, nhưng kiểm lại còn mục hỏng (xem ở trên)." }
        Write-Host "Đã rút ${Ban}: máy chưa cập nhật và link tải chung nhận $($older.Name)." -ForegroundColor Green
        $beta = Read-Version "download/ban-thu/agvn-update.txt"
        if ($beta -and $beta.Ok -and $beta.Code -gt $older.Code) {
            Write-Host ("Máy bật 'Nhận bản thử' vẫn được mời $($beta.Name). Nó cũng có lỗi này thì rút luôn: " +
                "rut-ban.ps1 -Ban $($beta.Name)") -ForegroundColor Yellow
        }
    }
} finally { Remove-Item $box -Recurse -Force }
Write-Host ("Máy nào đã lên $Ban thì vẫn ở bản đó. Muốn thay nó phải đăng bản mới có mã từ $($bad.Code + 1) trở lên: " +
    "mục 'Quay về bản cũ khi bản mới lỗi' trong docs\agvn\cap-nhat-ung-dung.md.") -ForegroundColor Yellow
exit 0
