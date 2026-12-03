import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java_cup.runtime.Symbol;

/**
 * Punto de entrada del compilador e intérprete Zefiro.
 * Coordina las 5 fases: léxico, sintáctico, semántico, exportación del Árbol de Sintaxis Abstracta (AST) y ejecución.
 */
public class Main {
    public static void main(String[] args) {
        String archivoFuente = "ejemplos/becas.zefiro"; // Archivo por defecto si no se pasa ninguno por consola
        boolean soloCompilar = false;          // Si es true, omite la fase de ejecución

        // Permite pasar otro archivo .zefiro y/o la bandera --solo-compilar
        for (String arg : args) {
            if ("--solo-compilar".equals(arg)) {
                soloCompilar = true;
            } else {
                archivoFuente = arg;
            }
        }

        File archivo = new File(archivoFuente);
        if (!archivo.exists()) {
            System.err.println("Error: No se encontró el archivo fuente: " + archivoFuente);
            return; // Aborta si el archivo no existe
        }

        int totalTokensValidos = 0;
        List<String> erroresLexicosLista = new ArrayList<>(); // Acumula mensajes detallados de errores léxicos
        int erroresLexicosTotal = 0;

        // ======================================================================
        // FASE 1: ANÁLISIS LÉXICO (TABLA DE TOKENS)
        // ======================================================================
        System.out.println("==========================================================================");
        System.out.println("                        FASE 1: ANÁLISIS LÉXICO                           ");
        System.out.println("==========================================================================");
        System.out.printf("%-8s | %-8s | %-22s | %-30s%n", "LÍNEA", "COLUMNA", "TOKEN", "LEXEMA");
        System.out.println("--------------------------------------------------------------------------");

        // Se abre una primera lectura en UTF-8 (Formato de Transformación Unicode de 8 bits) para listar tokens
        try (InputStreamReader readerLex = new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8)) {
            Lexer lexerPrueba = new Lexer(readerLex);
            Symbol s;

            // Recorre token por token hasta Fin de Archivo (EOF); si llega sym.error lo registra como error léxico
            while ((s = lexerPrueba.next_token()) != null && s.sym != sym.EOF) {
                String lexema = (s.value != null) ? s.value.toString() : "";
                // Escapa saltos y tabuladores para que la tabla en consola no se desalinee
                String lexemaVisual = lexema.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
                String nombreToken;

                if (s.sym == sym.error) {
                    nombreToken = "ERROR_LEXICO";
                    String motivo = diagnosticarErrorLexico(lexema);
                    erroresLexicosLista.add(String.format("Línea %-3d | Columna %-3d | %s: '%s'",
                                            s.left, s.right, motivo, lexemaVisual));
                } else {
                    // Busca el nombre legible del token en el arreglo generado por CUP (Constructor de Analizadores Sintácticos para Java)
                    nombreToken = (s.sym >= 0 && s.sym < sym.terminalNames.length)
                                  ? sym.terminalNames[s.sym]
                                  : ("TOKEN_" + s.sym);
                    totalTokensValidos++;
                }

                System.out.printf("%-8d | %-8d | %-22s | %-30s%n", s.left, s.right, nombreToken, lexemaVisual);
            }

            erroresLexicosTotal = lexerPrueba.erroresLexicos; // Guarda el conteo final para decidir si sigue a sintaxis
        } catch (Exception e) {
            System.out.println("Error fatal en fase léxica: " + e.getMessage());
            return;
        }

        System.out.println("--------------------------------------------------------------------------");
        if (!erroresLexicosLista.isEmpty()) {
            System.out.println("[DETALLE DE ERRORES LÉXICOS]");
            for (String err : erroresLexicosLista) {
                System.out.println(" -> " + err);
            }
        } else {
            System.out.println("[ÉXITO LÉXICO] Cero errores léxicos encontrados.");
        }
        System.out.println("Total tokens válidos reconocidos: " + totalTokensValidos);

        // ======================================================================
        // FASE 2: ANÁLISIS SINTÁCTICO (CUP) Y GENERACIÓN DEL AST
        // ======================================================================
        System.out.println("\n==========================================================================");
        System.out.println("                       FASE 2: ANÁLISIS SINTÁCTICO                         ");
        System.out.println("==========================================================================");

        int erroresSintacticosTotal = 0;
        Nodo arbolSintactico = null;
        Nodo.resetearContador(); // Reinicia los IDs del árbol para empezar limpio desde 1

