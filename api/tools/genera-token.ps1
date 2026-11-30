# Genera un token di prova firmato con JWT_SECRET (uguale a quello dell'API).
# Uso: .\genera-token.ps1 -Ruolo staff
#      .\genera-token.ps1 -Ruolo espositore -IdEspositore <id>
param(
  [Parameter(Mandatory = $true)]
  [ValidateSet('direzione','commerciale','direttore_commerciale','amministrazione','staff','espositore','amministratore','sistema_varchi','sistema_flussi')]
  [string]$Ruolo,
  [string]$IdEspositore = '',
  [int]$GiorniValidita = 12
)
if (-not $env:JWT_SECRET) { throw "Imposta prima JWT_SECRET (script connessione-db.ps1)" }
function ConBase64Url([byte[]]$byte) { [Convert]::ToBase64String($byte).TrimEnd('=').Replace('+', '-').Replace('/', '_') }
$utf8 = New-Object System.Text.UTF8Encoding($false)
$ora = [DateTimeOffset]::UtcNow
$dati = [ordered]@{ sub = "demo-$Ruolo"; ruolo = $Ruolo; iat = $ora.ToUnixTimeSeconds(); exp = $ora.AddDays($GiorniValidita).ToUnixTimeSeconds() }
if ($IdEspositore) { $dati['id_espositore'] = $IdEspositore }
$parte1 = ConBase64Url ($utf8.GetBytes('{"alg":"HS256","typ":"JWT"}'))
$parte2 = ConBase64Url ($utf8.GetBytes(($dati | ConvertTo-Json -Compress)))
$hmac = New-Object System.Security.Cryptography.HMACSHA256 -ArgumentList (, [byte[]]$utf8.GetBytes($env:JWT_SECRET))
$firma = ConBase64Url ($hmac.ComputeHash($utf8.GetBytes("$parte1.$parte2")))
"$parte1.$parte2.$firma"