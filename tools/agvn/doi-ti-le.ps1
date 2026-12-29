<#
.SYNOPSIS
  Đổi tỉ lệ số máy được app tự báo có bản mới, của bản AGVN Player đang đăng cho mọi máy. Bản đăng với -TiLe 20 mà một
  hai ngày không ai báo lỗi thì đổi lên 100.

.DESCRIPTION
  Script chỉ sửa dòng share= trong agvn-update.txt của bản đó, APK giữ nguyên. Mỗi máy tự bốc một số và giữ số đó, nên
  tăng tỉ lệ thì máy đã được báo vẫn được báo. Ai tự bấm "Kiểm tra cập nhật" thì tỉ lệ nào cũng thấy bản mới.

  Bản bị lỗi thì đừng hạ tỉ lệ, hãy rút nó: rut-ban.ps1. -DryRun chỉ nói sẽ làm gì.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\doi-ti-le.ps1 -Ban 0.1.149 -TiLe 100
#>
param(
    [Parameter(Mandatory = $true)][string]$Ban,   # tên bản đang đăng, gõ đủ để khỏi đổi nhầm bản khác
    [Parameter(Mandatory = $true)][int]$TiLe,   # từ 0 tới 100
    [switch]$DryRun,
    [string]$MayChu   # thư mục đóng vai trang Releases khi diễn tập
)
$ErrorActionPreference = "Continue"
. "$PSScriptRoot\ham-chung.ps1"

if ($TiLe -lt 0 -or $TiLe -gt 100) { Stop-With "-TiLe là một số từ 0 tới 100." }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Stop-With "Chưa có GitHub CLI: winget install GitHub.cli" }
cmd /c "gh auth status >nul 2>&1"
if ($LASTEXITCODE -ne 0) { Stop-With "GitHub CLI chưa đăng nhập: gh auth login" }

# gh takes the old file off GitHub before it brings the new one: when that breaks off, the page has none. So the new one
# stays in this folder, and the next run goes on from it
$out = "$Source\build\doi-ti-le"
New-Item -ItemType Directory -Force $out -ErrorAction Stop | Out-Null
$file = "$out\agvn-update.txt"
$old = "$out\dang-dang.txt"
$wrong = Get-Public "latest/download/agvn-update.txt" $old
if ($wrong -and (Test-Path $file)) { $old = $file }
elseif ($wrong) { Stop-With "Không đọc được bản đang đăng trên GitHub ($wrong). Kiểm tra mạng rồi chạy lại." }
$text = [IO.File]::ReadAllText($old)
$version = ConvertTo-Version $text
if (-not $version.Ok -or $version.Name -cne $Ban) {
    Stop-With "Bản đang đăng là $($version.Name), không phải ${Ban}: chưa đổi gì."
}
Write-Host "Bản $Ban (mã $($version.Code)): app tự báo cho $($version.Share)% số máy, đổi thành $TiLe%."
if ($DryRun) { Write-Host "Chạy thử (-DryRun): chưa đổi gì trên GitHub."; exit 0 }

$lines = @($text -split "`r?`n" | Where-Object { $_ -and $_ -notmatch '^\s*share\s*=' })
if ($TiLe -lt 100) { $lines += "share=$TiLe" }
[IO.File]::WriteAllLines($file, [string[]]$lines, (New-Object Text.UTF8Encoding($false)))
gh release upload "v$Ban" $file --repo $Repo --clobber
if ($LASTEXITCODE -ne 0) {
    Stop-With ("GitHub chưa nhận tệp phiên bản mới, mà tệp cũ có thể đã bị gỡ: khi đó chưa máy nào thấy bản $Ban. " +
        "Chạy lại lệnh này ngay.")
}
& "$PSScriptRoot\kiem-ban-dang.ps1" -SoVoi $file -KhongTaiApk -MayChu $MayChu
if ($LASTEXITCODE -ne 0) {
    Stop-With "Đã đổi trên GitHub, nhưng đọc lại còn hỏng (xem ở trên). Vài phút nữa chạy lại lệnh này."
}
Write-Host "Xong: app tự báo bản $Ban cho $TiLe% số máy, trong vòng một ngày." -ForegroundColor Green
exit 0
