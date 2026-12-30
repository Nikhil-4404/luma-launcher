param([switch]$Emulator,[switch]$Android10)
$ErrorActionPreference="Stop"
. "$PSScriptRoot\environment.ps1"
function Install-LocalArchive($url,$hash,$dest) {
 if(Test-Path -LiteralPath $dest){return}
 $file="$root\.local\dl\"+[IO.Path]::GetFileName($url)
 if($hash -notmatch '^[0-9a-f]{64}$'){throw "Missing SHA-256 pin for $url"}
 if(!(Test-Path $file) -or ((Get-FileHash $file -Algorithm SHA256).Hash -ne $hash)){
    curl.exe --proto '=https' --proto-redir '=https' -fsSL --retry 3 -o $file $url
    if($LASTEXITCODE -or ((Get-FileHash $file -Algorithm SHA256).Hash -ne $hash)){throw "Archive check failed for $file"}
 }
 $stage="$dest.install-$([guid]::NewGuid().ToString('N'))"
 New-Item -ItemType Directory -Path $stage -Force | Out-Null
 tar.exe -xf $file -C $stage --strip-components 1
 if($LASTEXITCODE){throw "Extraction failed for $file"}
 [IO.Directory]::Move($stage,$dest)
 Write-Output "Installed $dest"
}
$base='https://dl.google.com/android/repository'
if($Emulator -or $Android10){
 if($Android10){
    Install-LocalArchive "$base/sys-img/android/x86_64-29_r08-windows.zip" 'b5c3fda1f4b4931c30518d342e4ad5f7464945e0cdced3538d4ff2e12f7bf201' "$env:ANDROID_HOME\system-images\android-29\default\x86_64"
 }else{
    Install-LocalArchive "$base/sys-img/android/x86_64-36_r02.zip" 'e1b9d9fb665001ef27b16e57d8762a2d54aec6bff617e17506edb8676667b9da' "$env:ANDROID_HOME\system-images\android-36\default\x86_64"
 }
 Install-LocalArchive "$base/platform-tools_r37.0.3-win.zip" '89d108360a3bf2924d3bea837239edaccc22fd6ff5befd3787c4348a9fe4f09d' "$env:ANDROID_HOME\platform-tools"
 Install-LocalArchive "$base/emulator-windows_x64-16970787.zip" 'd069eab462ea1da4a18e21b0887c4f95ea240ffba26a1760db056a6f1b0c0338' "$env:ANDROID_HOME\emulator"
 return
}
Install-LocalArchive "$base/platform-36_r02.zip" '37607369a28c5b640b3a7998868d45898ebcb777565a0e85f9acf36f29631d2e' "$env:ANDROID_HOME\platforms\android-36"
Install-LocalArchive "$base/build-tools_r36_windows.zip" 'aa1095cb14d83e483818a748a2c06faaeb8e601561b06a356a119a1b2ca280d3' "$env:ANDROID_HOME\build-tools\36.0.0"
Install-LocalArchive 'https://services.gradle.org/distributions/gradle-9.9.4-bin.zip' 'b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b' "$root\.local\gradle-9.9.4"
