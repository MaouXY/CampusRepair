#Requires -Version 5.1
<#
.SYNOPSIS
    火山方舟 AI 连通性体检：区分「账号欠费」「模型未开通/已下线」「API Key 失效」「网络不通」。

.DESCRIPTION
    对 /embeddings 和 /chat/completions 各打一次真实请求，打印 HTTP 状态与原始错误码，
    并给出可直接执行的结论。只做网络探测，不写库、不改配置、不产生业务数据。

.EXAMPLE
    pwsh tools/check-ai.ps1

.EXAMPLE
    # 想试别的模型（会同时校验向量维度是否与 application.yaml 一致）
    pwsh tools/check-ai.ps1 -EmbeddingModel doubao-embedding-large-text-250515
#>
[CmdletBinding()]
param(
    [string]$ApiKey,
    [string]$BaseUrl = 'https://ark.cn-beijing.volces.com/api/v3',
    [string]$EmbeddingModel = 'doubao-embedding-text-240715',
    [string]$ChatModel = 'doubao-seed-2-0-lite-260428',
    [int]$TimeoutSeconds = 60,
    # 结束时等你按回车（窗口直接运行时很有用；管道/非交互环境自动跳过）
    [switch]$NoPause
)

$ErrorActionPreference = 'Stop'
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
} catch {
    # 新版 .NET 已忽略该项，失败不影响
}

# ---------------------------------------------------------------- 读错误响应（5.1 / 7 通用）
function Get-HttpStatus {
    param($ErrorRecord)
    $response = $null
    try { $response = $ErrorRecord.Exception.Response } catch { return $null }
    if (-not $response) { return $null }
    try { return [int]$response.StatusCode } catch { return $null }
}

function Get-HttpErrorBody {
    param($ErrorRecord)

    # ① PowerShell 已经帮我们抓好 body（5.1 与 7 都可用）
    try {
        if ($ErrorRecord.ErrorDetails -and $ErrorRecord.ErrorDetails.Message) {
            return [string]$ErrorRecord.ErrorDetails.Message
        }
    } catch { }

    $response = $null
    try { $response = $ErrorRecord.Exception.Response } catch { return $null }
    if (-not $response) { return $null }

    # ② PS 7：HttpResponseMessage，内容在 Content.ReadAsStringAsync()
    try {
        if ($response.PSObject.Properties.Name -contains 'Content' -and
            $response.Content.PSObject.Methods.Name -contains 'ReadAsStringAsync') {
            return $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        }
    } catch { }

    # ③ PS 5.1：HttpWebResponse，内容要自己读流
    try {
        if ($response.PSObject.Methods.Name -contains 'GetResponseStream') {
            $stream = $response.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($stream, [Text.Encoding]::UTF8)
            $text = $reader.ReadToEnd()
            $reader.Close()
            return $text
        }
    } catch { }

    return $null
}

# ---------------------------------------------------------------- 取配置
$yamlPath = Join-Path $PSScriptRoot '..\CampusRepairApi\src\main\resources\application.yaml'
$configuredDimension = $null

if (Test-Path $yamlPath) {
    $yaml = Get-Content $yamlPath -Raw -Encoding UTF8

    if (-not $ApiKey) {
        $match = [regex]::Match($yaml, 'APP_RAG_EMBEDDING_API_KEY:([^}\r\n]+)\}')
        if ($match.Success) { $ApiKey = $match.Groups[1].Value.Trim() }
    }
    if (-not $PSBoundParameters.ContainsKey('EmbeddingModel')) {
        $match = [regex]::Match($yaml, 'APP_RAG_EMBEDDING_MODEL:([^}\r\n]+)\}')
        if ($match.Success) { $EmbeddingModel = $match.Groups[1].Value.Trim() }
    }
    if (-not $PSBoundParameters.ContainsKey('ChatModel')) {
        $match = [regex]::Match($yaml, 'APP_AI_MODEL:([^}\r\n]+)\}')
        if ($match.Success) { $ChatModel = $match.Groups[1].Value.Trim() }
    }
    $match = [regex]::Match($yaml, 'APP_RAG_EMBEDDING_DIMENSION:(\d+)')
    if ($match.Success) { $configuredDimension = [int]$match.Groups[1].Value }
}

