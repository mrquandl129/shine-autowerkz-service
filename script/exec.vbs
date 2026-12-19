Set shell = CreateObject("WScript.Shell")

' Popup asking first time if user wants to run the Shine Autowerkz Server
choice = MsgBox("Run Shine Autowerkz Server?", vbYesNo + vbQuestion, "Shine Autowerkz Server Launcher")

If choice = vbYes Then
    ' Run file bat
    shell.Run "exec.bat", 1, False
End If