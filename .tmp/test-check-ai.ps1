# check-ai.ps1 的回归测试：在本进程内用 TcpListener 伪造火山方舟，覆盖 403 与 200 两条分支。
param([ValidateSet('overdue', 'ok')][string]$Mode = 'overdue')

$ErrorActionPreference = 'Stop'
$port = 18080
$script = 'F:\javaWeb\毕设接单\CampusRepair\tools\check-ai.ps1'

$listenerScript = {
    param($port, $mode)

    $overdue = '{"error":{"code":"AccountOverdueError","message":"The request failed because your account has an overdue balance.","param":"","type":"Forbidden"}}'

    $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
    $listener.Start()
    try {
        $served = 0
        while ($served -lt 2) {
            $client = $listener.AcceptTcpClient()
            $stream = $client.GetStream()
            $stream.ReadTimeout = 5000

            # 读请求头
            $raw = ''
            $buf = New-Object byte[] 4096
            while ($raw -notmatch "`r`n`r`n") {
                $n = $stream.Read($buf, 0, $buf.Length)
                if ($n -le 0) { break }
                $raw += [Text.Encoding]::ASCII.GetString($buf, 0, $n)
            }

            # 端口探活用的空连接：直接丢掉，不占请求名额
            if ([string]::IsNullOrWhiteSpace($raw)) {
                $client.Close()
                continue
            }

            # 读请求体
            if ($raw -match '(?im)^Content-Length:\s*(\d+)') {
                $need = [int]$Matches[1]
                $headEnd = $raw.IndexOf("`r`n`r`n") + 4
                $have = [Math]::Max(0, $raw.Length - $headEnd)
                while ($have -lt $need) {
                    $n = $stream.Read($buf, 0, $buf.Length)
                    if ($n -le 0) { break }
                    $have += $n
                }
            }

            $path = '/'
            if ($raw -match '^POST\s+(\S+)') { $path = $Matches[1] }

            if ($mode -eq 'overdue') {
                $status = '403 Forbidden'
                $body = $overdue
            } elseif ($path -like '*/embeddings*') {
                $status = '200 OK'
                $vec = (@(0.01) * 2560) -join ','
                $body = '{"object":"list","data":[{"object":"embedding","index":0,"embedding":[' + $vec + ']}],"usage":{"prompt_tokens":7,"total_tokens":7}}'
            } else {
                $status = '200 OK'
                $body = '{"id":"fake","choices":[{"index":0,"message":{"role":"assistant","content":"hi"},"finish_reason":"stop"}],"usage":{"prompt_tokens":3,"completion_tokens":1,"total_tokens":4}}'
            }

            $bytes = [Text.Encoding]::UTF8.GetBytes($body)
            $head = "HTTP/1.1 $status`r`nContent-Type: application/json`r`nContent-Length: $($bytes.Length)`r`nConnection: close`r`n`r`n"
            $headBytes = [Text.Encoding]::ASCII.GetBytes($head)
            $stream.Write($headBytes, 0, $headBytes.Length)
            $stream.Write($bytes, 0, $bytes.Length)
            $stream.Flush()
            $client.Close()
            $served++
        }
    }
    finally {
        $listener.Stop()
    }
}

$rs = [powershell]::Create()
[void]$rs.AddScript($listenerScript.ToString()).AddArgument($port).AddArgument($Mode)
$handle = $rs.BeginInvoke()

# 等端口就绪
$ready = $false
for ($i = 0; $i -lt 40; $i++) {
    try {
        $c = [System.Net.Sockets.TcpClient]::new()
        $c.Connect('127.0.0.1', $port)
        $c.Close()
        $ready = $true
        break
    } catch {
        Start-Sleep -Milliseconds 100
    }
}
if (-not $ready) { throw '假服务器未能启动' }

Write-Host "===== mode=$Mode =====" -ForegroundColor Cyan
try {
    & $script -BaseUrl "http://127.0.0.1:$port" -NoPause 6>&1 | Out-String | Write-Host
}
finally {
    try { $rs.Stop() } catch { }
    try { [void]$rs.EndInvoke($handle) } catch { }
    $rs.Dispose()
}
