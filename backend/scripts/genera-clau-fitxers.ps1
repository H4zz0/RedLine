# Crea la clau de desenvolupament per xifrar els fitxers (C01) i la desa a la variable
# d'entorn REDLINE_FILE_KEYSET de l'usuari de Windows. No la mostra ni l'escriu a cap fitxer.
#
# Us, des de l'arrel del repositori:
#   powershell -ExecutionPolicy Bypass -File backend\scripts\genera-clau-fitxers.ps1
#
# Cada ordinador te la seva clau. Si es perd, els fitxers xifrats amb ella no es poden recuperar.

$name = 'REDLINE_FILE_KEYSET'
if ([Environment]::GetEnvironmentVariable($name, 'User')) {
    Write-Host "$name ja existeix. No es canvia, perque els fitxers ja xifrats deixarien de poder-se llegir."
    exit 0
}

$random = [Security.Cryptography.RandomNumberGenerator]::Create()
$key = New-Object byte[] 32
$random.GetBytes($key)
$idBytes = New-Object byte[] 4
$random.GetBytes($idBytes)
$keyId = [BitConverter]::ToUInt32($idBytes, 0) -band 0x7FFFFFFF
if ($keyId -eq 0) { $keyId = 1 }

# Format de Tink per a una clau AES256_GCM: camp 3 (0x1A), longitud 32 (0x20) i la clau.
$value = [Convert]::ToBase64String([byte[]](@(0x1A, 0x20) + $key))
$keyset = '{"primaryKeyId":' + $keyId + ',"key":[{"keyData":{' +
    '"typeUrl":"type.googleapis.com/google.crypto.tink.AesGcmKey",' +
    '"value":"' + $value + '","keyMaterialType":"SYMMETRIC"},' +
    '"status":"ENABLED","keyId":' + $keyId + ',"outputPrefixType":"TINK"}]}'

[Environment]::SetEnvironmentVariable($name, $keyset, 'User')
Write-Host "$name creada. Tanca i torna a obrir el terminal i l'IDE perque la vegin."