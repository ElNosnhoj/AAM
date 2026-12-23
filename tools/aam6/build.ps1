param([string]$Sdk = "$env:LOCALAPPDATA\Android\Sdk")
$ErrorActionPreference = "Stop"
function Invoke-BuildTool($Tool, [string[]]$Arguments) {
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed with $LASTEXITCODE" }
}
$bin = "$Sdk\build-tools\34.0.0"
$platform = "$Sdk\platforms\android-33\android.jar"
$out = Join-Path $env:TEMP ("aam6-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path "$out\classes" | Out-Null
$apk = Join-Path $PSScriptRoot "..\..\export\AAM6-View-Test.apk"
$key = "$env:TEMP\aam6-prototype.jks"
if (!(Test-Path $key)) {
    Invoke-BuildTool keytool @("-genkeypair","-keystore",$key,"-storepass","android","-keypass","android","-alias","prototype","-keyalg","RSA","-validity","3650","-dname","CN=AAM6 Local Test")
}
Invoke-BuildTool javac @("--release","8","-classpath",$platform,"-d","$out\classes","$PSScriptRoot\Wrapper.java","$PSScriptRoot\Sample.java")
Invoke-BuildTool jar @("cf","$out\input.jar","-C","$out\classes",".")
Invoke-BuildTool java @("-cp","$bin\lib\d8.jar","com.android.tools.r8.D8","--min-api","29","--lib",$platform,"--output",$out,"$out\input.jar")
Invoke-BuildTool "$bin\aapt2.exe" @("link","-I",$platform,"--manifest","$PSScriptRoot\AndroidManifest.xml","-o","$out\base.apk")
Invoke-BuildTool jar @("uf","$out\base.apk","-C",$out,"classes.dex")
Invoke-BuildTool "$bin\zipalign.exe" @("4","$out\base.apk","$out\aligned.apk")
Invoke-BuildTool java @("-jar","$bin\lib\apksigner.jar","sign","--ks",$key,"--ks-pass","pass:android","--v4-signing-enabled","false","--out",$apk,"$out\aligned.apk")
Invoke-BuildTool java @("-jar","$bin\lib\apksigner.jar","verify","--verbose",$apk)
