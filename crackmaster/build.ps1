<#
  解卡大师一键构建脚本（Windows / PowerShell 7+）
  流程：javac → 合并 class 打 jar → d8 出 dex → aapt2 链接 manifest → 组包 → zipalign → apksigner 签名

  用法：
    pwsh build.ps1                 # 默认 versionCode=6 versionName=1.3.2
    pwsh build.ps1 -Code 6 -Name 1.3.2
#>
param(
    [int]$Code = 10,
    [string]$Name = "1.5.0"
)

$ErrorActionPreference = "Stop"
$proj = Split-Path -Parent $MyInvocation.MyCommand.Path   # crackmaster/
$root = Split-Path -Parent $proj                          # 项目根

# ---- 工具链路径（可按本机覆盖）----
$JDK   = $env:JDK_HOME;   if (-not $JDK)   { $JDK   = "D:\TOOL\jdk" }
$BT    = $env:BT_HOME;    if (-not $BT)    { $BT    = "D:\TOOL\Android\Sdk\build-tools\35.0.0" }
$AJ    = $env:ANDROID_JAR;if (-not $AJ)    { $AJ    = "D:\TOOL\Android\Sdk\platforms\android-35\android.jar" }

$javac = "$JDK\bin\javac.exe"
$jar   = "$JDK\bin\jar.exe"
$java  = "$JDK\bin\java.exe"
$aapt2 = "$BT\aapt2.exe"
$zipalign = "$BT\zipalign.exe"
$apksigner = "$BT\apksigner.bat"

# ---- 签名凭据：口令优先取环境变量 CRACK_KS_PASS，未设置再回退内置默认（自签名工具）----
$ksAsset = "$proj\assets\crack.keystore"
$ksAlias = "crackmaster"
$arscEntry = "resources.arsc"
$ksPass = $env:CRACK_KS_PASS
if ([string]::IsNullOrWhiteSpace($ksPass)) { $ksPass = "S4b3aSgSKLY8tVGFGjGECd6B" }

foreach ($f in @($javac, $jar, $java, $aapt2, $zipalign, $apksigner, $AJ)) {
    if (-not (Test-Path $f)) { throw "工具缺失: $f" }
}

$build = "$proj\build"
$classes = "$build\classes"
$d8in = "$build\d8in"
$dexOut = "$build\dex"
$apkDir = "$build\apk"
foreach ($d in @($build, $classes, $d8in, $dexOut, $apkDir)) {
    if (Test-Path $d) { Remove-Item -Recurse -Force $d }
    New-Item -ItemType Directory -Force $d | Out-Null
}

Write-Host "[1/6] 收集源码 ..."
$srcs = Get-ChildItem -Recurse "$proj\src" -Filter *.java | ForEach-Object { $_.FullName }
$srcs | Set-Content -Encoding UTF8 "$build\srcs.txt"

Write-Host "[2/6] javac 编译 ..."
& $javac --release 8 -nowarn -d $classes -cp "$AJ;$proj\lib_apksig;$proj\lib_zxing\classes" "@$build\srcs.txt"
if ($LASTEXITCODE -ne 0) { throw "javac 失败" }

Write-Host "[3/6] 合并 class → jar → d8 ..."
# apksig 走 classpath 编译，不进 sourcepath；d8 需先打 jar（Windows 不认逐文件路径）
if ([string]::IsNullOrWhiteSpace($d8in)) { throw "d8in 路径为空，终止" }
$d8inFull = [System.IO.Path]::GetFullPath($d8in)
$buildFull = [System.IO.Path]::GetFullPath($build)
if (-not $d8inFull.StartsWith($buildFull, [StringComparison]::OrdinalIgnoreCase)) {
    throw "d8in 路径越界: $d8inFull"
}
if (Test-Path $d8inFull) { Remove-Item -Recurse -Force $d8inFull }
New-Item -ItemType Directory -Force $d8inFull | Out-Null
# 用 robocopy 合并目录，避免 PowerShell 同名目录合并告警终止脚本
& robocopy "$proj\lib_apksig" $d8inFull /E /NFL /NDL /NJH /NJS | Out-Null
& robocopy "$proj\lib_zxing\classes" $d8inFull /E /NFL /NDL /NJH /NJS | Out-Null
& robocopy "$classes" $d8inFull /E /NFL /NDL /NJH /NJS | Out-Null
Push-Location $d8inFull
& $jar cf "$build\app.jar" .
Pop-Location
& $java -Xmx2g -cp "$BT\lib\d8.jar" com.android.tools.r8.D8 `
    --release --min-api 24 --output $dexOut --lib $AJ "$build\app.jar"
if ($LASTEXITCODE -ne 0) { throw "d8 失败" }

Write-Host "[4/6] aapt2 链接 manifest ..."
& $aapt2 link -o "$apkDir\base.apk" -I $AJ --manifest "$proj\AndroidManifest.xml" `
    --min-sdk-version 24 --target-sdk-version 35 --version-code $Code --version-name $Name
if ($LASTEXITCODE -ne 0) { throw "aapt2 失败" }

Write-Host "[5/6] 组包（manifest + resources.arsc + classes.dex + assets/keystore）..."
# 从 aapt2 base.apk 取 manifest/arsc，再叠加 dex 与 assets
$stage = "$apkDir\stage"
New-Item -ItemType Directory -Force $stage | Out-Null
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::ExtractToDirectory("$apkDir\base.apk", $stage)
Copy-Item "$dexOut\classes.dex" "$stage\classes.dex"
New-Item -ItemType Directory -Force "$stage\assets" | Out-Null
Copy-Item $ksAsset "$stage\assets\crack.keystore"

$unsigned = "$apkDir\unsigned.apk"
if (Test-Path $unsigned) { Remove-Item -Force $unsigned }
# R+(API 30+) 要求 resources.arsc 未压缩存储；其余条目正常 DEFLATE。
# 手动逐条写入，避免 CreateFromDirectory 把 arsc 也压缩。
$stageFull = [System.IO.Path]::GetFullPath($stage)
$fs = [System.IO.File]::Open($unsigned, [System.IO.FileMode]::Create)
$zip = [System.IO.Compression.ZipArchive]::new($fs, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    $files = Get-ChildItem -Recurse -File $stageFull
    foreach ($f in $files) {
        $rel = $f.FullName.Substring($stageFull.Length).TrimStart('\','/').Replace('\','/')
        $level = if ($rel -eq $arscEntry) {
            [System.IO.Compression.CompressionLevel]::NoCompression
        } else {
            [System.IO.Compression.CompressionLevel]::Optimal
        }
        $entry = $zip.CreateEntry($rel, $level)
        $es = $entry.Open()
        try {
            $fs = [System.IO.File]::OpenRead($f.FullName)
            try { $fs.CopyTo($es) } finally { $fs.Close() }
        } finally { $es.Close() }
    }
} finally {
    $zip.Dispose()
    $fs.Close()
}

Write-Host "[6/6] 对齐 + 签名 ..."
$aligned = "$apkDir\aligned.apk"
& $zipalign -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign 失败" }

$outName = "解卡大师-v$Name.apk"
$outApk = "$root\$outName"
& $apksigner sign --ks $ksAsset --ks-type PKCS12 `
    --ks-key-alias $ksAlias --ks-pass "pass:$ksPass" --key-pass "pass:$ksPass" `
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true `
    --min-sdk-version 24 --out $outApk $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner 失败" }

# 校验
& $apksigner verify --print-certs $outApk | Out-Host
& $zipalign -c -p 4 $outApk

Write-Host "`n构建完成: $outApk ($((Get-Item $outApk).Length) 字节)"

