# Hàm dùng chung của các script phát hành: đọc trang Releases như một điện thoại, kiểm APK như Android.
# Script cần thì nạp: . "$PSScriptRoot\ham-chung.ps1"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$Source = (Resolve-Path "$PSScriptRoot\..\..").Path
$Repo = "son242537-gif/agvn-player"
$Releases = "https://github.com/$Repo/releases"
# -MayChu of a script: a folder (or an address) laid out like the releases page, for a rehearsal. The commands to
# GitHub then name a repository that does not exist: a rehearsal can never change the real one.
$Page = $Releases
if ($MayChu) { $Page = $MayChu; $Repo = "dien-tap/khong-co-that" }

function Stop-With($message) { Write-Host "LỖI: $message" -ForegroundColor Red; exit 1 }

# Brings a file of the releases page as a phone gets it, without any login. Returns what went wrong, or nothing.
function Get-Public($path, $to) {
    $web = New-Object Net.WebClient
    $web.Headers["User-Agent"] = "AGVN-Player"
    try { $web.DownloadFile("$Page/$path", $to) }
    catch { return $_.Exception.GetBaseException().Message }
    finally { $web.Dispose() }
}

# How large a file of the releases page is, without bringing it whole; 0 when it is not there
function Get-PublicSize($path) {
    $web = New-Object Net.WebClient
    $web.Headers["User-Agent"] = "AGVN-Player"
    try { $web.OpenRead("$Page/$path").Close(); return [long]$web.ResponseHeaders["Content-Length"] }
    catch { return [long]0 }
    finally { $web.Dispose() }
}

# agvn-update.txt read by the phone's rules (AgvnUpdateInfo.parse): Ok is false where a phone finds no version in it
function ConvertTo-Version([string]$text) {
    $v = @{ Code = 0; Name = ""; Apk = ""; Size = [long]0; Sha256 = ""; Share = 100; Bad = @(); Patches = @(); Ok = $true }
    foreach ($line in ($text -split "`r?`n")) {
        if ($line.Trim().StartsWith("#") -or $line.Trim() -notmatch '^([^=]+?)\s*=\s*(.*)$') { continue }
        $value = $Matches[2]
        switch -CaseSensitive ($Matches[1]) {
            "versionCode" { if ($value -match '^\d{1,9}$') { $v.Code = [int]$value } else { $v.Ok = $false } }
            "versionName" { $v.Name = $value }
            "apk" { $v.Apk = $value }
            "size" { if ($value -match '^\d{1,15}$') { $v.Size = [long]$value } else { $v.Ok = $false } }
            "sha256" { $v.Sha256 = $value.ToLowerInvariant() }
            "share" { if ($value -match '^\d{1,3}$') { $v.Share = [int]$value } }
            "bad" { $v.Bad = @($value -split '\s*,\s*' | Where-Object { $_ }) }
            "patch" {
                if ($value -cmatch '^(\d{1,9}) \d{1,15} (\d{1,15}) ([0-9a-f]{64})$') {
                    $v.Patches += [pscustomobject]@{ From = [int]$Matches[1]; Size = [long]$Matches[2]; Sha256 = $Matches[3] }
                }
            }
        }
    }
    $v.Ok = $v.Ok -and $v.Code -gt 0 -and $v.Name -ne "" -and $v.Size -gt 0 -and $v.Sha256 -match '^[0-9a-f]{64}$' -and
        $v.Apk.StartsWith("$Releases/download/") -and $v.Apk.EndsWith(".apk") -and -not $v.Apk.Contains("..")
    return [pscustomobject]$v
}

# The version a file of the releases page names; nothing when the file is not there or the network is not
function Read-Version($path) {
    $file = [IO.Path]::GetTempFileName()
    try { if (-not (Get-Public $path $file)) { return ConvertTo-Version ([IO.File]::ReadAllText($file)) } }
    finally { Remove-Item $file -ErrorAction SilentlyContinue }
}

