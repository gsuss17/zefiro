@echo off
chcp 65001 >nul
cls

set "ARCHIVO=%~1"
if "%ARCHIVO%"=="" set "ARCHIVO=ejemplos\becas.zefiro"

echo ==========================================================================
echo            COMPILADOR E INTERPRETE ZEFIRO                                 
echo ==========================================================================
echo.
echo Preparando carpetas de compilacion...
if not exist gen mkdir gen
if not exist build mkdir build
if not exist out mkdir out
del /Q out\arbol_ast.* 2>nul

echo [1/5] Generando Parser y Tabla de Simbolos con CUP...
java -jar lib/java-cup-11b.jar -destdir gen -parser parser -symbols sym src/Parser.cup
if %errorlevel% neq 0 (
    echo [ERROR] Fallo al generar el parser con CUP.
    pause
    exit /b %errorlevel%
)

echo [2/5] Generando Lexer con JFlex...
java -jar lib/jflex-full-1.9.1.jar -d gen --nobak src/Lexer.flex
if %errorlevel% neq 0 (
    echo [ERROR] Fallo al generar el lexer con JFlex.
    pause
    exit /b %errorlevel%
)

echo [3/5] Compilando clases Java con codificacion UTF-8...
javac -encoding UTF-8 -d build -cp "lib/java-cup-11b-runtime.jar" src/*.java gen/*.java
if %errorlevel% neq 0 (
    echo [ERROR] Fallo en la compilacion de Java.
    pause
    exit /b %errorlevel%
)

echo [4/5] Ejecutando analisis lexico, sintactico, semantico e interprete...
echo.
java -Dfile.encoding=UTF-8 -cp "build;lib/java-cup-11b-runtime.jar" Main "%ARCHIVO%"
echo.

if exist out\arbol_ast.dot (
    echo [5/5] Generando imagen del Arbol Sintactico con Graphviz...
    where dot >nul 2>nul
    if %errorlevel% equ 0 (
        dot -Tpng out\arbol_ast.dot -o out\arbol_ast.png 2>nul
        dot -Tsvg out\arbol_ast.dot -o out\arbol_ast.svg 2>nul
        if %errorlevel% equ 0 (
            echo [EXITO] Imagenes generadas: out\arbol_ast.png y out\arbol_ast.svg
            start "" out\arbol_ast.png
        ) else (
            echo [AVISO] No se pudo sobrescribir 'out\arbol_ast.png'. Cierra el visor de imagenes antes de recompilar.
        )
    ) else (
        if exist "C:\Program Files\Graphviz\bin\dot.exe" (
            "C:\Program Files\Graphviz\bin\dot.exe" -Tpng out\arbol_ast.dot -o out\arbol_ast.png 2>nul
            "C:\Program Files\Graphviz\bin\dot.exe" -Tsvg out\arbol_ast.dot -o out\arbol_ast.svg 2>nul
            if %errorlevel% equ 0 (
                echo [EXITO] Imagenes generadas: out\arbol_ast.png y out\arbol_ast.svg
                start "" out\arbol_ast.png
            ) else (
                echo [AVISO] No se pudo sobrescribir 'out\arbol_ast.png'. Cierra el visor de imagenes antes de recompilar.
            )
        ) else (
            echo [AVISO] Graphviz no esta instalado o no esta en el PATH del sistema.
            echo El archivo 'out\arbol_ast.dot' fue creado exitosamente.
            echo Puedes visualizarlo pegando su contenido en: https://dreampuf.github.io/GraphvizOnline/
        )
    )
)

echo.
pause
