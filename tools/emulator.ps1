param([ValidateSet('29','36')][string]$Api='36')
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
Set-Location $root
$avd="$env:ANDROID_AVD_HOME\Luma$($Api).avd"
New-Item -ItemType Directory -Path $avd -Force | Out-Null
@"
avd.ini.encoding=UTF-8
path=$avd
target=android-$Api
"@ | Set-Content "$env:ANDROID_AVD_HOME\Luma$($Api).ini" -Encoding ascii
@"
AvdId=Luma$Api
avd.ini.displayname=Luma$Api
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=3
hw.ramSize=2048
hw.lcd.density=320
hw.lcd.width=720
hw.lcd.height=1600
hw.keyboard=yes
hw.mainKeys=no
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader
hw.camera.back=none
hw.camera.front=none
disk.dataPartition.size=4G
image.sysdir.1=system-images\android-$Api\default\x86_64\
tag.id=default
tag.display=Default
PlayStore.enabled=false
"@ | Set-Content "$avd\config.ini" -Encoding ascii
adb.exe start-server
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd "Luma$Api" -port 5580 -no-metrics -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader -memory 2048 -cores 3 -camera-back none -camera-front none *> "$root\.local\emulator$Api.log"
