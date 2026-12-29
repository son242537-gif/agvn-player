# Tệp vá của bản mới cho vài bản gần nhất: máy ở bản đó chỉ tải phần thay đổi, vài MB tới vài chục MB. dang-ban-cap-nhat.ps1
# nạp tệp này sau ham-chung.ps1. Cách làm một tệp vá: ban-va.py. Máy ghép lại thế nào: AgvnUpdatePatch.java.

# The APKs patches are made from, as they were published. Fetched once, 600 MB each; never in the APK or in git
$OldApks = "$Source\app\agvn-downloads\ban-cu"
# Up to this version the app does not know patches and downloads the whole APK whatever there is
$NoPatches = 162

# The versions whose phones get a patch, read as a phone reads them: the test build and the newest releases, those taken
# back too. A rehearsal asks GitHub's page only for the two it can name
function Get-PatchedVersions([int]$code) {
    $places = @("latest/download", "download/ban-thu")
    if (-not $DryRun) {
        $tags = gh release list --repo $Repo --exclude-drafts --json tagName --jq '.[].tagName'
        $places += @($tags | Where-Object { $_ -match '^v\d+\.\d+\.\d+$' } | Sort-Object { [version]$_.Substring(1) } -Descending |
            Select-Object -First 4 | ForEach-Object { "download/$_" })
    }
    $seen = @()
    foreach ($place in $places) {
        $old = Read-Version "$place/agvn-update.txt"
        # A test build taken back names no APK, so that no phone is offered it, but still says which one lies there
        if ($old -and -not $old.Apk -and $old.Size -gt 0 -and $old.Sha256 -match '^[0-9a-f]{64}$') {
            $old.Apk = "$Releases/$place/AGVN-Player.apk"
            $old.Ok = $true
        }
        if (-not $old -or -not $old.Ok -or $old.Code -ge $code -or $old.Code -le $NoPatches -or $old.Code -in $seen) { continue }
        $seen += $old.Code
        $old
    }
}

# Makes the patches for $apk into $out. Returns for each its File, and the Line of agvn-update.txt a phone finds it by
# (AgvnUpdateInfo.Patch). One that cannot be made is said and left out: phones at that version download the whole APK.
function New-Patches($apk, [int]$code, $out) {
    New-Item -ItemType Directory -Force $OldApks | Out-Null
    foreach ($old in Get-PatchedVersions $code) {
        $from = "$OldApks\AGVN-Player-$($old.Code).apk"
        $wrong = $null
        if (-not (Test-Path $from) -or (Get-FileHash $from).Hash -ne $old.Sha256) {
            Write-Host "Tải bản $($old.Name) để làm tệp vá ($([math]::Round($old.Size / 1MB)) MB, chỉ lần này)..."
            $wrong = Get-Public $old.Apk.Substring("$Releases/".Length) $from
            if (-not $wrong -and (Get-FileHash $from).Hash -ne $old.Sha256) { $wrong = "APK tải về khác SHA-256 đã đăng" }
        }
        $file = "$out\ban-va-tu-ma-$($old.Code).bin"
        if (-not $wrong) {
            Write-Host "Làm tệp vá cho máy đang ở bản $($old.Name)..."
            python "$PSScriptRoot\ban-va.py" $from $apk $file | Out-Host
            if ($LASTEXITCODE -ne 0) { $wrong = "ban-va.py hỏng (xem ở trên)" }
        }
        if ($wrong) {
            Write-Host "Nhắc: không có tệp vá cho bản $($old.Name), máy ở bản đó phải tải trọn gói: $wrong" -ForegroundColor Yellow
            continue
        }
        $size = (Get-Item $file).Length
        if ($size * 2 -gt (Get-Item $apk).Length) {
            Write-Host "Bản $($old.Name) khác quá nhiều, tệp vá không đáng: máy ở bản đó tải trọn gói."
            continue
        }
        $hash = (Get-FileHash $file).Hash.ToLower()
        [pscustomobject]@{ File = $file; Code = $old.Code; Line = "patch=$($old.Code) $($old.Size) $size $hash" }
    }
}

# After a release: its APK is kept for the patches of the next ones, and the kept ones no patch was made from go
function Save-OldApk($apk, [int]$code, $patches) {
    New-Item -ItemType Directory -Force $OldApks | Out-Null
    Copy-Item $apk "$OldApks\AGVN-Player-$code.apk" -Force
    $keep = @($code) + @($patches.Code) | ForEach-Object { "AGVN-Player-$_.apk" }
    Get-ChildItem "$OldApks\AGVN-Player-*.apk" | Where-Object { $_.Name -notin $keep } | Remove-Item
}
