<#
.SYNOPSIS
  Kiểm bản AGVN Player đang đăng đúng như một điện thoại làm: đọc tệp phiên bản, tải APK mà tệp đó chỉ, so dung lượng,
  SHA-256, khoá ký, tên gói và mã phiên bản trong APK. Chỉ đọc, không đổi gì trên GitHub.

.DESCRIPTION
  dang-ban-cap-nhat.ps1 và rut-ban.ps1 tự chạy script này khi xong việc. Chạy riêng lúc nào cũng được: không kể gì thì
  kiểm bản cho mọi máy, thêm -BanThu thì kiểm bản thử. Có mục HỎNG thì mã trả về là 1.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\kiem-ban-dang.ps1
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\kiem-ban-dang.ps1 -BanThu
#>
param(
    [switch]$BanThu,
    [string]$SoVoi,   # tệp agvn-update.txt vừa đăng: trang Releases phải cho ra đúng tệp này
    [switch]$KhongTaiApk,   # chỉ đọc tệp phiên bản, khi APK không đổi (doi-ti-le.ps1)
    [string]$MayChu   # thư mục đóng vai trang Releases khi diễn tập
)
$ErrorActionPreference = "Continue"
. "$PSScriptRoot\ham-chung.ps1"

$failed = $false
# One line of the result: what is wrong, or when nothing is, what is right
function Show-Result($wrong, $right) {
    if (-not $wrong) { Write-Host "ĐẠT   $right" -ForegroundColor Green; return }
    Write-Host "HỎNG  $wrong" -ForegroundColor Red
    $script:failed = $true
}

$channel = $(if ($BanThu) { "download/ban-thu" } else { "latest/download" })
$box = Join-Path ([IO.Path]::GetTempPath()) "agvn-kiem-$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory $box -ErrorAction Stop | Out-Null
try {
    # Right after a change the page may name the version before it for a while: asked again for about five minutes
    $file = "$box\agvn-update.txt"
    foreach ($wait in 0, 5, 10, 15, 30, 60, 60, 60, 60) {
        if ($wait) { Write-Host "Trang Releases chưa đổi ($wrong). Đợi $wait giây rồi đọc lại..."; Start-Sleep $wait }
        $wrong = Get-Public "$channel/agvn-update.txt" $file
        $version = $(if (-not $wrong) { ConvertTo-Version ([IO.File]::ReadAllText($file)) })
        if (-not $wrong -and $SoVoi -and (Get-FileHash $file).Hash -ne (Get-FileHash $SoVoi).Hash) {
            $wrong = "nó đang cho ra bản $($version.Name), không phải tệp vừa đăng"
        }
        if (-not $wrong -or -not $SoVoi -or $MayChu) { break }
    }
    # a phone takes for a test build only an APK of the test release (AgvnUpdateInfo.isBeta)
    $offered = -not $wrong -and $version.Ok -and
        (-not $BanThu -or $version.Apk.StartsWith("$Releases/download/ban-thu/"))
    if ($wrong) { Show-Result "tệp phiên bản trên trang Releases: $wrong" }
    elseif (-not $offered) { Show-Result "tệp phiên bản không chỉ tới bản nào mà điện thoại nhận" }
    else {
        $told = "$(if ($version.Share -lt 100) { ", app tự báo cho $($version.Share)% số máy" })" +
            "$(if ($version.Bad) { ", ghi là bản lỗi: $($version.Bad -join ', ')" })"
        Show-Result "" "điện thoại đọc được: bản $($version.Name), mã $($version.Code)$told"
        if ($KhongTaiApk) { exit 0 }
        Write-Host "Tải APK như điện thoại ($([math]::Round($version.Size / 1MB)) MB)..."
        $apk = "$box\AGVN-Player.apk"
        foreach ($try in 1..3) {
            $wrong = Get-Public $version.Apk.Substring("$Releases/".Length) $apk
            if (-not $wrong) { break }
        }
        if ($wrong) { Show-Result "không tải được $($version.Apk): $wrong" }
        else {
            if ((Get-Item $apk).Length -ne $version.Size -or
                (Get-FileHash $apk -Algorithm SHA256).Hash -ne $version.Sha256) {
                $wrong = "APK tải về khác dung lượng hoặc SHA-256 ghi trong tệp phiên bản"
            }
            Show-Result $wrong "APK tải về đúng dung lượng và SHA-256 ghi trong tệp phiên bản"
            Show-Result (Test-Apk $apk $version.Code $version.Name) "APK ký đúng khoá, đúng tên gói và mã phiên bản"
        }
        # A phone that cannot use its patch downloads the whole APK: worth a word, no reason to take the version back
        foreach ($patch in $version.Patches) {
            $path = $version.Apk.Substring("$Releases/".Length) -replace '[^/]+$', "ban-va-tu-ma-$($patch.From).bin"
            foreach ($try in 1..3) {
                $wrong = Get-Public $path "$box\ban-va.bin"
                if (-not $wrong) { break }
            }
            if (-not $wrong -and (Get-FileHash "$box\ban-va.bin").Hash -ne $patch.Sha256) { $wrong = "tệp khác SHA-256 đã ghi" }
            if ($wrong) {
                Write-Host "Nhắc: tệp vá cho máy ở mã $($patch.From) hỏng, máy đó sẽ tải trọn gói: $wrong" -ForegroundColor Yellow
            } else { Show-Result "" "máy ở mã $($patch.From) chỉ phải tải $([math]::Ceiling($patch.Size / 1e6)) MB" }
        }
        if (-not $BanThu) {
            $link = "link tải chung cho người chơi"
            $same = (Get-PublicSize "latest/download/AGVN-Player.apk") -eq $version.Size
            Show-Result $(if (-not $same) { "$link không ra bản này" }) "$link ra đúng bản này"
        }
    }
} finally { Remove-Item $box -Recurse -Force }
if ($failed) { exit 1 }
exit 0
