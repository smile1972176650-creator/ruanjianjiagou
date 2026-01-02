@echo off
chcp 65001 >nul
echo ========================================
echo 更新音乐URL为MP3格式
echo ========================================
echo.
echo 此脚本将帮助您更新 DataManager.java 中的音乐URL
echo 将 .mgg 格式改为 .mp3 格式
echo.
echo 请确保：
echo 1. MP3文件已复制到 src\main\resources\static\music\ 目录
echo 2. 文件名与代码中的名称匹配
echo.
pause
echo.
echo 正在更新 DataManager.java...
echo.

REM 这里可以添加自动替换的代码，但为了安全，建议手动更新
echo 请手动打开 DataManager.java 文件
echo 找到以下三行，将 .mgg 改为 .mp3：
echo.
echo /music/逃跑计划 - 夜空中最亮的星.mgg  →  /music/逃跑计划 - 夜空中最亮的星.mp3
echo /music/赵雷 - 成都.mgg  →  /music/赵雷 - 成都.mp3
echo /music/BEYOND - 海阔天空.mgg  →  /music/BEYOND - 海阔天空.mp3
echo.
echo 更新完成后，请运行：
echo mvn clean compile
echo.
pause

