@echo off
chcp 65001 >nul
echo 正在编译项目...
if not exist "out" mkdir out
javac -d out -encoding UTF-8 -sourcepath src/main/java src/main/java/com/yinyue/space/**/*.java
if %errorlevel% == 0 (
    echo 编译成功！
    echo 运行程序请执行: java -cp out com.yinyue.space.ui.MainFrame
) else (
    echo 编译失败，请检查错误信息
)
pause