# A program of the newest build-tools in the Android SDK
function Get-BuildTool($name) {
    $sdk = $env:ANDROID_HOME
    if (-not $sdk -and (Test-Path "$Source\local.properties")) {
        $line = Get-Content "$Source\local.properties" | Select-String '^sdk\.dir=(.+)$'
        if ($line) { $sdk = $line.Matches[0].Groups[1].Value.Trim().Replace('\:', ':').Replace('\\', '\') }
    }
    $found = @(Get-ChildItem "$sdk\build-tools\*\$name.*" -ErrorAction SilentlyContinue | Sort-Object FullName)
    if (-not $found) {
        Stop-With ("Không thấy $name trong $sdk\build-tools, nên không kiểm được APK. Đặt biến ANDROID_HOME trỏ tới " +
            "Android SDK, hoặc cài: sdkmanager `"build-tools;35.0.0`"")
    }
    return $found[-1].FullName
}

# What Android checks before it puts an APK over the installed app: AGVN's key (release_cert_sha256 in pins.txt), the
# package and the version's code. Returns what is wrong, or nothing.
function Test-Apk($apk, $code, $name) {
    $line = Get-Content "$Source\scripts\agvn\pins.txt" | Select-String '^release_cert_sha256=([0-9a-f]{64})\s*$'
    if (-not $line) { return "scripts\agvn\pins.txt không có dòng release_cert_sha256" }
    $pin = $line.Matches[0].Groups[1].Value
    $said = & (Get-BuildTool "apksigner") verify --print-certs $apk 2>&1 | Out-String
    $signed = $LASTEXITCODE -eq 0
    $keys = @([regex]::Matches($said, 'certificate SHA-256 digest: ([0-9a-f]{64})') |
        ForEach-Object { $_.Groups[1].Value } | Select-Object -Unique)
    if (-not $signed -or -not $keys) { return "APK không có chữ ký hợp lệ: $(($said.Trim() -split "`n")[0..1])" }
    if ("$keys" -ne $pin) {
        return "APK ký bằng khoá khác ($keys), không phải khoá của AGVN Player ($pin): máy đang có app không cài được"
    }
    $said = & (Get-BuildTool "aapt2") dump badging $apk 2>&1 | Out-String
    if ($said -notmatch "package: name='([^']*)' versionCode='([^']*)' versionName='([^']*)'") {
        return "không đọc được tên và phiên bản trong APK"
    }
    if ($Matches[1] -cne "com.agvn.player" -or $Matches[2] -ne "$code" -or $Matches[3] -cne $name) {
        return "APK là $($Matches[1]) $($Matches[3]) (mã $($Matches[2])), không phải com.agvn.player $name (mã $code)"
    }
}

# What Windows Defender says of files that players will download: a Name and a Place for each find, nothing when all are
# clean. A scan that could not be made is a find too ("khong-quet-duoc"), never "clean".
function Find-Virus([string[]]$files) {
    $unseen = { param($why) [pscustomobject]@{ Name = "khong-quet-duoc"; Place = $why } }
    $scanner = @(Get-ChildItem "$env:ProgramFiles\Windows Defender\MpCmdRun.*" -ErrorAction SilentlyContinue)[0]
    if (-not $scanner) { return & $unseen "máy này không có Windows Defender" }
    # A file on a Dev Drive (C:\_gamesafe_work is one) Defender calls clean without a look. So the files are copied to a
    # folder outside it, and there the harmless sample made for trying scanners (EICAR) must be found first.
    $box = "$env:PUBLIC\agvn-quet-$([guid]::NewGuid().ToString('N'))"
    New-Item -ItemType Directory $box -ErrorAction Stop | Out-Null
    try {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $zip = [IO.Compression.ZipFile]::Open("$box\mau.apk", "Create")
        $sample = New-Object IO.StreamWriter ($zip.CreateEntry("mau.com").Open())
        $sample.Write('X5O!P%@AP[4\PZX54(P^)7CC)7}$' + 'EICAR-STANDARD-' + 'ANTIVIRUS-TEST-FILE!' + '$H+H*')
        $sample.Dispose()
        $zip.Dispose()
        $said = @(& $scanner.FullName -Scan -ScanType 3 -File $box -DisableRemediation)
        if ($LASTEXITCODE -eq 0 -or -not ($said -match 'EICAR')) {
            return & $unseen "Windows Defender không nhận ra tệp mẫu ($($said -join ' '))"
        }
        Remove-Item "$box\mau.apk" -ErrorAction Stop
        Copy-Item $files $box -ErrorAction Stop
        $said = @(& $scanner.FullName -Scan -ScanType 3 -File $box -DisableRemediation)
        if ($LASTEXITCODE -eq 0) { return }
        $found = foreach ($line in $said) {
            if ($line -match '^Threat\s+: (.+)') { $name = $Matches[1].Trim() }
            elseif ($line -match '^\s+file\s+: (.+)') {
                [pscustomobject]@{ Name = $name; Place = $Matches[1].Replace("$box\", "") }
            }
        }
        if ($found) { return $found }
        return & $unseen "Windows Defender quét không xong ($($said -join ' '))"
    } finally { Remove-Item $box -Recurse -Force }
}
