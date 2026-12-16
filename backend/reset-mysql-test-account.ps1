$ErrorActionPreference = 'Stop'

$backendDirectory = Split-Path -Parent $PSCommandPath
$adminUsernameSecure = $null
$adminPasswordSecure = $null
$testPasswordSecure = $null
$adminUsernamePointer = [IntPtr]::Zero
$adminPasswordPointer = [IntPtr]::Zero
$testPasswordPointer = [IntPtr]::Zero

function New-RandomTestPassword {
    $alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_'
    $passwordLength = 64
    $randomBytes = New-Object byte[] $passwordLength
    $randomNumberGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $securePassword = $null

    try {
        $securePassword = New-Object System.Security.SecureString
        $randomNumberGenerator.GetBytes($randomBytes)

        for ($index = 0; $index -lt $passwordLength; $index++) {
            $characterIndex = [int]($randomBytes[$index] -band 63)
            $securePassword.AppendChar([char]$alphabet[$characterIndex])
        }

        $securePassword.MakeReadOnly()
        return $securePassword
    }
    catch {
        if ($null -ne $securePassword) {
            $securePassword.Dispose()
        }
        throw
    }
    finally {
        [Array]::Clear($randomBytes, 0, $randomBytes.Length)
        $randomNumberGenerator.Dispose()
    }
}

Push-Location $backendDirectory
try {
    $adminUsernameSecure = Read-Host 'Disposable MySQL administrator username' -AsSecureString
    $adminPasswordSecure = Read-Host 'Disposable MySQL administrator password' -AsSecureString
    $testPasswordSecure = New-RandomTestPassword

    $adminUsernamePointer =
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($adminUsernameSecure)
    $adminPasswordPointer =
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($adminPasswordSecure)
    $testPasswordPointer =
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($testPasswordSecure)

    $env:RESOLVEX_MYSQL_ADMIN_USERNAME =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($adminUsernamePointer)
    $env:RESOLVEX_MYSQL_ADMIN_PASSWORD =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($adminPasswordPointer)
    $env:RESOLVEX_MYSQL_TEST_PASSWORD =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($testPasswordPointer)

    $mavenArguments = @(
        '-Dtest=MySqlTestAccountResetIntegrationTest'
        '-Dresolvex.mysql.account.reset=true'
        'test'
    )
    & .\mvnw.cmd @mavenArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Test-account reset or JDBC authentication verification failed. Some account changes may have completed; no retry was attempted. Inspect both accounts read-only before retrying.'
    }

    Remove-Item Env:\RESOLVEX_MYSQL_ADMIN_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    $env:RESOLVEX_MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:3306/resolvex_concurrency_test'
    $env:RESOLVEX_MYSQL_TEST_USERNAME = 'resolvex_test'

    $concurrencyArguments = @(
        '-Dtest=MySqlAdminConcurrencyIntegrationTest'
        '-Dresolvex.mysql.integration=true'
        'test'
    )
    & .\mvnw.cmd @concurrencyArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Reset and account verification passed, but the MySQL concurrency test failed. No retry was attempted; inspect the disposable database read-only before rerunning.'
    }

    Write-Output 'MySQL reset, account verification, and concurrency test passed.'
}
finally {
    Remove-Item Env:\RESOLVEX_MYSQL_ADMIN_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_URL -ErrorAction SilentlyContinue
    Remove-Item Env:\RESOLVEX_MYSQL_TEST_USERNAME -ErrorAction SilentlyContinue

    if ($adminUsernamePointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($adminUsernamePointer)
    }
    if ($adminPasswordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($adminPasswordPointer)
    }
    if ($testPasswordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($testPasswordPointer)
    }
    if ($null -ne $adminUsernameSecure) {
        $adminUsernameSecure.Dispose()
    }
    if ($null -ne $adminPasswordSecure) {
        $adminPasswordSecure.Dispose()
    }
    if ($null -ne $testPasswordSecure) {
        $testPasswordSecure.Dispose()
    }
    Pop-Location
}
