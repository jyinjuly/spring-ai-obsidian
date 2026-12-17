
#Requires AutoHotkey v2.0
#SingleInstance Off

; ==========================================
; IDEA Navigation URI Handler
; ==========================================

if (A_Args.Length = 0) {
    ; 注册 Windows 自定义协议
    protocolKey := "HKEY_CURRENT_USER\Software\Classes\idea-nav"

    RegWrite("URL: IDEA Navigation", "REG_SZ", protocolKey, "")
    RegWrite("", "REG_SZ", protocolKey, "URL Protocol")

    commandKey := protocolKey "\shell\open\command"

    ; 将当前 AHK 脚本注册为协议处理程序
    command := '"' A_AhkPath '" "' A_ScriptFullPath '" "%1"'

    RegWrite(command, "REG_SZ", commandKey, "")

    MsgBox("IDEA Navigation 协议注册成功！`n`n现在可以使用 idea-nav:// 链接。")
    ExitApp
}

; 获取 Obsidian 传入的 URI
uri := A_Args[1]

; 将自定义协议转换为 IDEA 原生协议
if (SubStr(uri, 1, 11) = "idea-nav://") {
    uri := "jetbrains://" SubStr(uri, 12)
} else {
    MsgBox("无效的 IDEA Navigation 链接。")
    ExitApp
}

; 调用 IDEA 原生协议，执行方法导航
Run(uri)

; 等待 IDEA 主窗口
hwnd := WinWait("ahk_exe idea64.exe", , 30)

if (hwnd) {
    ; 获取 IDEA 当前窗口状态
    state := WinGetMinMax("ahk_id " hwnd)

    ; 只有最小化时才恢复窗口
    if (state = -1) {
        WinRestore("ahk_id " hwnd)
    }

    ; 激活 IDEA，不改变最大化状态
    WinActivate("ahk_id " hwnd)
    WinWaitActive("ahk_id " hwnd, , 3)
}
