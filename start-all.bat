@echo off
chcp 65001 >nul
setlocal
set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"

echo 项目根目录: %ROOT%
echo 将依次打开三个新窗口：my-agent -^> java-backend -^> frontend
echo.

start "my-agent (8000)" cmd /k "cd /d "%ROOT%\my-agent" && call conda activate Agent310 && echo === my-agent FastAPI :8000 [conda: Agent310] === && python -m api.main"
timeout /t 1 /nobreak >nul

start "java-backend (8080)" cmd /k "cd /d "%ROOT%\java-backend" && echo === java-backend Spring Boot :8080 === && mvn spring-boot:run"
timeout /t 1 /nobreak >nul

start "frontend (5173)" cmd /k "cd /d "%ROOT%\frontend" && echo === frontend Vite :5173 === && npm run dev"

echo.
echo 已启动三个服务窗口。
echo   my-agent:     http://localhost:8000
echo   java-backend: http://localhost:8080/api
echo   frontend:     http://localhost:5173
echo 关闭对应窗口即可停止该服务。
pause