        if (erroresLexicosTotal > 0) {
            System.out.println("[OMITIDO] No se ejecuta el análisis sintáctico porque existen errores léxicos.");
            System.out.println("          Corrige los errores léxicos para continuar con la compilación.");
        } else {
            // Se crea un segundo Lexer porque el primero ya consumió el archivo hasta Fin de Archivo (EOF)
            try (InputStreamReader readerParser = new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8)) {
                Lexer lexerSintactico = new Lexer(readerParser);
                parser p = new parser(lexerSintactico);

                // Ejecuta el parser LALR (Analizador Sintáctico Ascendente con Búsqueda hacia Adelante); devuelve la raíz del AST
                Symbol resultado = p.parse();
                erroresSintacticosTotal = p.erroresSintacticos;

                // Recupera la raíz del AST desde resultado.value o desde el respaldo p.raizAST
                if (resultado != null && resultado.value instanceof Nodo) {
                    arbolSintactico = (Nodo) resultado.value;
                } else {
                    arbolSintactico = p.raizAST;
                }

                if (erroresSintacticosTotal == 0 && arbolSintactico != null) {
                    System.out.println("[ÉXITO SINTÁCTICO] La estructura del programa cumple con la gramática.");
                }
            } catch (Exception e) {
                System.out.println(" -> Error no recuperable en análisis sintáctico: " + e.getMessage());
                erroresSintacticosTotal++;
            }
        }

        // ======================================================================
        // FASE 3: ANÁLISIS SEMÁNTICO Y TABLA DE SÍMBOLOS
        // ======================================================================
        // Solo se corre el semántico si no hubo errores léxicos ni sintácticos y existe un AST válido
        int erroresSemanticosTotal = 0;
        if (erroresLexicosTotal == 0 && erroresSintacticosTotal == 0 && arbolSintactico != null) {
            System.out.println("\n==========================================================================");
            System.out.println("                       FASE 3: ANÁLISIS SEMÁNTICO                          ");
            System.out.println("==========================================================================");

            // Analiza el AST completo, llena la tabla de símbolos y junta los errores semánticos
            AnalizadorSemantico semantico = new AnalizadorSemantico();
            semantico.analizar(arbolSintactico);
            erroresSemanticosTotal = semantico.errores.size();

            semantico.tabla.imprimirTabla(); // Muestra en consola todos los símbolos registrados
            System.out.println("--------------------------------------------------------------------------");
            if (erroresSemanticosTotal == 0) {
                System.out.println("[ÉXITO SEMÁNTICO] Cero errores semánticos encontrados.");
            } else {
                System.out.println("[DETALLE DE ERRORES SEMÁNTICOS]");
                for (String err : semantico.errores) {
                    System.out.println(" -> " + err);
                }
            }
        }

        // ======================================================================
        // FASE 4: EXPORTACIÓN DEL ÁRBOL SINTÁCTICO (AST)
        // ======================================================================
        if (erroresLexicosTotal == 0 && erroresSintacticosTotal == 0 && arbolSintactico != null) {
            System.out.println("\n==========================================================================");
            System.out.println("                    FASE 4: ÁRBOL SINTÁCTICO (AST)                        ");
            System.out.println("==========================================================================");
            // Imprime el AST en consola y genera arbol_ast.dot para Graphviz
            arbolSintactico.imprimirConsola("", true);

            try {
                File dirSalida = new File("out");
                if (!dirSalida.exists()) {
                    dirSalida.mkdirs();
                }
                String archivoDot = "out/arbol_ast.dot";
                arbolSintactico.exportarDot(archivoDot);
                System.out.println("\n[AST EXPORTADO] Archivo Graphviz generado correctamente: " + archivoDot);
            } catch (Exception ex) {
                System.out.println(" -> No se pudo guardar el archivo .dot: " + ex.getMessage());
            }
        }

        // ======================================================================
        // RESUMEN GLOBAL DE COMPILACIÓN
        // ======================================================================
        System.out.println("\n==========================================================================");
        System.out.println("                        RESUMEN DE COMPILACIÓN                            ");
        System.out.println("==========================================================================");
        System.out.printf("Errores Léxicos detectados    : %d%n", erroresLexicosTotal);
        System.out.printf("Errores Sintácticos detectados: %d%n", erroresSintacticosTotal);
        System.out.printf("Errores Semánticos detectados : %d%n", erroresSemanticosTotal);
        System.out.println("--------------------------------------------------------------------------");

        boolean compilacionExitosa = (erroresLexicosTotal == 0 && erroresSintacticosTotal == 0 && erroresSemanticosTotal == 0);
        if (compilacionExitosa) {
            System.out.println("[RESULTADO FINAL: ÉXITO] El código fue aceptado completamente.");
        } else {
            System.out.println("[RESULTADO FINAL: FALLO] El código contiene errores que impiden la compilación.");
        }
        System.out.println("==========================================================================");

        // ======================================================================
        // FASE 5: EJECUCIÓN DEL PROGRAMA (INTÉRPRETE)
        // ======================================================================
        // Solo ejecuta el programa si pasó las 3 fases anteriores y no se usó --solo-compilar
        if (compilacionExitosa && !soloCompilar) {
            System.out.println("\n==========================================================================");
            System.out.println("                      FASE 5: EJECUCIÓN (INTÉRPRETE)                      ");
            System.out.println("==========================================================================");
            try {
                Interprete interprete = new Interprete();
                interprete.ejecutar(arbolSintactico); // Recorre y ejecuta el AST directamente
                System.out.println("--------------------------------------------------------------------------");
                System.out.println("[EJECUCIÓN FINALIZADA SIN ERRORES]");
            } catch (Interprete.ErrorEjecucion e) {
                // Captura fallos en tiempo de ejecución (ej. división entre cero o entrada inválida)
                System.out.println(" -> Error en tiempo de ejecución: " + e.getMessage());
            }
        }
    }

    // Clasifica el lexema erróneo para dar un mensaje claro en el reporte léxico
    private static String diagnosticarErrorLexico(String lexema) {
        if ("/*".equals(lexema)) {
            return "Comentario de bloque no cerrado";
        } else if (lexema.startsWith("\"")) {
            return "Cadena de texto no cerrada";
        } else if ((lexema.startsWith(".") || lexema.endsWith(".")) && lexema.length() > 1) {
            return "Número decimal incompleto";
        } else if (lexema.length() >= 1 && Character.isUpperCase(lexema.charAt(0))) {
            return "Identificador o palabra no permitida (inicia en mayúscula)";
        } else {
            return "Carácter o símbolo no válido";
        }
    }
}
