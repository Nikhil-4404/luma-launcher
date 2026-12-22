param([switch]$Emulator,[switch]$Android10)
$ErrorActionPreference="Stop"
. "$PSScriptRoot\environment.ps1"
function Install-LocalArchive($url,$hash,$dest) {
 if(Test-Path -LiteralPath $dest){return}
 $file="$root\.local\dl\"+[IO.Path]::GetFileName($url)
 $algorithm=if($hash.Length -eq 64){"SHA256"}else{"SHA1"}
 if(!(Test-Path $file) -or ((Get-FileHash $file -Algorithm $algorithm).Hash -ne $hash)){
    curl.exe -fsSL --retry 3 -o $file $url
    if($LASTEXITCODE -or ((Get-FileHash $file -Algorithm $algorithm).Hash -ne $hash)){throw "Archive check failed for $file"}
 }
 New-Item -ItemType Directory -Path $dest -Force | Out-Null
 tar.exe -xf $file -C $dest --strip-components 1
 if($LASTEXITCODE){throw "Extraction failed for $file"}
 Write-Output "Installed $dest"
}
$base='https://dl.google.com/android/repository'
if($Emulator -or $Android10){
 if($Android10){
    Install-LocalArchive "$base/sys-img/android/x86_64-29_r08-windows.zip" 'e4b798d6fcddff90d528d74ef22ce3dd4a2ca798' "$env:ANDROID_HOME\system-images\android-29\default\x86_64"
 }else{
    Install-LocalArchive "$base/sys-img/android/x86_64-36_r02.zip" '829c076e8ff448a336097ae25a355b495ba36e2c' "$env:ANDROID_HOME\system-images\android-36\default\x86_64"
 }
 Install-LocalArchive "$base/platform-tools_r37.0.3-win.zip" '7fea85bc18d0480bc81d3603952d666f49496e5a' "$env:ANDROID_HOME\platform-tools"
 Install-LocalArchive "$base/emulator-windows_x64-16970787.zip" '7599293267e61ce67423f87848ff8219da09258b' "$env:ANDROID_HOME\emulator"
 return
}
Install-LocalArchive "$base/platform-36_r02.zip" '2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576' "$env:ANDROID_HOME\platforms\android-36"
Install-LocalArchive "$base/build-tools_r35_windows.zip" 'af059bb67cf7786f45ee0db85e2d24985df1b4b6' "$env:ANDROID_HOME\build-tools\35.0.0"
Install-LocalArchive 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' '20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78' "$root\.local\gradle-8.13"
