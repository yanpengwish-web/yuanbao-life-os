param(
    [string]$OutputDirectory = "video-output/voiceover",
    [string]$Voice = "Microsoft Zira Desktop",
    [int]$Rate = 2
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Speech

$segments = @(
    @{
        Name = "01-title"
        Text = "Meet Yuanbao Life OS: three complete native Android apps that turn time, care, and personal finance into one calm, privacy-first life system."
    },
    @{
        Name = "02-schedule"
        Text = "Yuanbao Schedule goes far beyond a to-do list. It combines day, week, month, and four-quadrant planning with recurrence, range dates, reminders, overdue rollover, completion rules, widgets, and system-calendar integration. Its free-form notebook supports grids, drawing, images, floating text, layers, locking, and undo and redo. Even focus sessions get a delightful landscape experience."
    },
    @{
        Name = "03-life"
        Text = "Yuanbao Life remembers the small details that make real care possible: weight, vaccines, deworming, dental care, meals, places, and milestones. Each category has purpose-built inputs, fast timelines, and local backup, so pet and family care no longer disappears across chats and memory."
    },
    @{
        Name = "04-finance"
        Text = "Yuanbao Finance makes sophisticated insight understandable without demanding blind trust. Chinese O C R reads Alipay or Tonghuashun screenshots entirely on-device, and every result is reviewed before import. The app visualizes allocation and explains risk exposure, concentration, diversification, and cash buffer. It tracks five major index valuation temperatures, simulates planned contributions only on official trading days, and surfaces market and policy news. It never places trades, and it clearly discloses every model boundary."
    },
    @{
        Name = "05-codex"
        Text = "Codex with G P T five point six was the engineering environment for this product. We described behavior conversationally, and Codex inspected the existing system, made cross-layer Kotlin changes, ran Gradle, diagnosed failures, and iterated. It turned one date-picker sentence into a regression-tested state machine. It helped choose private on-device O C R with human confirmation, design an auditable portfolio policy, and make recurring contributions idempotent with a plan-and-trading-date ledger. The same loop repeatedly validated tests, builds, A P K metadata, and signing across three independent apps."
    },
    @{
        Name = "06-close"
        Text = "The result is not a prototype: all three apps build, run side by side, store data locally, export readable J S O N, and require no account, backend, or A P I key. Yuanbao Life OS makes everyday software feel complete, gentle, and truly yours."
    }
)

$resolvedOutput = [System.IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputDirectory))
[System.IO.Directory]::CreateDirectory($resolvedOutput) | Out-Null

foreach ($segment in $segments) {
    $synth = [System.Speech.Synthesis.SpeechSynthesizer]::new()
    try {
        try {
            $synth.SelectVoice($Voice)
        }
        catch {
            $culture = [System.Globalization.CultureInfo]::GetCultureInfo("en-US")
            $synth.SelectVoiceByHints(
                [System.Speech.Synthesis.VoiceGender]::Female,
                [System.Speech.Synthesis.VoiceAge]::Adult,
                0,
                $culture
            )
        }
        $synth.Rate = $Rate
        $path = Join-Path $resolvedOutput ($segment.Name + ".wav")
        $synth.SetOutputToWaveFile($path)
        $synth.Speak($segment.Text)
    }
    finally {
        $synth.Dispose()
    }
}

Get-ChildItem -LiteralPath $resolvedOutput -Filter "*.wav" |
    Sort-Object Name |
    Select-Object Name, Length, FullName