if (-not $ApiKey) {
    Write-Host '未取到 API Key：请设置 $env:APP_RAG_EMBEDDING_API_KEY 或传 -ApiKey。' -ForegroundColor Red
    exit 2
}

# ---------------------------------------------------------------- 探测
function Invoke-ArkProbe {
    param(
        [string]$Name,
        [string]$Path,
        [string]$Body
    )

    $uri = "$BaseUrl$Path"
    $headers = @{ Authorization = "Bearer $ApiKey" }
    $result = [ordered]@{
        Name    = $Name
        Http    = $null
        Code    = ''
        Message = ''
        Extra   = ''
    }

    try {
        $response = Invoke-WebRequest -Uri $uri -Method Post -Headers $headers `
            -ContentType 'application/json; charset=utf-8' `
            -Body ([Text.Encoding]::UTF8.GetBytes($Body)) `
            -TimeoutSec $TimeoutSeconds -UseBasicParsing
        $result.Http = [int]$response.StatusCode
        $result.Code = 'OK'
        $payload = $null
        try { $payload = $response.Content | ConvertFrom-Json } catch { }
        return @{ Result = $result; Payload = $payload }
    }
    catch {
        $result.Http = Get-HttpStatus -ErrorRecord $_
        $result.Message = $_.Exception.Message

        if ($null -eq $result.Http) {
            # 连 TCP/TLS 都没建起来：DNS / 网络 / 代理问题，与账号和模型无关
            $result.Code = 'NO_RESPONSE'
        } else {
            $text = Get-HttpErrorBody -ErrorRecord $_
            if ($text) {
                try {
                    $parsed = $text | ConvertFrom-Json
                    if ($parsed.error) {
                        $result.Code = [string]$parsed.error.code
                        $result.Message = [string]$parsed.error.message
                        $result.Extra = [string]$parsed.error.type
                    } else {
                        $result.Code = 'HTTP_ERROR'
                        $result.Message = $text
                    }
                } catch {
                    $result.Code = 'HTTP_ERROR'
                    $result.Message = $text
                }
            } else {
                $result.Code = 'HTTP_ERROR'
            }
        }
        return @{ Result = $result; Payload = $null }
    }
}

function Write-ProbeResult {
    param($Probe)

    $color = if ($Probe.Http -eq 200) { 'Green' } else { 'Yellow' }
    $http = if ($null -eq $Probe.Http) { '-' } else { $Probe.Http }
    Write-Host ("[{0}] HTTP {1}  code={2}  {3}" -f $Probe.Name, $http, $Probe.Code, $Probe.Extra) -ForegroundColor $color
    if ($Probe.Message) {
        $cut = if ($Probe.Message.Length -gt 220) { $Probe.Message.Substring(0, 220) + '...' } else { $Probe.Message }
        Write-Host "       $cut" -ForegroundColor DarkGray
    }
}

# ---------------------------------------------------------------- 主流程（任何异常都不许静默吞掉）
$pauseAtEnd = (-not $NoPause) -and ($Host.Name -eq 'ConsoleHost') -and (-not [Console]::IsInputRedirected)

try {
    Write-Host ''
    Write-Host "基础地址 : $BaseUrl"
    Write-Host "向量模型 : $EmbeddingModel"
    Write-Host "对话模型 : $ChatModel"
    $keyTail = $ApiKey.Substring([Math]::Max(0, $ApiKey.Length - 4))
    $keyHead = $ApiKey.Substring(0, [Math]::Min(8, $ApiKey.Length))
    Write-Host ("Key      : {0}...{1}（长度 {2}）" -f $keyHead, $keyTail, $ApiKey.Length)
    if ($configuredDimension) { Write-Host "配置维度 : $configuredDimension（application.yaml）" }
    Write-Host ''

    $embeddingProbe = Invoke-ArkProbe -Name 'embeddings' -Path '/embeddings' -Body (@{
            model = $EmbeddingModel
            input = @('空调不制冷怎么办')
        } | ConvertTo-Json -Depth 5 -Compress)

    $chatProbe = Invoke-ArkProbe -Name 'chat' -Path '/chat/completions' -Body (@{
            model      = $ChatModel
            messages   = @(@{ role = 'user'; content = 'hi' })
            max_tokens = 8
        } | ConvertTo-Json -Depth 5 -Compress)

    Write-ProbeResult $embeddingProbe.Result
    Write-ProbeResult $chatProbe.Result
    Write-Host ''

    # ---------------- 维度校验
    if ($embeddingProbe.Payload -and $embeddingProbe.Payload.data) {
        $actualDimension = @($embeddingProbe.Payload.data[0].embedding).Count
        $usage = $embeddingProbe.Payload.usage
        Write-Host ("向量维度 : 实际 {0}" -f $actualDimension) -ForegroundColor Green
        if ($configuredDimension -and $actualDimension -ne $configuredDimension) {
            Write-Host ("!! 与 application.yaml 的 {0} 不一致。" -f $configuredDimension) -ForegroundColor Red
            Write-Host '   改模型前务必先设 APP_RAG_MILVUS_RECREATE_ON_DIMENSION_MISMATCH=false，' -ForegroundColor Red
            Write-Host '   否则启动时会自动 drop 整个 campus_repair_knowledge 集合，196 个切片需全量重灌。' -ForegroundColor Red
        }
        if ($usage) { Write-Host ("token 用量: prompt={0}" -f $usage.prompt_tokens) -ForegroundColor DarkGray }
        Write-Host ''
    }

    # ---------------- 结论
    Write-Host '---------------- 结论 ----------------' -ForegroundColor Cyan

    $embeddingOk = $embeddingProbe.Result.Http -eq 200
    $chatOk = $chatProbe.Result.Http -eq 200
    $allCodes = @($embeddingProbe.Result.Code, $chatProbe.Result.Code)

    if ($embeddingOk -and $chatOk) {
        Write-Host '两个接口都通。AI 能力可用，无需改任何配置。' -ForegroundColor Green
    } elseif ($allCodes -contains 'AccountOverdueError') {
        Write-Host '账号欠费（AccountOverdueError / Forbidden）。' -ForegroundColor Yellow
        Write-Host '  模型本身没问题，充值或结清欠费后立即恢复，代码与配置都不用动。' -ForegroundColor Yellow
        Write-Host '  入口：https://console.volcengine.com/finance/  → 费用中心 / 账单' -ForegroundColor DarkGray
    } elseif ($allCodes -contains 'InvalidEndpointOrModel.NotFound' -or $allCodes -contains 'ModelNotOpen') {
        Write-Host '模型不存在或未开通——这才是真正的「模型下架」。' -ForegroundColor Red
        Write-Host '  到 开通管理 里确认该模型是否已下线；需要换模型。' -ForegroundColor Red
    } elseif ($embeddingOk -and -not $chatOk) {
        Write-Host '只有对话模型失败：多半是该 chat 模型未开通或已被替代，换 APP_AI_MODEL 即可。' -ForegroundColor Yellow
    } elseif ($chatOk -and -not $embeddingOk) {
        Write-Host '只有向量模型失败：账号有余额，问题在 embedding 模型本身（未开通 / 下线 / 不支持该 endpoint）。' -ForegroundColor Yellow
        Write-Host '  候选替换：doubao-embedding-large-text-250515（注意维度变化要重建集合）' -ForegroundColor DarkGray
    } elseif ($allCodes -contains 'NO_RESPONSE') {
        Write-Host '连不上火山方舟：本机网络 / 代理 / DNS 问题，不是账号和模型的问题。' -ForegroundColor Red
    } elseif ($allCodes -contains 'AuthenticationError' -or $allCodes -contains 'InvalidApiKey') {
        Write-Host 'API Key 无效或已删除，去 控制台 → API Key 管理 核对。' -ForegroundColor Yellow
    } else {
        Write-Host ('未识别的失败：embeddings={0} / chat={1}，把上面两行原始输出发给开发者。' -f $embeddingProbe.Result.Code, $chatProbe.Result.Code) -ForegroundColor Yellow
    }
    Write-Host ''
}
catch {
    Write-Host ''
    Write-Host '脚本自身出错（不是接口的问题）：' -ForegroundColor Red
    Write-Host ("  {0}" -f $_.Exception.Message) -ForegroundColor Red
    Write-Host ("  位置: {0}" -f $_.InvocationInfo.PositionMessage) -ForegroundColor DarkGray
}
finally {
    if ($pauseAtEnd) {
        Write-Host '按回车键退出 ...' -ForegroundColor DarkGray
        try { $null = Read-Host } catch { }
    }
}
