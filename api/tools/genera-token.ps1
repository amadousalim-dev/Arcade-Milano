# Genera un token di prova firmato con JWT_SECRET (uguale a quello dell'API).
# Uso: .\genera-token.ps1 -Ruolo staff
#      .\genera-token.ps1 -Ruolo espositore -IdEspositore <id> [-IdUtente <id>]
# Per POST /scansioni e /contatti serve anche -IdUtente; di norma il token si ottiene con POST /v1/accesso.
param(
  [Parameter(Mandatory = $true)]
  [ValidateSet('direzione','commerciale','direttore_commerciale','amministrazione','staff','espositore','amministratore','sistema_varchi','sistema_flussi')]
  [string]$Ruolo,
  [string]$IdEspositore = '',
  [long]$IdUtente = 0,
  [int]$GiorniValidita = 12
)
if ($Ruolo -eq 'espositore' -and -not $IdEspositore) { throw "Per il ruolo espositore serve -IdEspositore" }
$chiave = $env:JWT_SECRET
if (-not $chiave) {
  $segreto = Read-Host "Chiave JWT (JWT_SECRET)" -AsSecureString
  $chiave = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($segreto))
}
function ConBase64Url([byte[]]$byte) { [Convert]::ToBase64String($byte).TrimEnd('=').Replace('+', '-').Replace('/', '_') }
$utf8 = New-Object System.Text.UTF8Encoding($false)
$ora = [DateTimeOffset]::UtcNow
$dati = [ordered]@{ sub = "demo-$Ruolo"; ruolo = $Ruolo; iat = $ora.ToUnixTimeSeconds(); exp = $ora.AddDays($GiorniValidita).ToUnixTimeSeconds() }
if ($IdEspositore) { $dati['id_espositore'] = $IdEspositore }
if ($IdUtente -gt 0) { $dati['id_utente'] = $IdUtente }
$parte1 = ConBase64Url ($utf8.GetBytes('{"alg":"HS256","typ":"JWT"}'))
$parte2 = ConBase64Url ($utf8.GetBytes(($dati | ConvertTo-Json -Compress)))
$hmac = New-Object System.Security.Cryptography.HMACSHA256 -ArgumentList (, [byte[]]$utf8.GetBytes($chiave))
$firma = ConBase64Url ($hmac.ComputeHash($utf8.GetBytes("$parte1.$parte2")))
"$parte1.$parte2.$firma"