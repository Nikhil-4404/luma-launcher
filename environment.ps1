$root=$PSScriptRoot
$env:TEMP=$env:TMP=$env:TMPDIR="$root\.local\tmp"
$env:HOME=$env:USERPROFILE="$root\.local\home"
$env:LOCALAPPDATA=$env:APPDATA=$env:XDG_CACHE_HOME="$root\.local\cache"
$env:ANDROID_HOME=$env:ANDROID_SDK_ROOT="$root\.local\sdk"
$env:ANDROID_USER_HOME="$root\.local\android"
$env:GRADLE_USER_HOME="$root\.local\gradle"
$env:JAVA_HOME='C:\Program Files\Java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS="-XX:-UsePerfData -Djava.io.tmpdir=$env:TEMP -Duser.home=$env:HOME -XX:ErrorFile=$root\.local\tmp\hs_err_pid%p.log"
$env:PYTHONDONTWRITEBYTECODE=1
$env:PIP_CACHE_DIR="$root\.local\cache\pip"
$env:PIP_DISABLE_PIP_VERSION_CHECK='1'
$env:PYTHONPATH="$root\.local\py"
$env:ANDROID_AVD_HOME="$root\.local\avd"
$env:ANDROID_EMULATOR_HOME=$env:ANDROID_USER_HOME
$env:ADB_VENDOR_KEYS="$env:ANDROID_USER_HOME\adbkey"
$env:ANDROID_SDK_HOME=$null
$env:KONAN_DATA_DIR="$root\.local\konan"
$env:ANDROID_PREFS_ROOT=$null
$env:ANDROID_EMULATOR_USE_SYSTEM_LIBS='0'
$env:KOTLIN_DAEMON_RUN_FILES_PATH="$root\.local\tmp"
$env:GRADLE_OPTS="-Dorg.gradle.daemon=false -Dgradle.user.home=$env:GRADLE_USER_HOME -Dkotlin.compiler.execution.strategy=in-process"
$env:PATH="$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\build-tools\36.0.0;$root\.local\gradle-9.9.4\bin;$env:PATH"
New-Item -Force -ItemType Directory -Path $env:TEMP,$env:HOME,$env:LOCALAPPDATA,$env:ANDROID_HOME,$env:ANDROID_USER_HOME,$env:GRADLE_USER_HOME,$env:ANDROID_AVD_HOME,"$root\.local\dl" | Out-Null
