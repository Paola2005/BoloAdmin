$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
$OutputEncoding = [Console]::OutputEncoding
$base = 'http://localhost:8080'
$mysql = 'C:\mysql\bin\mysql.exe'
$suffix = Get-Date -Format 'yyyyMMddHHmmss'
$correo = "flujo.qa.$suffix@boloadmin.test"
$clave = 'Flujo123!'
$nombre = "Usuario Flujo $suffix"
$telefono = '3' + (Get-Random -Minimum 100000000 -Maximum 999999999)
$telefono2 = '3' + (Get-Random -Minimum 100000000 -Maximum 999999999)
$fechaCliente = (Get-Date).AddDays(200 + (Get-Random -Minimum 1 -Maximum 90)).ToString('yyyy-MM-dd')
$fechaAdmin = (Get-Date).AddDays(320 + (Get-Random -Minimum 1 -Maximum 90)).ToString('yyyy-MM-dd')
$codigoPista = "P-QA-$suffix"
$nombreTarifa = "Tarifa QA $suffix"
$nombreCliente = "Cliente QA $suffix"
$correoCliente = "clienteqa.$suffix@boloadmin.test"
$resultados = @()

function Assert-Step {
    param([string]$Nombre, [bool]$Ok, [string]$Detalle = '')
    $estado = if ($Ok) { 'PASS' } else { 'FAIL' }
    $linea = "$estado | $Nombre"
    if ($Detalle) { $linea += " | $Detalle" }
    $script:resultados += $linea
    Write-Output $linea
}

function Obtener-Token {
    param($Session, [string]$Url)
    $pagina = Invoke-WebRequest -Uri $Url -WebSession $Session -UseBasicParsing
    $token = [regex]::Match($pagina.Content, 'name="_csrf" value="([^"]+)"').Groups[1].Value
    if (-not $token) { throw "No se encontró CSRF en $Url" }
    return $token
}

