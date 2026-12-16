$ErrorActionPreference = 'Stop'

$backendDirectory = Split-Path -Parent $PSCommandPath
$usernameSecure = $null
$passwordSecure = $null
$usernamePointer = [IntPtr]::Zero
$passwordPointer = [IntPtr]::Zero

Push-Location $backendDirectory
try {
    $usernameSecure = Read-Host 'Dedicated test-only MySQL username' -AsSecureString
    $passwordSecure = Read-Host 'Dedicated test-only MySQL password' -AsSecureString

    $usernamePointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($usernameSecure)
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($passwordSecure)

    $env:RESOLVEX_MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:3306/resolvex_concurrency_test'
    $env:RESOLVEX_MYSQL_TEST_USERNAME =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($usernamePointer)
    $env:RESOLVEX_MYSQL_TEST_PASSWORD =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)

    & .\mvnw.cmd -Dtest=MySqlAdminConcurrencyIntegrationTest `
        -Dresolvex.mysql.integration=true test
    if ($LASTEXITCODE -ne 0) {
        throw 'The dedicated MySQL integration test failed; the H2 suite was not started.'
    }

    & .\mvnw.cmd test
    if ($LASTEXITCODE -ne 0) {
        throw 'The existing backend test suite failed.'
    }

    Write-Output 'Dedicated MySQL integration test and H2 backend suite passed.'
}
finally {
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_URL -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_PASSWORD -ErrorAction SilentlyContinue

    if ($usernamePointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($usernamePointer)
    }
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
    if ($null -ne $usernameSecure) {
        $usernameSecure.Dispose()
    }
    if ($null -ne $passwordSecure) {
        $passwordSecure.Dispose()
    }
    Pop-Location
}
