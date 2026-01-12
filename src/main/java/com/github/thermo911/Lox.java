package com.github.thermo911;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class Lox {
    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            System.out.println("Usage: jlox [path]");
            System.exit(64);
        } else if (args.length == 0) {
            runPrompt();
        } else {
            runFile(args[0]);
        }
    }

    private static void runPrompt() throws IOException {
        var reader = new BufferedReader(new InputStreamReader(System.in));
        while (true) {
            System.out.print("> ");
            String line = reader.readLine();
            if (line == null) {
                break;
            }
            Optional<LoxError> error = run(line);
            if (error.isPresent()) {
                System.out.println(error.get());
            }
        }
    }

    private static void runFile(String path) throws IOException {
        String source = Files.readString(Path.of(path));
        Optional<LoxError> error = run(source);
        if (error.isPresent()) {
            System.out.println(error.get());
            System.exit(65);
        }
    }

    private static Optional<LoxError> run(String source) {
        Scanner scanner = new Scanner(source);
        List<Token> tokens = scanner.scanTokens();
        for (Token token : tokens) {
            System.out.println(token);
        }
        Parser parser = new Parser(tokens);
        try {
            List<Stmt> statements = parser.parse();
            new Interpreter().interpret(statements);
        } catch (ParseError e) {
            System.out.println("Parse error at token " + e.getToken() + ": " + e.getMessage());
        } catch (EvaluateError e) {
            System.out.println("Evaluate error: " + e.getMessage());
        }

        return Optional.empty();
    }
}