function Login {
    param([string]$Correo, [string]$Clave)
    $null = Invoke-WebRequest -Uri "$base/login" -SessionVariable sesion -UseBasicParsing
    $token = Obtener-Token $sesion "$base/login"
    $respuesta = Invoke-WebRequest -Uri "$base/login" -Method Post -WebSession $sesion `
        -Body @{ username = $Correo; password = $Clave; _csrf = $token } -UseBasicParsing
    if ($respuesta.StatusCode -ne 200) { throw "Login falló para $Correo" }
    return $sesion
}

function Post-Form {
    param($Session, [string]$Url, [string]$CsrfUrl, [hashtable]$Body)
    $token = Obtener-Token $Session $CsrfUrl
    $cuerpo = @{}
    foreach ($clave in $Body.Keys) { $cuerpo[$clave] = $Body[$clave] }
    $cuerpo['_csrf'] = $token
    return Invoke-WebRequest -Uri $Url -Method Post -WebSession $Session -Body $cuerpo -UseBasicParsing
}

function Codigo-Reserva {
    param([string]$Contenido)
    $match = [regex]::Match($Contenido, 'RES-[0-9A-F]{10}')
    if ($match.Success) { return $match.Value }
    return ''
}

function Sql {
    param([string]$Consulta)
    $anterior = $ErrorActionPreference
    $ErrorActionPreference = 'SilentlyContinue'
    $salida = & $mysql -u boloadmin -pboloadmin -D boloadmin -N -B -e $Consulta 2>&1 |
        Where-Object { $_ -is [string] -and $_ -notmatch 'Warning' }
    $ErrorActionPreference = $anterior
    return $salida
}

$pistaDisponible = (Sql "SELECT id_pista FROM pistas WHERE estado='DISPONIBLE' ORDER BY id_pista LIMIT 1").Trim()
$tarifaActiva = (Sql "SELECT id_tarifa FROM tarifas WHERE activa=TRUE ORDER BY id_tarifa LIMIT 1").Trim()
if (-not $pistaDisponible -or -not $tarifaActiva) { throw 'No hay pista disponible o tarifa activa en la base de desarrollo.' }

function Estado-Http {
    param($Session, [string]$Url)
    try {
        $r = Invoke-WebRequest -Uri $Url -WebSession $Session -UseBasicParsing -ErrorAction Stop
        return $r.StatusCode
    } catch {
        return [int]$_.Exception.Response.StatusCode
    }
}

Write-Output "=== Verificación integral del flujo BoloAdmin ($suffix) ==="

# ---------------------------------------------------------------- PUBLIC
$landing = Invoke-WebRequest -Uri "$base/" -UseBasicParsing
Assert-Step "Landing pública carga" ($landing.StatusCode -eq 200 -and $landing.Content -match 'RESERVAR AHORA')

$null = Invoke-WebRequest -Uri "$base/registro" -SessionVariable publico -UseBasicParsing
Assert-Step "Formulario público de registro" ($publico -ne $null)
$invalido = Post-Form $publico "$base/registro" "$base/registro" @{
    nombre = 'Inválido'; correo = 'correo-invalido'; clave = '123'; telefono = '3000000000'
}
Assert-Step "Registro rechaza correo/clave inválidos" ($invalido.Content -match 'correo|clave')

$registro = Post-Form $publico "$base/registro" "$base/registro" @{
    nombre = $nombre; correo = $correo; clave = $clave; telefono = $telefono
}
Assert-Step "Registro público crea cuenta" ($registro.BaseResponse.ResponseUri.AbsoluteUri -match 'login\?registro')

# ------------------------------------------------------- SAVED REQUEST
$null = Invoke-WebRequest -Uri "$base/reservas" -SessionVariable invitado -UseBasicParsing
$tokenInvitado = Obtener-Token $invitado "$base/login"
$loginPublico = Invoke-WebRequest -Uri "$base/login" -Method Post -WebSession $invitado `
    -Body @{ username = $correo; password = $clave; _csrf = $tokenInvitado } -UseBasicParsing
Assert-Step "Login respeta URL guardada (/reservas)" ($loginPublico.BaseResponse.ResponseUri.AbsoluteUri -match '/reservas')

$cliente = $invitado
$dashCliente = Invoke-WebRequest -Uri "$base/dashboard" -WebSession $cliente -UseBasicParsing
Assert-Step "Portal del cliente" ($dashCliente.Content -match 'Portal de')
$formReserva = Invoke-WebRequest -Uri "$base/reservas" -WebSession $cliente -UseBasicParsing
Assert-Step "Formulario de reserva del cliente" ($formReserva.Content -match 'pistaId' -and $formReserva.Content -match 'tarifaId')

$reservaCliente = Post-Form $cliente "$base/reservas" "$base/reservas" @{
    pistaId = $pistaDisponible; tarifaId = $tarifaActiva; fecha = $fechaCliente; horaInicio = '18:00'
}
$codigoCliente = Codigo-Reserva $reservaCliente.Content
Assert-Step "Cliente crea reserva" ($codigoCliente -ne '') $codigoCliente
$idClienteReserva = (Sql "SELECT id_reserva FROM reservas WHERE codigo='$codigoCliente'").Trim()
$listaCliente = Invoke-WebRequest -Uri "$base/reservas" -WebSession $cliente -UseBasicParsing
Assert-Step "Reserva aparece en historial del cliente" ($listaCliente.Content -match $codigoCliente)

$cancelar = Post-Form $cliente "$base/reservas/$idClienteReserva/cancelar" "$base/reservas" @{}
$listaCancelada = Invoke-WebRequest -Uri "$base/reservas" -WebSession $cliente -UseBasicParsing
Assert-Step "Cliente cancela reserva y conserva historial" ($listaCancelada.Content -match 'CANCELADA')

# ---------------------------------------------------------------- ADMIN
$admin = Login 'admin@boloadmin.test' 'admin123'
$dashAdmin = Invoke-WebRequest -Uri "$base/dashboard" -WebSession $admin -UseBasicParsing
Assert-Step "Panel administrativo" ($dashAdmin.Content -match 'Control total de tu')

$nuevaPista = Invoke-WebRequest -Uri "$base/pistas/nueva" -WebSession $admin -UseBasicParsing
Assert-Step "Formulario alta pista" ($nuevaPista.Content -match 'codigo')
$crearPista = Post-Form $admin "$base/pistas" "$base/pistas/nueva" @{
    codigo = $codigoPista; capacidad = '5'; estado = 'DISPONIBLE'; descripcion = 'Pista QA flujo completo'
}
$listadoPistas = Invoke-WebRequest -Uri "$base/pistas" -WebSession $admin -UseBasicParsing
Assert-Step "Admin crea pista" ($listadoPistas.Content -match $codigoPista) $codigoPista

$nuevaTarifa = Invoke-WebRequest -Uri "$base/tarifas/nueva" -WebSession $admin -UseBasicParsing
Assert-Step "Formulario alta tarifa" ($nuevaTarifa.Content -match 'duracionMinutos')
$crearTarifa = Post-Form $admin "$base/tarifas" "$base/tarifas/nueva" @{
    nombre = $nombreTarifa; duracionMinutos = '45'; precio = '30000.00'; activa = 'on'
}
$listadoTarifas = Invoke-WebRequest -Uri "$base/tarifas" -WebSession $admin -UseBasicParsing
Assert-Step "Admin crea tarifa" ($listadoTarifas.Content -match [regex]::Escape($nombreTarifa))

$nuevoCliente = Invoke-WebRequest -Uri "$base/clientes/nuevo" -WebSession $admin -UseBasicParsing
Assert-Step "Formulario alta cliente" ($nuevoCliente.Content -match 'telefono')
$crearCliente = Post-Form $admin "$base/clientes" "$base/clientes/nuevo" @{
    nombre = $nombreCliente; telefono = $telefono2; correo = $correoCliente
}
$listadoClientes = Invoke-WebRequest -Uri "$base/clientes" -WebSession $admin -UseBasicParsing
Assert-Step "Admin crea cliente" ($listadoClientes.Content -match [regex]::Escape($nombreCliente))

$idClienteQA = (Sql "SELECT id_cliente FROM clientes WHERE correo='$correo'").Trim()
$nuevaReserva = Invoke-WebRequest -Uri "$base/recepcion/reservas/nueva" -WebSession $admin -UseBasicParsing
Assert-Step "Formulario alta reserva recepción" ($nuevaReserva.Content -match 'clienteId' -and $nuevaReserva.Content -match 'jugadores')
$crearReserva = Post-Form $admin "$base/recepcion/reservas" "$base/recepcion/reservas/nueva" @{
    clienteId = $idClienteQA; pistaId = $pistaDisponible; tarifaId = $tarifaActiva; fecha = $fechaAdmin
    horaInicio = '10:00'; horaFin = '11:00'; jugadores = '2'
}
$codigoAdmin = Codigo-Reserva $crearReserva.Content
Assert-Step "Recepción crea reserva" ($codigoAdmin -ne '') $codigoAdmin
$idReservaAdmin = (Sql "SELECT id_reserva FROM reservas WHERE codigo='$codigoAdmin'").Trim()
$detalleReserva = Invoke-WebRequest -Uri "$base/recepcion/reservas/$idReservaAdmin" -WebSession $admin -UseBasicParsing
Assert-Step "Detalle muestra estado de pago y enlace admin" ($detalleReserva.Content -match 'Estado de pago' -and $detalleReserva.Content -match 'Ver pagos y saldo')

$usuarios = Invoke-WebRequest -Uri "$base/usuarios" -WebSession $admin -UseBasicParsing
Assert-Step "Admin consulta usuarios" ($usuarios.Content -match 'usuarios|Usuarios')

# ---------------------------------------------------------------- CAJERO
# El cobro se registra antes de finalizar el turno: una reserva FINALIZADA
# ya no admite pagos nuevos (regla añadida en la auditoría).
$cajero = Login 'cajero@boloadmin.test' 'caja123'
$listaPagos = Invoke-WebRequest -Uri "$base/pagos" -WebSession $cajero -UseBasicParsing
Assert-Step "Cajero consulta pagos" ($listaPagos.StatusCode -eq 200)
$pagoCero = Post-Form $cajero "$base/pagos" "$base/pagos/nuevo" @{
    reservaId = $idReservaAdmin; valor = '0.00'; medioPago = 'EFECTIVO'
}
Assert-Step "Pago cero rechazado en UI" ($pagoCero.Content -match 'mayor que cero')
$pago1 = Post-Form $cajero "$base/pagos" "$base/pagos/nuevo" @{
    reservaId = $idReservaAdmin; valor = '20000.00'; medioPago = 'EFECTIVO'
}
Assert-Step "Cajero registra abono parcial" ($pago1.Content -match 'Abono parcial')
$pago2 = Post-Form $cajero "$base/pagos" "$base/pagos/nuevo" @{
    reservaId = $idReservaAdmin; valor = '25000.00'; medioPago = 'TRANSFERENCIA'
}
Assert-Step "Cajero completa pago" ($pago2.Content -match 'Pagada' -and $pago2.Content -match '45000')
$porReserva = Invoke-WebRequest -Uri "$base/pagos/reserva/$idReservaAdmin" -WebSession $cajero -UseBasicParsing
Assert-Step "Consulta por reserva con dos abonos" ($porReserva.Content -match '20000' -and $porReserva.Content -match '25000')

# ---------------------------------------------------------- COORDINADOR
$coordinador = Login 'coordinador@boloadmin.test' 'coord123'
$panelTurnos = Invoke-WebRequest -Uri "$base/turnos" -WebSession $coordinador -UseBasicParsing
Assert-Step "Coordinador consulta turnos" ($panelTurnos.Content -match 'Turnos|turnos')
$iniciar = Post-Form $coordinador "$base/turnos/iniciar/$idReservaAdmin" "$base/turnos" @{}
$idTurno = (Sql "SELECT id_turno FROM turnos_juego WHERE id_reserva=$idReservaAdmin").Trim()
Assert-Step "Coordinador inicia turno" ($idTurno -ne '') $idTurno
$finalizar = Post-Form $coordinador "$base/turnos/$idTurno/finalizar" "$base/turnos" @{}
$estadoTurno = (Sql "SELECT estado FROM turnos_juego WHERE id_turno=$idTurno").Trim()
Assert-Step "Coordinador finaliza turno" ($estadoTurno -eq 'FINALIZADO') $estadoTurno

# ---------------------------------------------------------------- GERENTE
$gerente = Login 'gerente@boloadmin.test' 'gerente123'
foreach ($ruta in @('ingresos', 'reservas', 'ocupacion')) {
    $r = Invoke-WebRequest -Uri "$base/reportes/$ruta" -WebSession $gerente -UseBasicParsing
    Assert-Step "Gerente abre reporte $ruta" ($r.StatusCode -eq 200)
}
$ingresosHoy = (Get-Date -Format 'yyyy-MM-dd')
$rangoInvalido = Invoke-WebRequest -Uri "$base/reportes/ingresos?desde=2027-12-31&hasta=2027-01-01" -WebSession $gerente -UseBasicParsing
Assert-Step "Reporte rechaza rango invertido" ($rangoInvalido.Content -match 'fecha inicial')

# ------------------------------------------------------------------ RBAC
Assert-Step "Gerente no entra a pagos" ((Estado-Http $gerente "$base/pagos") -eq 403)
Assert-Step "Cajero no entra a reportes" ((Estado-Http $cajero "$base/reportes/ingresos") -eq 403)
$recepcion = Login 'recepcion@boloadmin.test' 'recep123'
Assert-Step "Recepción no entra a pagos" ((Estado-Http $recepcion "$base/pagos") -eq 403)
Assert-Step "Cliente no entra a pagos" ((Estado-Http $cliente "$base/pagos") -eq 403)
Assert-Step "Cajero sí entra a pagos" ((Estado-Http $cajero "$base/pagos") -eq 200)
Assert-Step "Admin sí entra a reportes" ((Estado-Http $admin "$base/reportes/ocupacion") -eq 200)

$landingFinal = Invoke-WebRequest -Uri "$base/" -UseBasicParsing
Assert-Step "Landing sigue disponible al final" ($landingFinal.StatusCode -eq 200)

$fallos = ($resultados | Where-Object { $_ -like 'FAIL*' }).Count
$resumen = "RESUMEN | PASS=$(($resultados | Where-Object { $_ -like 'PASS*' }).Count) | FAIL=$fallos"
$datos = "DATOS | cliente=$correo | reservaCliente=$codigoCliente | reservaAdmin=$codigoAdmin | pista=$codigoPista | tarifa=$nombreTarifa | fechaCliente=$fechaCliente | fechaAdmin=$fechaAdmin"
Write-Output $resumen
Write-Output $datos
$salida = Join-Path (Get-Location) 'docs\evidencias\flujo-completo\verificacion-flujo.txt'
[System.IO.File]::WriteAllLines($salida, (@($resultados) + @($resumen, $datos)), [System.Text.UTF8Encoding]::new($false))
